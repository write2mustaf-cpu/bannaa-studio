package ai.m3ecanvas

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.PHONE_H
import ai.m3ecanvas.core.PHONE_MARGIN
import ai.m3ecanvas.core.PHONE_W
import ai.m3ecanvas.core.Rect
import ai.m3ecanvas.core.buildPrompt
import ai.m3ecanvas.core.frameRect
import ai.m3ecanvas.core.frameSizeOf
import ai.m3ecanvas.core.groupBounds
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.core.stringsOf
import ai.m3ecanvas.core.tidyFrame
import ai.m3ecanvas.core.uid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PantryTest {

    private val doc = PantryFixture.design(Lang.En)
    private val s = stringsOf(Lang.En)

    @Test
    fun threeScreensInOrder() {
        assertEquals(3, doc.frames.size)
        assertEquals(listOf("Home", "Recipe", "Cooking"), doc.frames.map { it.name })
        assertEquals("purple", doc.paletteKey)
    }

    @Test
    fun theHomeScreenHasEveryPieceTheBriefNames() {
        val widths = estimatedWidths(doc.groups, true)
        val home = doc.frames.first()
        val items = doc.groups
            .filter { groupBounds(it, widths).let { b -> b.l < frameRect(home).r && b.r > frameRect(home).l } }
            .flatMap { it.items }
        val labels = items.map { it.label }
        assertTrue(labels.contains("What's for dinner"))
        assertTrue(items.any { it.kind == Kind.SearchBar })
        assertTrue(items.count { it.kind == Kind.Chip } >= 4)
        assertTrue(labels.contains("Today's picks"))
        assertTrue(labels.contains("Recently viewed"))
        assertTrue(items.any { it.kind == Kind.ExtendedFab && it.label == "New recipe" })
        assertTrue(items.any { it.kind == Kind.BottomNav })
    }

    @Test
    fun theRecipeScreenHasTabsAndAStartAction() {
        val recipe = doc.frames[1]
        val items = doc.groups.flatMap { it.items }
        val tabs = items.first { it.kind == Kind.Tabs }
        assertEquals(listOf("Ingredients", "Steps", "Notes"), tabs.tabs.map { it.label })
        val start = items.first { it.kind == Kind.Button && it.label == "Start cooking" }
        assertEquals(doc.frames[2].id, start.action?.to)
    }

    @Test
    fun theCookingScreenHasWavyProgressATimerAndTwoButtons() {
        val items = doc.groups.flatMap { it.items }
        val progress = items.first { it.kind == Kind.LinearProgress }
        assertTrue(progress.wavy)
        assertEquals(40, progress.value)
        assertTrue(items.any { it.kind == Kind.Text && it.label == "04:32" })
        assertTrue(items.any { it.icon == "pause" })
        assertTrue(items.any { it.icon == "refresh" })
        assertTrue(items.any { it.kind == Kind.Button && it.label == "Next step" })
        assertTrue(items.any { it.kind == Kind.Button && it.label == "Back" })
    }

    @Test
    fun everyActionPointsAtARealScreenOrBack() {
        val ids = doc.frames.map { it.id }.toSet()
        val actions = doc.groups.flatMap { g -> g.items.flatMap { i -> listOfNotNull(i.action) + i.actions.values } }
        assertTrue(actions.isNotEmpty())
        actions.forEach { a ->
            assertTrue("bad target ${a.to}", a.to == "back" || a.to == "link" || ids.contains(a.to))
        }
    }

    @Test
    fun everyScreenFitsInsidePhoneFrames() {
        val widths = estimatedWidths(doc.groups, true)
        doc.frames.forEach { f ->
            assertEquals(PHONE_W to PHONE_H, frameSizeOf(f))
            val fr = frameRect(f)
            doc.groups.filter { g -> groupBounds(g, widths).let { b -> b.l >= fr.l - 1 && b.r <= fr.r + 1 } }.forEach { g ->
                val b = groupBounds(g, widths)
                assertTrue("${g.items.first().label} sits above the top", b.t >= fr.t - 1)
                assertTrue("${g.items.first().label} hangs below the screen", b.b <= fr.b + 1)
            }
        }
    }

    @Test
    fun theDesignRoundTripsThroughJson() {
        val json = DocJson.encodeToString(Doc.serializer(), doc)
        val back = DocJson.decodeFromString(Doc.serializer(), json)
        assertEquals(doc.frames.size, back.frames.size)
        assertEquals(doc.groups.size, back.groups.size)
        assertEquals(doc.groups.flatMap { it.items }.size, back.groups.flatMap { it.items }.size)
        assertTrue(json.contains("\"kind\": \"topAppBar\""))
    }

    @Test
    fun unknownKeysAreTolerated() {
        val json = """{"frames":[{"id":"a","name":"Home","x":0,"y":0,"newField":3}],"groups":[],"whatever":true}"""
        val back = DocJson.decodeFromString(Doc.serializer(), json)
        assertEquals(1, back.frames.size)
    }

    @Test
    fun thePromptCarriesTheDesign() {
        val prompt = buildPrompt(doc, s, Lang.En)
        assertTrue(prompt.contains("Material 3 Expressive"))
        assertTrue(prompt.contains("412×892"))
        assertTrue(prompt.contains("What's for dinner"))
        assertTrue(prompt.contains("Home"))
        assertTrue(prompt.contains("Ingredients"))
        assertTrue(prompt.contains("primary #6750A4"))
        assertTrue(prompt.contains("## Colours"))
        assertTrue(prompt.contains("Start cooking"))
    }

    @Test
    fun theArabicPromptIsInArabic() {
        val ar = buildPrompt(PantryFixture.design(Lang.Ar), stringsOf(Lang.Ar), Lang.Ar)
        assertTrue(ar.contains("## الألوان"))
        assertTrue(ar.contains("الرئيسية"))
    }

    @Test
    fun tidyingStacksThePartsInsideTheScreen() {
        val s = stringsOf(Lang.En)
        val frame = ai.m3ecanvas.core.Frame("f", "Home", 0, 0)
        val a = Group(uid(), 40, 30, items = listOf(Item(uid(), Kind.TopAppBar, label = "Title", size = PHONE_W)))
        val b = Group(uid(), 300, 700, items = listOf(Item(uid(), Kind.Text, label = "Headline", size = 22)))
        val c = Group(uid(), 900, 1200, items = listOf(Item(uid(), Kind.Button, label = "Go")))
        val doc = Doc(frames = listOf(frame), groups = listOf(a, b, c))
        val widths = estimatedWidths(doc.groups)
        val tidied = tidyFrame(doc.groups, frame, doc.frames, widths)
        assertNotNull(tidied)
        val fr = frameRect(frame)
        tidied!!.forEach { g ->
            val bounds = groupBounds(g, widths)
            assertTrue("x inside", bounds.l >= fr.l)
            assertTrue("right inside", bounds.r <= fr.r)
            assertTrue("top inside", bounds.t >= fr.t)
            assertTrue("bottom inside", bounds.b <= fr.b)
        }
        /* the top bar keeps the top edge */
        val bar = tidied.first { it.items.first().kind == Kind.TopAppBar }
        assertEquals(fr.t, groupBounds(bar, widths).t)
        /* the rest flows below it, and keeps the side it was on */
        val text = tidied.first { it.items.first().kind == Kind.Text }
        val tb = groupBounds(text, widths)
        assertTrue(
            "text should sit on one of the margins",
            tb.l == fr.l + PHONE_MARGIN || tb.r == fr.r - PHONE_MARGIN,
        )
        assertTrue(tb.t > groupBounds(bar, widths).b)
    }

    @Test
    fun snapPullsAPartToAMarginLine() {
        val moving = Rect(PHONE_MARGIN + 3, 100, 200, 140)
        val frame = Rect(0, 0, PHONE_W, PHONE_H)
        val (dx, dy) = ai.m3ecanvas.core.snapDelta(moving, listOf(frame))
        assertTrue(dx != 0 || dy == 0)
    }

    @Test
    fun guidesShowForAnAlignedEdge() {
        val moving = Rect(20, 100, 200, 140)
        val other = Rect(22, 300, 200, 340)
        val guides = ai.m3ecanvas.core.guidesFor(moving, listOf(other))
        assertTrue(guides.any { it.vertical })
    }
}
