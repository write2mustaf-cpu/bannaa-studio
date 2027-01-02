package ai.m3ecanvas

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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

/**
 * The two flags stand on their own between the cards: 72×48dp each, twelve dp apart, and they touch
 * no card at all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class SettingsFlagTest {

    @get:Rule
    val compose = createComposeRule()

    private fun openSettings(language: String = "en"): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.setLanguage(language)
        m.go(Route.Settings)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        return m
    }

    @Test
    fun theFlagIsDrawnAtSeventyTwoByFortyEight() {
        openSettings()

        val flag = compose.onNodeWithTag("syria-flag")
        flag.performScrollTo()
        val box = flag.getUnclippedBoundsInRoot()
        assertEquals("72dp wide", 72f, box.width.value, 0.6f)
        assertEquals("48dp tall", 48f, box.height.value, 0.6f)
    }

    @Test
    fun theFlagsSitOutsideEveryCard() {
        val m = openSettings()

        val row = compose.onNodeWithTag("flags-row").also { it.performScrollTo() }.getUnclippedBoundsInRoot()
        val syria = compose.onNodeWithTag("syria-flag").getUnclippedBoundsInRoot()
        val palestine = compose.onNodeWithTag("palestine-flag").getUnclippedBoundsInRoot()

        assertTrue("the Syrian flag is not inside the row", syria.top.value >= row.top.value - 0.5f)
        assertTrue("the Palestinian flag is not inside the row", palestine.top.value >= row.top.value - 0.5f)
        assertEquals("the two flags differ in width", syria.width.value, palestine.width.value, 0.6f)
        assertEquals("the two flags differ in height", syria.height.value, palestine.height.value, 0.6f)
        assertTrue(
            "the gap between the flags is not twelve dp: " + (palestine.left.value - syria.right.value),
            kotlin.math.abs((palestine.left.value - syria.right.value) - 12f) < 0.8f,
        )
        /* the developer title is below the row, not inside it */
        val title = compose.onAllNodesWithText(m.strings.developerTitle)[0].getUnclippedBoundsInRoot()
        assertTrue("the flags overlap the developer title", row.bottom.value <= title.top.value + 0.5f)
    }

    @Test
    fun inArabicTheFlagsKeepTheirOrderAndTheRowStays() {
        val m = openSettings("ar")

        val row = compose.onNodeWithTag("flags-row").also { it.performScrollTo() }.getUnclippedBoundsInRoot()
        val syria = compose.onNodeWithTag("syria-flag").getUnclippedBoundsInRoot()
        val palestine = compose.onNodeWithTag("palestine-flag").getUnclippedBoundsInRoot()
        assertTrue("the row vanished in Arabic", row.height.value > 0f)
        assertTrue(
            "the Japanese flag is missing in Arabic",
            compose.onAllNodesWithTag("japan-flag").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue("the flags are not side by side", kotlin.math.abs(syria.top.value - palestine.top.value) < 0.8f)
        assertEquals(Lang.Ar, m.lang)
    }
}
