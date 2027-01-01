package ai.m3ecanvas.ui.screens

import kotlin.math.roundToInt
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import ai.m3ecanvas.ui.components.AppField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import ai.m3ecanvas.ui.components.TextPill
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.canvas.CanvasStage
import ai.m3ecanvas.ui.components.Capsule
import androidx.compose.foundation.layout.widthIn
import ai.m3ecanvas.ui.components.MenuRow
import ai.m3ecanvas.ui.theme.pressScale
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.Logo
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.theme.toColor
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.navigationBarsPadding

enum class Panel { Parts, Add, Layers, Theme, Ai, Inspector }

/**
 * The designer: a rail of panels, the tool strip, the canvas, and the inspector. On a phone the
 * panels are bottom sheets and the extra tools live behind ⋮; from tablet width upwards the rail,
 * the canvas and the panel stand as three columns.
 */
@Composable
fun DesignerScreen(model: AppModel) {
    val s = model.strings
    val doc = model.doc ?: return
    val palette = model.paletteFor(doc)
    val theme = doc.themeOrDefault
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val expanded = configuration.screenWidthDp >= 840

    var zoom by remember { mutableStateOf(0.62f) }
    var fitSignal by remember { mutableStateOf(0) }
    var pan by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var panel by remember { mutableStateOf(Panel.Parts) }
    var sheet by remember { mutableStateOf<Panel?>(null) }
    var detent by remember { mutableStateOf(0.5f) }
    var moreMenu by remember { mutableStateOf(false) }
    var geometry by remember { mutableStateOf<ai.m3ecanvas.ui.canvas.CanvasGeometry?>(null) }
    var dragKind by remember { mutableStateOf<ai.m3ecanvas.core.Kind?>(null) }
    var dragAt by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var rootAt by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var dropGuide by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    fun dropDragged() {
        val kind = dragKind ?: return
        val g = geometry
        dragKind = null
        dropGuide = null
        if (g == null) return
        val p = g.toDesign(dragAt)
        model.dropPart(kind, p.x.roundToInt(), p.y.roundToInt())
        /* one short tick says the part has landed */
        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
    }

    /* the panel leaves the moment the part is lifted, so the canvas is bare under the finger */
    val startDrag: (ai.m3ecanvas.core.Kind, androidx.compose.ui.geometry.Offset) -> Unit = { kind, at ->
        dragKind = kind
        dragAt = at
        sheet = null
    }
    val moveDrag: (androidx.compose.ui.geometry.Offset) -> Unit = { at ->
        dragAt = at
        dropGuide = geometry?.toDesign(at)
    }
    val liveDrag by androidx.compose.runtime.rememberUpdatedState(dragKind)
    val liveRoot by androidx.compose.runtime.rememberUpdatedState(rootAt)

    LaunchedEffect(model.selectedPartId) {
        if (!expanded && model.selectedPartId != null) {
            sheet = Panel.Inspector
            detent = 0.5f
        }
    }

    fun exportProject() {
        val bundle = model.meta?.id?.let { model.bundleFor(it) }
        if (bundle == null) {
            model.notice = s.nothingToExport
            return
        }
        val name = ai.m3ecanvas.data.ProjectBundleCodec.safeName(bundle.title)
        val f = java.io.File(context.cacheDir, "$name.bnaa")
        f.writeBytes(ai.m3ecanvas.data.ProjectBundleCodec.zipBytes(bundle, manifest = true))
        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".files", f)
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                s.export,
            ),
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        /* the bar, the canvas and the dock are one surface: no band appears behind the dock */
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        topBar = {
            /* the exit stands alone on the start edge, 12dp from it; the five tools sit together on the
               far edge, so a right-to-left interface reads: more, download, play, redo, undo, gap, exit */
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                /* the way out is pinned to the physical right edge: first in a right-to-left row,
                   last in a left-to-right one, so the thumb finds it in the same place either way */
                val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
                    androidx.compose.ui.unit.LayoutDirection.Rtl
                if (rtl) {
                    IconBtn(
                        M3Icons.of("logout"), s.exit, { model.exitToProjects() },
                        modifier = Modifier.testTag("designer-exit"),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconBtn(M3Icons.of("undo"), s.undo, { model.undo() }, enabled = model.canUndo)
                IconBtn(M3Icons.of("redo"), s.redo, { model.redo() }, enabled = model.canRedo)
                IconBtn(M3Icons.of("play_arrow"), s.preview, { model.go(Route.Preview) })
                IconBtn(M3Icons.of("install_mobile"), s.buildApk, { model.go(Route.Build) })
                Box {
                    IconBtn(
                        M3Icons.of("more_vert"), s.more, { moreMenu = true },
                        modifier = Modifier.testTag("designer-more"),
                    )
                    /* three ways out of the canvas, each with its icon; the menu is as tall as they are */
                    AppMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                        MenuRow(s.projects, M3Icons.of("folder")) { moreMenu = false; model.exitToProjects() }
                        MenuRow(s.export, M3Icons.of("share")) { moreMenu = false; exportProject() }
                        MenuRow(s.codeEditor, M3Icons.of("code")) { moreMenu = false; model.openCode() }
                    }
                }
                if (!rtl) {
                    IconBtn(
                        M3Icons.of("logout"), s.exit, { model.exitToProjects() },
                        modifier = Modifier.testTag("designer-exit"),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        },
        bottomBar = {
            if (!expanded && sheet == null) {
                DesignerDock(
                    selected = sheet,
                    onPick = { p ->
                        if (p == Panel.Ai) model.go(Route.AiChat) else {
                            sheet = if (sheet == p) null else p
                            if (sheet != null) detent = 0.5f
                        }
                    },
                )
            }
        },
    ) { pad ->
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(pad)
                .onGloballyPositioned { rootAt = it.localToRoot(androidx.compose.ui.geometry.Offset.Zero) }
                /* the whole window follows the carried part: the panel it started in is already gone,
                   so the pointer stream is read here, where it never stops */
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            if (liveDrag == null) continue
                            val change = event.changes.firstOrNull() ?: continue
                            dragAt = liveRoot + change.position
                            dropGuide = geometry?.toDesign(dragAt)
                            if (event.changes.none { it.pressed }) dropDragged()
                        }
                    }
                },
        ) {
            val wide = maxWidth >= 840.dp
            /* with the panel over the lower half, the part being edited is brought into the upper half */
            val density = androidx.compose.ui.platform.LocalDensity.current
            LaunchedEffect(model.selectedPartId, sheet, detent, maxHeight) {
                if (wide || sheet == null) return@LaunchedEffect
                val id = model.selectedPartId ?: return@LaunchedEffect
                val g = geometry ?: return@LaunchedEffect
                val group = model.groupOf(id) ?: return@LaunchedEffect
                val widths = ai.m3ecanvas.core.estimatedWidths(doc.groups, theme.emphasized)
                val bb = ai.m3ecanvas.core.groupBounds(group, widths)
                val visible = with(density) { (maxHeight * (1f - detent)).toPx() }
                val pad = 12f * density.density
                val top = g.base.y + pan.y + bb.t * g.zoom
                val bottom = g.base.y + pan.y + bb.b * g.zoom
                var dy = 0f
                if (bottom > visible - pad) dy = visible - pad - bottom
                if (top + dy < pad) dy = pad - top
                if (dy != 0f) pan = pan.copy(y = pan.y + dy)
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    DesignerRail(
                        selected = panel,
                        onPick = { p ->
                            when (p) {
                                Panel.Add -> model.addFrame()
                                Panel.Ai -> model.go(Route.AiChat)
                                else -> panel = p
                            }
                        },
                        onSettings = { model.go(Route.Settings) },
                        onCode = { model.openCode() },
                    )
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        CanvasArea(
                            model, doc, palette, theme, zoom, pan, { zoom = it }, { pan = it }, fitSignal, { fitSignal++ },
                            { geometry = it }, dropGuide,
                        ) {
                            panel = Panel.Inspector
                        }
                    }
                    Surface(
                        modifier = Modifier.width(376.dp).fillMaxHeight(),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                    ) {
                        Box(Modifier.padding(8.dp)) {
                            PanelContent(
                                model, panel, doc, palette, theme,
                                onPartDragStart = startDrag,
                                onPartDragMove = moveDrag,
                                onPartDragEnd = { dropDragged() },
                            )
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxSize()) {
                    CanvasArea(
                        model, doc, palette, theme, zoom, pan, { zoom = it }, { pan = it }, fitSignal, { fitSignal++ },
                        { geometry = it }, dropGuide,
                    ) {}
                }
            }

            /* the part under the finger while it is being carried to the canvas */
            val carried = dragKind
            if (carried != null) {
                val local = dragAt - rootAt
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .offset { androidx.compose.ui.unit.IntOffset((local.x - 56f).roundToInt(), (local.y - 30f).roundToInt()) }
                        .size(112.dp, 60.dp),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(M3Icons.of(ai.m3ecanvas.core.spec(carried).paletteIcon), null, Modifier.size(18.dp))
                        Text(
                            s.kindLabel(carried) ?: ai.m3ecanvas.core.spec(carried).label,
                            style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            /* the panel: a sheet in the same window, half the screen or all of it, dragged by its head */
            val open = sheet
            if (open != null && !wide) {
                val full = maxHeight
                val height = full * detent
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.32f))
                            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { sheet = null }
                            .semantics { contentDescription = s.close },
                    )
                    Surface(
                        shape = ai.m3ecanvas.ui.theme.Radii.sheet,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 16.dp,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(height)
                            .navigationBarsPadding(),
                    ) {
                        Column(Modifier.fillMaxSize()) {
                            Box(
                                Modifier.fillMaxWidth().height(32.dp).pointerInput(full) {
                                    detectVerticalDragGestures(
                                        onDragStart = { },
                                        onDragEnd = {
                                            detent = if (detent < 0.35f) 0.5f else if (detent < 0.75f) 0.5f else 1f
                                        },
                                    ) { change, dy ->
                                        change.consume()
                                        detent = (detent - dy / (full.toPx())).coerceIn(0.2f, 1f)
                                    }
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(width = 40.dp, height = 4.dp)
                                        .clip(ai.m3ecanvas.ui.theme.Radii.pill)
                                        .background(MaterialTheme.colorScheme.outlineVariant),
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    when (open) {
                                        Panel.Parts -> s.parts
                                        Panel.Layers -> s.layers
                                        Panel.Theme -> s.theme
                                        Panel.Ai -> s.ai
                                        Panel.Inspector -> s.properties
                                        Panel.Add -> s.addScreen
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconBtn(
                                    M3Icons.of(if (detent > 0.75f) "expand_more" else "expand_less"),
                                    if (detent > 0.75f) s.halfSheet else s.fullSheet,
                                    { detent = if (detent > 0.75f) 0.5f else 1f },
                                    container = Color.Transparent,
                                )
                                IconBtn(M3Icons.of("close"), s.close, { sheet = null }, container = Color.Transparent)
                            }
                            Box(Modifier.fillMaxSize().padding(bottom = 16.dp)) {
                                PanelContent(
                                    model, open, doc, palette, theme,
                                    onPartDragStart = startDrag,
                                    onPartDragMove = moveDrag,
                                    onPartDragEnd = { dropDragged() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** marks the drawn design, so tests can tell the design from the app around it */
const val DESIGN_SURFACE = "design-surface"

@Composable
private fun CanvasArea(
    model: AppModel,
    doc: ai.m3ecanvas.core.Doc,
    palette: Palette,
    theme: Theme,
    zoom: Float,
    pan: androidx.compose.ui.geometry.Offset,
    onZoom: (Float) -> Unit,
    onPan: (androidx.compose.ui.geometry.Offset) -> Unit,
    fitSignal: Int,
    onFit: () -> Unit,
    onGeometry: (ai.m3ecanvas.ui.canvas.CanvasGeometry) -> Unit,
    dropGuide: androidx.compose.ui.geometry.Offset? = null,
    onInspect: () -> Unit,
) {
    val s = model.strings
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.fillMaxSize()) {
        CanvasStage(
            modifier = Modifier.fillMaxSize().testTag(DESIGN_SURFACE),
            doc = doc,
            palette = palette,
            theme = theme,
            strings = s,
            zoom = zoom,
            pan = pan,
            fitSignal = fitSignal,
            selectedFrameId = model.selectedFrameId,
            selectedPartId = model.selectedPartId,
            onZoom = onZoom,
            onPan = onPan,
            onSelectFrame = { model.selectedFrameId = it },
            onSelectPart = { model.selectedPartId = it; onInspect() },
            onMoveGroup = { id, x, y -> model.moveGroup(id, x, y) },
            onResizePart = { id, w, h -> model.resizePart(id, w, h) },
            onRenameFrame = { id, name -> model.updateFrame(id) { f -> f.copy(name = name) } },
            onToggleDevice = { id -> model.toggleFrameDevice(id) },
            onFrameMenu = { frame -> model.selectedFrameId = frame.id },
            onPartMenu = { item -> model.selectedPartId = item.id; onInspect() },
            onTab = { item, index -> model.updatePart(item.id) { it.copy(selected = index) } },
            onSetValue = { id, n -> model.updatePart(id) { it.copy(value = n) } },
            onGeometry = onGeometry,
            dropGuide = dropGuide,
        )
        /* the canvas' own controls: only the zoom, since everything else has a home */
        Row(
            Modifier.align(Alignment.BottomEnd).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = ai.m3ecanvas.ui.theme.Lift.raised,
                modifier = Modifier.testTag("zoom-bar"),
            ) {
                Row(Modifier.padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBtn(M3Icons.of("zoom_out"), s.zoomOut, { onZoom((zoom - 0.1f).coerceAtLeast(0.1f)) }, container = Color.Transparent, size = 34.dp)
                    Text("${(zoom * 100).toInt()}%", fontSize = 12.sp, modifier = Modifier.padding(horizontal = 2.dp))
                    IconBtn(M3Icons.of("zoom_in"), s.zoomIn, { onZoom((zoom + 0.1f).coerceAtMost(2.5f)) }, container = Color.Transparent, size = 34.dp)
                    IconBtn(M3Icons.of("open_in_full"), s.fit, onFit, container = Color.Transparent, size = 34.dp)
                }
            }
        }
    }
}

@Composable
private fun DesignerRail(
    selected: Panel,
    onPick: (Panel) -> Unit,
    onSettings: () -> Unit,
    onCode: () -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    /* a landscape phone has 412dp of height: the tiles drop their labels so all seven still fit */
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 560
    Column(
        Modifier.width(88.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Logo(size = 30.dp, showName = false)
        Spacer(Modifier.height(12.dp))
        /* a short window scrolls the rail instead of squeezing its last tiles */
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            listOf(
                Triple(Panel.Parts, "layers", s.parts),
                Triple(Panel.Add, "add", s.add),
                Triple(Panel.Layers, "dashboard", s.layers),
                Triple(Panel.Ai, "smart_toy", s.ai),
                Triple(Panel.Inspector, "tune", s.properties),
            ).forEach { (p, icon, label) ->
                RailItem(icon, label, selected == p, compact = compact) { onPick(p) }
            }
        }
        Spacer(Modifier.weight(0.02f))
        RailItem("language", s.language, compact = compact) { onSettings() }
        RailItem("code", s.codeEditor, compact = compact) { onCode() }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RailItem(icon: String, label: String, selected: Boolean = false, compact: Boolean = false, onClick: () -> Unit) {
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(20.dp))
            .pressScale(source)
            .clickable(interactionSource = source, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .semantics { contentDescription = label }
            .heightIn(min = if (compact) 48.dp else 60.dp)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = ai.m3ecanvas.ui.theme.Radii.icon,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            contentColor = fg,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
            ),
            shadowElevation = ai.m3ecanvas.ui.theme.Lift.button,
            modifier = Modifier.size(if (compact) 32.dp else 38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(M3Icons.of(icon), null, Modifier.size(if (compact) 16.dp else 19.dp), tint = fg)
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = if (compact) 9.sp else 10.sp,
            maxLines = 1,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** the phone's four doors: floating discs over the canvas, their names underneath, no bar behind */
@Composable
private fun DesignerDock(selected: Panel?, onPick: (Panel) -> Unit) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
    ) {
        DockItem("layers", s.parts, selected == Panel.Parts) { onPick(Panel.Parts) }
        DockItem("dashboard", s.layers, selected == Panel.Layers) { onPick(Panel.Layers) }
        DockItem("smart_toy", s.ai, selected == Panel.Ai, gradient = true) { onPick(Panel.Ai) }
        DockItem("tune", s.properties, selected == Panel.Inspector) { onPick(Panel.Inspector) }
    }
}

@Composable
private fun DockItem(icon: String, label: String, selected: Boolean, gradient: Boolean = false, onClick: () -> Unit) {
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val fg = if (selected || gradient) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .widthIn(min = 72.dp)
            .clip(RoundedCornerShape(24.dp))
            .pressScale(source)
            .clickable(
                interactionSource = source,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
            .semantics { contentDescription = label }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = ai.m3ecanvas.ui.theme.Radii.icon,
            color = when {
                gradient -> Color.Transparent
                selected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surface
            },
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else fg,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (gradient || selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
            ),
            shadowElevation = ai.m3ecanvas.ui.theme.Lift.dock,
            modifier = Modifier.size(52.dp),
        ) {
            Box(
                if (gradient) Modifier.background(ai.m3ecanvas.ui.components.aiGradient()) else Modifier,
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    M3Icons.of(icon), null, Modifier.size(24.dp),
                    tint = if (selected || gradient) Color.White else fg,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, maxLines = 1, color = fg)
    }
}

@Composable
private fun PanelContent(
    model: AppModel,
    panel: Panel,
    doc: ai.m3ecanvas.core.Doc,
    palette: Palette,
    theme: Theme,
    onPartDragStart: (ai.m3ecanvas.core.Kind, androidx.compose.ui.geometry.Offset) -> Unit = { _, _ -> },
    onPartDragMove: (androidx.compose.ui.geometry.Offset) -> Unit = {},
    onPartDragEnd: () -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
        when (panel) {
            Panel.Parts -> PartsPanel(model, Modifier, onPartDragStart, onPartDragMove, onPartDragEnd)
            Panel.Layers -> LayersPanel(model)
            Panel.Theme -> ThemePanel(model)
            Panel.Ai -> AiPanel(model, embedded = true)
            Panel.Inspector -> Inspector(model)
            Panel.Add -> {
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    ) {
                        doc.frames.forEach { f ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    f.name,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                IconBtn(
                                    M3Icons.of("delete"),
                                    model.strings.delete,
                                    { model.deleteFrame(f.id) },
                                )
                            }
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        PrimaryCapsule(
                            model.strings.addScreen,
                            { model.addFrame() },
                            icon = M3Icons.of("add"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
