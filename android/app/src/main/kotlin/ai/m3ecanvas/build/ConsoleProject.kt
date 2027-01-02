package ai.m3ecanvas.build

import android.content.Context
import java.io.File

/**
 * The whole path a console project takes on a phone: ECJ writes the classes, D8 turns them into dex,
 * and the runner calls main on that dex. Each step says what it is doing before it does it, so a
 * failure names the step that failed instead of leaving a blank screen.
 */
class ConsoleProject(private val context: Context) {

    private val compiler = EcjCompiler(context)
    private val dexer = InlineD8(context)
    private val runner = ConsoleRunner(context)

    val running: Boolean get() = runner.isRunning

    fun stop() = runner.stop()

    fun send(line: String) = runner.send(line)

    fun start(
        root: File,
        pkg: String,
        onLine: (String) -> Unit,
        onExit: (Throwable?) -> Unit,
    ) {
        Thread({
            try {
                val sources = root.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(".java") }
                    .toList()
                if (sources.isEmpty()) {
                    onLine("لا ملفات .java في هذا المشروع")
                    onExit(null)
                    return@Thread
                }
                if (!compiler.available() || !dexer.available()) {
                    onLine("هذه نسخة Lite: الترجمة والتشغيل يحتاجان نسخة Full.")
                    onExit(null)
                    return@Thread
                }
                val work = File(context.filesDir, "console-work").apply {
                    deleteRecursively()
                    mkdirs()
                }
                val classes = File(work, "classes").apply { mkdirs() }

                onLine("ECJ: ترجمة " + sources.size + " ملفاً…")
                val compiled = compiler.compile(sources, classes)
                compiled.getOrNull()?.takeIf { it.isNotBlank() }?.let(onLine)
                if (compiled.isFailure) {
                    onLine("فشلت الترجمة: " + (compiled.exceptionOrNull()?.message ?: "بلا رسالة"))
                    onExit(null)
                    return@Thread
                }
                val produced = classes.walkTopDown().count { it.name.endsWith(".class") }
                onLine("ECJ: " + produced + " صنفاً في " + classes.absolutePath)

                onLine("D8: تحويل الأصناف إلى dex…")
                val dexed = dexer.classesToDex(classes, File(work, "dex"))
                if (dexed.isFailure) {
                    onLine("فشل D8: " + (dexed.exceptionOrNull()?.message ?: "بلا رسالة"))
                    onExit(null)
                    return@Thread
                }
                val dex = dexed.getOrThrow()
                onLine("D8: " + dex.length() + " بايت في " + dex.name)

                onLine("تشغيل " + pkg + ".Main")
                runner.run(dex, "$pkg.Main", emptyArray(), onLine, onExit)
            } catch (e: Throwable) {
                onLine("توقف البناء: " + (e.message ?: e::class.java.simpleName))
                onExit(e)
            }
        }, "bannaa-console-build").start()
    }
}
