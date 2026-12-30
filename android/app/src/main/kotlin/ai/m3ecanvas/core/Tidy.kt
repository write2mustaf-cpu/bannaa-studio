package ai.m3ecanvas.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/* Rule-based layout for one screen, following lib/tidy.ts:
 * 1. parts that overlap (a badge on an icon, parts on a box) become one unit;
 * 2. bars stick to their edges (top bar and tabs at the top, the navigation bar and the bottom
 *    sheet at the bottom, toolbars and snackbars hovering above them, a FAB in the bottom-end
 *    corner, a dialog centred);
 * 3. everything else flows in rows between the bars on the 16dp layout margins, then the block
 *    is placed the way the screen asks: from the top, centred, at the bottom or spread out.
 * Only positions change: sizes, order and contents stay. */

private const val ROW_GAP = 16
private const val TIGHT_GAP = 8
private const val ROW_ITEM_GAP = 8
private const val APART_GAP_Y = 56

private val LIST_KINDS = setOf(Kind.ListItem, Kind.TextField, Kind.Select, Kind.Checkbox, Kind.Radio, Kind.Switch, Kind.Chip, Kind.Divider, Kind.Card)

private fun overlap(a: Rect, b: Rect) = min(a.r, b.r) > max(a.l, b.l) && min(a.b, b.b) > max(a.t, b.t)
private fun union(a: Rect, b: Rect) = Rect(min(a.l, b.l), min(a.t, b.t), max(a.r, b.r), max(a.b, b.b))
private fun area(r: Rect) = max(0, r.r - r.l) * max(0, r.b - r.t)

private class Unit(val ids: List<String>, val bb: Rect, val kind: Kind, val checked: Boolean, val probe: Item) {
    val isRail get() = kind == Kind.NavRail
    val isTop get() = kind == Kind.TopAppBar || kind == Kind.Tabs
    val isBottomBar get() = kind == Kind.BottomNav || kind == Kind.BottomSheet
    val isFloatingBottom get() = kind == Kind.Toolbar || kind == Kind.Snackbar
    val isFab get() = kind == Kind.Fab || kind == Kind.ExtendedFab || kind == Kind.FabMenu
    val isOverlay get() = kind == Kind.Dialog
    val anchored get() = isRail || isTop || isBottomBar || isFloatingBottom || isFab || isOverlay
}

private fun clusters(groups: List<Group>, widths: Map<String, Int>): List<Unit> {
    val units = groups.map { Unit(listOf(it.id), groupBounds(it, widths), it.items.first().kind, it.items.first().checked, it.items.first()) }.toMutableList()
    var merged = true
    while (merged) {
        merged = false
        outer@ for (i in units.indices) {
            if (units[i].anchored) continue
            for (j in i + 1 until units.size) {
                if (units[j].anchored || !overlap(units[i].bb, units[j].bb)) continue
                val big = if (area(units[i].bb) >= area(units[j].bb)) units[i] else units[j]
                units[i] = Unit(units[i].ids + units[j].ids, union(units[i].bb, units[j].bb), big.kind, big.checked, big.probe)
                units.removeAt(j)
                merged = true
                break@outer
            }
        }
    }
    return units
}

private fun rowsOf(units: List<Unit>): List<List<Unit>> {
    val sorted = units.sortedWith(compareBy({ it.bb.t }, { it.bb.l }))
    val out = mutableListOf<MutableList<Unit>>()
    for (u in sorted) {
        val row = out.lastOrNull()
        if (row != null) {
            val rt = row.minOf { it.bb.t }
            val rb = row.maxOf { it.bb.b }
            val cy = (u.bb.t + u.bb.b) / 2.0
            val rcy = (rt + rb) / 2.0
            val beside = row.all { it.bb.r <= u.bb.l + 2 || it.bb.l >= u.bb.r - 2 }
            if (beside && ((cy >= rt && cy <= rb) || (rcy >= u.bb.t && rcy <= u.bb.b))) {
                row += u
                continue
            }
        }
        out += mutableListOf(u)
    }
    out.forEach { it.sortBy { u -> u.bb.l } }
    return out
}

private fun gapBefore(prev: List<Unit>?, row: List<Unit>): Int {
    if (prev == null) return 0
    if (prev.size == 1 && row.size == 1 && canJoin(prev[0].probe, row[0].probe) && connectAxisOf(prev[0].probe) == ShapeAxis.Y) return APART_GAP_Y
    val pk = if (prev.size == 1) prev[0].kind else null
    val k = if (row.size == 1) row[0].kind else null
    if (pk == Kind.Text) return TIGHT_GAP
    if (pk == Kind.Divider || k == Kind.Divider) return TIGHT_GAP
    if (pk != null && pk == k && LIST_KINDS.contains(k)) return TIGHT_GAP
    return ROW_GAP
}

private enum class Align { Left, Center, Right, Fill }

private fun align(bb: Rect, fr: Rect): Align {
    val w = bb.r - bb.l
    if (w >= fr.r - fr.l - PHONE_MARGIN * 2 - 8) return Align.Fill
    val near = PHONE_MARGIN + 12
    val left = bb.l - fr.l <= near
    val right = fr.r - bb.r <= near
    return when {
        left && !right -> Align.Left
        right && !left -> Align.Right
        else -> Align.Center
    }
}

fun railSide(g: Group, frame: Frame, widths: Map<String, Int> = emptyMap()): String {
    val bb = groupBounds(g, widths)
    val fr = frameRect(frame)
    return if (bb.l + bb.r < fr.l + fr.r) "left" else "right"
}

/** lays out one screen's parts; null when the screen holds nothing to lay out */
fun tidyFrame(all: List<Group>, frame: Frame, frames: List<Frame>, widths: Map<String, Int>): List<Group>? {
    val screen = frameRect(frame)
    val mine = all.filter { g -> frameOfGroup(g, frames, widths)?.id == frame.id }
    if (mine.isEmpty()) return null
    val before = mine.filterNot { it.locked }
    if (before.isEmpty()) return null
    val fixed = clusters(mine.filter { it.locked }, widths)
    val units = clusters(before, widths)
    val target = mutableMapOf<String, Pair<Int, Int>>()

    val fixedRails = fixed.filter { it.isRail }
    val fixedTops = fixed.filter { it.isTop }
    val fixedBottoms = fixed.filter { it.isBottomBar || it.isFloatingBottom }
    val fixedFabs = fixed.filter { it.isFab }
    val fixedRailsLeft = fixedRails.filter { u -> mine.first { it.id == u.ids.first() }.let { railSide(it, frame, widths) == "left" } }
    val fixedRailsRight = fixedRails.filter { u -> mine.first { it.id == u.ids.first() }.let { railSide(it, frame, widths) == "right" } }

    val byId = before.associateBy { it.id }
    fun sideOf(u: Unit) = byId[u.ids.first()]?.let { railSide(it, frame, widths) } ?: "left"

    val rails = units.filter { it.isRail }.sortedBy { u ->
        if (sideOf(u) == "right") u.bb.r else u.bb.l
    }
    val leftRails = rails.filter { sideOf(it) == "left" }
    val rightRails = rails.filter { sideOf(it) == "right" }.reversed()

    var leftWidth = max(0, fixedRailsLeft.maxOfOrNull { it.bb.r - screen.l } ?: 0)
    var rightWidth = max(0, fixedRailsRight.maxOfOrNull { screen.r - it.bb.l } ?: 0)
    leftRails.forEach { u ->
        u.ids.forEach { target[it] = (screen.l + leftWidth) to screen.t }
        leftWidth += railLayoutWidth(u.probe)
    }
    rightRails.forEach { u ->
        val l = screen.r - rightWidth - railWidth(u.probe)
        target[u.ids.first()] = l to screen.t
        rightWidth += railLayoutWidth(u.probe)
    }

    val fr = Rect(screen.l + leftWidth, screen.t, screen.r - rightWidth, screen.b)
    val frameW = fr.r - fr.l

    var top = max(fr.t, fixedTops.maxOfOrNull { it.bb.b } ?: fr.t)
    units.filter { it.isTop }.sortedBy { it.bb.t }.forEach { u ->
        u.ids.forEach { target[it] = fr.l to top }
        top += u.bb.b - u.bb.t
    }
    var bottom = min(fr.b, fixedBottoms.minOfOrNull { it.bb.t } ?: fr.b)
    units.filter { it.isBottomBar }.sortedByDescending { it.bb.t }.forEach { u ->
        bottom -= u.bb.b - u.bb.t
        val l = fr.l + max(0, (frameW - (u.bb.r - u.bb.l)) / 2)
        u.ids.forEach { target[it] = l to bottom }
    }
    units.filter { it.isFloatingBottom }.sortedByDescending { it.bb.t }.forEach { u ->
        val h = u.bb.b - u.bb.t
        val w = u.bb.r - u.bb.l
        bottom -= PHONE_MARGIN + h
        u.ids.forEach { target[it] = fr.l + (frameW - w) / 2 to bottom }
    }
    var fabBottom = min(bottom, fixedFabs.minOfOrNull { it.bb.t } ?: bottom)
    units.filter { it.isFab }.sortedByDescending { it.bb.t }.forEach { u ->
        val h = u.bb.b - u.bb.t
        val w = u.bb.r - u.bb.l
        fabBottom -= PHONE_MARGIN + h
        u.ids.forEach { target[it] = fr.r - PHONE_MARGIN - w to fabBottom }
    }
    val viewH = frameSizeOf(frame).second
    units.filter { it.isOverlay }.forEach { u ->
        val w = u.bb.r - u.bb.l
        val h = u.bb.b - u.bb.t
        u.ids.forEach { target[it] = fr.l + (frameW - w) / 2 to fr.t + (viewH - h) / 2 }
    }

    val rows = rowsOf(units.filterNot { target.containsKey(it.ids.first()) })
    val limit = bottom - PHONE_MARGIN
    val start = top + PHONE_MARGIN
    data class Laid(val row: List<Unit>, val y: Int, val rowH: Int, val l: Int)
    val laid = mutableListOf<Laid>()
    var y = start
    var prev: List<Unit>? = null
    for (row in rows) {
        y += gapBefore(prev, row)
        val rowH = row.maxOf { it.bb.b - it.bb.t }
        if (y + rowH > limit) break
        /* the row keeps its order and its sides; leftover gaps are normalised */
        var cursor = fr.l + PHONE_MARGIN
        row.forEach { u ->
            val w = u.bb.r - u.bb.l
            when (align(u.bb, fr)) {
                Align.Left, Align.Fill -> { u.ids.forEach { id -> target[id] = cursor to y }; cursor += w + ROW_ITEM_GAP }
                Align.Center -> { u.ids.forEach { id -> target[id] = fr.l + (frameW - w) / 2 to y }; cursor += w + ROW_ITEM_GAP }
                Align.Right -> { u.ids.forEach { id -> target[id] = fr.r - PHONE_MARGIN - w to y }; cursor += w + ROW_ITEM_GAP }
            }
        }
        laid += Laid(row, y, rowH, fr.l + PHONE_MARGIN)
        y += rowH
        prev = row
    }

    val used = if (laid.isEmpty()) 0 else laid.last().y + laid.last().rowH - start
    val spare = max(0, limit - start - used)
    val place = frame.place ?: "top"
    var shift = 0
    when (place) {
        "center" -> shift = spare / 2
        "bottom" -> shift = spare
        "spread" -> if (laid.size > 1) {
            val even = (spare.toDouble()) / (laid.size - 1)
            laid.forEachIndexed { i, l -> laid[i] = l.copy(y = l.y + (even * i).toInt()) }
        } else shift = spare / 2
        else -> {}
    }
    for (l in laid) for (u in l.row) u.ids.forEach { id -> target[id]?.let { target[id] = it.first to it.second + shift } }

    return all.map { g ->
        val t = target[g.id] ?: return@map g
        g.copy(x = t.first, y = t.second)
    }
}

/** the least a screen needs when its parts are laid out, so the frame can grow */
fun minFrameLength(all: List<Group>, frame: Frame, frames: List<Frame>, widths: Map<String, Int>): Int {
    val mine = all.filter { g -> frameOfGroup(g, frames, widths)?.id == frame.id }
    if (mine.isEmpty()) return frameSizeOf(frame).second
    val bb = mine.map { groupBounds(it, widths) }.reduce { a, b -> Rect(min(a.l, b.l), min(a.t, b.t), max(a.r, b.r), max(a.b, b.b)) }
    return max(frameSizeOf(frame).second, bb.b - frame.y + PHONE_MARGIN)
}

/** a part dropped outside a screen is pulled back inside it by the shortest distance */
fun pullInto(g: Group, frame: Frame, widths: Map<String, Int>): Group {
    val fr = frameRect(frame)
    val bb = groupBounds(g, widths)
    var dx = if (bb.r > fr.r) max(fr.l - bb.l, fr.r - bb.r) else if (bb.l < fr.l) fr.l - bb.l else 0
    val dy = if (bb.b > fr.b) max(fr.t - bb.t, fr.b - bb.b) else if (bb.t < fr.t) fr.t - bb.t else 0
    if (g.items.size == 1 && g.items[0].kind in FULL_WIDTH && bb.r - bb.l >= fr.r - fr.l) dx = fr.l - bb.l
    return if (dx != 0 || dy != 0) g.copy(x = g.x + dx, y = g.y + dy) else g
}

/* ---------- alignment guides while dragging ---------- */
data class Guide(val vertical: Boolean, val at: Int)

fun guidesFor(moving: Rect, others: List<Rect>, threshold: Int = 6): List<Guide> {
    val out = mutableListOf<Guide>()
    for (o in others) {
        for ((a, b) in listOf(moving.l to o.l, moving.l to o.r, moving.r to o.l, moving.r to o.r)) {
            if (abs(a - b) <= threshold) out += Guide(true, b)
        }
        for ((a, b) in listOf(moving.t to o.t, moving.t to o.b, moving.b to o.t, moving.b to o.b)) {
            if (abs(a - b) <= threshold) out += Guide(false, b)
        }
    }
    return out.distinctBy { it.vertical to it.at }
}

fun snapDelta(moving: Rect, others: List<Rect>, threshold: Int = 6): Pair<Int, Int> {
    var dx = 0
    var dy = 0
    var bestX = threshold + 1
    var bestY = threshold + 1
    for (o in others) {
        for ((a, b) in listOf(moving.l to o.l, moving.l to o.r, moving.r to o.l, moving.r to o.r, moving.l to o.l - PHONE_MARGIN)) {
            val d = b - a
            if (abs(d) <= threshold && abs(d) < bestX) { bestX = abs(d); dx = d }
        }
        for ((a, b) in listOf(moving.t to o.t, moving.t to o.b, moving.b to o.t, moving.b to o.b)) {
            val d = b - a
            if (abs(d) <= threshold && abs(d) < bestY) { bestY = abs(d); dy = d }
        }
    }
    return dx to dy
}
