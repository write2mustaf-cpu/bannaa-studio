package ai.m3ecanvas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.build.ApkCheck
import ai.m3ecanvas.build.BuildEngine
import ai.m3ecanvas.build.BuildRequest
import ai.m3ecanvas.build.SigningKeys
import ai.m3ecanvas.build.apk.Axml
import ai.m3ecanvas.build.apk.AxmlRead
import ai.m3ecanvas.build.apk.XmlAttr
import ai.m3ecanvas.build.apk.XmlNode
import ai.m3ecanvas.build.apk.XmlValue
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.ShapeAxis
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The build is only allowed to call itself finished after it has read its own APK back. These tests
 * break the output on purpose and expect the check to notice — a green build that a device would
 * refuse to install is the failure mode this stage exists to stop.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ApkCheckTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun doc(): Doc {
        val home = Frame(id = "home", name = "Home", x = 0, y = 0)
        val second = Frame(id = "second", name = "Second", x = 500, y = 0)
        return Doc(
            groups = listOf(
                Group(id = "g1", x = 0, y = 0, axis = ShapeAxis.Y, items = listOf(Item(id = "t", kind = Kind.TopAppBar, label = "Checked", size = 412, size2 = 64))),
                Group(
                    id = "g2", x = 16, y = 120,
                    items = listOf(Item(id = "b", kind = Kind.Button, label = "Next", size = 380, action = Action("second"))),
                ),
            ),
            frames = listOf(home, second),
            title = "Checked",
        )
    }

    private fun builtApk(variant: String = "release"): Pair<File, List<java.security.cert.X509Certificate>> {
        SigningKeys.create(context, "release", "secret123", "Checked")
        val out = BuildEngine(context).build(
            BuildRequest(
                title = "Checked",
                docJson = DocJson.encodeToString(Doc.serializer(), doc()),
                variant = variant,
                packageName = "ai.m3ecanvas.checked",
                versionCode = 5,
                versionName = "2.0",
                appName = "Checked",
                keyAlias = if (variant == "release") "release" else null,
                keyPassword = "secret123",
            ),
            { _, _ -> },
            { _ -> },
        )
        assertTrue(out.message, out.ok)
        return out.apk!! to SigningKeys.load(context, "release", "secret123").second
    }

    private fun expect(certs: List<java.security.cert.X509Certificate>) = ApkCheck.Expect(
        packageName = "ai.m3ecanvas.checked",
        versionCode = 5,
        versionName = "2.0",
        appName = "Checked",
        frameCount = 2,
        certificates = certs,
        sealed = true,
    )

    @Test
    fun theBinaryManifestReadsBackWithTheSameValues() {
        val manifest = Axml.write(
            XmlNode(
                "manifest",
                listOf(
                    XmlAttr("package", 0x01010000, XmlValue.Str("ai.m3ecanvas.read")),
                    XmlAttr("versionCode", 0x0101021b, XmlValue.IntValue(7)),
                    XmlAttr("debuggable", 0x0101000f, XmlValue.Bool(true), androidNs = false),
                ),
                listOf(
                    XmlNode(
                        "application",
                        listOf(XmlAttr("label", 0x01010001, XmlValue.Str("اقرأني"))),
                        listOf(XmlNode("activity", listOf(XmlAttr("name", 0x01010003, XmlValue.Str("Main"))))),
                    ),
                ),
            ),
        )
        val root = AxmlRead.parse(manifest)
        assertEquals("manifest", root.name)
        assertEquals("ai.m3ecanvas.read", root.string("package"))
        assertEquals(7, root.int("versionCode"))
        assertEquals(XmlValue.Bool(true), root.attr("debuggable"))
        val activity = root.findAll("activity").single()
        assertEquals("Main", activity.string("name"))
        assertEquals("اقرأني", root.findAll("application").single().string("label"))
    }

    @Test
    fun aGoodBuildPassesEveryCheck() {
        val (apk, certs) = builtApk()
        val results = ApkCheck.verify(apk, expect(certs))
        assertTrue(results.joinToString { "${it.name}:${it.ok}" }, results.all { it.ok })
        assertEquals(
            listOf("zip", "alignment", "manifest", "resources", "seal", "dex", "signature"),
            results.map { it.name },
        )
    }

    @Test
    fun aTamperedApkIsCaught() {
        val (apk, certs) = builtApk()
        val bytes = apk.readBytes()
        /* flip a byte inside the stored manifest: the signature no longer covers the file */
        val text = String(bytes, Charsets.ISO_8859_1)
        val nameAt = text.indexOf("AndroidManifest.xml")
        assertTrue("the local header names the manifest", nameAt > 0)
        val dataAt = nameAt + "AndroidManifest.xml".length + 40
        bytes[dataAt] = (bytes[dataAt] + 1).toByte()
        val broken = File(apk.parentFile, "tampered.apk").apply { writeBytes(bytes) }

        val results = ApkCheck.verify(broken, expect(certs))
        val signature = results.first { it.name == "signature" }
        assertFalse("the signature check must fail on a changed file", signature.ok)
    }

    @Test
    fun aWrongDesignOrVersionIsCaught() {
        val (apk, certs) = builtApk()
        val wrongScreens = expect(certs).copy(frameCount = 3)
        assertFalse(ApkCheck.verify(apk, wrongScreens).first { it.name == "seal" }.ok)

        val wrongVersion = expect(certs).copy(versionCode = 9)
        assertFalse(ApkCheck.verify(apk, wrongVersion).first { it.name == "manifest" }.ok)

        val wrongPackage = expect(certs).copy(packageName = "ai.m3ecanvas.other")
        assertFalse(ApkCheck.verify(apk, wrongPackage).first { it.name == "manifest" }.ok)
    }

    @Test
    fun aDebugBuildIsCheckedToo() {
        val (apk, _) = builtApk(variant = "debug")
        val debugCerts = SigningKeys.debug(context).second
        val results = ApkCheck.verify(apk, expect(debugCerts).copy(versionName = "2.0"))
        assertTrue(results.joinToString { "${it.name}:${it.ok}:${it.detail}" }, results.all { it.ok })
    }
}
