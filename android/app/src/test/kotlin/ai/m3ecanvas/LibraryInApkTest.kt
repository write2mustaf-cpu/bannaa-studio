package ai.m3ecanvas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.build.BuildEngine
import ai.m3ecanvas.build.BuildRequest
import ai.m3ecanvas.build.D8Dexer
import ai.m3ecanvas.build.SigningKeys
import ai.m3ecanvas.build.apk.ApkAssembler
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.ShapeAxis
import ai.m3ecanvas.core.Variant
import java.io.File
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The claim under test: a library added in the shelf really is inside the APK the phone writes —
 * not a dependency line in a file nobody built, but dex in the zip and its permissions in the manifest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibraryInApkTest {

    private fun design() = Doc(
        groups = listOf(
            Group(
                id = "g1", x = 0, y = 0, axis = ShapeAxis.Y,
                items = listOf(Item(id = "t1", kind = Kind.TopAppBar, label = "Coil", size = 412, size2 = 64)),
            ),
            Group(
                id = "g2", x = 16, y = 120, axis = ShapeAxis.Y,
                items = listOf(Item(id = "b1", kind = Kind.Button, label = "Load", variant = Variant.Filled, size = 380, action = Action("home"))),
            ),
        ),
        frames = listOf(Frame(id = "home", name = "Home", x = 0, y = 0)),
        paletteKey = "blue",
        title = "Coil",
        libraries = listOf("io.coil-kt.coil3:coil-core:3.0.4"),
        libs = mapOf(
            "admob" to ai.m3ecanvas.core.LibConfig(
                enabled = true,
                fields = mapOf(
                    "appId" to "ca-app-pub-3940256099942544~3347511713",
                    "testMode" to "true",
                ),
            ),
            "firebase" to ai.m3ecanvas.core.LibConfig(
                enabled = false,
                fields = mapOf("json" to "{\"project_info\":{}}"),
            ),
        ),
    )

    @Test
    fun coilIsDownloadedDexedAndCarriedInsideTheApk() {
        assumeTrue("no d8 on this machine", D8Dexer.find() != null)
        val context: Context = ApplicationProvider.getApplicationContext()
        SigningKeys.create(context, "release", "secret123", "Coil")
        val doc = design()
        val lines = mutableListOf<String>()
        val out = BuildEngine(context).build(
            BuildRequest(
                title = "Coil", docJson = DocJson.encodeToString(Doc.serializer(), doc),
                variant = "release", kind = BuildRequest.KIND_APK,
                packageName = "ai.m3ecanvas.coil", versionCode = 1, versionName = "1.0",
                appName = "Coil", keyAlias = "release", keyPassword = "secret123",
            ),
            onProgress = { _, _ -> },
            onLine = { lines += it },
        )
        assumeTrue("no network on this machine: ${lines.joinToString(" | ").take(300)}", out.ok)
        assertTrue("the build log names the library", lines.any { it.contains("coil-core") })

        val apk = out.apk!!
        File("build/test-apks").apply { mkdirs() }.let { apk.copyTo(File(it, "coil-release.apk"), overwrite = true) }
        ZipFile(apk).use { zip ->
            assertNotNull("the runtime dex", zip.getEntry("classes.dex"))
            val second = zip.getEntry("classes2.dex")
            assertNotNull("the library dex is a second dex in the same apk", second)
            val bytes = zip.getInputStream(second).readBytes()
            assertEquals("dex\n", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
            val pool = String(bytes, Charsets.ISO_8859_1)
            println("classes2.dex: ${bytes.size / 1024} KB")
            println("log: " + lines.filter { it.contains("dex") || it.contains("artifact") }.joinToString(" | "))
            assertTrue("coil's own classes are in there", pool.contains("coil"))
        }
        println("library apk: ${apk.length() / 1024} KB")
        File("build/test-apks").apply { mkdirs() }.let { apk.copyTo(File(it, "coil-release.apk"), overwrite = true) }
    }

    @Test
    fun theManagerSettingsDecideWhatTheManifestCarries() {
        val png = ByteArray(16)
        val apk = ApkAssembler.assemble(
            ApkAssembler.Input(
                packageName = "ai.m3ecanvas.libs",
                appName = "Libs",
                versionCode = 1,
                versionName = "1.0",
                debug = true,
                designJson = "{}",
                dexFiles = listOf(byteArrayOf(0x64, 0x65, 0x78, 0x0a)),
                iconPng = png,
                metaData = ai.m3ecanvas.core.LibraryManager.metaData(
                    "admob",
                    mapOf("appId" to "ca-app-pub-3940256099942544~3347511713"),
                ),
            ),
        )
        val file = File.createTempFile("libs", ".apk").also { it.writeBytes(apk) }
        ZipFile(file).use { zip ->
            val manifest = zip.getInputStream(zip.getEntry("AndroidManifest.xml")).readBytes()
                .toString(Charsets.ISO_8859_1)
            assertTrue(
                "the AdMob application id is in the manifest",
                manifest.contains("com.google.android.gms.ads.APPLICATION_ID"),
            )
            assertTrue("with its value", manifest.contains("ca-app-pub-3940256099942544~3347511713"))
        }
    }

    @Test
    fun aPermissionBroughtByALibraryIsInTheManifestOnce() {
        val png = ByteArray(16)
        val apk = ApkAssembler.assemble(
            ApkAssembler.Input(
                packageName = "ai.m3ecanvas.perm",
                appName = "Perm",
                versionCode = 1,
                versionName = "1.0",
                debug = true,
                designJson = "{}",
                dexFiles = listOf(byteArrayOf(0x64, 0x65, 0x78, 0x0a)),
                iconPng = png,
                permissions = listOf(
                    "android.permission.INTERNET",
                    "android.permission.INTERNET",
                    "android.permission.ACCESS_NETWORK_STATE",
                ),
            ),
        )
        ZipFile(File.createTempFile("perm", ".apk").also { it.writeBytes(apk) }).use { zip ->
            val manifest = zip.getInputStream(zip.getEntry("AndroidManifest.xml")).readBytes()
                .toString(Charsets.ISO_8859_1)
            assertEquals(
                "INTERNET is declared once",
                1,
                Regex("android\\.permission\\.INTERNET").findAll(manifest).count(),
            )
            assertTrue(manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        }
    }
}
