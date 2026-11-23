package com.pure.launcher.search

import com.pure.launcher.data.model.InstalledApp
import com.pure.launcher.util.HangulUtils

/**
 * PURE Search Ranking Engine v2
 * Deterministic 8-Tier Local Ranking with:
 * - Bilingual cross-language alias understanding (Korean <-> English)
 * - Controlled Damerau-Levenshtein fuzzy typo matching
 * - Brand-family explainable prioritization (Main flagship > family sub-apps)
 * - Single-character explainability (no noisy single-char substring matches)
 * - Korean Choseong & Syllable support
 */
object SearchRanker {

    data class ScoredApp(
        val app: InstalledApp,
        val score: Int,
        val tier: Int
    )

    /**
     * Ranks installed applications against a user query using Search Intelligence v2 rules.
     */
    fun rankApps(apps: List<InstalledApp>, query: String): List<InstalledApp> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val normalizedQuery = SearchNormalizer.normalize(trimmed)
        val compactQuery = SearchNormalizer.normalizeCompact(trimmed)
        if (normalizedQuery.isEmpty()) return emptyList()

        val qLen = normalizedQuery.length
        val firstChar = normalizedQuery.first()
        val isKoreanQuery = HangulUtils.isHangulChoseong(firstChar) ||
                HangulUtils.isHangulSyllable(firstChar)

        val scoredApps = mutableListOf<ScoredApp>()

        for (app in apps) {
            // ORDER 09C.2 Part B Section 7: these are `by lazy` on InstalledApp itself — computed
            // once per app instance (first access, e.g. the first keystroke after a fresh
            // repository scan) and reused for every subsequent keystroke, instead of being
            // recomputed here from scratch on every single query.
            val normalizedLabel = app.normalizedLabel
            val compactLabel = app.compactLabel
            val tokens = app.labelTokens
            val aliases = app.searchAliases
            val primaryBrand = app.primaryBrand
            val isMainBrandApp = primaryBrand != null

            // Tier 1: Exact display-label match (100)
            if (normalizedLabel == normalizedQuery || compactLabel == compactQuery) {
                scoredApps.add(ScoredApp(app, 100 + if (isMainBrandApp) 5 else 0, 1))
                continue
            }

            // Tier 2: Exact alias match (90) (e.g. Query "네이버" for "NAVER", "netflix" for "넷플릭스")
            val hasExactAlias = aliases.any { it == normalizedQuery || it == compactQuery }
            if (hasExactAlias) {
                scoredApps.add(ScoredApp(app, 90 + if (isMainBrandApp) 5 else 0, 2))
                continue
            }

            // Tier 3: Display-label prefix (80) (e.g. "c" -> "Camera", "nav" -> "NAVER")
            if (normalizedLabel.startsWith(normalizedQuery) || compactLabel.startsWith(compactQuery)) {
                scoredApps.add(ScoredApp(app, 80 + if (isMainBrandApp) 5 else 0, 3))
                continue
            }

            // Tier 4: Alias prefix (70) (e.g. "넷플" -> "Netflix", "goog" -> "Google Maps")
            val hasAliasPrefix = aliases.any { it.startsWith(normalizedQuery) || it.startsWith(compactQuery) }
            if (hasAliasPrefix) {
                scoredApps.add(ScoredApp(app, 70 + if (isMainBrandApp) 5 else 0, 4))
                continue
            }

            // Tier 5: Word prefix (60) (e.g. "Music" in "YT Music", "Maps" in "Google Maps")
            // For single-character Latin, word prefix is allowed, but trailing arbitrary substrings are blocked.
            val hasWordPrefix = tokens.any { it.startsWith(normalizedQuery) }
            if (hasWordPrefix) {
                scoredApps.add(ScoredApp(app, 60 + if (isMainBrandApp) 5 else 0, 5))
                continue
            }

            // Tier 6: Korean Choseong match (50 / 45)
            // Uses the precomputed app.choseong (see InstalledApp) instead of re-extracting the
            // initial consonants from the label on every keystroke — same comparison
            // HangulUtils.startsWithChoseong/matchesChoseong perform internally, just against an
            // already-decomposed string.
            if (isKoreanQuery) {
                val targetChoseong = app.choseong.lowercase()
                val queryLower = trimmed.lowercase()
                if (targetChoseong.startsWith(queryLower)) {
                    scoredApps.add(ScoredApp(app, 50, 6))
                    continue
                } else if (targetChoseong.contains(queryLower)) {
                    scoredApps.add(ScoredApp(app, 45, 6))
                    continue
                }
            }

            // Tier 7: Controlled fuzzy typo match (40) (Damerau-Levenshtein)
            // Query length safety: < 4 -> no fuzzy; 4..6 -> max distance 1; >= 7 -> max distance 2
            if (qLen >= 4 && !isKoreanQuery) {
                val maxAllowedDistance = if (qLen <= 6) 1 else 2
                var matchedFuzzy = false

                // Check against label tokens and full label
                val distFull = SearchDistance.damerauLevenshtein(compactQuery, compactLabel, maxAllowedDistance)
                if (distFull <= maxAllowedDistance) {
                    matchedFuzzy = true
                } else {
                    for (token in tokens) {
                        if (token.length >= 3) {
                            val dist = SearchDistance.damerauLevenshtein(compactQuery, token, maxAllowedDistance)
                            if (dist <= maxAllowedDistance) {
                                matchedFuzzy = true
                                break
                            }
                        }
                    }
                }

                // Check against aliases
                if (!matchedFuzzy) {
                    for (alias in aliases) {
                        val dist = SearchDistance.damerauLevenshtein(compactQuery, alias, maxAllowedDistance)
                        if (dist <= maxAllowedDistance) {
                            matchedFuzzy = true
                            break
                        }
                    }
                }

                if (matchedFuzzy) {
                    scoredApps.add(ScoredApp(app, 40 + if (isMainBrandApp) 3 else 0, 7))
                    continue
                }
            }

            // Tier 8: Substring match (30) (Strictly requires query.length >= 2 or Korean query)
            // Disallows single-character Latin trailing substring (e.g. "c" matching "YT Music")
            if (qLen >= 2 || isKoreanQuery) {
                if (normalizedLabel.contains(normalizedQuery) || compactLabel.contains(compactQuery)) {
                    scoredApps.add(ScoredApp(app, 30, 8))
                    continue
                }
            }
        }

        // Sort descending by score (stable sort preserving original drawer ordering on ties)
        return scoredApps
            .sortedByDescending { it.score }
            .map { it.app }
            .distinctBy { it.id }
    }
}
