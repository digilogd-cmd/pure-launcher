package com.pure.launcher.home

import com.pure.launcher.data.model.FavoriteApp
import com.pure.launcher.data.model.FavoriteAppType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesManagementTest {

    @Test
    fun testL_DefaultAssignmentsExist() {
        val slot0 = FavoriteApp.createDefault(0)
        val slot1 = FavoriteApp.createDefault(1)
        val slot2 = FavoriteApp.createDefault(2)
        val slot3 = FavoriteApp.createDefault(3)

        assertEquals("Phone", slot0.name)
        assertEquals(FavoriteAppType.PHONE, slot0.type)

        assertEquals("Chat", slot1.name)
        assertEquals(FavoriteAppType.MESSAGES, slot1.type)

        assertEquals("Camera", slot2.name)
        assertEquals(FavoriteAppType.CAMERA, slot2.type)

        assertEquals("Web", slot3.name)
        assertEquals(FavoriteAppType.BROWSER, slot3.type)

        assertFalse(slot0.isCustom)
        assertFalse(slot1.isCustom)
        assertFalse(slot2.isCustom)
        assertFalse(slot3.isCustom)
    }

    @Test
    fun testM_ReplacementSerializationRoundTrip() {
        val customApp = FavoriteApp(
            slotIndex = 1,
            type = FavoriteAppType.MESSAGES,
            name = "KakaoTalk",
            customPackageName = "com.kakao.talk",
            customActivityName = "com.kakao.talk.activity.SplashActivity",
            customUserSerial = 0L
        )

        val serialized = FavoriteApp.serialize(customApp)
        assertEquals("com.kakao.talk/com.kakao.talk.activity.SplashActivity#0|KakaoTalk", serialized)

        val restored = FavoriteApp.deserialize(1, serialized)
        assertEquals(customApp.name, restored.name)
        assertEquals(customApp.customPackageName, restored.customPackageName)
        assertEquals(customApp.customActivityName, restored.customActivityName)
        assertEquals(customApp.customUserSerial, restored.customUserSerial)
        assertEquals(FavoriteAppType.MESSAGES, restored.type) // Geometry preserved!
        assertTrue(restored.isCustom)
    }

    @Test
    fun testN_ProfileAwareSelectedIdentityRestores() {
        val workApp = FavoriteApp(
            slotIndex = 0,
            type = FavoriteAppType.PHONE,
            name = "Work Phone",
            customPackageName = "com.google.android.dialer",
            customActivityName = "com.android.dialer.main.impl.MainActivity",
            customUserSerial = 10001L // Work Profile user serial
        )

        val serialized = FavoriteApp.serialize(workApp)
        val restored = FavoriteApp.deserialize(0, serialized)

        assertEquals(10001L, restored.customUserSerial)
        assertEquals("com.google.android.dialer", restored.customPackageName)
        assertEquals("Work Phone", restored.name)
    }

    @Test
    fun testO_CorruptedOrMissingAssignmentSafeFallback() {
        // Null or blank falls back to default safely without crash
        val fallbackNull = FavoriteApp.deserialize(2, null)
        assertNotNull(fallbackNull)
        assertEquals("Camera", fallbackNull.name)
        assertFalse(fallbackNull.isCustom)

        // Invalid formatted string falls back to default safely
        val fallbackCorrupt = FavoriteApp.deserialize(3, "corrupted_non_slash_string")
        assertNotNull(fallbackCorrupt)
        assertEquals("Web", fallbackCorrupt.name)
        assertFalse(fallbackCorrupt.isCustom)
    }
}
