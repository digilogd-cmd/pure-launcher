package com.pure.launcher.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HangulUtilsTest {

    @Test
    fun testHangulSyllableDetection() {
        assertTrue(HangulUtils.isHangulSyllable('가'))
        assertTrue(HangulUtils.isHangulSyllable('힣'))
        assertTrue(HangulUtils.isHangulSyllable('카'))
        assertFalse(HangulUtils.isHangulSyllable('A'))
        assertFalse(HangulUtils.isHangulSyllable('1'))
        assertFalse(HangulUtils.isHangulSyllable('ㄱ'))
    }

    @Test
    fun testChoseongExtraction() {
        assertEquals('ㅋ', HangulUtils.getChoseong('카'))
        assertEquals('ㄴ', HangulUtils.getChoseong('네'))
        assertEquals('ㅌ', HangulUtils.getChoseong('토'))
        assertEquals('ㄱ', HangulUtils.getChoseong('까')) // Double consonant mapped to base
        assertEquals('ㄷ', HangulUtils.getChoseong('또'))
        assertEquals('ㅂ', HangulUtils.getChoseong('빠'))
        assertEquals('ㅅ', HangulUtils.getChoseong('싸'))
        assertEquals('ㅈ', HangulUtils.getChoseong('짜'))
    }

    @Test
    fun testExtractChoseongString() {
        // 카(ㅋ) 카(ㅋ) 오(ㅇ) 톡(ㅌ) -> ㅋㅋㅇㅌ
        assertEquals("ㅋㅋㅇㅌ", HangulUtils.extractChoseong("카카오톡"))
        assertEquals("ㄴㅇㅂ", HangulUtils.extractChoseong("네이버"))
        assertEquals("ㅌㅅ", HangulUtils.extractChoseong("토스"))
        assertEquals("ㅂㅁ 1", HangulUtils.extractChoseong("배민 1"))
    }

    @Test
    fun testMatchesChoseong() {
        assertTrue(HangulUtils.matchesChoseong("카카오톡", "ㅋ"))
        assertTrue(HangulUtils.matchesChoseong("카카오톡", "ㅋㅋ"))
        assertTrue(HangulUtils.matchesChoseong("카카오톡", "ㅇㅌ"))
        assertTrue(HangulUtils.matchesChoseong("카카오톡", "ㅌ"))
        assertTrue(HangulUtils.matchesChoseong("네이버", "ㄴㅇㅂ"))
        assertFalse(HangulUtils.matchesChoseong("네이버", "ㅋㅋㅋ"))
    }
}
