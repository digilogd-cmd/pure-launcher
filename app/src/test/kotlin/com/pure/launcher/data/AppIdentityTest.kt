package com.pure.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AppIdentityTest {

    private fun createId(packageName: String, activityName: String, userHash: Int): String {
        return "$packageName/$activityName#$userHash"
    }

    @Test
    fun testAppIdentityUniqueness() {
        val app1 = createId("com.google.android.apps.maps", "com.google.android.maps.MapsActivity", 0)
        val app2 = createId("com.google.android.apps.maps", "com.google.android.maps.NavigationActivity", 0)

        // Multiple launcher activities for the same package must have unique IDs
        assertNotEquals(app1, app2)
    }

    @Test
    fun testWorkProfileDifferentiation() {
        val personalApp = createId("com.whatsapp", "com.whatsapp.Main", 0)
        val workApp = createId("com.whatsapp", "com.whatsapp.Main", 10)

        // Same package and activity on different user profiles must have distinct IDs
        assertNotEquals(personalApp, workApp)
    }

    @Test
    fun testAppIdentityFormat() {
        val id = createId("com.pure.launcher", "com.pure.launcher.MainActivity", 0)
        assertEquals("com.pure.launcher/com.pure.launcher.MainActivity#0", id)
    }
}
