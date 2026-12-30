package ai.m3ecanvas

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.data.AiSettings
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import androidx.compose.ui.test.hasClickAction
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A hand that presses twice, a phone that turns, and a screen that is opened again: none of them
 * may duplicate work or lose the design.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class RobustnessTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        return m
    }

    @Test
    fun aSecondSendWhileTheAssistantIsThinkingIsIgnored() {
        val m = model()
        /* an endpoint that refuses at once: the answer never arrives, which is what a slow model looks like */
        m.setAi(AiSettings(provider = "custom", baseUrl = "http://127.0.0.1:1/v1", model = "local", key = "k"))

        m.sendChat("first")
        assertTrue("the assistant is busy after the first send", m.aiBusy)
        m.sendChat("second")

        assertEquals("one question in the transcript", 1, m.chat.count { it.role == "user" })
        assertEquals("and it is the first one", "first", m.chat.first { it.role == "user" }.text)
    }

    @Test
    @Config(qualifiers = "w892dp-h412dp-xhdpi")
    fun theDesignerHoldsTogetherInLandscape() {
        val m = model()
        m.go(Route.Designer)
        compose.waitForIdle()

        val shot = compose.windowBitmap()
        assertTrue("a landscape window is wider than it is tall", shot.width > shot.height)
        assertNotNull("the designer has a design to show", m.doc)
        assertTrue("the canvas is still pressable", compose.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun theProjectsScreenHoldsAt320() {
        val m = model()
        m.go(Route.Projects)
        compose.waitForIdle()

        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val density = compose.density.density
        assertEquals("the window is 320dp wide", 320f, root.width / density, 1.5f)
        assertTrue("the library still has cards", compose.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().size > 3)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun theDesignerHoldsAt360() {
        val m = model()
        m.go(Route.Designer)
        compose.waitForIdle()

        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val density = compose.density.density
        assertEquals("the window is 360dp wide", 360f, root.width / density, 1.5f)
        assertTrue("the dock is still pressable", compose.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().size > 3)
    }
}
