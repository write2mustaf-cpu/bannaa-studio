package ai.m3ecanvas

import ai.m3ecanvas.ui.App as M3EApp
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The developer card carries the two flags in one column, and neither is missing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FlagsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun bothFlagsAreOnTheDeveloperCard() {
        val model = AppModel(ApplicationProvider.getApplicationContext())
        model.finishWelcome()
        model.go(Route.Settings)
        compose.setContent { M3EApp(model) }
        compose.waitForIdle()

        assertTrue(
            "the Syrian flag is not on the card",
            compose.onAllNodesWithTag("syria-flag").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            "the Palestinian flag is not under it",
            compose.onAllNodesWithTag("palestine-flag").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun theTwoFlagsStandOnTheirOwnBetweenTheCards() {
        val model = AppModel(ApplicationProvider.getApplicationContext())
        model.finishWelcome()
        model.go(Route.Settings)
        compose.setContent { M3EApp(model) }
        compose.waitForIdle()

        assertTrue(
            "the flags have no row of their own",
            compose.onAllNodesWithTag("flags-row").fetchSemanticsNodes().isNotEmpty(),
        )
        listOf("syria-flag", "palestine-flag", "japan-flag").forEach { tag ->
            assertTrue(
                "the row has no $tag",
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty(),
            )
        }
    }
}
