package ai.m3ecanvas

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.theme.toColor
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The appearance is one choice, not two. The palette a person picks must be the colour the whole
 * interface is painted in — the reported defect was a swatch that showed a tick while the buttons
 * stayed purple — and the designer's theme panel must write the same choice back.
 *
 * These tests read the pixels the window is actually drawn with, so a theme that is resolved but
 * not applied fails here.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class AppearanceTest {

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
    fun everyPaletteRepaintsTheWholeInterface() {
        val m = model()
        m.go(Route.Projects)
        compose.waitForIdle()

        val paletteKeys = listOf("purple", "blue", "green", "coral", "amber", "teal", "mono")
        val paletteOf = { key: String -> Palettes.byKey(key) }
        for (key in paletteKeys) {
            val previous = m.settings.themePaletteKey
            m.setPaletteKey(key)
            compose.waitForIdle()

            val bitmap = compose.windowBitmap()
            val chosen = bitmap.countOf(paletteOf(key).primary.toColor())
            assertTrue(
                "choosing \"$key\" must paint its primary colour on the projects screen, found $chosen pixels",
                chosen > 200,
            )
            if (previous != key) {
                val stale = bitmap.countOf(paletteOf(previous).primary.toColor())
                assertTrue(
                    "after choosing \"$key\" no pixel of \"$previous\" may remain, found $stale",
                    stale < 40,
                )
            }
        }
    }

    @Test
    fun theChoiceReachesTheDesignerAndTheSettingsToo() {
        val m = model()
        m.setPaletteKey("amber")
        compose.waitForIdle()

        m.go(Route.Designer)
        compose.waitForIdle()
        val designer = compose.windowBitmap().countOf(Palettes.AMBER.primary.toColor())
        assertTrue("the designer's rail and dock must be amber, found $designer pixels", designer > 100)

        m.go(Route.Settings)
        compose.waitForIdle()
        val settings = compose.windowBitmap().countOf(Palettes.AMBER.primary.toColor())
        assertTrue("the settings screen must be amber, found $settings pixels", settings > 100)
    }

    @Test
    fun darkModePaintsTheWindowDark() {
        val m = model()
        m.go(Route.Projects)
        compose.waitForIdle()
        val light = compose.windowBitmap().brightness()

        m.setDarkMode("dark")
        compose.waitForIdle()
        val dark = compose.windowBitmap().brightness()

        assertTrue("light mode is a light window, was $light", light > 0.85f)
        assertTrue("dark mode is a dark window, was $dark", dark < 0.35f)
    }

    @Test
    fun theSettingsAndTheThemePanelWriteTheSameChoice() {
        val m = model()

        m.setPaletteKey("teal")
        assertEquals("the settings keep the palette", "teal", m.settings.themePaletteKey)
        assertEquals("and the open project follows it", "teal", m.doc!!.paletteKey)

        m.setPalette("coral")
        assertEquals("a palette picked in the designer reaches the settings", "coral", m.settings.themePaletteKey)

        m.updateTheme { it.copy(dark = true, bothModes = false) }
        assertEquals("a brightness picked in the designer reaches the settings", "dark", m.settings.darkMode)

        m.setDarkMode("system")
        assertTrue("a brightness picked in the settings reaches the project", m.doc!!.themeOrDefault.bothModes)

        m.setContrast("high")
        assertEquals(
            "a contrast picked in the settings reaches the project",
            ai.m3ecanvas.core.ColorScience.Contrast.High,
            m.doc!!.themeOrDefault.contrast,
        )
    }

    @Test
    fun theChoiceIsStillThereAfterARestart() {
        val m = model()
        m.setPaletteKey("green")
        compose.waitForIdle()

        val again = AppModel(ApplicationProvider.getApplicationContext())
        assertEquals("a new process reads the palette from the settings", "green", again.settings.themePaletteKey)
    }
}
