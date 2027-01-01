package ai.m3ecanvas.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.ui.theme.AiSkin

/**
 * The assistant's own round action: 48dp, a 1dp edge, a 24dp line icon, and no shadow. It is used
 * only inside the assistant screens; the rest of the app keeps its own button.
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
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, stroke, CircleShape)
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
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = ink,
            )
        } else {
            Icon(icon, contentDescription = description, modifier = Modifier.size(24.dp), tint = ink)
        }
    }
}
