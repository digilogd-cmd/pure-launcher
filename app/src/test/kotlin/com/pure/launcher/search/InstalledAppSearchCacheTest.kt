package com.pure.launcher.search

import com.pure.launcher.data.model.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ORDER 09C.2 Part B Section 16 — direct production test of InstalledApp's precomputed search
 * fields (normalizedLabel/compactLabel/labelTokens/choseong/searchAliases/primaryBrand) and
 * SearchAliasRegistry.BrandEntry's precomputed registry-level fields. These exist purely to move
 * work from "every keystroke" to "once per app instance" / "once per process" — this test locks
 * in that the precomputed values are correct AND actually cached (not silently recomputed).
 */
class InstalledAppSearchCacheTest {

    private fun createApp(label: String, pkg: String = "com.test." + label.lowercase().replace(" ", "")): InstalledApp {
        return InstalledApp(packageName = pkg, activityName = "MainActivity", label = label)
    }

    @Test
    fun testNormalizedLabelMatchesSearchNormalizer() {
        val app = createApp("Google Maps")
        assertEquals(SearchNormalizer.normalize("Google Maps"), app.normalizedLabel)
    }

    @Test
    fun testCompactLabelMatchesSearchNormalizer() {
        val app = createApp("Google Maps")
        assertEquals(SearchNormalizer.normalizeCompact("Google Maps"), app.compactLabel)
    }

    @Test
    fun testLabelTokensMatchesSearchNormalizer() {
        val app = createApp("YT Music")
        assertEquals(SearchNormalizer.tokenize("YT Music"), app.labelTokens)
    }

    @Test
    fun testChoseongMatchesHangulUtils() {
        val app = createApp("카카오톡")
        assertEquals(com.pure.launcher.util.HangulUtils.extractChoseong("카카오톡"), app.choseong)
    }

    // Proves the value is actually cached (computed once), not merely correct — a fresh List
    // instance on every access would indicate SearchNormalizer.tokenize() is still being called
    // per access rather than memoized via `by lazy`.
    @Test
    fun testLabelTokensIsCachedNotRecomputed() {
        val app = createApp("YT Music")
        val first = app.labelTokens
        val second = app.labelTokens
        assertSame(first, second)
    }

    @Test
    fun testSearchAliasesIsCachedNotRecomputed() {
        val app = createApp("KakaoTalk", pkg = "com.kakao.talk")
        val first = app.searchAliases
        val second = app.searchAliases
        assertSame(first, second)
    }

    @Test
    fun testKnownBrandResolvesPrimaryBrandAndAliases() {
        val app = createApp("KakaoTalk", pkg = "com.kakao.talk")
        assertNotNull(app.primaryBrand)
        assertEquals("kakaotalk", app.primaryBrand?.brandKey)
        assertTrue(app.searchAliases.contains("카톡"))
    }

    @Test
    fun testUnknownAppHasNoPrimaryBrand() {
        val app = createApp("My Random Unlisted App")
        assertNull(app.primaryBrand)
        assertTrue(app.searchAliases.isEmpty())
    }

    // ---- SearchAliasRegistry.BrandEntry precomputed fields (ORDER 09C.2 Section 2) ----

    @Test
    fun testBrandEntryPrimaryNameCompactMatchesOnTheFlyNormalization() {
        val entry = SearchAliasRegistry.findPrimaryBrand(createApp("Netflix", pkg = "com.netflix.ninja"))
        assertNotNull(entry)
        assertEquals(SearchNormalizer.normalizeCompact(entry!!.primaryName), entry.primaryNameCompact)
    }

    @Test
    fun testBrandEntryAliasListsMatchOnTheFlyNormalizationPairwise() {
        val entry = SearchAliasRegistry.findPrimaryBrand(createApp("Netflix", pkg = "com.netflix.ninja"))
        assertNotNull(entry)
        entry!!.aliases.forEachIndexed { i, alias ->
            assertEquals(SearchNormalizer.normalize(alias), entry.normalizedAliases[i])
            assertEquals(SearchNormalizer.normalizeCompact(alias), entry.compactAliases[i])
        }
    }

    @Test
    fun testFamilyAppDetectedViaPrecomputedAliasLists() {
        // "네이버 지도" is not NAVER's own primary app/package, but its label starts with the
        // "네이버" alias — this must still resolve aliases (via isFamilyApp), exercising the
        // precomputed BrandEntry.normalizedAliases/compactAliases path, even though it is not
        // itself the primary flagship app.
        val app = createApp("네이버 지도", pkg = "com.nhn.android.maps")
        assertNull(app.primaryBrand)
        assertTrue(app.searchAliases.contains("네이버"))
    }
}
