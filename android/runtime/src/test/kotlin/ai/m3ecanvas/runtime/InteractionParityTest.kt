package ai.m3ecanvas.runtime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.ShapeAxis
import ai.m3ecanvas.core.Variant
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The built app is a canvas, so every control has to be wired by hand. These tests press the controls
 * a design can contain and insist that something actually happens: the search bar takes text, a chip
 * toggles, a tab bar moves to the tab that was pressed, and a card answers the finger.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class InteractionParityTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun design(): Doc {
        val home = Frame(id = "home", name = "Home", x = 0, y = 0)
        return Doc(
            frames = listOf(home),
            groups = listOf(
                Group(id = "g-search", x = 16, y = 100, items = listOf(
                    Item(id = "search", kind = Kind.SearchBar, label = "Search recipes", size = 380),
                )),
                Group(id = "g-chips", x = 16, y = 200, axis = ShapeAxis.X, items = listOf(
                    Item(id = "chip", kind = Kind.Chip, label = "Quick", variant = Variant.Outlined, checked = false, size = 120),
                )),
                Group(id = "g-tabs", x = 16, y = 300, items = listOf(
                    Item(id = "tabs", kind = Kind.Tabs, size = 380, selected = 0, tabs = listOf(
                        ai.m3ecanvas.core.NavTab("", "One"), ai.m3ecanvas.core.NavTab("", "Two"),
                    )),
                )),
                Group(id = "g-card", x = 16, y = 420, items = listOf(
                    Item(id = "card", kind = Kind.Card, label = "Roast tomato pasta", size = 380, size2 = 160, variant = Variant.Elevated),
                )),
            ),
            paletteKey = "purple",
        )
    }

    private fun view(doc: Doc = design()): DesignView = DesignView(context, doc).apply {
        measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY),
        )
        layout(0, 0, 1080, 2340)
    }

    /** the view fades a screen in for 220ms; tests wait that out so a diff means the control moved */
    private fun settle() = Thread.sleep(280)

    private fun bitmap(v: DesignView): Bitmap =
        Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }

    private fun regionDiff(a: Bitmap, b: Bitmap, top: Int, bottom: Int): Int {
        var diff = 0
        for (y in top until bottom) for (x in 0 until a.width) if (a.getPixel(x, y) != b.getPixel(x, y)) diff++
        return diff
    }

    /** the canvas maps a design point to a view point through the frame origin and the scale */
    private fun press(v: DesignView, x: Int, y: Int, up: Boolean = true) {
        val sx = x * v.width / 412f
        val sy = y * v.width / 412f
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, sx, sy, 0)
        v.onTouchEvent(down)
        down.recycle()
        if (up) {
            val move = MotionEvent.obtain(0, 10, MotionEvent.ACTION_UP, sx, sy, 0)
            v.onTouchEvent(move)
            move.recycle()
        }
        settle()
    }

    @Test
    fun theSearchBarTakesText() {
        val v = view()
        settle()
        press(v, 100, 120)
        assertTrue("tapping the search bar must make the view a text editor", v.onCheckIsTextEditor())
        val connection = v.onCreateInputConnection(EditorInfo())
        assertNotNull("the search bar must offer an input connection to the keyboard", connection)
        connection!!.commitText("pasta", 1)
        assertEquals("pasta", v.textOf("search"))
    }

    @Test
    fun aChipToggles() {
        val v = view()
        settle()
        val before = bitmap(v)
        press(v, 60, 220)
        val after = bitmap(v)
        assertTrue("a chip must look different once it is selected", regionDiff(before, after, 380, 620) > 0)
        assertTrue("the chip must remember that it is on", v.stateOf("chip").checked)
    }

    @Test
    fun theTabBarMovesToTheTabThatIsPressed() {
        val v = view()
        settle()
        press(v, 16 + 380 - 20, 320)
        assertEquals(1, v.stateOf("tabs").selected)
    }

    @Test
    fun threeScreensMoveForwardAndBack() {
        val one = Frame(id = "one", name = "One", x = 0, y = 0)
        val two = Frame(id = "two", name = "Two", x = 460, y = 0)
        val three = Frame(id = "three", name = "Three", x = 920, y = 0)
        val v = view(
            Doc(
                frames = listOf(one, two, three),
                groups = listOf(
                    Group(id = "g1", x = 16, y = 100, items = listOf(
                        Item(id = "next1", kind = Kind.Button, label = "Next", size = 200, action = Action("two")),
                    )),
                    Group(id = "g2", x = 476, y = 100, items = listOf(
                        Item(id = "next2", kind = Kind.Button, label = "Next", size = 200, action = Action("three")),
                    )),
                    Group(id = "g3", x = 936, y = 100, items = listOf(
                        Item(id = "done", kind = Kind.Button, label = "Done", size = 200),
                    )),
                ),
                paletteKey = "purple",
            ),
        )
        settle()
        press(v, 100, 120)
        assertEquals("two", v.currentScreenId)
        press(v, 100, 120)
        assertEquals("three", v.currentScreenId)
        assertTrue("back must return to the screen that led here", v.back())
        assertEquals("two", v.currentScreenId)
        assertTrue(v.back())
        assertEquals("one", v.currentScreenId)
        assertTrue("a second back at the start has nowhere to go", !v.back())
    }

    @Test
    fun anOverlayLeavesWhenTouched() {
        val v = view(
            Doc(
                frames = listOf(Frame(id = "one", name = "One", x = 0, y = 0)),
                groups = listOf(
                    Group(id = "g", x = 16, y = 100, items = listOf(
                        Item(id = "sheet", kind = Kind.BottomSheet, label = "Filters", size = 300),
                    )),
                ),
                paletteKey = "purple",
            ),
        )
        settle()
        val before = bitmap(v)
        press(v, 100, 160)
        settle()
        val after = bitmap(v)
        assertTrue("a sheet that was touched must go away", regionDiff(before, after, 300, 560) > 0)
    }

    @Test
    fun aCardAnswersTheFinger() {
        val v = view()
        settle()
        val before = bitmap(v)
        press(v, 100, 460, up = false)
        val pressed = bitmap(v)
        assertTrue("a card must show that it is being pressed", regionDiff(before, pressed, 900, 1200) > 0)
    }
}
