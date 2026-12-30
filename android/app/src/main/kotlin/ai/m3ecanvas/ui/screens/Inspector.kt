package ai.m3ecanvas.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import kotlin.math.roundToInt
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppMenu
import ai.m3ecanvas.ui.components.MenuRow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.EventKind
import ai.m3ecanvas.core.asKind
import ai.m3ecanvas.core.isIncomplete
import ai.m3ecanvas.core.label
import ai.m3ecanvas.core.summary
import ai.m3ecanvas.core.tabAction
import ai.m3ecanvas.core.CONTENT_W
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.HALF_W
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.ui.theme.Radii
import ai.m3ecanvas.core.NavTab
import ai.m3ecanvas.core.PHONE_W
import ai.m3ecanvas.core.SizeSpec
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.Transition
import ai.m3ecanvas.core.Variant
import ai.m3ecanvas.core.buildPrompt
import ai.m3ecanvas.core.colorTokens
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.core.uid
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.FieldLabel
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.SectionTitle
import ai.m3ecanvas.ui.components.SwitchRow
import ai.m3ecanvas.ui.components.ThinRule

/** the properties of the selected part: what it says, how it looks, how big it is, where it sits */
@Composable
fun Inspector(model: AppModel, modifier: Modifier = Modifier) {
    val s = model.strings
    val doc = model.doc ?: return
    val item = doc.groups.flatMap { it.items }.firstOrNull { it.id == model.selectedPartId }
    var tab by remember(item?.id) { mutableStateOf("design") }

    Column(modifier) {
        if (item == null) {
            Text(
                s.tapToAdd,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
            PromptTab(model, doc)
            return@Column
        }
        ItemHeader(model, item)
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Capsule(s.design, { tab = "design" }, selected = tab == "design", modifier = Modifier.weight(1f))
            Capsule(s.trigger, { tab = "trigger" }, selected = tab == "trigger", modifier = Modifier.weight(1f))
            Capsule(s.prompt, { tab = "prompt" }, selected = tab == "prompt", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
        when (tab) {
            "trigger" -> TriggerTab(model, doc, item)
            "prompt" -> PromptTab(model, doc)
            else -> DesignTab(model, item)
        }
    }
}

@Composable
private fun ItemHeader(model: AppModel, item: Item) {
    val s = model.strings
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(M3Icons.of(spec(item.kind).paletteIcon), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.kindLabel(item.kind) ?: spec(item.kind).label,
                style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(item.id, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box {
            IconBtn(M3Icons.of("more_vert"), s.more, { menu = true }, size = 32.dp)
            AppMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(s.up) }, onClick = { menu = false; model.reorderPart(item.id, true) })
                DropdownMenuItem(text = { Text(s.down) }, onClick = { menu = false; model.reorderPart(item.id, false) })
                DropdownMenuItem(text = { Text(s.delete) }, onClick = { menu = false; model.deletePart(item.id) })
            }
        }
    }
}

@Composable
private fun DesignTab(model: AppModel, item: Item) {
    val s = model.strings
    val sp = spec(item.kind)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)) {
        if (sp.hasTabs) {
            SectionTitle(s.items)
            ItemsEditor(model, item)
        }
        if (sp.hasLabel || sp.hasSupporting || sp.hasIcon) {
            SectionTitle(s.textSection)
            if (sp.hasLabel) {
                AppField(
                    value = item.label,
                    onValueChange = { v -> model.updatePart(item.id) { it.copy(label = v) } },
                    label = { Text(s.labelField) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                )
            }
            if (sp.hasSupporting) {
                AppField(
                    value = item.supporting ?: "",
                    onValueChange = { v -> model.updatePart(item.id) { it.copy(supporting = v) } },
                    label = { Text(s.supportingField) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                )
            }
            if (sp.hasIcon) {
                IconField(model, item, s.startIcon, item.icon) { v -> model.updatePart(item.id) { it.copy(icon = v) } }
                IconField(model, item, s.endIcon, item.icon2) { v -> model.updatePart(item.id) { it.copy(icon2 = v) } }
            }
        }
        if (sp.hasVariant) {
            SectionTitle(s.styleSection)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Variant.entries.forEach { v ->
                    Capsule(s.variantLabel(v), {
                        model.updatePart(item.id) { it.copy(variant = v) }
                    }, selected = item.variant == v, modifier = Modifier.weight(1f))
                }
            }
        }
        if (item.kind == Kind.Box || item.kind == Kind.BottomSheet || item.kind == Kind.Card || item.kind == Kind.ListItem) {
            SectionTitle(s.styleSection)
            FieldLabel(s.fillColor)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                colorTokens.forEach { token ->
                    Surface(
                        onClick = { model.updatePart(item.id) { it.copy(fill = token) } },
                        shape = CircleShape,
                        color = if (item.fill == token) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.height(36.dp),
                    ) { Text(token, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), maxLines = 1) }
                }
            }
            if (item.kind == Kind.Card) {
                SwitchRow(s.image, checked = !item.noImage) { on ->
                    model.updatePart(item.id) { it.copy(noImage = !on) }
                }
            }
        }
        if (item.kind == Kind.ExtendedFab || item.kind == Kind.TopAppBar || item.kind == Kind.Tabs) {
            SectionTitle(s.scrollingSection)
            SwitchRow(s.hideOnScroll, checked = item.hideOnScroll) { on -> model.updatePart(item.id) { it.copy(hideOnScroll = on) } }
            if (item.kind == Kind.ExtendedFab) {
                SwitchRow(s.collapseOnScroll, checked = item.collapseOnScroll) { on -> model.updatePart(item.id) { it.copy(collapseOnScroll = on) } }
            }
        }
        if (item.kind == Kind.Switch || item.kind == Kind.Chip || item.kind == Kind.Checkbox || item.kind == Kind.Radio) {
            SwitchRow(if (item.kind == Kind.Switch) s.on else s.select, checked = item.checked) { on -> model.updatePart(item.id) { it.copy(checked = on) } }
        }
        if (item.kind == Kind.LinearProgress || item.kind == Kind.CircularProgress || item.kind == Kind.Slider) {
            SectionTitle(s.sizeSection)
            NumberSlider(
                label = s.value, value = item.value ?: 60, min = 0, max = 100, suffix = "%",
            ) { v -> model.updatePart(item.id) { it.copy(value = v) } }
            if (item.kind != Kind.Slider) SwitchRow(s.wavy, checked = item.wavy) { on -> model.updatePart(item.id) { it.copy(wavy = on) } }
        }
        if (item.kind == Kind.NavRail) {
            SectionTitle(s.rail)
            SwitchRow(s.expanded, checked = item.railExpanded == true) { on -> model.updatePart(item.id) { it.copy(railExpanded = on) } }
            SwitchRow(s.modal, checked = item.railModal == true) { on -> model.updatePart(item.id) { it.copy(railModal = on) } }
        }
        if (item.kind == Kind.TimePicker || item.kind == Kind.DatePicker) {
            SectionTitle(s.layoutSection)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val options = if (item.kind == Kind.TimePicker) listOf("dial", "input", "inline") else listOf("modal", "docked", "input")
                options.forEach { layout ->
                    Capsule(s.layoutOption(layout), { model.updatePart(item.id) { it.copy(layout = layout) } }, selected = item.layout == layout, modifier = Modifier.weight(1f))
                }
            }
        }
        if (sp.size != null || sp.size2 != null) {
            SectionTitle(s.sizeSection)
            sp.size?.let { sizeSpec ->
                NumberSlider(
                    label = if (item.kind == Kind.Text) s.fontSize else s.width,
                    value = item.size ?: sizeSpec.presets.firstOrNull() ?: sizeSpec.min,
                    min = sizeSpec.min, max = minOf(sizeSpec.max, PHONE_W), suffix = "dp",
                ) { v -> model.updatePart(item.id) { it.copy(size = v) } }
                if (item.kind != Kind.Text) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Capsule(s.half, { model.updatePart(item.id) { it.copy(size = HALF_W) } }, selected = item.size == HALF_W, modifier = Modifier.weight(1f))
                        Capsule(s.standard, { model.updatePart(item.id) { it.copy(size = CONTENT_W) } }, selected = item.size == CONTENT_W, modifier = Modifier.weight(1f))
                        Capsule(s.full, { model.updatePart(item.id) { it.copy(size = PHONE_W) } }, selected = item.size == PHONE_W, modifier = Modifier.weight(1f))
                    }
                }
            }
            sp.size2?.let { sizeSpec ->
                NumberSlider(
                    label = s.height,
                    value = item.size2 ?: sp.h,
                    min = sizeSpec.min, max = sizeSpec.max, suffix = "dp",
                ) { v -> model.updatePart(item.id) { it.copy(size2 = v) } }
                if (sizeSpec.presets.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sizeSpec.presets.take(3).forEachIndexed { i, preset ->
                            Capsule(
                                listOf("S", "M", "L")[i],
                                { model.updatePart(item.id) { it.copy(size2 = preset) } },
                                selected = item.size2 == preset,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        if (item.kind == Kind.Box || item.kind == Kind.BottomSheet || item.kind == Kind.Card || item.kind == Kind.Image || item.kind == Kind.Camera || item.kind == Kind.Map) {
            NumberSlider(
                label = s.cornerTop, value = item.radiusTop ?: sp.radius, min = 0, max = 56, suffix = "dp",
            ) { v -> model.updatePart(item.id) { it.copy(radiusTop = v) } }
            NumberSlider(
                label = s.cornerBottom, value = item.radiusBottom ?: sp.radius, min = 0, max = 56, suffix = "dp",
            ) { v -> model.updatePart(item.id) { it.copy(radiusBottom = v) } }
        }
        SectionTitle(s.spacingSection)
        NumberSlider(
            label = "${s.marginsLabel} · ${s.horizontal}", value = item.marginH ?: 0, min = 0, max = 32, suffix = "dp",
        ) { v -> model.updatePart(item.id) { it.copy(marginH = v) } }
        NumberSlider(
            label = "${s.marginsLabel} · ${s.vertical}", value = item.marginV ?: 0, min = 0, max = 32, suffix = "dp",
        ) { v -> model.updatePart(item.id) { it.copy(marginV = v) } }
        NumberSlider(
            label = "${s.paddingLabel} · ${s.horizontal}", value = item.padH ?: 0, min = 0, max = 32, suffix = "dp",
        ) { v -> model.updatePart(item.id) { it.copy(padH = v) } }
        NumberSlider(
            label = "${s.paddingLabel} · ${s.vertical}", value = item.padV ?: 0, min = 0, max = 32, suffix = "dp",
        ) { v -> model.updatePart(item.id) { it.copy(padV = v) } }

        SectionTitle(s.borderSection)
        NumberSlider(
            label = s.borderWidth, value = item.borderWidth ?: 0, min = 0, max = 8, suffix = "dp",
        ) { v -> model.updatePart(item.id) { it.copy(borderWidth = v) } }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("primary", "outline", "outlineVariant", "secondary", "error").forEach { token ->
                Capsule(token, { model.updatePart(item.id) { it.copy(borderColor = token) } }, selected = item.borderColor == token)
            }
        }

        SectionTitle(s.shadowSection)
        NumberSlider(
            label = s.elevation, value = item.elevation ?: 0, min = 0, max = 24, suffix = "dp",
        ) { v -> model.updatePart(item.id) { it.copy(elevation = v) } }

        if (item.kind == Kind.Text || sp.hasLabel || sp.hasSupporting) {
            SectionTitle(s.fontsSection)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(null to s.familyDefault, "serif" to s.familySerif, "mono" to s.familyMono).forEach { (key, label) ->
                    Capsule(label, { model.updatePart(item.id) { it.copy(fontFamily = key) } }, selected = item.fontFamily == key, modifier = Modifier.weight(1f))
                }
            }
            SwitchRow(s.fontsSection, checked = item.bold) { on ->
                model.updatePart(item.id) { it.copy(bold = on) }
            }
        }

        val owner = remember(item.id) { model.groupOf(item.id) }
        if (owner != null) {
            SectionTitle(s.positionSection)
            NumberSlider(
                label = "X", value = owner.x, min = 0, max = 800, suffix = "dp",
            ) { v -> model.placeGroup(owner.id, v, owner.y) }
            NumberSlider(
                label = "Y", value = owner.y, min = 0, max = 2400, suffix = "dp",
            ) { v -> model.placeGroup(owner.id, owner.x, v) }
        }

        SectionTitle(s.alignSection)
        AlignSlider(item.contentAlign ?: item.textAlign, alignNames(s)) { align ->
            model.updatePart(item.id) { it.copy(contentAlign = align, textAlign = align) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun moveTab(model: AppModel, item: Item, from: Int, to: Int) = model.updatePart(item.id) {
    it.copy(tabs = it.tabs.toMutableList().also { l -> l.add(to, l.removeAt(from)) })
}

/**
 * A 48dp grip whose drag swaps the row one place per 32dp travelled. The same moves are exposed as
 * accessibility actions so a switch or a keyboard can reorder without touching the screen.
 */
@Composable
private fun DragHandle(label: String, upLabel: String, downLabel: String, onUp: () -> Unit, onDown: () -> Unit) {
    val up by rememberUpdatedState(onUp)
    val down by rememberUpdatedState(onDown)
    Box(
        Modifier
            .size(48.dp)
            .semantics {
                contentDescription = label
                customActions = listOf(
                    CustomAccessibilityAction(upLabel) { up(); true },
                    CustomAccessibilityAction(downLabel) { down(); true },
                )
            }
            .pointerInput(Unit) {
                val step = 32.dp.toPx()
                var travelled = 0f
                detectDragGestures(
                    onDragStart = { travelled = 0f },
                    onDrag = { change, drag ->
                        change.consume()
                        travelled += drag.y
                        if (travelled >= step) { down(); travelled = 0f } else if (travelled <= -step) { up(); travelled = 0f }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(M3Icons.of("drag_handle"), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun ItemsEditor(model: AppModel, item: Item) {
    val s = model.strings
    Column {
        item.tabs.forEachIndexed { index, tab ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                DragHandle(
                    label = s.dragToReorder,
                    upLabel = s.up,
                    downLabel = s.down,
                    onUp = { if (index > 0) moveTab(model, item, index, index - 1) },
                    onDown = { if (index < item.tabs.lastIndex) moveTab(model, item, index, index + 1) },
                )
                AppField(
                    value = tab.label,
                    onValueChange = { v ->
                        model.updatePart(item.id) { it.copy(tabs = it.tabs.toMutableList().also { l -> l[index] = l[index].copy(label = v) }) }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                )
                IconBtn(M3Icons.of(if (item.selected == index) "radio_button_checked" else "circle"), s.select, {
                    model.updatePart(item.id) { it.copy(selected = index) }
                }, size = 30.dp)
                IconBtn(M3Icons.of("delete"), s.delete, {
                    model.updatePart(item.id) { it.copy(tabs = it.tabs.filterIndexed { i, _ -> i != index }) }
                }, size = 30.dp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AppField(
                value = item.tabs.getOrNull(item.selected ?: 0)?.icon ?: "",
                onValueChange = { v ->
                    val i = item.selected ?: 0
                    if (item.tabs.indices.contains(i)) model.updatePart(item.id) {
                        it.copy(tabs = it.tabs.toMutableList().also { l -> l[i] = l[i].copy(icon = v) })
                    }
                },
                label = { Text(s.itemIcon) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Capsule(s.addTab, {
                model.updatePart(item.id) { it.copy(tabs = it.tabs + NavTab("", "Tab ${it.tabs.size + 1}")) }
            }, tonal = true)
        }
    }
}

@Composable
private fun IconField(model: AppModel, item: Item, label: String, value: String?, onChange: (String?) -> Unit) {
    var local by remember(value) { mutableStateOf(value ?: "") }
    AppField(
        value = local,
        onValueChange = { local = it; onChange(it.ifBlank { null }) },
        label = { Text(label) },
        singleLine = true,
        leadingIcon = { Icon(M3Icons.of(value), null, Modifier.size(20.dp)) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    )
}

@Composable
private fun NumberSlider(label: String, value: Int, min: Int, max: Int, suffix: String, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(80.dp))
        Slider(
            value = value.toFloat().coerceIn(min.toFloat(), max.toFloat()),
            onValueChange = { onChange(it.toInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text("$value$suffix", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

/** the nine positions a part can sit at, in the order the slider walks them */
private val ALIGN_KEYS = listOf("topStart", "top", "topEnd", "start", "center", "end", "bottomStart", "bottom", "bottomEnd")

private fun alignNames(s: Strings) = listOf(
    s.alignTopStart, s.alignTop, s.alignTopEnd,
    s.alignStart, s.alignCenterH, s.alignEnd,
    s.alignBottomStart, s.alignBottom, s.alignBottomEnd,
)

/** one slider for the nine positions: no row of ready cells, the name says where the part sits */
@Composable
private fun AlignSlider(current: String?, names: List<String>, onPick: (String) -> Unit) {
    val index = ALIGN_KEYS.indexOf(current ?: "center").coerceAtLeast(0)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 2.dp).testTag("align-slider"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Slider(
            value = index.toFloat(),
            onValueChange = { onPick(ALIGN_KEYS[it.roundToInt().coerceIn(0, 8)]) },
            valueRange = 0f..8f,
            steps = 7,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text(
                names.getOrElse(index) { names[4] },
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun TriggerTab(model: AppModel, doc: Doc, item: Item) {
    val s = model.strings
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        SectionTitle(s.tapEvent)
        EventEditor(model, doc, item, item.action) { next ->
            model.updatePart(item.id) { it.copy(action = next) }
        }

        Spacer(Modifier.height(16.dp))
        SectionTitle(s.longPressEvent)
        EventEditor(model, doc, item, item.longAction) { next ->
            model.updatePart(item.id) { it.copy(longAction = next) }
        }

        if (item.kind == Kind.BottomNav || item.kind == Kind.NavRail || item.kind == Kind.Tabs) {
            Spacer(Modifier.height(16.dp))
            SectionTitle(s.navBarItems)
            item.tabs.forEachIndexed { i, tab ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tab.label.ifBlank { tab.icon },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        item.tabAction(i)?.summary(doc, s) ?: s.none,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Capsule(s.select, { model.updatePart(item.id) { it.copy(actions = it.actions + ("tab:$i" to Action(to = firstOtherFrame(doc, model.selectedFrameId)))) } }, tonal = true)
                }
            }
            Text(s.previewHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
        }

        Text(s.eventHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
    }
}

/** the frame a fresh "go to a page" points at: any screen but this one */
private fun firstOtherFrame(doc: Doc, current: String?): String =
    doc.frames.firstOrNull { it.id != current }?.id ?: doc.frames.firstOrNull()?.id ?: ""

@Composable
private fun EventEditor(
    model: AppModel,
    doc: Doc,
    item: Item,
    action: Action?,
    onChange: (Action?) -> Unit,
) {
    val s = model.strings
    val kind = action?.kind
    var kindMenu by remember { mutableStateOf(false) }
    var transitionMenu by remember { mutableStateOf(false) }

    FieldLabel(s.eventKind)
    DropdownField(kind?.label(s) ?: s.eventUnset) { kindMenu = true }
    AppMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
        MenuRow(s.eventUnset) {
            kindMenu = false
            onChange(null)
        }
        EventKind.entries.forEach { option ->
            MenuRow(option.label(s)) {
                kindMenu = false
                onChange(action?.asKind(option) ?: Action(kind = option).asKind(option))
            }
        }
    }

    if (kind == null) return

    val needsValue = kind != EventKind.Back && kind != EventKind.PickImage
    val stored = when (kind) {
        EventKind.Navigate -> doc.frames.firstOrNull { it.id == action?.to }?.name ?: action?.to.orEmpty()
        EventKind.Link -> action?.url.orEmpty()
        EventKind.Message -> action?.message.orEmpty()
        EventKind.Dialog -> action?.text.orEmpty()
        EventKind.Call -> action?.phone.orEmpty()
        EventKind.Share, EventKind.Send -> action?.text.orEmpty()
        EventKind.Back, EventKind.PickImage -> ""
    }
    var typed by remember(item.id, kind) { mutableStateOf(stored) }
    val unknownScreen = kind == EventKind.Navigate && typed.isNotBlank() && frameNamed(doc, typed) == null

    FieldLabel(valueLabel(kind, s))
    AppField(
        value = typed,
        onValueChange = { next ->
            typed = next
            onChange(actionWritten(action, kind, next, doc))
        },
        placeholder = if (needsValue) null else ({ Text(s.eventNeedsNoValue) }),
        enabled = needsValue,
        singleLine = true,
        isError = unknownScreen,
        supportingText = if (unknownScreen) ({ Text(s.eventNoScreen) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardFor(kind)),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )

    if (kind == EventKind.Navigate) {
        FieldLabel(s.transitionSection)
        DropdownField(s.transitionLabel(action?.transition ?: Transition.Slide)) { transitionMenu = true }
        AppMenu(expanded = transitionMenu, onDismissRequest = { transitionMenu = false }) {
            Transition.entries.forEach { option ->
                MenuRow(s.transitionLabel(option)) {
                    transitionMenu = false
                    onChange((action ?: Action(kind = EventKind.Navigate)).copy(kind = EventKind.Navigate, transition = option))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Capsule(s.eventNewPage, {
            val created = model.addFrameLinked()
            if (created != null) {
                typed = model.doc?.frames?.firstOrNull { it.id == created }?.name.orEmpty()
                onChange((action ?: Action()).copy(kind = EventKind.Navigate, to = created))
            }
        }, tonal = true)
    }
}

/** the one thing this event cannot work without, as the field above it says it */
private fun valueLabel(kind: EventKind, s: Strings): String = when (kind) {
    EventKind.Navigate -> s.eventValueNavigate
    EventKind.Link -> s.eventUrl
    EventKind.Message -> s.eventMessageText
    EventKind.Dialog -> s.eventDialogText
    EventKind.Call -> s.eventPhone
    EventKind.Share -> s.eventValueShare
    EventKind.Send -> s.eventValueSend
    EventKind.Back, EventKind.PickImage -> s.value
}

private fun keyboardFor(kind: EventKind): KeyboardType = when (kind) {
    EventKind.Call -> KeyboardType.Phone
    EventKind.Link -> KeyboardType.Uri
    else -> KeyboardType.Text
}

/** a screen by its name or its id, so either one typed into the field finds it */
private fun frameNamed(doc: Doc, text: String): Frame? {
    val query = text.trim()
    if (query.isEmpty()) return null
    return doc.frames.firstOrNull { it.id.equals(query, ignoreCase = true) }
        ?: doc.frames.firstOrNull { it.name.equals(query, ignoreCase = true) }
}

/** what the typed words mean for this kind */
private fun actionWritten(action: Action?, kind: EventKind, text: String, doc: Doc): Action {
    val base = action ?: Action(kind = kind)
    return when (kind) {
        EventKind.Navigate -> base.copy(kind = kind, to = frameNamed(doc, text)?.id ?: "")
        EventKind.Link -> base.copy(kind = kind, url = text)
        EventKind.Message -> base.copy(kind = kind, message = text)
        EventKind.Dialog -> base.copy(kind = kind, text = text)
        EventKind.Call -> base.copy(kind = kind, phone = text)
        EventKind.Share, EventKind.Send -> base.copy(kind = kind, text = text)
        EventKind.Back, EventKind.PickImage -> base.copy(kind = kind)
    }
}

/** one field that looks like the rest of the form and opens a list when touched */
@Composable
private fun DropdownField(value: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = Radii.field,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                M3Icons.of("expand_more"), null, Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PromptTab(model: AppModel, doc: Doc) {
    val s = model.strings
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val prompt = remember(doc, s.lang, doc.platform, doc.promptOptions) { buildPrompt(doc, s, s.lang) }

    Column(Modifier.padding(horizontal = 12.dp)) {
        SectionTitle(s.prompt)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Capsule(s.targetAndroid, { model.setPlatform("android") }, selected = doc.platform != "web", modifier = Modifier.weight(1f))
            Capsule(s.targetWeb, { model.setPlatform("web") }, selected = doc.platform == "web", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Capsule(s.copyPrompt, {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Bannaa Studio prompt", prompt))
                model.announce(s.promptCopied)
            }, tonal = true, modifier = Modifier.weight(1f))
            Capsule(if (expanded) s.collapse else s.expand, { expanded = !expanded }, tonal = true, modifier = Modifier.weight(1f))
        }
        val options = doc.promptOptions ?: listOf("deliverable")
        Spacer(Modifier.height(6.dp))
        ai.m3ecanvas.core.PROMPT_OPTIONS.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { option ->
                    Capsule(
                        ai.m3ecanvas.core.promptOptionLabel(option.key, s),
                        {
                            model.setPromptOptions(if (option.key in options) options - option.key else options + option.key)
                        },
                        selected = option.key in options,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(max = if (expanded) 2000.dp else 320.dp),
        ) {
            Text(
                prompt,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            )
        }
    }
    if (expanded) {
        AppDialog(
            onDismissRequest = { expanded = false },
            title = { Text(s.promptIntro) },
            text = {
                Text(
                    prompt,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextPill(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Bannaa Studio prompt", prompt))
                    model.announce(s.promptCopied)
                }) { Text(s.copyPrompt) }
            },
            dismissButton = { TextPill(onClick = { expanded = false }) { Text(s.close) } },
        )
    }
}
