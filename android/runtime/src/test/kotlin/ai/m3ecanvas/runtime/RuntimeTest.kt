package ai.m3ecanvas.runtime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.ShapeAxis
import ai.m3ecanvas.core.Variant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The runtime is what a built APK actually runs, so it is tested on its own: it draws, it takes a tap
 * and moves to the screen the button points at, and back returns. The native graphics mode is on, so
 * these are real Skia calls rather than shadows that would hide a crash.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class RuntimeTest {

    private fun design(): Doc {
        val home = Frame(id = "home", name = "Home", x = 0, y = 0)
        val second = Frame(id = "second", name = "Second", x = 500, y = 0)
        return Doc(
            frames = listOf(home, second),
            groups = listOf(
                Group(
                    id = "g1", x = 16, y = 120,
                    items = listOf(
                        Item(
                            id = "b1", kind = Kind.Button, label = "Open", variant = Variant.Filled,
                            size = 380, action = Action("second"),
                        ),
                    ),
                ),
                Group(
                    id = "g2", x = 516, y = 120, axis = ShapeAxis.Y,
                    items = listOf(
                        Item(id = "t1", kind = Kind.Text, label = "Second screen", size = 22),
                        Item(
                            id = "b2", kind = Kind.Button, label = "Back", variant = Variant.Tonal,
                            size = 380, action = Action("home"),
                        ),
                    ),
                ),
                Group(
                    id = "g3", x = 16, y = 300,
                    items = listOf(Item(id = "n1", kind = Kind.BottomNav, label = "", size = 380, selected = 0)),
                ),
            ),
            paletteKey = "green",
            title = "Runtime test",
        )
    }

    private fun view(doc: Doc = design()): DesignView {
        val v = DesignView(ApplicationProvider.getApplicationContext(), doc)
        v.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        v.layout(0, 0, 1080, 1920)
        return v
    }

    @Test
    fun drawsTheFirstScreenWithoutCrashing() {
        val v = view()
        val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bitmap))
        assertEquals("home", v.currentScreenId)
        assertEquals(2, v.screenCount)
        val painted = (0 until 1920 step 40).any { y ->
            (0 until 1080 step 40).any { x -> bitmap.getPixel(x, y) != 0 }
        }
        assertTrue("the screen should have been drawn", painted)
    }

    @Test
    fun aTapFollowsTheButtonsActionAndBackReturns() {
        val v = view()
        v.draw(Canvas(Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)))

        /* the button sits at y 120..176 in design units, and the view scales 412 → 1080 */
        val scale = 1080f / 412f
        val x = 200f * scale
        val y = 148f * scale
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, x, y, 0)
        v.onTouchEvent(down)
        v.onTouchEvent(up)
        down.recycle()
        up.recycle()
        assertEquals("second", v.currentScreenId)

        assertTrue(v.back())
        assertEquals("home", v.currentScreenId)
        assertFalse(v.back())
    }

    @Test
    fun theDesignKeepsItsOwnColours() {
        val v = view()
        val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bitmap))
        val topLeft = bitmap.getPixel(5, 5)
        assertTrue("the surface must be opaque", (topLeft ushr 24) == 0xFF)
    }
}
