package ai.m3ecanvas.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val FlagGreen = Color(0xFF009229)
private val FlagRed = Color(0xFFE30016)
private const val INNER_TO_OUTER = 0.382f

/**
 * The independence flag, drawn rather than shipped as a bitmap: three equal bands, three stars whose
 * centres sit at 21, 50 and 79 percent of the width with a radius of a tenth of it.
 */
@Composable
fun SyriaFlag(modifier: Modifier = Modifier, width: Dp = 72.dp, height: Dp = 48.dp) {
    val edge = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier
            .size(width, height)
            .clip(RoundedCornerShape(6.dp))
            .testTag("syria-flag"),
    ) {
        val w = size.width
        val h = size.height
        val band = h / 3f
        drawRect(FlagGreen, size = Size(w, band))
        drawRect(Color.White, topLeft = Offset(0f, band), size = Size(w, band))
        drawRect(Color.Black, topLeft = Offset(0f, band * 2f), size = Size(w, band))
        val radius = w * 0.10f
        listOf(0.21f, 0.50f, 0.79f).forEach { centre -> drawStar(Offset(w * centre, h / 2f), radius, FlagRed) }
        drawRoundRect(
            color = edge,
            size = Size(w, h),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(1.dp.toPx()),
        )
    }
}

/**
 * The flag of Palestine, a vector rather than a drawing: black, white, green, and the red triangle
 * at the hoist on the left. It keeps that side in Arabic too, so it is never mirrored.
 */
@Composable
fun PalestineFlag(modifier: Modifier = Modifier, width: Dp = 72.dp, height: Dp = 48.dp) {
    Image(
        painter = painterResource(ai.m3ecanvas.R.drawable.flag_palestine),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(6.dp))
            .testTag("palestine-flag"),
    )
}

private fun DrawScope.drawStar(centre: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) radius else radius * INNER_TO_OUTER
        val x = centre.x + (r * cos(angle)).toFloat()
        val y = centre.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

/**
 * The Japanese flag: a white field and a red disc whose diameter is three fifths of the height, which
 * is the proportion the law on the national flag sets. Drawn here for the same reason the Syrian one
 * is: a shape that stays sharp at every size the row is drawn at.
 */
@Composable
fun JapanFlag(modifier: Modifier = Modifier, width: Dp = 72.dp, height: Dp = 48.dp) {
    val edge = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier
            .size(width, height)
            .clip(RoundedCornerShape(6.dp))
            .testTag("japan-flag"),
    ) {
        val w = size.width
        val h = size.height
        drawRect(Color.White, size = Size(w, h))
        drawCircle(
            color = Color(0xFFBC002D),
            radius = h * 0.3f,
            center = Offset(w / 2f, h / 2f),
        )
        drawRoundRect(
            color = edge,
            size = Size(w, h),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(1.dp.toPx()),
        )
    }
}
