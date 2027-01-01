package ai.m3ecanvas.data

import android.content.Context
import android.util.Base64
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.ThemeDoc
import ai.m3ecanvas.core.uid
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.Serializable

/* ---------- preferences ---------- */
@Serializable
data class ProjectMeta(
    val id: String,
    val title: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val edited: Boolean = false,
    val screens: Int = 0,
)

/** the library file, stamped with the format it was written in so an older one can be migrated */
@Serializable
data class ProjectIndex(val version: Int = 0, val projects: List<ProjectMeta> = emptyList())

/** one provider's own endpoint, model and key: switching providers never mixes their settings */
data class AiConfig(
    val baseUrl: String = "",
    val model: String = "",
    val key: String = "",
    /** Azure only: the api-version its deployment answers to */
    val apiVersion: String = "",
)

/** what every provider call shares: the sampling and the papers that travel with each request */
data class AiAdvanced(
    val temperature: Float = 0.7f,
    val maxTokens: Int = 4096,
    val timeoutSeconds: Int = 90,
    val stream: Boolean = false,
    val systemPrompt: String = "",
    /** how many extra attempts a dropped socket, a rate limit or a provider hiccup gets */
    val retries: Int = 1,
    /** asked instead when the chosen model is refused or the provider is busy */
    val fallbackModel: String = "",
)

data class AiSettings(
    val provider: String = "openai",
    val baseUrl: String = "https://api.openai.com/v1",
    val model: String = "gpt-5.6-luna",
    val key: String = "",
    /** Azure only: the api-version its deployment answers to */
    val apiVersion: String = "",
    val advanced: AiAdvanced = AiAdvanced(),
    /** every provider's saved endpoint/model/key, by provider key */
    val saved: Map<String, AiConfig> = emptyMap(),
    /** the models pinned in the picker, by provider key */
    val favorites: Map<String, List<String>> = emptyMap(),
) {
    fun configOf(providerKey: String): AiConfig =
        saved[providerKey] ?: AiConfig(baseUrl = "", model = "", key = "")

    /** the settings for another provider, carrying that provider's own saved values */
    fun forProvider(providerKey: String, defaultUrl: String, defaultModel: String): AiSettings {
        val c = saved[providerKey]
        return copy(
            provider = providerKey,
            baseUrl = c?.baseUrl?.takeIf { it.isNotBlank() } ?: defaultUrl,
            model = c?.model?.takeIf { it.isNotBlank() } ?: defaultModel,
            key = c?.key.orEmpty(),
            apiVersion = c?.apiVersion?.takeIf { it.isNotBlank() } ?: "",
        )
    }

    /** store what is on screen into its provider's slot */
    fun remember(): AiSettings = copy(saved = saved + (provider to AiConfig(baseUrl, model, key, apiVersion)))

    fun favoritesOf(providerKey: String): List<String> = favorites[providerKey].orEmpty()

    fun toggleFavorite(modelId: String): AiSettings {
        val list = favoritesOf(provider)
        val next = if (modelId in list) list - modelId else list + modelId
        return copy(favorites = favorites + (provider to next))
    }

    /** whether this provider has everything a call needs */
    fun isConfigured(providerKey: String): Boolean {
        val c = if (providerKey == provider) AiConfig(baseUrl, model, key) else saved[providerKey]
        return c != null && c.baseUrl.isNotBlank() && c.model.isNotBlank()
    }
}

/** everything a build needs, kept with the settings so the next build opens the same way */
data class BuildSettings(
    val packageName: String = "",
    val versionName: String = "1.0",
    val versionCode: Int = 1,
    val orientation: String = "",
    val keyAlias: String = "",
    val iconMark: String = "GearLayers",
    val kind: String = "apk",
    val variant: String = "debug",
    /** the design and its pictures travel sealed, and the built app checks itself before it draws */
    val protect: Boolean = true,
    /** "signature" (the key is stretched from the signing certificate) or "embedded" */
    val keySource: String = "signature",
    /** "log", "silent" or "crash" — what the built app does when it finds itself changed */
    val onTamper: String = "log",
)

data class AppSettings(
    val language: String = "system",
    val themePaletteKey: String = "purple",
    /** "system", "light" or "dark": the brightness the app itself is drawn in */
    val darkMode: String = "system",
    /** "standard", "medium" or "high" */
    val contrast: String = "standard",
    val dynamicColor: Boolean = false,
    val ai: AiSettings = AiSettings(),
    val build: BuildSettings = BuildSettings(),
)

/**
 * Stores the settings and the projects in the app's private files. The AI key is sealed with
 * an AES-GCM key that lives in the Android keystore and never leaves the device.
 */
class Store(context: Context) {

    private val prefs = context.getSharedPreferences("m3e", Context.MODE_PRIVATE)

    /* ---------- past conversations: words only, never keys or designs ---------- */

    /** one saved conversation: its first question as a title, and its turns in order */
    data class ArchivedChat(val id: String, val title: String, val at: Long, val turns: List<Pair<String, String>>)

    fun archiveChat(turns: List<Pair<String, String>>) {
        if (turns.none { it.first == "user" }) return
        val list = archivedChats().toMutableList()
        val title = turns.first { it.first == "user" }.second.lineSequence().firstOrNull()?.take(80).orEmpty()
        list.add(0, ArchivedChat("c" + System.currentTimeMillis(), title, System.currentTimeMillis(), turns))
        val kept = list.take(20)
        val arr = org.json.JSONArray()
        kept.forEach { c ->
            val turnsArr = org.json.JSONArray()
            c.turns.forEach { (role, text) -> turnsArr.put(org.json.JSONObject().put("r", role).put("t", text)) }
            arr.put(
                org.json.JSONObject().put("id", c.id).put("title", c.title).put("at", c.at).put("turns", turnsArr),
            )
        }
        prefs.edit().putString("ai.archive", arr.toString()).apply()
    }

    fun archivedChats(): List<ArchivedChat> {
        val raw = prefs.getString("ai.archive", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val turns = o.optJSONArray("turns") ?: org.json.JSONArray()
                ArchivedChat(
                    o.optString("id"),
                    o.optString("title"),
                    o.optLong("at"),
                    (0 until turns.length()).mapNotNull { j ->
                        val t = turns.optJSONObject(j) ?: return@mapNotNull null
                        t.optString("r") to t.optString("t")
                    },
                )
            }
        }.getOrDefault(emptyList())
    }

    fun deleteArchivedChat(id: String) {
        val kept = archivedChats().filterNot { it.id == id }
        val arr = org.json.JSONArray()
        kept.forEach { c ->
            val turnsArr = org.json.JSONArray()
            c.turns.forEach { (role, text) -> turnsArr.put(org.json.JSONObject().put("r", role).put("t", text)) }
            arr.put(org.json.JSONObject().put("id", c.id).put("title", c.title).put("at", c.at).put("turns", turnsArr))
        }
        prefs.edit().putString("ai.archive", arr.toString()).apply()
    }
    private val dir = context.filesDir
    private val projectsDir = java.io.File(dir, "projects").apply { mkdirs() }
    private val backupsDir = java.io.File(dir, "backups").apply { mkdirs() }
    val buildsDir = java.io.File(dir, "builds").apply { mkdirs() }
    private val crypto = KeyCrypto()

    companion object {
        /** bump when a stored file changes shape; [index] migrates anything older */
        const val SCHEMA = 1
        const val BACKUPS_KEPT = 5
        private const val BACKUP_EVERY_MS = 60_000L
    }

    /* ---------- settings ---------- */
    fun settings(): AppSettings = AppSettings(
        language = prefs.getString("lang", "system") ?: "system",
        themePaletteKey = prefs.getString("palette", "purple") ?: "purple",
        /* the boolean an older build wrote meant "follow the system" when it was true */
        darkMode = prefs.getString("darkMode", null)
            ?: if (prefs.getBoolean("followSystemDark", true)) "system" else "light",
        contrast = prefs.getString("contrast", "standard") ?: "standard",
        dynamicColor = prefs.getBoolean("dynamic", false),
        ai = AiSettings(
            provider = prefs.getString("ai.provider", "openai") ?: "openai",
            baseUrl = prefs.getString("ai.baseUrl", "https://api.openai.com/v1") ?: "https://api.openai.com/v1",
            model = prefs.getString("ai.model", "gpt-5.6-luna") ?: "gpt-5.6-luna",
            key = crypto.open(prefs.getString("ai.key", "") ?: ""),
            apiVersion = prefs.getString("ai.apiVersion", "") ?: "",
            advanced = AiAdvanced(
                temperature = prefs.getFloat("ai.temperature", 0.7f),
                maxTokens = prefs.getInt("ai.maxTokens", 4096),
                timeoutSeconds = prefs.getInt("ai.timeout", 90),
                stream = prefs.getBoolean("ai.stream", false),
                systemPrompt = prefs.getString("ai.system", "") ?: "",
                retries = prefs.getInt("ai.retries", 1),
                fallbackModel = prefs.getString("ai.fallback", "") ?: "",
            ),
            saved = savedAiConfigs(),
            favorites = savedFavorites(),
        ),
        build = BuildSettings(
            packageName = prefs.getString("build.package", "") ?: "",
            versionName = prefs.getString("build.versionName", "1.0") ?: "1.0",
            versionCode = prefs.getInt("build.versionCode", 1),
            orientation = prefs.getString("build.orientation", "") ?: "",
            keyAlias = prefs.getString("build.keyAlias", "") ?: "",
            iconMark = prefs.getString("build.iconMark", "GearLayers") ?: "GearLayers",
            kind = prefs.getString("build.kind", "apk") ?: "apk",
            variant = prefs.getString("build.variant", "debug") ?: "debug",
            protect = prefs.getBoolean("build.protect", true),
            keySource = prefs.getString("build.keySource", "signature") ?: "signature",
            onTamper = prefs.getString("build.onTamper", "log") ?: "log",
        ),
    )

    fun saveSettings(s: AppSettings) {
        prefs.edit().apply {
            putString("lang", s.language)
            putString("palette", s.themePaletteKey)
            putString("darkMode", s.darkMode)
            putString("contrast", s.contrast)
            putBoolean("dynamic", s.dynamicColor)
            putString("ai.provider", s.ai.provider)
            putString("ai.baseUrl", s.ai.baseUrl)
            putString("ai.model", s.ai.model)
            putString("ai.key", crypto.seal(s.ai.key))
            putString("ai.apiVersion", s.ai.apiVersion)
            putFloat("ai.temperature", s.ai.advanced.temperature)
            putInt("ai.maxTokens", s.ai.advanced.maxTokens)
            putInt("ai.timeout", s.ai.advanced.timeoutSeconds)
            putBoolean("ai.stream", s.ai.advanced.stream)
            putString("ai.system", s.ai.advanced.systemPrompt)
            putInt("ai.retries", s.ai.advanced.retries)
            putString("ai.fallback", s.ai.advanced.fallbackModel)
            s.ai.saved.forEach { (key, c) ->
                putString("ai.$key.baseUrl", c.baseUrl)
                putString("ai.$key.model", c.model)
                putString("ai.$key.key", crypto.seal(c.key))
                putString("ai.$key.apiVersion", c.apiVersion)
            }
            s.ai.favorites.forEach { (key, list) -> putString("ai.$key.favorites", list.joinToString("\n")) }
            putString("build.package", s.build.packageName)
            putString("build.versionName", s.build.versionName)
            putInt("build.versionCode", s.build.versionCode)
            putString("build.orientation", s.build.orientation)
            putString("build.keyAlias", s.build.keyAlias)
            putString("build.iconMark", s.build.iconMark)
            putString("build.kind", s.build.kind)
            putString("build.variant", s.build.variant)
            putBoolean("build.protect", s.build.protect)
            putString("build.keySource", s.build.keySource)
            putString("build.onTamper", s.build.onTamper)
        }.apply()
    }

    /** every provider slot that was ever written, read back with its key unsealed */
    private fun savedAiConfigs(): Map<String, AiConfig> {
        val out = mutableMapOf<String, AiConfig>()
        prefs.all.forEach { (k, v) ->
            if (!k.startsWith("ai.") || !k.endsWith(".baseUrl")) return@forEach
            val key = k.removePrefix("ai.").removeSuffix(".baseUrl")
            val url = (v as? String).orEmpty()
            val model = prefs.getString("ai.$key.model", "").orEmpty()
            val sealed = prefs.getString("ai.$key.key", "").orEmpty()
            val apiVersion = prefs.getString("ai.$key.apiVersion", "").orEmpty()
            if (url.isBlank() && model.isBlank() && sealed.isBlank()) return@forEach
            out[key] = AiConfig(url, model, crypto.open(sealed), apiVersion)
        }
        return out
    }

    private fun savedFavorites(): Map<String, List<String>> {
        val out = mutableMapOf<String, List<String>>()
        prefs.all.forEach { (k, v) ->
            if (!k.startsWith("ai.") || !k.endsWith(".favorites")) return@forEach
            val key = k.removePrefix("ai.").removeSuffix(".favorites")
            val list = (v as? String).orEmpty().split("\n").filter { it.isNotBlank() }
            if (list.isNotEmpty()) out[key] = list
        }
        return out
    }

    /* ---------- MCP servers ---------- */
    private val mcpJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** the servers the person added, with every secret unsealed again */
    fun mcpServers(): List<McpServer> {
        val raw = prefs.getString("mcp.servers", "[]") ?: "[]"
        val list = runCatching {
            mcpJson.decodeFromString(kotlinx.serialization.builtins.ListSerializer(McpServer.serializer()), raw)
        }.getOrDefault(emptyList())
        return list.map { it.copy(bearer = crypto.open(it.bearer), accessToken = crypto.open(it.accessToken), refreshToken = crypto.open(it.refreshToken)) }
    }

    fun saveMcpServers(list: List<McpServer>) {
        val sealed = list.map { it.copy(bearer = crypto.seal(it.bearer), accessToken = crypto.seal(it.accessToken), refreshToken = crypto.seal(it.refreshToken)) }
        prefs.edit().putString("mcp.servers", mcpJson.encodeToString(kotlinx.serialization.builtins.ListSerializer(McpServer.serializer()), sealed)).apply()
    }

    fun appLang(): Lang = when (prefs.getString("lang", "system")) {
        "en" -> Lang.En
        "ar" -> Lang.Ar
        else -> if (java.util.Locale.getDefault().language == "ar") Lang.Ar else Lang.En
    }

    fun appPalette(): Palette {
        val key = prefs.getString("palette", "purple") ?: "purple"
        val s = settings()
        return if (key == "custom") Palettes.PURPLE else Palettes.byKey(key)
    }

    /* ---------- projects ---------- */
    private val indexFile get() = java.io.File(projectsDir, "index.json")
    private fun docFile(id: String) = java.io.File(projectsDir, "$id.json")

    /** the format this build writes; an older index is migrated on read */
    /* the library file is read once and kept until something writes it: the list screen asks often */
    private var indexCache: ProjectIndex? = null
    private var indexStamp: String? = null

    /* size as well as time: two writes inside one clock tick must not look like the same file */
    private fun stampOf(): String = if (indexFile.exists()) "${indexFile.lastModified()}:${indexFile.length()}" else "none"

    fun index(): ProjectIndex {
        val stamp = stampOf()
        indexCache?.let { if (stamp == indexStamp) return it }
        if (!indexFile.exists()) return ProjectIndex(SCHEMA)
        val raw = runCatching { indexFile.readText() }.getOrNull() ?: return ProjectIndex(SCHEMA)
        val parsed = runCatching { DocJson.decodeFromString<ProjectIndex>(raw) }.getOrNull()
            ?: return ProjectIndex(SCHEMA)
        if (parsed.version >= SCHEMA) {
            indexCache = parsed
            indexStamp = stamp
            return parsed
        }
        /* keep the file exactly as it was before anything is written back */
        runCatching { backup(indexFile, "index") }
        val migrated = parsed.copy(version = SCHEMA)
        runCatching { writeIndex(migrated) }
        return migrated
    }

    private fun writeIndex(index: ProjectIndex) {
        indexFile.writeText(DocJson.encodeToString(ProjectIndex.serializer(), index.copy(version = SCHEMA)))
        indexCache = index.copy(version = SCHEMA)
        indexStamp = stampOf()
    }

    fun metas(): List<ProjectMeta> = index().projects.sortedByDescending { it.updatedAt }

    fun meta(id: String): ProjectMeta? = index().projects.firstOrNull { it.id == id }

    /**
     * A project's document. A file that no longer decodes is not thrown away: the newest backup is
     * read instead and [lastRecovery] says which project came back from one.
     */
    fun doc(id: String): Doc? {
        val direct = readDoc(docFile(id))
        if (direct != null) return direct
        val restored = backupsOf(id).firstNotNullOfOrNull { readDoc(it) } ?: return null
        lastRecovery = id
        return restored
    }

    /** set when [doc] had to fall back to a backup, so the screen can say so once */
    var lastRecovery: String? = null

    private fun readDoc(f: java.io.File): Doc? = runCatching {
        if (f.exists()) DocJson.decodeFromString<Doc>(f.readText()) else null
    }.getOrNull()

    /** how many documents this store has written: the coalescing test counts them */
    var saves: Int = 0
        private set

    fun save(meta: ProjectMeta, doc: Doc, edited: Boolean = true): ProjectMeta {
        saves++
        val stamped = meta.copy(
            title = doc.title.trim(),
            screens = doc.frames.size,
            updatedAt = System.currentTimeMillis(),
            edited = edited || meta.edited,
        )
        backup(docFile(meta.id), meta.id)
        docFile(meta.id).writeText(DocJson.encodeToString(Doc.serializer(), doc))
        val rest = index().projects.filterNot { it.id == meta.id }
        writeIndex(ProjectIndex(SCHEMA, rest + stamped))
        return stamped
    }

    fun create(doc: Doc, title: String = doc.title): ProjectMeta {
        val now = System.currentTimeMillis()
        val meta = ProjectMeta(uid(), title, now, now, false, doc.frames.size)
        return save(meta, doc.copy(title = title), edited = false)
    }

    fun remove(id: String) {
        /* the file goes to the backups before it goes away, so a mistaken delete is recoverable */
        backup(docFile(id), id, minAgeMs = 0)
        docFile(id).delete()
        writeIndex(ProjectIndex(SCHEMA, index().projects.filterNot { it.id == id }))
    }

    fun duplicate(id: String, copyOf: String): ProjectMeta? {
        val meta = meta(id) ?: return null
        val doc = doc(id) ?: return null
        val now = System.currentTimeMillis()
        val name = if (meta.title.isBlank()) copyOf else "$copyOf ${meta.title}"
        val copy = ProjectMeta(uid(), name, now, now, true, doc.frames.size)
        docFile(copy.id).writeText(DocJson.encodeToString(Doc.serializer(), doc.copy(title = name)))
        writeIndex(ProjectIndex(SCHEMA, index().projects + copy))
        return copy
    }

    /** the folder a project's files live in, so the editor and the build see the same tree */
    fun workspace(id: String): ProjectFiles =
        ProjectFiles(java.io.File(java.io.File(dir, "workspaces"), id))

    /* ---------- backups ---------- */
    private fun backupsOf(id: String): List<java.io.File> =
        backupsDir.listFiles { _, name -> name.startsWith("$id-") && name.endsWith(".json") }
            ?.sortedByDescending { it.name }
            ?: emptyList()

    /** copies a file into backups/, keeping the newest few for that id */
    private fun backup(f: java.io.File, id: String, minAgeMs: Long = BACKUP_EVERY_MS) {
        if (!f.exists() || f.length() == 0L) return
        runCatching {
            val newest = backupsOf(id).firstOrNull()
            /* a burst of edits (dragging writes once per frame) earns one snapshot, not hundreds */
            if (newest != null && System.currentTimeMillis() - newest.lastModified() < minAgeMs) return
            f.copyTo(java.io.File(backupsDir, "$id-${System.currentTimeMillis()}.json"), overwrite = true)
            backupsOf(id).drop(BACKUPS_KEPT).forEach { it.delete() }
        }
    }

    /** a project with everything in it: its document and every file its workspace holds */
    fun bundleOf(id: String): ProjectBundle? {
        val doc = doc(id) ?: return null
        val files = workspace(id).readAll()
        return ProjectBundle(doc, files, doc.title.ifBlank { meta(id)?.title.orEmpty() })
    }

    /**
     * Puts a bundle back on this device exactly as it left: same ids, same coordinates, same files.
     * A copy is what gets stored, so importing the same package twice gives two projects, not one
     * overwritten.
     */
    fun importBundle(bundle: ProjectBundle, title: String = bundle.title): ProjectMeta {
        val name = title.ifBlank { bundle.doc.title }.ifBlank { "Imported project" }
        val doc = bundle.doc.copy(title = name)
        val created = create(doc, name)
        if (bundle.files.isNotEmpty()) workspace(created.id).writeAll(bundle.files)
        return created
    }

}

/** AES-GCM over the Android keystore: the encryption key cannot be read out of the device */
class KeyCrypto {
    private val alias = "m3e.ai.key.v1"
    private val transformation = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        gen.init(
            android.security.keystore.KeyGenParameterSpec.Builder(alias, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun seal(plain: String): String {
        if (plain.isBlank()) return ""
        return try {
            val cipher = Cipher.getInstance(transformation).apply { init(Cipher.ENCRYPT_MODE, key()) }
            val iv = cipher.iv
            val body = cipher.doFinal(plain.toByteArray())
            Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(body, Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }

    fun open(sealed: String): String {
        if (sealed.isBlank()) return ""
        return try {
            val (ivPart, bodyPart) = sealed.split(":", limit = 2)
            val cipher = Cipher.getInstance(transformation).apply {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(ivPart, Base64.NO_WRAP)))
            }
            String(cipher.doFinal(Base64.decode(bodyPart, Base64.NO_WRAP)))
        } catch (e: Exception) {
            ""
        }
    }
}

/** the project a new document starts as: one empty phone screen */
fun blankDoc(theme: Theme = Theme.DEFAULT) = Doc(
    frames = listOf(ai.m3ecanvas.core.Frame(id = uid(), name = "Home", x = 0, y = 0)),
    paletteKey = "purple",
    title = "",
    theme = ThemeDoc.of(theme),
)
