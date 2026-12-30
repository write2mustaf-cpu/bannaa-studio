package ai.m3ecanvas.runtime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.ViewConfiguration
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.EventKind
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.ShapeAxis
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A design's events have to work in the app that is built from it, not only in the editor. These
 * tests press a part in the runtime and check the platform actually saw the event: a toast appeared,
 * a dialler was asked for, a browser was asked for, a dialog went up.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class RuntimeEventsTest {

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun design(action: Action?, long: Action? = null): Doc {
        val home = Frame(id = "home", name = "Home", x = 0, y = 0)
        val other = Frame(id = "other", name = "Other", x = 500, y = 0)
        return Doc(
            frames = listOf(home, other),
            groups = listOf(
                Group(
                    id = "g", x = 16, y = 200, axis = ShapeAxis.Y,
                    items = listOf(
                        Item(
                            id = "button", kind = Kind.Button, label = "Order", size = 380,
                            action = action, longAction = long,
                        ),
                    ),
                ),
            ),
        )
    }

    /** the runtime always draws inside an activity, and a dialog needs one to attach to */
    private val activity by lazy {
        org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
    }

    private fun view(doc: Doc): DesignView {
        val v = DesignView(activity, doc)
        v.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY),
        )
        v.layout(0, 0, 1080, 1920)
        v.draw(Canvas(Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)))
        return v
    }

    /** a press held for [holdMs], so a long press and a tap are the same code path here */
    private fun press(v: DesignView, x: Int, y: Int, holdMs: Long = 0) {
        val scale = v.width / 412f
        val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x * scale, y * scale, 0)
        v.onTouchEvent(down)
        down.recycle()
        val up = MotionEvent.obtain(0, holdMs, MotionEvent.ACTION_UP, x * scale, y * scale, 0)
        v.onTouchEvent(up)
        up.recycle()
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun aMessageEventShowsTheWordsItCarries() {
        press(view(design(Action(kind = EventKind.Message, message = "Order sent"))), 100, 220)
        assertEquals("Order sent", org.robolectric.shadows.ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun aLinkEventAsksTheBrowser() {
        press(view(design(Action(kind = EventKind.Link, url = "https://m3e.example"))), 100, 220)
        val started = shadowOf(context).nextStartedActivity
        assertEquals(android.content.Intent.ACTION_VIEW, started?.action)
        assertEquals("https://m3e.example", started?.data?.toString())
    }

    @Test
    fun aCallEventAsksTheDialler() {
        press(view(design(Action(kind = EventKind.Call, phone = "5551234"))), 100, 220)
        val started = shadowOf(context).nextStartedActivity
        assertEquals(android.content.Intent.ACTION_DIAL, started?.action)
        assertEquals("tel:5551234", started?.data?.toString())
    }

    @Test
    fun aSendEventAsksForAClientThatCanCarryTheText() {
        press(view(design(Action(kind = EventKind.Send, text = "hello"))), 100, 220)
        val started = shadowOf(context).nextStartedActivity
        assertEquals(android.content.Intent.ACTION_SENDTO, started?.action)
        assertEquals("hello", started?.getStringExtra(android.content.Intent.EXTRA_TEXT))
    }

    @Test
    fun aDialogEventReallyGoesUp() {
        press(view(design(Action(kind = EventKind.Dialog, title = "Delete?", text = "Sure?"))), 100, 220)
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        assertTrue("a dialog event must open a dialog", dialog != null && dialog.isShowing)
    }

    @Test
    fun aLongPressRunsTheLongEventAndNotTheTap() {
        val doc = design(
            action = Action(kind = EventKind.Message, message = "tap"),
            long = Action(kind = EventKind.Message, message = "hold"),
        )
        val v = view(doc)
        press(v, 100, 220, holdMs = ViewConfiguration.getLongPressTimeout() + 100L)
        assertEquals("hold", org.robolectric.shadows.ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun aShortTapOnTheSamePartStillRunsTheTapEvent() {
        val doc = design(
            action = Action(kind = EventKind.Message, message = "tap"),
            long = Action(kind = EventKind.Message, message = "hold"),
        )
        val v = view(doc)
        press(v, 100, 220, holdMs = 10)
        assertEquals("tap", org.robolectric.shadows.ShadowToast.getTextOfLatestToast())
    }
}
