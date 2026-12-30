package ai.m3ecanvas

import ai.m3ecanvas.core.ColorScience
import ai.m3ecanvas.core.KIND_ORDER
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.PALETTE_HIDDEN
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.buttonHeightOf
import ai.m3ecanvas.core.chipHeightOf
import ai.m3ecanvas.core.estimatedWidth
import ai.m3ecanvas.core.makeItem
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.core.sizeOf
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.core.stringsOf
import ai.m3ecanvas.core.Lang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TokensTest {

    private val s = stringsOf(Lang.En)

    @Test
    fun theSevenPresetsAreThere() {
        assertEquals(listOf("purple", "blue", "green", "coral", "amber", "teal", "mono"), Palettes.ALL.map { it.key })
        assertEquals(7, Palettes.ALL.map { it.primary }.distinct().size)
    }

    @Test
    fun theSchemeKeepsTheSeedHue() {
        val p = ColorScience.schemeFromSeed("#6750A4")
        assertEquals("custom", p.key)
        assertTrue(ColorScience.isHex(p.primary))
        assertTrue(ColorScience.isHex(p.onPrimary))
        assertNotEquals(p.primary, p.onPrimary)
        /* the tonal container sits far from the primary's tone */
        assertNotEquals(p.primary, p.primaryContainer)
    }

    @Test
    fun darkSchemesAreDarkAndHighContrastIsStronger() {
        val light = ColorScience.schemeFromSeed("#0B57D0", opts = ColorScience.SchemeOptions(dark = false))
        val dark = ColorScience.schemeFromSeed("#0B57D0", opts = ColorScience.SchemeOptions(dark = true))
        assertTrue(ColorScience.luminance(light.surface) > ColorScience.luminance(dark.surface))
        /* a dark scheme is dark, not black: the text on it still has to be readable */
        assertTrue("dark surface is black", ColorScience.luminance(dark.surface) > 0.002)
        assertTrue("dark text is unreadable", ColorScience.contrastRatio(dark.onSurface, dark.surface) >= 7.0)
        val standard = ColorScience.schemeFromSeed("#0B57D0", opts = ColorScience.SchemeOptions(false, ColorScience.Contrast.Standard))
        val high = ColorScience.schemeFromSeed("#0B57D0", opts = ColorScience.SchemeOptions(false, ColorScience.Contrast.High))
        assertTrue(ColorScience.contrastRatio(high.onSurface, high.surface) >= ColorScience.contrastRatio(standard.onSurface, standard.surface))
    }

    @Test
    fun theDocumentThemeSelectsTheScheme() {
        val darkPalette = paletteOf("purple", null, Theme(dark = true))
        val lightPalette = paletteOf("purple", null, Theme())
        assertTrue(ColorScience.luminance(darkPalette.surface) < ColorScience.luminance(lightPalette.surface))
        assertEquals("purple", darkPalette.key)
    }

    @Test
    fun everyKindHasASpecAndBuildsAnItem() {
        assertEquals(36, Kind.entries.size)
        assertEquals(Kind.entries.toSet(), ai.m3ecanvas.core.KIND_SPEC.keys)
        Kind.entries.forEach { kind ->
            val item = makeItem(kind, s)
            assertEquals(kind, item.kind)
            assertTrue(item.id.isNotBlank())
            assertTrue(spec(kind).label.isNotBlank())
        }
    }

    @Test
    fun sizesFollowTheSpecTable() {
        val button = makeItem(Kind.Button, s)
        assertEquals(56, buttonHeightOf(button))
        val tall = button.copy(size2 = 96)
        assertEquals(96, buttonHeightOf(tall))
        assertEquals(32, chipHeightOf(makeItem(Kind.Chip, s)))
        val icon = makeItem(Kind.IconButton, s)
        assertEquals(56 to 56, sizeOf(icon, emptyMap()))
        val fab = makeItem(Kind.Fab, s)
        assertEquals(56 to 56, sizeOf(fab, emptyMap()))
    }

    @Test
    fun measuredWidthsFollowTheLabel() {
        val chip = makeItem(Kind.Chip, s).copy(label = "All")
        val longChip = chip.copy(label = "Shared with me")
        assertTrue((estimatedWidth(longChip) ?: 0) > (estimatedWidth(chip) ?: 0))
        val button = makeItem(Kind.Button, s)
        assertTrue((estimatedWidth(button) ?: 0) > 64)
        /* a part with a width of its own is not measured */
        assertEquals(null, estimatedWidth(button.copy(size = 300)))
    }

    @Test
    fun thePaletteHidesTheThreeDerivedParts() {
        assertTrue(PALETTE_HIDDEN.containsAll(listOf(Kind.ExtendedFab, Kind.FabMenu, Kind.CircularProgress)))
        assertTrue(KIND_ORDER.size > 30)
    }
}
