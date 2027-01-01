package ai.m3ecanvas.ui.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.FRAME_LABEL_H
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.PHONE_MARGIN
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Rect
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.frameLengthOf
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.frameRect
import ai.m3ecanvas.core.frameSizeOf
import ai.m3ecanvas.core.groupBounds
import ai.m3ecanvas.core.layoutOf
import ai.m3ecanvas.core.resizeHeightHonoured
import ai.m3ecanvas.core.resizeWidthHonoured
import ai.m3ecanvas.core.snapDelta
import ai.m3ecanvas.core.sizeOf
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameRadius
import ai.m3ecanvas.core.isPhoneFrame
import ai.m3ecanvas.core.scrollsOf
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.theme.toColor
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** where the whole design sits, so the canvas can be fitted and panned */
data class DesignBounds(val l: Int, val t: Int, val r: Int, val b: Int)

fun designBounds(doc: Doc, labelRoom: Int = FRAME_LABEL_H): DesignBounds {
    if (doc.frames.isEmpty()) return DesignBounds(0, 0, 412, 892)
    var l = Int.MAX_VALUE; var t = Int.MAX_VALUE; var r = Int.MIN_VALUE; var b = Int.MIN_VALUE
    doc.frames.forEach { f ->
        val rect = frameRect(f)
        l = minOf(l, rect.l); t = minOf(t, rect.t - labelRoom)
        r = maxOf(r, rect.r); b = maxOf(b, rect.b + 24)
    }
    return DesignBounds(l, t, r, b)
}

/**
 * The canvas: phone and desktop frames with their parts, live at the document's own theme. A part
 * can be picked, moved with alignment guides, and its own tap action drawn as a dashed arrow to
 * the screen it leads to.
 */
/** where the design sits on screen, so a drop from the panel can be turned into design coordinates */
data class CanvasGeometry(val root: Offset, val base: Offset, val zoom: Float, val pan: Offset) {
    fun toDesign(point: Offset): Offset {
        val local = point - root
        return Offset((local.x - base.x - pan.x) / zoom, (local.y - base.y - pan.y) / zoom)
    }
}

@Composable
fun CanvasStage(
    doc: Doc,
    palette: Palette,
    theme: Theme,
    strings: Strings,
    zoom: Float,
    pan: Offset,
    selectedFrameId: String?,
    selectedPartId: String?,
    onZoom: (Float) -> Unit,
    onPan: (Offset) -> Unit,
    fitSignal: Int,
    onSelectFrame: (String) -> Unit,
    onSelectPart: (String?) -> Unit,
    onMoveGroup: (String, Int, Int) -> Unit,
    onResizePart: (String, Int?, Int?) -> Unit,
    onRenameFrame: (String, String) -> Unit,
    onToggleDevice: (String) -> Unit,
    onFrameMenu: (Frame) -> Unit,
    onPartMenu: (Item) -> Unit,
    onTab: (Item, Int) -> Unit,
    onSetValue: (String, Int) -> Unit,
    onGeometry: (CanvasGeometry) -> Unit = {},
    dropGuide: Offset? = null,
    modifier: Modifier = Modifier,
) {
    val widths = remember(doc) { estimatedWidths(doc.groups, theme.emphasized) }
    val bounds = remember(doc) { designBounds(doc) }
    val density = LocalDensity.current
    var guides by remember { mutableStateOf(listOf<Pair<Boolean, Int>>()) }
    var dragId by remember { mutableStateOf<String?>(null) }
    var snapped by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val liveZoom by rememberUpdatedState(zoom)
    var rootAt by remember { mutableStateOf(Offset.Zero) }
    val reportRoot: (Offset) -> Unit = { rootAt = it }
    val livePan by rememberUpdatedState(pan)

    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { reportRoot(it.localToRoot(Offset.Zero)) }) {
        val viewW = constraints.maxWidth
        val viewH = constraints.maxHeight
        val designW = (bounds.r - bounds.l) * density.density * zoom
        val designH = (bounds.b - bounds.t) * density.density * zoom
        val baseX = ((viewW - designW) / 2f).coerceAtLeast(0f)
        val baseY = ((viewH - designH) / 2f).coerceAtLeast(0f)

        val fitZoom = remember(bounds, viewW, viewH, density.density) {
            val pad = 8f * density.density
            val w = ((viewW - 2 * pad) / ((bounds.r - bounds.l) * density.density)).coerceAtMost(1f)
            val h = ((viewH - 2 * pad) / ((bounds.b - bounds.t) * density.density)).coerceAtMost(1f)
            /* a fit may go below the manual zoom floor: three phone screens never fit at 25% */
            minOf(w, h).coerceIn(0.08f, 1f)
        }
        LaunchedEffect(fitSignal, fitZoom) {
            onZoom(fitZoom)
            onPan(Offset.Zero)
        }
        LaunchedEffect(rootAt, baseX, baseY, zoom, pan) {
            onGeometry(CanvasGeometry(rootAt, Offset(baseX, baseY), zoom, pan))
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                /* empty space pans, two fingers zoom around the point between them */
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, move, zoomChange, _ ->
                        if (zoomChange != 1f) {
                            val from = liveZoom
                            val to = (from * zoomChange).coerceIn(0.08f, 2.5f)
                            val k = to / from
                            val centre = centroid - Offset(baseX, baseY) - livePan
                            onZoom(to)
                            onPan(livePan + move + centre * (1 - k))
                        } else {
                            onPan(livePan + move)
                        }
                    }
                },
        ) {
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                        translationX = baseX + pan.x - bounds.l * density.density * zoom
                        translationY = baseY + pan.y - bounds.t * density.density * zoom
                    },
            ) {
                /* the arrows first, so the parts sit on top of them */
                CanvasArrows(doc, widths, palette)

                doc.frames.forEach { frame ->
                    FrameOnCanvas(
                        frame = frame,
                        doc = doc,
                        palette = palette,
                        theme = theme,
                        strings = strings,
                        widths = widths,
                        selected = frame.id == selectedFrameId,
                        selectedPartId = selectedPartId,
                        draggingId = dragId,
                        onResizePart = onResizePart,
                        onSelectFrame = onSelectFrame,
                        onSelectPart = onSelectPart,
                        onPartMenu = onPartMenu,
                        onTab = onTab,
                onSetValue = onSetValue,
                        onRename = onRenameFrame,
                        onToggleDevice = onToggleDevice,
                        onMenu = onFrameMenu,
                        onDragStart = { id -> dragId = id },
                        onMoveTo = { id, nx, ny ->
                            val g = doc.groups.firstOrNull { it.id == id }
                            if (g != null) {
                                val others = doc.groups
                                    .filter { it.id != id && frameOfGroup(it, doc.frames, widths)?.id == frame.id }
                                    .map { groupBounds(it, widths) }
                                val fr = frameRect(frame)
                                /* the part never leaves its screen */
                                val at0 = groupBounds(g, widths)
                                val w = at0.r - at0.l
                                val h = at0.b - at0.t
                                val clampedX = nx.coerceIn(fr.l - (at0.l - g.x), (fr.r - w) - (at0.l - g.x))
                                val clampedY = ny.coerceIn(fr.t - (at0.t - g.y), (fr.b - h) - (at0.t - g.y))
                                val bb = groupBounds(g.copy(x = clampedX, y = clampedY), widths)
                                val moving = Rect(bb.l, bb.t, bb.r, bb.b)
                                val (sx, sy) = snapDelta(moving, others + fr)
                                onMoveGroup(id, clampedX + sx, clampedY + sy)
                                guides = listOfNotNull(
                                    if (sx != 0) true to (if (sx > 0) moving.l else moving.r) else null,
                                    if (sy != 0) false to (if (sy > 0) moving.t else moving.b) else null,
                                )
                                /* one short tick when a guide takes hold, not on every frame */
                                val holds = sx != 0 || sy != 0
                                if (holds && !snapped) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                snapped = holds
                            }
                        },
                        onDragEnd = { dragId = null; guides = emptyList(); snapped = false },
                    )
                }

                if (guides.isNotEmpty()) GuideLines(guides, bounds, palette)
                /* while a part is carried in from the panel, two lines say exactly where it will land */
                if (dropGuide != null) DropCross(dropGuide, bounds, palette)
            }

        }
    }
}

@Composable
private fun FrameOnCanvas(
    frame: Frame,
    doc: Doc,
    palette: Palette,
    theme: Theme,
    strings: Strings,
    widths: Map<String, Int>,
    selected: Boolean,
    selectedPartId: String?,
    draggingId: String?,
    onResizePart: (String, Int?, Int?) -> Unit,
    onSelectFrame: (String) -> Unit,
    onSelectPart: (String?) -> Unit,
    onPartMenu: (Item) -> Unit,
    onTab: (Item, Int) -> Unit,
    onSetValue: (String, Int) -> Unit,
    onRename: (String, String) -> Unit,
    onToggleDevice: (String) -> Unit,
    onMenu: (Frame) -> Unit,
    onDragStart: (String) -> Unit,
    onMoveTo: (String, Int, Int) -> Unit,
    onDragEnd: () -> Unit,
) {
    val (w, h) = frameSizeOf(frame)
    val length = frameLengthOf(frame)
    val groups = doc.groups.filter { frameOfGroup(it, doc.frames, widths)?.id == frame.id }
    val radius = frameRadius(frame)

    Box(Modifier.offset(x = frame.x.dp, y = frame.y.dp)) {
        Column(Modifier.width(w.dp)) {
            /* the label above the frame: device toggle, the screen's name, its menu */
            Row(
                Modifier.height(FRAME_LABEL_H.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = { onSelectFrame(frame.id); onToggleDevice(frame.id) },
                    shape = CircleShape,
                    color = if (isPhoneFrame(frame)) palette.primaryContainer.toColor() else palette.surfaceContainerHigh.toColor(),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            M3Icons.of(if (isPhoneFrame(frame)) "android" else "web_asset"),
                            null, Modifier.size(16.dp),
                            tint = if (isPhoneFrame(frame)) palette.onPrimaryContainer.toColor() else palette.onSurfaceVariant.toColor(),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    frame.name,
                    fontSize = 13.sp,
                    color = palette.onSurfaceVariant.toColor(),
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconBtn(Icons.More, strings.more, { onMenu(frame) }, size = 32.dp)
            }
            Box(
                Modifier
                    .width(w.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(radius.dp))
                    .background((frame.bg?.let { palette.byToken(it) } ?: palette.surface).toColor())
                    .then(
                        if (draggingId != null) Modifier.shadow(
                            14.dp, RoundedCornerShape(radius.dp),
                            ambientColor = palette.primary.toColor(), spotColor = palette.primary.toColor(),
                        ) else Modifier,
                    )
                    .border(
                        width = if (selected || draggingId != null) 2.dp else 1.dp,
                        color = when {
                            draggingId != null -> palette.primary.toColor()
                            selected -> palette.primary.toColor()
                            else -> palette.outlineVariant.toColor()
                        },
                        shape = RoundedCornerShape(radius.dp),
                    )
                    .pointerInput(frame.id) { detectTapGestures(onTap = { onSelectFrame(frame.id) }) },
            ) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(radius.dp))) {
                    groups.forEach { g ->
                        GroupOnFrame(
                            group = g,
                            frame = frame,
                            palette = palette,
                            theme = theme,
                            strings = strings,
                            widths = widths,
                            selectedPartId = selectedPartId,
                            onResizePart = onResizePart,
                            onSelect = { id -> onSelectFrame(frame.id); onSelectPart(id) },
                            onMenu = onPartMenu,
                            onTab = onTab,
                            onSetValue = onSetValue,
                            onDragStart = onDragStart,
                            onMoveTo = onMoveTo,
                            onDragEnd = onDragEnd,
                        )
                    }
                    if (scrollsOf(frame)) {
                        Text(
                            "scrolls to ${length}dp",
                            fontSize = 9.sp,
                            color = palette.onSurfaceVariant.toColor().copy(alpha = 0.7f),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupOnFrame(
    group: Group,
    frame: Frame,
    palette: Palette,
    theme: Theme,
    strings: Strings,
    widths: Map<String, Int>,
    selectedPartId: String?,
    onResizePart: (String, Int?, Int?) -> Unit,
    onSelect: (String) -> Unit,
    onMenu: (Item) -> Unit,
    onTab: (Item, Int) -> Unit,
    onSetValue: (String, Int) -> Unit,
    onDragStart: (String) -> Unit,
    onMoveTo: (String, Int, Int) -> Unit,
    onDragEnd: () -> Unit,
) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val placed = layoutOf(group, widths).map { ai.m3ecanvas.core.fitInto(frame, it, rtl) }
    var acc by remember(group.id) { mutableStateOf(Offset.Zero) }
    var base by remember(group.id) { mutableStateOf(Offset(group.x.toFloat(), group.y.toFloat())) }
    var lifted by remember(group.id) { mutableStateOf(false) }
    var resizeFrom by remember(group.id) { mutableStateOf(0 to 0) }
    placed.forEach { pl ->
        val selected = pl.item.id == selectedPartId
        Box(
            Modifier
                .offset(x = (pl.x - frame.x).dp, y = (pl.y - frame.y).dp)
                .size(pl.w.dp, pl.h.dp)
                /* a picked-up part rises and grows a little, and settles back on release */
                .graphicsLayer {
                    val s = if (lifted) 1.04f else 1f
                    scaleX = s
                    scaleY = s
                    translationY = if (lifted) -4f * density else 0f
                    shadowElevation = if (lifted) 16f * density else 0f
                    shape = RoundedCornerShape(14.dp)
                    clip = false
                }
                .pointerInput(pl.item.id) {
                    /* a plain drag: no tool, no long press */
                    detectDragGestures(
                        onDragStart = {
                            onSelect(pl.item.id)
                            acc = Offset.Zero
                            base = Offset(group.x.toFloat(), group.y.toFloat())
                            lifted = true
                            onDragStart(group.id)
                        },
                        onDragEnd = { acc = Offset.Zero; lifted = false; onDragEnd() },
                        onDragCancel = { acc = Offset.Zero; lifted = false; onDragEnd() },
                        onDrag = { change, delta ->
                            change.consume()
                            acc += delta
                            onMoveTo(
                                group.id,
                                base.x.roundToInt() + (acc.x / 1f).roundToInt(),
                                base.y.roundToInt() + (acc.y / 1f).roundToInt(),
                            )
                        },
                    )
                }
                .pointerInput(pl.item.id) {
                    detectTapGestures(onTap = { onSelect(pl.item.id) })
                },
        ) {
            PartView(
                pl.item, palette, theme, strings, pl.w, pl.h,
                onAction = null,
                onTab = { i -> onTab(pl.item, i) },
                onValue = { n -> onSetValue(pl.item.id, n) },
            )
            if (selected) {
                SelectionFrame(
                    palette = palette,
                    item = pl.item,
                    onResizeStart = { resizeFrom = pl.w to pl.h },
                    onWidth = { delta ->
                        onResizePart(pl.item.id, resizeFrom.first + delta, null)
                    },
                    onHeight = { delta ->
                        onResizePart(pl.item.id, null, resizeFrom.second + delta)
                    },
                )
            }
            /* a part that answers a touch says so: a small bolt on its corner */
            if (pl.item.action != null || pl.item.longAction != null) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-7).dp).size(16.dp)
                        .clip(CircleShape).background(palette.byToken("primary").toColor())
                        .semantics { contentDescription = strings.hasEvent },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        M3Icons.of("bolt"), null, Modifier.size(10.dp),
                        tint = palette.byToken("onPrimary").toColor(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionFrame(
    palette: Palette,
    item: Item,
    onResizeStart: () -> Unit,
    onWidth: (Int) -> Unit,
    onHeight: (Int) -> Unit,
) {
    Box(Modifier.fillMaxSize().border(1.5.dp, palette.primary.toColor(), RoundedCornerShape(3.dp))) {
        /* finger-sized grips, only where moving them changes the part */
        if (resizeWidthHonoured(item.kind)) {
            ResizeGrip(Alignment.CenterStart, vertical = false, sign = -1, palette, onResizeStart, onWidth)
            ResizeGrip(Alignment.CenterEnd, vertical = false, sign = 1, palette, onResizeStart, onWidth)
        }
        if (resizeHeightHonoured(item.kind)) {
            ResizeGrip(Alignment.TopCenter, vertical = true, sign = -1, palette, onResizeStart, onHeight)
            ResizeGrip(Alignment.BottomCenter, vertical = true, sign = 1, palette, onResizeStart, onHeight)
        }
    }
}

/** a 48dp target around a small visible pill, so a finger can find it */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ResizeGrip(
    align: Alignment,
    vertical: Boolean,
    sign: Int,
    palette: Palette,
    onStart: () -> Unit,
    onDelta: (Int) -> Unit,
) {
    var acc by remember { mutableStateOf(0f) }
    Box(
        Modifier
            .align(align)
            .size(48.dp)
            .pointerInput(vertical, sign) {
                detectDragGestures(
                    onDragStart = { acc = 0f; onStart() },
                    onDrag = { change, delta ->
                        change.consume()
                        acc += if (vertical) delta.y else delta.x
                        onDelta((acc * sign).roundToInt())
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = if (vertical) 18.dp else 5.dp, height = if (vertical) 5.dp else 18.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(palette.primary.toColor()),
        )
    }
}

/** the cross a carried part lands on: a dashed line down and across, in the theme's own colour */
@Composable
private fun DropCross(at: Offset, bounds: DesignBounds, palette: Palette) {
    val colour = palette.byToken("primary").toColor()
    Canvas(
        Modifier.fillMaxSize()
            .graphicsLayer {
                scaleX = 1f; scaleY = 1f
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                translationX = -bounds.l.toFloat()
                translationY = -bounds.t.toFloat()
            },
    ) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        drawLine(colour.copy(alpha = 0.7f), Offset(at.x, bounds.t.toFloat()), Offset(at.x, bounds.b.toFloat()), 1.5f, pathEffect = dash)
        drawLine(colour.copy(alpha = 0.7f), Offset(bounds.l.toFloat(), at.y), Offset(bounds.r.toFloat(), at.y), 1.5f, pathEffect = dash)
        drawCircle(colour.copy(alpha = 0.9f), radius = 5f, center = at, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
    }
}

@Composable
private fun GuideLines(guides: List<Pair<Boolean, Int>>, bounds: DesignBounds, palette: Palette) {
    androidx.compose.foundation.Canvas(
        Modifier.offset(x = bounds.l.dp, y = bounds.t.dp)
            .size((bounds.r - bounds.l).dp, (bounds.b - bounds.t).dp),
    ) {
        val density = this.density
        guides.forEach { (vertical, at) ->
            if (vertical) {
                val x = (at - bounds.l) * density
                drawLine(palette.primary.toColor(), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            } else {
                val y = (at - bounds.t) * density
                drawLine(palette.primary.toColor(), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
        }
    }
}

/** dashed curved arrows from a part that navigates to the screen it leads to */
@Composable
private fun CanvasArrows(doc: Doc, widths: Map<String, Int>, palette: Palette) {
    if (doc.frames.isEmpty()) return
    val bounds = designBounds(doc)
    data class Link(val from: Offset, val to: Offset, val vertical: Boolean)
    val links = mutableListOf<Link>()
    for (g in doc.groups) {
        val home = frameOfGroup(g, doc.frames, widths) ?: continue
        for (pl in layoutOf(g, widths)) {
            val targets = buildList {
                pl.item.action?.let { add(it) }
                pl.item.actions.values.forEach { add(it) }
            }
            for (a in targets) {
                val f = doc.frames.firstOrNull { it.id == a.to } ?: continue
                if (f.id == home.id) continue
                val from = Offset((pl.x + pl.w / 2f), (pl.y + pl.h / 2f))
                val to = Offset(f.x.toFloat(), (f.y + frameSizeOf(f).second / 2f).toFloat())
                links += Link(from, to, true)
            }
        }
    }
    if (links.isEmpty()) return
    androidx.compose.foundation.Canvas(
        Modifier.offset(x = bounds.l.dp, y = bounds.t.dp)
            .size((bounds.r - bounds.l).dp, (bounds.b - bounds.t).dp),
    ) {
        val d = density
        links.forEach { link ->
            val from = Offset((link.from.x - bounds.l) * d, (link.from.y - bounds.t) * d)
            val to = Offset((link.to.x - bounds.l) * d, (link.to.y - bounds.t) * d)
            val dx = (to.x - from.x)
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(from.x, from.y)
                cubicTo(from.x + dx * 0.45f, from.y, to.x - dx * 0.45f, to.y, to.x, to.y)
            }
            drawPath(
                path,
                palette.primary.toColor().copy(alpha = 0.55f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                ),
            )
            /* the arrowhead points at the screen it enters */
            val head = 6.dp.toPx()
            val dir = if (dx >= 0) 1 else -1
            val headPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(to.x, to.y)
                lineTo(to.x - head * dir, to.y - head * 0.7f)
                lineTo(to.x - head * dir, to.y + head * 0.7f)
                close()
            }
            drawPath(headPath, palette.primary.toColor().copy(alpha = 0.7f))
        }
    }
}

/** the icons the stage itself needs, kept apart from the document's own names */
object Icons {
    val Plus = M3Icons.of("add")
    val Minus = M3Icons.of("horizontal_rule")
    val More = M3Icons.of("more_vert")
}
