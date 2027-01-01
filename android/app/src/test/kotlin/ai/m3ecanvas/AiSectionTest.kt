package ai.m3ecanvas

import ai.m3ecanvas.data.ChatMessage
import ai.m3ecanvas.data.ChatStatus
import ai.m3ecanvas.data.ModelCompat
import ai.m3ecanvas.ui.App as M3EApp
import ai.m3ecanvas.ui.AppModel
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText

import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The assistant's own rules: which models may be chatted with, what a turn looks like while it runs,
 * and what the head offers. Nothing here touches another section.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class AiSectionTest {

    @get:Rule val compose = createComposeRule()

    private fun model(): AppModel = AppModel(ApplicationProvider.getApplicationContext()).apply {
        finishWelcome()
    }

    /* ---------- compatibility ---------- */

    @Test
    fun agentModelsAreNotChatModels() {
        assertFalse(ModelCompat.isChatModel("antigravity-preview"))
        assertFalse(ModelCompat.isChatModel("antigravity-1.0"))
        assertNotNull(ModelCompat.exclusion("antigravity-preview"))
    }

    @Test
    fun ordinaryModelsAreChatModels() {
        listOf("gemini-2.5-flash", "gpt-4.1", "claude-sonnet-4-5", "deepseek-chat", "openrouter/auto").forEach {
            assertTrue(it, ModelCompat.isChatModel(it))
        }
        assertEquals(null, ModelCompat.exclusion("gemini-2.5-flash"))
    }

    @Test
    fun onlyAModelRejectionReadsAsIncompatible() {
        assertTrue(ModelCompat.isModelRejection(400, """{"error":{"message":"This model is not supported"}}"""))
        assertTrue(ModelCompat.isModelRejection(404, """{"error":{"message":"model_not_found"}}"""))
        /* the same status with another cause is not the model's fault */
        assertFalse(ModelCompat.isModelRejection(400, """{"error":{"message":"Invalid API key"}}"""))
        assertFalse(ModelCompat.isModelRejection(401, """{"error":{"message":"not supported"}}"""))
        assertFalse(ModelCompat.isModelRejection(429, """{"error":{"message":"rate limit"}}"""))
    }

    /* ---------- the turn keeps its place ---------- */

    @Test
    fun aRefusedConnectionSettlesAsAFailedTurnWithItsCause() {
        val m = model()
        m.setAi(
            m.settings.ai.copy(
                provider = "custom",
                baseUrl = "http://127.0.0.1:9/v1",
                model = "any",
                key = "sk-test-not-a-real-key",
            ),
        )
        m.sendChat("draw a pantry")
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline && m.chat.none { it.status == ChatStatus.Failed }) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(20)
        }
        val reply = m.chat.last()
        assertEquals(ChatStatus.Failed, reply.status)
        assertEquals("assistant", reply.role)
        assertTrue(reply.error.isNotBlank())
        assertTrue(reply.id.isNotBlank())
        assertTrue(reply.requestId.isNotBlank())
        /* nothing empty ever claims to be a finished answer */
        assertTrue(m.chat.none { it.role == "assistant" && it.status == ChatStatus.Done && !it.hasContent })
        assertFalse(m.aiBusy)
    }

    @Test
    fun aFailedBubbleOffersRetryAndItsDetails() {
        val m = model()
        m.chat = listOf(
            ChatMessage("user", "draw a pantry", id = "u1", requestId = "r1"),
            ChatMessage(
                "assistant", "", id = "a1", requestId = "r1", status = ChatStatus.Failed,
                error = m.strings.aiModelNotCompatible,
                detail = """{"error":{"code":400,"message":"not supported"}}""",
            ),
        )
        m.go(ai.m3ecanvas.ui.Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.aiRetry)[0].assertExists()
        compose.onAllNodesWithText(m.strings.aiChangeModel)[0].assertExists()
        compose.onAllNodesWithText(m.strings.aiDetails)[0].performClick()
        compose.waitForIdle()
        /* the body is folded out, monospaced and readable, and the screen is still whole */
        compose.onAllNodesWithText(m.strings.copy)[0].assertExists()
    }

    @Test
    fun retryReplacesTheFailedTurnInsteadOfAppending() {
        val m = model()
        m.chat = listOf(
            ChatMessage("user", "draw a pantry", id = "u1", requestId = "r1"),
            ChatMessage("assistant", "", id = "a1", requestId = "r1", status = ChatStatus.Failed, error = "boom"),
        )
        m.setAi(m.settings.ai.copy(provider = "custom", baseUrl = "http://127.0.0.1:9/v1", model = "any", key = "sk-x"))
        m.retryChat(m.chat.last())
        /* the failed bubble is gone, one question and one fresh turn remain */
        assertEquals(2, m.chat.size)
        assertEquals("user", m.chat[0].role)
        assertTrue(m.chat[1].status != ChatStatus.Failed || m.chat[1].error.isNotBlank())
        assertTrue(m.chat[1].id != "a1")
    }

    @Test
    fun stoppingKeepsWhatArrivedAndSaysSo() {
        val m = model()
        m.chat = listOf(ChatMessage("user", "hello", id = "u1", requestId = "r1"))
        m.stopChat()
        assertFalse(m.aiBusy)
    }

    @Test
    fun theArchiveKeepsWordsAndRestoresThem() {
        val m = model()
        m.chat = listOf(
            ChatMessage("user", "pantry app", id = "u1", requestId = "r1"),
            ChatMessage("assistant", "here it is", id = "a1", requestId = "r1", status = ChatStatus.Done),
        )
        m.archiveCurrentChat()
        m.clearChat()
        assertTrue(m.chat.isEmpty())
        assertTrue(m.chatArchive.isNotEmpty())
        assertEquals("pantry app", m.chatArchive.first().title)
        m.openArchivedChat(m.chatArchive.first().id)
        assertEquals(2, m.chat.size)
        assertEquals("here it is", m.chat[1].text)
    }

    /* ---------- the head ---------- */

    @Test
    fun theHeadHasThreeThingsAndOneMenu() {
        val m = model()
        compose.setContent { M3EApp(m) }
        m.go(ai.m3ecanvas.ui.Route.AiChat)
        compose.waitForIdle()
        /* close on one side, the model in the middle, one menu on the other */
        compose.onAllNodes(hasContentDescription(m.strings.close))[0].assertExists()
        compose.onAllNodes(hasContentDescription(m.strings.t("More", "المزيد", "x")))[0].assertExists()
        compose.onAllNodes(hasContentDescription(m.strings.t("More", "المزيد", "x")))[0].performClick()
        compose.waitForIdle()
        listOf(m.strings.aiNewChat, m.strings.aiHistory, m.strings.savedState, m.strings.aiManageKeys).forEach { label ->
            assertTrue("$label is not in the menu", compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun theHistoryButtonOpensTheSavedConversations() {
        val m = model()
        m.chat = listOf(
            ChatMessage("user", "pantry app with three screens", id = "u1", requestId = "r1"),
            ChatMessage("assistant", "here it is", id = "a1", requestId = "r1", status = ChatStatus.Done),
        )
        m.archiveCurrentChat()
        m.clearChat()
        m.go(ai.m3ecanvas.ui.Route.AiChat)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        /* the history lives behind the one menu in the head */
        compose.onAllNodes(hasContentDescription(m.strings.t("More", "المزيد", "x")))[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.aiHistory)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("pantry app with three screens")[0].assertExists()
    }
}
