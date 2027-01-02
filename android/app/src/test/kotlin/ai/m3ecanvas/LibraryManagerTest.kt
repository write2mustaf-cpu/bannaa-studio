package ai.m3ecanvas

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.GoogleServices
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.LibConfig
import ai.m3ecanvas.core.LibRule
import ai.m3ecanvas.core.LibRules
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.LibraryManager
import ai.m3ecanvas.ui.AppModel
import androidx.test.core.app.ApplicationProvider
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** every rule here is a sentence the page shows, so the words are part of the contract */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h892dp-xhdpi")
class LibraryManagerTest {

    @Test
    fun everyPageHasArabicNameDescriptionAndIcon() {
        assertTrue("the catalogue shrank: " + LibraryManager.ALL.size, LibraryManager.ALL.size >= 13)
        LibraryManager.ALL.forEach {
            assertTrue(it.name.isNotBlank())
            assertTrue(it.description.isNotBlank())
            assertTrue(it.icon.isNotBlank())
        }
        val ids = LibraryManager.ALL.map { it.id }
        listOf("appcompat", "m3", "firebase", "supabase", "admob", "unity", "maps")
            .forEach { assertTrue("$it is missing", ids.contains(it)) }
    }

    @Test
    fun everyLibraryThatAddsCodeCarriesACoordinateAndTheTwoThatShapeADesignDoNot() {
        val withCoordinate = LibraryManager.ALL.filter { it.coordinate != null }.map { it.id }
        assertTrue("appcompat must not claim a coordinate", !withCoordinate.contains("appcompat"))
        assertTrue("m3 must not claim a coordinate", !withCoordinate.contains("m3"))
        listOf("firebase", "supabase", "admob", "unity", "maps", "room", "coil", "retrofit", "nav")
            .forEach { assertTrue("$it lost its coordinate", withCoordinate.contains(it)) }
        LibraryManager.ALL.filter { it.coordinate != null }.forEach {
            assertTrue(it.coordinate!!.split(":").size == 3)
        }
    }

    @Test
    fun anAdMobAppIdIsARealOneOrAnArabicSentence() {
        assertNull(LibRules.check(LibRule.AdMobAppId, "ca-app-pub-3940256099942544~3347511713"))
        assertEquals(
            "معرّف تطبيق AdMob يبدو هكذا: ca-app-pub-0000000000000000~0000000000",
            LibRules.check(LibRule.AdMobAppId, "pub-123"),
        )
    }

    @Test
    fun aServiceRoleKeyIsRefusedByItsName() {
        val answer = LibRules.check(LibRule.SupabaseKey, "service_role_abcdefghijklmnop")!!
        assertTrue(answer.contains("service_role"))
        assertNull(LibRules.check(LibRule.SupabaseKey, "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.anon"))
    }

    @Test
    fun aProjectUrlHasToBeHttps() {
        assertNull(LibRules.check(LibRule.HttpsUrl, "https://abcd.supabase.co"))
        assertEquals("الرابط يجب أن يبدأ بـ https:// وأن يكون رابطاً كاملاً", LibRules.check(LibRule.HttpsUrl, "abcd.supabase.co"))
    }

    @Test
    fun aUnityGameIdIsDigitsAndAMapsKeyStartsWithAIza() {
        assertNull(LibRules.check(LibRule.NumericId, "5123456"))
        assertTrue(LibRules.check(LibRule.NumericId, "game-1")!!.contains("أرقام"))
        assertNull(LibRules.check(LibRule.MapsKey, "AIza" + "x".repeat(35)))
        assertTrue(LibRules.check(LibRule.MapsKey, "AIza-short")!!.contains("AIza"))
    }

    @Test
    fun theManifestOnlyGetsTheKeysThatExist() {
        assertEquals(
            listOf("com.google.android.gms.ads.APPLICATION_ID" to "ca-app-pub-1~2"),
            LibraryManager.metaData("admob", mapOf("appId" to "ca-app-pub-1~2")),
        )
        assertEquals(emptyList<Pair<String, String>>(), LibraryManager.metaData("admob", emptyMap()))
        assertEquals(
            listOf("com.google.android.geo.API_KEY" to "AIzaKEY"),
            LibraryManager.metaData("maps", mapOf("apiKey" to "AIzaKEY")),
        )
        assertEquals(emptyList<Pair<String, String>>(), LibraryManager.metaData("supabase", mapOf("url" to "x")))
    }

    @Test
    fun thePartsFollowTheSettings() {
        assertEquals(listOf("خريطة" to Kind.Map), LibraryManager.parts("maps", emptyMap()))
        assertEquals(
            listOf("درج التنقّل" to Kind.NavRail, "الزر العائم" to Kind.Fab),
            LibraryManager.parts("appcompat", mapOf("drawer" to "true", "fab" to "true")),
        )
        assertEquals(emptyList<Pair<String, Kind>>(), LibraryManager.parts("appcompat", emptyMap()))
        assertEquals(emptyList<Pair<String, Kind>>(), LibraryManager.parts("firebase", emptyMap()))
    }

    @Test
    fun aGoogleServicesFileIsCheckedAgainstThePackageName() {
        val good = """{"project_info":{"project_id":"p"},"client":[{"client_info":{"android_client_info":{"package_name":"ai.m3ecanvas.app"}}}]}"""
        assertNull(GoogleServices.check(good, "ai.m3ecanvas.app"))
        assertTrue(GoogleServices.check(good, "com.other.app")!!.contains("لا يطابق"))
        assertTrue(GoogleServices.check("not json", "ai.m3ecanvas.app")!!.contains("JSON"))
        assertTrue(GoogleServices.check("""{"client":[]}""", "ai.m3ecanvas.app")!!.contains("package_name"))
        assertTrue(GoogleServices.check("""{"client":[{"client_info":{"android_client_info":{"package_name":"a.b"}}}]}""", "a.b")!!.contains("project_info"))
    }

    @Test
    fun theSettingsSurviveASaveAndAReadOfTheProject() {
        val doc = Doc(
            title = "Pantry",
            libraries = listOf("com.google.android.gms:play-services-maps:19.0.0"),
            libs = mapOf(
                "maps" to LibConfig(enabled = true, fields = mapOf("apiKey" to "AIza" + "y".repeat(35))),
                "admob" to LibConfig(enabled = false, fields = mapOf("appId" to "ca-app-pub-1~2")),
            ),
        )
        val json = DocJson.encodeToString(doc)
        val back = DocJson.decodeFromString(Doc.serializer(), json)
        assertTrue(back.libs["maps"]!!.enabled)
        assertEquals("AIza" + "y".repeat(35), back.libs["maps"]!!.value("apiKey"))
        assertTrue(!back.libs["admob"]!!.enabled)
        assertNotNull(back.libs["admob"]!!.value("appId"))
        assertEquals(1, back.libraries.size)
    }

    @Test
    fun theMaterial3PageWritesTheDesignsAppearance() {
        val m = AppModel(ApplicationProvider.getApplicationContext())
        m.finishWelcome()
        m.openProjectFrom("M3", PantryFixture.design(Lang.En))

        m.setLibraryField("m3", "mode", "dark")
        assertTrue("dark is written to the design", m.doc!!.themeOrDefault.dark)
        assertTrue("and not to the phone", !m.doc!!.themeOrDefault.bothModes)

        m.setLibraryField("m3", "mode", "auto")
        assertTrue("auto follows the phone", m.doc!!.themeOrDefault.bothModes)
        assertTrue("so it cannot also be dark", !m.doc!!.themeOrDefault.dark)

        m.setLibraryField("m3", "dynamic", "true")
        assertTrue("dynamic colour reaches the design", m.doc!!.dynamicColor)
    }

    @Test
    fun aProjectWithoutLibrarySettingsStillReads() {
        val old = """{"groups":[],"frames":[],"title":"old"}"""
        val doc = DocJson.decodeFromString(Doc.serializer(), old)
        assertTrue(doc.libs.isEmpty())
    }
}
