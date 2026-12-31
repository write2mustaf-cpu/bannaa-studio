package ai.m3ecanvas.build.apk

import com.android.apksig.ApkSigner
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Assembles and signs a runnable APK on the device: the manifest and resource table are written here,
 * the runtime dex is carried over as it is, and apksig signs the result. No compiler, no aapt2, no
 * network — which is the only way a phone can produce an installable APK by itself.
 */
object ApkAssembler {

    data class Input(
        val packageName: String,
        val appName: String,
        val versionCode: Int,
        val versionName: String,
        val debug: Boolean,
        /** the design, or null when it travels sealed inside [assets] */
        val designJson: String?,
        val dexFiles: List<ByteArray>,
        val iconPng: ByteArray,
        /** pictures the design uses, keyed by their path inside assets/ */
        val assets: Map<String, ByteArray> = emptyMap(),
        val minSdk: Int = 29,
        val targetSdk: Int = 36,
        val orientation: String? = null,
        /** permissions a library brought with it; merged once each */
        val permissions: List<String> = emptyList(),
        /** meta-data a library needs in the manifest (AdMob's app id, Maps' key) */
        val metaData: List<Pair<String, String>> = emptyList(),
    )

    fun assemble(input: Input): ByteArray {
        val manifest = Manifest.build(
            input.packageName, input.appName, input.versionCode, input.versionName,
            input.debug, input.minSdk, input.targetSdk, input.orientation, input.permissions, input.metaData,
        )
        val arsc = Arsc.write(input.packageName, input.appName)

        val out = ByteArrayOutputStream(1 shl 20)
        ZipOutputStream(out).use { zip ->
            /* the platform reads these two first, so they go first */
            zip.put("AndroidManifest.xml", manifest, ZipEntry.STORED.toInt())
            zip.put("resources.arsc", arsc, ZipEntry.STORED.toInt())
            input.dexFiles.forEachIndexed { i, dex ->
                zip.put(if (i == 0) "classes.dex" else "classes${i + 1}.dex", dex, ZipEntry.DEFLATED.toInt())
            }
            zip.put("res/mipmap/ic_launcher.png", input.iconPng, ZipEntry.DEFLATED.toInt())
            input.designJson?.let { zip.put("assets/m3e/design.json", it.toByteArray(), ZipEntry.DEFLATED.toInt()) }
            input.assets.forEach { (path, bytes) ->
                /* AssetManager resolves "m3e/x" to the entry "assets/m3e/x", so the prefix belongs here */
                zip.put(if (path.startsWith("assets/")) path else "assets/$path", bytes, ZipEntry.DEFLATED.toInt())
            }
        }
        return out.toByteArray()
    }

    private fun ZipOutputStream.put(name: String, data: ByteArray, method: Int) {
        val entry = ZipEntry(name)
        entry.method = method.toInt()
        if (method == ZipEntry.STORED.toInt()) {
            entry.size = data.size.toLong()
            entry.compressedSize = data.size.toLong()
            entry.crc = java.util.zip.CRC32().apply { update(data) }.value
        }
        putNextEntry(entry)
        write(data)
        closeEntry()
    }

    /** signs with apksig; v2 and v3 are enough for every device the app supports */
    fun sign(unsigned: ByteArray, key: PrivateKey, certificates: List<X509Certificate>, v1: Boolean = false): ByteArray {
        val dir = File.createTempFile("m3e-sign", "").let { it.delete(); it.mkdirs(); it }
        val inFile = File(dir, "unsigned.apk").apply { writeBytes(unsigned) }
        val outFile = File(dir, "signed.apk")
        try {
            val config = ApkSigner.SignerConfig.Builder("m3e", key, certificates).build()
            ApkSigner.Builder(listOf(config))
                .setInputApk(inFile)
                .setOutputApk(outFile)
                .setV1SigningEnabled(v1)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(true)
                .setMinSdkVersion(21)
                .build()
                .sign()
            return outFile.readBytes()
        } finally {
            dir.deleteRecursively()
        }
    }
}
