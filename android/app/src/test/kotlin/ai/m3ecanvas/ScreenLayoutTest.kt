package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The screens, laid out at the three phone widths the brief names, in both orientations, on the
 * oldest and a current platform. Each test only has to lay the screen out: a composition that
 * cannot measure itself throws here rather than on a device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [29], qualifiers = "w412dp-h892dp-xhdpi")
class ScreenLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(): AppModel = AppModel(ApplicationProvider.getApplicationContext())

    @Test
    @Config(sdk = [29], qualifiers = "w320dp-h640dp-mdpi")
    fun projectsAt320() {
        val m = model()
        m.finishWelcome()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        /* the top bar, the search field and the grid all lay out at 320dp */
        assertTrue(compose.onAllNodesWithText(m.strings.appName).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithContentDescription("AI").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(sdk = [29], qualifiers = "w360dp-h800dp-hdpi")
    fun projectsAt360() {
        val m = model()
        m.finishWelcome()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText(m.strings.appName).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
    fun designerAt412AndPortrait() {
        val m = model()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Parts").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("Home").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(sdk = [34], qualifiers = "w892dp-h412dp-xhdpi")
    fun designerInLandscapeUsesThreeColumns() {
        val m = model()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        /* the rail's labels and the panel's title are both on screen: rail + canvas + panel */
        assertTrue(compose.onAllNodesWithText("Layers").fetchSemanticsNodes().isNotEmpty())
        assertTrue("the assistant sits in the rail", compose.onAllNodesWithText(m.strings.ai).fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            "the theme tile is gone, its panel moved behind the overflow",
            compose.onAllNodesWithText(m.strings.theme).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    @Config(sdk = [29], qualifiers = "w412dp-h892dp-xhdpi")
    fun previewRunsThePantryScreens() {
        val m = model()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(ai.m3ecanvas.ui.Route.Preview)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Home").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithContentDescription("Close").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
    fun settingsAndBuildAndAssistantLayOut() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        listOf(ai.m3ecanvas.ui.Route.Settings, ai.m3ecanvas.ui.Route.Build, ai.m3ecanvas.ui.Route.AiChat, ai.m3ecanvas.ui.Route.Welcome).forEach { route ->
            compose.runOnUiThread { m.go(route) }
            compose.waitForIdle()
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
    fun theArabicInterfaceIsRightToLeft() {
        val m = model()
        m.setLanguage("ar")
        m.finishWelcome()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        assertTrue(m.lang.rtl)
        /* the Arabic strings reach the screen with the window laid out right to left */
        assertTrue(compose.onAllNodesWithText("لا مشاريع بعد").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("إنشاء مشروع").fetchSemanticsNodes().isNotEmpty())
        /* and the card's own action is Arabic too once a project exists */
        m.openProjectFrom("المطبخ", PantryFixture.design(Lang.Ar))
        compose.runOnUiThread { m.go(ai.m3ecanvas.ui.Route.Projects) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("فتح").fetchSemanticsNodes().isNotEmpty())
    }
}
