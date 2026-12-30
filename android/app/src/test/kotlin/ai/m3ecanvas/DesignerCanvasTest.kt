package ai.m3ecanvas

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.canvas.designBounds
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The canvas at the narrowest phone width: one zoom control, and a fit that really fits the design
 * instead of a guessed percentage.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w320dp-h640dp-mdpi")
class DesignerCanvasTest {

    @get:Rule
    val compose = createComposeRule()

    private fun open(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        return m
    }

    private fun percent(): Int {
        val label = compose.onAllNodesWithText("%", substring = true).fetchSemanticsNodes()
        val text = label.first().config.toString()
        return Regex("(\\d+)%").find(text)?.groupValues?.get(1)?.toInt() ?: -1
    }

    @Test
    fun thereIsOnlyOneZoomCluster() {
        open()
        val buttons = compose.onAllNodes(hasClickAction() and hasContentDescription("oom out", substring = true))
            .fetchSemanticsNodes()
        assertEquals("zoom out must exist once, not in two floating clusters", 1, buttons.size)
    }

    @Test
    fun fitShowsTheWholeDesign() {
        val m = open()
        val bounds = designBounds(m.doc!!)
        val designW = (bounds.r - bounds.l).toFloat()

        compose.onAllNodesWithContentDescription("Fit").fetchSemanticsNodes().takeIf { it.isNotEmpty() }
            ?.let { compose.onAllNodesWithContentDescription("Fit")[0].performClick() }
            ?: compose.onAllNodesWithContentDescription("fit")[0].performClick()
        compose.waitForIdle()

        /* 320dp of viewport, 16dp of margin on each side */
        val expected = (320f - 32f) / designW
        val shown = percent() / 100f
        assertTrue(
            "fit must show the design at about ${(expected * 100).toInt()}%, not $shown",
            kotlin.math.abs(shown - expected) <= 0.03f,
        )
    }
}
