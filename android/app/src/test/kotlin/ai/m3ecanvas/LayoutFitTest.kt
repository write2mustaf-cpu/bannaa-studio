package ai.m3ecanvas

import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Placed
import ai.m3ecanvas.core.SCREEN_INSET
import ai.m3ecanvas.core.contentRect
import ai.m3ecanvas.core.frameRect
import ai.m3ecanvas.core.fitInto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The canvas and the preview both draw through [fitInto], so these numbers are the layout contract:
 * an edge part spans its screen, and no part hangs off it at any width.
 */
class LayoutFitTest {

    private fun frame(w: Int = 412, x: Int = 0, y: Int = 0, h: Int? = null) =
        Frame(id = "f", name = "Home", x = x, y = y, w = w, h = h)

    private fun part(kind: Kind, x: Int, y: Int, w: Int, h: Int) =
        Placed(Item(id = "p", kind = kind), 0, x, y, w, h)

    @Test
    fun theBottomBarSpansTheScreenNotTheWidthItWasDraggedTo() {
        for (width in listOf(320, 360, 412)) {
            val f = frame(w = width)
            val bar = fitInto(f, part(Kind.BottomNav, 96, 812, 300, 80), rtl = false)
            assertEquals("bar width at $width", width - SCREEN_INSET * 2, bar.w)
            assertEquals("bar left at $width", SCREEN_INSET, bar.x)
        }
    }

    @Test
    fun aFabDraggedOverTheEdgeComesBackInside() {
        val f = frame()
        val fab = fitInto(f, part(Kind.Fab, 400, 700, 56, 56), rtl = false)
        val screen = frameRect(f)
        assertTrue("right edge ${fab.x + fab.w} must sit inside ${screen.r}", fab.x + fab.w <= screen.r)
        assertTrue(fab.y + fab.h <= screen.b)
    }

    @Test
    fun aPartDraggedAboveTheTopIsPulledDown() {
        val f = frame(y = 100)
        val card = fitInto(f, part(Kind.Card, 24, 40, 200, 120), rtl = false)
        assertTrue("card top ${card.y} must not sit above the frame", card.y >= f.y)
    }

    @Test
    fun nothingLeavesTheContentBoxAtAnyWidthOrHeight() {
        for (width in listOf(320, 360, 412, 1280)) {
            for (h in listOf(892, 800)) {
                val f = frame(w = width, h = h)
                val c = contentRect(f)
                val kinds = listOf(Kind.Card, Kind.Button, Kind.Fab, Kind.BottomNav, Kind.TopAppBar, Kind.NavRail, Kind.Chip)
                for (kind in kinds) {
                    val out = fitInto(f, part(kind, -60, 2000, 400, 300), rtl = false)
                    assertTrue("$kind x at $width×$h", out.x >= c.l - SCREEN_INSET)
                    assertTrue("$kind y at $width×$h", out.y + out.h <= c.b + SCREEN_INSET)
                }
            }
        }
    }

    @Test
    fun theRailTakesTheScreenHeightAndTheRightHandSideTurnsAround() {
        val f = frame()
        val rail = fitInto(f, part(Kind.NavRail, 0, 120, 80, 200), rtl = false)
        assertEquals(892 - SCREEN_INSET, rail.h)

        val ltr = fitInto(f, part(Kind.Card, 24, 100, 200, 120), rtl = false)
        val rtl = fitInto(f, part(Kind.Card, 24, 100, 200, 120), rtl = true)
        assertEquals(412 - 24 - 200, rtl.x)
        assertEquals(24, ltr.x)
    }
}
