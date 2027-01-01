package ai.m3ecanvas

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.data.DesignOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The operations an answer may make. Each test is a sentence a person typed, answered by a model,
 * and the state of the project afterwards — the failures here are the ones the card used to hide.
 */
class DesignOpsTest {

    private fun project() = Doc(
        title = "قهوة",
        frames = listOf(
            Frame(id = "home", name = "Home", x = 0, y = 0),
            Frame(id = "menu", name = "Menu", x = 532, y = 0),
        ),
        groups = listOf(
            Group(
                id = "g1", x = 16, y = 88,
                items = listOf(
                    Item(id = "title1", kind = Kind.Text, label = "قهوتنا"),
                    Item(id = "img1", kind = Kind.Image),
                ),
            ),
        ),
    )

    @Test
    fun aColourChangeLandsOnThePartThatWasNamed() {
        val out = DesignOps.apply(
            project(),
            """{"summary":"لون العنوان","ops":[{"op":"update","id":"title1","props":{"textColor":"#4E342E"}}]}""",
        )
        val ok = out as DesignOps.Outcome.Ok
        assertEquals(1, ok.result.updated)
        assertEquals("#4E342E", ok.result.doc.groups[0].items[0].textColor)
        assertEquals("لون العنوان", ok.result.summary)
    }

    @Test
    fun anAddedButtonAppearsInTheScreenThatWasAskedFor() {
        val out = DesignOps.apply(
            project(),
            """{"summary":"زر","ops":[{"op":"add","screenId":"home","parentId":"root","x":16,"y":700,
               "node":{"id":"btn_order","type":"button","props":{"text":"اطلب الآن","radius":16}}}]}""",
        )
        val ok = out as DesignOps.Outcome.Ok
        assertEquals(1, ok.result.added)
        val group = ok.result.doc.groups.last()
        assertEquals(16, group.x)
        assertEquals(700, group.y)
        assertEquals("اطلب الآن", group.items.single().label)
        assertEquals(16, group.items.single().radiusTop)
    }

    @Test
    fun aDeletedImageComesBackWhenTheSameDocumentIsKept() {
        val base = project()
        val out: DesignOps.Outcome = DesignOps.apply(base, """{"ops":[{"op":"delete","id":"img1"}]}""")
        val ok = out as DesignOps.Outcome.Ok
        assertTrue(ok.result.doc.groups[0].items.none { it.id == "img1" })
        /* the document the undo returns to is the one that was there before */
        assertEquals(2, base.groups[0].items.size)
    }

    @Test
    fun aMoveReordersWithoutLosingThePart() {
        val out = DesignOps.apply(
            project(),
            """{"ops":[{"op":"move","id":"img1","parentId":"g1","index":0}]}""",
        )
        val moved = out as DesignOps.Outcome.Ok
        assertEquals(1, moved.result.moved)
        assertEquals(listOf("img1", "title1"), moved.result.doc.groups[0].items.map { it.id })
    }

    @Test
    fun oneBadOperationLeavesTheWholeProjectUntouched() {
        val out = DesignOps.apply(
            project(),
            """{"ops":[
                {"op":"update","id":"title1","props":{"textColor":"#000000"}},
                {"op":"delete","id":"does_not_exist"}
            ]}""",
        )
        assertTrue(out is DesignOps.Outcome.Bad)
        assertTrue((out as DesignOps.Outcome.Bad).message.contains("does_not_exist"))
    }

    @Test
    fun anUnknownPropertyIsRefusedRatherThanIgnored() {
        val out = DesignOps.apply(project(), """{"ops":[{"op":"update","id":"title1","props":{"shadow":"big"}}]}""")
        assertTrue(out is DesignOps.Outcome.Bad)
    }

    @Test
    fun anUnknownKindIsRefused() {
        val out = DesignOps.apply(
            project(),
            """{"ops":[{"op":"add","parentId":"g1","node":{"id":"x","type":"hologram"}}]}""",
        )
        assertTrue(out is DesignOps.Outcome.Bad)
    }

    @Test
    fun deletingEveryScreenIsRefused() {
        val out = DesignOps.apply(
            project(),
            """{"ops":[{"op":"delete","id":"home"},{"op":"delete","id":"menu"}]}""",
        )
        assertTrue(out is DesignOps.Outcome.Bad)
    }

    @Test
    fun anEmptyListIsAnAnswerNotAnError() {
        val out = DesignOps.apply(project(), """{"summary":"لا شيء","ops":[]}""")
        assertTrue(out is DesignOps.Outcome.Answer)
    }

    @Test
    fun aQuestionComesBackAsProse() {
        val out = DesignOps.apply(project(), "هذه شاشة رئيسية فيها عنوان وصورة، والزر ينقل إلى القائمة.")
        assertTrue(out is DesignOps.Outcome.Answer)
    }

    @Test
    fun proseThatMeantToCarryJsonIsStillRetried() {
        /* a truncated object is a mistake, not an answer: it must be refused so the model tries again */
        val out = DesignOps.apply(project(), """{"ops":[{"op":"update","id":"title1"""")
        assertTrue(out is DesignOps.Outcome.Bad)
    }

    @Test
    fun proseAroundTheJsonIsTolerated() {
        val out = DesignOps.apply(
            project(),
            "تمام، هذا التعديل:\n```json\n{\"ops\":[{\"op\":\"update\",\"id\":\"title1\",\"props\":{\"text\":\"قهوة الصباح\"}}]}\n```\nبالتوفيق",
        )
        val ok = out as DesignOps.Outcome.Ok
        assertEquals("قهوة الصباح", ok.result.doc.groups[0].items[0].label)
    }

    @Test
    fun aBareArrayOfOperationsIsAccepted() {
        val out = DesignOps.apply(project(), """[{"op":"update","id":"title1","props":{"text":"مرحباً"}}]""")
        assertTrue(out is DesignOps.Outcome.Ok)
    }

    @Test
    fun theWholeDocumentPathRefusesScreensWithNoParts() {
        /* the exact shape that used to be applied: frames, no groups */
        val half = """{"title":"قهوة","frames":[{"id":"home","name":"Home","x":0,"y":0}],"groups":[]}"""
        assertNull(ai.m3ecanvas.data.AiClient().parseDoc(half))
    }

    @Test
    fun theWholeDocumentPathAcceptsARealDesign() {
        val full = """{"title":"قهوة","frames":[{"id":"home","name":"Home","x":0,"y":0}],
            "groups":[{"id":"g1","x":16,"y":88,"items":[{"id":"t","kind":"text","label":"قهوة"}]}]}"""
        val doc = ai.m3ecanvas.data.AiClient().parseDoc(full)
        assertEquals(1, doc?.frames?.size)
        assertEquals("قهوة", doc?.groups?.first()?.items?.first()?.label)
    }
}
