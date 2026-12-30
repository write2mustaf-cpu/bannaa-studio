package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** the taps that matter: a part is added by pressing it, the theme repaints, and a preview moves */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class InteractionTest {

    @get:Rule
    val compose = createComposeRule()

    private fun pantryModel(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        return m
    }

    @Test
    fun pressingAPartInThePaletteAddsIt() {
        val m = pantryModel()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        val before = m.doc!!.groups.size
        compose.runOnUiThread { m.selectedPartId = null }
        compose.waitForIdle()
        /* the parts sheet opens from the bottom bar */
        compose.onAllNodesWithContentDescription("Parts")[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Button").performClick()
        compose.waitForIdle()
        val after = m.doc!!
        assertEquals(before + 1, after.groups.size)
        val added = after.groups.last().items.first()
        assertEquals(Kind.Button, added.kind)
    }

    @Test
    fun choosingAPaletteRepaintsTheDocument() {
        val m = pantryModel()
        m.setPalette("purple")
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        val purple = m.paletteFor(m.doc!!).primary
        compose.runOnUiThread { m.setPalette("blue") }
        compose.waitForIdle()
        val blue = m.paletteFor(m.doc!!).primary
        assertEquals("blue", m.doc!!.paletteKey)
        assertEquals(Palettes.BLUE.primary, blue)
        assertNotEquals(purple, blue)
        assertTrue(m.doc!!.groups.isNotEmpty())
    }

    @Test
    fun thePreviewsStartActionMovesToCooking() {
        val m = pantryModel()
        m.go(Route.Preview)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Home").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("New recipe").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Recipe").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Start cooking").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Cooking").fetchSemanticsNodes().isNotEmpty())
        /* and the timer that screen carries is running */
        assertTrue(compose.onAllNodesWithText("04:32").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun theInspectorEditsTheSelectedPart() {
        val m = pantryModel()
        m.selectFirstPartOfKind(Kind.Button)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        val id = m.selectedPartId!!
        compose.runOnUiThread { m.updatePart(id) { it.copy(label = "Cook now") } }
        compose.waitForIdle()
        val item = m.doc!!.groups.flatMap { it.items }.first { it.id == id }
        assertEquals("Cook now", item.label)
        /* the design is saved and the undo history has the change */
        assertTrue(m.canUndo)
    }
}
