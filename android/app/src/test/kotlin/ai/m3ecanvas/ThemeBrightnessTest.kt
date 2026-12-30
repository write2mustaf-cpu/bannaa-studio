package ai.m3ecanvas

import ai.m3ecanvas.core.ColorScience
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.contrastOf
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.ui.theme.toColor
import ai.m3ecanvas.data.Store
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A dark brightness must reach the palette itself. Toning only the Material scheme left the
 * palette's light surfaces in place, so choosing Dark changed nothing on screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeBrightnessTest {

    private fun lum(hex: String) = hex.toColor().luminance()

    @Test
    fun aDarkBrightnessTonesThePaletteDark() {
        Palettes.ALL.forEach { p ->
            val dark = paletteOf(p.key, null, Theme(dark = true))
            assertTrue("${p.key}: the surface must be dark, was ${dark.surface}", lum(dark.surface) < 0.2f)
            assertTrue("${p.key}: the text must be light, was ${dark.onSurface}", lum(dark.onSurface) > 0.5f)
        }
    }

    @Test
    fun aLightBrightnessKeepsThePaletteLight() {
        Palettes.ALL.forEach { p ->
            val light = paletteOf(p.key, null, Theme(dark = false))
            assertTrue("${p.key}: the surface must be light", lum(light.surface) > 0.7f)
            assertTrue("${p.key}: the text must be dark", lum(light.onSurface) < 0.3f)
        }
    }

    @Test
    fun theThreeContrastWordsAreTheThreeContrastSteps() {
        assertEquals(ColorScience.Contrast.Standard, contrastOf("standard"))
        assertEquals(ColorScience.Contrast.Medium, contrastOf("medium"))
        assertEquals(ColorScience.Contrast.High, contrastOf("high"))
        assertEquals("an unknown word must not crash", ColorScience.Contrast.Standard, contrastOf(""))
    }

    @Test
    fun theChosenBrightnessIsKeptForTheNextStart() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val store = Store(app)
        val before = store.settings()

        store.saveSettings(before.copy(darkMode = "dark", contrast = "high"))

        val after = Store(app).settings()
        assertEquals("dark", after.darkMode)
        assertEquals("high", after.contrast)
    }
}
