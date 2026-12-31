package ai.m3ecanvas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ai.m3ecanvas.build.BuildEngine
import ai.m3ecanvas.build.BuildRequest
import ai.m3ecanvas.build.SigningKeys
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import com.android.apksig.ApkVerifier
import java.security.KeyPairGenerator
import java.security.Provider
import java.security.Security
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Android owns the provider name "BC": a stripped BouncyCastle ships with the platform, so adding the
 * real one is refused and asking "BC" for SHA256withRSA fails. These tests register a provider that
 * behaves the way the platform's does — it answers nothing — and then hold the key and signing code to
 * that condition, which is the condition every phone is in.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SigningProviderTest {

    private class StrippedBc : Provider("BC", 1.0, "the platform's stripped BC, which implements nothing we ask for")

    /**
     * A phone already has a provider called "BC" before the app starts, so the app's own registration
     * is refused. Test order must not hide that: anything that already claimed the name is removed and
     * the stripped one is put first, which is the state every device is in.
     */
    private fun registerPlatformBc() {
        Security.removeProvider("BC")
        Security.insertProviderAt(StrippedBc(), 1)
        assertEquals("BC", Security.getProvider("BC")!!.name)
        assertTrue(
            "the stand-in must not answer SHA256withRSA",
            runCatching { java.security.Signature.getInstance("SHA256withRSA", "BC") }.isFailure,
        )
    }

    @Test
    fun askingThePlatformBcForSha256WithRsaIsTheReportedFailure() {
        registerPlatformBc()
        val key = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair().private
        val error = runCatching {
            JcaContentSignerBuilder("SHA256withRSA").setProvider("BC").build(key)
        }.exceptionOrNull()
        assertNotNull("pinning the platform's BC must fail, or this test defends nothing", error)
        assertTrue(
            "the message should be the one users reported, got: ${error!!.message}",
            error.message!!.contains("SHA256WITHRSA", ignoreCase = true) && error.message!!.contains("BC"),
        )
        assertEquals("BC", Security.getProvider("BC")!!.name)
    }

    @Test
    fun aKeyIsStillCreatedAndItsCertificateVerifies() {
        registerPlatformBc()
        val context: Context = ApplicationProvider.getApplicationContext()
        SigningKeys.delete(context, "platform")
        val info = SigningKeys.create(context, "platform", "secret123", "Platform Test")
        assertTrue(info.fingerprint.isNotEmpty())

        val (key, certs) = SigningKeys.load(context, "platform", "secret123")
        assertEquals("RSA", key.algorithm)
        val cert = certs.single()
        cert.verify(cert.publicKey)
        assertTrue(
            "the certificate should carry the name the key was created with, got ${cert.subjectX500Principal.name}",
            cert.subjectX500Principal.name.contains("Platform Test"),
        )
    }

    @Test
    fun theApkCarriesTheLauncherActivityItDeclares() {
        registerPlatformBc()
        val context: Context = ApplicationProvider.getApplicationContext()
        SigningKeys.delete(context, "platform")
        SigningKeys.create(context, "platform", "secret123", "Platform Test")
        val doc = Doc(
            frames = listOf(Frame(id = "home", name = "Home", x = 0, y = 0)),
            groups = listOf(Group(id = "g1", x = 16, y = 120, items = listOf(Item(id = "b1", kind = Kind.Button, label = "Hello", size = 380)))),
            paletteKey = "blue",
            title = "Launcher test",
        )
        val out = BuildEngine(context).build(
            BuildRequest(
                title = "Launcher test",
                docJson = DocJson.encodeToString(Doc.serializer(), doc),
                variant = "release",
                kind = BuildRequest.KIND_APK,
                packageName = "ai.m3ecanvas.launchertest",
                versionCode = 1,
                versionName = "1.0",
                appName = "Launcher test",
                keyAlias = "platform",
                keyPassword = "secret123",
            ),
            { _, _ -> },
            { _ -> },
        )
        assertTrue(out.message, out.ok)

        val entries = java.util.zip.ZipFile(out.apk).use { zip ->
            zip.entries().asSequence().filter { it.name.matches(Regex("classes\\d*[.]dex")) }
                .map { it.name to zip.getInputStream(it).readBytes() }
                .toList()
        }
        /* the runtime is minified, so how many dex it needs is an implementation detail; the names the
           platform reads must simply be contiguous from classes.dex */
        val names = entries.map { it.first }.sorted()
        assertEquals("the dex names must be contiguous from classes.dex", listOf("classes.dex") + (2..names.size).map { "classes$it.dex" }, names)
        entries.forEach { (name, bytes) ->
            assertEquals("$name must start with the dex magic", "dex\n", String(bytes, 0, 4, Charsets.ISO_8859_1))
        }
        val activity = "Lai/m3ecanvas/runtime/RuntimeActivity;"
        assertTrue(
            "the activity the manifest launches is not in any dex, so the apk would crash on open",
            entries.any { (_, bytes) -> String(bytes, Charsets.ISO_8859_1).contains(activity) },
        )
        val manifest = java.util.zip.ZipFile(out.apk).use { z -> z.getInputStream(z.getEntry("AndroidManifest.xml")).readBytes() }
        assertTrue(
            "the manifest must name the same activity",
            String(manifest, Charsets.ISO_8859_1).contains("ai.m3ecanvas.runtime.RuntimeActivity"),
        )
    }

    @Test
    fun theApkItSignsPassesApksigVerification() {
        registerPlatformBc()
        val context: Context = ApplicationProvider.getApplicationContext()
        SigningKeys.delete(context, "platform")
        SigningKeys.create(context, "platform", "secret123", "Platform Test")

        val frame = Frame(id = "home", name = "Home", x = 0, y = 0)
        val doc = Doc(
            frames = listOf(frame),
            groups = listOf(
                Group(id = "g1", x = 16, y = 120, items = listOf(Item(id = "b1", kind = Kind.Button, label = "Hello", size = 380))),
            ),
            paletteKey = "blue",
            title = "Provider test",
        )
        val out = BuildEngine(context).build(
            BuildRequest(
                title = "Provider test",
                docJson = DocJson.encodeToString(Doc.serializer(), doc),
                variant = "release",
                kind = BuildRequest.KIND_APK,
                packageName = "ai.m3ecanvas.providertest",
                versionCode = 1,
                versionName = "1.0",
                appName = "Provider test",
                keyAlias = "platform",
                keyPassword = "secret123",
            ),
            { _, _ -> },
            { _ -> },
        )
        assertTrue(out.message, out.ok)

        val result = ApkVerifier.Builder(out.apk).build().verify()
        assertTrue("apksig rejected the apk: ${result.errors}", result.isVerified)
        assertTrue(
            "the apk must carry a v2 or v3 signature",
            result.isVerifiedUsingV2Scheme || result.isVerifiedUsingV3Scheme,
        )
        assertEquals(
            "the apk must be signed by the key that was created on the device",
            1,
            result.signerCertificates.size,
        )
    }
}
