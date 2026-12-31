package ai.m3ecanvas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.data.RepoLibrary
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

/** The shelf as a person uses it: search, a card per artifact, and buttons that change the project. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class LibrariesScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val coil = RepoLibrary(
        group = "io.coil-kt.coil3", artifact = "coil-compose", version = "3.0.4", latest = "3.0.4",
        source = RepoLibrary.Source.Central, category = "images", sizeBytes = 512_000,
    )

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Libraries)
        return m
    }

    @Test
    fun theShelfShowsASearchAndTheCategories() {
        val m = model()
        m.libraryResults = listOf(coil)
        compose.setContent { M3EApp(m) }

        compose.onNodeWithText("Search Google Maven and Maven Central").assertIsDisplayed()
        compose.onNodeWithText("coil-compose").assertIsDisplayed()
        compose.onNodeWithText("io.coil-kt.coil3").assertIsDisplayed()
        // version and size are on the card, not hidden behind a menu
        compose.onAllNodesWithText("3.0.4", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun addWritesTheCoordinateIntoTheProject() {
        val m = model()
        m.libraryResults = listOf(coil)
        compose.setContent { M3EApp(m) }

        compose.onNodeWithText("Add").performClick()
        compose.waitForIdle()
        assertTrue(
            "the coordinate is in the design",
            m.doc!!.libraries.contains("io.coil-kt.coil3:coil-compose:3.0.4"),
        )
    }

    @Test
    fun theExampleButtonShowsRealCode() {
        val m = model()
        m.libraryResults = listOf(coil)
        compose.setContent { M3EApp(m) }

        compose.onNodeWithText("Example").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("AsyncImage", substring = true).fetchSemanticsNodes().isNotEmpty()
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
