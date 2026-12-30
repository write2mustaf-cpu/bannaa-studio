package ai.m3ecanvas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.build.BuildEngine
import ai.m3ecanvas.build.BuildRequest
import ai.m3ecanvas.build.SigningKeys
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.data.ProjectFiles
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The build has to be real: an APK that carries its manifest, its resource table, the runtime dex and
 * the design, signed so a device will install it. The files this test writes are also handed to
 * aapt2 and apksigner outside the test run, which is the only honest way to call it installable.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ApkBuildTest {

    private fun twoScreens(): Doc {
        val home = Frame(id = "home", name = "Home", x = 0, y = 0)
        val second = Frame(id = "second", name = "Second", x = 500, y = 0)
        val title = Item(id = "t1", kind = Kind.TopAppBar, label = "Two screens", size = 412, size2 = 64)
        val button = Item(
            id = "b1", kind = Kind.Button, label = "Open the second screen",
            variant = Variant.Filled, size = 380, action = Action("second"),
        )
        val back = Item(id = "b2", kind = Kind.Button, label = "Back", variant = Variant.Tonal, size = 380, action = Action("home"))
        return Doc(
            groups = listOf(
                Group(id = "g1", x = home.x, y = home.y, axis = ShapeAxis.Y, items = listOf(title)),
                Group(id = "g2", x = home.x + 16, y = home.y + 120, items = listOf(button)),
                Group(id = "g3", x = second.x + 16, y = second.y + 120, items = listOf(back)),
            ),
            frames = listOf(home, second),
            paletteKey = "blue",
            title = "Two screens",
        )
    }

    private fun engine(context: Context) = BuildEngine(context)

    private fun request(doc: Doc, kind: String = BuildRequest.KIND_APK, variant: String = "release") = BuildRequest(
        title = "Two screens",
        docJson = DocJson.encodeToString(Doc.serializer(), doc),
        variant = variant,
        kind = kind,
        packageName = "ai.m3ecanvas.twoscreens",
        versionCode = 3,
        versionName = "1.2",
        appName = "Two screens",
        keyAlias = "release",
        keyPassword = "secret123",
    )

    @Test
    fun buildsASignedApkWithEverythingInside() {
        val context: Context = ApplicationProvider.getApplicationContext()
        SigningKeys.create(context, "release", "secret123", "Two Screens")

        val out = engine(context).build(request(twoScreens()), onProgress = { _, _ -> }, onLine = {})
        assertTrue(out.message, out.ok)
        val apk = out.apk!!
        assertTrue("the apk should weigh more than the dex alone", apk.length() > 100_000)

        ZipFile(apk).use { zip ->
            listOf(
                "AndroidManifest.xml", "resources.arsc", "classes.dex",
                "res/mipmap/ic_launcher.png", "assets/m3e/payload.bin", "assets/m3e/seal.json",
            ).forEach { name -> assertNotNull("$name is missing from the apk", zip.getEntry(name)) }
            assertNull("a sealed apk has no readable design", zip.getEntry("assets/m3e/design.json"))

            val payload = zip.getInputStream(zip.getEntry("assets/m3e/payload.bin")).readBytes()
            assertTrue(
                "the design must not be readable in the payload",
                !payload.decodeToString(throwOnInvalidSequence = false).contains("Two screens"),
            )

            val manifest = ai.m3ecanvas.core.Seal.manifestFromJson(
                zip.getInputStream(zip.getEntry("assets/m3e/seal.json")).readBytes().decodeToString(),
            )!!
            val opened = ai.m3ecanvas.build.PackageSeal.open(payload, manifest, expectCert(apk))
            assertNotNull("the payload opens with the certificate the apk is signed with", opened)
            val doc = DocJson.decodeFromString(Doc.serializer(), opened!!.first)
            assertEquals(2, doc.frames.size)
            assertTrue(manifest.entries.any { it.path == "classes.dex" })
        }

        val copy = File("build/test-apks").apply { mkdirs() }
        apk.copyTo(File(copy, "two-screens-release.apk"), overwrite = true)
        out.sources?.let { assertTrue(it.isDirectory) }
    }

    /** the certificate the apk carries, read the way a device would read it */
    private fun expectCert(apk: File): java.security.cert.X509Certificate =
        com.android.apksig.ApkVerifier.Builder(apk).build().verify().signerCertificates.first()

    @Test
    fun theSealCanBeTurnedOffAndThenTheDesignIsReadable() {
        val context: Context = ApplicationProvider.getApplicationContext()
        SigningKeys.create(context, "release", "secret123", "Two Screens")

        val out = engine(context).build(request(twoScreens()).copy(protect = false), { _, _ -> }, {})
        assertTrue(out.message, out.ok)
        ZipFile(out.apk!!).use { zip ->
            assertNotNull(zip.getEntry("assets/m3e/design.json"))
            assertNull(zip.getEntry("assets/m3e/payload.bin"))
        }
    }

    @Test
    fun theSealNamesEveryFileItCoversAndTheLogSaysSo() {
        val context: Context = ApplicationProvider.getApplicationContext()
        SigningKeys.create(context, "release", "secret123", "Two Screens")

        val lines = mutableListOf<String>()
        val out = engine(context).build(
            request(twoScreens()).copy(protect = true, keySource = "embedded", onTamper = "silent"),
            { _, _ -> },
            { lines += it },
        )
        assertTrue(out.message, out.ok)
        assertTrue(lines.any { it.contains("sealed: AES-256-GCM") })
        assertTrue(lines.any { it.contains("on tamper: silent") })
        assertTrue("the check stage reads the seal back", lines.any { it.startsWith("check seal: ok") })
    }

    @Test
    fun refusesAnInvalidPackageName() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val bad = request(twoScreens()).copy(packageName = "Not A Package")
        val out = engine(context).build(bad, { _, _ -> }, { _ -> })
        assertTrue(!out.ok)
        assertTrue(out.message.contains("package name"))
        assertNull(out.apk)
    }

    @Test
    fun exportsTheStudioProjectAndExplainsWhyAnAabIsNotWrittenHere() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val project = engine(context).build(
            request(twoScreens(), kind = BuildRequest.KIND_PROJECT), { _, _ -> }, { _ -> },
        )
        assertTrue(project.message, project.ok)
        val zip = project.apk!!
        ZipFile(zip).use { z ->
            val names = z.entries().asSequence().map { it.name }.toList()
            assertTrue(names.any { it.endsWith("app/build.gradle.kts") })
            assertTrue(names.any { it.endsWith("AndroidManifest.xml") })
        }

        val bundle = engine(context).build(request(twoScreens(), kind = BuildRequest.KIND_BUNDLE), { _, _ -> }, { _ -> })
        assertTrue(!bundle.ok)
        assertTrue(bundle.message.contains("bundletool"))
        assertTrue(bundle.sources?.isDirectory == true)
    }

    @Test
    fun theFilesEditedInTheEditorAreTheOnesThatLeaveThePhone() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val ws = ProjectFiles(File(context.cacheDir, "ws-${System.nanoTime()}"))
        ws.ensure(twoScreens())
        val edited = ws.list().first { it.path.endsWith("MainActivity.kt") }.path
        ws.write(edited, "// written by hand in the editor")

        val out = engine(context).build(
            request(twoScreens(), kind = BuildRequest.KIND_PROJECT).copy(workspaceDir = ws.root.absolutePath),
            { _, _ -> },
            { _ -> },
        )

        assertTrue(out.message, out.ok)
        ZipFile(out.apk!!).use { z ->
            val entry = z.entries().asSequence().first { it.name == edited }
            val body = z.getInputStream(entry).bufferedReader().readText()
            assertEquals("// written by hand in the editor", body)
            val design = z.entries().asSequence().first { it.name == ProjectFiles.DESIGN }
            assertTrue(z.getInputStream(design).bufferedReader().readText().contains("\"title\""))
        }
    }
}
