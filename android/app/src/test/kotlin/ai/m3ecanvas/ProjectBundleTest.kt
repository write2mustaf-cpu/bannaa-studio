package ai.m3ecanvas

import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.EventKind
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.ShapeAxis
import ai.m3ecanvas.data.ProjectBundle
import ai.m3ecanvas.data.ProjectBundleCodec
import ai.m3ecanvas.data.Store
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A project that leaves the device has to come back the same project — same screens, same parts,
 * same events, same files — through any of the three doors it can leave by.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class ProjectBundleTest {

    private val store = Store(ApplicationProvider.getApplicationContext())

    private fun design(): Doc {
        val pantry = PantryFixture.design(Lang.En)
        val extra = Item(
            id = "extra-button",
            kind = Kind.Button,
            label = "Order",
            size = 380,
            action = Action(kind = EventKind.Dialog, title = "Order", text = "Sent"),
            longAction = Action(kind = EventKind.Call, phone = "555"),
        )
        return pantry.copy(
            title = "Pantry",
            groups = pantry.groups + Group("g-extra", 16, 700, ShapeAxis.Y, listOf(extra)),
            frames = pantry.frames + Frame(id = "extra-frame", name = "Extra", x = 1500, y = 0),
        )
    }

    private fun bundleWithFiles(): ProjectBundle {
        val created = store.create(design(), "Pantry")
        store.workspace(created.id).writeAll(
            mapOf(
                "app/src/main/java/Main.kt" to "fun main() {}\n".toByteArray(),
                "design.json" to "{\"kept\":true}".toByteArray(),
            ),
        )
        return store.bundleOf(created.id)!!
    }

    @Test
    fun aZipCarriesTheDocumentAndEveryFile() {
        val bundle = bundleWithFiles()
        val bytes = ProjectBundleCodec.zipBytes(bundle, manifest = false)
        val back = ProjectBundleCodec.readZip(bytes)
        assertNotNull(back)
        assertEquals(DocJson.encodeToString(Doc.serializer(), bundle.doc), DocJson.encodeToString(Doc.serializer(), back!!.doc))
        assertEquals(bundle.files.keys, back.files.keys)
        assertEquals("fun main() {}\n", back.files["app/src/main/java/Main.kt"]?.decodeToString())
    }

    @Test
    fun aPackageCarriesAManifestAndIsToldApartFromAPlainZip() {
        val bundle = bundleWithFiles()
        val packageBytes = ProjectBundleCodec.zipBytes(bundle, manifest = true)
        val plain = ProjectBundleCodec.zipBytes(bundle, manifest = false)

        val opened = ProjectBundleCodec.readAny(packageBytes, "Pantry.bnaa")
        assertNotNull("a package must open", opened)
        assertEquals(bundle.doc.title, opened!!.doc.title)

        assertNull(
            "a plain zip is not a package, and must not be read as one",
            ProjectBundleCodec.readZip(plain, requireManifest = true),
        )
        assertNotNull("the same plain zip still reads as a project", ProjectBundleCodec.readZip(plain))
    }

    @Test
    fun codeRoundTripsTheDocumentAndTheTextFiles() {
        val bundle = bundleWithFiles()
        val code = ProjectBundleCodec.code(bundle)
        assertTrue("the code is fenced so it survives a chat window", code.startsWith("```bnaa"))
        val back = ProjectBundleCodec.readCode(code)
        assertNotNull(back)
        assertEquals(
            DocJson.encodeToString(Doc.serializer(), bundle.doc),
            DocJson.encodeToString(Doc.serializer(), back!!.doc),
        )
        assertEquals("fun main() {}\n", back.files["app/src/main/java/Main.kt"]?.decodeToString())
    }

    @Test
    fun codeSurvivesQuotesNewlinesAndArabicText() {
        val doc = design().copy(title = "مطبخ \"البيت\"\nسطر ثانٍ")
        val bundle = ProjectBundle(doc, mapOf("notes.txt" to "سطر\n\"مقتبس\"\t".toByteArray()), doc.title)
        val back = ProjectBundleCodec.readCode(ProjectBundleCodec.code(bundle))
        assertNotNull(back)
        assertEquals(doc.title, back!!.doc.title)
        assertEquals("سطر\n\"مقتبس\"\t", back.files["notes.txt"]?.decodeToString())
    }

    @Test
    fun importingPutsTheProjectBackExactly() {
        val bundle = bundleWithFiles()
        val imported = store.importBundle(ProjectBundleCodec.readAny(ProjectBundleCodec.zipBytes(bundle, true), "Pantry.bnaa")!!)
        val read = store.doc(imported.id)!!
        assertEquals(
            "the screens, the parts and their events must be identical",
            DocJson.encodeToString(Doc.serializer(), bundle.doc),
            DocJson.encodeToString(Doc.serializer(), read),
        )
        assertEquals(
            "the files must come back too",
            bundle.files.keys,
            store.workspace(imported.id).readAll().keys,
        )
        assertTrue("the imported project is in the library", store.metas().any { it.id == imported.id })
    }

    @Test
    fun aFileThatIsNotAProjectIsRefusedAndNothingIsCreated() {
        val before = store.metas().size
        assertNull(ProjectBundleCodec.readAny("not a project at all".toByteArray(), "notes.txt"))
        assertNull(ProjectBundleCodec.readAny(byteArrayOf(0, 1, 2, 3), "broken.bnaa"))
        assertEquals("nothing may be created from a bad file", before, store.metas().size)
    }

    @Test
    fun importingTheSamePackageTwiceGivesTwoProjects() {
        val bundle = bundleWithFiles()
        val before = store.metas().count { it.title == bundle.title }
        val a = store.importBundle(bundle)
        val b = store.importBundle(bundle)
        assertTrue("each import is its own project", a.id != b.id)
        assertEquals("two copies, and nothing merged", before + 2, store.metas().count { it.title == bundle.title })
    }
}
