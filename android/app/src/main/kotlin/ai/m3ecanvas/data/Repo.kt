package ai.m3ecanvas.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** one artifact a person can add: where it comes from, what it is, and how big it is */
data class RepoLibrary(
    val group: String,
    val artifact: String,
    val version: String,
    val latest: String,
    val source: Source,
    val category: String,
    val sizeBytes: Long? = null,
) {
    val coordinate: String get() = "$group:$artifact:$version"
    val id: String get() = "$group:$artifact"

    enum class Source { Google, Central }

    companion object {
        fun fromCoordinate(text: String): RepoLibrary? {
            val parts = text.split(":")
            if (parts.size != 3 || parts.any { it.isBlank() }) return null
            return RepoLibrary(parts[0], parts[1], parts[2], parts[2], Source.Central, "")
        }
    }
}

/**
 * Two repositories, two shapes.
 *
 * Maven Central answers a query with JSON. Google's Maven answers nothing: it publishes a master
 * index of groups and one index per group, so a search means reading the group list, keeping the
 * groups whose name looks like the query, and reading those indexes. Both are read here and turned
 * into the same [RepoLibrary], because the screen should not care where a row came from.
 */
class Repo(
    private val timeoutMs: Int = 12_000,
    private val fetch: (String) -> String? = { url -> httpGet(url) },
) {

    /* ---------- Google Maven ---------- */

    fun googleGroups(): List<String> {
        val xml = fetch(GOOGLE + "master-index.xml") ?: return emptyList()
        return parseGoogleMaster(xml)
    }

    /** group index files are tiny and cache for the life of the screen */
    private val groupCache = HashMap<String, List<String>>()

    fun googleArtifacts(group: String): List<String> {
        groupCache[group]?.let { return it }
        val xml = fetch(GOOGLE + group.replace('.', '/') + "/group-index.xml") ?: return emptyList()
        val names = parseGoogleGroup(xml)
        groupCache[group] = names
        return names
    }

    fun searchGoogle(query: String, limit: Int = 20): List<RepoLibrary> {
        val groups = googleGroups()
        val candidates = if (query.isBlank()) {
            groups.filter { it in CURATED_GROUPS }
        } else {
            val q = query.lowercase()
            groups.filter { g ->
                val tail = g.substringAfterLast('.')
                g.lowercase().contains(q) || tail.contains(q)
            }
        }
        val out = ArrayList<RepoLibrary>()
        for (group in candidates.take(24)) {
            for (artifact in googleArtifacts(group)) {
                val a = artifact.substringBefore('(')
                if (query.isNotBlank() && !a.lowercase().contains(query.lowercase()) && !group.lowercase().contains(query.lowercase())) continue
                out += RepoLibrary(group, a, "", "", RepoLibrary.Source.Google, categoryOf(group, a))
                if (out.size >= limit) return out
            }
        }
        return out
    }

    /* ---------- Maven Central ---------- */

    fun searchCentral(query: String, limit: Int = 20): List<RepoLibrary> {
        val url = CENTRAL_SEARCH + "?q=" + java.net.URLEncoder.encode(query, "UTF-8") +
            "&rows=$limit&wt=json"
        val body = fetch(url) ?: return emptyList()
        return parseCentral(body)
    }

    /** the version list for one artifact, newest first */
    fun versions(lib: RepoLibrary): List<String> {
        val body = fetch(CENTRAL_SEARCH + "?q=g:%22${lib.group}%22+AND+a:%22${lib.artifact}%22&core=gav&rows=12&wt=json")
            ?: return emptyList()
        return parseVersions(body)
    }

    /** the bytes of the artifact itself, so a card can say how big it is before downloading */
    fun sizeOf(lib: RepoLibrary): Long? = try {
        val url = artifactUrl(lib)
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
        }
        val len = c.getHeaderField("Content-Length")?.toLongOrNull()
        c.disconnect()
        len
    } catch (t: Throwable) {
        null
    }

    fun artifactUrl(lib: RepoLibrary): String {
        val base = if (lib.source == RepoLibrary.Source.Google) GOOGLE else CENTRAL
        val ext = if (lib.artifact.startsWith("compose") || true) "aar" else "jar"
        return base + lib.group.replace('.', '/') + "/" + lib.artifact + "/" + lib.version +
            "/" + lib.artifact + "-" + lib.version + "." + ext
    }

    companion object {
        const val GOOGLE = "https://dl.google.com/android/maven2/"
        const val CENTRAL = "https://repo1.maven.org/maven2/"
        const val CENTRAL_SEARCH = "https://search.maven.org/solrsearch/select"

        /** the groups a browsing person almost always wants, in the order the screen shows them */
        val CURATED_GROUPS = listOf(
            "androidx.compose.ui", "androidx.compose.material3", "androidx.compose.foundation",
            "androidx.core", "androidx.activity", "androidx.lifecycle", "androidx.navigation",
            "androidx.room", "com.google.android.material", "com.google.firebase",
            "com.google.android.gms", "io.coil-kt", "io.coil-kt.coil3",
        )

        private val CATEGORIES = mapOf(
            "coil" to "images", "glide" to "images", "picasso" to "images",
            "retrofit" to "network", "okhttp" to "network", "ktor" to "network",
            "room" to "database", "sqldelight" to "database", "objectbox" to "database",
            "ads" to "ads", "firebase" to "analytics", "crashlytics" to "analytics",
            "maps" to "maps", "compose" to "ui", "material" to "ui", "navigation" to "ui",
            "hilt" to "di", "koin" to "di", "dagger" to "di",
            "chart" to "charts", "mpandroidchart" to "charts", "vico" to "charts",
        )

        fun categoryOf(group: String, artifact: String): String {
            val hay = (group + "." + artifact).lowercase()
            return CATEGORIES.entries.firstOrNull { hay.contains(it.key) }?.value ?: "other"
        }

        /**
         * `master-index.xml` is one element per group and nothing inside it:
         *   <master-index><androidx.core /><io.coil-kt.coil3 /></master-index>
         */
        fun parseGoogleMaster(xml: String): List<String> =
            Regex("<([\\w.\\-]+)\\s*/>").findAll(xml)
                .map { it.groupValues[1] }
                .filter { it != "metadata" && it != "master-index" }
                .toList()

        /**
         * A group index is the group as the root and one element per artifact, carrying its versions:
         *   <androidx.compose.material3><material3 versions="1.0.0,1.4.0">1.4.0</material3></androidx.compose.material3>
         * The artifact's newest version is the last one in the list, so it is kept in the row.
         */
        fun parseGoogleGroup(xml: String): List<String> {
            val artifacts = Regex("<([\\w.\\-]+)\\s+versions=\"([^\"]*)\"[^>]*>")
                .findAll(xml)
                .map { m ->
                    val name = m.groupValues[1]
                    val newest = m.groupValues[2].substringAfterLast(',')
                    if (newest.isBlank()) name else "$name($newest)"
                }
                .toList()
            if (artifacts.isNotEmpty()) return artifacts
            // an artifact without a version attribute still exists
            return Regex("<([\\w.\\-]+)\\s*/>").findAll(xml).map { it.groupValues[1] }.toList()
        }

        /** the Central answer: {response:{docs:[{g,a,latestVersion,versionCount}...]}} */
        fun parseCentral(body: String): List<RepoLibrary> = try {
            val docs = JSONObject(body).getJSONObject("response").getJSONArray("docs")
            (0 until docs.length()).mapNotNull { i ->
                val d = docs.getJSONObject(i)
                val g = d.optString("g"); val a = d.optString("a")
                if (g.isBlank() || a.isBlank()) return@mapNotNull null
                val latest = d.optString("latestVersion")
                RepoLibrary(g, a, latest, latest, RepoLibrary.Source.Central, categoryOf(g, a))
            }
        } catch (t: Throwable) {
            emptyList()
        }

        fun parseVersions(body: String): List<String> = try {
            val docs: JSONArray = JSONObject(body).getJSONObject("response").getJSONArray("docs")
            (0 until docs.length()).map { docs.getJSONObject(it).optString("v") }.filter { it.isNotBlank() }
        } catch (t: Throwable) {
            emptyList()
        }
    }
}

private fun httpGet(url: String): String? = try {
    val c = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", "BannaaStudio/1.17 (Android)")
        instanceFollowRedirects = true
    }
    if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else null
} catch (t: Throwable) {
    null
}
