package ai.m3ecanvas

import android.app.Application
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.data.Store
import ai.m3ecanvas.ui.AppModel
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The library starts empty: no demo projects and no template row. Updating must not remove anything a
 * person made, which is why the seeding code is gone rather than repurposed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibraryTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun aFreshInstallHasNoProjectsAtAll() {
        val model = AppModel(app)
        assertTrue("a new library must be empty, found ${model.metas.map { it.title }}", model.metas.isEmpty())
    }

    @Test
    fun creatingTheFirstProjectWorksFromTheEmptyLibrary() {
        val model = AppModel(app)
        model.createNew()
        assertEquals(1, model.metas.size)
        assertTrue(model.doc != null)
    }

    @Test
    fun aProjectMadeByTheUserIsStillThereAfterTheUpdate() {
        val store = Store(app)
        val mine = store.create(PantryFixture.design(Lang.En), "My own pantry")
        val before = DocJson.encodeToString(ai.m3ecanvas.core.Doc.serializer(), store.doc(mine.id)!!)

        val model = AppModel(app)

        assertEquals("the update must not delete the library", listOf("My own pantry"), model.metas.map { it.title })
        val after = DocJson.encodeToString(ai.m3ecanvas.core.Doc.serializer(), store.doc(mine.id)!!)
        assertEquals("the update must not rewrite a document", before, after)
    }
}
