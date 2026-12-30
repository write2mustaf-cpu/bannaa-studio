package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.EventKind
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.ShapeAxis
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

/**
 * The preview is where a person checks a design before building it, so a tap there has to do what
 * the event says: a message appears, a dialog opens, a page changes. Otherwise the preview lies.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class PreviewEventsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun design(action: Action?, long: Action? = null): Doc {
        val home = Frame(id = "home", name = "Home", x = 0, y = 0)
        val next = Frame(id = "next", name = "Next page", x = 500, y = 0)
        return Doc(
            frames = listOf(home, next),
            groups = listOf(
                Group(
                    id = "g", x = 16, y = 200, axis = ShapeAxis.Y,
                    items = listOf(
                        Item(id = "go", kind = Kind.Button, label = "Order", size = 380, action = action, longAction = long),
                    ),
                ),
            ),
        )
    }

    private fun open(doc: Doc): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.openProjectFrom("Events", doc)
        m.go(Route.Preview)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        return m
    }

    @Test
    fun aMessageEventShowsItsTextInThePreview() {
        open(design(Action(kind = EventKind.Message, message = "Saved to your list")))
        compose.onAllNodesWithText("Order").fetchSemanticsNodes().isNotEmpty()
        compose.onAllNodesWithText("Order")[0].performClick()
        compose.waitForIdle()
        assertTrue(
            "the message must appear where the person can read it",
            compose.onAllNodesWithText("Saved to your list").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun aDialogEventOpensARealDialog() {
        open(design(Action(kind = EventKind.Dialog, title = "Delete?", text = "This cannot be undone")))
        compose.onAllNodesWithText("Order")[0].performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Delete?").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("This cannot be undone").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun aNavigateEventMovesToTheNamedPage() {
        open(design(Action(kind = EventKind.Navigate, to = "next")))
        compose.onAllNodesWithText("Order")[0].performClick()
        compose.waitForIdle()
        assertTrue(
            "the control card must name the page the event moved to",
            compose.onAllNodesWithText("Next page").fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
