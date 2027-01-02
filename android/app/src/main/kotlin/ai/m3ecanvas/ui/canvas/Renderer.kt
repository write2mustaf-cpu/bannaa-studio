package ai.m3ecanvas.ui.canvas

import androidx.compose.animation.core.animateFloat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.CHIP_H_MIN
import ai.m3ecanvas.core.ColorScience
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.NavTab
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.Variant
import ai.m3ecanvas.core.baseRadii
import ai.m3ecanvas.core.buttonHeightOf
import ai.m3ecanvas.core.buttonMetrics
import ai.m3ecanvas.core.carouselCardsOf
import ai.m3ecanvas.core.chipHeightOf
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import ai.m3ecanvas.core.chipMetrics
import ai.m3ecanvas.core.extendedFabHeight
import ai.m3ecanvas.core.extendedFabMetrics
import ai.m3ecanvas.core.fabCornerRadius
import ai.m3ecanvas.core.railLayoutWidth
import ai.m3ecanvas.core.topBarFontOf
import ai.m3ecanvas.core.topBarHeightOf
import ai.m3ecanvas.core.variantColors
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.theme.toColor
import kotlin.math.max
import kotlin.math.sin

/** the corner treatment of a part on the canvas: the document's shape scale applied to its own radii */
/** the three families a design may ask for; anything else keeps the default face */
fun familyOf(name: String?): FontFamily? = when (name) {
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    "cursive" -> FontFamily.Cursive
    else -> null
}

fun itemShape(item: Item, theme: Theme): RoundedCornerShape {
    val r = baseRadii(item, theme)
    return RoundedCornerShape(r.tl.dp, r.tr.dp, r.br.dp, r.bl.dp)
}

/**
 * One part of a design, drawn at the size the editor measured. The same drawing is used by the
 * canvas and by the preview, so a screen looks the same in both; in the preview the tap action a
 * part carries is live.
 */
@Composable
fun PartView(
    item: Item,
    palette: Palette,
    theme: Theme,
    strings: Strings,
    width: Int,
    height: Int,
    onAction: ((Action) -> Unit)? = null,
    onTab: ((Int) -> Unit)? = null,
    onText: ((String) -> Unit)? = null,
    onToggle: ((Boolean) -> Unit)? = null,
    onValue: ((Int) -> Unit)? = null,
    onIconPress: ((String) -> Unit)? = null,
    onLongAction: ((Action) -> Unit)? = null,
    textValue: String? = null,
    modifier: Modifier = Modifier,
    animate: Boolean = false,
) {
    val shape = itemShape(item, theme)
    val p = palette
    val c: (String) -> Color = { it.toColor() }
    val filled = variantColors(item.variant, p)
    val container = when (filled.container) {
        "transparent" -> Color.Transparent
        else -> c(filled.container)
    }
    val content = c(filled.content)
    val borderColor = filled.border?.let { c(it) } ?: p.outlineVariant.toColor()

    fun action() {
        item.action?.let { onAction?.invoke(it) }
    }

    fun icon() {
        val named = item.icon
        if (named != null && onIconPress != null) onIconPress(named) else action()
    }

    /* a long press only exists where the part carries one, so nothing changes for older designs */
    val longPress: (() -> Unit)? = item.longAction?.let { a -> { onLongAction?.invoke(a) } }

    val margins = Modifier.padding(horizontal = (item.marginH ?: 0).dp, vertical = (item.marginV ?: 0).dp)
    val padded = Modifier.padding(horizontal = (item.padH ?: 0).dp, vertical = (item.padV ?: 0).dp)
    val framed = if ((item.elevation ?: 0) > 0) Modifier.shadow((item.elevation ?: 0).dp, shape, clip = false) else Modifier
    val edged = if ((item.borderWidth ?: 0) > 0) {
        Modifier.border((item.borderWidth ?: 0).dp, (item.borderColor?.let(c) ?: borderColor), shape)
    } else {
        Modifier
    }

    Box(modifier.fillMaxSize().then(margins), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().then(framed).then(edged).then(padded), contentAlignment = Alignment.Center) {
        when (item.kind) {
            Kind.SignIn -> {
                Column(
                    Modifier.fillMaxWidth().padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        item.label,
                        fontWeight = FontWeight.SemiBold,
                        color = p.onSurface.toColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!item.supporting.isNullOrBlank()) {
                        Text(
                            item.supporting,
                            color = p.onSurfaceVariant.toColor(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Google", "البريد").forEachIndexed { index, name ->
                            val filledButton = index == 0
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(if (filledButton) p.primary.toColor() else p.primaryContainer.toColor())
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    name,
                                    color = (if (filledButton) p.onPrimary else p.onPrimaryContainer).toColor(),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Kind.Text -> {
                Text(
                    item.label,
                    fontSize = (item.size ?: 28).sp,
                    fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = familyOf(item.fontFamily),
                    color = item.textColor?.takeIf { ColorScience.isHex(it) }?.let { c(it) } ?: p.onSurface.toColor(),
                    textAlign = when (item.textAlign) {
                        "center" -> TextAlign.Center
                        "right", "end" -> TextAlign.End
                        else -> TextAlign.Start
                    },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Kind.Rating -> {
                val filled = (item.value ?: 4).coerceIn(0, 5)
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (item.label.isNotBlank()) {
                        Text(
                            item.label,
                            fontSize = 14.sp,
                            color = p.onSurface.toColor(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(5) { i ->
                        Icon(
                            M3Icons.of("star"),
                            null,
                            Modifier.size(20.dp),
                            tint = if (i < filled) p.primary.toColor() else p.outlineVariant.toColor(),
                        )
                    }
                }
            }

            Kind.Quantity -> {
                val n = (item.value ?: 1).coerceAtLeast(0)
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.label.isNotBlank()) {
                        Text(
                            item.label,
                            fontSize = 14.sp,
                            color = p.onSurface.toColor(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(p.surfaceContainerHighest.toColor())
                            .noRippleClick { onValue?.invoke((n - 1).coerceAtLeast(0)) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(M3Icons.of("remove"), null, Modifier.size(16.dp), tint = p.onSurfaceVariant.toColor()) }
                    Text(n.toString(), fontSize = 16.sp, color = p.onSurface.toColor())
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(p.surfaceContainerHighest.toColor())
                            .noRippleClick { onValue?.invoke(n + 1) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(M3Icons.of("add"), null, Modifier.size(16.dp), tint = p.onSurfaceVariant.toColor()) }
                }
            }

            Kind.Skeleton -> Column(
                Modifier.fillMaxSize().padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1f, 0.7f, 0.9f).forEach { part ->
                    Box(
                        Modifier.fillMaxWidth(part).height(14.dp).clip(RoundedCornerShape(7.dp))
                            .background(p.surfaceContainerHighest.toColor()),
                    )
                }
            }

            /* empty space is a part: it keeps its height in the document and draws nothing */
            Kind.Spacer -> Box(Modifier.fillMaxSize())

            Kind.Accordion -> {
                val open = item.checked
                val rows = item.tabs.ifEmpty {
                    listOf(
                        ai.m3ecanvas.core.NavTab(label = "الشحن", icon = "local_shipping"),
                        ai.m3ecanvas.core.NavTab(label = "الإرجاع", icon = "undo"),
                    )
                }
                Column(Modifier.fillMaxSize().padding(vertical = 2.dp)) {
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp)
                            .noRippleClick { onToggle?.invoke(!open) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.icon != null) {
                            Icon(M3Icons.of(item.icon), null, Modifier.size(20.dp), tint = p.onSurfaceVariant.toColor())
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.label.ifBlank { strings.kindLabel(Kind.Accordion) ?: "Accordion" },
                                fontSize = 14.sp,
                                color = p.onSurface.toColor(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            item.supporting?.let {
                                Text(it, fontSize = 12.sp, color = p.onSurfaceVariant.toColor(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Icon(
                            M3Icons.of(if (open) "expand_less" else "expand_more"),
                            null,
                            Modifier.size(20.dp),
                            tint = p.onSurfaceVariant.toColor(),
                        )
                    }
                    if (open) {
                        rows.forEach { row ->
                            Row(
                                Modifier.fillMaxWidth().height(44.dp).padding(start = 44.dp, end = 12.dp)
                                    .noRippleClick { onTab?.invoke(rows.indexOf(row)) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    row.label,
                                    fontSize = 13.sp,
                                    color = p.onSurfaceVariant.toColor(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(M3Icons.of("chevron_right"), null, Modifier.size(16.dp), tint = p.outlineVariant.toColor())
                            }
                        }
                    }
                }
            }

            Kind.Divider -> Box(Modifier.fillMaxWidth().height(1.dp).background(p.outlineVariant.toColor()))

            Kind.Button -> {
                val m = buttonMetrics(buttonHeightOf(item))
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(container)
                        .then(if (filled.border != null) Modifier.border(1.dp, borderColor, shape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        item.icon?.let {
                            Icon(M3Icons.of(it), null, Modifier.size(m.icon.dp), tint = content)
                            if (item.label.isNotBlank()) Spacer(Modifier.width(m.gap.dp))
                        }
                        if (item.label.isNotBlank()) {
                            Text(item.label, fontSize = m.font.sp, color = content, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Clip)
                        }
                    }
                    if (onAction != null) Box(Modifier.fillMaxSize().clip(shape).noRippleTap({ action() }, longPress))
                }
            }

            Kind.IconButton -> {
                val d = item.size ?: 48
                Box(
                    Modifier.fillMaxSize().clip(shape).background(container)
                        .then(if (filled.border != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
                        .noRippleTap({ icon() }, longPress),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(M3Icons.of(item.icon), item.icon, Modifier.size((d * 0.48).dp), tint = content)
                }
            }

            Kind.Fab, Kind.ExtendedFab -> {
                if (item.kind == Kind.Fab) {
                    val d = item.size ?: 56
                    Box(
                        Modifier.fillMaxSize().clip(shape).background(container).noRippleTap({ action() }, longPress),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(M3Icons.of(item.icon), null, Modifier.size((d * 0.46).dp), tint = content)
                    }
                } else {
                    val m = extendedFabMetrics(extendedFabHeight(item))
                    Box(
                        Modifier.fillMaxSize().clip(shape).background(container).noRippleTap({ action() }, longPress),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            item.icon?.let {
                                Icon(M3Icons.of(it), null, Modifier.size(m.icon.dp), tint = content)
                                if (item.label.isNotBlank()) Spacer(Modifier.width(m.gap.dp))
                            }
                            Text(item.label, fontSize = m.font.sp, color = content, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }

            Kind.Chip -> {
                val m = chipMetrics(chipHeightOf(item))
                val chipContainer = if (item.checked) p.secondaryContainer.toColor() else container
                val chipContent = if (item.checked) p.onSecondaryContainer.toColor() else content
                Box(
                    Modifier.fillMaxSize().clip(shape).background(chipContainer)
                        .then(if (filled.border != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
                        .semantics { this.selected = item.checked }
                        .noRippleClick { if (onToggle != null) onToggle(!item.checked) else action() },
                ) {
                    Row(
                        Modifier.padding(horizontal = m.padX.dp).fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (item.checked) Icon(M3Icons.of("check"), null, Modifier.size(18.dp), tint = chipContent)
                        else item.icon?.let { Icon(M3Icons.of(it), null, Modifier.size(18.dp), tint = chipContent) }
                        Text(item.label, fontSize = m.font.sp, color = chipContent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Kind.TopAppBar -> {
                Column(Modifier.fillMaxSize().background(p.surface.toColor())) {
                    if (height > topBarHeightOf(item)) Spacer(Modifier.height((height - topBarHeightOf(item)).dp))
                    Row(
                        Modifier.fillMaxWidth().height(topBarHeightOf(item).dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item.icon?.let { Icon(M3Icons.of(it), null, Modifier.padding(12.dp).size(24.dp), tint = p.onSurfaceVariant.toColor()) }
                        Text(
                            item.label,
                            fontSize = topBarFontOf(item).sp,
                            color = p.onSurface.toColor(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        )
                        item.icon2?.let { Icon(M3Icons.of(it), null, Modifier.padding(12.dp).size(24.dp), tint = p.onSurfaceVariant.toColor()) }
                    }
                }
            }

            Kind.BottomNav -> {
                val tabs = item.tabs.ifEmpty { listOf(NavTab("home", "Home")) }
                Column(Modifier.fillMaxSize().background(p.surfaceContainer.toColor())) {
                    Row(Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        tabs.forEachIndexed { i, tab ->
                            val chosen = (item.selected ?: 0) == i
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.noRippleClick {
                                    onTab?.invoke(i)
                                    item.actions["tab:$i"]?.let { onAction?.invoke(it) }
                                }.padding(horizontal = 6.dp),
                            ) {
                                Box(
                                    Modifier
                                        .width(56.dp).height(30.dp)
                                        .clip(CircleShape)
                                        .background(if (chosen) p.secondaryContainer.toColor() else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        M3Icons.of(if (tab.icon.isBlank()) "circle" else tab.icon), null, Modifier.size(24.dp),
                                        tint = (if (chosen) p.onSecondaryContainer else p.onSurfaceVariant).toColor(),
                                    )
                                }
                                Text(
                                    tab.label,
                                    fontSize = 12.sp,
                                    color = (if (chosen) p.onSurface else p.onSurfaceVariant).toColor(),
                                    fontWeight = if (chosen) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (height > 96) Spacer(Modifier.height((height - 72).dp))
                }
            }

            Kind.NavRail -> {
                val wide = railLayoutWidth(item) > 90
                val expanded = (item.railExpanded == true)
                Column(
                    Modifier.fillMaxSize().background(p.surfaceContainer.toColor())
                        .padding(top = 32.dp, start = 8.dp, end = 8.dp),
                    horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item.tabs.take(5).forEachIndexed { i, tab ->
                        val chosen = (item.selected ?: 0) == i
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (chosen) p.secondaryContainer.toColor() else Color.Transparent)
                                .noRippleClick {
                                    onTab?.invoke(i)
                                    item.actions["tab:$i"]?.let { onAction?.invoke(it) }
                                }
                                .padding(horizontal = if (expanded) 12.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
                        ) {
                            Icon(
                                M3Icons.of(if (tab.icon.isBlank()) "circle" else tab.icon), null, Modifier.size(24.dp),
                                tint = (if (chosen) p.onSecondaryContainer else p.onSurfaceVariant).toColor(),
                            )
                            if (wide) {
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    tab.label, fontSize = 14.sp,
                                    color = (if (chosen) p.onSecondaryContainer else p.onSurfaceVariant).toColor(),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    item.icon2?.let { Icon(M3Icons.of(it), null, Modifier.padding(12.dp).size(24.dp), tint = p.onSurfaceVariant.toColor()) }
                }
            }

            Kind.SearchBar -> {
                Row(
                    Modifier.fillMaxSize().clip(shape).background(p.surfaceContainerHigh.toColor()).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(M3Icons.of(item.icon ?: "search"), null, Modifier.size(24.dp), tint = p.onSurfaceVariant.toColor())
                    Spacer(Modifier.width(12.dp))
                    /* the label is the hint: a field that holds nothing says what it is for */
                    BasicTextField(
                        value = textValue.orEmpty(),
                        onValueChange = { onText?.invoke(it) },
                        singleLine = true,
                        readOnly = onText == null,
                        textStyle = LocalTextStyle.current.copy(fontSize = 16.sp, color = p.onSurfaceVariant.toColor()),
                        modifier = Modifier.weight(1f).testTag("search-${item.id}"),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (textValue.isNullOrEmpty() && onText != null) {
                                    Text(item.label, fontSize = 16.sp, color = p.onSurfaceVariant.toColor(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                inner()
                            }
                        },
                    )
                    item.icon2?.let { Icon(M3Icons.of(it), null, Modifier.size(24.dp), tint = p.onSurfaceVariant.toColor()) }
                }
            }

            Kind.Card -> {
                val cardBg = when (item.variant) {
                    Variant.Filled -> p.surfaceContainerHighest
                    Variant.Elevated -> p.surfaceContainerLow
                    Variant.Tonal -> p.secondaryContainer
                    Variant.Outlined -> p.surface
                    Variant.Text -> p.surface
                }
                Column(
                    Modifier.fillMaxSize().clip(shape).background(cardBg.toColor())
                        .then(if (item.variant == Variant.Outlined) Modifier.border(1.dp, p.outlineVariant.toColor(), shape) else Modifier),
                ) {
                    if (!item.noImage) {
                        val imgH = (height * 0.58f).dp
                        Box(Modifier.fillMaxWidth().height(imgH).background(p.primaryContainer.toColor().copy(alpha = 0.75f)), contentAlignment = Alignment.Center) {
                            Icon(M3Icons.of(item.icon ?: "image"), null, Modifier.size(32.dp), tint = p.onPrimaryContainer.toColor().copy(alpha = 0.7f))
                        }
                    }
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            item.label, fontSize = 16.sp,
                            color = (if (item.variant == Variant.Tonal) p.onSecondaryContainer else p.onSurface).toColor(),
                            fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        item.supporting?.takeIf { it.isNotBlank() }?.let {
                            Text(it, fontSize = 13.sp, color = (if (item.variant == Variant.Tonal) p.onSecondaryContainer else p.onSurfaceVariant).toColor(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Kind.ListItem -> {
                Row(
                    Modifier.fillMaxSize().clip(shape).background(p.surface.toColor()).noRippleTap({ action() }, longPress).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(p.secondaryContainer.toColor()),
                        contentAlignment = Alignment.Center,
                    ) { Icon(M3Icons.of(item.icon ?: "person"), null, Modifier.size(24.dp), tint = p.onSecondaryContainer.toColor()) }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.label, fontSize = 16.sp, color = p.onSurface.toColor(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        item.supporting?.takeIf { it.isNotBlank() }?.let {
                            Text(it, fontSize = 13.sp, color = p.onSurfaceVariant.toColor(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    item.icon2?.let { Icon(M3Icons.of(it), null, Modifier.size(24.dp), tint = p.onSurfaceVariant.toColor()) }
                }
            }

            Kind.Dialog -> {
                Column(
                    Modifier.fillMaxSize().clip(shape).background(p.surfaceContainerHigh.toColor()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        item.icon?.let { Icon(M3Icons.of(it), null, Modifier.size(24.dp), tint = p.secondary.toColor()); Spacer(Modifier.width(8.dp)) }
                        Text(item.label, fontSize = 22.sp, color = p.onSurface.toColor(), fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                    item.supporting?.let { Text(it, fontSize = 14.sp, color = p.onSurfaceVariant.toColor(), maxLines = 3, overflow = TextOverflow.Ellipsis) }
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.cancel, fontSize = 14.sp, color = p.primary.toColor(), modifier = Modifier.padding(12.dp))
                        Text(strings.yes, fontSize = 14.sp, color = p.primary.toColor(), modifier = Modifier.padding(12.dp))
                    }
                }
            }

            Kind.Snackbar -> {
                Row(
                    Modifier.fillMaxSize().clip(shape).background(p.inverseSurface.toColor()).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.label, fontSize = 14.sp, color = p.inverseOnSurface.toColor(), modifier = Modifier.weight(1f), maxLines = 1)
                    Text(item.supporting ?: "Undo", fontSize = 14.sp, color = p.inversePrimary.toColor(), fontWeight = FontWeight.Medium)
                }
            }

            Kind.TextField, Kind.Select -> {
                val outlined = item.variant != Variant.Filled
                Box(
                    Modifier.fillMaxSize().clip(shape)
                        .background(if (outlined) Color.Transparent else p.surfaceContainerHighest.toColor())
                        .then(if (outlined) Modifier.border(1.dp, p.outline.toColor(), shape) else Modifier)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        item.icon?.let {
                            Icon(M3Icons.of(it), null, Modifier.size(20.dp), tint = p.onSurfaceVariant.toColor())
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.label, fontSize = 12.sp, color = p.primary.toColor(), maxLines = 1)
                            item.supporting?.let { Text(it, fontSize = 15.sp, color = p.onSurface.toColor(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        if (item.kind == Kind.Select) {
                            Icon(M3Icons.of("arrow_drop_down"), null, Modifier.size(24.dp), tint = p.onSurfaceVariant.toColor())
                        }
                    }
                }
            }

            Kind.Switch -> {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 4.dp)
                        .semantics { toggleableState = if (item.checked) ToggleableState.On else ToggleableState.Off }
                        .noRippleClick { onToggle?.invoke(!item.checked) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.label, fontSize = 16.sp, color = p.onSurface.toColor(), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(
                        Modifier.width(52.dp).height(32.dp).clip(CircleShape)
                            .background(if (item.checked) p.primary.toColor() else p.surfaceContainerHighest.toColor())
                            .border(1.dp, if (item.checked) Color.Transparent else p.outline.toColor(), CircleShape),
                    ) {
                        Box(
                            Modifier
                                .align(if (item.checked) Alignment.CenterEnd else Alignment.CenterStart)
                                .padding(horizontal = 4.dp)
                                .size(if (item.checked) 24.dp else 16.dp)
                                .clip(CircleShape)
                                .background(if (item.checked) p.onPrimary.toColor() else p.outline.toColor()),
                        )
                    }
                }
            }

            Kind.Checkbox, Kind.Radio -> {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 4.dp)
                        .semantics {
                            toggleableState = if (item.checked) ToggleableState.On else ToggleableState.Off
                            selected = item.checked
                        }
                        .noRippleClick { onToggle?.invoke(!item.checked) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.kind == Kind.Checkbox) {
                        Box(
                            Modifier.size(18.dp).clip(RoundedCornerShape(2.dp))
                                .background(if (item.checked) p.primary.toColor() else Color.Transparent)
                                .border(2.dp, if (item.checked) p.primary.toColor() else p.onSurfaceVariant.toColor(), RoundedCornerShape(2.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (item.checked) Icon(M3Icons.of("check"), null, Modifier.size(14.dp), tint = p.onPrimary.toColor())
                        }
                    } else {
                        Box(
                            Modifier.size(20.dp).clip(CircleShape).border(2.dp, p.onSurfaceVariant.toColor(), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (item.checked) Box(Modifier.size(10.dp).clip(CircleShape).background(p.primary.toColor()))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(item.label, fontSize = 16.sp, color = p.onSurface.toColor(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Kind.Slider -> {
                val frac = ((item.value ?: 40).coerceIn(0, 100)) / 100f
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
                        val cy = size.height / 2
                        val trackH = 4.dp.toPx()
                        drawRoundRect(
                            color = p.secondaryContainer.toColor(),
                            topLeft = Offset(0f, cy - trackH / 2),
                            size = Size(size.width, trackH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2),
                        )
                        drawRoundRect(
                            color = p.primary.toColor(),
                            topLeft = Offset(0f, cy - trackH / 2),
                            size = Size(size.width * frac, trackH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2),
                        )
                        drawCircle(p.primary.toColor(), radius = 10.dp.toPx(), center = Offset(size.width * frac, cy))
                        drawCircle(p.onPrimary.toColor(), radius = 4.dp.toPx(), center = Offset(size.width * frac, cy))
                    }
                }
            }

            Kind.Image -> {
                val picture = rememberPicture(item.src)
                Box(
                    Modifier.fillMaxSize().clip(shape).background(p.secondaryContainer.toColor()),
                    contentAlignment = Alignment.Center,
                ) {
                    if (picture != null) {
                        Image(
                            bitmap = picture,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(M3Icons.of(item.icon ?: "image"), null, Modifier.size((minOf(width, height) * 0.28f).dp), tint = p.onSecondaryContainer.toColor().copy(alpha = 0.55f))
                    }
                }
            }

            Kind.Camera -> {
                Box(Modifier.fillMaxSize().clip(shape).background(p.inverseSurface.toColor()), contentAlignment = Alignment.Center) {
                    Icon(M3Icons.of(item.icon ?: "photo_camera"), null, Modifier.size(36.dp), tint = p.inverseOnSurface.toColor().copy(alpha = 0.8f))
                    Box(Modifier.fillMaxSize().padding(12.dp).border(1.dp, p.inverseOnSurface.toColor().copy(alpha = 0.25f), RoundedCornerShape(8.dp)))
                }
            }

            Kind.Map -> {
                Box(Modifier.fillMaxSize().clip(shape).background(p.surfaceContainer.toColor())) {
                    Canvas(Modifier.fillMaxSize()) {
                        val step = 28.dp.toPx()
                        var x = 0f
                        while (x < size.width) {
                            drawLine(p.outlineVariant.toColor(), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(p.outlineVariant.toColor(), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                        drawCircle(p.primary.toColor(), 6.dp.toPx(), Offset(size.width * 0.5f, size.height * 0.45f))
                    }
                    Icon(M3Icons.of("map"), null, Modifier.align(Alignment.BottomStart).padding(8.dp).size(20.dp), tint = p.onSurfaceVariant.toColor())
                }
            }

            Kind.LoadingIndicator -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                        val unit = size.minDimension
                        val corner = androidx.compose.ui.geometry.CornerRadius(unit * 0.18f)
                        fun shape(cx: Float, cy: Float, s: Float, col: Color) {
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(cx - s / 2, cy - s / 2),
                                size = Size(s, s),
                                cornerRadius = corner,
                            )
                        }
                        shape(unit * 0.28f, unit * 0.28f, unit * 0.3f, p.primary.toColor())
                        shape(unit * 0.72f, unit * 0.28f, unit * 0.3f, p.secondary.toColor())
                        shape(unit * 0.28f, unit * 0.72f, unit * 0.3f, p.secondary.toColor())
                        shape(unit * 0.72f, unit * 0.72f, unit * 0.3f, p.primary.toColor())
                    }
                }
            }

            Kind.LinearProgress -> {
                val wavy = item.wavy
                val frac = ((item.value ?: 60).coerceIn(0, 100)) / 100f
                val phase = if (animate) {
                    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "progress")
                    t.animateFloat(
                        initialValue = 0f, targetValue = 1f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.LinearEasing),
                        ),
                        label = "phase",
                    ).value
                } else 0f
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                    Canvas(Modifier.fillMaxWidth().height(max(12, if (wavy) 16 else 6).dp)) {
                        val trackH = (if (wavy) 10 else 4).dp.toPx()
                        val cy = size.height / 2
                        if (wavy) {
                            val path = Path()
                            val amp = trackH / 2
                            var x = 0f
                            path.moveTo(0f, cy)
                            while (x <= size.width) {
                                path.lineTo(x, cy + (sin(x / (10.dp.toPx()) + phase * 6.2832f) * amp).toFloat())
                                x += 2f
                            }
                            drawPath(path, p.secondaryContainer.toColor(), style = Stroke(width = trackH, cap = StrokeCap.Round))
                            val activeW = size.width * frac
                            clipRect(0f, 0f, activeW, size.height) {
                                drawPath(path, p.primary.toColor(), style = Stroke(width = trackH, cap = StrokeCap.Round))
                            }
                        } else {
                            drawRoundRect(
                                p.secondaryContainer.toColor(), Offset(0f, cy - trackH / 2), Size(size.width, trackH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2),
                            )
                            drawRoundRect(
                                p.primary.toColor(), Offset(0f, cy - trackH / 2), Size(size.width * frac, trackH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2),
                            )
                        }
                    }
                }
            }

            Kind.CircularProgress -> {
                val frac = ((item.value ?: 60).coerceIn(0, 100)) / 100f
                val spin = if (animate) {
                    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "ring")
                    t.animateFloat(
                        initialValue = 0f, targetValue = 360f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(2200, easing = androidx.compose.animation.core.LinearEasing),
                        ),
                        label = "spin",
                    ).value
                } else 0f
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                        val stroke = max(4f, size.minDimension * 0.09f)
                        val inset = stroke / 2
                        drawArc(
                            p.secondaryContainer.toColor(), 0f, 360f, false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            p.primary.toColor(), -90f + spin, 360f * frac, false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                }
            }

            Kind.SplitButton -> {
                val m = buttonMetrics(buttonHeightOf(item))
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                            .background(container)
                            .then(if (filled.border != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 4.dp, bottomEnd = 4.dp)) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            item.icon?.let { Icon(M3Icons.of(it), null, Modifier.size(m.icon.dp), tint = content); Spacer(Modifier.width(8.dp)) }
                            Text(item.label, fontSize = m.font.sp, color = content, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.width(2.dp))
                    Box(
                        Modifier.width((m.h * 0.9f).dp).fillMaxHeight().clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 28.dp, bottomEnd = 28.dp))
                            .background(container)
                            .then(if (filled.border != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 28.dp, bottomEnd = 28.dp)) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) { Icon(M3Icons.of("arrow_drop_down"), null, Modifier.size(m.icon.dp), tint = content) }
                }
            }

            Kind.FabMenu -> {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                    item.tabs.forEach { tab ->
                        Row(
                            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp))
                                .background(p.surfaceContainerHigh.toColor())
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(M3Icons.of(tab.icon.ifBlank { "circle" }), null, Modifier.size(24.dp), tint = p.onSurfaceVariant.toColor())
                            Spacer(Modifier.width(12.dp))
                            Text(tab.label, fontSize = 15.sp, color = p.onSurface.toColor(), maxLines = 1)
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(fabCornerRadius(56).dp)).background(p.primaryContainer.toColor()),
                        contentAlignment = Alignment.Center,
                    ) { Icon(M3Icons.of(item.icon ?: "close"), null, Modifier.size(24.dp), tint = p.onPrimaryContainer.toColor()) }
                }
            }

            Kind.Toolbar -> {
                Row(
                    Modifier.fillMaxSize().clip(shape).background(p.surfaceContainerHigh.toColor()).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item.tabs.forEach { tab ->
                        Icon(M3Icons.of(tab.icon.ifBlank { "circle" }), null, Modifier.padding(6.dp).size(22.dp), tint = p.onSurfaceVariant.toColor())
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(24.dp).clip(CircleShape).background(p.primary.toColor()))
                }
            }

            Kind.Tabs -> {
                val tabs = item.tabs.ifEmpty { listOf(NavTab("", "Tab")) }
                Column(Modifier.fillMaxSize().background(p.surface.toColor())) {
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        tabs.forEachIndexed { i, tab ->
                            val chosen = (item.selected ?: 0) == i
                            Column(
                                Modifier.weight(1f).fillMaxHeight().noRippleClick {
                                    onTab?.invoke(i)
                                    item.actions["tab:$i"]?.let { onAction?.invoke(it) }
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Text(
                                    tab.label, fontSize = 14.sp,
                                    color = (if (chosen) p.primary else p.onSurfaceVariant).toColor(),
                                    fontWeight = if (chosen) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(bottom = 12.dp),
                                )
                                Box(Modifier.fillMaxWidth(0.6f).height(3.dp).background(if (chosen) p.primary.toColor() else Color.Transparent))
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.outlineVariant.toColor()))
                }
            }

            Kind.Carousel -> {
                val cards = carouselCardsOf(item)
                Row(Modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.forEach { card ->
                        Box(
                            Modifier.width((width * 0.46f).dp).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                                .background(p.secondaryContainer.toColor()),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                card.label, fontSize = 15.sp, color = p.onSecondaryContainer.toColor(),
                                fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Kind.DatePicker -> {
                Column(Modifier.fillMaxSize().clip(shape).background(p.surfaceContainerHigh.toColor()).padding(16.dp)) {
                    Text(item.label.ifBlank { strings.settings }, fontSize = 20.sp, color = p.onSurface.toColor(), fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                            Text(it, fontSize = 11.sp, color = p.onSurfaceVariant.toColor())
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    var day = 1
                    while (day <= 28) {
                        Row(Modifier.fillMaxWidth().height(34.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            for (i in 0 until 7) {
                                if (day > 28) break
                                val d = day
                                Box(
                                    Modifier.size(34.dp).clip(CircleShape)
                                        .background(if (d == 14) p.primary.toColor() else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "$d", fontSize = 12.sp,
                                        color = (if (d == 14) p.onPrimary else p.onSurface).toColor(),
                                    )
                                }
                                day++
                            }
                        }
                    }
                }
            }

            Kind.TimePicker -> {
                Column(Modifier.fillMaxSize().clip(shape).background(p.surfaceContainerHigh.toColor()), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (item.layout == "dialog") {
                        Text("10:10", fontSize = 45.sp, color = p.onSurface.toColor(), modifier = Modifier.padding(top = 16.dp))
                    }
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize().padding(24.dp)) {
                            val r = size.minDimension / 2
                            drawCircle(p.outlineVariant.toColor(), r, Offset(size.width / 2, size.height / 2), style = Stroke(2f))
                            drawLine(p.primary.toColor(), Offset(size.width / 2, size.height / 2), Offset(size.width / 2, size.height / 2 - r * 0.7f), 4f, StrokeCap.Round)
                            drawLine(p.onSurfaceVariant.toColor(), Offset(size.width / 2, size.height / 2), Offset(size.width / 2 + r * 0.55f, size.height / 2 + r * 0.3f), 4f, StrokeCap.Round)
                            drawCircle(p.primary.toColor(), 8f, Offset(size.width / 2, size.height / 2))
                        }
                    }
                }
            }

            Kind.Box -> {
                val fill = item.fill?.let { p.byToken(it) } ?: p.surfaceContainerHigh
                Box(Modifier.fillMaxSize().clip(shape).background(fill.toColor().copy(alpha = if (fill == "transparent") 0f else 1f)))
            }

            Kind.BottomSheet -> {
                val fill = item.fill?.let { p.byToken(it) } ?: p.surfaceContainerLow
                val rr = baseRadii(item, theme)
                Column(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(topStart = rr.tl.dp, topEnd = rr.tr.dp, bottomEnd = 0.dp, bottomStart = 0.dp))
                        .background(fill.toColor()),
                ) {
                    Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.width(32.dp).height(4.dp).clip(CircleShape).background(p.onSurfaceVariant.toColor().copy(alpha = 0.4f)))
                    }
                    item.label.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontSize = 22.sp, color = p.onSurface.toColor(), modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                    }
                    Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(4) { i ->
                            Box(
                                Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (i % 2 == 0) p.secondaryContainer.toColor() else p.surfaceContainerHighest.toColor()),
                            )
                        }
                    }
                }
            }
        }
    }
        }
}

/** a tap without the ripple: the sketches are pictures of controls, not the controls themselves */
@Composable
fun Modifier.noRippleClick(onClick: () -> Unit): Modifier = noRippleTap(onClick, null)

/** a tap and, where the part carries one, a long press */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Modifier.noRippleTap(onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier {
    val interaction = androidx.compose.runtime.remember { MutableInteractionSource() }
    return if (onLongClick == null) {
        this.then(
            Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick),
        )
    } else {
        this.then(
            Modifier.combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        )
    }
}

/**
 * A picture a part carries: a file the editor copied in, a uri the picker handed back, or an asset a
 * built app packed beside its design. Null means "no picture", and the part draws its glyph instead.
 */
@Composable
fun rememberPicture(src: String?): androidx.compose.ui.graphics.ImageBitmap? {
    if (src.isNullOrBlank()) return null
    val context = androidx.compose.ui.platform.LocalContext.current
    return androidx.compose.runtime.remember(src) {
        runCatching {
            val stream = when {
                src.startsWith("asset:") -> context.assets.open(src.removePrefix("asset:"))
                else -> context.contentResolver.openInputStream(android.net.Uri.parse(src))
                    ?: java.io.File(src).takeIf { it.exists() }?.inputStream()
            }
            stream?.use { android.graphics.BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
}
