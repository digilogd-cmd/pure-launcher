package com.pure.launcher.search

import kotlin.math.min

/**
 * Production Damerau-Levenshtein distance calculator.
 * Supports:
 * - Insertions
 * - Deletions
 * - Substitutions
 * - Transpositions of adjacent characters (e.g. "netfilx" -> "netflix", "navre" -> "naver")
 */
object SearchDistance {

    /**
     * Calculates bounded Damerau-Levenshtein distance between source and target.
     * If distance exceeds maxDistance, returns maxDistance + 1 early for performance.
     */
    fun damerauLevenshtein(
        source: String,
        target: String,
        maxDistance: Int = Int.MAX_VALUE
    ): Int {
        val sLen = source.length
        val tLen = target.length

        // Quick bounds check: length difference alone exceeds maxDistance
        if (kotlin.math.abs(sLen - tLen) > maxDistance) {
            return maxDistance + 1
        }
        if (sLen == 0) return if (tLen <= maxDistance) tLen else maxDistance + 1
        if (tLen == 0) return if (sLen <= maxDistance) sLen else maxDistance + 1

        val d = Array(sLen + 1) { IntArray(tLen + 1) }

        for (i in 0..sLen) d[i][0] = i
        for (j in 0..tLen) d[0][j] = j

        for (i in 1..sLen) {
            var minInRow = d[i][0]
            for (j in 1..tLen) {
                val cost = if (source[i - 1] == target[j - 1]) 0 else 1
                d[i][j] = min(
                    d[i - 1][j] + 1, // deletion
                    min(
                        d[i][j - 1] + 1, // insertion
                        d[i - 1][j - 1] + cost // substitution
                    )
                )

                // Transposition check
                if (i > 1 && j > 1 &&
                    source[i - 1] == target[j - 2] &&
                    source[i - 2] == target[j - 1]
                ) {
                    d[i][j] = min(d[i][j], d[i - 2][j - 2] + 1)
                }

                if (d[i][j] < minInRow) {
                    minInRow = d[i][j]
                }
            }

            if (minInRow > maxDistance) {
                return maxDistance + 1
            }
        }

        return d[sLen][tLen]
    }
}
