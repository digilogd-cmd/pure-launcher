package com.pure.launcher.data.model

/**
 * PURE SPACE widget freeform placement (multi-widget SPACE, post-ORDER-10 reversal of the
 * "one widget per SPACE, preset sizes only" 1.0 lock).
 *
 * Position/size are fractions (0f..1f) of SPACE's available content area, not raw dp — this
 * keeps a placement meaningful across rotation/different-screen-size devices with no migration,
 * the same way the old preset [heightFraction]-style sizing did. [x]/[y] are the box's top-left
 * corner, [width]/[height] its size, all relative to the content area's own width/height.
 *
 * This class stores whatever it's given, including out-of-range values from a corrupted
 * persisted string (defensive read) — clamping desired new values to valid, non-overlapping-page
 * bounds is the ViewModel/gesture layer's job, not this model's.
 */
data class SpaceWidgetPlacement(
    val appWidgetId: Int,
    val spacePageId: String,
    val providerPackageName: String,
    val providerClassName: String,
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 1f,
    val height: Float = DEFAULT_HEIGHT_FRACTION
) {
    /** Convenience for reconciler logic that reasons about a rect without the widget identity. */
    data class Rect(val x: Float, val y: Float, val width: Float, val height: Float)

    companion object {
        const val DEFAULT_HEIGHT_FRACTION = 0.32f

        /** Format: "<appWidgetId>|<providerPackageName>|<providerClassName>|<x>|<y>|<width>|<height>" */
        fun serialize(placement: SpaceWidgetPlacement): String {
            return "${placement.appWidgetId}|${placement.providerPackageName}|${placement.providerClassName}|" +
                "${placement.x}|${placement.y}|${placement.width}|${placement.height}"
        }

        /**
         * v2 persisted format: the widget's own [PureSettingsRepository]-side key is keyed by
         * appWidgetId, not spacePageId (a page can hold several widgets now), so unlike
         * [serialize]/[deserialize] the spacePageId must travel INSIDE the payload instead of
         * being supplied separately by the caller from the key name.
         * Format: "<spacePageId>|<appWidgetId>|<providerPackageName>|<providerClassName>|<x>|<y>|<width>|<height>"
         */
        fun serializeV2(placement: SpaceWidgetPlacement): String {
            return "${placement.spacePageId}|${serialize(placement)}"
        }

        fun deserializeV2(raw: String?): SpaceWidgetPlacement? {
            if (raw.isNullOrBlank()) return null
            val firstPipe = raw.indexOf('|')
            if (firstPipe <= 0) return null
            val spacePageId = raw.substring(0, firstPipe)
            val rest = raw.substring(firstPipe + 1)
            return deserialize(spacePageId, rest)
        }

        /**
         * Reconstructs a placement for a known [spacePageId] from a raw persisted string.
         * Defensive against corruption: any malformed/incomplete data returns null (safe
         * "no widget here") rather than throwing or guessing at partial data.
         *
         * Migrates two pre-freeform formats, both of which always described exactly ONE
         * full-width widget (x=0, width=1) filling some fraction of the page's height:
         * - 3 parts (pre-ORDER-09C, no size field at all) -> treated as the old FULL preset.
         * - 4 parts (ORDER 09C, a named preset: COMPACT/MEDIUM/LARGE/FULL) -> that preset's
         *   height fraction, reproducing the exact pre-freeform visual result on upgrade.
         */
        fun deserialize(spacePageId: String, raw: String?): SpaceWidgetPlacement? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|")

            val appWidgetId = parts.getOrNull(0)?.toIntOrNull() ?: return null
            val packageName = parts.getOrNull(1)?.trim().orEmpty()
            val className = parts.getOrNull(2)?.trim().orEmpty()
            if (appWidgetId <= 0 || packageName.isBlank() || className.isBlank()) return null

            return when (parts.size) {
                3 -> SpaceWidgetPlacement(appWidgetId, spacePageId, packageName, className, 0f, 0f, 1f, 1f)
                4 -> {
                    val legacyHeight = LegacyPresetSize.fromString(parts[3].trim()).heightFraction
                    SpaceWidgetPlacement(appWidgetId, spacePageId, packageName, className, 0f, 0f, 1f, legacyHeight)
                }
                7 -> {
                    val x = parts[3].toFloatOrNull() ?: return null
                    val y = parts[4].toFloatOrNull() ?: return null
                    val width = parts[5].toFloatOrNull() ?: return null
                    val height = parts[6].toFloatOrNull() ?: return null
                    if (width <= 0f || height <= 0f) return null
                    SpaceWidgetPlacement(appWidgetId, spacePageId, packageName, className, x, y, width, height)
                }
                else -> null
            }
        }
    }
}

/** Pre-freeform (ORDER 09C) preset heights — kept only to deserialize old persisted data. */
private enum class LegacyPresetSize(val heightFraction: Float) {
    COMPACT(0.475f),
    MEDIUM(0.625f),
    LARGE(0.775f),
    FULL(1.0f);

    companion object {
        fun fromString(raw: String?): LegacyPresetSize = entries.find { it.name == raw } ?: FULL
    }
}

/**
 * Transient state for an in-flight "add widget" operation (ORDER 09A Section 12).
 *
 * The add-widget flow crosses Activity-result boundaries (bind permission, provider
 * configuration). [targetSpacePageId] is captured once, at the moment the user picks a
 * provider — never re-derived later from "whatever page happens to be visible" when an
 * Activity result comes back.
 */
data class PendingWidgetAdd(
    val appWidgetId: Int,
    val targetSpacePageId: String,
    val providerPackageName: String,
    val providerClassName: String,
    val configurePackageName: String?,
    val configureClassName: String?
) {
    val hasConfiguration: Boolean
        get() = !configurePackageName.isNullOrBlank() && !configureClassName.isNullOrBlank()
}
