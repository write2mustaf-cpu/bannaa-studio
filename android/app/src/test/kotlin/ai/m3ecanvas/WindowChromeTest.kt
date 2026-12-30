package ai.m3ecanvas

import android.app.Application
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.theme.WindowChrome
import ai.m3ecanvas.ui.theme.toColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The colour behind Compose is the palette's, and the system bars take their polarity from the
 * brightness. A fixed background from the XML theme is what made the app flash white in dark mode
 * and purple in every other palette.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class WindowChromeTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    /** paints the window the way the app does at start, on the test's own activity */
    private fun paint(paletteKey: String, darkMode: String): android.view.Window {
        val m = AppModel(app)
        m.finishWelcome()
        m.setPaletteKey(paletteKey)
        m.setDarkMode(darkMode)
        compose.setContent { WindowChrome(m) }
        compose.waitForIdle()
        return compose.activity.window
    }

    @Test
    fun theWindowIsThePaletteSurface() {
        val window = paint("coral", "light")
        val painted = (window.decorView.background as ColorDrawable).color
        assertEquals(
            "the window behind Compose is the coral surface",
            Palettes.CORAL.surface.toColor().toArgb(),
            painted,
        )
    }

    @Test
    fun darkModePaintsTheWindowDarkAndTurnsTheBarIconsLight() {
        val window = paint("teal", "dark")
        val painted = (window.decorView.background as ColorDrawable).color
        val darkTeal = paletteOf("teal", null, Theme.DEFAULT.copy(dark = true))
        assertEquals("the window is the dark teal surface", darkTeal.surface.toColor().toArgb(), painted)
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        assertFalse("dark mode asks for light bar icons", bars.isAppearanceLightStatusBars)
        assertFalse("both bars, not just the status bar", bars.isAppearanceLightNavigationBars)
    }

    @Test
    fun lightModeTurnsTheBarIconsDark() {
        val window = paint("purple", "light")
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        assertTrue("light mode asks for dark bar icons", bars.isAppearanceLightStatusBars)
    }
}
