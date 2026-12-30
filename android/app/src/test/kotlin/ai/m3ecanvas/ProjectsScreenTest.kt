package ai.m3ecanvas

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The library shows projects: a search and one way into the assistant. Moving files in and out and
 * deleting a project are decisions that live in the settings or behind a question, never one tap away.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class ProjectsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun modelWithProject(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.go(Route.Projects)
        return m
    }

    private fun count(desc: String) = compose.onAllNodesWithContentDescription(desc).fetchSemanticsNodes().size

    @Test
    fun theTopBarHoldsTheLogoSearchAndOneAssistant() {
        val m = modelWithProject()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        assertTrue("creating a project is the floating button's job", count(m.strings.newProject) == 0)
        assertTrue("the assistant is the one door in the top bar", count(m.strings.ai) > 0)
    }

    @Test
    fun deletingAProjectAsksFirst() {
        val m = modelWithProject()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onAllNodesWithContentDescription(m.strings.more)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.delete)[0].performClick()
        compose.waitForIdle()

        assertEquals("nothing goes before the question is answered", 1, m.metas.size)
        compose.onNodeWithText(m.strings.deleteProjectTitle).assertExists()

        compose.onAllNodesWithText(m.strings.delete)[0].performClick()
        compose.waitForIdle()
        assertEquals(0, m.metas.size)
    }

    @Test
    fun cancellingTheQuestionKeepsTheProject() {
        val m = modelWithProject()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        compose.onAllNodesWithContentDescription(m.strings.more)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.delete)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.cancel)[0].performClick()
        compose.waitForIdle()

        assertEquals(1, m.metas.size)
    }

    @Test
    fun theNameNeverSitsUnderTheOpenButton() = assertNoOverlap("w412dp-h892dp-xhdpi")

    @Test
    fun theNameNeverSitsUnderTheOpenButtonOnASmallPhone() = assertNoOverlap("w320dp-h640dp-xhdpi")

    @Test
    fun theNameNeverSitsUnderTheOpenButtonOnALargePhone() = assertNoOverlap("w360dp-h800dp-xhdpi")

    private fun assertNoOverlap(qualifiers: String) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        val m = modelWithProject()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        val title = compose.onAllNodesWithText("Pantry")[0].getUnclippedBoundsInRoot()
        val open = compose.onAllNodesWithText(m.strings.openProjectAction)[0].getUnclippedBoundsInRoot()
        val apart = title.bottom <= open.top || title.right <= open.left
        assertTrue("at $qualifiers the name $title sits under the button $open", apart)
    }
}
