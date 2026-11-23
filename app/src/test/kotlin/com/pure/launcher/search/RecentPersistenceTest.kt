package com.pure.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentPersistenceTest {

    private fun addRecent(currentList: List<String>, newItem: String, max: Int = 5): List<String> {
        val list = currentList.toMutableList()
        list.remove(newItem)
        list.add(0, newItem)
        return list.take(max)
    }

    @Test
    fun testRecentOrderingAndLimit() {
        var recents = emptyList<String>()

        recents = addRecent(recents, "app1")
        recents = addRecent(recents, "app2")
        recents = addRecent(recents, "app3")
        recents = addRecent(recents, "app4")
        recents = addRecent(recents, "app5")
        recents = addRecent(recents, "app6") // Should drop app1

        assertEquals(5, recents.size)
        assertEquals(listOf("app6", "app5", "app4", "app3", "app2"), recents)
    }

    @Test
    fun testRePromotingExistingRecentApp() {
        var recents = listOf("app3", "app2", "app1")

        // Relaunching app1 moves it to front without duplicates
        recents = addRecent(recents, "app1")

        assertEquals(3, recents.size)
        assertEquals(listOf("app1", "app3", "app2"), recents)
    }
}
