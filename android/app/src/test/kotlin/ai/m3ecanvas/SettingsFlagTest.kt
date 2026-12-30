package ai.m3ecanvas

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The developer card carries the independence flag on its title row: 72×48dp, its own corner radius,
 * and never on top of the title.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class SettingsFlagTest {

    @get:Rule
    val compose = createComposeRule()

    private fun openSettings(language: String = "en"): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.setLanguage(language)
        m.go(Route.Settings)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        return m
    }

    @Test
    fun theFlagIsDrawnAtSeventyTwoByFortyEight() {
        openSettings()

        val flag = compose.onNodeWithTag("syria-flag")
        flag.performScrollTo()
        val box = flag.getUnclippedBoundsInRoot()
        assertEquals("72dp wide", 72f, box.width.value, 0.6f)
        assertEquals("48dp tall", 48f, box.height.value, 0.6f)
    }

    @Test
    fun theFlagSharesTheTitleRowAndLeavesTheTitleAlone() {
        val m = openSettings()

        val flag = compose.onNodeWithTag("syria-flag")
        flag.performScrollTo()
        val flagBox = flag.getUnclippedBoundsInRoot()
        val title = compose.onAllNodesWithText(m.strings.developerTitle)[0].getUnclippedBoundsInRoot()

        assertTrue("the flag stands on the title row", flagBox.top.value < title.bottom.value + 40f)
        assertTrue(
            "the flag must not cover the title: $flagBox against $title",
            flagBox.right.value <= title.left.value + 0.5f || flagBox.left.value >= title.right.value - 0.5f,
        )
    }

    @Test
    fun inArabicTheFlagIsTheLeftmostThingOnTheRow() {
        val m = openSettings("ar")

        val flag = compose.onNodeWithTag("syria-flag")
        flag.performScrollTo()
        val flagBox = flag.getUnclippedBoundsInRoot()
        val title = compose.onAllNodesWithText(m.strings.developerTitle)[0].getUnclippedBoundsInRoot()
        assertTrue("the flag is left of the title", flagBox.right.value <= title.left.value + 0.5f)
        assertEquals(Lang.Ar, m.lang)
    }
}
