package ai.m3ecanvas.runtime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Variant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The APK a phone installs starts this activity, so the activity itself is started here: it must
 * inflate, put the design on screen, paint real pixels, and explain itself when a design is missing
 * instead of crashing with a blank window.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class RuntimeActivityTest {

    private val design = Doc(
        frames = listOf(Frame(id = "home", name = "Home", x = 0, y = 0)),
        groups = listOf(
            Group(
                id = "g1", x = 16, y = 160,
                items = listOf(Item(id = "b1", kind = Kind.Button, label = "Start cooking", variant = Variant.Filled, size = 380)),
            ),
        ),
        paletteKey = "green",
        title = "Plants",
    )

    class WithDesign : RuntimeActivity() {
        override fun readDesign(): Doc? = designOf()
        companion object {
            var designOf: () -> Doc? = { null }
        }
    }

    class WithoutDesign : RuntimeActivity() {
        override fun readDesign(): Doc? = null
    }

    @Test
    fun itOpensAndPaintsTheDesign() {
        WithDesign.designOf = { design }
        val activity = Robolectric.buildActivity(WithDesign::class.java).setup().get()
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        assertEquals(1, content.childCount)
        val view = content.getChildAt(0)
        assertTrue("the design view should be the content, was ${view.javaClass.name}", view is DesignView)

        view.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, 1080, 2340)
        val bitmap = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        assertTrue("nothing was painted", bitmap.getPixel(540, 1200) != 0)
    }

    @Test
    fun aDesignThatIsMissingSaysSoInsteadOfShowingNothing() {
        val activity = Robolectric.buildActivity(WithoutDesign::class.java).setup().get()
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        val view = content.getChildAt(0)
        assertTrue(view is TextView)
        assertTrue((view as TextView).text.isNotEmpty())
    }
}
