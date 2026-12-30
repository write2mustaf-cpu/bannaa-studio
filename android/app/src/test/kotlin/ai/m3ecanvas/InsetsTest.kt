package ai.m3ecanvas

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.App as M3EApp
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The app draws edge to edge, so the bars are painted over unless the insets are handled once at the
 * root. This composes the real App the way MainActivity does, pushes a 36dp status bar and a 66dp
 * navigation bar into the window, draws it, and reads the pixels: both bar strips must be background
 * only, in English and in Arabic. With xhdpi in the qualifiers 1dp is 2px, so 36dp is 72px.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class InsetsTest {

    private val statusBarPx = 72
    private val navigationBarPx = 132
    private val app: Application = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        app.getSharedPreferences("m3e", 0).edit().putBoolean("welcomeSeen", true).commit()
    }

    private fun render(language: String, screenshot: String): Bitmap {
        val model = AppModel(app).apply {
            finishWelcome()
            setLanguage(language)
        }
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.enableEdgeToEdge()
        activity.setContent { M3EApp(model) }
        shadowOf(Looper.getMainLooper()).idle()

        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, statusBarPx, 0, navigationBarPx))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.NONE)
            .build()
            .toWindowInsets()!!
        activity.window.decorView.dispatchApplyWindowInsets(insets)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("the model must really be in ${language}", language, model.lang.code)
        val decor: View = activity.window.decorView
        val width = 720
        val height = 1560
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))
        File("/tmp/$screenshot").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bitmap
    }

    /** pixels in the strip that differ from the top corner pixel: buttons and text do, background does not */
    private fun paintedPixels(bitmap: Bitmap, fromRow: Int, toRow: Int): Int {
        val background = bitmap.getPixel(bitmap.width - 1, 0)
        var painted = 0
        for (y in fromRow until toRow) {
            for (x in 0 until bitmap.width) {
                if (bitmap.getPixel(x, y) != background) painted++
            }
        }
        return painted
    }

    private fun assertBarsAreClean(language: String, screenshot: String) {
        val bitmap = render(language, screenshot)
        val top = paintedPixels(bitmap, 0, statusBarPx)
        val bottom = paintedPixels(bitmap, bitmap.height - navigationBarPx, bitmap.height)
        assertEquals("$language: pixels drawn under the status bar", 0, top)
        assertEquals("$language: pixels drawn under the navigation bar", 0, bottom)
    }

    @Test
    fun nothingIsDrawnUnderTheBarsInEnglish() = assertBarsAreClean("en", "insets-en.png")

    @Test
    fun nothingIsDrawnUnderTheBarsInArabic() = assertBarsAreClean("ar", "insets-ar.png")
}
