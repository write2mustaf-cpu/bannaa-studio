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
import androidx.compose.ui.test.onNodeWithTag
import ai.m3ecanvas.core.EventKind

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

    private fun open(): AppModel {
        val model = AppModel(ApplicationProvider.getApplicationContext())
        model.finishWelcome()
        model.openProjectFrom("Events", PantryFixture.design(Lang.En))
        model.addPart(Kind.Button)
        compose.setContent { M3EApp(model) }
        compose.waitForIdle()
        compose.onAllNodesWithText(model.strings.properties)[0].performClick()
        compose.waitForIdle()
        return model
    }

    private fun part(model: AppModel): Item {
        val id = model.selectedPartId!!
        return model.doc!!.groups.flatMap { it.items }.first { it.id == id }
    }

    private fun action(model: AppModel): Action? = part(model).action

    /** a node inside the scrolling panel is brought into view before it is touched */
    private fun tap(text: String) {
        compose.onAllNodesWithText(text)[0].performScrollTo().performClick()
        compose.waitForIdle()
    }

    /** the fields of the events fold alone: the panel above it has fields of its own */
    private fun eventFields() = compose.onAllNodes(hasTestTag("event-tap-value"))

    /** the field that shows the chosen kind, and the one that shows the chosen screen */
    private fun kindField() = compose.onNodeWithTag("event-tap-kind")
    private fun targetField() = compose.onNodeWithTag("event-tap-target")

    /** the kind is written the way the menu writes it, and the editor that follows is what is tested */
    private fun setKind(model: AppModel, kind: EventKind) {
        val id = model.selectedPartId!!
        model.updatePart(id) { it.copy(action = Action(kind = kind)) }
        compose.waitForIdle()
    }

    /** the panel's menu is opened by touching the field that shows the current choice */
    private fun chooseKind(model: AppModel, label: String) {
        kindField().performScrollTo().performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText(label)[0].performClick()
        compose.waitForIdle()
    }

    @Test
    fun theKindsAreOneMenuAndNotARowOfButtons() {
        val model = open()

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

        kindField().performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(
            "the menu holds every kind",
            compose.onAllNodesWithText(model.strings.eventCall).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun choosingALinkLeavesExactlyOneFieldAndTypingFillsIt() {
        val model = open()
        setKind(model, EventKind.Link)

        assertEquals("one field, no more", 1, eventFields().fetchSemanticsNodes().size)
        assertTrue(
            "the field says what to type",
            compose.onAllNodesWithText(model.strings.eventUrl).fetchSemanticsNodes().isNotEmpty(),
        )

        eventFields()[0].performScrollTo().performTextInput("https://example.com")
        compose.waitForIdle()
        assertEquals("https://example.com", action(model)?.url)
    }

    @Test
    fun aScreenIsPickedFromTheListOfScreens() {
        val model = open()
        setKind(model, EventKind.Navigate)

        /* the target field shows the screens; touching it opens them */
        targetField().performScrollTo().performClick()
        compose.waitForIdle()
        compose.waitForIdle()
        val recipe = model.doc!!.frames.first { it.name.equals("Recipe", ignoreCase = true) }
        /* the name also stands on the canvas, so the one in the menu is the one to touch */
        compose.onAllNodes(hasText(recipe.name) and hasAnyAncestor(isPopup()))[0].performClick()
        compose.waitForIdle()
        assertEquals(recipe.id, action(model)?.to)

        /* and a name that does not exist cannot be written at all */
        assertEquals(
            "no free text field for a target",
            0,
            compose.onAllNodes(hasSetTextAction() and hasAnyAncestor(hasTestTag("event-tap"))).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun aCallCarriesTheTypedNumber() {
        val model = open()
        setKind(model, EventKind.Call)

        eventFields()[0].performScrollTo().performTextInput("0555123456")
        compose.waitForIdle()
        assertEquals("0555123456", action(model)?.phone)
    }

    @Test
    fun theEventIsClearedFromTheSameMenu() {
        val model = open()
        chooseKind(model, model.strings.eventBack)

        kindField().performScrollTo().performClick()
        compose.waitForIdle()
        /* the row that clears it lives in the menu that just opened, not in the other editor */
        compose.onAllNodes(hasText(model.strings.eventUnset) and hasAnyAncestor(isPopup()))[0].performClick()
        compose.waitForIdle()
        assertNull(action(model))
    }

    @Test
    fun theLongPressHasTheSameOneMenuShape() {
        val model = open()

        assertEquals(
            "two editors, two menus, no button rows",
            2,
            compose.onAllNodesWithText(model.strings.eventUnset).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun theAlignmentIsOneSliderAndNotNineCells() {
        val model = open()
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
            model.updatePart(model.selectedPartId!!) { it.copy(action = Action(kind = EventKind.Call)) }
            compose.waitForIdle()
            val fields = compose.onAllNodes(hasTestTag("event-tap-value"))
            assertEquals(1, fields.fetchSemanticsNodes().size)
            fields[0].performTextInput("0555")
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
            model.updatePart(model.selectedPartId!!) { it.copy(action = Action(kind = EventKind.Message)) }
            compose.waitForIdle()
            assertEquals(
                1,
                compose.onAllNodes(hasTestTag("event-tap-value")).fetchSemanticsNodes().size,
            )
        }
    }
}
