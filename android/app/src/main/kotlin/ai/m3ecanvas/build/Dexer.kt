package ai.m3ecanvas.build

import android.content.Context
import dalvik.system.DexClassLoader
import java.io.File

/**
 * D8, shipped already turned into dex so ART can load it. It takes the classes a compiler produced
 * and writes the dex ART accepts, which is the step a phone needs before anything can run.
 */
class InlineD8(private val context: Context) {

    /** Lite ships without D8; the caller is told, not left with a missing file */
    fun available(): Boolean = runCatching {
        context.assets.open("tools/r8/classes.dex").close()
        true
    }.getOrDefault(false)


    private var mainClass: Class<*>? = null

    fun dex(): File {
        val dir = File(context.filesDir, "tools/r8").apply { mkdirs() }
        val out = File(dir, "classes.dex")
        require(available()) {
            "هذه نسخة Lite: أدوات البناء غير مضمّنة فيها. نزّل نسخة Full من صفحة الإصدارات."
        }
        if (!out.isFile || out.length() == 0L) {
            context.assets.open("tools/r8/classes.dex").use { input ->
                out.outputStream().use { input.copyTo(it) }
            }
            out.setReadOnly()
        }
        return out
    }

    private fun ensureLoaded(): Class<*> {
        mainClass?.let { return it }
        val cache = File(context.codeCacheDir, "r8").apply { mkdirs() }
        val made = DexClassLoader(dex().absolutePath, cache.absolutePath, null, context.classLoader)
        val loaded = Class.forName("com.android.tools.r8.D8", true, made)
        mainClass = loaded
        return loaded
    }

    /**
     * Turns every class file under [classesDir] into one dex in [outDir]. The minimum api is the one
     * this app is built for, so whatever it produces always loads here.
     */
    fun classesToDex(classesDir: File, outDir: File, minApi: Int = 29): Result<File> {
        val files = classesDir.walkTopDown().filter { it.isFile && it.name.endsWith(".class") }.toList()
        if (files.isEmpty()) {
            return Result.failure(IllegalStateException("لا أصناف في " + classesDir.name))
        }
        return try {
            outDir.mkdirs()
            val args = mutableListOf("--min-api", minApi.toString(), "--output", outDir.absolutePath)
            args.addAll(files.map { it.absolutePath })
            val main = ensureLoaded().getMethod("main", Array<String>::class.java)
            main.invoke(null, args.toTypedArray())
            val produced = File(outDir, "classes.dex")
            if (produced.isFile && produced.length() > 0L) Result.success(produced)
            else Result.failure(IllegalStateException("D8 لم يكتب dex في " + outDir.absolutePath))
        } catch (e: Throwable) {
            val cause = e.cause ?: e
            Result.failure(IllegalStateException(cause.message ?: cause::class.java.simpleName))
        }
    }
}
