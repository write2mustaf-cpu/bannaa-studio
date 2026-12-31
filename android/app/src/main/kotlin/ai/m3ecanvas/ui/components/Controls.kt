package ai.m3ecanvas.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.ui.theme.Lift
import ai.m3ecanvas.ui.theme.Radii
import ai.m3ecanvas.ui.theme.pressScale
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.getValue

/**
 * The two-tone disc the assistant wears everywhere, drawn from the palette in force: the primary of
 * the theme into the secondary it is toned with. It keeps the assistant recognisable — a gradient,
 * never a plain button of the theme — without pinning the interface to one fixed colour.
 */
@Composable
fun aiGradient(): Brush {
    val scheme = MaterialTheme.colorScheme
    return Brush.linearGradient(listOf(scheme.primary, scheme.secondary))
}

/**
 * The one round target for every icon in the app: a single circle, no shadow, a 48dp touch box, and
 * a 24dp icon in the middle. The press is drawn inside the circle, so nothing spills outside it.
 */
@Composable
fun RoundIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    tint: Color? = null,
    container: Color? = null,
    size: Dp = 48.dp,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
        container != null -> container
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val fg = when {
        container != null -> tint ?: MaterialTheme.colorScheme.onSurface
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> tint ?: MaterialTheme.colorScheme.onSurfaceVariant
    }
    val disc = size.coerceAtLeast(40.dp)
    Box(
        modifier = modifier
            .size(maxOf(disc, 48.dp))
            .clip(Radii.icon)
            .clickable(
                interactionSource = source,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(disc)
                .pressScale(source, enabled)
                .clip(Radii.icon)
                .background(if (pressed) bg.pressShade() else bg)
                .alpha(if (enabled) 1f else 0.45f),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = description,
                modifier = Modifier.size((disc * 0.5f).coerceIn(16.dp, 24.dp)),
                tint = fg,
            )
        }
    }
}

/** a press reads as a shade of the same colour, never as a shadow */
private fun Color.pressShade(): Color = copy(alpha = 1f).let { base ->
    val dark = base.luminance() > 0.5f
    if (dark) base.copy(red = base.red * 0.92f, green = base.green * 0.92f, blue = base.blue * 0.92f)
    else base.copy(red = (base.red * 1.12f).coerceAtMost(1f), green = (base.green * 1.12f).coerceAtMost(1f), blue = (base.blue * 1.12f).coerceAtMost(1f))
}

/** what a pill is for: the one filled action, a quieter one, or the chosen value of a set */
enum class PillStyle { Primary, Tonal, Quiet, Chosen }

/** a pill with text: its own surface, border and shadow, and a 48dp target around it */
@Composable
fun Pill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: PillStyle = PillStyle.Quiet,
    enabled: Boolean = true,
) {
    val filled = style == PillStyle.Primary || style == PillStyle.Chosen
    TextPill(onClick, modifier, enabled, style) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

/** a button whose label is laid out by the caller, so dialogs and rows keep their own text */
@Composable
fun TextPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: PillStyle = PillStyle.Quiet,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val filled = style == PillStyle.Primary || style == PillStyle.Chosen
    Box(
        modifier = modifier
            .defaultMinSize(48.dp, 48.dp)
            .pressScale(source, enabled)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(Radii.pill)
            .clickable(interactionSource = source, indication = ripple(), enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = Radii.pill,
            color = when {
                !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
                filled -> MaterialTheme.colorScheme.primary
                style == PillStyle.Tonal -> MaterialTheme.colorScheme.surfaceContainerLow
                else -> MaterialTheme.colorScheme.surface
            },
            contentColor = if (filled && enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                1.dp,
                if (filled || !enabled) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
            ),
            shadowElevation = if (enabled) Lift.button else 0.dp,
            modifier = Modifier.defaultMinSize(48.dp, 40.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

/** the assistant's own button: a gradient disc, white mark, and a lift that says it is special */
@Composable
fun AiDisc(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(maxOf(size, 48.dp))
            .clip(Radii.icon)
            .clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .pressScale(source)
                .clip(Radii.icon)
                .background(aiGradient()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = description,
                modifier = Modifier.size((size * 0.5f).coerceIn(16.dp, 24.dp)),
                tint = Color.White,
            )
        }
    }
}

/** a card: the same radius, fill, hairline edge and lift wherever one is used */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = Radii.card,
    bordered: Boolean = true,
    lifted: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val border = if (bordered) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    val elevation = if (lifted) Lift.card else 0.dp
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = color,
            border = border,
            shadowElevation = elevation,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = color,
            border = border,
            shadowElevation = elevation,
            content = content,
        )
    }
}

/** every text field in the app: one radius, one border, one fill, one focus colour */
@Composable
fun AppField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        isError = isError,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        textStyle = textStyle ?: MaterialTheme.typography.bodyLarge,
        shape = Radii.field,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

/** every dialog: the same radius, the same surface, the same pill buttons */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = Radii.dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** every dropdown: rounded, bordered, lifted */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = Radii.menu,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = Lift.dock,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

/** a row inside an [AppMenu] that keeps the 48dp target and the app's text style */
@Composable
fun MenuRow(text: String, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        onClick = onClick,
        enabled = enabled,
        leadingIcon = icon?.let { { Icon(it, null, Modifier.size(20.dp)) } },
        modifier = Modifier.heightIn(min = 48.dp),
    )
}
