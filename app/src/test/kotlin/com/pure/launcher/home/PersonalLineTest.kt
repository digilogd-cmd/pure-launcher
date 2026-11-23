package com.pure.launcher.home

import com.pure.launcher.data.model.PersonalLineAlignment
import com.pure.launcher.data.model.PersonalLineConfig
import com.pure.launcher.data.model.PersonalLinePosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalLineTest {

    @Test
    fun testP_DefaultEmptyOff() {
        val defaultConfig = PersonalLineConfig()
        assertEquals("", defaultConfig.text)
        assertFalse("Personal line must be OFF by default", defaultConfig.isEnabled)
        assertEquals(PersonalLinePosition.CENTER, defaultConfig.position)
        assertEquals(PersonalLineAlignment.CENTER, defaultConfig.alignment)
    }

    @Test
    fun testQ_TextSanitization() {
        val input = "  Focus on what matters.  "
        val sanitized = PersonalLineConfig.sanitizeText(input)
        assertEquals("Focus on what matters.", sanitized)
        assertTrue(PersonalLineConfig(sanitized).isEnabled)
    }

    @Test
    fun testR_PositionParsing() {
        assertEquals(PersonalLinePosition.TOP, PersonalLinePosition.fromString("TOP"))
        assertEquals(PersonalLinePosition.CENTER, PersonalLinePosition.fromString("center"))
        assertEquals(PersonalLinePosition.BOTTOM, PersonalLinePosition.fromString("Bottom"))
        assertEquals(PersonalLinePosition.CENTER, PersonalLinePosition.fromString("invalid_unknown"))
    }

    @Test
    fun testS_AlignmentParsing() {
        assertEquals(PersonalLineAlignment.LEFT, PersonalLineAlignment.fromString("LEFT"))
        assertEquals(PersonalLineAlignment.CENTER, PersonalLineAlignment.fromString("center"))
        assertEquals(PersonalLineAlignment.RIGHT, PersonalLineAlignment.fromString("Right"))
        assertEquals(PersonalLineAlignment.CENTER, PersonalLineAlignment.fromString("invalid_unknown"))
    }

    @Test
    fun testT_CharacterConstraint120Chars() {
        val normalText = "오늘 해야 할 일을 미루지 말자."
        assertEquals(normalText, PersonalLineConfig.sanitizeText(normalText))

        val longText150 = "A".repeat(150)
        val sanitized = PersonalLineConfig.sanitizeText(longText150)
        assertEquals("Must constrain to maximum 120 characters", 120, sanitized.length)
        assertEquals("A".repeat(120), sanitized)
    }
}
