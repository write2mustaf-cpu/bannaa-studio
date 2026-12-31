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
}
