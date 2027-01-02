package ai.m3ecanvas

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every door leads to the room it names. A card that says "code editor" must open the editor, not
 * bounce to the library, and an empty library must not be a wall in front of it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class NavigationTest {

    @get:Rule
    val compose = createComposeRule()

    private fun welcomeModel(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        /* the first launch shows the welcome; nothing else exists yet */
        assertTrue(m.metas.isEmpty())
        return m
    }

    @Test
    fun theCodeEditorOpensFromTheWelcomeWithoutAnyProject() {
        val m = welcomeModel()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onAllNodesWithText(m.strings.codeEditor)[0].performClick()
        compose.waitForIdle()

        /* the editor is entered through the choice of what is being built */
        assertEquals(Route.ProjectKind, m.route)
        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-open-editor"))
        compose.onAllNodesWithTag("kind-open-editor")[0].performClick()
        compose.waitForIdle()
        assertEquals(Route.Code, m.route)
        assertNotNull("the editor needs a project, so one is made", m.doc)
        assertEquals(1, m.metas.size)
    }

    @Test
    fun theDesignerDoorOpensTheDesigner() {
        val m = welcomeModel()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onAllNodesWithText(m.strings.visualDesigner)[0].performClick()
        compose.waitForIdle()

        assertEquals(Route.Designer, m.route)
        assertNotNull(m.doc)
    }

    @Test
    fun theDesignerOverflowOpensTheEditorOnAPhone() {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onNodeWithTag("designer-more").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.codeEditor)[0].performClick()
        compose.waitForIdle()

        assertEquals(Route.ProjectKind, m.route)
        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-open-editor"))
        compose.onAllNodesWithTag("kind-open-editor")[0].performClick()
        compose.waitForIdle()
        assertEquals(Route.Code, m.route)
    }

    @Test
    fun theRailCodeTileOpensTheEditorForTheOpenProject() {
        /* the rail only exists on a widened window: a phone uses the overflow menu above */
        RuntimeEnvironment.setQualifiers("w900dp-h1000dp-xhdpi")
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onAllNodesWithContentDescription(m.strings.codeEditor)[0].performClick()
        compose.waitForIdle()

        assertEquals(Route.ProjectKind, m.route)
        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-open-editor"))
        compose.onAllNodesWithTag("kind-open-editor")[0].performClick()
        compose.waitForIdle()
        assertEquals(Route.Code, m.route)
        assertEquals("Pantry", m.doc!!.title)
    }

    @Test
    fun theProjectMenuOpensTheEditor() {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Projects)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onAllNodesWithContentDescription(m.strings.more)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.codeEditor)[0].performClick()
        compose.waitForIdle()

        assertEquals(Route.Code, m.route)
        assertEquals("Pantry", m.doc!!.title)
    }
}
