package ai.m3ecanvas

import ai.m3ecanvas.build.AarContent
import ai.m3ecanvas.build.D8Dexer
import ai.m3ecanvas.build.LibraryFetch
import ai.m3ecanvas.build.NoDexer
import ai.m3ecanvas.build.Pom
import ai.m3ecanvas.core.LibrarySpec
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * The fetch has to be honest at every step: a POM it cannot read, an artifact it cannot find, a
 * device with no d8 — each becomes a note, not a silent success.
 */
class LibraryFetchTest {

    private val coil = LibrarySpec(
        id = "io.coil-kt.coil3:coil-compose",
        name = "coil-compose",
        group = "io.coil-kt.coil3",
        artifact = "coil-compose",
        version = "3.0.4",
    )

    private val pomWithDeps = """
        <project>
          <packaging>aar</packaging>
          <dependencyManagement><dependencies>
            <dependency><groupId>org.jetbrains.kotlin</groupId><artifactId>kotlin-stdlib</artifactId><version>2.1.0</version></dependency>
          </dependencies></dependencyManagement>
          <dependencies>
            <dependency><groupId>io.coil-kt.coil3</groupId><artifactId>coil-core</artifactId><version>3.0.4</version></dependency>
            <dependency><groupId>org.jetbrains.kotlin</groupId><artifactId>kotlin-stdlib</artifactId></dependency>
            <dependency><groupId>junit</groupId><artifactId>junit</artifactId><version>4.13.2</version><scope>test</scope></dependency>
            <dependency><groupId>com.google.guava</groupId><artifactId>guava</artifactId><version>33.0.0</version><optional>true</optional></dependency>
          </dependencies>
        </project>
    """.trimIndent()

    @Test
    fun aPomIsReadWithItsScopesAndItsManagedVersions() {
        val deps = Pom.dependencies(pomWithDeps)
        assertEquals(4, deps.size)
        assertEquals("aar", Pom.packaging(pomWithDeps))
        assertEquals("2.1.0", Pom.managed(pomWithDeps)["org.jetbrains.kotlin:kotlin-stdlib"])
        assertTrue(deps.any { it.scope == "test" })
        assertTrue(deps.any { it.optional })
    }

    @Test
    fun onlyCompileAndRuntimeDependenciesTravel() {
        val dir = File(System.getProperty("java.io.tmpdir"), "m3e-fetch-" + System.nanoTime()).apply { mkdirs() }
        val asked = mutableListOf<String>()
        val fetch = LibraryFetch(dir, NoDexer) { url ->
            asked += url
            when {
                url.endsWith("coil-compose-3.0.4.pom") -> pomWithDeps.toByteArray()
                url.endsWith(".pom") -> "<project><packaging>jar</packaging></project>".toByteArray()
                else -> ByteArray(8)
            }
        }
        val fetched = fetch.fetch(coil) { }
        val planned = asked.filter { it.endsWith(".pom") }.map { it.substringAfterLast('/') }
        assertTrue("the test dependency is not asked for", planned.none { it.startsWith("junit") })
        assertTrue("the optional dependency is not asked for", planned.none { it.startsWith("guava") })
        assertTrue("the managed version is used", asked.any { it.contains("kotlin-stdlib/2.1.0") })
        assertTrue("no d8 means no dex, and it says so", fetched.dex.isEmpty())
        assertTrue(
            "the note explains the missing dexer",
            fetched.notes.any { it.contains("no d8") },
        )
    }

    @Test
    fun versionsCompareAsNumbersNotAsText() {
        assertTrue(LibraryFetch.compareVersions("3.0.10", "3.0.4") > 0)
        assertTrue(LibraryFetch.compareVersions("3.0.4", "3.0.10") < 0)
        assertEquals(0, LibraryFetch.compareVersions("1.0.0", "1.0.0"))
        assertTrue(LibraryFetch.compareVersions("2.0.0", "2.0.0-rc1") > 0)
    }

    @Test
    fun anAarIsOpenedForItsJarItsManifestAndItsAssets() {
        val aar = File(System.getProperty("java.io.tmpdir"), "m3e-${System.nanoTime()}.aar")
        ZipOutputStream(aar.outputStream()).use { zip ->
            fun put(name: String, body: ByteArray) {
                zip.putNextEntry(ZipEntry(name)); zip.write(body); zip.closeEntry()
            }
            put("classes.jar", byteArrayOf(0x50, 0x4b, 0x03, 0x04))
            put(
                "AndroidManifest.xml",
                """<manifest xmlns:android="http://schemas.android.com/apk/res/android">
                     <uses-permission android:name="android.permission.INTERNET"/>
                     <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"/>
                     <application><meta-data android:name="x.y" android:value="1"/></application>
                   </manifest>""".toByteArray(),
            )
            put("assets/seed.json", "{}".toByteArray())
            put("proguard.txt", "-keep class coil.** { *; }".toByteArray())
            put("res/values/strings.xml", "<resources/>".toByteArray())
        }
        val content = AarContent.open(aar.readBytes())
        assertEquals(4, content.classesJar?.size)
        assertEquals(listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"), content.permissions)
        assertEquals(1, content.metaData.size)
        assertEquals("{}", content.assets["seed.json"]?.toString(Charsets.UTF_8))
        assertTrue(content.proguard!!.contains("coil"))
    }

    /**
     * The real thing: Coil from Maven Central, its POM graph, its AAR, its classes.jar, and d8 —
     * run for real. This is the only test that proves the pipeline rather than the parsing.
     */
    @Test
    fun coilIsDownloadedAndItsClassesBecomeRealDex() {
        val d8 = D8Dexer.find()
        assumeTrue("no d8 on this machine", d8 != null)
        val dir = File(System.getProperty("java.io.tmpdir"), "m3e-coil-" + System.nanoTime()).apply { mkdirs() }
        val fetched = LibraryFetch(dir, d8!!).fetch(coil) { line -> println("fetch: $line") }
        println("notes: ${fetched.notes.joinToString("\n  ")}")
        assumeTrue("no network on this machine", fetched.coordinates.isNotEmpty())

        assertTrue("coil-compose was found", fetched.coordinates.any { it.startsWith("io.coil-kt.coil3:coil-compose") })
        assertTrue("its classes.jar came out of the AAR", fetched.jars.isNotEmpty())
        assertTrue("d8 turned them into dex: ${fetched.notes.joinToString(" | ")}", fetched.dex.isNotEmpty())
        val dex = fetched.dex.first()
        assertEquals("dex\n", String(dex.copyOfRange(0, 4), Charsets.US_ASCII))
        assertTrue("the dex is not empty", dex.size > 10_000)
        println("coil: ${fetched.coordinates.size} artifact(s), ${fetched.jars.size} jar(s), ${dex.size / 1024} KB dex")
    }
}
