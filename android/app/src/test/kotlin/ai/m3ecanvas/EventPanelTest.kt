package ai.m3ecanvas

import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.ui.App as M3EApp
import ai.m3ecanvas.ui.AppModel
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The properties panel enters a value one way and only one way: pick the kind from a menu, then type
 * the one thing it needs. No row of ready buttons, and the nine alignment cells are one slider.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h900dp-xhdpi")
class EventPanelTest {

    @get:Rule
    val compose = createComposeRule()

    private fun open(onTrigger: Boolean): AppModel {
        val model = AppModel(ApplicationProvider.getApplicationContext())
        model.finishWelcome()
        model.openProjectFrom("Events", PantryFixture.design(Lang.En))
        model.addPart(Kind.Button)
        compose.setContent { M3EApp(model) }
        compose.waitForIdle()
        compose.onAllNodesWithText(model.strings.properties)[0].performClick()
        compose.waitForIdle()
        if (onTrigger) {
            compose.onAllNodesWithText(model.strings.trigger)[0].performClick()
            compose.waitForIdle()
        }
        return model
    }

    private fun part(model: AppModel): Item {
        val id = model.selectedPartId!!
        return model.doc!!.groups.flatMap { it.items }.first { it.id == id }
    }

    private fun action(model: AppModel): Action? = part(model).action

    /** the panel's menu is opened by touching the field that shows the current choice */
    private fun chooseKind(model: AppModel, label: String) {
        compose.onAllNodesWithText(model.strings.eventUnset)[0].performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(label)[0].performClick()
        compose.waitForIdle()
    }

    @Test
    fun theKindsAreOneMenuAndNotARowOfButtons() {
        val model = open(onTrigger = true)

        listOf(
            model.strings.eventNavigate, model.strings.eventBack, model.strings.eventLink,
            model.strings.eventMessage, model.strings.eventDialog, model.strings.eventCall,
            model.strings.eventShare, model.strings.eventPickImage, model.strings.eventSend,
        ).forEach { label ->
            assertTrue(
                "$label must not stand on the panel as its own button",
                compose.onAllNodesWithText(label).fetchSemanticsNodes().isEmpty(),
            )
        }

        compose.onAllNodesWithText(model.strings.eventUnset)[0].performClick()
        compose.waitForIdle()
        assertTrue(
            "the menu holds every kind",
            compose.onAllNodesWithText(model.strings.eventCall).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun choosingALinkLeavesExactlyOneFieldAndTypingFillsIt() {
        val model = open(onTrigger = true)
        chooseKind(model, model.strings.eventLink)

        assertEquals("one field, no more", 1, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        assertTrue(
            "the field says what to type",
            compose.onAllNodesWithText(model.strings.eventUrl).fetchSemanticsNodes().isNotEmpty(),
        )

        compose.onAllNodes(hasSetTextAction())[0].performTextInput("https://example.com")
        compose.waitForIdle()
        assertEquals("https://example.com", action(model)?.url)
    }

    @Test
    fun aScreenIsTypedByNameAndAnUnknownNameIsSaidSo() {
        val model = open(onTrigger = true)
        chooseKind(model, model.strings.eventNavigate)

        val recipe = model.doc!!.frames.first { it.name.equals("Recipe", ignoreCase = true) }
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(recipe.name)
        compose.waitForIdle()
        assertEquals(recipe.id, action(model)?.to)

        compose.onAllNodes(hasSetTextAction())[0].performTextInput("no such screen")
        compose.waitForIdle()
        assertEquals("an unknown name leaves the event unfinished", "", action(model)?.to)
        assertTrue(
            "the panel says the screen does not exist",
            compose.onAllNodesWithText(model.strings.eventNoScreen).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun aCallCarriesTheTypedNumber() {
        val model = open(onTrigger = true)
        chooseKind(model, model.strings.eventCall)

        compose.onAllNodes(hasSetTextAction())[0].performTextInput("0555123456")
        compose.waitForIdle()
        assertEquals("0555123456", action(model)?.phone)
    }

    @Test
    fun theEventIsClearedFromTheSameMenu() {
        val model = open(onTrigger = true)
        chooseKind(model, model.strings.eventBack)

        compose.onAllNodesWithText(model.strings.eventBack)[0].performClick()
        compose.waitForIdle()
        /* the row that clears it lives in the menu that just opened, not in the other editor */
        compose.onAllNodes(hasText(model.strings.eventUnset) and hasAnyAncestor(isPopup()))[0].performClick()
        compose.waitForIdle()
        assertNull(action(model))
    }

    @Test
    fun theLongPressHasTheSameOneMenuShape() {
        val model = open(onTrigger = true)

        assertEquals(
            "two editors, two menus, no button rows",
            2,
            compose.onAllNodesWithText(model.strings.eventUnset).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun theAlignmentIsOneSliderAndNotNineCells() {
        val model = open(onTrigger = false)
        assertEquals(
            "one slider on the panel",
            1,
            compose.onAllNodes(hasTestTag("align-slider")).fetchSemanticsNodes().size,
        )
        assertEquals(
            "one control, not a grid",
            1,
            compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress) and hasAnyAncestor(hasTestTag("align-slider")))
                .fetchSemanticsNodes().size,
        )

        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress) and hasAnyAncestor(hasTestTag("align-slider")))[0]
            .performSemanticsAction(SemanticsActions.SetProgress) { it(8f) }
        compose.waitForIdle()
        assertEquals("bottomEnd", part(model).contentAlign)
    }

    /* the same panel, on the narrowest phone and in landscape */
    @RunWith(RobolectricTestRunner::class)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    class Narrow {
        @get:Rule
        val compose = createComposeRule()

        @Test
        fun oneMenuAndOneFieldFitTheSmallestPhone() {
            val model = AppModel(ApplicationProvider.getApplicationContext())
            model.finishWelcome()
            model.openProjectFrom("Narrow", PantryFixture.design(Lang.En))
            model.addPart(Kind.Button)
            compose.setContent { M3EApp(model) }
            compose.waitForIdle()
            compose.onAllNodesWithText(model.strings.trigger)[0].performClick()
            compose.waitForIdle()
            compose.onAllNodesWithText(model.strings.eventUnset)[0].performScrollTo().performClick()
            compose.waitForIdle()
            compose.onAllNodesWithText(model.strings.eventCall)[0].performClick()
            compose.waitForIdle()
            assertEquals(1, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
            compose.onAllNodes(hasSetTextAction())[0].performTextInput("0555")
            compose.waitForIdle()
            val id = model.selectedPartId!!
            val item = model.doc!!.groups.flatMap { it.items }.first { it.id == id }
            assertEquals("0555", item.action?.phone)
        }
    }

    @RunWith(RobolectricTestRunner::class)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [34], qualifiers = "w892dp-h412dp-xhdpi")
    class Landscape {
        @get:Rule
        val compose = createComposeRule()

        @Test
        fun thePanelKeepsOneMenuAndOneSliderWhenItIsShortAndWide() {
            val model = AppModel(ApplicationProvider.getApplicationContext())
            model.finishWelcome()
            model.openProjectFrom("Landscape", PantryFixture.design(Lang.En))
            model.addPart(Kind.Button)
            compose.setContent { M3EApp(model) }
            compose.waitForIdle()
            /* a 412dp-tall window scrolls the rail, so the last tiles are reached before they are touched */
            compose.onAllNodesWithText(model.strings.properties)[0].performScrollTo().performClick()
            compose.waitForIdle()
            compose.onAllNodesWithText(model.strings.trigger)[0].performClick()
            compose.waitForIdle()
            compose.onAllNodesWithText(model.strings.eventUnset)[0].performScrollTo().performClick()
            compose.waitForIdle()
            compose.onAllNodesWithText(model.strings.eventMessage)[0].performClick()
            compose.waitForIdle()
            assertEquals(1, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        }
    }
}
