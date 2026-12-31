package ai.m3ecanvas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.LibraryManager
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The manager as a person uses it: rows, a page behind each row, and a setting that sticks. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class LibrariesScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Libraries)
        return m
    }

    @Test
    fun theManagerListsSevenRowsEachWithItsState() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        LibraryManager.ALL.forEach { entry ->
            compose.onAllNodesWithText(entry.name).fetchSemanticsNodes().isNotEmpty()
            assertTrue("${entry.name} has a row", compose.onAllNodesWithText(entry.name).fetchSemanticsNodes().isNotEmpty())
        }
        assertTrue("every row says its state", compose.onAllNodesWithText("معطّل").fetchSemanticsNodes().size >= 7)
    }

    @Test
    fun aRowOpensItsOwnPage() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onNodeWithText("AdMob").performClick()
        compose.waitForIdle()

        assertTrue("the route is the library page", m.route == Route.Library)
        assertTrue("the page knows which library", m.libraryOpen == "admob")
        compose.onAllNodesWithText("معرّف تطبيق AdMob").fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun turningALibraryOnWritesTheSettingAndTheCoordinateAtOnce() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        m.setLibraryEnabled("maps", true)
        compose.waitForIdle()

        assertTrue("the setting is on", m.libraryEnabled("maps"))
        assertTrue(
            "the coordinate is in the build",
            m.doc!!.libraries.contains("com.google.android.gms:play-services-maps:19.0.0"),
        )
        assertTrue("the state shows immediately", compose.onAllNodesWithText("مفعّل").fetchSemanticsNodes().isNotEmpty())

        m.setLibraryEnabled("maps", false)
        compose.waitForIdle()
        assertTrue("turning it off removes the coordinate", m.doc!!.libraries.isEmpty())
    }

    @Test
    fun anEnabledMapsLibraryPutsAMapPartInTheEditor() {
        val m = model()
        m.setLibraryEnabled("maps", true)
        val parts = m.libraryParts()
        assertTrue("a map part is offered", parts.any { it.second.second == ai.m3ecanvas.core.Kind.Map })
        assertTrue("it is credited to the maps page", parts.first().first.id == "maps")
    }

    @Test
    fun anEmptyRequiredFieldIsSaidInArabicOnTheRow() {
        val m = model()
        m.setLibraryEnabled("admob", true)
        val missing = m.libraryMissing("admob")
        assertTrue("the missing id is named", missing.any { it.contains("معرّف تطبيق AdMob") })
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        assertTrue(
            "and it is visible without opening the page",
            compose.onAllNodesWithText("معرّف تطبيق AdMob مطلوب").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun theSettingIsStillThereAfterTheProjectIsSavedAndReadAgain() {
        val m = model()
        m.setLibraryEnabled("maps", true)
        m.setLibraryField("maps", "apiKey", "AIza" + "z".repeat(35))
        m.flushWrites()

        val reopened = AppModel(ApplicationProvider.getApplicationContext())
        reopened.finishWelcome()
        reopened.refresh()
        val pantry = reopened.metas.first { it.title == "Pantry" }
        reopened.open(pantry.id)

        assertTrue("the library is still on", reopened.libraryEnabled("maps"))
        assertTrue("and the key is still there", reopened.libConfig("maps").value("apiKey").endsWith("zzzz"))
        assertTrue("and the coordinate is still in the build", reopened.doc!!.libraries.isNotEmpty())
    }

    @Test
    fun theBuildScreenNoLongerCarriesTheLibrarySwitches() {
        val m = model()
        m.go(Route.Build)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        assertTrue(
            "no switch section left on the build screen",
            compose.onAllNodesWithText("Libraries").fetchSemanticsNodes().isEmpty(),
        )
    }
}
