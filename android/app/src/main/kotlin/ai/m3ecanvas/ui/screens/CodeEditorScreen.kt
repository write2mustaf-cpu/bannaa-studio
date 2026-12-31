package ai.m3ecanvas.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.data.ProjectFile
import ai.m3ecanvas.data.ProjectFiles
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppField
import ai.m3ecanvas.ui.components.AppMenu
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.components.TextPill
import ai.m3ecanvas.ui.editor.CodeText
import ai.m3ecanvas.ui.editor.EditHistory
import ai.m3ecanvas.ui.editor.Token
import ai.m3ecanvas.ui.editor.TokenKind
import ai.m3ecanvas.ui.theme.EditorSkin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** the three things the side panel holds, the way an editor splits them */
private enum class EditorPanel { Files, Search, Code }

/**
 * The project as files, laid out like a code editor: a flat bar with the project and the actions, a
 * strip of tabs, the path, and then nothing but code. The chrome is Arabic and right to left; the
 * code area is forced left to right, so a JSON line reads the way it was written.
 */
@Composable
fun CodeEditorScreen(model: AppModel) {
    val s = model.strings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val doc = model.doc
    val workspace = remember(model.meta?.id) { model.workspace() }

    var tree by remember(workspace) { mutableStateOf<List<ProjectFile>>(emptyList()) }
    var tabs by remember(workspace) { mutableStateOf<List<String>>(emptyList()) }
    var current by remember(workspace) { mutableStateOf<String?>(null) }
    var value by remember(workspace) { mutableStateOf(TextFieldValue("")) }
    var saved by remember { mutableStateOf(true) }
    var preparing by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var matchIndex by remember { mutableStateOf(0) }
    var panelOpen by remember { mutableStateOf(false) }
    var panelTab by remember { mutableStateOf(EditorPanel.Files) }
    var collapsedFolders by remember { mutableStateOf(setOf<String>()) }
    var newFileOpen by remember { mutableStateOf(false) }
    var newFilePath by remember { mutableStateOf("") }
    var regenerateOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val history = remember(current) { EditHistory() }
    val matches = remember(value.text, query) { CodeText.findMatches(value.text, query) }
    val problem = remember(value.text, current) { current?.let { CodeText.diagnose(it, value.text) } }

    fun openFile(path: String) {
        val f = workspace ?: return
        current = path
        value = TextFieldValue(f.read(path).orEmpty())
        saved = true
        if (path !in tabs) tabs = tabs + path
    }

    fun closeTab(path: String) {
        tabs = tabs - path
        if (current == path) {
            tabs.lastOrNull()?.let { openFile(it) } ?: run {
                current = null
                value = TextFieldValue("")
            }
        }
    }

    LaunchedEffect(workspace, reload) {
        val f = workspace ?: return@LaunchedEffect
        preparing = true
        val listed = withContext(Dispatchers.IO) {
            doc?.let { f.ensure(it) }
            f.list()
        }
        tree = listed
        preparing = false
        val keep = current
        if (keep == null || listed.none { it.path == keep }) {
            val first = listed.firstOrNull { it.path == ProjectFiles.DESIGN } ?: listed.firstOrNull()
            if (first != null) openFile(first.path) else {
                current = null
                value = TextFieldValue("")
            }
        }
    }

    /* autosave: the file on disk follows the text a moment after typing stops */
    LaunchedEffect(current, value.text) {
        val f = workspace ?: return@LaunchedEffect
        val path = current ?: return@LaunchedEffect
        if (saved) return@LaunchedEffect
        delay(700)
        withContext(Dispatchers.IO) { f.write(path, value.text) }
        saved = true
        tree = withContext(Dispatchers.IO) { f.list() }
    }

    fun edit(next: TextFieldValue) {
        if (next.text == value.text) {
            value = next
            return
        }
        history.record(value.text)
        value = next
        saved = false
    }

    fun jumpToMatch() {
        if (matches.isEmpty()) return
        val r = matches[matchIndex.coerceIn(0, matches.lastIndex)]
        value = value.copy(selection = TextRange(r.first, r.last + 1))
    }

    fun shareZip() {
        scope.launch {
            val f = workspace ?: return@launch
            val zip = withContext(Dispatchers.IO) { f.zip() }
            val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".files", zip)
            context.startActivity(
                android.content.Intent.createChooser(
                    android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    s.shareZip,
                ),
            )
        }
    }

    fun applyCode() {
        if (current == ProjectFiles.DESIGN) {
            if (!model.applyDocText(value.text)) model.announce(s.invalidJson)
        } else {
            model.announce(s.filesReady)
        }
    }

    val search = SearchHandlers(
        onQuery = { query = it; matchIndex = 0 },
        onReplacement = { replacement = it },
        onPrev = {
            matchIndex = (matchIndex - 1 + matches.size.coerceAtLeast(1)) % matches.size.coerceAtLeast(1)
            jumpToMatch()
        },
        onNext = {
            matchIndex = (matchIndex + 1) % matches.size.coerceAtLeast(1)
            jumpToMatch()
        },
        onReplace = {
            val r = matches.getOrNull(matchIndex)
            if (r != null) {
                val next = value.text.replaceRange(r.first, r.last + 1, replacement)
                history.record(value.text)
                value = TextFieldValue(next, TextRange(r.first + replacement.length))
                saved = false
            }
        },
        onReplaceAll = {
            val next = CodeText.replaceAll(value.text, query, replacement)
            if (next != value.text) {
                history.record(value.text)
                value = TextFieldValue(next)
                saved = false
            }
        },
    )
    val actions = PanelActions(
        onNewFile = { newFilePath = ""; newFileOpen = true },
        onRegenerate = { regenerateOpen = true },
        onApply = { applyCode() },
        onShareZip = { shareZip() },
    )

    fun openPanel(tab: EditorPanel) {
        panelTab = tab
        panelOpen = true
    }

    val wide = LocalConfiguration.current.screenWidthDp >= 720

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = EditorSkin.page,
        topBar = {
            EditorTopBar(
                projectName = doc?.title?.ifBlank { s.project } ?: s.project,
                saved = saved,
                showSidebar = !wide,
                onBack = { model.go(Route.Designer) },
                onSidebar = { openPanel(EditorPanel.Files) },
                onSave = {
                    val f = workspace
                    val path = current
                    if (f != null && path != null) {
                        scope.launch {
                            withContext(Dispatchers.IO) { f.write(path, value.text) }
                            saved = true
                            tree = withContext(Dispatchers.IO) { f.list() }
                            model.announce(s.savedState)
                        }
                    }
                },
                onUndo = {
                    history.undo(value.text)?.let { value = TextFieldValue(it, TextRange(it.length)); saved = false }
                },
                undoEnabled = history.canUndo,
                onRedo = {
                    history.redo(value.text)?.let { value = TextFieldValue(it, TextRange(it.length)); saved = false }
                },
                redoEnabled = history.canRedo,
                onRun = { model.go(Route.Preview) },
                menuOpen = menuOpen,
                onMenu = { menuOpen = true },
                onDismissMenu = { menuOpen = false },
                onNewFile = { menuOpen = false; actions.onNewFile() },
                onRegenerate = { menuOpen = false; actions.onRegenerate() },
                onShareZip = { menuOpen = false; actions.onShareZip() },
                onApply = { menuOpen = false; actions.onApply() },
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).background(EditorSkin.page)) {
            FileTabs(tabs, current, { openFile(it) }, { closeTab(it) })
            PathBar(
                path = current,
                showDesign = current == ProjectFiles.DESIGN,
                onCode = { if (!wide) openPanel(EditorPanel.Files) },
                onDesign = { model.go(Route.Designer) },
            )
            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (wide) {
                    SidePanelBody(
                        model = model,
                        tab = panelTab,
                        onTab = { panelTab = it },
                        tree = tree,
                        current = current,
                        preparing = preparing,
                        collapsed = collapsedFolders,
                        onToggleFolder = {
                            collapsedFolders = if (it in collapsedFolders) collapsedFolders - it else collapsedFolders + it
                        },
                        onPick = { openFile(it) },
                        query = query,
                        replacement = replacement,
                        matches = matches.size,
                        matchIndex = matchIndex,
                        search = search,
                        actions = actions,
                        modifier = Modifier.width(280.dp).fillMaxHeight(),
                    )
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    ProblemStrip(problem, s) { offset -> value = value.copy(selection = TextRange(offset, offset)) }
                    CodeSurface(
                        value = value,
                        path = current,
                        matches = matches,
                        matchIndex = matchIndex,
                        onValueChange = { edit(it) },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
            EditorBottomBar(
                onSearch = { if (wide) panelTab = EditorPanel.Search else openPanel(EditorPanel.Search) },
                onMore = { if (wide) panelTab = EditorPanel.Code else openPanel(EditorPanel.Code) },
                onDrag = { if (wide) panelTab = EditorPanel.Files else openPanel(EditorPanel.Files) },
            )
        }
    }

    if (!wide) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val panelWidth = minOf(maxWidth * 0.92f, 360.dp)
            AnimatedVisibility(
                visible = panelOpen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f))
                        .clickable { panelOpen = false },
                )
            }
            AnimatedVisibility(
                visible = panelOpen,
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it },
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                Surface(color = EditorSkin.page, modifier = Modifier.width(panelWidth).fillMaxHeight().testTag("side-panel")) {
                    SidePanelBody(
                        model = model,
                        tab = panelTab,
                        onTab = { panelTab = it },
                        tree = tree,
                        current = current,
                        preparing = preparing,
                        collapsed = collapsedFolders,
                        onToggleFolder = {
                            collapsedFolders = if (it in collapsedFolders) collapsedFolders - it else collapsedFolders + it
                        },
                        onPick = { panelOpen = false; openFile(it) },
                        query = query,
                        replacement = replacement,
                        matches = matches.size,
                        matchIndex = matchIndex,
                        search = search,
                        actions = PanelActions(
                            onNewFile = { panelOpen = false; actions.onNewFile() },
                            onRegenerate = { panelOpen = false; actions.onRegenerate() },
                            onApply = { panelOpen = false; actions.onApply() },
                            onShareZip = { panelOpen = false; actions.onShareZip() },
                        ),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    if (newFileOpen) {
        AppDialog(
            onDismissRequest = { newFileOpen = false },
            title = { Text(s.newFile) },
            text = {
                AppField(
                    value = newFilePath,
                    onValueChange = { newFilePath = it },
                    placeholder = { Text(s.filePathHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new-file-path"),
                )
            },
            confirmButton = {
                TextPill(
                    enabled = newFilePath.isNotBlank(),
                    onClick = {
                        val f = workspace
                        val path = newFilePath.trim()
                        newFileOpen = false
                        if (f != null && path.isNotBlank()) {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { f.create(path) }
                                if (ok) {
                                    tree = withContext(Dispatchers.IO) { f.list() }
                                    openFile(path)
                                } else {
                                    model.announce(s.invalidProject)
                                }
                            }
                        }
                    },
                ) { Text(s.create) }
            },
            dismissButton = { TextPill(onClick = { newFileOpen = false }) { Text(s.cancel) } },
        )
    }

    if (regenerateOpen) {
        AppDialog(
            onDismissRequest = { regenerateOpen = false },
            title = { Text(s.regenerate) },
            text = { Text(s.regenerateBody) },
            confirmButton = {
                TextPill(onClick = {
                    regenerateOpen = false
                    val f = workspace
                    val d = doc
                    if (f != null && d != null) {
                        scope.launch {
                            preparing = true
                            withContext(Dispatchers.IO) { f.regenerate(d) }
                            preparing = false
                            reload++
                        }
                    }
                }) { Text(s.regenerate) }
            },
            dismissButton = { TextPill(onClick = { regenerateOpen = false }) { Text(s.cancel) } },
        )
    }
}

private class SearchHandlers(
    val onQuery: (String) -> Unit,
    val onReplacement: (String) -> Unit,
    val onPrev: () -> Unit,
    val onNext: () -> Unit,
    val onReplace: () -> Unit,
    val onReplaceAll: () -> Unit,
)

private class PanelActions(
    val onNewFile: () -> Unit,
    val onRegenerate: () -> Unit,
    val onApply: () -> Unit,
    val onShareZip: () -> Unit,
)

/** one flat bar: the project and the panel on the right, the actions on the left */
@Composable
private fun EditorTopBar(
    projectName: String,
    saved: Boolean,
    showSidebar: Boolean,
    onBack: () -> Unit,
    onSidebar: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    undoEnabled: Boolean,
    onRedo: () -> Unit,
    redoEnabled: Boolean,
    onRun: () -> Unit,
    menuOpen: Boolean,
    onMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onNewFile: () -> Unit,
    onRegenerate: () -> Unit,
    onShareZip: () -> Unit,
    onApply: () -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).background(EditorSkin.bar)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(M3Icons.of("arrow_back"), s.back, onBack, container = Color.Transparent, tint = EditorSkin.ink)
            if (showSidebar) {
                IconBtn(M3Icons.of("menu"), s.files, onSidebar, container = Color.Transparent, tint = EditorSkin.ink)
            }
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    projectName,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EditorSkin.ink,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (saved) s.savedState else s.unsavedState,
                    style = TextStyle(fontSize = 11.sp, color = if (saved) EditorSkin.muted else EditorSkin.accent),
                    maxLines = 1,
                )
            }
            IconBtn(M3Icons.of("save"), s.save, onSave, container = Color.Transparent, tint = EditorSkin.ink)
            IconBtn(M3Icons.of("undo"), s.undo, onUndo, enabled = undoEnabled, container = Color.Transparent, tint = EditorSkin.ink)
            IconBtn(M3Icons.of("redo"), s.redo, onRedo, enabled = redoEnabled, container = Color.Transparent, tint = EditorSkin.ink)
            IconBtn(
                M3Icons.of("play_arrow"), s.preview, onRun,
                container = EditorSkin.accent, tint = Color.White, size = 36.dp,
            )
            Box {
                IconBtn(M3Icons.of("more_vert"), s.more, onMenu, container = Color.Transparent, tint = EditorSkin.ink)
                AppMenu(expanded = menuOpen, onDismissRequest = onDismissMenu) {
                    DropdownMenuItem(text = { Text(s.newFile) }, onClick = onNewFile)
                    DropdownMenuItem(text = { Text(s.regenerate) }, onClick = onRegenerate)
                    DropdownMenuItem(text = { Text(s.shareZip) }, onClick = onShareZip)
                    DropdownMenuItem(text = { Text(s.applyCode) }, onClick = onApply)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
    }
}

/** a capsule per open file, its own icon, and an arrow that lists them all when they do not fit */
@Composable
private fun FileTabs(tabs: List<String>, current: String?, onPick: (String) -> Unit, onClose: (String) -> Unit) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    var allOpen by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth().background(EditorSkin.bar), verticalAlignment = Alignment.CenterVertically) {
            if (tabs.isEmpty()) {
                Text(
                    s.filesReady,
                    style = TextStyle(fontSize = 12.sp, color = EditorSkin.muted),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                )
            } else {
                LazyRow(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(tabs, key = { it }) { path ->
                        TabCapsule(path, path == current, { onPick(path) }, { onClose(path) })
                    }
                }
            }
            Box {
                IconBtn(
                    M3Icons.of("arrow_drop_down"), s.allOpenFiles, { allOpen = true },
                    container = Color.Transparent, tint = EditorSkin.muted,
                )
                DropdownMenu(expanded = allOpen, onDismissRequest = { allOpen = false }) {
                    tabs.forEach { path ->
                        DropdownMenuItem(
                            text = { Text(path.substringAfterLast('/'), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(M3Icons.of(fileIcon(path)), null, Modifier.size(16.dp)) },
                            trailingIcon = {
                                if (path == current) Icon(M3Icons.of("check"), null, Modifier.size(16.dp), tint = EditorSkin.accent)
                            },
                            onClick = { allOpen = false; onPick(path) },
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
    }
}

@Composable
private fun TabCapsule(path: String, selected: Boolean, onPick: () -> Unit, onClose: () -> Unit) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) EditorSkin.active else Color.Transparent)
            .clickable(onClick = onPick)
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            M3Icons.of(fileIcon(path)), null,
            Modifier.size(16.dp),
            tint = if (selected) EditorSkin.accent else EditorSkin.muted,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            path.substringAfterLast('/'),
            style = TextStyle(
                fontSize = 12.5.sp,
                color = if (selected) EditorSkin.ink else EditorSkin.muted,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp),
        )
        IconBtn(M3Icons.of("close"), s.close, onClose, container = Color.Transparent, tint = EditorSkin.muted, size = 24.dp)
    }
}

/** where the file lives, and the two things a person wants from here */
@Composable
private fun PathBar(path: String?, showDesign: Boolean, onCode: () -> Unit, onDesign: () -> Unit) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).background(EditorSkin.page).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text("app", style = TextStyle(fontSize = 12.sp, color = EditorSkin.muted), maxLines = 1)
            val parts = path?.split('/')?.filter { it.isNotBlank() } ?: emptyList()
            parts.forEach { part ->
                Text("  ›  ", style = TextStyle(fontSize = 12.sp, color = EditorSkin.muted), maxLines = 1)
                Text(
                    part,
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = EditorSkin.ink,
                        fontWeight = if (part == parts.last()) FontWeight.Medium else FontWeight.Normal,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Capsule(s.codeLabel, onCode, selected = !showDesign)
        Spacer(Modifier.width(6.dp))
        Capsule(s.design, onDesign, selected = showDesign)
    }
}

/** the bottom of the editor: a handle to pull, and two named ways in */
@Composable
private fun EditorBottomBar(onSearch: () -> Unit, onMore: () -> Unit, onDrag: () -> Unit) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column(Modifier.fillMaxWidth().background(EditorSkin.bar)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
        Box(
            Modifier.fillMaxWidth().height(48.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(onDragEnd = { onDrag() }, onHorizontalDrag = { _, _ -> })
                }
                .clickable(onClick = onDrag),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.width(44.dp).height(4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(EditorSkin.line),
            )
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            BottomItem(M3Icons.of("search"), s.search, onSearch)
            BottomItem(M3Icons.of("more_vert"), s.more, onMore)
        }
    }
}

@Composable
private fun BottomItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .semantics { contentDescription = label }
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = EditorSkin.ink)
        Spacer(Modifier.height(2.dp))
        Text(label, style = TextStyle(fontSize = 10.5.sp, color = EditorSkin.muted), maxLines = 1)
    }
}

/** the side panel: three tabs, the project's head, then the files */
@Composable
private fun SidePanelBody(
    model: AppModel,
    tab: EditorPanel,
    onTab: (EditorPanel) -> Unit,
    tree: List<ProjectFile>,
    current: String?,
    preparing: Boolean,
    collapsed: Set<String>,
    onToggleFolder: (String) -> Unit,
    onPick: (String) -> Unit,
    query: String,
    replacement: String,
    matches: Int,
    matchIndex: Int,
    search: SearchHandlers,
    actions: PanelActions,
    modifier: Modifier = Modifier,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column(modifier.background(EditorSkin.bar)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PanelTab(s.files, tab == EditorPanel.Files) { onTab(EditorPanel.Files) }
            PanelTab(s.search, tab == EditorPanel.Search) { onTab(EditorPanel.Search) }
            PanelTab(s.codeLabel, tab == EditorPanel.Code) { onTab(EditorPanel.Code) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
        when (tab) {
            EditorPanel.Files -> {
                ProjectHead(
                    name = model.doc?.title?.ifBlank { s.project } ?: s.project,
                    units = tree.size,
                    onNewFile = actions.onNewFile,
                    onRegenerate = actions.onRegenerate,
                    onApply = actions.onApply,
                )
                FileTree(tree, current, preparing, collapsed, onToggleFolder, onPick)
            }
            EditorPanel.Search -> SearchPanel(query, replacement, matches, matchIndex, search)
            EditorPanel.Code -> CodeActionsPanel(actions)
        }
    }
}

@Composable
private fun PanelTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
            .background(if (selected) EditorSkin.active else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = TextStyle(
                fontSize = 12.5.sp,
                color = if (selected) EditorSkin.accent else EditorSkin.muted,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ProjectHead(name: String, units: Int, onNewFile: () -> Unit, onRegenerate: () -> Unit, onApply: () -> Unit) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(EditorSkin.accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                name.trim().take(1).ifBlank { "B" },
                style = TextStyle(fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.SemiBold),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = TextStyle(fontSize = 13.5.sp, color = EditorSkin.ink, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "$units · ${s.files}",
                style = TextStyle(fontSize = 11.sp, color = EditorSkin.muted),
                maxLines = 1,
            )
        }
        IconBtn(M3Icons.of("add"), s.newFile, onNewFile, container = Color.Transparent, tint = EditorSkin.ink, size = 36.dp)
        IconBtn(M3Icons.of("refresh"), s.regenerate, onRegenerate, container = Color.Transparent, tint = EditorSkin.ink, size = 36.dp)
        IconBtn(M3Icons.of("check"), s.applyCode, onApply, container = Color.Transparent, tint = EditorSkin.accent, size = 36.dp)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
}

/** folders fold; each file carries the mark of what it is */
@Composable
private fun FileTree(
    files: List<ProjectFile>,
    current: String?,
    preparing: Boolean,
    collapsed: Set<String>,
    onToggleFolder: (String) -> Unit,
    onPick: (String) -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    if (files.isEmpty()) {
        Text(
            if (preparing) s.loading else s.filesReady,
            style = TextStyle(fontSize = 12.sp, color = EditorSkin.muted),
            modifier = Modifier.padding(16.dp),
        )
        return
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        var lastFolder = ""
        files.forEach { f ->
            val folder = f.folder
            if (folder != lastFolder) {
                lastFolder = folder
                if (folder.isNotEmpty()) {
                    val isCollapsed = folder in collapsed
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onToggleFolder(folder) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            M3Icons.of(if (isCollapsed) "chevron_right" else "arrow_drop_down"), null,
                            Modifier.size(18.dp), tint = EditorSkin.muted,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(M3Icons.of("folder_open"), null, Modifier.size(16.dp), tint = EditorSkin.muted)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            folder,
                            style = TextStyle(fontSize = 12.sp, color = EditorSkin.muted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (folder.isNotEmpty() && folder in collapsed) return@forEach
            val selected = f.path == current
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .background(if (selected) EditorSkin.active else Color.Transparent)
                    .clickable { onPick(f.path) }
                    .padding(start = if (folder.isEmpty()) 12.dp else 34.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    M3Icons.of(fileIcon(f.path)), null,
                    Modifier.size(16.dp),
                    tint = if (selected) EditorSkin.accent else EditorSkin.muted,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    f.name,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        color = EditorSkin.ink,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SearchPanel(
    query: String,
    replacement: String,
    matches: Int,
    index: Int,
    search: SearchHandlers,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppField(
            value = query,
            onValueChange = search.onQuery,
            placeholder = { Text(s.find) },
            singleLine = true,
            leadingIcon = { Icon(M3Icons.of("search"), null, Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth().testTag("find-field"),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (query.isBlank()) "" else if (matches == 0) s.noMatches else "${index + 1}/$matches",
                style = TextStyle(fontSize = 11.sp, color = EditorSkin.muted),
                modifier = Modifier.weight(1f),
            )
            IconBtn(M3Icons.of("arrow_upward"), s.previous, search.onPrev, container = Color.Transparent, tint = EditorSkin.ink)
            IconBtn(M3Icons.of("arrow_downward"), s.next, search.onNext, container = Color.Transparent, tint = EditorSkin.ink)
        }
        AppField(
            value = replacement,
            onValueChange = search.onReplacement,
            placeholder = { Text(s.replace) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("replace-field"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Capsule(s.replace, search.onReplace, tonal = true)
            Capsule(s.replaceAllAction, search.onReplaceAll, tonal = true)
        }
    }
}

@Composable
private fun CodeActionsPanel(actions: PanelActions) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrimaryCapsule(s.newFile, actions.onNewFile, icon = M3Icons.of("add"), modifier = Modifier.fillMaxWidth())
        Capsule(s.regenerate, actions.onRegenerate, tonal = true, icon = M3Icons.of("refresh"), modifier = Modifier.fillMaxWidth())
        Capsule(s.applyCode, actions.onApply, tonal = true, icon = M3Icons.of("check"), modifier = Modifier.fillMaxWidth())
        Capsule(s.shareZip, actions.onShareZip, icon = M3Icons.of("share"), modifier = Modifier.fillMaxWidth())
    }
}

/** the mark of a file type: one shape per kind, so the tree reads before it is read */
private fun fileIcon(path: String): String = when (path.substringAfterLast('.', "")) {
    "json" -> "data_object"
    "kt", "kts" -> "code"
    "xml" -> "article"
    "md" -> "menu_book"
    "png", "jpg", "jpeg", "webp", "svg" -> "image"
    "properties", "pro", "gradle" -> "tune"
    else -> "description"
}

/** what the scan found, or nothing at all when the file type is one it can judge and found it clean */
@Composable
private fun ProblemStrip(problem: CodeText.Problem?, s: ai.m3ecanvas.core.Strings, onJump: (Int) -> Unit) {
    if (problem == null) return
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).background(Color(0xFFFDECEA)).testTag("problem-strip")
            .clickable { onJump(problem.offset) }.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(M3Icons.of("warning"), null, Modifier.size(15.dp), tint = Color(0xFF8C1D18))
        Spacer(Modifier.width(6.dp))
        Text(
            s.problemAt(problem.line, problem.message),
            style = TextStyle(fontSize = 11.5.sp, color = Color(0xFF8C1D18)),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The code itself: numbers on the left, the line under the cursor lit, guides where the indentation
 * is, and a hard left-to-right direction so a JSON object never reads backwards in Arabic.
 */
@Composable
private fun CodeSurface(
    value: TextFieldValue,
    path: String?,
    matches: List<IntRange>,
    matchIndex: Int,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    if (path == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(s.filesReady, style = TextStyle(fontSize = 12.sp, color = EditorSkin.muted))
        }
        return
    }
    val language = remember(path) { ProjectFile(path, 0).language }
    val tokens = remember(value.text, language) { CodeText.tokens(value.text, language) }
    val codeStyle = remember {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = EditorSkin.codeSize.sp,
            lineHeight = EditorSkin.codeLine.sp,
            color = EditorSkin.ink,
        )
    }
    val lines = remember(value.text) { CodeText.lineCount(value.text) }
    val lineIndex = remember(value.text, value.selection.start) {
        value.text.take(value.selection.start.coerceIn(0, value.text.length)).count { it == '\n' }
    }
    val digits = remember(lines) { lines.toString().length.coerceAtLeast(2) }
    val lineHeightPx = with(LocalDensity.current) { EditorSkin.codeLine.sp.toPx() }
    val measurer = rememberTextMeasurer()
    val charWidth = remember(measurer) { measurer.measure(AnnotatedString("0000"), codeStyle).size.width / 4f }
    /* the longest line decides the field's width, so a long line scrolls instead of wrapping */
    val longestLine = remember(value.text) { value.text.lineSequence().maxOfOrNull { it.length } ?: 0 }
    val density = LocalDensity.current
    val contentWidth = with(density) { (longestLine * charWidth).toDp() } + 24.dp
    val transformation = remember(tokens, matches, matchIndex) {
        HighlightTransformation(tokens, matches, matches.getOrNull(matchIndex))
    }
    val gutterNumbers = remember(value.text, lines, lineIndex) {
        buildAnnotatedString {
            for (i in 0 until lines) {
                if (i > 0) append("\n")
                val number = (i + 1).toString()
                if (i == lineIndex) {
                    withStyle(SpanStyle(color = EditorSkin.accent, fontWeight = FontWeight.SemiBold)) { append(number) }
                } else {
                    append(number)
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.background(EditorSkin.page).testTag("code-area")) {
            val viewportHeight = maxHeight
            val viewportWidth = maxWidth
            val gutterWidth = (digits * 8 + 26).dp
            val contentHeight = with(LocalDensity.current) { (lines * EditorSkin.codeLine).dp } + 32.dp
            val tall = if (contentHeight > viewportHeight) contentHeight else viewportHeight
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            Row(Modifier.fillMaxSize().verticalScroll(vScroll)) {
                Box(
                    Modifier.width(gutterWidth).heightIn(min = tall).background(EditorSkin.bar),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Text(
                        gutterNumbers,
                        style = codeStyle.copy(color = EditorSkin.muted.copy(alpha = 0.75f), textAlign = TextAlign.End),
                        modifier = Modifier.padding(top = 8.dp, end = 10.dp, bottom = 24.dp),
                    )
                }
                Box(Modifier.width(1.dp).heightIn(min = tall).background(EditorSkin.line))
                Box(Modifier.weight(1f).horizontalScroll(hScroll)) {
                    val roomForCode = if (viewportWidth > gutterWidth) viewportWidth - gutterWidth - 1.dp else 0.dp
                    Box(
                        Modifier
                            .widthIn(min = if (contentWidth > roomForCode) contentWidth else roomForCode)
                            .heightIn(min = tall)
                            .padding(top = 8.dp, start = 12.dp, end = 24.dp, bottom = 24.dp),
                    ) {
                        Canvas(Modifier.matchParentSize()) {
                            if (lineIndex * lineHeightPx < size.height) {
                                drawRect(
                                    color = EditorSkin.currentLine,
                                    topLeft = Offset(0f, lineIndex * lineHeightPx),
                                    size = Size(size.width, lineHeightPx),
                                )
                            }
                            var level = 1
                            while (level <= 24) {
                                val x = 12.dp.toPx() + charWidth * 4 * level
                                if (x > size.width) break
                                drawLine(
                                    color = EditorSkin.guide,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f,
                                )
                                level++
                            }
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            modifier = Modifier.fillMaxWidth().testTag("code-field"),
                            textStyle = codeStyle,
                            cursorBrush = SolidColor(EditorSkin.accent),
                            visualTransformation = transformation,
                        )
                    }
                }
            }
        }
    }
}

/** colours the text without moving a character: the offset mapping is the identity */
private class HighlightTransformation(
    private val tokens: List<Token>,
    private val matches: List<IntRange>,
    private val active: IntRange?,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = buildAnnotatedString {
            append(text.text)
            tokens.forEach { token ->
                val color = when (token.kind) {
                    TokenKind.Comment -> EditorSkin.comment
                    TokenKind.String -> EditorSkin.string
                    TokenKind.Number -> EditorSkin.number
                    TokenKind.Keyword -> EditorSkin.keyword
                    TokenKind.Annotation -> EditorSkin.annotation
                    TokenKind.Tag -> EditorSkin.tag
                }
                addStyle(SpanStyle(color = color), token.start, token.end)
            }
            matches.forEach { r ->
                addStyle(SpanStyle(background = if (r == active) EditorSkin.activeMatch else EditorSkin.match), r.first, r.last + 1)
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }

    override fun equals(other: Any?): Boolean = other is HighlightTransformation &&
        other.tokens == tokens && other.matches == matches && other.active == active

    override fun hashCode(): Int = tokens.hashCode() * 31 + matches.hashCode() * 7 + (active?.hashCode() ?: 0)
}
