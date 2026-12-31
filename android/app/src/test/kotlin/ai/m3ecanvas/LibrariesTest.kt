package ai.m3ecanvas

import ai.m3ecanvas.build.DesignSourceGen
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Libraries
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A library switch has to change the project that is exported, or it is a lie with a toggle. */
class LibrariesTest {

    private fun exported(doc: Doc): File {
        val dir = File(System.getProperty("java.io.tmpdir"), "m3e-libs-" + System.nanoTime())
        dir.mkdirs()
        return DesignSourceGen.generate(dir, doc, "release")
    }

    @Test
    fun aCoordinateExportsItsOwnDependencyLine() {
        val root = exported(
            PantryFixture.design(Lang.En).copy(libraries = listOf("io.coil-kt.coil3:coil-compose:3.0.4")),
        )
        val gradle = File(root, "app/build.gradle.kts").readText()
        assertTrue("the coordinate becomes an implementation line",
            gradle.contains("implementation(\"io.coil-kt.coil3:coil-compose:3.0.4\")"))
    }

    @Test
    fun everyLibraryInTheCatalogueSaysWhatItAdds() {
        assertTrue("five legacy rows", Libraries.LEGACY.size == 5)
        Libraries.LEGACY.forEach { spec ->
            assertTrue("${spec.id} has a name", spec.name.isNotBlank())
            assertTrue("${spec.id} explains itself", spec.adds.length > 20)
            assertTrue("${spec.id} brings code", spec.dependencies.isNotEmpty())
        }
    }

    @Test
    fun firebaseBringsItsPluginDependencyAndTheInternetPermission() {
        val root = exported(PantryFixture.design(Lang.En).copy(libraries = listOf(Libraries.FIREBASE)))

        val gradle = File(root, "app/build.gradle.kts").readText()
        assertTrue("the plugin", gradle.contains("com.google.gms.google-services"))
        assertTrue("the analytics dependency", gradle.contains("firebase-analytics"))

        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertTrue("INTERNET", manifest.contains("android.permission.INTERNET"))

        val design = File(root, "DESIGN.md").readText()
        assertTrue("it asks for the json file", design.contains("google-services.json"))
    }

    @Test
    fun twoLibrariesThatBothWantTheInternetGetOnePermission() {
        val root = exported(
            PantryFixture.design(Lang.En).copy(libraries = listOf(Libraries.FIREBASE, Libraries.MAPS)),
        )
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertEquals(
            "INTERNET appears once",
            1,
            Regex("android.permission.INTERNET").findAll(manifest).count(),
        )
        assertTrue("the map key is named", manifest.contains("YOUR_KEY_HERE"))
    }

    @Test
    fun aDesignWithNoLibrariesExportsTheSameProjectItAlwaysDid() {
        val root = exported(PantryFixture.design(Lang.En))
        val gradle = File(root, "app/build.gradle.kts").readText()
        assertTrue("no stray blank dependency", !gradle.contains("firebase"))
        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertTrue("no permissions appear from nowhere", !manifest.contains("uses-permission"))
    }

    @Test
    fun theLibraryListSurvivesBeingWrittenAndRead() {
        val doc = PantryFixture.design(Lang.En).copy(libraries = listOf(Libraries.SUPABASE, "not-a-library"))
        val back = DocJson.decodeFromString(Doc.serializer(), DocJson.encodeToString(Doc.serializer(), doc))
        assertEquals(listOf(Libraries.SUPABASE, "not-a-library"), back.libraries)
        assertEquals("unknown ids are dropped, known ones kept", listOf(Libraries.SUPABASE), Libraries.chosen(back.libraries).map { it.id })
    }

    @Test
    fun theBuildLogSaysWhichLibraryThePhoneCannotCarry() {
        val firebase = Libraries.of(Libraries.FIREBASE)!!
        val supabase = Libraries.of(Libraries.SUPABASE)!!
        assertTrue(Libraries.inAppNote(firebase).contains("does not include the SDK"))
        assertTrue(Libraries.inAppNote(supabase).contains("included in the APK"))
    }
}
