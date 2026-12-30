package ai.m3ecanvas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import java.io.File
import java.io.FileOutputStream

/**
 * Writes real screenshots of the app for the store listing. Off unless -Dm3e.shots=<dir> is set,
 * so a normal test run writes nothing. The window is drawn straight into a bitmap because the
 * captureToImage helper waits for a redraw callback that Robolectric never delivers.
 */
object StoreShots {

    private val dir: File? = System.getProperty("m3e.shots")?.takeIf { it.isNotBlank() }?.let { File(it).apply { mkdirs() } }

    val enabled: Boolean get() = dir != null

    /** runs the first click action among the matching nodes: Robolectric cannot deliver touch at every position */
    fun clickFirst(nodes: List<SemanticsNode>) {
        nodes.firstOrNull { it.config.contains(SemanticsActions.OnClick) }?.config?.let { it[SemanticsActions.OnClick].action?.invoke() }
    }

    fun capture(rule: AndroidComposeTestRule<*, ComponentActivity>, name: String) {
        val out = dir ?: return
        rule.waitForIdle()
        val view: View = rule.activity.window.decorView
        if (view.width == 0) {
            val metrics = rule.activity.resources.displayMetrics
            view.measure(
                View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, metrics.widthPixels, metrics.heightPixels)
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        FileOutputStream(File(out, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
