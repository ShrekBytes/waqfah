package dev.shrekbytes.waqfah

import dev.shrekbytes.waqfah.detection.DeclaredActivity
import dev.shrekbytes.waqfah.detection.indirectEntryClassNames
import org.junit.Assert.assertEquals
import org.junit.Test

class IndirectEntryClassesTest {
    private fun activity(name: String, target: String? = null) = DeclaredActivity(name, target)

    // The historical bug: the launcher is an alias of the class that also
    // accepts shares. Usage events report the target, so exempting only the
    // alias made every launcher open of the app an "indirect entry".
    @Test
    fun aliasLauncher_exemptsItsTarget() {
        assertEquals(
            emptySet<String>(),
            indirectEntryClassNames(
                handlers = listOf(activity("app.LaunchActivity")),
                launchers = listOf(activity("app.DefaultIcon", target = "app.LaunchActivity")),
            ),
        )
    }

    @Test
    fun plainLauncher_isExempt_andSeparateShareTargetIsNot() {
        assertEquals(
            setOf("app.ShareActivity"),
            indirectEntryClassNames(
                handlers = listOf(activity("app.MainActivity"), activity("app.ShareActivity")),
                launchers = listOf(activity("app.MainActivity")),
            ),
        )
    }

    @Test
    fun everyLauncherOfThePackage_isExempt() {
        assertEquals(
            emptySet<String>(),
            indirectEntryClassNames(
                handlers = listOf(activity("app.One"), activity("app.Two")),
                launchers = listOf(activity("app.One"), activity("app.IconTwo", target = "app.Two")),
            ),
        )
    }
}
