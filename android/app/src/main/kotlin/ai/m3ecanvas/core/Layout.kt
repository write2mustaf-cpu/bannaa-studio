package ai.m3ecanvas.core

import kotlin.math.max
import kotlin.math.min

/** the margin Material keeps between a screen's edge and its content */
const val SCREEN_INSET = 16

/** the parts that belong to a screen edge and therefore take its full width */
val EDGE_TO_WIDTH = setOf(Kind.TopAppBar, Kind.Toolbar, Kind.BottomNav)

/** the parts that belong to a screen edge and take its full height */
val EDGE_TO_HEIGHT = setOf(Kind.NavRail)

/** the box a screen may draw in: the inset on three sides, the status bar left to the app */
fun contentRect(f: Frame): Rect {
    val (w, h) = frameSizeOf(f)
    return Rect(f.x + SCREEN_INSET, f.y, f.x + w - SCREEN_INSET, f.y + frameLengthOf(f) - SCREEN_INSET)
}

/**
 * Where a part really lands on its screen.
 *
 * Parts are authored at absolute coordinates, so a part dragged to the edge of the frame ends up
 * half outside it, and an edge part keeps whatever width the person last dragged. Neither is what a
 * Material layout does: the bottom bar spans the screen, and nothing hangs off the side. This is the
 * one place that decides the difference, so the canvas and the preview cannot disagree.
 */
fun fitInto(f: Frame, pl: Placed, rtl: Boolean): Placed {
    val c = contentRect(f)
    var w = pl.w
    var h = pl.h
    if (pl.item.kind in EDGE_TO_WIDTH) w = c.w
    if (pl.item.kind in EDGE_TO_HEIGHT) h = c.h
    val left = if (pl.item.kind in EDGE_TO_WIDTH) c.l else pl.x
    val top = if (pl.item.kind in EDGE_TO_HEIGHT) c.t else pl.y
    val x = min(max(left, c.l), max(c.l, c.r - w))
    val y = min(max(top, c.t), max(c.t, c.b - h))
    val mirrored = if (!rtl) x else {
        val (fw, _) = frameSizeOf(f)
        f.x + fw - (x - f.x) - w
    }
    return pl.copy(x = mirrored, y = y, w = w, h = h)
}
