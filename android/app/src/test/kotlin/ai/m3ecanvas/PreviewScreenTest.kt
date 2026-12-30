package ai.m3ecanvas

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The preview is the design as a person would hold it: it scrolls, its chips choose, its timer runs. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class PreviewScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun openPreview(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Preview)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        return m
    }

    private fun top(label: String): Float =
        compose.onAllNodesWithText(label)[0].fetchSemanticsNode().boundsInRoot.top

    @Test
    fun theLongScreenScrolls() {
        openPreview()
        val before = top("Overnight oats")
        compose.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        compose.waitForIdle()
        val after = top("Overnight oats")
        assertTrue("swiping must move the content, $before then $after", after < before - 10f)
    }

    @Test
    fun aChipChoosesAndStays() {
        openPreview()
        compose.onNode(hasText("Quick")).performClick()
        compose.waitForIdle()
        compose.onNode(hasText("Quick")).assertIsSelected()
        assertTrue(
            "choosing a filter must not leave the screen",
            compose.onAllNodesWithText("What's for dinner").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    private fun openCooking() {
        openPreview()
        compose.onAllNodesWithText("New recipe")[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Start cooking")[0].performClick()
        compose.waitForIdle()
    }

    private fun shown(label: String) = compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theTimerCountsPausesAndResets() {
        openCooking()
        assertTrue("the timer must start at the value the design carries", shown("04:32"))

        compose.mainClock.advanceTimeBy(1_200)
        compose.waitForIdle()
        assertTrue("the timer must count down", shown("04:31"))

        compose.onAllNodesWithContentDescription("pause")[0].performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(3_000)
        compose.waitForIdle()
        assertTrue("a paused timer must hold its value", shown("04:31"))

        compose.onAllNodesWithContentDescription("refresh")[0].performClick()
        compose.waitForIdle()
        assertTrue("reset must return to the start", shown("04:32"))
    }
}
