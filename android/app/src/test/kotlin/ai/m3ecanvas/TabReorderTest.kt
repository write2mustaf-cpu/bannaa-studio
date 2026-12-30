package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** the Items list reorders by dragging its grip, in both directions */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h900dp-xhdpi")
class TabReorderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun modelWithTabs(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Reorder", PantryFixture.design(Lang.En))
        m.addPart(Kind.Tabs)
        return m
    }

    private fun labels(m: AppModel): List<String> {
        val id = m.selectedPartId!!
        return m.doc!!.groups.flatMap { it.items }.first { it.id == id }.tabs.map { it.label }
    }

    private fun grip(m: AppModel, index: Int) =
        compose.onAllNodesWithContentDescription(m.strings.dragToReorder)[index]

    /* one 120px pull is well past the 32dp step, so exactly one swap has to happen */
    private fun pullUp(m: AppModel, index: Int) = grip(m, index).performTouchInput {
        down(Offset(centerX, centerY))
        moveBy(Offset(0f, -120f))
        up()
    }

    private fun pullDown(m: AppModel, index: Int) = grip(m, index).performTouchInput {
        down(Offset(centerX, centerY))
        moveBy(Offset(0f, 120f))
        up()
    }

    @Test
    fun draggingTheSecondTabUpSwapsItWithTheFirst() {
        val m = modelWithTabs()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription(m.strings.properties).performClick()
        compose.waitForIdle()
        val before = labels(m)
        pullUp(m, 1)
        compose.waitForIdle()
        assertEquals(before[1], labels(m)[0])
        assertEquals(before[0], labels(m)[1])
    }

    @Test
    fun draggingTheFirstTabDownSwapsItWithTheSecond() {
        val m = modelWithTabs()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription(m.strings.properties).performClick()
        compose.waitForIdle()
        val before = labels(m)
        pullDown(m, 0)
        compose.waitForIdle()
        assertEquals(before[0], labels(m)[1])
        assertEquals(before[1], labels(m)[0])
    }
}
