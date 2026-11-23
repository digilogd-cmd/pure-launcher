package com.pure.launcher.data

import com.pure.launcher.util.HangulUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class SectionClassificationTest {

    private fun classifySection(label: String): Char {
        val first = label.firstOrNull() ?: '#'
        val upperFirst = first.uppercaseChar()

        return when {
            upperFirst in 'A'..'Z' -> upperFirst
            HangulUtils.isHangulSyllable(first) || HangulUtils.isHangulChoseong(first) -> {
                HangulUtils.getChoseong(first) ?: '#'
            }
            else -> '#'
        }
    }

    @Test
    fun testEnglishAppClassification() {
        assertEquals('C', classifySection("Camera"))
        assertEquals('C', classifySection("chrome"))
        assertEquals('S', classifySection("Settings"))
        assertEquals('Y', classifySection("YouTube"))
    }

    @Test
    fun testKoreanAppClassification() {
        assertEquals('ㅋ', classifySection("카카오톡"))
        assertEquals('ㅋ', classifySection("쿠팡")) // '쿠' -> 'ㅋ'
        assertEquals('ㄴ', classifySection("네이버"))
        assertEquals('ㅌ', classifySection("토스"))
        assertEquals('ㅂ', classifySection("배달의민족"))
        assertEquals('ㄷ', classifySection("당근"))
    }

    @Test
    fun testKoreanDoubleConsonantClassification() {
        assertEquals('ㄱ', classifySection("꽃배달")) // '꽃' -> 'ㄲ' -> 'ㄱ'
        assertEquals('ㄷ', classifySection("또타지하철")) // '또' -> 'ㄸ' -> 'ㄷ'
    }

    @Test
    fun testSymbolsAndDigitsClassification() {
        assertEquals('#', classifySection("1Password"))
        assertEquals('#', classifySection("3D Mark"))
        assertEquals('#', classifySection("@Voice"))
        assertEquals('#', classifySection(""))
    }
}
