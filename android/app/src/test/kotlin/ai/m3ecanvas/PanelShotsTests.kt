package ai.m3ecanvas

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.screens.AiPanel
import ai.m3ecanvas.ui.screens.Inspector
import ai.m3ecanvas.ui.screens.LayersPanel
import ai.m3ecanvas.ui.screens.PartsPanel
import ai.m3ecanvas.ui.screens.ThemePanel
import ai.m3ecanvas.ui.theme.M3ETheme
import ai.m3ecanvas.ui.theme.Radii
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The panels are drawn in the designer's bottom sheet, which lives in its own window and so never
 * appears in a window capture. These shots compose the panel bodies straight into the page, at the
 * sheet's own size, so the review can see them.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h732dp-xxhdpi")
class PanelShotsTests {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun pantry(): AppModel {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("Pantry", PantryFixture.design(Lang.En))
        return m
    }

    private fun shot(name: String, content: @androidx.compose.runtime.Composable (AppModel) -> Unit) {
        assumeTrue(StoreShots.enabled)
        val m = pantry()
        compose.setContent {
            M3ETheme(palette = m.paletteFor(m.doc!!), documentTheme = m.doc!!.themeOrDefault, appLang = m.lang, dark = false, dynamicColor = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Surface(
                        shape = Radii.sheet,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().height(640.dp).padding(8.dp),
                    ) {
                        Box(Modifier.fillMaxSize().padding(8.dp)) { content(m) }
                    }
                }
            }
        }
        StoreShots.capture(compose, name)
    }

    @Test
    fun parts() = shot("p1-parts") { PartsPanel(it, Modifier) }

    @Test
    fun layers() = shot("p2-layers") { LayersPanel(it, Modifier) }

    @Test
    fun themeColors() = shot("p3-theme") { ThemePanel(it, Modifier) }

    @Test
    fun inspector() = shot("p4-inspector") { model ->
        model.selectedPartId = model.doc?.groups?.firstOrNull()?.items?.firstOrNull()?.id
        Inspector(model)
    }

    @Test
    fun assistant() = shot("p5-assistant") { AiPanel(it, embedded = true) }
}
