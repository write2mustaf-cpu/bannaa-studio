package ai.m3ecanvas.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.ui.theme.AiSkin

/**
 * The assistant's own round action: a 1dp edge, a line icon, and no shadow. The circle may be 38dp
 * in a header or 30dp under a message, and the finger still gets a 48dp square to land in.
 */
@Composable
fun ChatAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    container: Color = Color.Unspecified,
    edge: Color = Color.Unspecified,
    enabled: Boolean = true,
    loading: Boolean = false,
    selected: Boolean = false,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        label = "chat-action",
    )
    val live = enabled && !loading
    val fill = when {
        selected -> AiSkin.accent
        container != Color.Unspecified -> container
        else -> AiSkin.bar
    }
    val ink = when {
        selected -> androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
        tint != Color.Unspecified -> tint
        else -> AiSkin.ink
    }
    val stroke = when {
        selected -> Color.Transparent
        edge != Color.Unspecified -> edge
        else -> AiSkin.line
    }
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = source,
                indication = ripple(bounded = true),
                enabled = live,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .alpha(if (enabled) 1f else 0.38f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(scale)
                .clip(CircleShape)
                .background(fill)
                .border(1.dp, stroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(iconSize * 0.8f),
                    strokeWidth = 2.dp,
                    color = ink,
                )
            } else {
                Icon(icon, contentDescription = description, modifier = Modifier.size(iconSize), tint = ink)
            }
        }
    }
}
