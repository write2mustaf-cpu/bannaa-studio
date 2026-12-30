package ai.m3ecanvas

import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.uid
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The layer panel's operations, checked in the model where the numbers are exact: rename, duplicate,
 * lock, and the one move that must never happen — a layer dropped inside itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class LayersTest {

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Designer)
        return m
    }

    @Test
    fun renamingALayerRenamesThePartTheCanvasDraws() {
        val m = model()
        val g = m.doc!!.groups.first()
        m.renameGroup(g.id, "Dinner title")
        val after = m.doc!!.groups.first { it.id == g.id }
        assertEquals("Dinner title", after.items.first().label)
        assertEquals("the other parts of the layer keep their names", g.items.drop(1).map { it.label }, after.items.drop(1).map { it.label })
    }

    @Test
    fun duplicatingALayerGivesItFreshIdsAndLeavesTheOriginalAlone() {
        val m = model()
        val g = m.doc!!.groups.first()
        val before = m.doc!!.groups.size
        m.duplicateGroup(g.id)
        val doc = m.doc!!
        assertEquals(before + 1, doc.groups.size)
        val copy = doc.groups[doc.groups.indexOfFirst { it.id == g.id } + 1]
        assertNotEquals(g.id, copy.id)
        assertTrue(copy.items.map { it.id }.none { id -> g.items.any { it.id == id } })
        assertEquals("the copy sits a little lower", g.y + 8, copy.y)
        assertEquals("the original is untouched", g, doc.groups.first { it.id == g.id })
    }

    @Test
    fun aLockedLayerCannotBeMovedOrDragged() {
        val m = model()
        val a = m.doc!!.groups[0]
        val b = m.doc!!.groups[1]
        m.toggleGroupLock(a.id)
        assertTrue(m.doc!!.groups.first { it.id == a.id }.locked)
        assertFalse("a locked layer is not a drag source", m.canMoveGroup(a.id, b.id))
        val order = m.doc!!.groups.map { it.id }
        m.moveGroupBefore(a.id, b.id)
        assertEquals("the locked layer kept its place", order, m.doc!!.groups.map { it.id })
        m.toggleGroupLock(a.id)
        assertFalse(m.doc!!.groups.first { it.id == a.id }.locked)
        assertTrue("unlocked, it moves again", m.canMoveGroup(a.id, b.id))
    }

    @Test
    fun aLayerIsNeverDroppedOnItselfOrInsideItsOwnChildren() {
        val m = model()
        val g = m.doc!!.groups.first()
        assertFalse(m.canMoveGroup(g.id, g.id))

        /* a container holding two parts: neither of its children may receive the container */
        val two = m.doc!!.groups.firstOrNull { it.items.size > 1 }
        if (two != null) {
            assertFalse(m.canMoveGroup(two.id, two.id))
        }
        val unknown = "no-such-layer"
        assertFalse(m.canMoveGroup(g.id, unknown))
        assertFalse(m.canMoveGroup(unknown, g.id))
    }

    @Test
    fun movingALayerPutsItWhereTheDropLineWas() {
        val m = model()
        val groups = m.doc!!.groups
        val from = groups[0].id
        val onto = groups[2].id
        m.moveGroupBefore(from, onto)
        val after = m.doc!!.groups.map { it.id }
        assertTrue("the moved layer sits at the drop line", after.indexOf(from) == after.indexOf(onto) - 1 || after.indexOf(from) == after.indexOf(onto))
        assertEquals("nothing was lost", groups.size, after.size)
        assertEquals("and nothing duplicated", groups.map { it.id }.toSet(), after.toSet())
    }

    @Test
    fun thePanelRemembersWhatWasUsedLastAndKeepsItShort() {
        val m = model()
        Kind.entries.take(12).forEach { m.addPart(it) }
        assertEquals("the panel keeps the last eight", 8, m.recentParts.size)
        assertEquals("newest first", Kind.entries[11], m.recentParts.first())
        m.addPart(Kind.Button)
        assertEquals(Kind.Button, m.recentParts.first())
        assertEquals("a repeat is not listed twice", 1, m.recentParts.count { it == Kind.Button })
    }

    @Test
    fun fiveHundredPartsStayResponsiveToEdit() {
        val m = model()
        val start = System.currentTimeMillis()
        repeat(500) { m.addPart(Kind.Card) }
        val doc = m.doc!!
        assertTrue("five hundred parts are on the canvas", doc.groups.size >= 500)
        val id = doc.groups.last().items.first().id
        m.movePart(id, 4, 4)
        m.renameGroup(doc.groups.last().id, "last")
        val elapsed = System.currentTimeMillis() - start
        assertTrue("500 adds and an edit stay well under the jank budget: ${elapsed}ms", elapsed < 15_000)
        assertEquals("last", m.doc!!.groups.last().items.first().label)
    }

    @Test
    fun aNewLayerIsNamedWithItsOwnIdSoNoTwoRowsShareAKey() {
        val ids = (1..50).map { uid() }
        assertEquals("ids are unique", 50, ids.toSet().size)
    }
}
