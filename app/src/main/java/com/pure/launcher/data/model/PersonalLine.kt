package com.pure.launcher.data.model

enum class PersonalLinePosition {
    TOP,
    CENTER,
    BOTTOM;

    companion object {
        fun fromString(value: String?): PersonalLinePosition {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CENTER
        }
    }
}

enum class PersonalLineAlignment {
    LEFT,
    CENTER,
    RIGHT;

    companion object {
        fun fromString(value: String?): PersonalLineAlignment {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CENTER
        }
    }
}

/**
 * Immutable configuration for CALM Personal Line.
 * Strict constraint: Max 120 Unicode characters.
 */
data class PersonalLineConfig(
    val text: String = "",
    val position: PersonalLinePosition = PersonalLinePosition.CENTER,
    val alignment: PersonalLineAlignment = PersonalLineAlignment.CENTER
) {
    val isEnabled: Boolean
        get() = text.isNotBlank()

    companion object {
        const val MAX_LENGTH = 120

        fun sanitizeText(raw: String?): String {
            if (raw == null) return ""
            val trimmed = raw.trim()
            return if (trimmed.length > MAX_LENGTH) {
                trimmed.substring(0, MAX_LENGTH)
            } else {
                trimmed
            }
        }
    }
}
