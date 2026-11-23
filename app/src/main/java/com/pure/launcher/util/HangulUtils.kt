package com.pure.launcher.util

/**
 * Utility for Korean Hangul syllable decomposition and initial consonant (초성) extraction.
 * Unicode Hangul syllable range: 0xAC00 ('가') .. 0xD7A3 ('힣')
 */
object HangulUtils {

    // 14 standard Hangul initial consonant groups
    val CHOSEONG_LIST = listOf(
        'ㄱ', 'ㄴ', 'ㄷ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅅ', 'ㅇ', 'ㅈ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )

    // Full 19 Unicode choseong array mapping to the 14 standard groups
    // 0:ㄱ, 1:ㄲ->ㄱ, 2:ㄴ, 3:ㄷ, 4:ㄸ->ㄷ, 5:ㄹ, 6:ㅁ, 7:ㅂ, 8:ㅃ->ㅂ, 9:ㅅ, 10:ㅆ->ㅅ, 11:ㅇ, 12:ㅈ, 13:ㅉ->ㅈ, 14:ㅊ, 15:ㅋ, 16:ㅌ, 17:ㅍ, 18:ㅎ
    private val CHOSEONG_MAP = charArrayOf(
        'ㄱ', 'ㄱ', 'ㄴ', 'ㄷ', 'ㄷ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅂ', 'ㅅ', 'ㅅ', 'ㅇ', 'ㅈ', 'ㅈ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )

    /**
     * Returns true if the character is within the Korean Hangul syllable range.
     */
    fun isHangulSyllable(c: Char): Boolean {
        return c.code in 0xAC00..0xD7A3
    }

    /**
     * Returns true if the character is an isolated Korean initial consonant (자음).
     */
    fun isHangulChoseong(c: Char): Boolean {
        return c in 'ㄱ'..'ㅎ'
    }

    /**
     * Extracts the canonical base initial consonant (초성) from a Hangul syllable.
     * If the character is not a Hangul syllable, returns the character itself if it's already a Choseong, or null.
     */
    fun getChoseong(c: Char): Char? {
        if (isHangulSyllable(c)) {
            val index = (c.code - 0xAC00) / (21 * 28)
            return if (index in CHOSEONG_MAP.indices) CHOSEONG_MAP[index] else null
        }
        if (isHangulChoseong(c)) {
            return when (c) {
                'ㄲ' -> 'ㄱ'
                'ㄸ' -> 'ㄷ'
                'ㅃ' -> 'ㅂ'
                'ㅆ' -> 'ㅅ'
                'ㅉ' -> 'ㅈ'
                else -> c
            }
        }
        return null
    }

    /**
     * Decomposes all Hangul syllables in a string into their respective initial consonants.
     * Non-Hangul characters are retained as-is.
     * Example: "카카오톡" -> "ㅋㅋㅋ", "네이버 1" -> "ㄴㅇㅂ 1"
     */
    fun extractChoseong(text: String): String {
        val sb = java.lang.StringBuilder(text.length)
        for (c in text) {
            val choseong = getChoseong(c)
            sb.append(choseong ?: c)
        }
        return sb.toString()
    }

    /**
     * Checks if target text starts with the search query's initial consonants.
     * Example: "토스" startsWith "ㅌ", "카카오톡" startsWith "ㅋ" or "ㅋㅋ"
     */
    fun startsWithChoseong(target: String, query: String): Boolean {
        if (query.isBlank()) return false
        val targetChoseong = extractChoseong(target).lowercase()
        val queryLower = query.lowercase()
        return targetChoseong.startsWith(queryLower)
    }

    /**
     * Checks if target text contains the search query with support for Korean initial consonants.
     * If query contains Hangul Choseong (e.g. "ㅋ", "ㅋㅌ"), it matches against the extracted Choseong string.
     */
    fun matchesChoseong(target: String, query: String): Boolean {
        if (query.isBlank()) return false
        val targetChoseong = extractChoseong(target).lowercase()
        val queryLower = query.lowercase()
        return targetChoseong.contains(queryLower)
    }
}
