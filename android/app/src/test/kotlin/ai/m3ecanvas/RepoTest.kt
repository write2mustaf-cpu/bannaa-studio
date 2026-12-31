package ai.m3ecanvas

import ai.m3ecanvas.data.Repo
import ai.m3ecanvas.data.RepoLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** The two repositories answer in two shapes; both have to end up as the same row. */
class RepoTest {

    private val googleGroupIndex = """
        <?xml version="1.0" encoding="UTF-8"?>
        <androidx.compose.material3>
          <material3 versions="1.0.0,1.4.0,1.4.0-alpha02">1.4.0-alpha02</material3>
          <material3-window-size-class versions="1.0.0,1.4.0">1.4.0</material3-window-size-class>
        </androidx.compose.material3>
    """.trimIndent()

    private val googleMaster = """
        <?xml version="1.0" encoding="UTF-8"?>
        <master-index>
          <androidx.core />
          <androidx.compose.material3 />
          <io.coil-kt.coil3 />
        </master-index>
    """.trimIndent()

    @Test
    fun aGoogleGroupIndexBecomesArtifactsWithTheirNewestVersion() {
        val artifacts = Repo.parseGoogleGroup(googleGroupIndex)
        assertEquals(2, artifacts.size)
        assertTrue(artifacts.contains("material3(1.4.0-alpha02)"))
        assertTrue(artifacts.contains("material3-window-size-class(1.4.0)"))
    }

    @Test
    fun theGoogleMasterIndexListsGroupsAndNothingElse() {
        assertEquals(
            listOf("androidx.core", "androidx.compose.material3", "io.coil-kt.coil3"),
            Repo.parseGoogleMaster(googleMaster),
        )
    }

    @Test
    fun aCentralAnswerBecomesRows() {
        val body = """
            {"responseHeader":{"status":0},"response":{"numFound":2,"docs":[
              {"g":"io.coil-kt.coil3","a":"coil-compose","latestVersion":"3.0.4","versionCount":12},
              {"g":"com.squareup.retrofit2","a":"retrofit","latestVersion":"2.11.0"}
            ]}}
        """.trimIndent()
        val rows = Repo.parseCentral(body)
        assertEquals(2, rows.size)
        assertEquals("io.coil-kt.coil3:coil-compose", rows[0].id)
        assertEquals("3.0.4", rows[0].version)
        assertEquals("images", rows[0].category)
        assertEquals("network", rows[1].category)
    }

    @Test
    fun aBrokenAnswerIsAnEmptyListNotACrash() {
        assertEquals(0, Repo.parseCentral("<html>not json</html>").size)
        assertEquals(0, Repo.parseVersions("{}").size)
        assertEquals(0, Repo.parseGoogleGroup("").size)
    }

    @Test
    fun versionsComeBackInTheOrderCentralGaveThem() {
        val body = """{"response":{"docs":[{"v":"3.0.4"},{"v":"3.0.3"},{"v":""}]}}"""
        assertEquals(listOf("3.0.4", "3.0.3"), Repo.parseVersions(body))
    }

    @Test
    fun aCoordinateIsReadBackIntoAPart() {
        val lib = RepoLibrary.fromCoordinate("io.coil-kt.coil3:coil-compose:3.0.4")!!
        assertEquals("io.coil-kt.coil3", lib.group)
        assertEquals("coil-compose", lib.artifact)
        assertEquals("3.0.4", lib.version)
        assertEquals(null, RepoLibrary.fromCoordinate("firebase"))
        assertEquals(null, RepoLibrary.fromCoordinate("a:b"))
    }

    @Test
    fun theArtifactUrlPointsAtTheRepositoryThatOwnsIt() {
        val repo = Repo(fetch = { null })
        val google = RepoLibrary("androidx.core", "core-ktx", "1.17.0", "1.17.0", RepoLibrary.Source.Google, "ui")
        val central = RepoLibrary("io.coil-kt.coil3", "coil-compose", "3.0.4", "3.0.4", RepoLibrary.Source.Central, "images")
        assertEquals("https://dl.google.com/android/maven2/androidx/core/core-ktx/1.17.0/core-ktx-1.17.0.aar", repo.artifactUrl(google))
        assertEquals("https://repo1.maven.org/maven2/io/coil-kt/coil3/coil-compose/3.0.4/coil-compose-3.0.4.aar", repo.artifactUrl(central))
    }

    @Test
    fun theSearchAsksTheRealRepositories() {
        val asked = mutableListOf<String>()
        val repo = Repo(fetch = { url -> asked += url; null })
        repo.searchCentral("coil")
        repo.googleGroups()
        assertTrue("central was asked", asked.any { it.startsWith("https://search.maven.org/") && it.contains("coil") })
        assertTrue("google was asked", asked.any { it == "https://dl.google.com/android/maven2/master-index.xml" })
    }

    /** a live check: if this machine has no network the test says so instead of failing */
    @Test
    fun coilIsReallyInMavenCentral() {
        val rows = runCatching { Repo().searchCentral("coil-compose") }.getOrDefault(emptyList())
        assumeTrue("no network on this machine", rows.isNotEmpty())
        assertTrue(rows.any { it.id.startsWith("io.coil-kt") })
    }
}
