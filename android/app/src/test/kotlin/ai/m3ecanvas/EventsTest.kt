package ai.m3ecanvas

import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.EventHost
import ai.m3ecanvas.core.EventKind
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Transition
import ai.m3ecanvas.core.asKind
import ai.m3ecanvas.core.isIncomplete
import ai.m3ecanvas.core.play
import ai.m3ecanvas.core.tabAction
import ai.m3ecanvas.core.uid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The event vocabulary is the contract between the inspector, the preview and a built app. If any of
 * these break, a button in a design stops meaning what the person who drew it said it means.
 */
class EventsTest {

    private class Recorder : EventHost {
        val calls = mutableListOf<String>()
        override fun navigate(frameId: String, transition: Transition) { calls += "navigate:$frameId:${transition.name}" }
        override fun back() { calls += "back" }
        override fun openLink(url: String) { calls += "link:$url" }
        override fun showMessage(text: String) { calls += "message:$text" }
        override fun showDialog(title: String, text: String) { calls += "dialog:$title:$text" }
        override fun call(phone: String) { calls += "call:$phone" }
        override fun share(text: String) { calls += "share:$text" }
        override fun pickImage() { calls += "pick" }
        override fun send(text: String) { calls += "send:$text" }
    }

    @Test
    fun everyKindReachesItsOwnDoorOnTheHost() {
        val cases = listOf(
            Action(kind = EventKind.Navigate, to = "f1", transition = Transition.Fade) to "navigate:f1:Fade",
            Action(kind = EventKind.Back) to "back",
            Action(kind = EventKind.Link, url = "https://example.com") to "link:https://example.com",
            Action(kind = EventKind.Message, message = "Saved") to "message:Saved",
            Action(kind = EventKind.Dialog, title = "Delete?", text = "This cannot be undone") to "dialog:Delete?:This cannot be undone",
            Action(kind = EventKind.Call, phone = "112") to "call:112",
            Action(kind = EventKind.Share, text = "look") to "share:look",
            Action(kind = EventKind.PickImage) to "pick",
            Action(kind = EventKind.Send, text = "hello") to "send:hello",
        )
        cases.forEach { (action, expected) ->
            val host = Recorder()
            action.play(host)
            assertEquals("${action.kind} must reach its handler", listOf(expected), host.calls)
        }
    }

    @Test
    fun anEventThatLacksItsValueIsCalledOutInsteadOfFiring() {
        assertTrue(Action(kind = EventKind.Link).isIncomplete())
        assertTrue(Action(kind = EventKind.Message, message = "  ").isIncomplete())
        assertTrue(Action(kind = EventKind.Call).isIncomplete())
        assertTrue(Action(kind = EventKind.Dialog, text = "").isIncomplete())
        assertTrue(Action(kind = EventKind.Navigate).isIncomplete())
        assertFalse(Action(kind = EventKind.Link, url = "https://a.b").isIncomplete())
        assertFalse(Action(kind = EventKind.Back).isIncomplete())
        assertFalse(Action(kind = EventKind.PickImage).isIncomplete())
    }

    @Test
    fun switchingTheKindDropsThePayloadThatNoLongerApplies() {
        val link = Action(kind = EventKind.Link, url = "https://a.b", message = "stale", phone = "999")
        val message = link.asKind(EventKind.Message)
        assertNull(message.url)
        assertNull(message.phone)
        assertEquals(EventKind.Message, message.kind)

        val call = message.copy(message = "hi").asKind(EventKind.Call)
        assertNull(call.message)
        assertEquals(EventKind.Call, call.kind)

        val backToPage = call.asKind(EventKind.Navigate).copy(to = "f2")
        assertNull(backToPage.phone)
        assertEquals("f2", backToPage.to)
    }

    @Test
    fun aDesignKeepsItsEventsThroughJson() {
        val doc = PantryFixture.design(ai.m3ecanvas.core.Lang.En)
        val item = Item(
            id = uid(),
            kind = Kind.Button,
            label = "Order",
            action = Action(kind = EventKind.Dialog, title = "Order", text = "Sent to the kitchen"),
            longAction = Action(kind = EventKind.Call, phone = "555"),
            actions = mapOf("tab:1" to Action(kind = EventKind.Message, message = "tab")),
        )
        val withItem = doc.copy(groups = doc.groups.mapIndexed { i, g -> if (i == 0) g.copy(items = g.items + item) else g })
        val json = DocJson.encodeToString(Doc.serializer(), withItem)
        val back = DocJson.decodeFromString(Doc.serializer(), json)
        val read = back.groups.flatMap { it.items }.first { it.id == item.id }
        assertEquals(EventKind.Dialog, read.action?.kind)
        assertEquals("Sent to the kitchen", read.action?.text)
        assertEquals(EventKind.Call, read.longAction?.kind)
        assertEquals("555", read.longAction?.phone)
        assertEquals("tab", read.tabAction(1)?.message)
    }

    @Test
    fun aDesignWrittenBeforeEventsStillReadsAsPlainNavigation() {
        val old = """{"to":"f1","transition":"fade"}"""
        val action = DocJson.decodeFromString(Action.serializer(), old)
        assertEquals(EventKind.Navigate, action.kind)
        assertEquals("f1", action.to)
        assertEquals(Transition.Fade, action.transition)
    }
}
