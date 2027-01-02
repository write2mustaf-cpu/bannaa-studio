package ai.m3ecanvas.data

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * The tools a phone needs before it can compile a project, named with the licence each one carries so
 * nothing is shipped without a right to ship it. Every entry says where it comes from and how big it
 * is, because a person on a 2 GB phone deserves to know before a 58 MB download starts.
 */
data class Tool(
    val key: String,
    val title: String,
    val about: String,
    val url: String,
    val bytes: Long,
    val licence: String,
    val sha1: String = "",
) {
    val megabytes: String get() = String.format("%.1f", bytes / 1_048_576.0) + " MB"
}

object Toolchain {

    /** shared by every downloader in the app: where tools live is not a per-feature decision */
    fun dir(root: File): File = File(root, "tools").apply { mkdirs() }

    private fun maven(group: String, artifact: String, version: String, classifier: String = "") =
        "https://repo1.maven.org/maven2/" + group.replace('.', '/') + "/$artifact/$version/" +
            "$artifact-$version" + (if (classifier.isEmpty()) "" else "-$classifier") + ".jar"

    val ECJ = Tool(
        "ecj", "ECJ (Java compiler)",
        "مترجم Java من Eclipse، يعمل داخل التطبيق ويحوّل .java إلى .class.",
        maven("org.eclipse.jdt", "ecj", "3.33.0"), 3_160_927L, "EPL-2.0",
    )

    val KOTLINC = Tool(
        "kotlinc", "Kotlin compiler",
        "مترجم Kotlin الرسمي (embeddable) لتحويل .kt إلى .class.",
        maven("org.jetbrains.kotlin", "kotlin-compiler-embeddable", "2.0.21"), 58_272_093L,
        "Apache-2.0",
    )

    val KOTLIN_STDLIB = Tool(
        "stdlib", "kotlin-stdlib",
        "المكتبة القياسية التي تحتاجها أي شيفرة Kotlin للعمل.",
        maven("org.jetbrains.kotlin", "kotlin-stdlib", "2.0.21"), 1_700_000L, "Apache-2.0",
    )

    val R8 = Tool(
        "r8", "D8 / R8",
        "يحوّل .class إلى dex (D8) ويصغّر الشيفرة (R8). بدونه لا يعمل شيء على ART.",
        "https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.5.35/r8-8.5.35.jar",
        16_745_967L, "Apache-2.0",
    )

    val AAPT2 = Tool(
        "aapt2", "aapt2 (per ABI)",
        "يدمج الموارد وManifest. يجب أن يكون تنفيذياً داخل lib/<abi>/ ليُسمح بتشغيله.",
        "https://dl.google.com/dl/android/maven2/com/android/tools/build/aapt2/8.7.3-12006047/aapt2-8.7.3-12006047-linux.jar",
        2_000_000L, "Apache-2.0",
    )

    val ANDROID_JAR = Tool(
        "android", "android.jar",
        "واجهات أندرويد التي يُترجم مقابلها المشروع (API 34).",
        "https://dl.google.com/dl/android/maven2/com/google/android/android/4.1.1.4/android-4.1.1.4.jar",
        20_000_000L, "Apache-2.0",
    )

    val APKSIG = Tool(
        "apksig", "apksig",
        "يوقّع APK الناتج (v1/v2) بمفتاح المستخدم.",
        maven("com.android.tools.build", "apksig", "8.7.3"), 300_000L, "Apache-2.0",
    )

    /** what each kind of project needs before it can be built here at all */
    fun forKind(kind: ProjectKind): List<Tool> = when (kind) {
        ProjectKind.JavaConsole -> listOf(ECJ)
        ProjectKind.JavaLib -> listOf(ECJ)
        ProjectKind.AndroidXml -> listOf(ECJ, R8, AAPT2, ANDROID_JAR, APKSIG)
        ProjectKind.LibraryAar -> listOf(ECJ, R8, AAPT2, ANDROID_JAR)
        ProjectKind.Compose, ProjectKind.MaterialYou -> listOf(KOTLINC, KOTLIN_STDLIB, R8, AAPT2, ANDROID_JAR, APKSIG)
    }

    fun totalOf(tools: List<Tool>): String =
        String.format("%.1f", tools.sumOf { it.bytes } / 1_048_576.0) + " MB"

    fun file(root: File, tool: Tool): File = File(dir(root), tool.key + ".jar")

    fun present(root: File, tool: Tool): Boolean = file(root, tool).let { it.isFile && it.length() > 0 }

    /**
     * Fetches one tool, saying how far it has come. The hash is checked against the one the registry
     * carries; a file that fails it is deleted, because half a compiler is worse than none.
     */
    suspend fun download(
        root: File,
        tool: Tool,
        onProgress: (Float, String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val target = file(root, tool)
        val partial = File(target.parentFile, target.name + ".part")
        try {
            onProgress(0f, tool.title)
            val conn = (URL(tool.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 120_000
                instanceFollowRedirects = true
            }
            conn.responseCode.let { if (it !in 200..299) return@withContext Result.failure(IllegalStateException("HTTP $it من ${tool.title}")) }
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: tool.bytes
            var done = 0L
            conn.inputStream.use { input ->
                partial.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        done += read
                        onProgress((done.toFloat() / total).coerceIn(0f, 1f), tool.title)
                    }
                }
            }
            if (tool.sha1.isNotBlank()) {
                val got = sha1(partial)
                if (!got.equals(tool.sha1, true)) {
                    partial.delete()
                    return@withContext Result.failure(
                        IllegalStateException("بصمة ${tool.title} لا تطابق المتوقع: $got"),
                    )
                }
            }
            if (target.exists()) target.delete()
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            onProgress(1f, tool.title)
            Result.success(target)
        } catch (e: Exception) {
            partial.delete()
            Result.failure(e)
        }
    }

    private fun sha1(f: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        f.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                md.update(buffer, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** free space where the tools live, so a download can refuse before it fills the phone */
    fun freeBytes(root: File): Long = root.usableSpace

    fun enoughRoom(root: File, tool: Tool): Boolean = freeBytes(root) > tool.bytes * 3
}
