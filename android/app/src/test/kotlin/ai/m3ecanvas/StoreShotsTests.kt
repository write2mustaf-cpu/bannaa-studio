package ai.m3ecanvas

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** phone-sized store shots, 9:16 (1236 x 2196 px at xxhdpi) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h732dp-xxhdpi")
class StoreShotsPhoneTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun pantry(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        return m
    }

    private fun library(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.openProjectFrom("Reading list", PantryFixture.design(Lang.En).copy(paletteKey = "coral"))
        m.openProjectFrom("Trips", PantryFixture.design(Lang.En).copy(paletteKey = "teal"))
        m.go(Route.Projects)
        return m
    }

    @Test
    fun projects() {
        assumeTrue(StoreShots.enabled)
        compose.setContent { M3EApp(library()) }
        StoreShots.capture(compose, "1-projects")
    }

    @Test
    fun designer() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        StoreShots.capture(compose, "2-designer")
    }

    @Test
    fun partsSheet() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        compose.waitForIdle()
        StoreShots.clickFirst(compose.onAllNodesWithContentDescription(m.strings.parts).fetchSemanticsNodes())
        StoreShots.capture(compose, "3-parts")
    }

    @Test
    fun inspector() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        compose.waitForIdle()
        m.selectFirstPartOfKind(Kind.TopAppBar)
        StoreShots.capture(compose, "4-inspector")
    }

    @Test
    fun previewHome() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Preview)
        StoreShots.capture(compose, "5-preview-home")
    }

    @Test
    fun previewCooking() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Preview)
        compose.waitForIdle()
        compose.onAllNodesWithText("New recipe")[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Start cooking")[0].performClick()
        StoreShots.capture(compose, "6-preview-cooking")
    }

    @Test
    fun build() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Build)
        StoreShots.capture(compose, "7-build")
    }

    @Test
    fun settings() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Settings)
        StoreShots.capture(compose, "8-settings")
    }

    @Test
    fun settingsAtNight() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        m.updateSettings { it.copy(darkMode = "dark", themePaletteKey = "teal") }
        compose.setContent { M3EApp(m) }
        m.go(Route.Settings)
        StoreShots.capture(compose, "8b-settings-night")
    }

    @Test
    fun welcome() {
        assumeTrue(StoreShots.enabled)
        val m = AppModel(ApplicationProvider.getApplicationContext())
        compose.setContent { M3EApp(m) }
        m.go(Route.Welcome)
        StoreShots.capture(compose, "9-welcome")
    }

    @Test
    fun assistant() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.AiChat)
        StoreShots.capture(compose, "10-assistant")
    }

    @Test
    fun codeEditor() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.openCode()
        StoreShots.capture(compose, "11-code")
    }
}

/** the three-column tablet layout, also 9:16 so the set stays uniform */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w840dp-h1494dp-xxhdpi")
class StoreShotsTabletTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun pantry(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        return m
    }

    @Test
    fun designerWide() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        StoreShots.capture(compose, "t1-designer-wide")
    }

    @Test
    fun themeWide() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        compose.waitForIdle()
        StoreShots.clickFirst(compose.onAllNodesWithContentDescription(m.strings.theme).fetchSemanticsNodes())
        StoreShots.capture(compose, "t2-theme-wide")
    }

    @Test
    fun inspectorTriggerWide() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        compose.waitForIdle()
        m.selectFirstPartOfKind(Kind.Button)
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.properties)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.trigger)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.eventUnset)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.eventLink)[0].performClick()
        compose.waitForIdle()
        StoreShots.capture(compose, "t3-inspector-trigger")
    }

    @Test
    fun inspectorAlignWide() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        compose.waitForIdle()
        m.selectFirstPartOfKind(Kind.Button)
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.properties)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(m.strings.alignSection)[0].performScrollTo()
        compose.waitForIdle()
        StoreShots.capture(compose, "t4-inspector-align")
    }
}

/** the same screens at night, so the dark palette is reviewed too */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-night-xhdpi")
class StoreShotsDarkTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun pantry(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        m.updateTheme { it.copy(dark = true) }
        return m
    }

    @Test
    fun designerAtNight() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Designer)
        StoreShots.capture(compose, "d1-designer")
    }

    @Test
    fun projectsAtNight() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Projects)
        StoreShots.capture(compose, "d2-projects")
    }
}

/** the narrowest phone the app supports, where every row has the least room */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
class StoreShotsNarrowTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun pantry(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        return m
    }

    @Test
    fun projectsAt320() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Projects)
        StoreShots.capture(compose, "n1-projects-320")
    }

    @Test
    fun buildAt320() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Build)
        StoreShots.capture(compose, "n2-build-320")
    }

    @Test
    fun settingsAt320() {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent { M3EApp(m) }
        m.go(Route.Settings)
        StoreShots.capture(compose, "n3-settings-320")
    }
}
