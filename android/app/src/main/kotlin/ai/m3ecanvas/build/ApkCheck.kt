package ai.m3ecanvas.build

import ai.m3ecanvas.build.apk.Arsc
import ai.m3ecanvas.build.apk.AxmlRead
import ai.m3ecanvas.build.apk.ByteReader
import ai.m3ecanvas.build.apk.TYPE_TABLE
import ai.m3ecanvas.build.apk.XmlValue
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import com.android.apksig.ApkVerifier
import java.io.File
import java.security.cert.X509Certificate
import java.util.zip.ZipFile

/**
 * The last stage of the in-app build: read the APK back before the build is allowed to call itself
 * finished. Every check here is the in-process equivalent of a tool that normally runs on a desktop —
 * `aapt2 dump`, `zipalign -c`, `apksigner verify`, `dexdump` — because those executables are ELF
 * binaries for a desktop libc and cannot run on Android. What matters is the result they check, not
 * the binary that checks it.
 */
data class ApkCheckResult(val name: String, val ok: Boolean, val detail: String)

object ApkCheck {

    data class Expect(
        val packageName: String,
        val versionCode: Int,
        val versionName: String,
        val appName: String,
        val frameCount: Int,
        val certificates: List<X509Certificate>,
        val minSdk: Int = 29,
        /** the design travels sealed: there is no readable design.json, and the payload must open */
        val sealed: Boolean = false,
    )

    private val REQUIRED = listOf(
        "AndroidManifest.xml", "resources.arsc", "classes.dex",
        "res/mipmap/ic_launcher.png",
    )

    fun verify(apk: File, expect: Expect): List<ApkCheckResult> {
        val results = mutableListOf<ApkCheckResult>()

        fun check(name: String, detail: () -> String) {
            results += runCatching { ApkCheckResult(name, true, detail()) }
                .getOrElse { e -> ApkCheckResult(name, false, e.message ?: e::class.java.simpleName) }
        }

        var entries: Map<String, ByteArray> = emptyMap()
        check("zip") {
            ZipFile(apk).use { zip ->
                val names = zip.entries().asSequence().map { it.name }.toList()
                val wanted = REQUIRED + if (expect.sealed) {
                    listOf("assets/${ai.m3ecanvas.core.Seal.PAYLOAD}", "assets/${ai.m3ecanvas.core.Seal.MANIFEST}")
                } else {
                    listOf("assets/m3e/design.json")
                }
                val missing = wanted.filter { it !in names }
                require(missing.isEmpty()) { "missing ${missing.joinToString()}" }
                require(names.size == names.toSet().size) { "duplicate entries" }
                entries = names.associateWith { zip.getInputStream(zip.getEntry(it)).readBytes() }
                "${names.size} entries, ${apk.length() / 1024} KB"
            }
        }

        check("alignment") {
            ZipFile(apk).use { zip ->
                val misaligned = zip.entries().asSequence().filter { it.method == 0 }.mapNotNull { entry ->
                    val local = localHeaderOffset(apk, entry.name) ?: return@mapNotNull null
                    val dataAt = local + 30 + entry.name.toByteArray().size + extraLength(apk, local)
                    if (dataAt % 4 == 0) null else "${entry.name}@$dataAt"
                }.toList()
                require(misaligned.isEmpty()) { "not four-byte aligned: ${misaligned.joinToString()}" }
                "stored entries are four-byte aligned"
            }
        }

        check("manifest") {
            val bytes = entries["AndroidManifest.xml"] ?: error("no manifest")
            val root = AxmlRead.parse(bytes)
            require(root.name == "manifest") { "root is ${root.name}" }
            val pkg = root.string("package") ?: error("no package")
            require(pkg == expect.packageName) { "package is $pkg, not ${expect.packageName}" }
            val code = root.int("versionCode") ?: error("no versionCode")
            require(code == expect.versionCode) { "versionCode is $code" }
            val name = root.string("versionName")
            require(name == expect.versionName) { "versionName is $name" }
            val activity = root.findAll("activity").firstOrNull() ?: error("no activity")
            val launcher = activity.findAll("action").any { it.string("name") == "android.intent.action.MAIN" } &&
                activity.findAll("category").any { it.string("name") == "android.intent.category.LAUNCHER" }
            require(launcher) { "the activity is not a launcher" }
            val app = root.findAll("application").firstOrNull() ?: error("no application")
            val label = app.attr("label") ?: activity.attr("label") ?: error("no label")
            val table = entries["resources.arsc"] ?: error("no resource table")
            val names = AxmlRead.firstPool(table)
            when (label) {
                is XmlValue.Str -> require(label.v == expect.appName) { "label is ${label.v}" }
                is XmlValue.Ref -> {
                    require(label.id == Arsc.APP_NAME) { "the label points at 0x${label.id.toString(16)}" }
                    require(names.firstOrNull() == expect.appName) { "the table's first string is ${names.firstOrNull()}" }
                }
                else -> error("the label is neither text nor a resource")
            }
            "$pkg v$code, launcher ${activity.string("name")}"
        }

        check("resources") {
            val arsc = entries["resources.arsc"] ?: error("no resource table")
            val r = ByteReader(arsc)
            val type = r.u16()
            val header = r.u16()
            val size = r.u32()
            require(type == TYPE_TABLE) { "not a resource table: 0x${type.toString(16)}" }
            require(size == arsc.size) { "the table says $size bytes, the entry has ${arsc.size}" }
            val pkgCount = ByteReader(arsc, header).u32()
            require(pkgCount >= 1) { "the table holds no package" }
            "one package, ${arsc.size} bytes"
        }

        if (expect.sealed) {
            check("seal") {
                require(entries["assets/m3e/design.json"] == null) { "a readable design.json is still in the apk" }
                val text = entries["assets/m3e/seal.json"]?.decodeToString() ?: error("no seal manifest")
                val manifest = ai.m3ecanvas.core.Seal.manifestFromJson(text) ?: error("the seal manifest does not parse")
                val payload = entries["assets/m3e/payload.bin"] ?: error("no sealed payload")
                val plain = PackageSeal.open(payload, manifest, expect.certificates.first())
                    ?: error("the payload does not open with this certificate")
                val doc = DocJson.decodeFromString(Doc.serializer(), plain.first)
                require(doc.frames.size == expect.frameCount) {
                    "the sealed design has ${doc.frames.size} screens, not ${expect.frameCount}"
                }
                require(manifest.entries.all { it.path in entries }) { "a sealed file is missing from the apk" }
                val opened = SealOpen.check(entries, manifest)
                require(opened.isEmpty()) { opened.joinToString("; ") }
                "${doc.frames.size} screens sealed, ${manifest.entries.size} digests, key ${manifest.keySource}"
            }
        } else {
            check("design") {
                val json = entries["assets/m3e/design.json"] ?: error("no design")
                val doc = DocJson.decodeFromString(Doc.serializer(), json.decodeToString())
                require(doc.frames.size == expect.frameCount) {
                    "the design has ${doc.frames.size} screens, not ${expect.frameCount}"
                }
                "${doc.frames.size} screens, ${doc.groups.size} parts"
            }
        }

        check("dex") {
            val dex = entries["classes.dex"] ?: error("no dex")
            require(dex.size > 8 && dex.decodeToString(0, 4) == "dex\n") { "classes.dex is not a dex file" }
            "${dex.size / 1024} KB"
        }

        check("signature") {
            val result = ApkVerifier.Builder(apk)
                .setMinCheckedPlatformVersion(expect.minSdk)
                .build()
                .verify()
            require(result.isVerified) {
                val problems = result.errors.map { it.toString() } + result.warnings.map { it.toString() }
                "not verified: ${problems.joinToString()}"
            }
            val certs = result.signerCertificates
            require(certs.any { it in expect.certificates }) { "signed by another key" }
            val scheme = when {
                result.isVerifiedUsingV3Scheme -> "v3"
                result.isVerifiedUsingV2Scheme -> "v2"
                else -> "v1"
            }
            "$scheme, ${certs.first().subjectDN.name}"
        }

        return results
    }

    /** where the local file header of an entry sits, read from the central directory */
    private fun localHeaderOffset(apk: File, name: String): Int? {
        val bytes = apk.readBytes()
        val eocd = bytes.size - 22
        require(eocd > 0) { "no end of central directory" }
        val count = ByteReader(bytes, eocd + 10).u16()
        var p = ByteReader(bytes, eocd + 16).u32()
        repeat(count) {
            val r = ByteReader(bytes, p)
            require(r.u32() == 0x02014b50) { "bad central directory entry" }
            r.u16(); r.u16()
            r.u16() /* flags */
            r.u16() /* method */
            r.u16(); r.u16() /* time, date */
            r.u32() /* crc */
            r.u32(); r.u32() /* sizes */
            val nameLen = r.u16()
            val extraLen = r.u16()
            val commentLen = r.u16()
            r.u16(); r.u16() /* disk, attrs */
            r.u32() /* external attrs */
            val local = r.u32()
            val entryName = ByteReader(bytes, p + 46).utf8(nameLen)
            if (entryName == name) return local
            p += 46 + nameLen + extraLen + commentLen
        }
        return null
    }

    private fun extraLength(apk: File, localAt: Int): Int = ByteReader(apk.readBytes(), localAt + 28).u16()
}
