package ai.m3ecanvas.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** one file a built app must still be made of, with the digest it had when it was sealed */
@Serializable
data class SealEntry(val path: String, val sha256: String, val size: Long)

/**
 * What a built app carries to prove it is the app that was built: where its key comes from, what it
 * must do when the proof fails, and the digests of everything inside it.
 */
@Serializable
data class SealManifest(
    val version: Int = 1,
    val cipher: String = Seal.CIPHER,
    val kdf: String = Seal.KDF,
    val keySource: String = Seal.KEY_SIGNATURE,
    val onTamper: String = Seal.TAMPER_LOG,
    /** base64, 32 bytes, fresh for every build */
    val salt: String,
    /** base64, 12 bytes, the AES-GCM nonce */
    val iv: String,
    /** hex SHA-256 of the signing certificate the app was signed with */
    val certSha256: String,
    val entries: List<SealEntry> = emptyList(),
)

/**
 * The package seal: AES-256-GCM over the design and its pictures, a key stretched with HKDF-SHA256,
 * and a manifest of digests the app checks against itself before it draws anything.
 *
 * The key is either a constant carried in the runtime ([KEY_EMBEDDED]) or derived from the signing
 * certificate ([KEY_SIGNATURE]), so a copy re-signed by someone else cannot be opened at all.
 * Nothing here needs Android, so the builder, the runtime and the tests share one implementation.
 */
object Seal {

    const val CIPHER = "AES-256-GCM"
    const val KDF = "HKDF-SHA256"
    const val KEY_EMBEDDED = "embedded"
    const val KEY_SIGNATURE = "signature"
    const val TAMPER_LOG = "log"
    const val TAMPER_SILENT = "silent"
    const val TAMPER_CRASH = "crash"

    const val MANIFEST = "m3e/seal.json"
    const val PAYLOAD = "m3e/payload.bin"
    const val DESIGN = "design.json"

    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BYTES = 32

    /** carried by every runtime this studio writes; the salt is what makes each build different */
    private val embedded = byteArrayOf(
        0x4d, 0x33, 0x45, 0x2d, 0x43, 0x41, 0x4e, 0x56, 0x41, 0x53, 0x2d, 0x53, 0x45, 0x41, 0x4c, 0x2d,
        0x56, 0x31, 0x2d, 0x42, 0x41, 0x4e, 0x4e, 0x41, 0x41, 0x2d, 0x32, 0x30, 0x32, 0x36, 0x2d, 0x4b,
    )

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun manifestToJson(m: SealManifest): String = json.encodeToString(SealManifest.serializer(), m)

    fun manifestFromJson(text: String): SealManifest? =
        runCatching { json.decodeFromString(SealManifest.serializer(), text) }.getOrNull()

    fun randomBytes(n: Int): ByteArray = ByteArray(n).also { java.security.SecureRandom().nextBytes(it) }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** the key a build is opened with: the signer's certificate, stretched; or the embedded constant */
    fun key(manifest: SealManifest, certSha256: String): ByteArray {
        val salt = java.util.Base64.getDecoder().decode(manifest.salt)
        val info = ("m3e-seal-v1|${manifest.keySource}|" +
            if (manifest.keySource == KEY_SIGNATURE) certSha256 else "embedded").toByteArray()
        val secret = if (manifest.keySource == KEY_SIGNATURE) {
            certSha256.toByteArray() + embedded
        } else {
            embedded
        }
        return hkdf(secret, salt, info, KEY_BYTES)
    }

    /** HKDF-SHA256 (RFC 5869): extract then expand, written out because the platform has no helper */
    fun hkdf(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)

        val out = ByteArrayOutputStream()
        var block = ByteArray(0)
        var counter = 1
        while (out.size() < length) {
            mac.init(SecretKeySpec(prk, "HmacSHA256"))
            mac.update(block)
            mac.update(info)
            mac.update(counter.toByte())
            block = mac.doFinal()
            out.write(block)
            counter++
        }
        return out.toByteArray().copyOf(length)
    }

    fun seal(key: ByteArray, plain: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(plain)
    }

    /** null when the ciphertext was made with another key or changed by one byte */
    fun open(key: ByteArray, sealed: ByteArray, iv: ByteArray): ByteArray? = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
        cipher.doFinal(sealed)
    }.getOrNull()

    /** the design and its pictures travel as one encrypted zip: nothing readable is left in the apk */
    fun packPayload(designJson: String, images: Map<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry(DESIGN))
            zip.write(designJson.toByteArray())
            zip.closeEntry()
            images.toSortedMap().forEach { (name, data) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(data)
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    fun unpackPayload(zipBytes: ByteArray): Pair<String, Map<String, ByteArray>>? = runCatching {
        var design = ""
        val images = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val data = zip.readBytes()
                if (entry.name == DESIGN) design = data.decodeToString() else images[entry.name] = data
            }
        }
        design to images
    }.getOrNull()

    fun newIv(): ByteArray = randomBytes(IV_BYTES)

    /**
     * What is wrong with the app as it sits on the device. Empty means it is the app that was built:
     * the same signer, the same files, byte for byte.
     */
    fun problems(manifest: SealManifest, actualCertSha256: String, digests: Map<String, String>): List<String> {
        val out = mutableListOf<String>()
        if (manifest.certSha256.isNotBlank() && actualCertSha256.lowercase() != manifest.certSha256.lowercase()) {
            out += "signed by another key"
        }
        manifest.entries.forEach { entry ->
            val actual = digests[entry.path]
            when {
                actual == null -> out += "${entry.path} is missing"
                actual.lowercase() != entry.sha256.lowercase() -> out += "${entry.path} was changed"
            }
        }
        return out
    }
}
