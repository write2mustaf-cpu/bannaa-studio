package ai.m3ecanvas

import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.usedEnglish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Hindi and Japanese ship complete, not partly: every English word the interface says has an entry,
 * the placeholders survive translation, and no language falls back to another language's words.
 */
class TranslationTest {

    @Test
    fun nothingIsLeftInEnglishInHindiOrJapanese() {
        assertEquals("Hindi is missing: ${Strings.missing(Lang.Hi)}", 0, Strings.missing(Lang.Hi).size)
        assertEquals("Japanese is missing: ${Strings.missing(Lang.Ja)}", 0, Strings.missing(Lang.Ja).size)
        assertTrue("the interface says something", usedEnglish.size > 400)
    }

    @Test
    fun thePlaceholdersSurviveTranslation() {
        val placeholders = Regex("""\$\{?[A-Za-z_][A-Za-z0-9_]*\}?""")
        val offenders = mutableListOf<String>()
        usedEnglish.forEach { en ->
            val wanted = placeholders.findAll(en).map { it.value }.toSet()
            listOf(Lang.Hi, Lang.Ja).forEach { lang ->
                val said = Strings(lang).t(en, "", "")
                val got = placeholders.findAll(said).map { it.value }.toSet()
                if (got != wanted) offenders += "$lang: $en -> $said"
            }
        }
        assertTrue("a placeholder changed or vanished:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }

    @Test
    fun theSevenLanguagesReadInTheirOwnScript() {
        assertEquals(7, Lang.entries.size)
        val hi = Strings(Lang.Hi)
        val ja = Strings(Lang.Ja)
        assertEquals("खोजें", hi.search)
        assertEquals("検索", ja.search)
        assertEquals("हटाएँ", hi.delete)
        assertEquals("削除", ja.delete)
        assertEquals("검색", Strings(Lang.Ko).search)
        assertEquals("搜索", Strings(Lang.Zh).search)
        /* a string nobody has translated yet falls back to English, never to Arabic or Russian */
        assertEquals("an untranslated word", hi.t("an untranslated word", "غير مترجم", "не переведено"))
        assertEquals("an untranslated word", ja.t("an untranslated word", "غير مترجم", "не переведено"))
        assertEquals("an untranslated word", Strings(Lang.Ko).t("an untranslated word", "غير مترجم", "не переведено"))
        assertEquals("an untranslated word", Strings(Lang.Zh).t("an untranslated word", "غير مترجم", "не переведено"))
    }

    @Test
    fun neitherLanguageIsRightToLeft() {
        assertFalse(Lang.Hi.rtl)
        assertFalse(Lang.Ja.rtl)
        assertTrue(Lang.Ar.rtl)
        assertEquals(Lang.Hi, Lang.of("hi"))
        assertEquals(Lang.Ja, Lang.of("ja"))
        assertEquals("an unknown code is English", Lang.En, Lang.of("xx"))
    }

    @Test
    fun aScreenInHindiOrJapaneseSaysRealWords() {
        val hi = Strings(Lang.Hi)
        val ja = Strings(Lang.Ja)
        /* the words a designer meets first, in both languages, and not one of them English */
        listOf(
            hi.projects to ja.projects,
            hi.layers to ja.layers,
            hi.properties to ja.properties,
            hi.buildApk to ja.buildApk,
        ).forEach { (h, j) ->
            assertTrue("Hindi kept an English word: $h", h.any { it.code in 0x0900..0x097F })
            assertTrue("Japanese kept an English word: $j", j.any { it.code in 0x3040..0x30FF || it.code in 0x4E00..0x9FFF })
        }
    }
}
