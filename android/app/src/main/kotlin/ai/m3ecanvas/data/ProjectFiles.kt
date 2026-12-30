package ai.m3ecanvas.data

import ai.m3ecanvas.build.DesignSourceGen
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * A project's files on disk: the generated Gradle project plus `design.json`, the document the
 * designer, the preview and the on-device build all read.
 *
 * The folder is the source of truth for the editor. It is written once from the design and then only
 * touched when a person edits a file, so nothing regenerates under their hands.
 */
class ProjectFiles(val root: File) {

    companion object {
        /** the file the designer writes and the build reads; its presence means the folder is ready */
        const val DESIGN = "design.json"
        private const val BACKUPS_KEPT = 3
    }

    val designFile get() = File(root, DESIGN)
    private val backupsDir = File(root.parentFile ?: root, "workspaces-backups").apply { mkdirs() }

    fun ready(): Boolean = designFile.isFile

    /** writes the project the first time it is opened, and never again on its own */
    fun ensure(doc: Doc, variant: String = "debug") {
        if (ready()) return
        writeDesign(doc)
        DesignSourceGen.generate(root, doc, variant)
    }

    fun writeDesign(doc: Doc) {
        root.mkdirs()
        designFile.writeText(DocJson.encodeToString(Doc.serializer(), doc))
    }

    /**
     * Rebuilds the generated files from the design. Whatever a person typed into them is kept in a
     * zip next to the workspace first, because this is the one action that overwrites their work.
     */
    fun regenerate(doc: Doc, variant: String = "debug"): File? {
        val kept = if (root.exists() && root.walkTopDown().any { it.isFile }) backup() else null
        root.deleteRecursively()
        root.mkdirs()
        writeDesign(doc)
        DesignSourceGen.generate(root, doc, variant)
        return kept
    }

    /** every file under the workspace, relative paths, folders first, ready for a tree */
    fun list(): List<ProjectFile> {
        if (!root.exists()) return emptyList()
        return root.walkTopDown()
            .filter { it.isFile }
            .map { ProjectFile(it.relativeTo(root).invariantSeparatorsPath, it.length()) }
            .sortedWith(compareBy({ it.path.count { c -> c == '/' } }, { it.path }))
            .toList()
    }

    fun read(path: String): String? = runCatching {
        val f = File(root, path)
        if (f.isFile) f.readText() else null
    }.getOrNull()

    /** writes a file a person edited, creating its folder if they added a new one */
    fun write(path: String, text: String): Boolean = runCatching {
        val f = File(root, path)
        if (!f.canonicalPath.startsWith(root.canonicalPath)) return false
        f.parentFile?.mkdirs()
        f.writeText(text)
        true
    }.getOrDefault(false)

    fun create(path: String): Boolean = write(path, "")

    /** every file as bytes, for a project that is leaving the device */
    fun readAll(): Map<String, ByteArray> {
        if (!root.exists()) return emptyMap()
        return root.walkTopDown()
            .filter { it.isFile }
            .associate { it.relativeTo(root).invariantSeparatorsPath to it.readBytes() }
    }

    /** puts a project's files back as they were, folders and all */
    fun writeAll(files: Map<String, ByteArray>): Int {
        var written = 0
        files.forEach { (path, bytes) ->
            runCatching {
                val f = File(root, path)
                if (!f.canonicalPath.startsWith(root.canonicalPath)) return@runCatching
                f.parentFile?.mkdirs()
                f.writeBytes(bytes)
                written++
            }
        }
        return written
    }

    fun zip(): File {
        val out = File(root.parentFile ?: root, "${root.name}.zip")
        ZipOutputStream(out.outputStream()).use { z ->
            root.walkTopDown().filter { it.isFile }.forEach { f ->
                z.putNextEntry(ZipEntry(f.relativeTo(root).invariantSeparatorsPath))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
        return out
    }

    private fun backup(): File? = runCatching {
        val out = File(backupsDir, "${root.name}-${System.currentTimeMillis()}.zip")
        ZipOutputStream(out.outputStream()).use { z ->
            root.walkTopDown().filter { it.isFile }.forEach { f ->
                z.putNextEntry(ZipEntry(f.relativeTo(root).invariantSeparatorsPath))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
        backupsDir.listFiles { _, n -> n.startsWith("${root.name}-") }
            ?.sortedByDescending { it.name }
            ?.drop(BACKUPS_KEPT)
            ?.forEach { it.delete() }
        out
    }.getOrNull()
}

data class ProjectFile(val path: String, val size: Long) {
    val name get() = path.substringAfterLast('/')
    val folder get() = path.substringBeforeLast('/', "")
    val language: String
        get() = when (path.substringAfterLast('.', "")) {
            "kt", "kts" -> "kotlin"
            "json" -> "json"
            "xml" -> "xml"
            "md" -> "markdown"
            "properties", "pro" -> "properties"
            else -> "text"
        }
}
