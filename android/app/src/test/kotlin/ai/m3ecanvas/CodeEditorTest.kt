package ai.m3ecanvas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The editor as a person uses it: the project opens as files, a file can be picked, typed into and is
 * saved by itself, a search finds and replaces, and undo takes the typing back.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class CodeEditorTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Code)
        return m
    }

    private fun waitForFiles(tag: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("design.json").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertExists()
    }

    @Test
    fun theProjectOpensAsFilesWithTheDesignFirst() {
        val m = model()
        compose.setContent { M3EApp(m) }
        waitForFiles("code-field")

        assertTrue(
            "the design is a tab of its own",
            compose.onAllNodesWithText("design.json").fetchSemanticsNodes().isNotEmpty(),
        )
        val text = compose.onNodeWithTag("code-field").fetchSemanticsNode()
        assertTrue("the design's own text is in the field", text.config.toString().contains("title"))
    }

    @Test
    fun aKotlinFileOpensFromTheTreeAndIsSavedByItself() {
        val m = model()
        compose.setContent { M3EApp(m) }
        waitForFiles("code-field")

        compose.onNodeWithContentDescription(m.strings.files).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("MainActivity.kt").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("code-field").performClick()
        compose.onNodeWithTag("code-field").performTextInput("\n// handwritten")
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()

        val path = "app/src/main/kotlin/ai/m3ecanvas/design/MainActivity.kt"
        compose.waitUntil(10_000) {
            m.workspace()?.read(path)?.contains("// handwritten") == true
        }
        assertTrue(m.workspace()!!.read(path)!!.contains("// handwritten"))
    }

    @Test
    fun undoTakesTheTypingBack() {
        val m = model()
        compose.setContent { M3EApp(m) }
        waitForFiles("code-field")

        compose.onNodeWithContentDescription(m.strings.files).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("MainActivity.kt").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("code-field").performClick()
        compose.onNodeWithTag("code-field").performTextInput("\n// undo me")
        compose.waitForIdle()

        compose.onNodeWithContentDescription(m.strings.undo).performClick()
        compose.waitForIdle()

        val shown = compose.onNodeWithTag("code-field").fetchSemanticsNode().config.toString()
        assertFalse("undo removed the typing", shown.contains("// undo me"))
    }

    @Test
    fun theEditorFitsASmallPhone() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w320dp-h640dp-xhdpi")
        val m = model()
        compose.setContent { M3EApp(m) }
        waitForFiles("code-field")

        compose.onNodeWithTag("code-field").assertExists()
        assertTrue(
            "the files button is still reachable on the narrowest phone",
            compose.onAllNodesWithContentDescription(m.strings.files).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun aWideWindowShowsTheTreeBesideTheEditor() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w892dp-h412dp-xhdpi")
        val m = model()
        compose.setContent { M3EApp(m) }
        waitForFiles("code-field")

        assertTrue(
            "the tree is on screen, not behind a sheet",
            compose.onAllNodesWithText("MainActivity.kt").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            "and the sheet button is gone",
            compose.onAllNodesWithContentDescription(m.strings.files).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun findAndReplaceAllChangeTheText() {
        val m = model()
        compose.setContent { M3EApp(m) }
        waitForFiles("code-field")

        compose.onNodeWithContentDescription(m.strings.files).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("MainActivity.kt").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onNodeWithContentDescription(m.strings.search).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("find-field").performTextReplacement("setContent")
        compose.waitForIdle()
        assertTrue(
            "a match is found",
            compose.onAllNodesWithText(m.strings.noMatches).fetchSemanticsNodes().isEmpty(),
        )

        compose.onNodeWithTag("replace-field").performTextReplacement("setContentView")
        compose.onNodeWithText(m.strings.replaceAllAction).performClick()
        compose.waitForIdle()

        val shown = compose.onNodeWithTag("code-field").fetchSemanticsNode().config.toString()
        assertTrue("the replacement landed", shown.contains("setContentView"))
    }
}
