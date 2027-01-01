package ai.m3ecanvas

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.App as M3EApp
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** renders the screens a person sees, so a change can be looked at and not only asserted */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class ScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shoot(name: String) {
        ShadowLooper.idleMainLooper()
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("/tmp/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun designerTopBar() {
        val model = AppModel(ApplicationProvider.getApplicationContext())
        model.finishWelcome()
        model.openProjectFrom("Shots", PantryFixture.design(Lang.En))
        compose.activity.setContent { M3EApp(model) }
        compose.waitForIdle()
        shoot("01-designer")
        compose.onAllNodesWithText(model.strings.parts)[0].performClick()
        compose.waitForIdle()
        shoot("02-parts-sheet")
    }

    @Test
    fun conversation() {
        val model = AppModel(ApplicationProvider.getApplicationContext())
        model.finishWelcome()
        model.openProjectFrom("Shots", PantryFixture.design(Lang.En))
        model.chatDraft = "Make the recipe page warmer"
        compose.activity.setContent { M3EApp(model) }
        compose.waitForIdle()
        compose.onAllNodesWithText(model.strings.ai)[0].performClick()
        compose.waitForIdle()
        shoot("03-ai-full")
    }

    /** the assistant's head in the light, the same in the dark, a failed turn, and the provider list */
    @Test
    fun assistantStates() {
        val model = AppModel(ApplicationProvider.getApplicationContext())
        model.finishWelcome()
        model.openProjectFrom("Shots", PantryFixture.design(Lang.En))
        model.chat = listOf(
            ai.m3ecanvas.data.ChatMessage("user", "Add a pantry screen", id = "u1", requestId = "r1"),
            ai.m3ecanvas.data.ChatMessage(
                "assistant", "", id = "a1", requestId = "r1",
                status = ai.m3ecanvas.data.ChatStatus.Failed,
                error = model.strings.aiModelNotCompatible,
                detail = """{"error":{"code":400,"message":"This model does not support chat"}}""",
            ),
        )
        model.go(ai.m3ecanvas.ui.Route.AiChat)
        compose.activity.setContent { M3EApp(model) }
        compose.waitForIdle()
        shoot("04-ai-failed-light")

        compose.onAllNodesWithText(model.strings.aiDetails)[0].performClick()
        compose.waitForIdle()
        shoot("05-ai-details-light")

        model.setDarkMode("dark")
        compose.waitForIdle()
        shoot("06-ai-details-dark")

        model.setDarkMode("light")
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription(model.strings.t("More", "المزيد", "x")))[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(model.strings.aiHistory)[0].performClick()
        compose.waitForIdle()
        shoot("07-ai-history")
    }
}
