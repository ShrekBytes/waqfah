package dev.shrekbytes.waqfah

import dev.shrekbytes.waqfah.ui.navigation.About
import dev.shrekbytes.waqfah.ui.navigation.BookmarksList
import dev.shrekbytes.waqfah.ui.navigation.Main
import dev.shrekbytes.waqfah.ui.navigation.PrivacyPolicy
import dev.shrekbytes.waqfah.ui.navigation.WaqfahDestination
import dev.shrekbytes.waqfah.ui.navigation.popFrom
import org.junit.Assert.assertEquals
import org.junit.Test

class BackStackPopTest {
    // The historical crash: two taps on a saved ayah popped the list and then
    // Main, and NavDisplay throws on an empty stack.
    @Test
    fun doublePop_leavesTheScreenUnderneath() {
        val stack = mutableListOf<WaqfahDestination>(Main(), BookmarksList)
        stack.popFrom(BookmarksList)
        stack.popFrom(BookmarksList)
        assertEquals(listOf<WaqfahDestination>(Main()), stack)
    }

    @Test
    fun doublePop_deeperInTheStack_doesNotSkipALevel() {
        val stack = mutableListOf(Main(), About, PrivacyPolicy)
        stack.popFrom(PrivacyPolicy)
        stack.popFrom(PrivacyPolicy)
        assertEquals(listOf(Main(), About), stack)
    }

    @Test
    fun popFromTheOnlyScreen_doesNothing() {
        val stack = mutableListOf<WaqfahDestination>(Main())
        stack.popFrom(Main())
        assertEquals(listOf<WaqfahDestination>(Main()), stack)
    }
}
