package com.pure.launcher.search

import com.pure.launcher.data.model.InstalledApp

/**
 * Production Local Alias Registry for PURE Launcher.
 * Provides bilingual aliases (Korean <-> English) and brand-family mapping.
 * 100% local, deterministic, and privacy-preserving.
 */
object SearchAliasRegistry {

    data class BrandEntry(
        val brandKey: String,
        val primaryName: String,
        val aliases: List<String>,
        val knownPackagePrefixes: List<String> = emptyList()
    ) {
        // ORDER 09C.2 Part B Section 2: REGISTRY is static data initialized once per process —
        // these were previously recomputed from primaryName/aliases on every single app, on
        // every keystroke (isMainApp/isFamilyApp/getAliasesForApp all called SearchNormalizer
        // fresh for the same constant strings). Precomputing here means that cost is paid once.
        val primaryNameCompact: String = SearchNormalizer.normalizeCompact(primaryName)
        val normalizedAliases: List<String> = aliases.map { SearchNormalizer.normalize(it) }
        val compactAliases: List<String> = aliases.map { SearchNormalizer.normalizeCompact(it) }
    }

    private val REGISTRY: List<BrandEntry> = listOf(
        BrandEntry(
            brandKey = "naver",
            primaryName = "NAVER",
            aliases = listOf("naver", "네이버"),
            knownPackagePrefixes = listOf("com.nhn.android.search")
        ),
        BrandEntry(
            brandKey = "netflix",
            primaryName = "Netflix",
            aliases = listOf("netflix", "넷플릭스"),
            knownPackagePrefixes = listOf("com.netflix.ninja", "com.netflix.mediaclient")
        ),
        BrandEntry(
            brandKey = "youtube",
            primaryName = "YouTube",
            aliases = listOf("youtube", "유튜브"),
            knownPackagePrefixes = listOf("com.google.android.youtube")
        ),
        BrandEntry(
            brandKey = "instagram",
            primaryName = "Instagram",
            aliases = listOf("instagram", "인스타그램", "인스타"),
            knownPackagePrefixes = listOf("com.instagram.android")
        ),
        BrandEntry(
            brandKey = "kakaotalk",
            primaryName = "KakaoTalk",
            aliases = listOf("kakaotalk", "kakao talk", "카카오톡", "카톡"),
            knownPackagePrefixes = listOf("com.kakao.talk")
        ),
        BrandEntry(
            brandKey = "google_maps",
            primaryName = "Google Maps",
            aliases = listOf("google maps", "maps", "구글맵", "구글 지도", "구글지도"),
            knownPackagePrefixes = listOf("com.google.android.apps.maps")
        ),
        BrandEntry(
            brandKey = "chrome",
            primaryName = "Chrome",
            aliases = listOf("chrome", "크롬"),
            knownPackagePrefixes = listOf("com.android.chrome")
        ),
        BrandEntry(
            brandKey = "gmail",
            primaryName = "Gmail",
            aliases = listOf("gmail", "지메일"),
            knownPackagePrefixes = listOf("com.google.android.gm")
        ),
        BrandEntry(
            brandKey = "spotify",
            primaryName = "Spotify",
            aliases = listOf("spotify", "스포티파이"),
            knownPackagePrefixes = listOf("com.spotify.music")
        ),
        BrandEntry(
            brandKey = "facebook",
            primaryName = "Facebook",
            aliases = listOf("facebook", "페이스북"),
            knownPackagePrefixes = listOf("com.facebook.katana")
        ),
        BrandEntry(
            brandKey = "coupang",
            primaryName = "Coupang",
            aliases = listOf("coupang", "쿠팡"),
            knownPackagePrefixes = listOf("com.coupang.mobile")
        ),
        BrandEntry(
            brandKey = "baemin",
            primaryName = "Baemin",
            aliases = listOf("baemin", "배달의민족", "배민"),
            knownPackagePrefixes = listOf("com.sample.baemin", "com.woowahan.baemin")
        ),
        BrandEntry(
            brandKey = "toss",
            primaryName = "Toss",
            aliases = listOf("toss", "토스"),
            knownPackagePrefixes = listOf("viva.republica.toss")
        ),
        BrandEntry(
            brandKey = "karrot",
            primaryName = "Karrot",
            aliases = listOf("karrot", "danggeun", "당근", "당근마켓"),
            knownPackagePrefixes = listOf("com.towneers.www")
        )
    )

    /**
     * Resolves all normalized aliases applicable to an installed app.
     * Matches by exact label, known package, or label containment.
     */
    fun getAliasesForApp(app: InstalledApp): Set<String> {
        val normalizedLabel = app.normalizedLabel
        val compactLabel = app.compactLabel
        val pkg = app.packageName.lowercase()

        val results = mutableSetOf<String>()

        for (entry in REGISTRY) {
            val isMainBrandApp = isMainApp(entry, app, normalizedLabel, compactLabel, pkg)
            val isFamilyApp = !isMainBrandApp && isFamilyApp(entry, app, normalizedLabel, compactLabel, pkg)

            if (isMainBrandApp || isFamilyApp) {
                for (i in entry.aliases.indices) {
                    results.add(entry.normalizedAliases[i])
                    results.add(entry.compactAliases[i])
                }
            }
        }

        return results.filter { it.isNotBlank() }.toSet()
    }

    /**
     * Returns the BrandEntry if the app represents the primary/flagship app for a brand.
     */
    fun findPrimaryBrand(app: InstalledApp): BrandEntry? {
        val normalizedLabel = app.normalizedLabel
        val compactLabel = app.compactLabel
        val pkg = app.packageName.lowercase()

        return REGISTRY.firstOrNull { isMainApp(it, app, normalizedLabel, compactLabel, pkg) }
    }

    /**
     * Checks if this app is the primary flagship app of the brand (e.g. NAVER itself, Netflix itself)
     */
    fun isMainApp(
        entry: BrandEntry,
        app: InstalledApp,
        normalizedLabel: String = app.normalizedLabel,
        compactLabel: String = app.compactLabel,
        pkg: String = app.packageName.lowercase()
    ): Boolean {
        // Package check
        if (entry.knownPackagePrefixes.any { pkg == it || pkg.startsWith("$it.") }) {
            return true
        }

        // Exact label or alias match
        if (compactLabel == entry.primaryNameCompact) return true

        for (i in entry.aliases.indices) {
            if (normalizedLabel == entry.normalizedAliases[i] || compactLabel == entry.compactAliases[i]) {
                return true
            }
        }
        return false
    }

    /**
     * Checks if this app is a family/sub-brand of the brand (e.g. "네이버 지도", "네이버 카페")
     */
    fun isFamilyApp(
        entry: BrandEntry,
        app: InstalledApp,
        normalizedLabel: String = app.normalizedLabel,
        compactLabel: String = app.compactLabel,
        pkg: String = app.packageName.lowercase()
    ): Boolean {
        if (isMainApp(entry, app, normalizedLabel, compactLabel, pkg)) return false

        for (i in entry.aliases.indices) {
            val aliasNorm = entry.normalizedAliases[i]
            val aliasCompact = entry.compactAliases[i]
            if (normalizedLabel.startsWith(aliasNorm) ||
                normalizedLabel.split(" ").any { it == aliasNorm } ||
                compactLabel.startsWith(aliasCompact)
            ) {
                return true
            }
        }
        return false
    }
}
