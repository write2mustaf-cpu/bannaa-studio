package ai.m3ecanvas

import android.app.Application
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.data.Store
import ai.m3ecanvas.data.blankDoc
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Nothing a person made may be lost: every save leaves the version before it, a document that stops
 * decoding comes back from one of them, and a library written by an older build is stamped, not reset.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoreRecoveryTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val backups get() = File(app.filesDir, "backups").listFiles()?.toList() ?: emptyList()

    private fun backupsOf(id: String) = backups.filter { it.name.startsWith("$id-") }.sortedByDescending { it.name }

    @Test
    fun aSaveKeepsTheVersionBeforeIt() {
        val store = Store(app)
        val meta = store.create(blankDoc(), "First")
        store.save(meta, blankDoc().copy(title = "First", brief = "second version"))

        val kept = backupsOf(meta.id)
        assertEquals(1, kept.size)
        val previous = DocJson.decodeFromString(Doc.serializer(), kept.first().readText())
        assertEquals("the file before the save must survive", "First", previous.title)
        assertEquals("", previous.brief)
    }

    @Test
    fun aDocumentThatNoLongerDecodesComesBackFromItsBackup() {
        val store = Store(app)
        val meta = store.create(blankDoc(), "Keep me")
        store.save(meta, blankDoc().copy(title = "Keep me", brief = "second"))
        File(app.filesDir, "projects/${meta.id}.json").writeText("{ this is not a document")

        val restored = store.doc(meta.id)

        assertNotNull("the backup must stand in for the broken file", restored)
        assertEquals("Keep me", restored!!.title)
        assertEquals(meta.id, store.lastRecovery)
    }

    @Test
    fun aLibraryFromAnOlderBuildIsStampedAndKept() {
        val store = Store(app)
        val meta = store.create(blankDoc(), "Old")
        val indexFile = File(app.filesDir, "projects/index.json")
        indexFile.writeText("""{"projects":[{"id":"${meta.id}","title":"Old"}]}""")

        val index = store.index()

        assertEquals(Store.SCHEMA, index.version)
        assertEquals("the project list must not be emptied by the upgrade", 1, index.projects.size)
        assertTrue("the old file is kept", backups.any { it.name.startsWith("index-") })
        assertTrue("the file is rewritten with its version", indexFile.readText().contains("\"version\""))
    }

    @Test
    fun deletingAProjectLeavesACopyBehind() {
        val store = Store(app)
        val meta = store.create(blankDoc(), "Mistake")
        store.remove(meta.id)

        assertTrue(store.metas().none { it.id == meta.id })
        assertTrue("a delete must be recoverable", backupsOf(meta.id).isNotEmpty())
        assertEquals("Mistake", DocJson.decodeFromString(Doc.serializer(), backupsOf(meta.id).first().readText()).title)
    }

    @Test
    fun oldBackupsArePruned() {
        val store = Store(app)
        val meta = store.create(blankDoc(), "Chatty")
        val dir = File(app.filesDir, "backups").apply { mkdirs() }
        repeat(8) { i ->
            File(dir, "${meta.id}-${1_000_000 + i}.json").writeText(DocJson.encodeToString(Doc.serializer(), blankDoc()))
        }
        store.remove(meta.id)
        assertEquals(Store.BACKUPS_KEPT, backupsOf(meta.id).size)
    }
}
