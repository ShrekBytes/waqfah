package dev.shrekbytes.waqfah

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.shrekbytes.waqfah.ui.components.PermissionToggleRow
import dev.shrekbytes.waqfah.ui.components.SettingsToggleRow
import dev.shrekbytes.waqfah.ui.theme.WaqfahTheme
import org.junit.Rule
import org.junit.Test

// A settings switch must be announced with its title. The title and the switch
// have to be one node for that, and nothing on screen changes when they are not.
class SettingsRowAccessibilityInstrumentedTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val isSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)

    @Test
    fun toggleRow_isOneSwitchNamedByItsTitle() {
        composeTestRule.setContent {
            WaqfahTheme { SettingsToggleRow("Title", "Subtitle", checked = true, onToggle = { }) }
        }

        composeTestRule.onNodeWithText("Title").assert(isSwitch).assertIsOn()
        composeTestRule.onAllNodes(isToggleable()).assertCountEquals(1)
    }

    @Test
    fun permissionRow_isOneSwitchNamedByItsTitle() {
        composeTestRule.setContent {
            WaqfahTheme { PermissionToggleRow("Title", "Subtitle", granted = true, onOpenSettings = { }) }
        }

        composeTestRule.onNodeWithText("Title").assert(isSwitch).assertIsOn()
        composeTestRule.onAllNodes(isToggleable()).assertCountEquals(1)
    }
}
