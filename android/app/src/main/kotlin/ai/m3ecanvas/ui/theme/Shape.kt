package ai.m3ecanvas.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * The shape vocabulary of the interface. Every control is a circle or a full pill, every panel is
 * one of the three radii below, so a screen never invents its own corner.
 */
object Radii {
    val icon = CircleShape
    val pill = CircleShape
    val tile = RoundedCornerShape(20.dp)
    val card = RoundedCornerShape(24.dp)
    val field = RoundedCornerShape(20.dp)
    val menu = RoundedCornerShape(20.dp)
    val dialog = RoundedCornerShape(28.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
}

/** how far a surface lifts off the page: a button barely, a card a little, a floating dock clearly */
object Lift {
    val button = 2.dp
    val raised = 3.dp
    val card = 3.dp
    val dock = 8.dp
}

object Timings {
    const val press = 120
    const val standard = 200
}

val AppEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * The press the whole app shares: the control sinks a little while a finger is on it and springs
 * back when it lifts. The ripple itself comes from the clickable, so both effects travel together.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = tween(Timings.press, easing = AppEase),
        label = "press",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}
