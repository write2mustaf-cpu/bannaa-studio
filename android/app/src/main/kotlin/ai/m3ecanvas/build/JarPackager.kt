package ai.m3ecanvas.build

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Turns compiled classes into a jar. The manifest names the entry point when there is one, so the
 * archive can be run with java -jar instead of only being read by a build tool.
 */
object JarPackager {

    fun pack(
        classesDir: File,
        out: File,
        mainClass: String? = null,
        version: String = "1.0",
    ): Result<File> {
        val classes = classesDir.walkTopDown().filter { it.isFile && it.name.endsWith(".class") }.toList()
        if (classes.isEmpty()) {
            return Result.failure(IllegalStateException("لا أصناف مضغوطة في " + classesDir.name))
        }
        return try {
            out.parentFile?.mkdirs()
            ZipOutputStream(out.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("META-INF/MANIFEST.MF"))
                val manifest = buildString {
                    append("Manifest-Version: 1.0\n")
                    append("Created-By: Bannaa Studio\n")
                    append("Implementation-Version: $version\n")
                    if (mainClass != null) append("Main-Class: $mainClass\n")
                    append("\n")
                }
                zip.write(manifest.toByteArray())
                zip.closeEntry()
                classes.forEach { file ->
                    val name = file.relativeTo(classesDir).invariantSeparatorsPath
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            Result.success(out)
        } catch (e: Exception) {
            out.delete()
            Result.failure(e)
        }
    }
}
