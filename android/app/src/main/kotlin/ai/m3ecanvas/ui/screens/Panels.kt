package ai.m3ecanvas.ui.screens

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.itemsIndexed
import kotlin.math.roundToInt
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import ai.m3ecanvas.ui.components.TextPill
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Category
import ai.m3ecanvas.core.ColorScience
import ai.m3ecanvas.core.KIND_ORDER
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.PALETTE_HIDDEN
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.core.ShapeScale
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.groupBounds
import ai.m3ecanvas.core.layoutOf
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.FieldLabel
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.KeyValueRow
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.SectionTitle
import ai.m3ecanvas.ui.components.Swatch
import ai.m3ecanvas.ui.components.ThinRule
import ai.m3ecanvas.ui.theme.LocalPalette
import ai.m3ecanvas.ui.theme.toColor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.unit.sp

/* ---------------- parts ---------------- */
@Composable
fun PartsPanel(
    model: AppModel,
    modifier: Modifier = Modifier,
    onDragStart: (Kind, androidx.compose.ui.geometry.Offset) -> Unit = { _, _ -> },
    onDragMove: (androidx.compose.ui.geometry.Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    val s = model.strings
    var query by remember { mutableStateOf("") }
    var collapsed by remember { mutableStateOf(setOf<String>()) }
    val all = KIND_ORDER.filter { it !in PALETTE_HIDDEN }
    val matched = all.filter { (s.kindLabel(it) ?: spec(it).label).contains(query, true) }
    val favorites = all.filter { it in model.favorites }
    val fromLibraries = model.libraryParts()
    val toggle: (String) -> Unit = { key -> collapsed = if (key in collapsed) collapsed - key else collapsed + key }

    Column(modifier) {
        /* the search never scrolls away: the grid below it takes the rest of the panel */
        CompactSearch(query, { query = it }, s.search)
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            if (matched.isEmpty()) {
                item(span = { GridItemSpan(4) }) {
                    Text(s.noMatch, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                }
            }
            if (favorites.isNotEmpty() && query.isBlank()) {
                band("favorites", s.favorites, collapsed, toggle) {
                    tiles("fav", favorites, model, onDragStart, onDragMove, onDragEnd)
                }
            }
            if (model.recentParts.isNotEmpty() && query.isBlank()) {
                band("recent", s.recentParts, collapsed, toggle) {
                    tiles("recent", model.recentParts, model, onDragStart, onDragMove, onDragEnd)
                }
            }
            if (fromLibraries.isNotEmpty() && query.isBlank()) {
                band("libs", s.libraries, collapsed, toggle) {
                    tiles("lib", fromLibraries.map { it.second.second }, model, onDragStart, onDragMove, onDragEnd)
                }
            }
            Category.entries.forEach { cat ->
                val parts = matched.filter { spec(it).category == cat }
                if (parts.isEmpty()) return@forEach
                band("cat:${cat.name}", s.categoryLabel(cat), collapsed, toggle) {
                    tiles("cat:${cat.name}", parts, model, onDragStart, onDragMove, onDragEnd)
                }
            }
        }
    }
}

/** the one search field, kept at the top while the grid scrolls under it */
@Composable
private fun CompactSearch(value: String, onChange: (String) -> Unit, hint: String) {
    AppField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, fontSize = 13.sp) },
        leadingIcon = { Icon(M3Icons.of("search"), null, Modifier.size(18.dp)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

/** a folding heading and, under it, its tiles; four to a row */
private fun LazyGridScope.band(
    key: String,
    title: String,
    collapsed: Set<String>,
    onToggle: (String) -> Unit,
    body: LazyGridScope.() -> Unit,
) {
    item(span = { GridItemSpan(4) }, key = key) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onToggle(key) }.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                M3Icons.of(if (key in collapsed) "expand_more" else "expand_less"),
                null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (key !in collapsed) body()
}

private fun LazyGridScope.tiles(
    band: String,
    parts: List<Kind>,
    model: AppModel,
    onDragStart: (Kind, androidx.compose.ui.geometry.Offset) -> Unit,
    onDragMove: (androidx.compose.ui.geometry.Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    /* a part can sit in two bands at once, so the band is part of the key */
    items(parts.size, key = { i -> "$band:${parts[i].name}" }) { i ->
        PartTile(parts[i], model, onDragStart, onDragMove, onDragEnd)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PartTile(
    kind: Kind,
    model: AppModel,
    onDragStart: (Kind, androidx.compose.ui.geometry.Offset) -> Unit,
    onDragMove: (androidx.compose.ui.geometry.Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    val s = model.strings
    val sp = spec(kind)
    val favorite = kind in model.favorites
    var menu by remember { mutableStateOf(false) }
    /* the tile's own place on screen, so a drag can be told where it was let go */
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .onGloballyPositioned { origin = it.localToRoot(androidx.compose.ui.geometry.Offset.Zero) }
            /* a short press lifts the part out of the panel, and the finger carries it from there */
            .pointerInput(kind) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { p ->
                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onDragStart(kind, origin + p)
                    },
                    onDrag = { change, _ -> change.consume(); onDragMove(origin + change.position) },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                )
            }
            .combinedClickable(
                onClick = { model.addPart(kind) },
                onLongClick = { menu = true },
            ),
    ) {
        Box {
            Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(M3Icons.of(sp.paletteIcon), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    s.kindLabel(kind) ?: sp.label,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (favorite) {
                Icon(
                    M3Icons.of("star"), null,
                    Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 3.dp).size(10.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(if (favorite) s.unfavorite else s.favorite) },
                    onClick = { menu = false; model.toggleFavorite(kind) },
                )
                DropdownMenuItem(
                    text = { Text(s.addToCanvas) },
                    onClick = { menu = false; model.addPart(kind) },
                )
            }
        }
    }
}

/* ---------------- layers ---------------- */
@Composable
fun LayersPanel(model: AppModel, modifier: Modifier = Modifier) {
    val s = model.strings
    val doc = model.doc ?: return
    val frame = doc.frames.firstOrNull { it.id == model.selectedFrameId } ?: doc.frames.firstOrNull()
    val widths = remember(doc) { estimatedWidths(doc.groups, doc.themeOrDefault.emphasized) }
    val all = doc.groups.filter { frameOfGroup(it, doc.frames, widths)?.id == frame?.id }

    var query by remember { mutableStateOf("") }
    var collapsed by remember { mutableStateOf(setOf<String>()) }
    var renameId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableStateOf(0f) }
    var hover by remember { mutableStateOf(-1) }

    /* newest first, as the canvas stacks them; a search hides what does not match */
    val ordered = all.reversed().filter { g ->
        query.isBlank() || g.items.any { it.label.contains(query, true) } ||
            g.items.any { (s.kindLabel(it.kind) ?: "").contains(query, true) }
    }
    val rowHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }

    Column(modifier) {
        SectionTitle(s.layers)
        AppField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.search) },
            leadingIcon = { Icon(M3Icons.of("search"), null, Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("layers-search"),
        )
        Spacer(Modifier.height(6.dp))
        if (ordered.isEmpty()) {
            Text(
                s.layersEmpty,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn {
            itemsIndexed(ordered, key = { _, g -> g.id }) { index, g ->
                val item = g.items.first()
                val selected = g.items.any { it.id == model.selectedPartId }
                val isCollapsed = g.id in collapsed
                val dropping = dragId != null && hover == index
                Column(Modifier.fillMaxWidth()) {
                    if (dropping) {
                        Box(
                            Modifier.fillMaxWidth().height(2.dp)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("drop-line"),
                        )
                    }
                    Surface(
                        onClick = {
                            model.selectedPartId = item.id
                            model.selectedFrameId = frame?.id
                        },
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        shape = ai.m3ecanvas.ui.theme.Radii.tile,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp).testTag("layer-${g.id}"),
                    ) {
                        Row(
                            Modifier
                                .heightIn(min = 48.dp)
                                .pointerInput(g.id, ordered) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { dragId = g.id; dragDy = 0f; hover = index },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragDy += amount.y
                                            val steps = (dragDy / rowHeightPx).roundToInt()
                                            hover = (index + steps).coerceIn(0, ordered.lastIndex)
                                        },
                                        onDragEnd = {
                                            val from = dragId
                                            val to = ordered.getOrNull(hover)?.id
                                            if (from != null && to != null && from != to) {
                                                if (model.canMoveGroup(from, to)) model.moveGroupBefore(from, to)
                                                else model.notice = s.cannotDropHere
                                            }
                                            dragId = null; hover = -1; dragDy = 0f
                                        },
                                        onDragCancel = { dragId = null; hover = -1; dragDy = 0f },
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(48.dp).clickable {
                                    collapsed = if (isCollapsed) collapsed - g.id else collapsed + g.id
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    M3Icons.of(if (isCollapsed) "chevron_right" else "expand_more"),
                                    s.layers,
                                    Modifier.size(18.dp),
                                )
                            }
                            Icon(M3Icons.of(spec(item.kind).paletteIcon), null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.label.ifBlank { s.kindLabel(item.kind) ?: spec(item.kind).label },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (g.items.size > 1 && !isCollapsed) {
                                    Text(
                                        "${g.items.size} ${s.parts}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) fgMuted(selected) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (g.locked) {
                                Icon(M3Icons.of("lock"), s.locked, Modifier.size(15.dp))
                                Spacer(Modifier.width(2.dp))
                            }
                            IconBtn(M3Icons.of(if (g.locked) "lock" else "lock_open"), if (g.locked) s.unlock else s.lock, {
                                model.toggleGroupLock(g.id)
                            }, size = 28.dp)
                            IconBtn(M3Icons.of("expand_less"), s.up, { model.reorderPart(item.id, true) }, size = 28.dp)
                            IconBtn(M3Icons.of("expand_more"), s.down, { model.reorderPart(item.id, false) }, size = 28.dp)
                            IconBtn(M3Icons.of("more_vert"), s.more, { renameId = g.id; renameText = item.label }, size = 28.dp)
                        }
                    }
                    /* the parts inside the layer, one level down */
                    if (!isCollapsed && g.items.size > 1) {
                        g.items.forEach { child ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .padding(start = 40.dp, end = 12.dp)
                                    .clickable {
                                        model.selectedPartId = child.id
                                        model.selectedFrameId = frame?.id
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    M3Icons.of(spec(child.kind).paletteIcon),
                                    null,
                                    Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    child.label.ifBlank { s.kindLabel(child.kind) ?: spec(child.kind).label },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (child.id == model.selectedPartId) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            item {
                ThinRule(Modifier.padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Capsule(s.addScreen, { model.addFrame() })
                    if (frame != null) Capsule(s.deleteScreen, { model.deleteFrame(frame.id) })
                }
            }
        }
    }

    renameId?.let { id ->
        AppDialog(
            onDismissRequest = { renameId = null },
            title = { Text(s.rename) },
            text = {
                Column {
                    AppField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text(s.name) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rename-field"),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Capsule(s.duplicate, { model.duplicateGroup(id); renameId = null }, tonal = true, icon = M3Icons.of("content_copy"))
                        Capsule(s.delete, {
                            model.doc?.groups?.firstOrNull { it.id == id }?.items?.firstOrNull()?.let { model.deletePart(it.id) }
                            renameId = null
                        }, tonal = true, icon = M3Icons.of("delete"))
                    }
                }
            },
            confirmButton = {
                TextPill(onClick = {
                    if (renameText.isNotBlank()) model.renameGroup(id, renameText.trim())
                    renameId = null
                }) { Text(s.save) }
            },
            dismissButton = { TextPill(onClick = { renameId = null }) { Text(s.cancel) } },
        )
    }
}

@Composable
private fun fgMuted(selected: Boolean) =
    if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant

/* ---------------- theme ---------------- */
@Composable
fun ThemePanel(model: AppModel, modifier: Modifier = Modifier) {
    val s = model.strings
    val doc = model.doc ?: return
    val theme = doc.themeOrDefault
    val palette = model.paletteFor(doc)
    var tab by remember { mutableStateOf("colors") }

    Column(modifier) {
        SectionTitle(s.theme)
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("colors" to s.colors, "shape" to s.shape, "typography" to s.typography, "motion" to s.motion).forEach { (key, label) ->
                Capsule(label, { tab = key }, selected = tab == key, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                when (tab) {
                    "colors" -> ColorsTab(model, doc, theme, palette)
                    "shape" -> ShapeTab(model, theme)
                    "typography" -> TypeTab(model, theme)
                    else -> MotionTab(model, theme)
                }
            }
        }
    }
}

@Composable
private fun ColorsTab(model: AppModel, doc: ai.m3ecanvas.core.Doc, theme: Theme, palette: Palette) {
    val s = model.strings
    FieldLabel(s.brightness)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Capsule(s.light, { model.updateTheme { it.copy(dark = false, bothModes = false) } }, selected = !theme.dark && !theme.bothModes, modifier = Modifier.weight(1f))
        Capsule(s.dark, { model.updateTheme { it.copy(dark = true, bothModes = false) } }, selected = theme.dark && !theme.bothModes, modifier = Modifier.weight(1f))
        Capsule(s.bothModes, { model.updateTheme { it.copy(bothModes = true, dark = false) } }, selected = theme.bothModes, modifier = Modifier.weight(1f))
    }
    FieldLabel(s.contrast)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            ColorScience.Contrast.Standard to s.contrastStandard,
            ColorScience.Contrast.Medium to s.contrastMedium,
            ColorScience.Contrast.High to s.contrastHigh,
        ).forEach { (c, label) ->
            Capsule(label, { model.updateTheme { it.copy(contrast = c) } }, selected = theme.contrast == c, modifier = Modifier.weight(1f))
        }
    }

    SectionTitle(s.palettes)
    /* four to a row: eight cells across the panel leave 41dp each, which is less than a finger */
    val swatches = Palettes.ALL.map { it.key to it.label } + ("custom" to s.customColor)
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        swatches.chunked(4).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.forEach { (key, label) ->
                    PaletteSwatch(
                        label = label,
                        selected = doc.paletteKey == key,
                        fill = if (key == "custom") {
                            androidx.compose.ui.graphics.Brush.sweepGradient(
                                listOf("#6750A4", "#0B57D0", "#2E6A45", "#984061", "#8B5000", "#00696E", "#6750A4").map { it.toColor() },
                            )
                        } else {
                            val c = Palettes.byKey(key).primary.toColor()
                            androidx.compose.ui.graphics.Brush.linearGradient(listOf(c, c))
                        },
                        onClick = { model.setPalette(key) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    var seed by remember(doc.customPalette?.seed) { mutableStateOf(doc.customPalette?.seed ?: palette.primary) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        FieldLabel(s.seedColor)
        Spacer(Modifier.weight(1f))
        Text(palette.seed ?: palette.primary, style = MaterialTheme.typography.labelMedium)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        AppField(
            value = seed,
            onValueChange = { seed = it },
            singleLine = true,
            label = { Text("#RRGGBB") },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        )
        Spacer(Modifier.width(8.dp))
        Capsule(s.useThis, {
            if (ColorScience.isHex(seed)) {
                model.setCustomPalette(ColorScience.schemeFromSeed(seed, s.customColor))
            }
        }, tonal = true)
    }
    Text(s.seedHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))

    /* the roles, as the scheme sets them */
    SectionTitle(s.fineTune)
    val roles = listOf(
        "primary" to palette.primary, "onPrimary" to palette.onPrimary,
        "primaryContainer" to palette.primaryContainer, "onPrimaryContainer" to palette.onPrimaryContainer,
        "secondary" to palette.secondary, "secondaryContainer" to palette.secondaryContainer,
        "tertiaryContainer" to palette.tertiaryContainer, "surface" to palette.surface,
        "surfaceContainer" to palette.surfaceContainer, "surfaceContainerHigh" to palette.surfaceContainerHigh,
        "surfaceContainerHighest" to palette.surfaceContainerHighest, "onSurface" to palette.onSurface,
        "onSurfaceVariant" to palette.onSurfaceVariant, "outline" to palette.outline,
        "outlineVariant" to palette.outlineVariant, "inverseSurface" to palette.inverseSurface,
        "error" to palette.error, "errorContainer" to palette.errorContainer,
    )
    roles.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { (role, hex) ->
                Row(Modifier.weight(1f).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Swatch(hex, size = 22.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(role, fontSize = 11.sp, maxLines = 1)
                        Text(hex, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(s.dynamicColor, style = MaterialTheme.typography.titleSmall)
            Text(
                if (doc.dynamicColor) s.dynamicOnHint else s.dynamicOffHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = doc.dynamicColor, onCheckedChange = { model.setDynamic(it) })
    }
}

@Composable
private fun ShapeTab(model: AppModel, theme: Theme) {
    val s = model.strings
    Text(s.shapeHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
    Spacer(Modifier.height(8.dp))
    listOf(
        ShapeScale.Square to s.shapeSquare,
        ShapeScale.Rounded to s.shapeRounded,
        ShapeScale.Full to s.shapeFull,
    ).forEach { (scale, label) ->
        val selected = theme.shape == scale
        Surface(
            onClick = { model.updateTheme { it.copy(shape = scale) } },
            shape = RoundedCornerShape(20.dp),
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp, horizontal = 4.dp),
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                val r = when (scale) { ShapeScale.Square -> 4.dp; ShapeScale.Rounded -> 16.dp; ShapeScale.Full -> 28.dp }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(r)).background(MaterialTheme.colorScheme.primary))
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(r)).background(MaterialTheme.colorScheme.primaryContainer))
                    Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer))
                }
                Spacer(Modifier.width(16.dp))
                Text(label, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun TypeTab(model: AppModel, theme: Theme) {
    val s = model.strings
    FieldLabel(s.fontFamily)
    ai.m3ecanvas.core.FontKey.entries.map { it to ai.m3ecanvas.core.BundledFonts.labelOf(it) }.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { (key, label) ->
                Capsule(label, { model.updateTheme { it.copy(font = key) } }, selected = theme.font == key, modifier = Modifier.weight(1f))
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(s.emphasized, style = MaterialTheme.typography.titleSmall)
            Text(s.emphasizedHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = theme.emphasized, onCheckedChange = { model.updateTheme { t -> t.copy(emphasized = it) } })
    }
    Spacer(Modifier.height(8.dp))
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Display large", style = MaterialTheme.typography.displaySmall)
            Text("Headline", style = MaterialTheme.typography.headlineMedium)
            Text("Title", style = MaterialTheme.typography.titleLarge)
            Text("Body text runs here to show the family and its weight.", style = MaterialTheme.typography.bodyMedium)
            Text("Label", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MotionTab(model: AppModel, theme: Theme) {
    val s = model.strings
    Text(s.motionHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Capsule(s.motionStandard, { model.updateTheme { it.copy(motion = ai.m3ecanvas.core.MotionScheme.Standard) } }, selected = theme.motion == ai.m3ecanvas.core.MotionScheme.Standard, modifier = Modifier.weight(1f))
        Capsule(s.motionExpressive, { model.updateTheme { it.copy(motion = ai.m3ecanvas.core.MotionScheme.Expressive) } }, selected = theme.motion == ai.m3ecanvas.core.MotionScheme.Expressive, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    var ping by remember { mutableStateOf(0) }
    Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
        val offset by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (ping % 2 == 0) 80.dp else 0.dp,
            animationSpec = ai.m3ecanvas.ui.theme.Motion(theme.motion).spec<androidx.compose.ui.unit.Dp>(),
            label = "motion",
        )
        Box(
            Modifier.offset(x = offset - 40.dp).size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        )
    }
    Capsule(s.tryIt, { ping++ }, tonal = true, modifier = Modifier.padding(horizontal = 4.dp))
}

/* ---------------- the palette the rail shows ---------------- */
@Composable
fun currentPalette(model: AppModel): Palette = model.doc?.let { model.paletteFor(it) } ?: LocalPalette.current

/** one palette: a 36dp disc and its name, with a target the size of a finger around both */
@Composable
private fun PaletteSwatch(
    label: String,
    selected: Boolean,
    fill: androidx.compose.ui.graphics.Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.heightIn(min = 56.dp).clip(ai.m3ecanvas.ui.theme.Radii.tile).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(fill).border(
                width = if (selected) 3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
            ),
        )
        Text(label, fontSize = 10.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
