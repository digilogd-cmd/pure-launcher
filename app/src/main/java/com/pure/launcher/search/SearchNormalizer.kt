package com.pure.launcher.search

import java.text.Normalizer
import java.util.Locale

/**
 * Production SearchNormalizer for PURE Launcher.
 * Handles:
 * - Lowercase / case folding
 * - Surrounding and repeated whitespace collapse
 * - Common delimiter normalization (hyphens, dots, underscores, slashes)
 * - Unicode NFC normalization
 */
object SearchNormalizer {

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val DELIMITER_REGEX = Regex("[._/\\-]+")

    fun normalize(input: String?): String {
        if (input.isNullOrBlank()) return ""
        val nfc = Normalizer.normalize(input, Normalizer.Form.NFC)
        val lower = nfc.lowercase(Locale.ROOT)
        return WHITESPACE_REGEX.replace(lower.trim(), " ")
    }

    /**
     * Normalizes by also stripping non-alphanumeric punctuation to allow loose brand matching
     * (e.g. "Kakao Talk" -> "kakaotalk", "Google Maps" -> "googlemaps")
     */
    fun normalizeCompact(input: String?): String {
        if (input.isNullOrBlank()) return ""
        val normalized = normalize(input)
        return DELIMITER_REGEX.replace(normalized, "").replace(" ", "")
    }

    /**
     * Splits into normalized tokens (words).
     */
    fun tokenize(input: String?): List<String> {
        val normalized = normalize(input)
        if (normalized.isEmpty()) return emptyList()
        return normalized.split(Regex("[\\s._/\\-]+")).filter { it.isNotBlank() }
    }
}
