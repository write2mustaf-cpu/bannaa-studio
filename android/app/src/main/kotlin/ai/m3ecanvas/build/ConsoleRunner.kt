package ai.m3ecanvas.build

import android.content.Context
import dalvik.system.DexClassLoader
import java.io.File
import java.io.OutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.io.PrintStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs one class's main on the program's own dex and hands back every line it writes. The streams are
 * wrapped for the length of the run and always put back, because a console that swallows the app's own
 * logging would be worse than no console.
 */
class ConsoleRunner(private val context: Context) {

    private val running = AtomicBoolean(false)
    private var thread: Thread? = null
    private var stdin: PipedOutputStream? = null

    /** one line typed by the person, handed to the program's Scanner as if it were a terminal */
    fun send(line: String) {
        val out = stdin ?: return
        runCatching {
            out.write((line + "\n").toByteArray())
            out.flush()
        }
    }

    val isRunning: Boolean get() = running.get()

    /** stops the program by interrupting its thread; the run itself restores the streams */
    fun stop() {
        thread?.interrupt()
    }

    fun run(
        dex: File,
        mainClass: String,
        args: Array<String> = emptyArray(),
        onLine: (String) -> Unit,
        onExit: (Throwable?) -> Unit,
    ) {
        if (running.getAndSet(true)) {
            onLine("البرنامج يعمل بالفعل")
            return
        }
        val originalOut = System.out
        val originalErr = System.err
        val write = object : OutputStream() {
            private val buffer = StringBuilder()
            override fun write(b: Int) {
                val c = b.toChar()
                when {
                    c == '\n' -> {
                        onLine(buffer.toString())
                        buffer.setLength(0)
                    }
                    c != '\r' -> buffer.append(c)
                }
            }

            override fun flush() {
                if (buffer.isNotEmpty()) {
                    onLine(buffer.toString())
                    buffer.setLength(0)
                }
            }
        }
        val originalIn = System.`in`
        val pipeIn = PipedInputStream(64 * 1024)
        val pipeOut = PipedOutputStream(pipeIn)
        stdin = pipeOut
        System.setIn(pipeIn)
        System.setOut(PrintStream(write, true))
        System.setErr(PrintStream(write, true))

        var failure: Throwable? = null
        val worker = Thread {
            try {
                val cache = File(context.codeCacheDir, "console").apply { mkdirs() }
                val loader = DexClassLoader(dex.absolutePath, cache.absolutePath, null, context.classLoader)
                val main = Class.forName(mainClass, true, loader).getMethod("main", Array<String>::class.java)
                main.invoke(null, args)
            } catch (e: Throwable) {
                failure = e.cause ?: e
            } finally {
                write.flush()
                System.setIn(originalIn)
                System.setOut(originalOut)
                System.setErr(originalErr)
                stdin = null
                runCatching { pipeOut.close() }
                running.set(false)
            }
        }
        thread = worker
        worker.start()
        Thread {
            worker.join()
            onExit(failure ?: if (worker.isInterrupted) InterruptedException("أُوقف البرنامج") else null)
        }.start()
    }
}
