package ai.m3ecanvas.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.LibConfig
import ai.m3ecanvas.core.LibEntry
import ai.m3ecanvas.core.LibField
import ai.m3ecanvas.core.LibRule
import ai.m3ecanvas.core.LibRules
import ai.m3ecanvas.core.LibraryManager
import ai.m3ecanvas.ui.screens.suggestedPackage
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.PHONE_H
import ai.m3ecanvas.core.PHONE_W
import ai.m3ecanvas.core.PHONE_MARGIN
import ai.m3ecanvas.core.ShapeAxis
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.ThemeDoc
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.makeItem
import ai.m3ecanvas.core.contrastKeyOf
import ai.m3ecanvas.core.contrastOf
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.core.pullInto
import ai.m3ecanvas.core.stringsOf
import ai.m3ecanvas.core.tidyFrame
import ai.m3ecanvas.core.uid
import ai.m3ecanvas.data.AiSettings
import ai.m3ecanvas.data.BuildSettings
import ai.m3ecanvas.data.ConnResult
import ai.m3ecanvas.data.AppSettings
import ai.m3ecanvas.data.ProjectMeta
import ai.m3ecanvas.data.Store
import ai.m3ecanvas.data.ToolCallCard
import ai.m3ecanvas.data.ToolSpec
import ai.m3ecanvas.data.McpClient
import ai.m3ecanvas.data.McpLogLine
import ai.m3ecanvas.data.McpPrompt
import ai.m3ecanvas.data.McpResource
import ai.m3ecanvas.data.McpServer
import ai.m3ecanvas.data.McpStatus
import ai.m3ecanvas.data.McpTool
import ai.m3ecanvas.data.blankDoc
import ai.m3ecanvas.core.AI_EDIT_GUIDE
import ai.m3ecanvas.core.AI_EXAMPLES
import ai.m3ecanvas.core.AI_GUIDE
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.DESKTOP_H
import ai.m3ecanvas.core.DESKTOP_W
import ai.m3ecanvas.core.isPhoneFrame
import ai.m3ecanvas.data.AiClient
import ai.m3ecanvas.data.ChatMessage
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ai.m3ecanvas.core.Rect
import ai.m3ecanvas.data.ChatStatus
import ai.m3ecanvas.data.DesignOps
import ai.m3ecanvas.data.ProviderError
import ai.m3ecanvas.data.ModelCompat

/** how long the document waits for the hand to stop before it is written */
private const val WRITE_SETTLE_MS = 80L

enum class Route { Welcome, Projects, Designer, Preview, Settings, Build, AiChat, Code, Libraries, Library, ProjectKind, Console }

class AppModel(val app: Application) : AndroidViewModel(app) {

    val store = Store(app)

    var route by mutableStateOf(Route.Projects)
        private set

    var settings by mutableStateOf(store.settings())
        private set

    var metas by mutableStateOf(listOf<ProjectMeta>())
        private set

    var meta by mutableStateOf<ProjectMeta?>(null)
        private set

    var doc by mutableStateOf<Doc?>(null)
        private set

    /** the design before the last change, so undo and redo step through edits */
    private val undoStack = ArrayDeque<Doc>()
    private val redoStack = ArrayDeque<Doc>()

    var favorites by mutableStateOf(listOf(Kind.Chip, Kind.Card, Kind.ListItem))
        private set

    var selectedFrameId by mutableStateOf<String?>(null)

    /** what was sent, what came back and what landed: the trail an edit is diagnosed from */
    var aiLog by mutableStateOf<List<String>>(emptyList())

    /** the same trail in logcat: adb logcat -s M3E-AI, on the device where the model really answers */
    fun aiTrace(line: String) {
        aiLog = (aiLog + line).takeLast(200)
        android.util.Log.d("M3E-AI", line)
    }
    var selectedPartId by mutableStateOf<String?>(null)
    /** the parts last put on the canvas, newest first: the panel offers them before the catalogue */
    var recentParts by mutableStateOf(listOf<Kind>())
        private set
    var favoritesVersion by mutableStateOf(0)

    var notice by mutableStateOf<String?>(null)
    var welcomeSeen by mutableStateOf(app.getSharedPreferences("m3e", 0).getBoolean("welcomeSeen", false))
        private set

    val strings get() = stringsOf(lang)

    val lang: Lang get() = Lang.of(if (settings.language == "system") store.appLang().code else settings.language)

    init {
        refresh()
        route = if (!welcomeSeen) Route.Welcome else Route.Projects
    }

    fun refresh() {
        metas = store.metas()
    }

    /** after any write: the cached copies of the library are older than the files now */
    private fun refreshAfterWrite() {
        forgetDocs()
        refresh()
    }

    /* a project's document is parsed once per revision: the library re-reads every card otherwise */
    private val docCache = mutableMapOf<String, Pair<Long, Doc>>()

    fun docFor(id: String, updatedAt: Long): Doc? = synchronized(docCache) {
        docCache[id]?.takeIf { it.first == updatedAt }?.second
    } ?: store.doc(id)?.also { loaded ->
        synchronized(docCache) { docCache[id] = updatedAt to loaded }
    }

    fun forgetDocs() {
        synchronized(docCache) { docCache.clear() }
    }

    /* ---------- navigation ---------- */
    fun go(r: Route) {
        route = r
        if (r == Route.Projects) refresh()
    }

    /** the designer's exit: the work is written down before the library appears */
    fun exitToProjects() {
        persist()
        flushWrites()
        go(Route.Projects)
    }

    fun finishWelcome() {
        welcomeSeen = true
        getApplication<Application>().getSharedPreferences("m3e", 0).edit().putBoolean("welcomeSeen", true).apply()
        route = Route.Projects
    }

    /**
     * The editor and the designer always have a project to work on: a door that leads somewhere must
     * not bounce back to the library, so one is made when the library is empty.
     */
    private fun ensureProject(): Boolean {
        if (doc != null) return true
        val m = store.create(blankDoc(), strings.untitledProject)
        refresh()
        open(m.id)
        return doc != null
    }

    /** the editor is reached through the choice of what is being built, not around it */
    fun openCode() {
        route = Route.ProjectKind
    }

    /** the project's own tree as a zip, so a source kind can be built where a compiler exists */
    fun exportCodeProject(): java.io.File? = runCatching { workspace()?.zip() }.getOrNull()

    /** straight to the editor for the project in hand, without choosing a kind again */
    fun openExistingCode() {
        if (ensureProject()) route = Route.Code
    }

    /** the kind chosen for the code project, and the file its editor should open first */
    var codeKind by mutableStateOf<ai.m3ecanvas.data.ProjectKind?>(null)
    var codeEntry by mutableStateOf<String?>(null)

    /**
     * Writes a whole project for the chosen kind and opens its entry file. The files are real files
     * in the project's own workspace, so the editor, the build and the export all see the same tree.
     */
    fun createCodeProject(
        kind: ai.m3ecanvas.data.ProjectKind,
        name: String,
        pkg: String,
        minSdk: Int,
    ): Boolean {
        val title = name.ifBlank { strings.untitledProject }
        val m = store.create(blankDoc(), title)
        refresh()
        open(m.id)
        val ws = workspace() ?: return false
        val files = ai.m3ecanvas.data.ProjectKinds.files(kind, title, pkg, minSdk)
        val all = files.associate { it.path to it.text.toByteArray() } +
            (ai.m3ecanvas.data.ProjectKinds.KIND_FILE to ai.m3ecanvas.data.ProjectKinds.kindFile(kind, title, pkg).toByteArray())
        val written = ws.writeAll(all)
        if (written == 0) return false
        codeKind = kind
        codeEntry = ai.m3ecanvas.data.ProjectKinds.entry(kind, pkg)
        route = Route.Code
        return true
    }

    fun openDesigner() {
        if (ensureProject()) route = Route.Designer
    }

    /** the open project's file folder; the editor and the build read the same tree */
    fun workspace(): ai.m3ecanvas.data.ProjectFiles? = meta?.id?.let { store.workspace(it) }

    /* ---------- settings ---------- */
    fun updateSettings(block: (AppSettings) -> AppSettings) {
        val before = settings
        val next = block(before)
        if (next == before) return
        settings = next
        store.saveSettings(next)
        if (before.themePaletteKey != next.themePaletteKey || before.darkMode != next.darkMode ||
            before.contrast != next.contrast || before.dynamicColor != next.dynamicColor
        ) {
            mirrorAppearanceIntoDoc(next)
        }
    }

    /**
     * The palette, the brightness, the contrast and the dynamic colour are one choice, not two.
     * The settings own it; the open project follows, so the canvas, its miniatures and the
     * interface can never show different appearances.
     */
    private fun mirrorAppearanceIntoDoc(s: AppSettings) {
        val dark = s.darkMode == "dark"
        val both = s.darkMode == "system"
        val contrast = contrastOf(s.contrast)
        edit(record = false) { d ->
            val current = d.themeOrDefault
            val themed = current.copy(dark = dark, bothModes = both, contrast = contrast)
            if (d.paletteKey == s.themePaletteKey && d.dynamicColor == s.dynamicColor && themed == current) d
            else d.copy(paletteKey = s.themePaletteKey, dynamicColor = s.dynamicColor, theme = ThemeDoc.of(themed))
        }
    }

    /** the same choice made from the designer's theme panel: the settings take it up */
    private fun mirrorAppearanceIntoSettings(paletteKey: String? = null, theme: Theme? = null, dynamic: Boolean? = null) {
        val next = settings.copy(
            themePaletteKey = paletteKey ?: settings.themePaletteKey,
            darkMode = theme?.let { if (it.bothModes) "system" else if (it.dark) "dark" else "light" }
                ?: settings.darkMode,
            contrast = theme?.let { contrastKeyOf(it.contrast) } ?: settings.contrast,
            dynamicColor = dynamic ?: settings.dynamicColor,
        )
        if (next == settings) return
        settings = next
        store.saveSettings(next)
    }

    fun setLanguage(code: String) = updateSettings { it.copy(language = code) }

    fun setAi(ai: AiSettings) = updateSettings { it.copy(ai = ai) }

    /* ---------- MCP: the servers, their health, what they offer, and the log ---------- */
    var mcpServers by mutableStateOf(store.mcpServers())
        private set

    var mcpStatus by mutableStateOf<Map<String, McpStatus>>(emptyMap())
        private set

    var mcpTools by mutableStateOf<Map<String, List<McpTool>>>(emptyMap())
        private set

    var mcpResources by mutableStateOf<Map<String, List<McpResource>>>(emptyMap())
        private set

    var mcpPrompts by mutableStateOf<Map<String, List<McpPrompt>>>(emptyMap())
        private set

    var mcpLog by mutableStateOf(listOf<McpLogLine>())
        private set

    private val mcpClients = mutableMapOf<String, McpClient>()

    fun saveServer(server: McpServer) {
        val list = if (mcpServers.any { it.id == server.id }) {
            mcpServers.map { if (it.id == server.id) server else it }
        } else {
            mcpServers + server
        }
        mcpServers = list
        store.saveMcpServers(list)
        mcpClients.remove(server.id)?.close()
        mcpStatus = mcpStatus - server.id
        if (server.enabled) connectServer(server.id)
    }

    fun deleteServer(id: String) {
        mcpClients.remove(id)?.close()
        val list = mcpServers.filterNot { it.id == id }
        mcpServers = list
        store.saveMcpServers(list)
        mcpStatus = mcpStatus - id
        mcpTools = mcpTools - id
        mcpResources = mcpResources - id
        mcpPrompts = mcpPrompts - id
    }

    /** connect now, and try again a few times if the server is not up yet */
    fun connectServer(id: String) {
        val server = mcpServers.firstOrNull { it.id == id } ?: return
        mcpStatus = mcpStatus + (id to McpStatus.Connecting)
        viewModelScope.launch {
            var attempt = 0
            while (attempt < 3) {
                val client = McpClient(server, appVersion())
                mcpClients[id]?.close()
                mcpClients[id] = client
                try {
                    val ready = client.connect()
                    mcpTools = mcpTools + (id to client.tools())
                    mcpResources = mcpResources + (id to client.resources())
                    mcpPrompts = mcpPrompts + (id to client.prompts())
                    mcpStatus = mcpStatus + (id to ready)
                    return@launch
                } catch (e: Exception) {
                    attempt++
                    mcpStatus = mcpStatus + (id to McpStatus.Failed(e.message ?: e::class.java.simpleName))
                    if (attempt < 3) kotlinx.coroutines.delay(2_000L * attempt)
                }
            }
        }
    }

    fun disconnectServer(id: String) {
        mcpClients.remove(id)?.close()
        mcpStatus = mcpStatus + (id to McpStatus.Off)
    }

    /** turn one tool from "ask me" to "always allowed" and back */
    fun setToolAutoApprove(serverId: String, tool: String, allowed: Boolean) {
        val server = mcpServers.firstOrNull { it.id == serverId } ?: return
        val next = if (allowed) server.autoApprove + tool else server.autoApprove - tool
        saveServer(server.copy(autoApprove = next))
    }

    fun clearMcpLog() {
        mcpLog = emptyList()
    }

    /** one approved call: run it, log it, and hand the answer back to the conversation */
    fun runTool(serverId: String, tool: String, input: String) {
        val server = mcpServers.firstOrNull { it.id == serverId } ?: return
        viewModelScope.launch {
            val client = mcpClients[serverId] ?: McpClient(server, appVersion()).also { mcpClients[serverId] = it }
            val started = System.currentTimeMillis()
            val result = runCatching { client.callTool(tool, input) }
            val output = result.getOrElse { it.message ?: it::class.java.simpleName }
            mcpLog = (listOf(
                McpLogLine(started, server.name, tool, input, output, result.isSuccess),
            ) + mcpLog).take(200)
            chat = chat.map { m ->
                if (m.calls.none { it.serverId == serverId && it.tool == tool }) m else m.copy(
                    calls = m.calls.map { c ->
                        if (c.serverId == serverId && c.tool == tool) c.copy(output = output, running = false) else c
                    },
                )
            }
            if (result.isSuccess) sendChat(toolResultLine(server.name, tool, output))
        }
    }

    fun readResourceIntoChat(serverId: String, uri: String) {
        val server = mcpServers.firstOrNull { it.id == serverId } ?: return
        viewModelScope.launch {
            val client = mcpClients[serverId] ?: McpClient(server, appVersion()).also { mcpClients[serverId] = it }
            val started = System.currentTimeMillis()
            val result = runCatching { client.readResource(uri) }
            val text = result.getOrElse { it.message ?: "error" }
            mcpLog = (listOf(McpLogLine(started, server.name, "resource $uri", "", text, result.isSuccess)) + mcpLog).take(200)
            if (result.isSuccess) sendChat("Context from " + server.name + " (" + uri + "):\n" + text.take(4000))
        }
    }

    private fun appVersion(): String =
        runCatching { getApplication<Application>().packageManager.getPackageInfo(getApplication<Application>().packageName, 0).versionName }.getOrNull().orEmpty().ifBlank { "1.3.0" }

    fun setBuild(b: BuildSettings) = updateSettings { it.copy(build = b) }

    fun setPaletteKey(key: String) = updateSettings { it.copy(themePaletteKey = key) }

    fun setDarkMode(mode: String) = updateSettings { it.copy(darkMode = mode) }

    fun setContrast(key: String) = updateSettings { it.copy(contrast = key) }

    fun setDynamicColor(on: Boolean) = updateSettings { it.copy(dynamicColor = on) }

    fun toggleFavorite(k: Kind) {
        favorites = if (k in favorites) favorites - k else favorites + k
        favoritesVersion++
    }

    /* ---------- projects ---------- */
    fun open(id: String) {
        val m = store.meta(id) ?: return
        val loaded = store.doc(id) ?: blankDoc()
        /* a document that had to come back from a backup says so once, instead of quietly changing */
        if (store.lastRecovery == id) {
            store.lastRecovery = null
            notice = strings.restoredFromBackup
        }
        meta = m
        doc = loaded
        undoStack.clear(); redoStack.clear()
        selectedFrameId = loaded.frames.firstOrNull()?.id
        selectedPartId = null
        route = Route.Designer
    }

    /** a new project starts empty: one screen, and the person fills it */
    fun createNew() {
        val m = store.create(blankDoc(), strings.newProject)
        refresh()
        open(m.id)
    }


    fun duplicateProject(id: String) {
        store.duplicate(id, strings.copyOf)?.let { refreshAfterWrite() }
    }

    fun deleteProject(id: String) {
        store.remove(id)
        refresh()
        notice = strings.projectDeleted
    }

    /** code pasted into the import sheet: the same project the code was copied from */
    fun importText(text: String): Boolean = importBundle(ai.m3ecanvas.data.ProjectBundleCodec.readCode(text))

    /** a zip or a .bnaa the person picked, put back exactly as it was */
    fun importFile(bytes: ByteArray, name: String?): Boolean =
        importBundle(ai.m3ecanvas.data.ProjectBundleCodec.readAny(bytes, name))

    private fun importBundle(bundle: ai.m3ecanvas.data.ProjectBundle?): Boolean {
        if (bundle == null || (bundle.doc.frames.isEmpty() && bundle.doc.groups.isEmpty())) {
            notice = strings.importFailed
            return false
        }
        val m = store.importBundle(bundle)
        refresh()
        notice = strings.projectAdded
        open(m.id)
        return true
    }

    /** what leaves the device for a project: document plus every file it holds */
    fun bundleFor(id: String?): ai.m3ecanvas.data.ProjectBundle? = id?.let { store.bundleOf(it) }

    fun renameProject(id: String, name: String) {
        val d = store.doc(id) ?: return
        val m = store.meta(id) ?: return
        store.save(m, d.copy(title = name)); forgetDocs()
        if (meta?.id == id) meta = store.meta(id)
        refresh()
    }

    /* ---------- editing ---------- */
    fun edit(record: Boolean = true, block: (Doc) -> Doc) {
        val cur = doc ?: return
        val next = block(cur)
        if (next === cur) return
        if (record) {
            undoStack.addLast(cur)
            if (undoStack.size > 60) undoStack.removeFirst()
            redoStack.clear()
        }
        doc = next
        persist()
    }

    /**
     * A slider's whole drag is one step of undo: [beginLive] keeps the document as it was when the
     * finger landed, the moves in between are written without a record, and [endLive] pushes the
     * one snapshot the drag started from.
     */
    private var liveBase: Doc? = null

    fun beginLive() {
        if (liveBase == null) liveBase = doc
    }

    fun updatePartLive(id: String, block: (Item) -> Item) = edit(record = false) { d ->
        d.copy(groups = d.groups.map { g -> g.copy(items = g.items.map { if (it.id == id) block(it) else it }) })
    }

    fun endLive() {
        val base = liveBase ?: return
        liveBase = null
        if (base !== doc) {
            undoStack.addLast(base)
            if (undoStack.size > 60) undoStack.removeFirst()
            redoStack.clear()
        }
    }

    /** the colours the inspector offered last, newest first, so a second part takes the same one */
    var recentColors by mutableStateOf(listOf<String>())

    fun rememberColor(token: String) {
        recentColors = (listOf(token) + recentColors.filter { it != token }).take(8)
    }

    /**
     * The document is written once the hand stops moving. A slider drag or a typed word produced a
     * full file write and a whole index rewrite per frame before this; the write now runs off the
     * main thread, and everything that must see the file — leaving the designer, undo, a build,
     * an export — calls [flushWrites] first.
     */
    private var pendingWrite: Doc? = null
    private var writeJob: Job? = null

    private fun persist() {
        if (meta == null || doc == null) return
        pendingWrite = doc
        if (writeJob?.isActive == true) return
        writeJob = viewModelScope.launch(Dispatchers.IO) {
            delay(WRITE_SETTLE_MS)
            val m = meta ?: return@launch
            val d = pendingWrite ?: return@launch
            pendingWrite = null
            val saved = runCatching { store.save(m, d) }.getOrNull() ?: return@launch
            withContext(Dispatchers.Main) {
                if (meta?.id == saved.id) meta = saved
                forgetDocs()
                refresh()
            }
        }
    }

    /** write what is queued, now, on this thread: the caller is about to read the file */
    fun flushWrites() {
        val d = pendingWrite ?: return
        pendingWrite = null
        writeJob?.cancel()
        writeJob = null
        val m = meta ?: return
        val saved = runCatching { store.save(m, d) }.getOrNull() ?: return
        if (meta?.id == saved.id) meta = saved
        forgetDocs()
        refresh()
    }

    override fun onCleared() {
        flushWrites()
        super.onCleared()
    }

    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()

    fun undo() {
        val cur = doc ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(cur)
        doc = prev
        persist()
        flushWrites()
    }

    fun redo() {
        val cur = doc ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(cur)
        doc = next
        persist()
        flushWrites()
    }

    /* ---------- libraries ---------- */

    /** which manager page is open, if any — the route stays one, the page is chosen by id */
    var libraryOpen by mutableStateOf<String?>(null)

    /** the last thing the manager said: saved, cleared, or what is still missing */
    var libraryNote by mutableStateOf<String?>(null)

    fun libConfig(id: String): LibConfig = doc?.libs?.get(id) ?: LibConfig()

    fun libraryEnabled(id: String): Boolean = libConfig(id).enabled

    fun openLibrary(id: String) {
        libraryOpen = id
        go(Route.Library)
    }

    fun closeLibrary() {
        libraryOpen = null
        go(Route.Libraries)
    }

    /**
     * Turning a library on does three things at once, and all three are visible immediately: the
     * setting is written, the coordinate joins the build list, and the parts it contributes appear
     * in the editor. Turning it off undoes exactly the same three.
     */
    fun setLibraryEnabled(id: String, on: Boolean) {
        val entry = LibraryManager.of(id) ?: return
        edit { d ->
            val current = d.libs[id] ?: LibConfig()
            val kept = d.libraries.filterNot { entry.coordinate != null && it == entry.coordinate }
                .filterNot { it == id }
            d.copy(
                libs = d.libs + (id to current.copy(enabled = on)),
                libraries = if (on && entry.coordinate != null) kept + entry.coordinate else kept,
            )
        }
        libraryNote = if (on) "${entry.name}: مفعّل" else "${entry.name}: معطّل"
    }

    fun setLibraryField(id: String, key: String, value: String) {
        edit { d ->
            val current = d.libs[id] ?: LibConfig()
            val next = d.copy(libs = d.libs + (id to current.copy(fields = current.fields + (key to value))))
            /* the Material 3 page is not a label: its two answers are the design's appearance */
            when {
                id != LibraryManager.M3 -> next
                key == "dynamic" -> next.copy(dynamicColor = value == "true")
                key == "mode" -> next.copy(
                    theme = ThemeDoc.of(
                        next.themeOrDefault.copy(
                            bothModes = value == "auto",
                            dark = value == "dark",
                        ),
                    ),
                )
                else -> next
            }
        }
        if (id == LibraryManager.M3) doc?.let { mirrorAppearanceIntoSettings(theme = it.themeOrDefault) }
    }

    fun setLibraryFlag(id: String, key: String, on: Boolean) = setLibraryField(id, key, if (on) "true" else "false")

    /** the Arabic sentence a field says when what was typed is wrong, or null when it is fine */
    fun libraryError(id: String, field: LibField): String? {
        val entry = LibraryManager.of(id) ?: return null
        val value = libConfig(id).value(field.key)
        LibRules.check(field.rule, value)?.let { return it }
        if (field.key == "json" && value.isNotBlank()) {
            val packageName = libConfig(id).value("packageName").ifBlank { buildPackageName() }
            return checkGoogleServices(value, packageName)
        }
        if (id == LibraryManager.FIREBASE && field.key == "packageName" && value.isNotBlank()) {
            val json = libConfig(id).value("json")
            if (json.isNotBlank()) checkGoogleServices(json, value)?.let { return it }
        }
        return null
    }

    /** what is missing before this library can honestly be called enabled */
    fun libraryMissing(id: String): List<String> {
        val entry = LibraryManager.of(id) ?: return emptyList()
        val config = libConfig(id)
        if (!config.enabled) return emptyList()
        val missing = mutableListOf<String>()
        entry.fields.filter { it.key != "packageName" && !it.toggle && it.choices.isEmpty() }.forEach { field ->
            if (config.value(field.key).isBlank()) missing += "${field.label} مطلوب"
            else libraryError(id, field)?.let { missing += it }
        }
        if (id == LibraryManager.FIREBASE && config.value("json").isBlank()) missing += "ملف google-services.json مطلوب"
        return missing.distinct()
    }

    /** the parts the enabled libraries give the editor */
    fun libraryParts(): List<Pair<LibEntry, Pair<String, Kind>>> =
        LibraryManager.ALL.filter { libraryEnabled(it.id) }
            .flatMap { entry ->
                LibraryManager.parts(entry.id, libConfig(entry.id).fields).map { entry to it }
            }

    fun addLibraryPart(kind: Kind, label: String) = addPart(kind)

    /** the package name the next build will use: what was typed, or the suggestion from the title */
    fun buildPackageName(): String =
        settings.build.packageName.ifBlank { suggestedPackage(doc?.title) }

    /** a real check of the file Firebase gives you, done before it is saved */
    fun checkGoogleServices(json: String, packageName: String): String? =
        ai.m3ecanvas.core.GoogleServices.check(json, packageName)

    var supabaseTest by mutableStateOf<String?>(null)
    var supabaseBusy by mutableStateOf(false)

    fun testSupabase() {
        val url = libConfig(LibraryManager.SUPABASE).value("url").trimEnd('/')
        val key = libConfig(LibraryManager.SUPABASE).value("anonKey")
        LibRules.check(LibRule.HttpsUrl, url)?.let { supabaseTest = it; return }
        if (key.isBlank()) { supabaseTest = "المفتاح العام مطلوب قبل الاختبار"; return }
        supabaseBusy = true
        supabaseTest = null
        viewModelScope.launch(Dispatchers.IO) {
            val answer = runCatching { ai.m3ecanvas.data.SupabasePing.test(url, key) }.getOrElse { it.message ?: "فشل" }
            withContext(Dispatchers.Main) {
                supabaseTest = answer
                supabaseBusy = false
            }
        }
    }

    fun clearLibrary(id: String) {
        val entry = LibraryManager.of(id) ?: return
        edit { d ->
            val kept = d.libraries.filterNot { entry.coordinate != null && it == entry.coordinate }
            d.copy(libs = d.libs + (id to LibConfig()), libraries = kept)
        }
        supabaseTest = null
        libraryNote = "${entry.name}: مُسح"
    }

    fun updateTheme(block: (Theme) -> Theme) {
        edit { d ->
            /* "both" means follow the phone, so it can never be on at the same time as "dark"; a panel
               that forgot to switch one off would otherwise leave the app stuck in dark mode */
            val next = block(d.themeOrDefault)
            d.copy(theme = ThemeDoc.of(if (next.bothModes) next.copy(dark = false) else next))
        }
        doc?.let { mirrorAppearanceIntoSettings(theme = it.themeOrDefault) }
    }

    fun setPalette(key: String) {
        edit { it.copy(paletteKey = key) }
        mirrorAppearanceIntoSettings(paletteKey = key)
    }

    fun setCustomPalette(p: ai.m3ecanvas.core.Palette) {
        edit { it.copy(customPalette = p, paletteKey = "custom") }
        mirrorAppearanceIntoSettings(paletteKey = "custom")
    }

    fun setDynamic(on: Boolean) {
        edit { it.copy(dynamicColor = on) }
        mirrorAppearanceIntoSettings(dynamic = on)
    }

    fun setPlatform(p: String) = edit { it.copy(platform = p) }

    fun setPromptOptions(list: List<String>) = edit { it.copy(promptOptions = list) }

    fun setTitle(title: String) = edit { it.copy(title = title) }

    fun setBrief(brief: String) = edit { it.copy(brief = brief) }

    /** the parts drawn on one screen, in canvas order */
    fun groupsOn(frameId: String, d: Doc? = doc): List<Group> {
        if (d == null) return emptyList()
        val widths = estimatedWidths(d.groups, d.themeOrDefault.emphasized)
        return d.groups.filter { frameOfGroup(it, d.frames, widths)?.id == frameId }
    }

    /** the chip above a screen swaps it between the phone and the desktop preset */
    fun toggleFrameDevice(frameId: String) {
        updateFrame(frameId) { f ->
            if (isPhoneFrame(f)) f.copy(w = DESKTOP_W, h = DESKTOP_H) else f.copy(w = null, h = null)
        }
    }

    fun selectFirstPartOfKind(kind: Kind) {
        val d = doc ?: return
        val item = d.groups.flatMap { it.items }.firstOrNull { it.kind == kind } ?: return
        selectedPartId = item.id
    }

    /** the panel's "recent" row: newest first, no repeats, and never longer than a screenful */
    private fun rememberPart(kind: Kind) {
        recentParts = (listOf(kind) + recentParts.filter { it != kind }).take(8)
    }

    fun addPart(kind: Kind) {
        val d = doc ?: return
        val frame = d.frames.firstOrNull { it.id == selectedFrameId } ?: d.frames.firstOrNull()
        if (frame == null) {
            notice = strings.needsScreen
            return
        }
        val it = makeItem(kind, strings)
        val widths = estimatedWidths(d.groups, d.themeOrDefault.emphasized)
        /* a new part lands under what is already on the screen, on the layout margin */
        val mine = d.groups.filter { frameOfGroup(it, d.frames, widths)?.id == frame.id }
        val bb = mine.map { ai.m3ecanvas.core.groupBounds(it, widths) }
        val y = (bb.maxOfOrNull { r -> r.b } ?: (frame.y + 88)) + 16
        val x = frame.x + (if (kind in ai.m3ecanvas.core.FULL_WIDTH) 0 else PHONE_MARGIN)
        val g = Group(uid(), x, y, if (ai.m3ecanvas.core.spec(kind).connectAxis == ShapeAxis.Y) ShapeAxis.Y else ShapeAxis.X, listOf(it))
        edit { cur -> cur.copy(groups = cur.groups + pullInto(g, frame, widths)) }
        selectedFrameId = frame.id
        selectedPartId = it.id
        rememberPart(kind)
        notice = strings.partAdded
    }

    /** a part let go over the canvas: it lands where the finger was, inside the nearest screen */
    fun dropPart(kind: Kind, x: Int, y: Int) {
        val d = doc ?: return
        val frame = d.frames.minByOrNull { f ->
            val fr = ai.m3ecanvas.core.frameRect(f)
            val dx = when {
                x < fr.l -> fr.l - x
                x > fr.r -> x - fr.r
                else -> 0
            }
            val dy = when {
                y < fr.t -> fr.t - y
                y > fr.b -> y - fr.b
                else -> 0
            }
            dx + dy
        } ?: run { notice = strings.needsScreen; return }
        val fr = ai.m3ecanvas.core.frameRect(frame)
        val item = makeItem(kind, strings)
        val widths = estimatedWidths(d.groups, d.themeOrDefault.emphasized)
        val g = Group(uid(), x, y, ShapeAxis.X, listOf(item))
        val bb = ai.m3ecanvas.core.groupBounds(g, widths)
        val w = bb.r - bb.l
        val h = bb.b - bb.t
        val nx = x.coerceIn(fr.l, (fr.r - w).coerceAtLeast(fr.l))
        val ny = y.coerceIn(fr.t, (fr.b - h).coerceAtLeast(fr.t))
        /* the drop is magnetic: within a few dp of a sibling or of the screen's own lines it clicks in */
        val siblings = d.groups
            .filter { frameOfGroup(it, d.frames, widths)?.id == frame.id }
            .map { ai.m3ecanvas.core.groupBounds(it, widths) }
        val landing = ai.m3ecanvas.core.groupBounds(g.copy(x = nx, y = ny), widths)
        val (sx, sy) = ai.m3ecanvas.core.snapDelta(
            Rect(landing.l, landing.t, landing.r, landing.b),
            siblings + fr,
            threshold = 10,
        )
        val placed = g.copy(
            x = (nx + sx).coerceIn(fr.l, (fr.r - w).coerceAtLeast(fr.l)),
            y = (ny + sy).coerceIn(fr.t, (fr.b - h).coerceAtLeast(fr.t)),
        )
        edit { cur -> cur.copy(groups = cur.groups + pullInto(placed, frame, estimatedWidths(cur.groups, cur.themeOrDefault.emphasized))) }
        selectedFrameId = frame.id
        selectedPartId = item.id
        rememberPart(kind)
        notice = strings.partAdded
    }

    fun updatePart(id: String, block: (Item) -> Item) = edit { d ->
        d.copy(groups = d.groups.map { g -> g.copy(items = g.items.map { if (it.id == id) block(it) else it }) })
    }

    fun deletePart(id: String) {
        selectedPartId = null
        edit { d -> d.copy(groups = d.groups.filterNot { g -> g.items.any { it.id == id } }) }
    }

    /** the layer a part belongs to, for the inspector's position sliders */
    fun groupOf(id: String): Group? = doc?.groups?.firstOrNull { g -> g.items.any { it.id == id } }

    /** an exact position in canvas dp; the sliders cannot produce a value outside the canvas */
    fun placeGroup(id: String, x: Int, y: Int) = edit { d ->
        val nx = x.coerceIn(0, 4000)
        val ny = y.coerceIn(0, 8000)
        d.copy(groups = d.groups.map { g -> if (g.id == id) g.copy(x = nx, y = ny) else g })
    }

    fun movePart(id: String, dx: Int, dy: Int) = edit { d ->
        d.copy(groups = d.groups.map { g -> if (g.items.any { it.id == id }) g.copy(x = g.x + dx, y = g.y + dy) else g })
    }

    /** a dragged size handle: the width every part honours, the height only where the part has one */
    fun resizePart(id: String, width: Int?, height: Int?) = updatePart(id) { item ->
        item.copy(
            size = width?.coerceIn(48, 1200) ?: item.size,
            size2 = if (height != null && ai.m3ecanvas.core.resizeHeightHonoured(item.kind)) {
                height.coerceIn(48, 1600)
            } else {
                item.size2
            },
        )
    }

    fun moveGroup(id: String, x: Int, y: Int) = edit { d ->
        d.copy(groups = d.groups.map { g -> if (g.id == id) g.copy(x = x, y = y) else g })
    }

    /** the layer's name is its first part's label: renaming the row renames what the canvas shows */
    fun renameGroup(groupId: String, name: String) = edit { d ->
        d.copy(groups = d.groups.map { g ->
            if (g.id != groupId) g
            else g.copy(items = g.items.mapIndexed { i, item -> if (i == 0) item.copy(label = name) else item })
        })
    }

    /** a copy lands a few steps below the original so it is visible, with fresh ids everywhere */
    fun duplicateGroup(groupId: String) = edit { d ->
        val g = d.groups.firstOrNull { it.id == groupId } ?: return@edit d
        val copy = g.copy(
            id = ai.m3ecanvas.core.uid(),
            y = g.y + 8,
            items = g.items.map { it.copy(id = ai.m3ecanvas.core.uid()) },
        )
        val at = d.groups.indexOf(g)
        d.copy(groups = d.groups.toMutableList().also { it.add(at + 1, copy) })
    }

    /** a locked layer cannot be dragged, deleted or renamed from the canvas */
    fun toggleGroupLock(groupId: String) = edit { d ->
        d.copy(groups = d.groups.map { g -> if (g.id == groupId) g.copy(locked = !g.locked) else g })
    }

    /**
     * Whether a layer may be dropped onto another. A layer is never dropped onto itself, and a group
     * is never dropped inside its own children — that would cut the branch off the tree.
     */
    fun canMoveGroup(from: String, onto: String): Boolean {
        val d = doc ?: return false
        if (from == onto) return false
        val source = d.groups.firstOrNull { it.id == from } ?: return false
        val target = d.groups.firstOrNull { it.id == onto } ?: return false
        if (source.locked) return false
        val sourceIds = source.items.map { it.id }.toSet()
        return target.items.none { it.id in sourceIds }
    }

    /** move a layer to sit where another one sits: the order the tree draws */
    fun moveGroupBefore(from: String, onto: String) {
        if (!canMoveGroup(from, onto)) return
        edit { d ->
            val list = d.groups.toMutableList()
            if (list.none { it.id == from } || list.none { it.id == onto }) return@edit d
            val g = list.removeAt(list.indexOfFirst { it.id == from })
            /* the drop line is "just before this one", and the removal above already shifted the index */
            list.add(list.indexOfFirst { it.id == onto }.coerceAtLeast(0), g)
            d.copy(groups = list)
        }
    }

    /** bring the selected part forward or back in the canvas order */
    fun reorderPart(id: String, up: Boolean) = edit { d ->
        val idx = d.groups.indexOfFirst { g -> g.items.any { it.id == id } }
        if (idx < 0) return@edit d
        /* the panel draws the list top to bottom, so "up" is the earlier index — not the later one */
        val target = if (up) (idx - 1).coerceAtLeast(0) else (idx + 1).coerceAtMost(d.groups.size - 1)
        if (target == idx) return@edit d
        val list = d.groups.toMutableList()
        val g = list.removeAt(idx)
        list.add(target, g)
        d.copy(groups = list)
    }

    fun addFrame() = edit { d ->
        val last = d.frames.lastOrNull()
        val x = if (last == null) 0 else ai.m3ecanvas.core.frameRect(last).r + ai.m3ecanvas.core.FRAME_GAP
        val f = Frame(uid(), "${strings.screenWord} ${d.frames.size + 1}", x, 0)
        d.copy(frames = d.frames + f)
    }.also {
        selectedFrameId = doc?.frames?.lastOrNull()?.id
        notice = strings.screenAdded
    }

    /** a page made from an event: added, named, selected, and its id handed back so the event can point at it */
    fun addFrameLinked(): String? {
        val d = doc ?: return null
        val last = d.frames.lastOrNull()
        val x = if (last == null) 0 else ai.m3ecanvas.core.frameRect(last).r + ai.m3ecanvas.core.FRAME_GAP
        val f = Frame(uid(), "${strings.screenWord} ${d.frames.size + 1}", x, 0)
        edit { it.copy(frames = it.frames + f) }
        selectedFrameId = f.id
        notice = strings.eventAdded
        return f.id
    }

    fun updateFrame(id: String, block: (Frame) -> Frame) = edit { d ->
        d.copy(frames = d.frames.map { if (it.id == id) block(it) else it })
    }

    fun deleteFrame(id: String) = edit { d ->
        if (d.frames.size <= 1) d
        else d.copy(
            frames = d.frames.filterNot { it.id == id },
            groups = d.groups.filterNot { g -> frameOfGroup(g, d.frames, estimatedWidths(d.groups, d.themeOrDefault.emphasized))?.id == id },
        )
    }

    private var tidyBefore: List<Group>? = null

    val canUndoTidy get() = tidyBefore != null

    fun tidy() {
        val d = doc ?: return
        val frame = d.frames.firstOrNull { it.id == selectedFrameId } ?: d.frames.firstOrNull() ?: return
        val widths = estimatedWidths(d.groups, d.themeOrDefault.emphasized)
        val next = tidyFrame(d.groups, frame, d.frames, widths) ?: return
        tidyBefore = d.groups
        edit { cur -> cur.copy(groups = next) }
        notice = strings.tidied
    }

    fun undoTidy() {
        val before = tidyBefore ?: return
        tidyBefore = null
        edit { cur -> cur.copy(groups = before) }
    }

    fun clearCanvas() = edit { d ->
        val f = d.frames.firstOrNull() ?: return@edit d
        d.copy(groups = emptyList(), frames = listOf(f.copy(x = 0, y = 0)))
    }.also { selectedPartId = null }

    fun addDrop(kind: Kind, frameId: String, x: Int, y: Int) {
        val d = doc ?: return
        val frame = d.frames.firstOrNull { it.id == frameId } ?: return
        val item = makeItem(kind, strings)
        val g = Group(uid(), x, y, if (ai.m3ecanvas.core.spec(kind).connectAxis == ShapeAxis.Y) ShapeAxis.Y else ShapeAxis.X, listOf(item))
        edit { cur -> cur.copy(groups = cur.groups + pullInto(g, frame, estimatedWidths(cur.groups, cur.themeOrDefault.emphasized))) }
        selectedPartId = item.id
        selectedFrameId = frameId
    }

    /** the items in the designer's z order, for the layers panel */
    fun layerGroups(d: Doc): List<Group> {
        val widths = estimatedWidths(d.groups, d.themeOrDefault.emphasized)
        val frame = d.frames.firstOrNull { it.id == selectedFrameId } ?: d.frames.firstOrNull()
        if (frame == null) return emptyList()
        return d.groups.filter { frameOfGroup(it, d.frames, widths)?.id == frame.id }
    }

    fun applyDocText(text: String): Boolean = try {
        val next = DocJson.decodeFromString(Doc.serializer(), text)
        if (next.frames.isEmpty()) false else { replaceDoc(next); true }
    } catch (e: Exception) {
        false
    }

    fun replaceDoc(next: Doc, record: Boolean = true) {
        edit(record) { next }
        selectedFrameId = next.frames.firstOrNull()?.id
    }

    fun paletteFor(d: Doc) = paletteOf(d.paletteKey, d.customPalette, d.themeOrDefault)

    fun screenSizeOf(frame: Frame) = ai.m3ecanvas.core.frameSizeOf(frame)

    fun announce(text: String) {
        notice = text
    }

    /* ---------- the assistant ---------- */
    var chat by mutableStateOf(listOf<ChatMessage>())

    /** what a connection test vouched for, by provider key: "connected" is earned, never assumed */
    data class Checked(val result: ConnResult, val fingerprint: String)

    var aiChecks by mutableStateOf<Map<String, Checked>>(emptyMap())
        private set

    /** the endpoint and model a check was run against; a changed setting makes the check stale */
    fun aiFingerprint(ai: AiSettings) = ai.baseUrl.trim() + "|" + ai.model.trim()

    /** the last test for that provider, but only while it still describes the settings in front of us */
    fun aiCheck(providerKey: String, ai: AiSettings): ConnResult? =
        aiChecks[providerKey]?.takeIf { it.fingerprint == aiFingerprint(ai) }?.result

    var aiTesting by mutableStateOf<String?>(null)
        private set

    /** one short round trip; the result carries the provider's own status and words */
    fun testConnection() {
        val ai = settings.ai
        val key = ai.provider
        if (aiTesting != null) return
        aiTesting = key
        viewModelScope.launch {
            val r = runCatching { client.test(ai) }.getOrElse {
                ConnResult(false, 0, it.message ?: it::class.java.simpleName)
            }
            aiChecks = aiChecks + (key to Checked(r, aiFingerprint(ai)))
            aiTesting = null
        }
    }

    /** the last design the assistant applied, kept whole so it can be put back */
    data class AppliedDesign(val projectId: String?, val before: Doc?, val messageId: String)

    var lastApplied by mutableStateOf<AppliedDesign?>(null)
        private set

    /** what is typed but not sent: it survives closing the conversation */
    var chatDraft by mutableStateOf("")

    var aiBusy by mutableStateOf(false)
        private set

    var aiError by mutableStateOf<String?>(null)
        private set

    private val client = AiClient()

    /* streaming arrives on a worker thread; the conversation is state, and state belongs to the main one */
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    /** the request in flight, so Stop can end it and a new turn cannot overlap it */
    private var chatJob: Job? = null

    fun clearChat() {
        chatJob?.cancel()
        chatJob = null
        chat = emptyList()
        aiError = null
        aiBusy = false
    }

    /** puts words on the clipboard and says so; false when the platform refuses */
    fun copyText(text: String): Boolean = runCatching {
        val cm = getApplication<Application>().getSystemService(android.content.Context.CLIPBOARD_SERVICE)
            as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("Bannaa", text))
        notice = strings.copied
        true
    }.getOrDefault(false)

    /** the conversations put away, newest first */
    var chatArchive by mutableStateOf(store.archivedChats())
        private set

    fun refreshArchive() {
        chatArchive = store.archivedChats()
    }

    /** puts the current conversation away before a new one starts */
    fun archiveCurrentChat() {
        if (chat.isEmpty()) return
        store.archiveChat(chat.filter { it.status == ChatStatus.Done || it.role == "user" }.map { it.role to it.text })
        refreshArchive()
    }

    fun openArchivedChat(chatId: String) {
        val saved = chatArchive.firstOrNull { it.id == chatId } ?: return
        chatJob?.cancel()
        chatJob = null
        aiBusy = false
        chat = saved.turns.map { (role, text) -> ChatMessage(role, text, id = uid()) }
        aiError = null
    }

    fun deleteArchivedChat(chatId: String) {
        store.deleteArchivedChat(chatId)
        refreshArchive()
    }

    /** stops the answer where it stands, keeping what already arrived */
    fun stopChat() {
        chatJob?.cancel()
        chatJob = null
    }

    /** asks the same question again, in place: the failed turn is replaced, not appended to */
    fun retryChat(message: ChatMessage) {
        val index = chat.indexOfFirst { it.id == message.id }
        if (index < 0 || aiBusy) return
        val question = chat.take(index).lastOrNull { it.role == "user" }?.text ?: return
        /* the failed answer and its question both go: sendChat asks the question again */
        val asked = chat.indexOfLast { it.role == "user" && it.id.isNotBlank() }
        chat = if (asked in 0 until index) chat.take(asked) else chat.take(index)
        sendChat(question)
    }

    /** what to say about a failure: the cause in the reader's words, and the body behind it */
    private fun describeFailure(e: Exception): Pair<String, String> {
        if (e is ProviderError) {
            val words = when {
                e.detail == "notjson" -> strings.aiNotJson
                e.detail == "agent" -> strings.aiModelNotCompatible
                e.code == 0 -> strings.aiModelNotCompatible
                ModelCompat.isModelRejection(e.code, e.body) -> strings.aiModelNotCompatible
                e.code == 401 || e.code == 403 -> strings.aiBadKey
                e.code == 429 -> strings.aiRateLimited
                e.code >= 500 -> strings.aiProviderDown
                else -> strings.aiFailedWith.replace("%s", "${e.code} " + e.detail.take(160))
            }
            return words to e.body
        }
        val raw = e.message.orEmpty()
        val words = when (raw) {
            "model" -> strings.aiNoModel
            "endpoint" -> strings.aiNoEndpoint
            "insecure" -> strings.aiInsecure
            "agent" -> strings.aiModelNotCompatible
            "notjson" -> strings.aiNotJson
            else -> if (e is java.net.SocketTimeoutException) strings.aiTimeout
            else raw.ifBlank { strings.connectionFailed }
        }
        return words to raw
    }

    fun sendChat(prompt: String) {
        val text = prompt.trim()
        if (text.isEmpty() || aiBusy) return
        val ai = settings.ai
        if (!client.hasKey(ai)) {
            aiError = strings.keyMissing
            return
        }
        aiError = null
        val requestId = uid()
        val replyId = uid()
        chat = chat +
            ChatMessage("user", text, id = uid(), requestId = requestId, model = ai.model) +
            ChatMessage("assistant", "", id = replyId, requestId = requestId, model = ai.model, status = ChatStatus.Sending)
        aiBusy = true
        var followUp: String? = null
        chatJob = viewModelScope.launch {
            try {
                val d = doc
                val inLanguage = "\n\nWrite every label, title and note in " + (when (lang) {
                    Lang.En -> "English"; Lang.Ar -> "Arabic"; Lang.Ru -> "Russian"
                    Lang.Hi -> "Hindi"; Lang.Ja -> "Japanese"
                    Lang.Ko -> "Korean"; Lang.Zh -> "Simplified Chinese"
                }) + "."
                val system = if (d == null || d.groups.isEmpty()) {
                    AI_GUIDE + "\n\n" + AI_EXAMPLES + inLanguage
                } else {
                    AI_EDIT_GUIDE.format(Kind.entries.joinToString(", ") { it.specName }) + inLanguage +
                        "\n\nTwo screens that show the shape a good answer has:\n" + AI_EXAMPLES
                }
                /* the open screen and the selected part travel with the request: an edit that says
                   "this one" or "make it brown" has to know which one is meant */
                val where = if (d == null) "" else buildString {
                    append("\n\nOpen screen: ")
                    append(d.frames.firstOrNull { it.id == selectedFrameId }?.let { it.id + " (\"" + it.name + "\")" } ?: "none")
                    append("\nSelected part: ")
                    append(d.groups.flatMap { it.items }.firstOrNull { it.id == selectedPartId }?.let {
                        it.id + " (" + it.kind.specName + ", \"" + it.label + "\")"
                    } ?: "none")
                }
                val user = if (d == null) {
                    "Sketch this app: " + text
                } else {
                    "The current document:\n" + DocJson.encodeToString(Doc.serializer(), d) + where +
                        "\n\nRequest:\n" + text
                }
                val history = chat.takeLast(8).map { AiClient.Message(it.role, it.text) }
                val ground = ai.advanced.systemPrompt.trim()
                val fullSystem = if (ground.isBlank()) system else system + "\n\n" + ground
                /* streaming paints the answer as it arrives; the final text is the whole of it */
                var live = ""
                var streaming = ai.advanced.stream
                val specs = mutableListOf<ToolSpec>()
                val byWire = mutableMapOf<String, Pair<McpServer, McpTool>>()
                mcpServers.filter { it.enabled && mcpStatus[it.id] is McpStatus.Ready }.forEach { srv ->
                    mcpTools[srv.id].orEmpty().forEach { tool ->
                        val wire = wireName(srv, tool)
                        specs += ToolSpec(wire, tool.title.ifBlank { tool.name }, tool.description.ifBlank { tool.name }, tool.schema)
                        byWire[wire] = srv to tool
                    }
                }
                val turn = client.chatTurn(ai, fullSystem, history + AiClient.Message("user", user), specs) { delta ->
                    main.post {
                        if (streaming) {
                            live += delta
                            chat = chat.map { m ->
                                if (m.id != replyId) m else m.copy(text = live, status = ChatStatus.Streaming)
                            }
                        }
                    }
                }
                streaming = false
                /* an edit answers with operations, a first design answers with a whole document.
                   Nothing is claimed ready until the operations have actually landed. */
                var answerText = turn.text
                var design: Doc? = null
                var opsResult: DesignOps.Result? = null
                var opsError = ""
                if (d != null && d.groups.isNotEmpty()) {
                    aiTrace("→ ops request for project " + (meta?.id ?: "-"))
                    aiTrace("← " + answerText.take(1500))
                    var outcome = DesignOps.apply(d, answerText)
                    if (outcome is DesignOps.Outcome.Bad) {
                        /* one retry, with the reason the operations were refused */
                        aiTrace("✗ " + outcome.message + " — retrying once")
                        val again = runCatching {
                            client.chatTurn(
                                ai, fullSystem,
                                history + AiClient.Message("user", user) +
                                    AiClient.Message("assistant", answerText) +
                                    AiClient.Message(
                                        "user",
                                        "That reply was refused: " + outcome.message +
                                            ". Reply again with a valid {\"summary\",\"ops\"} object and nothing else.",
                                    ),
                                specs,
                            ) { }
                        }.getOrNull()
                        if (again != null) {
                            answerText = again.text
                            aiTrace("← retry: " + answerText.take(800))
                            outcome = DesignOps.apply(d, answerText)
                        }
                    }
                    when (outcome) {
                        is DesignOps.Outcome.Ok -> {
                            opsResult = outcome.result
                            design = outcome.result.doc
                            aiTrace(
                                "✓ applied +" + outcome.result.added + " ~" + outcome.result.updated +
                                    " −" + outcome.result.deleted + " ↕" + outcome.result.moved,
                            )
                        }
                        is DesignOps.Outcome.Bad -> {
                            opsError = outcome.message
                            aiTrace("✗ " + outcome.message)
                        }
                        /* a question: the prose is the answer, and the project stays as it was */
                        is DesignOps.Outcome.Answer -> aiTrace("• answer only, nothing applied")
                    }
                } else {
                    design = client.parseDoc(answerText)
                    aiTrace(
                        if (design == null) "✗ no document in the answer"
                        else "✓ document: " + design.frames.size + " screens, " + design.groups.size + " groups",
                    )
                }
                val prose = when {
                    opsError.isNotBlank() -> strings.aiOpsRefused
                    design != null -> (opsResult?.summary?.takeIf { it.isNotBlank() } ?: design.brief)
                        .ifBlank { strings.aiDesignReady }
                    else -> answerText.trim()
                }
                val cards = turn.calls.mapNotNull { call ->
                    byWire[call.wireName]?.let { (srv, tool) ->
                        ToolCallCard(srv.id, srv.name, tool.name, call.arguments, running = tool.name in srv.autoApprove)
                    }
                }
                val answer = prose.ifBlank { strings.aiDesignReady }
                val zero = opsResult != null && opsResult.changes == 0
                chat = chat.map { m ->
                    when {
                        m.id != replyId -> m
                        /* nothing was applied, so nothing may be called ready */
                        opsError.isNotBlank() -> m.copy(
                            status = ChatStatus.Failed,
                            error = strings.aiOpsRefused,
                            detail = opsError + "\n\n" + answerText.take(600),
                        )
                        zero -> m.copy(
                            status = ChatStatus.Done,
                            text = prose.ifBlank { strings.aiNoChange },
                            noChange = true,
                        )
                        prose.isBlank() && design == null && cards.isEmpty() ->
                            m.copy(status = ChatStatus.Failed, error = strings.aiEmptyReply)
                        else -> m.copy(
                            text = answer,
                            design = design,
                            calls = cards,
                            status = ChatStatus.Done,
                            added = opsResult?.added ?: 0,
                            updated = opsResult?.updated ?: 0,
                            deleted = opsResult?.deleted ?: 0,
                            moved = opsResult?.moved ?: 0,
                        )
                    }
                }
                /* the tools the person already trusts run without a second question */
                val trusted = cards.filter { c -> mcpServers.firstOrNull { it.id == c.serverId }?.autoApprove?.contains(c.tool) == true }
                if (trusted.isNotEmpty()) {
                    val lines = StringBuilder()
                    trusted.forEach { c ->
                        val client = mcpClients[c.serverId] ?: mcpServers.firstOrNull { it.id == c.serverId }?.let { McpClient(it, appVersion()) }
                        val started = System.currentTimeMillis()
                        val outcome = runCatching { client?.callTool(c.tool, c.input) ?: "" }
                        val out = outcome.getOrElse { it.message ?: "error" }
                        mcpLog = (listOf(McpLogLine(started, c.server, c.tool, c.input, out, outcome.isSuccess)) + mcpLog).take(200)
                        chat = chat.map { m ->
                            if (m.calls.none { it.serverId == c.serverId && it.tool == c.tool }) m else m.copy(
                                calls = m.calls.map { k -> if (k.serverId == c.serverId && k.tool == c.tool) k.copy(output = out, running = false) else k },
                            )
                        }
                        lines.append(toolResultLine(c.server, c.tool, out)).append("\n")
                    }
                    followUp = lines.toString()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                chat = chat.map { m ->
                    if (m.id != replyId) m else m.copy(status = ChatStatus.Cancelled, text = m.text.ifBlank { strings.aiStopped })
                }
                throw e
            } catch (e: Exception) {
                /* the failure belongs to this bubble, not to the screen: the turn keeps its place */
                val (words, body) = describeFailure(e)
                chat = chat.map { m ->
                    if (m.id != replyId) m else m.copy(status = ChatStatus.Failed, error = words, detail = body)
                }
            } finally {
                aiBusy = false
            }
            followUp?.let { results -> kotlinx.coroutines.delay(120); sendChat(results) }
        }
    }

    /** the model names a tool flat; the server is folded into the name so two servers can share one */
    private fun wireName(server: McpServer, tool: McpTool): String {
        val slug = (server.name.ifBlank { server.id }).lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "srv" }
        return (slug + "__" + tool.name).replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
    }

    private fun toolResultLine(server: String, tool: String, output: String): String =
        "Tool result from " + server + "." + tool + ":\n" + output.take(4000)

    fun applyChatDesign(message: ChatMessage) {
        val d = message.design ?: return
        val before = doc
        val projectId = meta?.id
        if (doc == null) {
            val m = store.create(d, d.title.ifBlank { strings.untitledProject })
            refresh()
            open(m.id)
            lastApplied = AppliedDesign(m.id, null, message.id)
        } else {
            val merged = d.copy(
                title = doc?.title?.takeIf { it.isNotBlank() } ?: d.title,
                paletteKey = d.paletteKey,
                theme = d.theme ?: doc?.theme,
            )
            replaceDoc(merged)
            lastApplied = AppliedDesign(projectId, before, message.id)
        }
        chat = chat.map { if (it.id == message.id) it.copy(applied = true) else it }
        route = Route.Designer
    }

    /** puts the document back as it was before the last apply, or takes away the project it created */
    fun undoAppliedDesign() {
        val a = lastApplied ?: return
        val back = a.before
        if (back == null) {
            a.projectId?.let { store.remove(it) }
            refresh()
            route = Route.Projects
        } else {
            a.projectId?.let { if (meta?.id != it) open(it) }
            replaceDoc(back)
            route = Route.Designer
        }
        chat = chat.map { if (it.id == a.messageId) it.copy(applied = false) else it }
        lastApplied = null
        notice = strings.aiUndone
    }

    fun canUndo(id: String) = lastApplied?.messageId == id

    /** what the design will do to the open project, in the fewest words that are still true */
    fun designDiff(message: ChatMessage): List<String> {
        val next = message.design ?: return emptyList()
        val now = doc
        val out = mutableListOf<String>()
        if (now == null) {
            out += "+ " + strings.screensMany(next.frames.size)
            return out
        }
        val had = now.frames.map { it.name.trim() }
        val will = next.frames.map { it.name.trim() }
        will.filter { it.isNotBlank() && it !in had }.take(6).forEach { out += "+ " + it }
        had.distinct().filter { it.isNotBlank() && it !in will }.take(6).forEach { out += "− " + it }
        if (now.paletteKey != next.paletteKey) out += next.paletteKey
        val partsBefore = now.groups.sumOf { it.items.size }
        val partsAfter = next.groups.sumOf { it.items.size }
        if (partsBefore != partsAfter) out += (if (partsAfter > partsBefore) "+" else "−") + " " +
            kotlin.math.abs(partsAfter - partsBefore) + " " + strings.aiParts
        return out
    }


    /** asks the same question again, replacing the answer it produced */
    fun regenerate(message: ChatMessage) {
        if (aiBusy) return
        val at = chat.indexOfFirst { it.id == message.id }
        if (at < 0) return
        val asked = chat.take(at).lastOrNull { it.role == "user" } ?: return
        chat = chat.take(chat.indexOfFirst { it.id == asked.id })
        sendChat(asked.text)
    }

    /** takes a question back into the field, with everything after it, so it can be said differently */
    fun editChatMessage(message: ChatMessage) {
        if (aiBusy) return
        val at = chat.indexOfFirst { it.id == message.id }
        if (at < 0) return
        chatDraft = message.text
        chat = chat.take(at)
    }
}
