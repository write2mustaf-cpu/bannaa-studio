package ai.m3ecanvas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.AndroidComposeTestRule

/**
 * The window as it is actually painted, drawn straight into a bitmap. captureToImage waits for a
 * redraw callback that Robolectric never delivers, so the decor view is drawn by hand.
 */
fun AndroidComposeTestRule<*, ComponentActivity>.windowBitmap(): Bitmap {
    val view: View = activity.window.decorView
    if (view.width == 0) {
        val metrics = activity.resources.displayMetrics
        view.measure(
            View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, metrics.widthPixels, metrics.heightPixels)
    }
    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    return bitmap
}

/** how many pixels of the window are this colour, within a small tolerance for rounding */
fun Bitmap.countOf(color: Color, tolerance: Int = 6): Int {
    val want = color.toArgb()
    val wr = (want shr 16) and 0xFF
    val wg = (want shr 8) and 0xFF
    val wb = want and 0xFF
    var n = 0
    for (y in 0 until height step 2) {
        for (x in 0 until width step 2) {
            val p = getPixel(x, y)
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            if (kotlin.math.abs(r - wr) <= tolerance && kotlin.math.abs(g - wg) <= tolerance && kotlin.math.abs(b - wb) <= tolerance) n++
        }
    }
    return n * 4
}

/** the average brightness of the window, 0 dark to 1 light */
fun Bitmap.brightness(): Float {
    var sum = 0.0
    var n = 0
    for (y in 0 until height step 4) {
        for (x in 0 until width step 4) {
            val p = getPixel(x, y)
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            sum += (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
            n++
        }
    }
    return (sum / n).toFloat()
}
