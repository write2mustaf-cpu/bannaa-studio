package ai.m3ecanvas

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.buildPrompt
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Russian is the third interface language: it comes after Arabic in the list, it reads left to
 * right, and the choice outlives the process.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class RussianLanguageTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun russianFollowsArabicAndReadsLeftToRight() {
        /* the seven shipped languages, in the order the picker shows them */
        assertEquals(listOf(Lang.En, Lang.Ar, Lang.Ru, Lang.Hi, Lang.Ja, Lang.Ko, Lang.Zh), Lang.entries)
        assertEquals("Русский", Lang.Ru.label)
        assertEquals("ru", Lang.Ru.code)
        assertFalse(Lang.Ru.rtl)
        assertEquals(Lang.Ru, Lang.of("ru"))
    }

    @Test
    fun everyWordIsRussian() {
        val ru = Strings(Lang.Ru)
        assertEquals("Настройки", ru.settings)
        assertEquals("Проекты", ru.projects)
        assertEquals("Выход", ru.exit)
        assertEquals("Компоненты", ru.parts)
        assertEquals("Удалить этот проект?", ru.deleteProjectTitle)
        assertEquals("Сборка не удалась", ru.buildFailed)
        assertEquals("Серверы MCP", ru.mcpTitle)
        assertEquals("Редактор кода", ru.codeEditor)
    }

    @Test
    fun thePromptIsWrittenInRussian() {
        val prompt = buildPrompt(PantryFixture.design(Lang.En), Strings(Lang.Ru), Lang.Ru)
        assertTrue(prompt.contains("## Цвета"))
        assertTrue(prompt.contains("Material 3 Expressive"))
        assertTrue(prompt.contains("Экраны ("))
        assertTrue(prompt.contains("412×892"))
        assertTrue(prompt.contains("What's for dinner"))
    }

    @Test
    fun choosingRussianSwitchesTheWholeInterfaceAndIsRemembered() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val m = AppModel(context)
        m.finishWelcome()
        m.go(Route.Settings)
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()

        m.setLanguage("ru")
        compose.waitForIdle()

        assertFalse("Russian reads left to right", m.lang.rtl)
        compose.onAllNodesWithText("Настройки")[0].assertExists()

        /* left to right: the way back leads the row at the left edge */
        val back = compose.onAllNodesWithContentDescription("Назад")[0].getUnclippedBoundsInRoot()
        assertTrue("the back arrow sits at the left edge, not the right: $back", back.left.value < 30f)

        val again = AppModel(context)
        assertEquals("the choice survives a restart", Lang.Ru, again.lang)
        assertEquals("Настройки", again.strings.settings)
    }
}
