package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.frameRect
import ai.m3ecanvas.core.groupBounds
import ai.m3ecanvas.core.resizeHeightHonoured
import ai.m3ecanvas.core.resizeWidthHonoured
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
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
 * The canvas has no tools any more: a part is dragged with a finger, lands where the finger was,
 * and keeps its screen. What is drawn inside the frame is checked in the model, where the numbers
 * are exact, and the chrome that used to hold the tools is checked on screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class CanvasDropTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Designer)
        return m
    }

    @Test
    fun aDroppedPartLandsWhereTheFingerWas() {
        val m = model()
        val frame = m.doc!!.frames.first()
        val fr = frameRect(frame)
        val x = fr.l + 120
        val y = fr.t + 420

        m.dropPart(Kind.Button, x, y)

        val doc = m.doc!!
        val widths = estimatedWidths(doc.groups, doc.themeOrDefault.emphasized)
        val g = doc.groups.last()
        val bb = groupBounds(g, widths)
        assertTrue("lands near the finger, not at the bottom of the screen", kotlin.math.abs(bb.l - x) < 60)
        assertTrue("and at that height", kotlin.math.abs(bb.t - y) < 60)
        assertTrue("the whole part stays on the screen", bb.l >= fr.l && bb.r <= fr.r && bb.t >= fr.t && bb.b <= fr.b)
        assertEquals(frame.id, frameOfGroup(g, doc.frames, widths)?.id)
        assertEquals("the dropped part is the selected one", g.items.first().id, m.selectedPartId)
    }

    @Test
    fun aDropBetweenScreensGoesToTheNearestOne() {
        val m = model()
        val second = m.doc!!.frames[1]
        val fr = frameRect(second)

        /* a point just to the left of the second screen, in the gap */
        m.dropPart(Kind.Card, fr.l - 10, fr.t + 200)

        val doc = m.doc!!
        val widths = estimatedWidths(doc.groups, doc.themeOrDefault.emphasized)
        val g = doc.groups.last()
        assertEquals(second.id, frameOfGroup(g, doc.frames, widths)?.id)
        assertEquals(second.id, m.selectedFrameId)
    }

    @Test
    fun aDropOutsideEveryScreenStillLandsOnOne() {
        val m = model()
        m.dropPart(Kind.Chip, 99_000, 99_000)
        val doc = m.doc!!
        val widths = estimatedWidths(doc.groups, doc.themeOrDefault.emphasized)
        val g = doc.groups.last()
        assertNotNull("the part is on a screen, not in the void", frameOfGroup(g, doc.frames, widths))
    }

    @Test
    fun theResizeGripOnlyExistsWhereASizeIsHonoured() {
        assertTrue(resizeWidthHonoured(Kind.Button))
        assertTrue(resizeWidthHonoured(Kind.Card))
        assertTrue(resizeHeightHonoured(Kind.Card))
        assertTrue("a text sizes itself", !resizeWidthHonoured(Kind.Text))
        assertTrue("a button has its height from its type ramp", !resizeHeightHonoured(Kind.Button))
    }

    @Test
    fun resizingChangesTheWidthAndOnlyTheHeightsThatExist() {
        val m = model()
        val card = m.doc!!.groups.map { it.items.first() }.first { it.kind == Kind.Card }
        m.resizePart(card.id, 300, 240)
        val after = m.doc!!.groups.flatMap { it.items }.first { it.id == card.id }
        assertEquals(300, after.size)
        assertEquals(240, after.size2)

        val button = m.doc!!.groups.map { it.items.first() }.first { it.kind == Kind.Button }
        val before = button.size2
        m.resizePart(button.id, 260, 400)
        val buttonAfter = m.doc!!.groups.flatMap { it.items }.first { it.id == button.id }
        assertEquals(260, buttonAfter.size)
        assertEquals("a button keeps its own height", before, buttonAfter.size2)
    }

    @Test
    fun theToolsAreGoneAndTheZoomIsWhatIsLeft() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        assertEquals("no pointer tool", 0, compose.onAllNodesWithContentDescription(m.strings.selectTool).fetchSemanticsNodes().size)
        assertEquals("no hand tool", 0, compose.onAllNodesWithContentDescription(m.strings.handTool).fetchSemanticsNodes().size)
        assertTrue("the zoom bar stays", compose.onAllNodesWithTag("zoom-bar").fetchSemanticsNodes().isNotEmpty())
        assertTrue("the assistant still has a door", compose.onAllNodesWithContentDescription(m.strings.ai).fetchSemanticsNodes().isNotEmpty())

        /* the menu is the way out of the canvas now: projects, export, the code editor */
        compose.onAllNodesWithTag("designer-more")[0].performClick()
        compose.waitForIdle()
        listOf(m.strings.projects, m.strings.export, m.strings.codeEditor).forEach { label ->
            assertTrue("$label is in the menu", compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty())
        }
    }
}
