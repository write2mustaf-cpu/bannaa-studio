package ai.m3ecanvas

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.KIND_ORDER
import ai.m3ecanvas.core.PALETTE_HIDDEN
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.data.DesignOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The three parts added to the palette. Each one has to survive the trip a real project makes:
 * saved as JSON, read back, offered in the palette, and understood by the assistant.
 */
class NewPartsTest {

    private fun docWith(kind: Kind) = Doc(
        title = "أجزاء",
        frames = listOf(Frame(id = "f", name = "Home", x = 0, y = 0)),
        groups = listOf(
            Group(id = "g", x = 16, y = 88, items = listOf(Item(id = "i", kind = kind, label = "نص"))),
        ),
    )

    @Test
    fun theThreePartsAreOfferedInThePalette() {
        listOf(Kind.Rating, Kind.Quantity, Kind.Skeleton).forEach { kind ->
            assertTrue("$kind is missing from the palette", kind in KIND_ORDER)
            assertTrue("$kind is hidden", kind !in PALETTE_HIDDEN)
            assertTrue("$kind has no spec noun", spec(kind).noun.isNotBlank())
        }
    }

    @Test
    fun everyNewPartIsWrittenAndReadBackUnchanged() {
        listOf(Kind.Rating, Kind.Quantity, Kind.Skeleton).forEach { kind ->
            val before = docWith(kind)
            val json = DocJson.encodeToString(Doc.serializer(), before)
            val after = DocJson.decodeFromString(Doc.serializer(), json)
            assertEquals("$kind did not survive the round trip", before, after)
        }
    }

    @Test
    fun anOlderProjectStillReadsWithoutTheNewParts() {
        val old = """
            {"title":"قديم","frames":[{"id":"f","name":"Home","x":0,"y":0}],
             "groups":[{"id":"g","x":16,"y":88,"items":[{"id":"t","kind":"text","label":"قهوة"}]}]}
        """.trimIndent()
        val doc = DocJson.decodeFromString(Doc.serializer(), old)
        assertEquals(1, doc.frames.size)
        assertEquals(Kind.Text, doc.groups.first().items.first().kind)
    }

    @Test
    fun theAssistantCanAddThemByTheirSpecName() {
        listOf("rating", "quantity", "skeleton").forEach { name ->
            assertNotNull("the model cannot name $name", Kind.fromKey(name))
        }
        val out = DesignOps.apply(
            docWith(Kind.Text),
            """{"ops":[{"op":"add","parentId":"g","node":{"id":"stars","type":"rating","props":{"value":5}}}]}""",
        )
        val ok = out as DesignOps.Outcome.Ok
        assertEquals(Kind.Rating, ok.result.doc.groups.first().items.last().kind)
        assertEquals(5, ok.result.doc.groups.first().items.last().value)
    }
}
