package ai.m3ecanvas

import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Strings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.App as M3EApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The interface is written twice, so the two copies have to be compared. The source scan fails when
 * a screen hands a literal English word to one of the text helpers instead of going through Strings,
 * and the value check fails when a new Strings entry is left untranslated.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h732dp-xxhdpi")
class LanguageParityTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val uiSources: List<File> by lazy {
        val root = File("src/main/kotlin/ai/m3ecanvas/ui")
        root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun everyScreenTakesItsWordsFromStrings() {
        val helpers = listOf("SectionTitle", "FieldLabel", "SwitchRow", "Capsule", "NumberSlider", "PrimaryCapsule")
        val pattern = Regex("""\b(${helpers.joinToString("|")})\("([A-Za-z][^"]*)"""")
        val offenders = buildList {
            uiSources.forEach { file ->
                file.readLines().forEachIndexed { i, line ->
                    pattern.findAll(line).forEach { m ->
                        val literal = m.groupValues[2]
                        /* an icon name or a stored key is not text the user reads */
                        if (literal.any { it == ' ' } || literal.first().isUpperCase()) add("${file.name}:${i + 1} ${m.value}")
                    }
                }
            }
        }
        assertTrue("literal English passed to a text helper:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }

    @Test
    fun noStringsEntryIsLeftInEnglish() {
        val same = untranslated(Lang.Ar)
        assertTrue("untranslated: $same", same.isEmpty())
    }

    @Test
    fun noStringsEntryIsLeftInEnglishForRussian() {
        val same = untranslated(Lang.Ru)
        assertTrue("untranslated: $same", same.isEmpty())
    }

    @Test
    fun noStringsEntryIsLeftInEnglishForKorean() {
        val same = untranslated(Lang.Ko)
        assertTrue("untranslated: $same", same.isEmpty())
    }

    @Test
    fun noStringsEntryIsLeftInEnglishForChinese() {
        val same = untranslated(Lang.Zh)
        assertTrue("untranslated: $same", same.isEmpty())
    }

    @Test
    fun koreanAndChineseHaveEveryKeyTheInterfaceUses() {
        assertTrue("Korean is missing: ${Strings.missing(Lang.Ko)}", Strings.missing(Lang.Ko).isEmpty())
        assertTrue("Chinese is missing: ${Strings.missing(Lang.Zh)}", Strings.missing(Lang.Zh).isEmpty())
    }

    /** every word that reads the same in English and in [lang], which must be a brand or a key */
    private fun untranslated(lang: Lang): List<String> {
        val en = Strings(Lang.En)
        val other = Strings(lang)
        return Strings::class.java.declaredMethods
            .filter { it.parameterCount == 0 && it.returnType == String::class.java }
            .mapNotNull { m ->
                m.isAccessible = true
                val a = m.invoke(en) as String
                val b = m.invoke(other) as String
                /* brand names, language endonyms and format abbreviations read the same on purpose */
                val allowed = setOf(
                    "getAppName", "getGithub", "getOpenai", "getClaude", "getGemini", "getDeepseek",
                    "getArabic", "getEnglish", "getKindApk", "getKindBundle", "getAi",
                    /* protocol names and auth schemes read the same in every language */
                    "getAuthBearer", "getTransportHttp", "getMcpTitle", "getContactUpdates",
                    "getServerUrl", "getContactFacebook", "getContactShamCash",
                    "getAuthOauth", "getOauthClientId", "getOauthClientSecret",
                )
                if (a == b && m.name !in allowed) "${m.name} = $a" else null
            }
    }

    @Test
    fun theSettingsScreenShowsTheInstalledVersion() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val model = AppModel(context)
        model.finishWelcome()
        model.go(Route.Settings)
        compose.setContent { M3EApp(model) }
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        val shown = compose.onAllNodesWithText("${model.strings.appName} $version").fetchSemanticsNodes().size
        assertEquals("settings footer should name version $version", 1, shown)
    }
}
