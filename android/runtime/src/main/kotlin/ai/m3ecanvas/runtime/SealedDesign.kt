package ai.m3ecanvas.runtime

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Seal
import ai.m3ecanvas.core.SealManifest
import java.io.File
import java.security.MessageDigest
import java.util.Base64
import java.util.zip.ZipFile

/**
 * The design a sealed build carries. Before anything is drawn the app reads itself: the certificate
 * it was signed with, the digest of every file the seal names, and then the payload. A copy that was
 * re-signed, patched or repacked does not open, and what happens next is the builder's choice.
 */
object SealedDesign {

    data class Opened(val doc: Doc, val images: Map<String, File>)

    private const val TAG = "M3ESeal"

    fun open(context: Context): Opened? {
        val manifest = readManifest(context) ?: return null
        val problems = check(context, manifest)
        if (problems.isNotEmpty()) {
            Log.w(TAG, "this build does not match its seal: ${problems.joinToString("; ")}")
            react(context, manifest.onTamper)
            return null
        }
        val payload = context.assets.open(Seal.PAYLOAD).use { it.readBytes() }
        val certSha = certSha256(context)
        val iv = Base64.getDecoder().decode(manifest.iv)
        val plain = Seal.open(Seal.key(manifest, certSha), payload, iv) ?: run {
            Log.w(TAG, "the payload does not open: the key does not match this build")
            react(context, manifest.onTamper)
            return null
        }
        val unpacked = Seal.unpackPayload(plain) ?: return null
        val doc = runCatching { DocJson.decodeFromString<Doc>(unpacked.first) }.getOrNull() ?: return null

        /* the pictures leave the payload once, into the app's own private folder */
        val dir = File(context.filesDir, "sealed").apply { mkdirs() }
        val images = unpacked.second.mapValues { (name, bytes) ->
            val file = File(dir, name.replace('/', '_'))
            if (!file.exists() || file.length() != bytes.size.toLong()) file.writeBytes(bytes)
            file
        }
        return Opened(doc, images)
    }

    /** the design with its pictures pointing at the files the payload produced */
    fun designWithPictures(opened: Opened): Doc = opened.doc.copy(
        groups = opened.doc.groups.map { g ->
            g.copy(
                items = g.items.map { item ->
                    val src = item.src
                    if (src != null && src.startsWith("asset:")) {
                        opened.images[src.removePrefix("asset:")]?.let { item.copy(src = it.absolutePath) } ?: item
                    } else {
                        item
                    }
                },
            )
        },
    )

    private fun readManifest(context: Context): SealManifest? = runCatching {
        context.assets.open(Seal.MANIFEST).use { stream ->
            Seal.manifestFromJson(stream.readBytes().decodeToString())
        }
    }.getOrNull()

    /** every digest the seal names, read back from the apk that is running */
    fun check(context: Context, manifest: SealManifest): List<String> {
        val problems = mutableListOf<String>()
        val actualCert = certSha256(context)
        if (manifest.certSha256.isNotBlank() && actualCert.lowercase() != manifest.certSha256.lowercase()) {
            problems += "signed by another key"
        }
        runCatching {
            ZipFile(context.packageCodePath).use { zip ->
                val entries = manifest.entries.mapNotNull { entry ->
                    zip.getEntry(entry.path)?.let { found ->
                        entry.path to zip.getInputStream(found).use { it.readBytes() }
                    }
                }.toMap()
                val missing = manifest.entries.filter { zip.getEntry(it.path) == null }
                problems += missing.map { "${it.path} is missing" }
                problems += problemsFor(manifest, actualCert, entries, checkCert = false)
            }
        }.onFailure { problems += "the apk cannot be read: ${it.message}" }
        return problems
    }

    /** the part of the check that needs no apk: digests in hand, the seal says whether they match */
    fun problemsFor(
        manifest: SealManifest,
        actualCertSha256: String,
        entries: Map<String, ByteArray>,
        checkCert: Boolean = true,
    ): List<String> {
        val problems = mutableListOf<String>()
        if (checkCert && manifest.certSha256.isNotBlank() && actualCertSha256.lowercase() != manifest.certSha256.lowercase()) {
            problems += "signed by another key"
        }
        manifest.entries.forEach { entry ->
            val bytes = entries[entry.path]
            when {
                bytes == null -> problems += "${entry.path} is missing"
                Seal.sha256Hex(bytes) != entry.sha256 -> problems += "${entry.path} was changed"
            }
        }
        return problems
    }

    fun certSha256(context: Context): String = runCatching {
        val pm = context.packageManager
        val info = if (android.os.Build.VERSION.SDK_INT >= 28) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        }
        val cert = if (android.os.Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()
        } ?: return ""
        MessageDigest.getInstance("SHA-256").digest(cert.toByteArray()).joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    /** what the builder chose to do about a copy that is not the app that was built */
    private fun react(context: Context, onTamper: String) {
        when (onTamper) {
            Seal.TAMPER_SILENT -> {
                (context as? android.app.Activity)?.finishAffinity()
                Runtime.getRuntime().exit(0)
            }
            Seal.TAMPER_CRASH -> {
                val words = listOf("seal", "integrity", "payload", "certificate", "digest")
                throw IllegalStateException("${words.random()}: this build is not the one that was sealed")
            }
            else -> Unit
        }
    }
}
