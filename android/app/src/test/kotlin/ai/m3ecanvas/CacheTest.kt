package ai.m3ecanvas

import ai.m3ecanvas.data.blankDoc
import ai.m3ecanvas.data.Store
import ai.m3ecanvas.ui.AppModel
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The library and its documents are read from disk. These checks hold the two caches to their
 * contract: the same file is parsed once, and any write is seen at once.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CacheTest {

    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test
    fun theLibraryFileIsParsedOnceWhileItDoesNotChange() {
        val store = Store(app)
        store.create(blankDoc(), "One")

        val first = store.index()
        val second = store.index()

        assertSame("an unchanged file must not be read twice", first, second)
    }

    @Test
    fun aWriteIsVisibleOnTheVeryNextRead() {
        val store = Store(app)
        store.create(blankDoc(), "One")
        val before = store.index().projects.size

        store.create(blankDoc(), "Two")

        assertEquals("the new project must appear at once", before + 1, store.index().projects.size)
    }

    @Test
    fun aDocumentIsParsedOncePerRevision() {
        val model = AppModel(app)
        model.createNew()
        val meta = model.metas.first()

        val first = model.docFor(meta.id, meta.updatedAt)
        val second = model.docFor(meta.id, meta.updatedAt)

        assertNotNull(first)
        assertSame("the same revision must come from memory", first, second)

        val afterWrite = model.docFor(meta.id, meta.updatedAt + 1)
        assertNotSame("a newer revision must be read again", first, afterWrite)
    }
}
