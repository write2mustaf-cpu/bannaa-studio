package ai.m3ecanvas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import ai.m3ecanvas.ui.components.AppDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import ai.m3ecanvas.ui.components.AppField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import ai.m3ecanvas.ui.components.TextPill
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.data.ProjectFile
import ai.m3ecanvas.data.ProjectFiles
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.AppMenu
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.editor.CodeText
import ai.m3ecanvas.ui.editor.EditHistory
import ai.m3ecanvas.ui.editor.TokenKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The project as files: a tree on the left (a sheet on a phone), tabs, a highlighted editor with line
 * numbers, find and replace, undo and autosave. `design.json` is the same document the designer and
 * the on-device build read, so editing it here and pressing Apply changes the project itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var matchIndex by remember { mutableStateOf(0) }
    var treeSheet by remember { mutableStateOf(false) }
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
            if (first != null) openFile(first.path) else { current = null; value = TextFieldValue("") }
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
        if (next.text == value.text) { value = next; return }
        history.record(value.text)
        value = next
        saved = false
    }

    fun jumpToMatch() {
        if (matches.isEmpty()) return
        val r = matches[matchIndex.coerceIn(0, matches.lastIndex)]
        value = value.copy(selection = TextRange(r.first, r.last + 1))
    }

    val wide = LocalConfiguration.current.screenWidthDp >= 720

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(M3Icons.of("arrow_back"), s.back, { model.go(Route.Designer) })
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(
                        current?.substringAfterLast('/') ?: s.codeEditor,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (saved) s.savedState else s.unsavedState,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (saved) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    )
                }
                if (!wide) {
                    IconBtn(M3Icons.of("folder_open"), s.files, { treeSheet = true })
                }
                IconBtn(M3Icons.of("undo"), s.undo, {
                    history.undo(value.text)?.let { value = TextFieldValue(it, TextRange(it.length)); saved = false }
                }, enabled = history.canUndo)
                IconBtn(M3Icons.of("redo"), s.redo, {
                    history.redo(value.text)?.let { value = TextFieldValue(it, TextRange(it.length)); saved = false }
                }, enabled = history.canRedo)
                IconBtn(M3Icons.of("search"), s.search, { searchOpen = !searchOpen }, selected = searchOpen)
                Box {
                    IconBtn(M3Icons.of("more_vert"), s.more, { menuOpen = true })
                    AppMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(s.newFile) },
                            onClick = { menuOpen = false; newFilePath = ""; newFileOpen = true },
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(s.regenerate) },
                            onClick = { menuOpen = false; regenerateOpen = true },
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(s.shareZip) },
                            onClick = {
                                menuOpen = false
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
                            },
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(s.applyCode) },
                            onClick = {
                                menuOpen = false
                                if (current == ProjectFiles.DESIGN) {
                                    if (!model.applyDocText(value.text)) model.announce(s.invalidJson)
                                } else model.announce(s.filesReady)
                            },
                        )
                    }
                }
            }
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            if (searchOpen) {
                SearchBar(
                    query = query,
                    replacement = replacement,
                    matches = matches.size,
                    index = matchIndex,
                    onQuery = { query = it; matchIndex = 0 },
                    onReplacement = { replacement = it },
                    onPrev = { matchIndex = (matchIndex - 1 + matches.size.coerceAtLeast(1)) % matches.size.coerceAtLeast(1); jumpToMatch() },
                    onNext = { matchIndex = (matchIndex + 1) % matches.size.coerceAtLeast(1); jumpToMatch() },
                    onReplace = {
                        val r = matches.getOrNull(matchIndex) ?: return@SearchBar
                        val next = value.text.replaceRange(r.first, r.last + 1, replacement)
                        history.record(value.text)
                        value = TextFieldValue(next, TextRange(r.first + replacement.length))
                        saved = false
                    },
                    onReplaceAll = {
                        val next = CodeText.replaceAll(value.text, query, replacement)
                        if (next != value.text) {
                            history.record(value.text)
                            value = TextFieldValue(next)
                            saved = false
                        }
                    },
                    onClose = { searchOpen = false },
                )
            }
            Row(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant)) {}
            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        FileTree(tree, current, Modifier.width(240.dp).fillMaxHeight(), preparing) { openFile(it) }
                        Column(Modifier.weight(1f)) {
                            Tabs(tabs, current, { openFile(it) }, { p -> tabs = tabs - p; if (current == p) tabs.lastOrNull()?.let { openFile(it) } ?: run { current = null; value = TextFieldValue("") } })
                            ProblemStrip(problem, s) { offset -> value = value.copy(selection = TextRange(offset, offset)) }
                            EditorPane(value, current, matches, matchIndex, { edit(it) }, Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Tabs(tabs, current, { openFile(it) }, { p -> tabs = tabs - p; if (current == p) tabs.lastOrNull()?.let { openFile(it) } ?: run { current = null; value = TextFieldValue("") } })
                        ProblemStrip(problem, s) { offset -> value = value.copy(selection = TextRange(offset, offset)) }
                        EditorPane(value, current, matches, matchIndex, { edit(it) }, Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (treeSheet) {
        ModalBottomSheet(
            onDismissRequest = { treeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = ai.m3ecanvas.ui.theme.Radii.sheet,
            dragHandle = {
                Box(Modifier.padding(top = 10.dp, bottom = 4.dp).size(width = 40.dp, height = 4.dp)
                    .clip(ai.m3ecanvas.ui.theme.Radii.pill).background(MaterialTheme.colorScheme.outlineVariant))
            },
        ) {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                Text(s.files, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                FileTree(tree, current, Modifier.fillMaxWidth(), preparing) { treeSheet = false; openFile(it) }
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
                                if (ok) { tree = withContext(Dispatchers.IO) { f.list() }; openFile(path) }
                                else model.announce(s.invalidProject)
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

@Composable
private fun SearchBar(
    query: String,
    replacement: String,
    matches: Int,
    index: Int,
    onQuery: (String) -> Unit,
    onReplacement: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReplace: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppField(
                value = query,
                onValueChange = onQuery,
                placeholder = { Text(s.find) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("find-field"),
            )
            Text(
                if (query.isBlank()) "" else if (matches == 0) s.noMatches else "${index + 1}/$matches",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            IconBtn(M3Icons.of("arrow_upward"), s.previous, onPrev, size = 32.dp)
            IconBtn(M3Icons.of("arrow_downward"), s.next, onNext, size = 32.dp)
            IconBtn(M3Icons.of("close"), s.close, onClose, size = 32.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppField(
                value = replacement,
                onValueChange = onReplacement,
                placeholder = { Text(s.replace) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("replace-field"),
            )
            Spacer(Modifier.width(6.dp))
            Capsule(s.replace, onReplace, tonal = true)
            Spacer(Modifier.width(6.dp))
            Capsule(s.replaceAllAction, onReplaceAll, tonal = true)
        }
    }
}

/** what the scan found, or nothing at all when the file type is one it can judge and found it clean */
@Composable
private fun ProblemStrip(problem: CodeText.Problem?, s: ai.m3ecanvas.core.Strings, onJump: (Int) -> Unit) {
    if (problem == null) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth().testTag("problem-strip").clickable { onJump(problem.offset) },
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(M3Icons.of("warning"), null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(6.dp))
            Text(
                s.problemAt(problem.line, problem.message),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Tabs(tabs: List<String>, current: String?, onPick: (String) -> Unit, onClose: (String) -> Unit) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    if (tabs.isEmpty()) {
        Text(s.filesReady, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
        return
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { path ->
            val selected = path == current
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.clickable { onPick(path) },
            ) {
                Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        path.substringAfterLast('/'),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                    IconBtn(M3Icons.of("close"), s.close, { onClose(path) }, size = 24.dp)
                }
            }
        }
    }
}

@Composable
private fun FileTree(
    files: List<ProjectFile>,
    current: String?,
    modifier: Modifier,
    preparing: Boolean,
    onPick: (String) -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    if (files.isEmpty()) {
        Text(
            if (preparing) s.loading else s.filesReady,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(12.dp),
        )
        return
    }
    Column(modifier.verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        var lastFolder = ""
        files.forEach { f ->
            if (f.folder != lastFolder && f.folder.isNotEmpty()) {
                lastFolder = f.folder
                Text(
                    f.folder,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp),
                )
            }
            val selected = f.path == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPick(f.path) }
                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(f.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun EditorPane(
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
            Text(s.filesReady, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val language = remember(path) { languageOf(path) }
    val colors = HighlightColors(
        keyword = MaterialTheme.colorScheme.primary,
        string = MaterialTheme.colorScheme.tertiary,
        comment = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        number = MaterialTheme.colorScheme.secondary,
        annotation = MaterialTheme.colorScheme.primary,
        tag = MaterialTheme.colorScheme.secondary,
        match = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        activeMatch = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
    )
    val transformation = remember(language, matches, matchIndex, colors) {
        HighlightTransformation(language, matches, matches.getOrNull(matchIndex), colors)
    }
    val lines = remember(value.text) { CodeText.lineCount(value.text) }
    val digits = remember(lines) { lines.toString().length.coerceAtLeast(2) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val viewport = maxHeight
        val vScroll = rememberScrollState()
        val hScroll = rememberScrollState()
        Row(Modifier.fillMaxSize().verticalScroll(vScroll)) {
            Column(
                Modifier
                    .width((digits * 9 + 16).dp)
                    .padding(top = 10.dp, end = 6.dp)
                    .testTag("code-gutter"),
                horizontalAlignment = Alignment.End,
            ) {
                repeat(lines) { i ->
                    Text(
                        "${i + 1}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = viewport)
                    .horizontalScroll(hScroll)
                    .padding(top = 10.dp, bottom = 24.dp, end = 12.dp),
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth().testTag("code-field"),
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                    visualTransformation = transformation,
                )
            }
        }
    }
}

private fun languageOf(path: String): String = ProjectFile(path, 0).language

/** colours the text without moving a character: the offset mapping is the identity */
private class HighlightTransformation(
    private val language: String,
    private val matches: List<IntRange>,
    private val active: IntRange?,
    private val colors: HighlightColors,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val styled = buildAnnotatedString {
            append(source)
            CodeText.tokens(source, language).forEach { token ->
                val color = when (token.kind) {
                    TokenKind.Comment -> colors.comment
                    TokenKind.String -> colors.string
                    TokenKind.Number -> colors.number
                    TokenKind.Keyword -> colors.keyword
                    TokenKind.Annotation -> colors.annotation
                    TokenKind.Tag -> colors.tag
                }
                addStyle(SpanStyle(color = color), token.start, token.end)
            }
            matches.forEach { r ->
                addStyle(SpanStyle(background = if (r == active) colors.activeMatch else colors.match), r.first, r.last + 1)
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }

    override fun equals(other: Any?): Boolean = other is HighlightTransformation &&
        other.language == language && other.matches == matches && other.active == active && other.colors == colors

    override fun hashCode(): Int = language.hashCode() * 31 + matches.hashCode() * 7 + (active?.hashCode() ?: 0) + colors.hashCode()
}

private data class HighlightColors(
    val keyword: Color,
    val string: Color,
    val comment: Color,
    val number: Color,
    val annotation: Color,
    val tag: Color,
    val match: Color,
    val activeMatch: Color,
)
