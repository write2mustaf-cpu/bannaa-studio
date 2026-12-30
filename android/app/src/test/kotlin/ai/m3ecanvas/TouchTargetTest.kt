package ai.m3ecanvas

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import ai.m3ecanvas.ui.screens.DESIGN_SURFACE
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Section 6 of the request: a finger gets at least 48dp, and nothing interactive is pushed halfway
 * outside the window at any phone width. Both are read from the semantics tree, so this covers
 * every button the user can actually press rather than a sample.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h732dp-xhdpi")
class TouchTargetTest {

    @get:Rule
    val compose = createComposeRule()

    private val minSide = 47.5f

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        return m
    }

    private fun pressables(): List<SemanticsNode> =
        compose.onRoot().fetchSemanticsNode().let { root ->
            val out = mutableListOf<SemanticsNode>()
            fun walk(n: SemanticsNode, inDesign: Boolean) {
                val tag = if (n.config.contains(SemanticsProperties.TestTag)) n.config[SemanticsProperties.TestTag] else null
                val design = inDesign || tag == DESIGN_SURFACE
                /* the design itself is drawn to scale inside a frame, so its parts are not app chrome */
                if (!design && n.config.contains(SemanticsActions.OnClick)) out += n
                n.children.forEach { walk(it, design) }
            }
            walk(root, false)
            /* a node of zero size is not on screen at all: an off-screen frame or a hidden panel */
            out.filter { it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f }
        }

    private fun describe(n: SemanticsNode): String {
        val config = n.config
        val label = if (config.contains(SemanticsProperties.ContentDescription)) {
            config[SemanticsProperties.ContentDescription]
        } else if (config.contains(SemanticsProperties.Text)) {
            config[SemanticsProperties.Text].map { it.text }
        } else null
        val r = n.boundsInRoot
        return "${label ?: "(unlabelled)"} ${r.width.toInt()}x${r.height.toInt()} at ${r.left.toInt()},${r.top.toInt()}"
    }

    private fun checkScreen(route: Route) {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        compose.runOnUiThread { m.go(route) }
        compose.waitForIdle()

        val density = compose.density.density
        val window = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val nodes = pressables()

        /* the layout size, not the part visible today: a scrolling list may show a tile half way */
        val tooSmall = nodes.filter { it.size.width / density < minSide || it.size.height / density < minSide }
        val outside = nodes.filter { n ->
            val b = n.boundsInRoot
            val intersects = b.right > 0f && b.bottom > 0f && b.left < window.right && b.top < window.bottom
            val overflowsSideways = n.size.width > window.width + 1f
            !intersects || overflowsSideways
        }
        if (tooSmall.isNotEmpty()) {
            println("DIAG window=${window.width}x${window.height} route=$route")
            nodes.filter { it.boundsInRoot.left < 120f }.forEach { println("DIAG rail ${describe(it)}") }
        }
        assertTrue("$route (window ${window.width}x${window.height}): smaller than 48dp: ${tooSmall.map(::describe)}", tooSmall.isEmpty())
        assertTrue("$route: placed outside the window: ${outside.map(::describe)}", outside.isEmpty())
        assertTrue("$route: nothing pressable at all", nodes.isNotEmpty())
    }

    @Test
    fun projects() = checkScreen(Route.Projects)

    @Test
    fun designer() = checkScreen(Route.Designer)

    @Test
    fun preview() = checkScreen(Route.Preview)

    @Test
    fun build() = checkScreen(Route.Build)

    @Test
    fun settings() = checkScreen(Route.Settings)

    @Test
    fun assistant() = checkScreen(Route.AiChat)

    @Test
    fun welcome() = checkScreen(Route.Welcome)

    @Test
    fun codeEditor() = checkScreen(Route.Code)

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun projectsAt320() = checkScreen(Route.Projects)

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun designerAt360() = checkScreen(Route.Designer)

    @Test
    @Config(qualifiers = "w892dp-h412dp-xhdpi")
    fun designerInLandscape() = checkScreen(Route.Designer)
}
