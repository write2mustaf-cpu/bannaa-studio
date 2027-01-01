package ai.m3ecanvas

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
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
 * The designer's top row: the exit sits beside the overflow, not inside it, and the overflow holds
 * three ways out and nothing else.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class DesignerBarTest {

    @get:Rule
    val compose = createComposeRule()

    private fun open(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        m.go(Route.Designer)
        compose.waitForIdle()
        return m
    }

    @Test
    fun theExitIsItsOwnButtonInTheTopRow() {
        val m = open()

        val exit = compose.onNodeWithTag("designer-exit")
        exit.assertWidthIsAtLeast(48.dp)
        exit.assertHeightIsAtLeast(48.dp)
        exit.performClick()

        assertEquals("the exit returns to the library", Route.Projects, m.route)
    }

    @Test
    fun theExitSavesWhatWasChanged() {
        val m = open()
        m.updateFrame(m.doc!!.frames.first().id) { it.copy(name = "Dinner") }
        compose.waitForIdle()

        compose.onNodeWithTag("designer-exit").performClick()

        val stored = m.store.doc(m.meta!!.id)!!
        assertEquals("Dinner", stored.frames.first().name)
    }

    @Test
    fun theOverflowHoldsThreeWaysOutAndNothingElse() {
        open()

        compose.onNodeWithTag("designer-more").performClick()
        compose.waitForIdle()

        val s = ai.m3ecanvas.core.Strings(Lang.En)
        fun inMenu(label: String) =
            compose.onAllNodes(hasText(label) and hasAnyAncestor(isPopup())).fetchSemanticsNodes()

        listOf(s.projects, s.export, s.codeEditor).forEach { label ->
            assertTrue("$label must be in the menu", inMenu(label).isNotEmpty())
        }
        assertEquals(
            "three rows and no more",
            3,
            compose.onAllNodes(hasClickAction() and hasAnyAncestor(isPopup())).fetchSemanticsNodes().size,
        )
        listOf(s.theme, s.rename, s.addScreen, s.preview, s.tidy, s.undoTidy, s.clearCanvasLabel, s.settings).forEach { gone ->
            assertTrue("$gone must be gone", inMenu(gone).isEmpty())
        }
    }

    @Test
    fun theOverflowIsTheSameCircleAsTheExit() {
        open()

        val more = compose.onNodeWithTag("designer-more")
        more.assertWidthIsAtLeast(48.dp)
        more.assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription(ai.m3ecanvas.core.Strings(Lang.En).exit).assertWidthIsAtLeast(48.dp)
    }

    private fun box(desc: String) = compose.onNodeWithContentDescription(desc).getUnclippedBoundsInRoot()

    /** the row must not overlap, whichever way it is read */
    private fun assertNoOverlap(order: List<androidx.compose.ui.unit.DpRect>) {
        order.zipWithNext().forEach { (a, b) ->
            assertTrue("these two touch or overlap: $a then $b", a.right.value <= b.left.value + 0.5f)
        }
    }

    @Test
    fun theExitStandsAloneAtTheRightEdgeInArabic() {
        val m = open()
        m.setLanguage("ar")
        compose.waitForIdle()
        val s = m.strings

        val exit = compose.onNodeWithTag("designer-exit").getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertEquals("12dp from the right edge", 12f, (root.right - exit.right).value, 1f)

        /* read from the left: more, download, play, redo, undo, then the exit on its own */
        val order = listOf(
            compose.onNodeWithTag("designer-more").getUnclippedBoundsInRoot(),
            box(s.buildApk),
            box(s.preview),
            box(s.redo),
            box(s.undo),
            exit,
        )
        assertNoOverlap(order)
        assertTrue("the tools leave a gap before the exit", order[4].right.value < order[5].left.value - 8f)
    }

    @Test
    fun theExitStandsAtTheRightEdgeInEnglish() {
        val m = open()
        val s = m.strings

        val exit = compose.onNodeWithTag("designer-exit").getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertEquals("12dp from the right edge", 12f, (root.right - exit.right).value, 1f)

        val order = listOf(
            box(s.undo),
            box(s.redo),
            box(s.preview),
            box(s.buildApk),
            compose.onNodeWithTag("designer-more").getUnclippedBoundsInRoot(),
            exit,
        )
        assertNoOverlap(order)
    }
}
