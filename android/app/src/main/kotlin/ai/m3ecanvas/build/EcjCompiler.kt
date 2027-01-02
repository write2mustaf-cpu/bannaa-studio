package ai.m3ecanvas.build

import android.content.Context
import dalvik.system.DexClassLoader
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * ECJ, the Eclipse Java compiler, shipped already turned into dex so ART can load it: a jar of
 * classes cannot run on Android, and there is no d8 on the phone to convert it there. The dex is
 * copied out of the assets once, then loaded through a DexClassLoader whose parent is the app's own.
 *
 * Nothing here claims success on its own: [compile] returns the compiler's own words, which is what
 * the person sees when a file does not compile.
 */
class EcjCompiler(private val context: Context) {

    /** Lite ships without the compilers; saying so beats a file-not-found three screens later */
    fun available(): Boolean = runCatching {
        context.assets.open("tools/ecj/classes.dex").close()
        true
    }.getOrDefault(false)


    private var loader: DexClassLoader? = null
    private var mainClass: Class<*>? = null

    /** the dex on disk, copied from the assets the first time it is needed */
    fun dex(): File {
        val dir = File(context.filesDir, "tools/ecj").apply { mkdirs() }
        val out = File(dir, "classes.dex")
        require(available()) {
            "هذه نسخة Lite: أدوات البناء غير مضمّنة فيها. نزّل نسخة Full من صفحة الإصدارات."
        }
        if (!out.isFile || out.length() == 0L) {
            context.assets.open("tools/ecj/classes.dex").use { input ->
                out.outputStream().use { input.copyTo(it) }
            }
            /* a dex that anyone may write to is a dex that may change under the loader */
            out.setReadOnly()
        }
        return out
    }

    private fun ensureLoaded(): Class<*> {
        mainClass?.let { return it }
        val dexFile = dex()
        val cache = File(context.codeCacheDir, "ecj").apply { mkdirs() }
        val made = DexClassLoader(dexFile.absolutePath, cache.absolutePath, null, context.classLoader)
        val loaded = Class.forName("org.eclipse.jdt.internal.compiler.batch.Main", true, made)
        loader = made
        mainClass = loaded
        return loaded
    }

    /**
     * Compiles [sources] into [outDir]. The arguments are the ones the batch compiler documents:
     * a source and target level ART accepts, the output directory, and the classpath it may read.
     */
    fun compile(sources: List<File>, outDir: File, classpath: List<File> = emptyList()): Result<String> {
        if (sources.isEmpty()) return Result.failure(IllegalArgumentException("لا ملفات للترجمة"))
        return try {
            outDir.mkdirs()
            val said = StringWriter()
            val printer = PrintWriter(said, true)
            val main = ensureLoaded()
            val instance = main.getConstructor(PrintWriter::class.java, PrintWriter::class.java, Boolean::class.javaPrimitiveType)
                .newInstance(printer, printer, false)
            val args = mutableListOf("-source", "1.8", "-target", "1.8", "-nowarn", "-d", outDir.absolutePath)
            if (classpath.isNotEmpty()) {
                args += "-classpath"
                args += classpath.joinToString(File.pathSeparator) { it.absolutePath }
            }
            args += sources.map { it.absolutePath }
            val ok = main.getMethod("compile", Array<String>::class.java)
                .invoke(instance, args.toTypedArray()) as Boolean
            val text = said.toString().trim()
            if (ok) Result.success(text) else Result.failure(IllegalStateException(text.ifBlank { "فشلت الترجمة بلا رسالة" }))
        } catch (e: Throwable) {
            val cause = e.cause ?: e
            Result.failure(IllegalStateException(cause.message ?: cause::class.java.simpleName))
        }
    }
}
