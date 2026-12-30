package ai.m3ecanvas

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every control that looks alive must change something, and must change it the way its label says.
 * These tests press the buttons and read the model afterwards — a switch that only moves its own
 * pixels, or a "dark" pill that sets "light", fails here.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class ControlsRespondTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        return m
    }

    /** icon buttons carry a description rather than a text, and so do the colour swatches */
    private fun pressDesc(description: String) {
        compose.waitForIdle()
        val nodes = compose.onAllNodes(hasContentDescription(description, substring = true) and hasClickAction())
        assertTrue("no control is described as $description", nodes.fetchSemanticsNodes().isNotEmpty())
        val node = nodes.onFirst()
        /* a card below the fold is still composed; it has to be scrolled into view before a click lands */
        runCatching { node.performScrollTo() }
        node.performClick()
        compose.waitForIdle()
    }

    private fun press(text: String) {
        compose.waitForIdle()
        val nodes = compose.onAllNodes(hasText(text, substring = true) and hasClickAction())
        assertTrue("no control says $text", nodes.fetchSemanticsNodes().isNotEmpty())
        val node = nodes.onFirst()
        /* a card below the fold is still composed; it has to be scrolled into view before a click lands */
        runCatching { node.performScrollTo() }
        node.performClick()
        compose.waitForIdle()
    }

    @Test
    fun theBrightnessChoiceSetsWhatItSays() {
        val m = model()
        m.go(Route.Settings)
        compose.setContent { M3EApp(model = m) }
        val s = m.strings

        press(s.dark)
        assertEquals("dark", m.settings.darkMode)
        press(s.light)
        assertEquals("light", m.settings.darkMode)
        press(s.bothModes)
        assertEquals("system", m.settings.darkMode)
    }

    @Test
    fun theContrastChoiceSetsWhatItSays() {
        val m = model()
        m.go(Route.Settings)
        compose.setContent { M3EApp(model = m) }
        val s = m.strings

        press(s.contrastHigh)
        assertEquals("high", m.settings.contrast)
        press(s.contrastMedium)
        assertEquals("medium", m.settings.contrast)
        press(s.contrastStandard)
        assertEquals("standard", m.settings.contrast)
    }

    @Test
    fun aPaletteSwatchReallySwitchesThePalette() {
        val m = model()
        m.go(Route.Settings)
        compose.setContent { M3EApp(model = m) }
        val before = m.settings.themePaletteKey
        /* the swatches carry the palette name as their description */
        val other = ai.m3ecanvas.core.Palettes.ALL.first { it.key != before }
        pressDesc(other.label)
        assertNotEquals("the palette changed", before, m.settings.themePaletteKey)
        assertEquals(other.key, m.settings.themePaletteKey)
    }

    @Test
    fun theDynamicColourSwitchMovesTheModelBothWays() {
        val m = model()
        m.go(Route.Settings)
        compose.setContent { M3EApp(model = m) }
        val was = m.settings.dynamicColor

        press(m.strings.dynamicColor)
        assertEquals("one press flips it", !was, m.settings.dynamicColor)
        press(m.strings.dynamicColor)
        assertEquals("and pressing again puts it back", was, m.settings.dynamicColor)
    }

    @Test
    fun undoPutsThePartBackAndRedoBringsItAgain() {
        val m = model()
        m.go(Route.Designer)
        val before = m.doc!!.groups.size
        m.addPart(Kind.Button)
        assertEquals(before + 1, m.doc!!.groups.size)
        assertTrue(m.canUndo)

        m.undo()
        assertEquals("undo removes the part", before, m.doc!!.groups.size)
        assertTrue(m.canRedo)
        m.redo()
        assertEquals("redo brings it back", before + 1, m.doc!!.groups.size)
    }

    @Test
    fun theZoomButtonsGoTheWayTheyPoint() {
        val m = model()
        m.go(Route.Designer)
        compose.setContent { M3EApp(model = m) }
        val start = zoomPercent()
        pressDesc(m.strings.zoomIn)
        val up = zoomPercent()
        assertTrue("+ zooms in: $start -> $up", up > start)
        pressDesc(m.strings.zoomOut)
        assertEquals("and − comes back", start, zoomPercent())
    }

    private fun zoomPercent(): Int {
        val node = compose.onAllNodesWithText("%", substring = true).fetchSemanticsNodes()
        assertTrue("the zoom bar is on screen", node.isNotEmpty())
        val text = node.first().config.toString()
        return Regex("(\\d+)%").find(text)?.groupValues?.get(1)?.toInt() ?: -1
    }

    @Test
    fun aSwitchInTheInspectorIsNotUpsideDown() {
        val m = model()
        m.go(Route.Designer)
        compose.setContent { M3EApp(model = m) }
        val fab = m.doc!!.groups.flatMap { it.items }.firstOrNull { it.kind == Kind.ExtendedFab }
            ?: run { m.addPart(Kind.ExtendedFab); m.doc!!.groups.flatMap { it.items }.first { it.kind == Kind.ExtendedFab } }
        compose.waitForIdle()
        m.selectedPartId = fab.id
        compose.waitForIdle()
        val was = m.doc!!.groups.flatMap { it.items }.first { it.id == fab.id }.hideOnScroll
        press(m.strings.hideOnScroll)
        assertEquals("the switch is not inverted", !was, m.doc!!.groups.flatMap { it.items }.first { it.id == fab.id }.hideOnScroll)
    }

    @Test
    fun movingALayerUpMovesItUp() {
        val m = model()
        m.go(Route.Designer)
        compose.setContent { M3EApp(model = m) }
        val ids = m.doc!!.groups.map { it.id }
        assertTrue("the project has at least two layers", ids.size >= 2)
        /* the second layer's "up" arrow must take it above the first, not below the third */
        m.selectedPartId = m.doc!!.groups[1].items.first().id
        val second = m.doc!!.groups[1].id
        m.moveGroupBefore(second, ids[0])
        assertEquals("it is now above the layer it was moved onto", second, m.doc!!.groups[0].id)
    }

    @Test
    fun theLayerArrowsMoveTheLayerTheWayTheyPoint() {
        val m = model()
        m.go(Route.Designer)
        val groups = m.doc!!.groups
        val middle = groups[1].id
        val part = groups[1].items.first().id

        m.reorderPart(part, up = true)
        assertEquals("the up arrow takes it to the earlier index", 0, m.doc!!.groups.indexOfFirst { it.id == middle })
        m.reorderPart(part, up = false)
        assertEquals("and the down arrow brings it back", 1, m.doc!!.groups.indexOfFirst { it.id == middle })
        /* the first layer cannot go further up and the last cannot go further down */
        m.reorderPart(groups[0].items.first().id, up = true)
        assertEquals(0, m.doc!!.groups.indexOfFirst { it.id == groups[0].id })
    }

    @Test
    fun choosingBothInTheDesignerLeavesNeitherLightNorDarkChosen() {
        val m = model()
        m.go(Route.Designer)
        compose.setContent { M3EApp(model = m) }
        m.updateTheme { it.copy(dark = true, bothModes = false) }
        assertTrue("dark can be chosen", m.doc!!.themeOrDefault.dark)
        m.updateTheme { it.copy(bothModes = true) }
        assertTrue("both was chosen", m.doc!!.themeOrDefault.bothModes)
        assertFalse("and dark was let go, or the app would stay dark", m.doc!!.themeOrDefault.dark)
    }

}
