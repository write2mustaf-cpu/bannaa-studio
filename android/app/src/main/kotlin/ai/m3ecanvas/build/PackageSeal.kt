package ai.m3ecanvas.build

import ai.m3ecanvas.core.Seal
import ai.m3ecanvas.core.SealEntry
import ai.m3ecanvas.core.SealManifest
import java.security.cert.X509Certificate
import java.util.Base64

/**
 * The strongest seal the phone can apply to what it builds: the design and its pictures become one
 * AES-256-GCM payload, the key is stretched with HKDF-SHA256 from the signing certificate, and a
 * manifest of digests is written beside it so the app can refuse to run when anything inside it has
 * been changed. Nothing readable is left in `assets/`.
 */
object PackageSeal {

    data class Sealed(val assets: Map<String, ByteArray>, val manifest: SealManifest)

    fun apply(
        designJson: String,
        images: Map<String, ByteArray>,
        dex: List<ByteArray>,
        certificate: X509Certificate,
        keySource: String,
        onTamper: String,
    ): Sealed {
        val certSha = Seal.sha256Hex(certificate.encoded)
        val salt = Seal.randomBytes(32)
        val iv = Seal.newIv()
        val head = SealManifest(
            keySource = keySource,
            onTamper = onTamper,
            salt = Base64.getEncoder().encodeToString(salt),
            iv = Base64.getEncoder().encodeToString(iv),
            certSha256 = certSha,
        )

        val key = Seal.key(head, certSha)
        val payload = Seal.packPayload(designJson, images)
        val sealedPayload = Seal.seal(key, payload, iv)

        val dexNames = dex.mapIndexed { i, _ -> if (i == 0) "classes.dex" else "classes${i + 1}.dex" }
        val entries = dexNames.mapIndexed { i, name ->
            SealEntry(name, Seal.sha256Hex(dex[i]), dex[i].size.toLong())
        } + SealEntry("assets/${Seal.PAYLOAD}", Seal.sha256Hex(sealedPayload), sealedPayload.size.toLong())

        val manifest = head.copy(entries = entries)
        val assets = linkedMapOf(
            Seal.PAYLOAD to sealedPayload,
            Seal.MANIFEST to Seal.manifestToJson(manifest).toByteArray(),
        )
        return Sealed(assets, manifest)
    }

    /** what the check stage does: open the sealed payload with the certificate the apk carries */
    fun open(payload: ByteArray, manifest: SealManifest, certificate: X509Certificate): Pair<String, Map<String, ByteArray>>? {
        val certSha = Seal.sha256Hex(certificate.encoded)
        val iv = Base64.getDecoder().decode(manifest.iv)
        val plain = Seal.open(Seal.key(manifest, certSha), payload, iv) ?: return null
        return Seal.unpackPayload(plain)
    }
}

/** the digests of what is actually inside the apk, against what the seal says they should be */
object SealOpen {
    fun check(entries: Map<String, ByteArray>, manifest: SealManifest): List<String> =
        manifest.entries.mapNotNull { entry ->
            val actual = entries[entry.path] ?: return@mapNotNull "${entry.path} is missing"
            if (Seal.sha256Hex(actual) != entry.sha256) "${entry.path} was changed" else null
        }
}
