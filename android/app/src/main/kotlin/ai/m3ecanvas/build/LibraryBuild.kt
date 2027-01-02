package ai.m3ecanvas.build

import android.content.Context
import java.io.File

/**
 * A Java library project compiled here and packed into a jar beside it. If the compilers are absent
 * the caller is told which flavour it is in, in the same words the console uses.
 */
class LibraryBuild(private val context: Context) {

    private val compiler = EcjCompiler(context)

    fun jar(root: File, mainClass: String? = null): Result<File> {
        if (!compiler.available()) {
            return Result.failure(
                IllegalStateException("هذه نسخة Lite: أدوات البناء غير مضمّنة فيها. نزّل نسخة Full."),
            )
        }
        val sources = root.walkTopDown().filter { it.isFile && it.name.endsWith(".java") }.toList()
        if (sources.isEmpty()) return Result.failure(IllegalStateException("لا ملفات .java في هذا المشروع"))
        return try {
            val work = File(context.filesDir, "lib-work").apply { deleteRecursively(); mkdirs() }
            val classes = File(work, "classes").apply { mkdirs() }
            val compiled = compiler.compile(sources, classes)
            if (compiled.isFailure) return Result.failure(compiled.exceptionOrNull()!!)
            val out = File(root.parentFile ?: root, "${root.name}.jar")
            JarPackager.pack(classes, out, mainClass)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
