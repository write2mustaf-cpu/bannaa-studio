package ai.m3ecanvas

import ai.m3ecanvas.core.LibraryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The library section is a promise per entry: an id, a name, a coordinate that resolves, and a line
 *  saying what will not happen. These tests keep that promise from rotting. */
class LibCatalogTest {

    private val all = LibraryManager.ALL

    @Test
    fun theSevenCoreLibrariesAreStillThere() {
        listOf(
            LibraryManager.APPCOMPAT, LibraryManager.M3, LibraryManager.FIREBASE,
            LibraryManager.SUPABASE, LibraryManager.ADMOB, LibraryManager.UNITY, LibraryManager.MAPS,
        ).forEach { id ->
            assertTrue("$id disappeared from the catalogue", all.any { it.id == id })
        }
    }

    @Test
    fun idsAreUniqueAndEveryEntryCanBeShown() {
        val ids = all.map { it.id }
        assertEquals("duplicate ids: $ids", ids.size, ids.toSet().size)
        all.forEach { entry ->
            assertTrue("${entry.id} has no name", entry.name.isNotBlank())
            assertTrue("${entry.id} has no description", entry.description.isNotBlank())
            assertTrue("${entry.id} has no icon", entry.icon.isNotBlank())
        }
    }

    @Test
    fun everyCoordinateLooksLikeMaven() {
        val shape = Regex("^[a-z0-9_.-]+:[a-z0-9_.-]+:[0-9][A-Za-z0-9_.-]*$")
        all.filter { it.coordinate != null }.forEach { entry ->
            assertTrue(
                "${entry.id} has a coordinate a resolver would reject: ${entry.coordinate}",
                shape.matches(entry.coordinate!!),
            )
        }
    }

    @Test
    fun noEntryIsSilentAboutWhatItWillNotDo() {
        all.forEach { entry ->
            val saysWhatHappens = entry.merges.isNotEmpty()
            val saysWhatDoesNot = !entry.notMerged.isNullOrBlank()
            assertTrue("${entry.id} promises nothing and admits nothing", saysWhatHappens || saysWhatDoesNot)
        }
        /* the six added for storage, images, network, navigation and billing all admit a limit */
        listOf(LibraryManager.ROOM, LibraryManager.COIL, LibraryManager.RETROFIT, LibraryManager.NAV)
            .forEach { id ->
                val entry = all.first { it.id == id }
                assertTrue("$id hides its limit", !entry.notMerged.isNullOrBlank())
            }
    }

    @Test
    fun theSignInPageOffersEveryProviderAndSaysWhatWillNotWork() {
        val auth = all.first { it.id == LibraryManager.AUTH }
        val keys = auth.fields.map { it.key }
        listOf("google", "apple", "facebook", "github", "email", "phone", "anonymous", "magic", "biometric", "remember")
            .forEach { assertTrue("the sign-in page does not offer $it", keys.contains(it)) }
        assertTrue("the sign-in page has no client id field", keys.contains("webClientId"))
        assertTrue("the sign-in page hides that no real login runs here", !auth.notMerged.isNullOrBlank())
        assertTrue(
            "the page must say the providers need registering: " + auth.notMerged,
            auth.notMerged!!.contains("مزوّد"),
        )
    }

    @Test
    fun fieldsCarryLabelsAndChoicesHaveValues() {
        all.flatMap { it.fields }.forEach { field ->
            assertTrue("a field has no key", field.key.isNotBlank())
            assertTrue("${field.key} has no label", field.label.isNotBlank())
            if (field.choices.isNotEmpty()) {
                assertTrue("${field.key} has an empty default", field.choices.first().first.isNotBlank())
            }
        }
    }
}
