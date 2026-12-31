package ai.m3ecanvas

import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.core.Templates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The six ready projects. Each has to arrive as a finished document — screens with groups, a palette
 * that exists, and a name in both languages — because the Projects screen offers them instead of an
 * empty canvas.
 */
class TemplatesTest {

    @Test
    fun sixTemplatesAreOffered() {
        assertEquals(6, Templates.all.size)
        assertEquals(
            listOf("readingList", "budget", "trips", "workoutLog", "plantCare", "pantry"),
            Templates.all.map { it.key },
        )
    }

    @Test
    fun everyTemplateCarriesRealScreens() {
        Lang.entries.forEach { lang ->
            Templates.all.forEach { t ->
                val doc = t.doc(lang)
                assertTrue("${t.key} has no screens", doc.frames.size >= 2)
                assertTrue("${t.key} has no parts", doc.groups.isNotEmpty())
                assertEquals("${t.key} keeps its palette", t.paletteKey, doc.paletteKey)
                assertNotNull("${t.key} has no palette ${t.paletteKey}", Palettes.byKey(t.paletteKey))
                assertTrue("${t.key} is unnamed in $lang", t.name(lang).isNotBlank())
            }
        }
    }

    @Test
    fun everyScreenOfEveryTemplateHoldsSomething() {
        Templates.all.forEach { t ->
            val doc = t.doc(Lang.En)
            doc.frames.forEachIndexed { i, frame ->
                val inFrame = doc.groups.count { it.x >= frame.x && it.x < frame.x + ai.m3ecanvas.core.PHONE_W }
                assertTrue("${t.key} screen $i is empty", inFrame > 0)
            }
        }
    }

    @Test
    fun thePantryFlowIsTheThreeScreenWalkThrough() {
        val doc = Templates.pantry(Lang.En)
        assertEquals(3, doc.frames.size)
        assertEquals(listOf("Home", "Recipe", "Cooking"), doc.frames.map { it.name })

        val kinds = doc.groups.flatMap { it.items }.map { it.kind }.toSet()
        listOf(Kind.TopAppBar, Kind.SearchBar, Kind.Chip, Kind.Card, Kind.ListItem, Kind.BottomNav,
            Kind.ExtendedFab, Kind.Tabs, Kind.Image, Kind.LinearProgress).forEach { expected ->
            assertTrue("the Pantry flow has no $expected", expected in kinds)
        }

        /* Home -> Recipe, Recipe -> Cooking, Cooking -> back: the walk-through has to be walkable */
        val targets = doc.groups.flatMap { it.items }
            .flatMap { item -> listOfNotNull(item.action?.to) + item.actions.values.map { it.to } }
            .toSet()
        assertTrue(targets.contains(doc.frames[1].id))
        assertTrue(targets.contains(doc.frames[2].id))
        assertTrue(targets.contains("back"))

        val timer = doc.groups.flatMap { it.items }.filter { it.label == "04:32" }
        assertTrue("the cooking timer is missing", timer.isNotEmpty())
        val controls = doc.groups.flatMap { it.items }.mapNotNull { it.icon }.toSet()
        assertTrue(controls.containsAll(setOf("pause", "refresh")))
    }

    @Test
    fun theArabicTemplatesAreWrittenInArabic() {
        val doc = Templates.pantry(Lang.Ar)
        assertEquals(listOf("الرئيسية", "الوصفة", "الطهي"), doc.frames.map { it.name })
        assertEquals("المطبخ", doc.title)
        assertEquals("المطبخ", Templates.byKey("pantry")!!.name(Lang.Ar))
        assertEquals("Pantry", Templates.byKey("pantry")!!.name(Lang.En))
    }

    @Test
    fun anUnknownKeyIsNotATemplate() {
        assertNull(Templates.byKey("nope"))
        assertNotNull(Templates.byKey("budget"))
    }
}
