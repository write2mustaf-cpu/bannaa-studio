package ai.m3ecanvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** renders the launcher icon at store size, straight from the same drawable the app ships */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h732dp-xxhdpi")
class StoreIconTest {

    @Test
    fun icon() {
        assumeTrue(StoreShots.enabled)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return
        val size = 1024
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        val dir = File(System.getProperty("m3e.shots")!!).apply { mkdirs() }
        FileOutputStream(File(dir, "icon-1024.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
