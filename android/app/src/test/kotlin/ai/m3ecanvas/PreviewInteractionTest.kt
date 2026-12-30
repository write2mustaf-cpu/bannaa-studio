package ai.m3ecanvas

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextInput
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

/** The preview is what the design will feel like, so its search bar has to take text like the app's. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class PreviewInteractionTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun thePreviewSearchBarTakesTextAndKeepsIt() {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Preview)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        val field = compose.onAllNodes(hasSetTextAction())[0]
        field.performTextInput("pasta")
        compose.waitForIdle()

        val config = field.fetchSemanticsNode().config
        val shown = config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.EditableText) { null }?.text
        org.junit.Assert.assertEquals("the field must show the typed text", "pasta", shown)
        org.junit.Assert.assertTrue(
            "the typed text must survive a recomposition",
            compose.onAllNodesWithText("pasta").fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
