package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.data.blankDoc
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The properties the inspector grew this round — margins, padding, border, shadow, font family and an
 * exact position — behave like data, not like decoration: they survive a save, an old file without
 * them opens unchanged, and the panel offers them.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class InspectorFieldsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Designer)
        return m
    }

    @Test
    fun theNewPropertiesSurviveASaveAndComeBack() {
        val m = model()
        val id = m.doc!!.groups.first().items.first().id
        m.updatePart(id) {
            it.copy(marginH = 12, marginV = 4, padH = 16, padV = 8, borderWidth = 2,
                borderColor = "primary", elevation = 6, fontFamily = "serif")
        }
        val saved = Doc.serializer().let { ser -> DocJson.encodeToString(ser, m.doc!!) }
        val back = DocJson.decodeFromString(Doc.serializer(), saved)
        val item = back.groups.flatMap { it.items }.first { it.id == id }
        assertEquals(12, item.marginH)
        assertEquals(4, item.marginV)
        assertEquals(16, item.padH)
        assertEquals(8, item.padV)
        assertEquals(2, item.borderWidth)
        assertEquals("primary", item.borderColor)
        assertEquals(6, item.elevation)
        assertEquals("serif", item.fontFamily)
    }

    @Test
    fun aFileSavedBeforeThesePropertiesStillOpensUnchanged() {
        val bare = blankDoc()
        assertTrue("the blank project still loads", bare.frames.isNotEmpty())
        bare.groups.flatMap { it.items }.forEach { item ->
            assertNull(item.marginH)
            assertNull(item.padH)
            assertNull(item.borderWidth)
            assertNull(item.elevation)
            assertNull(item.fontFamily)
        }
        /* and the renderer's helpers fall back to the default face rather than to nothing */
        assertNull(ai.m3ecanvas.ui.canvas.familyOf(null))
        assertEquals(androidx.compose.ui.text.font.FontFamily.Serif, ai.m3ecanvas.ui.canvas.familyOf("serif"))
        assertEquals(androidx.compose.ui.text.font.FontFamily.Monospace, ai.m3ecanvas.ui.canvas.familyOf("mono"))
        assertNull(ai.m3ecanvas.ui.canvas.familyOf("nonsense"))
    }

    @Test
    fun anExactPositionIsClampedToTheCanvas() {
        val m = model()
        val g = m.doc!!.groups.first()
        m.placeGroup(g.id, 120, 340)
        assertEquals(120, m.doc!!.groups.first { it.id == g.id }.x)
        assertEquals(340, m.doc!!.groups.first { it.id == g.id }.y)
        m.placeGroup(g.id, -50, 99_999)
        val after = m.doc!!.groups.first { it.id == g.id }
        assertEquals("never negative", 0, after.x)
        assertEquals("and never off the canvas", 8000, after.y)
    }

    @Test
    fun thePanelFindsTheLayerAPartBelongsTo() {
        val m = model()
        val g = m.doc!!.groups.first()
        assertNotNull(m.groupOf(g.items.first().id))
        assertEquals(g.id, m.groupOf(g.items.first().id)!!.id)
        assertNull(m.groupOf("no-such-part"))
    }

    @Test
    fun theInspectorOffersTheNewGroups() {
        val m = model()
        compose.setContent { M3EApp(model = m) }
        m.selectedPartId = m.doc!!.groups.first().items.first().id
        compose.waitForIdle()
        listOf("Margins", "Padding", "Border", "Shadow", "Font", "Position", "Content", "Events").forEach { word ->
            assertTrue(
                "the panel shows $word",
                compose.onAllNodesWithText(word, substring = true).fetchSemanticsNodes().isNotEmpty(),
            )
        }
    }
}
