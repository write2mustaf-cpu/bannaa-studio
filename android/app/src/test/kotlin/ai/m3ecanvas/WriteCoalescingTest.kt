package ai.m3ecanvas

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A hand that keeps moving must not be answered with a file write per frame. A burst of edits is
 * one write; leaving the designer, undo and redo write at once, because the caller reads the file
 * straight afterwards.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class WriteCoalescingTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        return m
    }

    @Test
    fun aBurstOfEditsIsOneWrite() {
        val m = model()
        val frame = m.doc!!.frames.first().id
        val before = m.store.saves

        repeat(40) { i -> m.updateFrame(frame) { it.copy(name = "Dinner $i") } }

        assertEquals("a burst of edits must not write the file forty times", before, m.store.saves)
        m.flushWrites()
        assertEquals("the burst is written once", before + 1, m.store.saves)
        assertEquals("and it is the last edit that was written", "Dinner 39", m.store.doc(m.meta!!.id)!!.frames.first().name)
    }

    @Test
    fun leavingTheDesignerWritesAtOnce() {
        val m = model()
        m.go(Route.Designer)
        compose.waitForIdle()
        val before = m.store.saves
        m.updateFrame(m.doc!!.frames.first().id) { it.copy(name = "Dinner") }

        m.exitToProjects()

        assertEquals("the exit writes the file before the library appears", before + 1, m.store.saves)
        assertEquals("Dinner", m.store.doc(m.meta!!.id)!!.frames.first().name)
    }

    @Test
    fun undoAndRedoAreOnDiskWhenTheyReturn() {
        val m = model()
        val frame = m.doc!!.frames.first().id
        val original = m.doc!!.frames.first().name
        m.updateFrame(frame) { it.copy(name = "Dinner") }

        m.undo()
        assertEquals("the undo is on disk", original, m.store.doc(m.meta!!.id)!!.frames.first().name)
        m.redo()
        assertEquals("the redo is on disk", "Dinner", m.store.doc(m.meta!!.id)!!.frames.first().name)
    }

    @Test
    fun theDesignerIsStillSavingWhileItIsUsed() {
        val m = model()
        val frame = m.doc!!.frames.first().id
        m.updateFrame(frame) { it.copy(name = "Lunch") }

        /* the settle timer and the write run off the main thread, so the test waits them out and
           keeps handing the main looper the result they post back */
        val deadline = System.currentTimeMillis() + 5_000
        var stored: String? = null
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            stored = runCatching { m.store.doc(m.meta!!.id)!!.frames.first().name }.getOrNull()
            if (stored == "Lunch") break
            Thread.sleep(20)
        }
        assertEquals("an edit must reach the disk while the designer stays open", "Lunch", stored)
    }
}
