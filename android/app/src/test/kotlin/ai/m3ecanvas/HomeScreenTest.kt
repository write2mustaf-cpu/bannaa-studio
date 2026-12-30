package ai.m3ecanvas

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
import org.robolectric.annotation.GraphicsMode

/** The home screen: one tap on a card opens it, and creating a project offers the three doors. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class HomeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Projects)
        return m
    }

    @Test
    fun theCardItselfOpensTheProject() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onAllNodesWithTag("project-card")[0].performClick()
        compose.waitForIdle()

        assertEquals(Route.Designer, m.route)
        assertEquals("Pantry", m.doc?.title)
    }

    @Test
    fun creatingAProjectOffersABlankProjectAnImportAndAnExport() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onNodeWithTag("create-project").performClick()
        compose.waitForIdle()

        listOf("create-blank", "create-import", "create-export").forEach { tag ->
            assertTrue("the create menu offers $tag", compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty())
        }
        assertTrue(
            "no ready-made design is offered any more",
            compose.onAllNodesWithTag("template-pantry").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun aBlankProjectStartsWithOneEmptyScreenAndNoParts() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onNodeWithTag("create-project").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("create-blank").performClick()
        compose.waitForIdle()

        assertEquals(Route.Designer, m.route)
        assertEquals("the person starts from nothing, not from a design", 1, m.doc?.frames?.size)
        assertEquals(0, m.doc?.groups?.size)
    }
}
