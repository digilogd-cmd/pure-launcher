package com.pure.launcher.search

import com.pure.launcher.data.model.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchIntelligenceV2Test {

    private fun createApp(
        label: String,
        packageName: String = "com.example.${label.lowercase().replace(" ", "")}"
    ): InstalledApp {
        return InstalledApp(
            packageName = packageName,
            activityName = "MainActivity",
            label = label,
            user = null
        )
    }

    @Test
    fun testA_NaverBilingual_EnglishDisplay_KoreanQuery() {
        val naver = createApp("NAVER", "com.nhn.android.search")
        val apps = listOf(naver, createApp("Camera"), createApp("Settings"))
        val results = SearchRanker.rankApps(apps, "네이버")

        assertTrue("Should find NAVER with Korean query '네이버'", results.contains(naver))
        assertEquals("NAVER should be first result", naver, results.first())
    }

    @Test
    fun testB_NaverBilingual_KoreanDisplay_EnglishQuery() {
        val naver = createApp("네이버", "com.nhn.android.search")
        val apps = listOf(naver, createApp("Camera"), createApp("Settings"))
        val results = SearchRanker.rankApps(apps, "naver")

        assertTrue("Should find 네이버 with English query 'naver'", results.contains(naver))
        assertEquals("네이버 should be first result", naver, results.first())
    }

    @Test
    fun testC_NetflixBilingual_EnglishDisplay_KoreanQuery() {
        val netflix = createApp("Netflix", "com.netflix.ninja")
        val apps = listOf(netflix, createApp("YouTube"), createApp("Chrome"))
        val results = SearchRanker.rankApps(apps, "넷플릭스")

        assertTrue("Should find Netflix with Korean query '넷플릭스'", results.contains(netflix))
        assertEquals("Netflix should be first result", netflix, results.first())
    }

    @Test
    fun testD_NetflixTypo_Transposition() {
        val netflix = createApp("Netflix", "com.netflix.ninja")
        val apps = listOf(netflix, createApp("Notes"), createApp("News"))
        val results = SearchRanker.rankApps(apps, "netfilx")

        assertTrue("Should find Netflix with transposed typo 'netfilx'", results.contains(netflix))
        assertEquals("Netflix should be top result", netflix, results.first())
    }

    @Test
    fun testE_InstagramTypo_Omission() {
        val instagram = createApp("Instagram", "com.instagram.android")
        val apps = listOf(instagram, createApp("Internet"), createApp("Files"))
        val results = SearchRanker.rankApps(apps, "instgram")

        assertTrue("Should find Instagram with typo 'instgram'", results.contains(instagram))
        assertEquals("Instagram should be top result", instagram, results.first())
    }

    @Test
    fun testF_SingleCharLatinExplainability_DisallowTrailingSubstring() {
        val ytMusic = createApp("YT Music")
        val camera = createApp("Camera")
        val chrome = createApp("Chrome")
        val apps = listOf(ytMusic, camera, chrome)

        val results = SearchRanker.rankApps(apps, "c")

        assertFalse("Single-char Latin 'c' must NOT match 'YT Music'", results.contains(ytMusic))
        assertTrue("Single-char Latin 'c' should match 'Camera'", results.contains(camera))
        assertTrue("Single-char Latin 'c' should match 'Chrome'", results.contains(chrome))
    }

    @Test
    fun testG_SingleCharLatin_PrefixMatches() {
        val camera = createApp("Camera")
        val calendar = createApp("Calendar")
        val clock = createApp("Clock")
        val contacts = createApp("Contacts")
        val apps = listOf(camera, calendar, clock, contacts)

        val results = SearchRanker.rankApps(apps, "c")
        assertEquals(4, results.size)
    }

    @Test
    fun testH_ExactMatchOutranksAliasMatch() {
        val exactApp = createApp("넷플릭스") // exact display label
        val aliasApp = createApp("Netflix", "com.netflix.ninja") // alias '넷플릭스'
        val apps = listOf(aliasApp, exactApp)

        val results = SearchRanker.rankApps(apps, "넷플릭스")
        assertEquals("Exact label match must outrank alias match", exactApp, results.first())
    }

    @Test
    fun testI_AliasMatchOutranksFuzzyMatch() {
        val netflix = createApp("Netflix", "com.netflix.ninja") // alias '넷플릭스'
        val fuzzyApp = createApp("넷플릭사") // distance 1 to 넷플릭스
        val apps = listOf(fuzzyApp, netflix)

        val results = SearchRanker.rankApps(apps, "넷플릭스")
        assertEquals("Exact alias match must outrank fuzzy match", netflix, results.first())
    }

    @Test
    fun testJ_FuzzyDoesNotActivateForTinyQueries() {
        val apps = listOf(createApp("Call"), createApp("Calendar"), createApp("Cat"))
        val results = SearchRanker.rankApps(apps, "cz")
        assertTrue("Fuzzy matching must not activate for query length < 4", results.isEmpty())
    }

    @Test
    fun testK_KoreanChoseongRegression() {
        val kakao = createApp("카카오톡", "com.kakao.talk")
        val apps = listOf(kakao, createApp("Chrome"), createApp("Camera"))

        val results = SearchRanker.rankApps(apps, "ㅋ")
        assertTrue("Choseong 'ㅋ' must find 카카오톡", results.contains(kakao))
    }

    @Test
    fun testBrandFamily_MainAppOutranksSubApps() {
        val naverMain = createApp("NAVER", "com.nhn.android.search")
        val naverMap = createApp("네이버 지도", "com.nhn.android.nmap")
        val naverCafe = createApp("네이버 카페", "com.nhn.android.baas")
        val apps = listOf(naverMap, naverCafe, naverMain)

        val results = SearchRanker.rankApps(apps, "naver")
        assertEquals("Main brand flagship app must rank above family apps", naverMain, results.first())
    }
}
