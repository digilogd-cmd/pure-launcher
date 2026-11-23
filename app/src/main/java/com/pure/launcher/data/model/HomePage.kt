package com.pure.launcher.data.model

import java.util.UUID

/**
 * PURE Home Page identity.
 *
 * CALM is the single, permanent, non-deletable page — PURE's home state.
 * SPACE is an optional, user-created page reserved for future ORDER 09 widgets.
 * Each SPACE carries a stable [id] that survives serialization, so future widget
 * placements can be attached to a durable page identity instead of a transient index.
 */
sealed class HomePage {
    object Calm : HomePage()
    data class Space(val id: String) : HomePage()
}

/**
 * PURE Home Page configuration — the CALM/SPACE layout.
 *
 * Canonical model (locked, ORDER 08):
 *   0 SPACE  -> [CALM]
 *   1 SPACE  -> [CALM, SPACE]                (single SPACE always sits to the right of CALM)
 *   2 SPACE  -> [SPACE(left), CALM, SPACE(right)]
 *
 * CALM is never stored as an explicit list entry — it is implicit and always present.
 * Only the two SPACE slots (left/right) are persisted, which keeps "no SPACE",
 * "one SPACE", and "two SPACE" the only three representable states, matching the
 * locked maximum of 3 total pages without needing extra validation elsewhere.
 */
data class HomePageConfiguration(
    val leftSpaceId: String? = null,
    val rightSpaceId: String? = null
) {
    /** Total page count including the always-present CALM page. */
    val totalPageCount: Int
        get() = 1 + listOfNotNull(leftSpaceId, rightSpaceId).size

    fun canAddPage(): Boolean = totalPageCount < MAX_TOTAL_PAGES

    /**
     * The ordered, renderable page list: [leftSpace?, CALM, rightSpace?].
     * This is the single source of truth a Pager should read to build its page list —
     * CALM's index shifts depending on whether a left SPACE exists, rather than being
     * hardcoded as page 0.
     */
    val pages: List<HomePage>
        get() = listOfNotNull(
            leftSpaceId?.let { HomePage.Space(it) },
            HomePage.Calm,
            rightSpaceId?.let { HomePage.Space(it) }
        )

    val calmIndex: Int
        get() = pages.indexOfFirst { it is HomePage.Calm }

    /**
     * Adds a new SPACE page. First addition fills the right slot (matching the
     * "CALM -> SPACE" single-page canonical layout); the second fills the left slot
     * (producing "SPACE <- CALM -> SPACE"). Returns this instance unchanged if the
     * maximum page count is already reached.
     */
    fun addSpace(newId: String): HomePageConfiguration {
        if (!canAddPage()) return this
        return when {
            rightSpaceId == null -> copy(rightSpaceId = newId)
            leftSpaceId == null -> copy(leftSpaceId = newId)
            else -> this
        }
    }

    /**
     * Removes a SPACE by its stable id. CALM cannot be removed through this path
     * (see [removePage]). If removal leaves a single remaining SPACE on the left,
     * it is normalized back onto the right slot so the canonical single-SPACE state
     * ("CALM -> SPACE") is always preserved.
     */
    fun removeSpace(id: String): HomePageConfiguration {
        var updated = this
        if (updated.leftSpaceId == id) updated = updated.copy(leftSpaceId = null)
        if (updated.rightSpaceId == id) updated = updated.copy(rightSpaceId = null)
        return updated.normalized()
    }

    /**
     * Uniform deletion entry point for Settings UI: removing CALM is silently
     * rejected (returns this unchanged) rather than requiring the caller to guard
     * against it.
     */
    fun removePage(page: HomePage): HomePageConfiguration = when (page) {
        is HomePage.Calm -> this
        is HomePage.Space -> removeSpace(page.id)
    }

    private fun normalized(): HomePageConfiguration {
        return if (rightSpaceId == null && leftSpaceId != null) {
            HomePageConfiguration(leftSpaceId = null, rightSpaceId = leftSpaceId)
        } else {
            this
        }
    }

    companion object {
        const val MAX_SPACE_PAGES = 2
        const val MAX_TOTAL_PAGES = 3

        val DEFAULT = HomePageConfiguration()

        fun newSpaceId(): String = "space_${UUID.randomUUID()}"

        /**
         * Reconstructs a configuration from raw persisted DataStore values.
         * Defensive against corruption: blank/whitespace values are treated as absent,
         * and a persisted state that could never be produced by normal use (both slots
         * pointing at the same id) falls back to CALM-only rather than risking a
         * duplicate-key crash in the Home pager.
         */
        fun fromPersisted(rawLeft: String?, rawRight: String?): HomePageConfiguration {
            val left = sanitize(rawLeft)
            val right = sanitize(rawRight)

            if (left != null && left == right) {
                return DEFAULT
            }

            return HomePageConfiguration(leftSpaceId = left, rightSpaceId = right).normalized()
        }

        private fun sanitize(raw: String?): String? {
            val trimmed = raw?.trim()
            return if (trimmed.isNullOrBlank()) null else trimmed
        }
    }
}
