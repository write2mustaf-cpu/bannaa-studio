package ai.m3ecanvas.data

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * A project on the move: its document and every file in its workspace, exactly as they sit on disk.
 *
 * Three shapes carry the same thing, and all three read back into the same [ProjectBundle], so a
 * project that leaves by one door comes back identical through any of the others:
 *  - a zip: `design.json` plus `files/…`
 *  - a `.bnaa` package: the same zip with a `bnaa.json` manifest, which is what the app opens on a tap
 *  - code: one JSON object holding the document and the text files, for copying and pasting
 */
data class ProjectBundle(
    val doc: Doc,
    val files: Map<String, ByteArray> = emptyMap(),
    val title: String = doc.title,
)

object ProjectBundleCodec {

    const val BNAA_MAGIC = "BNAA1"
    const val DESIGN = "design.json"
    const val MANIFEST = "bnaa.json"
    const val FILES = "files/"
    private const val CODE_FORMAT = 2

    /** the name a file carries when it leaves: no separators, no surprise characters */
    fun safeName(title: String): String =
        title.trim().ifBlank { "project" }.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001f]+"), " ").trim()

    /* ---------- writing ---------- */

    fun zipBytes(bundle: ProjectBundle, manifest: Boolean): ByteArray {
        val out = ByteArrayOutputStream(1 shl 16)
        ZipOutputStream(out).use { zip ->
            if (manifest) {
                zip.put(MANIFEST, """{"format":"$BNAA_MAGIC","version":1,"title":${quote(bundle.title)}}""".toByteArray())
            }
            zip.put(DESIGN, DocJson.encodeToString(Doc.serializer(), bundle.doc).toByteArray())
            bundle.files.toSortedMap().forEach { (path, bytes) -> zip.put(FILES + path, bytes) }
        }
        return out.toByteArray()
    }

    fun code(bundle: ProjectBundle): String {
        val text = bundle.files.filterValues { looksTextual(it) }
        val payload = buildString {
            append("{\"m3e\":").append(CODE_FORMAT)
            append(",\"title\":").append(quote(bundle.title))
            append(",\"doc\":").append(DocJson.encodeToString(Doc.serializer(), bundle.doc))
            append(",\"files\":{")
            append(text.entries.sortedBy { it.key }.joinToString(",") { (p, b) -> quote(p) + ":" + quote(b.decodeToString()) })
            append("}}")
        }
        /* wrapped in a fence so a chat window cannot eat the braces, and readable when it arrives */
        return "```bnaa\n$payload\n```"
    }

    /* ---------- reading ---------- */

    fun readZip(bytes: ByteArray, requireManifest: Boolean = false): ProjectBundle? = runCatching {
        var manifestSeen = false
        var doc: Doc? = null
        val files = LinkedHashMap<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                val name = entry.name
                val data = zip.readBytes()
                when {
                    name == MANIFEST -> manifestSeen = true
                    name == DESIGN || name == "./$DESIGN" -> doc = DocJson.decodeFromString(Doc.serializer(), data.decodeToString())
                    name.startsWith(FILES) -> files[name.removePrefix(FILES)] = data
                    /* a zip made by another tool may nest the project one folder deep */
                    name.endsWith("/$DESIGN") -> doc = DocJson.decodeFromString(Doc.serializer(), data.decodeToString())
                    name.contains("/$FILES") -> files[name.substringAfter("/$FILES")] = data
                }
            }
        }
        val read = doc ?: return null
        if (requireManifest && !manifestSeen) return null
        ProjectBundle(read, files, read.title)
    }.getOrNull()

    fun readCode(text: String): ProjectBundle? = runCatching {
        val body = text.trim().removePrefix("```bnaa").removePrefix("```").removeSuffix("```").trim()
        val root = DocJson.parseToJsonElement(body).jsonObject
        val doc = DocJson.decodeFromJsonElement(Doc.serializer(), root["doc"] ?: return null)
        val files = root["files"]?.jsonObject?.mapValues { (_, v) -> v.jsonPrimitive.content.toByteArray() } ?: emptyMap()
        ProjectBundle(doc, files, root["title"]?.jsonPrimitive?.contentOrNull ?: doc.title)
    }.getOrNull()

    /** a file the app was handed, whatever shape it arrived in */
    fun readAny(bytes: ByteArray, name: String?): ProjectBundle? {
        val lower = name?.lowercase().orEmpty()
        return when {
            lower.endsWith(".bnaa") -> readZip(bytes, requireManifest = true)
            lower.endsWith(".json") -> readCode(bytes.decodeToString())
            else -> readZip(bytes) ?: readCode(bytes.decodeToString())
        }
    }

    fun readAny(file: File): ProjectBundle? = runCatching { readAny(file.readBytes(), file.name) }.getOrNull()

    /* ---------- helpers ---------- */

    /** a file the code format can carry as text: no NULs, no control bytes below a tab */
    private fun looksTextual(bytes: ByteArray): Boolean =
        bytes.none { it == 0.toByte() } && bytes.none { (it.toInt() and 0xFF) < 9 }

    private fun quote(s: String): String = buildString {
        append('"')
        s.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }

    private fun ZipOutputStream.put(name: String, data: ByteArray) {
        putNextEntry(ZipEntry(name))
        write(data)
        closeEntry()
    }
}
