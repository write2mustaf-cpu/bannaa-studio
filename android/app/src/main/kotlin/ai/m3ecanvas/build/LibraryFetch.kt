package ai.m3ecanvas.build

import ai.m3ecanvas.core.LibrarySpec
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/** one dependency a POM asked for; the scope and the optional flag decide whether it travels */
data class PomDep(
    val group: String,
    val artifact: String,
    val version: String?,
    val scope: String = "compile",
    val optional: Boolean = false,
) {
    val id: String get() = "$group:$artifact"
}

/**
 * POM reading. Two blocks matter: `<dependencyManagement>` pins versions for libraries that leave
 * theirs out (the BOM trick), and `<dependencies>` is what actually travels. Both are plain XML here.
 */
object Pom {

    fun dependencies(xml: String): List<PomDep> {
        /* the managed block lists versions, not things to download: it must not be read twice */
        val withoutManaged = xml.replace(
            Regex("<dependencyManagement>.*?</dependencyManagement>", RegexOption.DOT_MATCHES_ALL),
            "",
        )
        return blocks(withoutManaged, "dependencies").flatMap { body -> entries(body) }
    }

    /** `<dependencyManagement><dependencies>` — versions only, nothing to download */
    fun managed(xml: String): Map<String, String> {
        val block = Regex("<dependencyManagement>(.*?)</dependencyManagement>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.get(1) ?: return emptyMap()
        return entries(block)
            .filter { it.version != null }
            .associate { it.id to it.version!! }
    }

    fun packaging(xml: String): String =
        Regex("<packaging>([^<]+)</packaging>").find(xml)?.groupValues?.get(1)?.trim() ?: "jar"

    private fun blocks(xml: String, tag: String): List<String> =
        Regex("<$tag>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { it.groupValues[1] }.toList()

    private fun entries(body: String): List<PomDep> =
        Regex("<dependency>(.*?)</dependency>", RegexOption.DOT_MATCHES_ALL).findAll(body).mapNotNull { m ->
            val d = m.groupValues[1]
            fun tag(t: String) = Regex("<$t>([^<]*)</$t>").find(d)?.groupValues?.get(1)?.trim()
            val g = tag("groupId") ?: return@mapNotNull null
            val a = tag("artifactId") ?: return@mapNotNull null
            PomDep(
                group = g,
                artifact = a,
                version = tag("version"),
                scope = tag("scope") ?: "compile",
                optional = tag("optional")?.equals("true", ignoreCase = true) == true,
            )
        }.toList()
}

/** the entries inside an AAR that a produced app can actually use */
data class AarContent(
    val classesJar: ByteArray?,
    val manifest: String?,
    val assets: Map<String, ByteArray>,
    val proguard: String?,
) {
    val permissions: List<String> get() = permissionsIn(manifest)
    val metaData: List<String> get() = metaDataIn(manifest)

    companion object {
        fun open(bytes: ByteArray): AarContent {
            var jar: ByteArray? = null
            var manifest: String? = null
            var proguard: String? = null
            val assets = LinkedHashMap<String, ByteArray>()
            ZipInputStream(bytes.inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    val data = zip.readBytes()
                    when {
                        name == "classes.jar" -> jar = data
                        name == "AndroidManifest.xml" -> manifest = String(data, Charsets.UTF_8)
                        name == "proguard.txt" -> proguard = String(data, Charsets.UTF_8)
                        name.startsWith("assets/") && !entry.isDirectory -> assets[name.removePrefix("assets/")] = data
                    }
                }
            }
            return AarContent(jar, manifest, assets, proguard)
        }

        fun permissionsIn(manifest: String?): List<String> =
            Regex("<uses-permission[^>]*android:name\\s*=\\s*\"([^\"]+)\"")
                .findAll(manifest ?: "").map { it.groupValues[1] }.distinct().toList()

        fun metaDataIn(manifest: String?): List<String> =
            Regex("<meta-data[^>]*/>").findAll(manifest ?: "").map { it.value.trim() }.toList()
    }
}

/** turns jars into dex. On a phone this is the one step that needs a tool the phone may not have. */
interface Dexer {
    val name: String
    fun dex(jars: List<File>, work: File): List<ByteArray>
}

object NoDexer : Dexer {
    override val name = "none"
    override fun dex(jars: List<File>, work: File): List<ByteArray> = emptyList()
}

/** d8, wherever it lives: the SDK build-tools on a desktop, jniLibs on a device that ships one */
class D8Dexer(private val tool: File, private val androidJar: File?) : Dexer {
    override val name = "d8 (${tool.name})"

    override fun dex(jars: List<File>, work: File): List<ByteArray> {
        if (jars.isEmpty()) return emptyList()
        val out = File(work, "dex").apply { mkdirs() }
        val cmd = buildList {
            add(tool.absolutePath)
            add("--release")
            add("--min-api"); add("29")
            androidJar?.let { add("--lib"); add(it.absolutePath) }
            add("--output"); add(out.absolutePath)
            jars.forEach { add(it.absolutePath) }
        }
        val pb = ProcessBuilder(cmd).redirectErrorStream(true)
        /* the d8 launcher is a shell script that looks for `java`; hand it the JVM that is running us */
        val javaHome = File(System.getProperty("java.home"))
        pb.environment()["JAVA_HOME"] = javaHome.absolutePath
        pb.environment()["PATH"] = File(javaHome, "bin").absolutePath + File.pathSeparator +
            (pb.environment()["PATH"] ?: "")
        val p = pb.start()
        val text = p.inputStream.bufferedReader().readText()
        val code = p.waitFor()
        if (code != 0) throw IllegalStateException("d8 failed ($code): ${text.take(400)}")
        return out.listFiles { f -> f.name.endsWith(".dex") }?.sortedBy { it.name }?.map { it.readBytes() } ?: emptyList()
    }

    companion object {
        /** the first usable d8 on this machine, or null — never a guess */
        fun find(context: android.content.Context? = null, androidJar: File? = null): D8Dexer? {
            val candidates = buildList {
                context?.applicationInfo?.nativeLibraryDir?.let { add(File(it, "libd8.so")) }
                System.getenv("M3E_D8")?.let { add(File(it)) }
                add(File("/workspace/.tools/sdk/build-tools/36.0.0/d8"))
            }
            val tool = candidates.firstOrNull { it.isFile && it.canExecute() } ?: return null
            return D8Dexer(tool, androidJar ?: File("/workspace/.tools/sdk/platforms/android-36/android.jar").takeIf { it.isFile })
        }
    }
}

/** what a fetch produced, and what it honestly could not do */
data class FetchedLibrary(
    val spec: LibrarySpec,
    val coordinates: List<String>,
    val jars: List<File>,
    val dex: List<ByteArray>,
    val permissions: List<String>,
    val metaData: List<String>,
    val assets: Map<String, ByteArray>,
    val notes: List<String>,
) {
    val ok: Boolean get() = coordinates.isNotEmpty()
}

/**
 * Downloads a library and everything its POMs ask for, then turns the jars into dex when a dexer is
 * available. It never claims more than it did: every skipped artifact and every missing dexer is a
 * line in [FetchedLibrary.notes].
 */
class LibraryFetch(
    private val dir: File,
    private val dexer: Dexer = NoDexer,
    private val download: (String) -> ByteArray? = { url -> httpGet(url) },
) {

    fun fetch(spec: LibrarySpec, log: (String) -> Unit): FetchedLibrary {
        val notes = mutableListOf<String>()
        val jars = mutableListOf<File>()
        val dex = mutableListOf<ByteArray>()
        val permissions = LinkedHashSet<String>()
        val metaData = LinkedHashSet<String>()
        val assets = LinkedHashMap<String, ByteArray>()
        val coordinates = mutableListOf<String>()
        /* the -jvm sibling of a multiplatform artifact can arrive by two paths; one file is enough */
        val seenFiles = HashSet<String>()

        val planned = plan(spec, notes)
        for (coordinate in planned) {
            val parts = coordinate.split(":")
            if (parts.size < 3) continue
            val (group, artifact, version) = Triple(parts[0], parts[1], parts[2])
            val base = "${group.replace('.', '/')}/$artifact/$version/$artifact-$version"
            val pomXml = fetchFromEither(base + ".pom")?.toString(Charsets.UTF_8)
            val packaging = pomXml?.let { Pom.packaging(it) } ?: "aar"
            /*
             * Which file holds the code is not always the one the packaging names. A Kotlin
             * multiplatform artifact is a "pom" with no code; its root jar can also be a stub with no
             * .class files at all. So the candidates are tried in order and the first one that really
             * contains classes wins — -android before -jvm, because this builds an Android app.
             */
            val candidates: List<Pair<String, String>> = buildList {
                when (packaging) {
                    "aar" -> add(artifact to "aar")
                    "pom" -> Unit
                    else -> add(artifact to "jar")
                }
                add("$artifact-android" to "aar")
                add("$artifact-android" to "jar")
                add("$artifact-jvm" to "jar")
            }
            var artifactName = artifact
            var ext = if (packaging == "aar") "aar" else "jar"
            var file: ByteArray? = null
            var withCode: ByteArray? = null
            for ((name, extension) in candidates.distinct()) {
                val path = "${group.replace('.', '/')}/$name/$version/$name-$version.$extension"
                val bytes = fetchFromEither(path) ?: continue
                if (file == null) {
                    artifactName = name
                    ext = extension
                    file = bytes
                }
                if (withCode == null && hasClasses(bytes, extension)) {
                    artifactName = name
                    ext = extension
                    withCode = bytes
                    break
                }
            }
            if (withCode != null) file = withCode
            if (file == null) {
                notes += "$coordinate: not on Maven Central (Google Maven artifacts live only in the exported project)"
                continue
            }
            val target = File(dir, "$artifactName-$version.$ext")
            if (!seenFiles.add(target.absolutePath)) continue
            target.parentFile?.mkdirs()
            target.writeBytes(file)
            coordinates += coordinate

            if (ext == "jar") {
                jars += target
            } else {
                val content = runCatching { AarContent.open(file) }.getOrNull()
                if (content == null) {
                    notes += "$coordinate: the AAR could not be read"
                    continue
                }
                content.classesJar?.let { jar ->
                    val jarFile = File(dir, "$artifactName-$version-classes.jar").apply { writeBytes(jar) }
                    jars += jarFile
                }
                content.permissions.forEach { permissions += it }
                content.metaData.forEach { metaData += it }
                content.assets.forEach { (name, data) -> assets[name] = data }
                content.proguard?.let { rule -> File(dir, "proguard-$artifact.txt").writeText(rule) }
            }
        }

        if (jars.isNotEmpty()) {
            val made = runCatching { dexer.dex(jars, dir) }
            made.onSuccess { dex += it }
            made.onFailure { notes += "the dexer (${dexer.name}) failed: ${it.message}" }
            if (dex.isEmpty()) notes += "the dexer (${dexer.name}) produced no dex"
        }
        if (dex.isEmpty()) {
            notes += if (jars.isEmpty()) {
                "no class files to convert"
            } else {
                "the code was downloaded (${jars.size} jar(s)) but this device has no d8, so it is not in the APK"
            }
        }
        notes.forEach(log)
        return FetchedLibrary(spec, coordinates, jars, dex, permissions.toList(), metaData.toList(), assets, notes)
    }

    /** a jar of classes, or an AAR whose classes.jar has classes — a stub has neither */
    private fun hasClasses(bytes: ByteArray, ext: String): Boolean = try {
        ZipInputStream(bytes.inputStream()).use { zip ->
            var found = false
            while (true) {
                val entry = zip.nextEntry ?: break
                val data = zip.readBytes()
                if (entry.name.endsWith(".class")) { found = true; break }
                if (entry.name == "classes.jar") {
                    ZipInputStream(data.inputStream()).use { inner ->
                        while (true) {
                            val e = inner.nextEntry ?: break
                            if (e.name.endsWith(".class")) { found = true; break }
                            inner.readBytes()
                        }
                    }
                    if (found) break
                }
            }
            found
        }
    } catch (t: Throwable) {
        false
    }

    /** Maven Central first, then Google's Maven — androidx and Play services live only there */
    private fun fetchFromEither(path: String): ByteArray? =
        download(CENTRAL + path) ?: download(GOOGLE + path)

    /** breadth-first over the POMs, newest version wins when two paths disagree */
    private fun plan(spec: LibrarySpec, notes: MutableList<String>): List<String> {
        val versions = LinkedHashMap<String, String>()
        val queue = ArrayDeque<PomDep>().apply { add(PomDep(spec.group, spec.artifact, spec.version)) }
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_ARTIFACTS) {
            val dep = queue.removeFirst()
            visited++
            val version = dep.version?.let(::plainVersion) ?: continue
            val current = versions[dep.id]
            if (current != null && compareVersions(current, version) >= 0) continue
            versions[dep.id] = version
            val pom = fetchFromEither("${dep.group.replace('.', '/')}/${dep.artifact}/$version/${dep.artifact}-$version.pom")
                ?.toString(Charsets.UTF_8) ?: continue
            val managed = Pom.managed(pom)
            Pom.dependencies(pom)
                .filter { it.scope == "compile" || it.scope == "runtime" }
                .filter { !it.optional }
                .forEach { child ->
                    val v = child.version ?: managed[child.id] ?: return@forEach
                    queue += child.copy(version = v)
                }
        }
        if (visited >= MAX_ARTIFACTS) notes += "stopped at $MAX_ARTIFACTS artifacts; the rest is in the exported project"
        return versions.map { (id, v) -> "$id:$v" }
    }

    companion object {
        const val CENTRAL = "https://repo1.maven.org/maven2/"
        const val GOOGLE = "https://dl.google.com/android/maven2/"
        const val MAX_ARTIFACTS = 40

        /** `[1.6.11]` and `[1.0,2.0)` are ranges; the left bound is the version a POM can be read at */
        fun plainVersion(raw: String): String? {
            val v = raw.trim()
            if (!v.startsWith("[") && !v.startsWith("(")) return v
            val inner = v.drop(1).dropLast(1).substringBefore(',').trim()
            return inner.takeIf { it.isNotEmpty() && it != ")" && it != "]" }
        }

        /**
         * `3.0.10` is newer than `3.0.4` — numbers are compared as numbers. And `2.0.0` is newer
         * than `2.0.0-rc1`: a release beats its own pre-release.
         */
        fun compareVersions(a: String, b: String): Int {
            fun split(v: String): Pair<List<Int>, String> {
                val core = v.substringBefore('-').substringBefore('+')
                val qualifier = v.substringAfter('-', "").substringBefore('+')
                return core.split('.').map { it.toIntOrNull() ?: 0 } to qualifier
            }
            val (na, qa) = split(a)
            val (nb, qb) = split(b)
            for (i in 0 until maxOf(na.size, nb.size)) {
                val x = na.getOrNull(i) ?: 0
                val y = nb.getOrNull(i) ?: 0
                if (x != y) return x - y
            }
            return when {
                qa == qb -> 0
                qa.isEmpty() -> 1
                qb.isEmpty() -> -1
                else -> qa.compareTo(qb)
            }
        }

        private fun httpGet(url: String): ByteArray? {
            repeat(2) { attempt ->
                try {
                    val c = (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 15_000
                        readTimeout = 60_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "BannaaStudio/1.18 (Android)")
                    }
                    val code = c.responseCode
                    if (code in 200..299) return c.inputStream.use { it.readBytes() }
                    c.disconnect()
                    if (code != 429 && code != 503) return null
                    Thread.sleep(400L * (attempt + 1))
                } catch (t: Throwable) {
                    Thread.sleep(300L)
                }
            }
            return null
        }
    }
}
