package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import ai.m3ecanvas.ui.screens.Block
import ai.m3ecanvas.ui.screens.splitReply
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The redesign, item by item: the editor's flat bar, its tabs, the path, the direction of the code,
 * the panel behind the button, and the assistant as a screen of its own.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class RedesignTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(ar: Boolean = true): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        if (ar) m.setLanguage("ar")
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(if (ar) Lang.Ar else Lang.En))
        return m
    }

    private fun openEditor(m: AppModel) {
        m.go(Route.Code)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("code-field").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theCodeIsLeftToRightEvenInArabic() {
        val m = model()
        openEditor(m)
        assertEquals(m.lang, Lang.Ar)
        val area = compose.onNodeWithTag("code-area").fetchSemanticsNode()
        assertEquals(
            "the code area keeps its own left-to-right direction inside an Arabic window",
            LayoutDirection.Ltr,
            area.layoutInfo.layoutDirection,
        )
    }

    @Test
    fun thePathBarNamesWhereTheFileLives() {
        val m = model()
        openEditor(m)
        assertTrue(compose.onAllNodesWithText("app").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("design.json").fetchSemanticsNodes().isNotEmpty())
        /* and the two views are one tap apart */
        assertTrue(compose.onAllNodesWithText(m.strings.codeLabel).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText(m.strings.design).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun everyOpenFileIsATabAndTheArrowListsThemAll() {
        val m = model()
        openEditor(m)
        compose.onNodeWithContentDescription(m.strings.files).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("MainActivity.kt").performScrollTo().performClick()
        compose.waitForIdle()

        assertTrue("the design is still a tab", compose.onAllNodesWithText("design.json").fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            "and the file just opened is one too",
            compose.onAllNodesWithText("MainActivity.kt").fetchSemanticsNodes().isNotEmpty(),
        )

        compose.onNodeWithContentDescription(m.strings.allOpenFiles).performClick()
        compose.waitForIdle()
        assertTrue(
            "the arrow opens the list of everything open",
            compose.onAllNodesWithText("MainActivity.kt").fetchSemanticsNodes().size >= 2,
        )
    }

    @Test
    fun thePanelHoldsTheThreeTabsAndTheProjectHead() {
        val m = model()
        openEditor(m)
        compose.onNodeWithContentDescription(m.strings.files).performClick()
        compose.waitForIdle()

        assertTrue(compose.onAllNodesWithText(m.strings.files).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText(m.strings.search).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText(m.strings.codeLabel).fetchSemanticsNodes().isNotEmpty())
        assertTrue("the project's name heads the panel", compose.onAllNodesWithText("Pantry").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun searchInThePanelStillFindsAndReplaces() {
        val m = model()
        openEditor(m)
        compose.onNodeWithContentDescription(m.strings.search).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("find-field").performTextReplacement("\"title\"")
        compose.waitForIdle()
        assertTrue(
            "a match is found in the open file",
            compose.onAllNodesWithText(m.strings.noMatches).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun theAssistantIsItsOwnScreenWithNothingBehindIt() {
        val m = model()
        m.go(Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        assertTrue(compose.onAllNodesWithText(m.strings.aiTitle).fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            compose.onAllNodesWithText(m.strings.t("What shall we build today?", "ماذا نبني اليوم؟", "x"))
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            "the editor is not drawn behind the conversation",
            compose.onAllNodesWithTag("code-field").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun withoutAKeyTheScreenAsksForOneAndTheButtonLeadsToSettings() {
        val m = model()
        m.setAi(m.settings.ai.copy(key = ""))
        m.go(Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        /* no key, and still one sentence: the keys are behind the menu now */
        assertTrue(
            compose.onAllNodesWithText(m.strings.t("What shall we build today?", "ماذا نبني اليوم؟", "x"))
                .fetchSemanticsNodes().isNotEmpty(),
        )
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(m.strings.t("More", "المزيد", "x")))[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText(m.strings.aiManageKeys).performClick()
        compose.waitForIdle()
        assertEquals(Route.Settings, m.route)
    }

    @Test
    fun withAKeyTheEmptyScreenIsOneSentence() {
        val m = model()
        m.setAi(m.settings.ai.copy(key = "test-key", model = "gpt-4o-mini"))
        m.go(Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        assertTrue(
            "the empty conversation says one sentence",
            compose.onAllNodesWithText(m.strings.t("What shall we build today?", "ماذا نبني اليوم؟", "x"))
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            "the suggestions are gone",
            compose.onAllNodesWithText(m.strings.t("Design a recipes app with three screens", "صمّم تطبيق وصفات بثلاث شاشات", "x"))
                .fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(compose.onAllNodesWithText(m.strings.aiAddKeyToStart).fetchSemanticsNodes().isEmpty())
        assertTrue("the model in use is named under the title", compose.onAllNodesWithText("gpt-4o-mini").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun theAskToggleIsGone() {
        val m = model()
        m.go(Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        /* a question is recognised by its answer now, not by a switch */
        assertTrue(
            "the ask toggle is still on screen",
            compose.onAllNodesWithText(m.strings.aiAskMode).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    @Config(sdk = [29], qualifiers = "w320dp-h640dp-xhdpi")
    fun theAssistantFitsTheSmallestPhone() {
        val m = model()
        m.go(Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        assertTrue(compose.onAllNodesWithText(m.strings.aiTitle).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithTag("chat-input").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithContentDescription(m.strings.close).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(sdk = [29], qualifiers = "w360dp-h640dp-xhdpi")
    fun theEditorFitsA360Phone() {
        val m = model()
        openEditor(m)
        assertTrue(compose.onAllNodesWithTag("code-field").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithContentDescription(m.strings.files).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithContentDescription(m.strings.save).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithContentDescription(m.strings.preview).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun theAssistantSettingsAreWhereTheyWere() {
        val m = model()
        m.go(Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(m.strings.t("More", "المزيد", "x")))[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText(m.strings.aiManageKeys).performClick()
        compose.waitForIdle()
        assertEquals(Route.Settings, m.route)
        assertTrue(
            "the settings screen still carries the assistant's own section",
            compose.onAllNodesWithText(m.strings.aiSectionBody).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun aReplyIsSplitIntoProseAndCode() {
        val blocks = splitReply("Here is the file:\n```json\n{\"a\": 1}\n```\nand that is all.")
        assertEquals(3, blocks.size)
        assertTrue((blocks[0] as Block.Prose).text.startsWith("Here is the file"))
        assertEquals("json", (blocks[1] as Block.Code).language)
        assertEquals("{\"a\": 1}", (blocks[1] as Block.Code).code)
        assertTrue((blocks[2] as Block.Prose).text.startsWith("and that is all"))
    }

    @Test
    fun anUnclosedFenceStillKeepsTheCode() {
        val blocks = splitReply("```kotlin\nval a = 1")
        assertEquals(1, blocks.size)
        assertEquals("kotlin", (blocks[0] as Block.Code).language)
        assertEquals("val a = 1", (blocks[0] as Block.Code).code)
    }
}
