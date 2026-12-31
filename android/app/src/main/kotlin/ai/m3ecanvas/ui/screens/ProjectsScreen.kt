package ai.m3ecanvas.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.heightIn
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import ai.m3ecanvas.ui.components.AppField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import ai.m3ecanvas.ui.components.TextPill
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.FRAME_LABEL_H
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.frameSizeOf
import ai.m3ecanvas.core.groupBounds
import ai.m3ecanvas.core.layoutOf
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.data.ProjectMeta
import ai.m3ecanvas.data.ProjectBundleCodec
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.canvas.PartView
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.Logo
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.components.SectionTitle
import ai.m3ecanvas.ui.theme.toColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(model: AppModel) {
    val s = model.strings
    val context = LocalContext.current
    val density = LocalDensity.current.density
    var query by remember { mutableStateOf("") }
    var renameId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var docs by remember { mutableStateOf<Map<String, Doc>>(emptyMap()) }
    var createMenu by remember { mutableStateOf(false) }
    var importMenu by remember { mutableStateOf(false) }
    var pasteOpen by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var exportMenu by remember { mutableStateOf(false) }
    var exportId by remember { mutableStateOf<String?>(null) }
    var codeFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingSave by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }

    /* a zip or a .bnaa comes in through the system picker, and the project it holds is put back as it was */
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            val name = displayName(context, uri)
            if (bytes == null) model.notice = model.strings.importFailed else model.importFile(bytes, name)
        }
    }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pending = pendingSave
        pendingSave = null
        if (uri != null && pending != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pending.first) } != null
            }.getOrDefault(false)
            model.notice = if (ok) model.strings.exportReady else model.strings.importFailed
        }
    }

    /* every project's document, read once, for the live preview in each card */
    LaunchedEffect(model.metas) {
        docs = withContext(Dispatchers.IO) {
            model.metas.mapNotNull { m -> model.docFor(m.id, m.updatedAt)?.let { m.id to it } }.toMap()
        }
    }

    val shown = model.metas.filter { it.title.contains(query, true) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Logo(size = 38.dp)
                    Spacer(Modifier.weight(1f))
                    /* the assistant keeps its disc, the settings its own circle: two doors, one gap apart */
                    ai.m3ecanvas.ui.components.AiDisc(M3Icons.of("smart_toy"), s.ai, { model.go(Route.AiChat) }, size = 46.dp)
                    Spacer(Modifier.width(8.dp))
                    IconBtn(
                        M3Icons.of("settings"), s.settings, { model.go(Route.Settings) },
                        modifier = Modifier.testTag("projects-settings"),
                        size = 46.dp,
                    )
                }
                Spacer(Modifier.height(8.dp))
                AppField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchProjects) },
                    leadingIcon = { Icon(M3Icons.of("search"), null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconBtn(M3Icons.of("close"), s.clearSearch, { query = "" }, size = 32.dp)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        floatingActionButton = {
            /* a pill of its own: the theme colour, white label, and a lift above the grid */
            Surface(
                onClick = { createMenu = true },
                shape = ai.m3ecanvas.ui.theme.Radii.pill,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = ai.m3ecanvas.ui.theme.Lift.dock,
                modifier = Modifier.testTag("create-project").height(56.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 22.dp).fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(M3Icons.of("add"), null, Modifier.size(22.dp))
                    Text(s.createProject, style = MaterialTheme.typography.labelLarge)
                }
            }
        },
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(180.dp),
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (model.metas.isNotEmpty() && query.isBlank()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    SectionTitle(s.projects)
                }
            }
            if (query.isBlank()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth()) {
                        SectionTitle(s.readyTemplates)
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ai.m3ecanvas.core.Templates.all.forEach { t ->
                                TemplateCard(t, s) { model.createFromTemplate(t.key) }
                            }
                        }
                    }
                }
            }
            if (shown.isEmpty()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (query.isBlank()) {
                                Logo(size = 72.dp)
                                Spacer(Modifier.height(16.dp))
                            }
                            Text(
                                if (query.isBlank()) s.projectsEmptyTitle else s.noProjectMatches,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (query.isBlank()) s.projectsEmptyBody else s.noProjectMatchesBody(query),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            if (query.isBlank()) {
                                Spacer(Modifier.height(20.dp))
                                PrimaryCapsule(s.createProject, { createMenu = true })
                            }
                        }
                    }
                }
            }
            items(shown, key = { it.id }) { meta ->
                ProjectCard(
                    meta = meta,
                    doc = docs[meta.id],
                    model = model,
                    onOpen = { model.open(meta.id) },
                    onCode = { model.open(meta.id); model.go(Route.Code) },
                    onRename = { renameId = meta.id; renameText = meta.title },
                    onDuplicate = { model.duplicateProject(meta.id) },
                    onExport = { exportId = meta.id },
                    onDelete = { deleteId = meta.id },
                )
            }
        }
    }

    /* ---------- create: a blank project, a project coming in, or a project going out ---------- */
    if (createMenu) {
        AppDialog(
            onDismissRequest = { createMenu = false },
            title = { Text(s.createProject) },
            text = {
                Column {
                    ChoiceRow(s.blankProject, s.blankProjectBody, "create-blank", primary = true) {
                        createMenu = false
                        model.createNew()
                    }
                    ChoiceRow(s.codeEditor, s.codeEditorCreateBody, "create-code") {
                        createMenu = false
                        model.createNew()
                        model.go(Route.Code)
                    }
                    ChoiceRow(s.importProjectOption, s.importFromBnaaBody, "create-import") {
                        createMenu = false
                        importMenu = true
                    }
                    ChoiceRow(s.exportProjectOption, s.exportZipBody, "create-export") {
                        createMenu = false
                        exportMenu = true
                    }
                }
            },
            confirmButton = { TextPill(onClick = { createMenu = false }) { Text(s.cancel) } },
        )
    }

    if (importMenu) {
        AppDialog(
            onDismissRequest = { importMenu = false },
            title = { Text(s.importProjectOption) },
            text = {
                Column {
                    ChoiceRow(s.importFromZip, s.importFromZipBody, "import-zip", primary = true) {
                        importMenu = false
                        openFile.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    }
                    ChoiceRow(s.importFromCode, s.importFromCodeBody, "import-code") {
                        importMenu = false
                        pasteText = ""
                        pasteOpen = true
                    }
                    ChoiceRow(s.importFromBnaa, s.importFromBnaaBody, "import-bnaa") {
                        importMenu = false
                        openFile.launch(arrayOf("application/octet-stream", "*/*"))
                    }
                }
            },
            confirmButton = { TextPill(onClick = { importMenu = false }) { Text(s.cancel) } },
        )
    }

    if (pasteOpen) {
        AppDialog(
            onDismissRequest = { pasteOpen = false },
            title = { Text(s.importFromCode) },
            text = {
                AppField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    placeholder = { Text(s.pasteCodeHint) },
                    minLines = 6,
                    maxLines = 14,
                    modifier = Modifier.fillMaxWidth().testTag("paste-code"),
                )
            },
            confirmButton = {
                TextPill(
                    onClick = {
                        val text = pasteText
                        pasteOpen = false
                        model.importText(text)
                    },
                    enabled = pasteText.isNotBlank(),
                ) { Text(s.importProjectOption) }
            },
            dismissButton = { TextPill(onClick = { pasteOpen = false }) { Text(s.cancel) } },
        )
    }

    /* the create menu has no project in hand, so it asks which one; a card already knows */
    if (exportMenu) {
        AppDialog(
            onDismissRequest = { exportMenu = false },
            title = { Text(s.pickProjectToExport) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (model.metas.isEmpty()) {
                        Text(s.nothingToExport, style = MaterialTheme.typography.bodyMedium)
                    }
                    model.metas.forEach { m ->
                        ChoiceRow(m.title.ifBlank { s.untitledProject }, s.screensMany(m.screens), "export-pick-${m.id}") {
                            exportMenu = false
                            exportId = m.id
                        }
                    }
                }
            },
            confirmButton = { TextPill(onClick = { exportMenu = false }) { Text(s.cancel) } },
        )
    }

    val exportTarget = exportId
    if (exportTarget != null) {
        AppDialog(
            onDismissRequest = { exportId = null },
            title = { Text(s.exportProjectOption) },
            text = {
                Column {
                    ChoiceRow(s.exportZip, s.exportZipBody, "export-zip", primary = true) {
                        val b = model.bundleFor(exportTarget)
                        if (b == null) {
                            model.notice = s.nothingToExport
                        } else {
                            val name = ProjectBundleCodec.safeName(b.title)
                            pendingSave = ProjectBundleCodec.zipBytes(b, manifest = false) to "$name.zip"
                            saveFile.launch("$name.zip")
                        }
                        exportId = null
                    }
                    ChoiceRow(s.exportCode, s.exportCodeBody, "export-code") {
                        val b = model.bundleFor(exportTarget)
                        if (b == null) {
                            model.notice = s.nothingToExport
                        } else {
                            codeFor = ProjectBundleCodec.safeName(b.title) to ProjectBundleCodec.code(b)
                        }
                        exportId = null
                    }
                    ChoiceRow(s.exportBnaa, s.exportBnaaBody, "export-bnaa") {
                        val b = model.bundleFor(exportTarget)
                        if (b == null) {
                            model.notice = s.nothingToExport
                        } else {
                            val name = ProjectBundleCodec.safeName(b.title)
                            pendingSave = ProjectBundleCodec.zipBytes(b, manifest = true) to "$name.bnaa"
                            saveFile.launch("$name.bnaa")
                        }
                        exportId = null
                    }
                }
            },
            confirmButton = { TextPill(onClick = { exportId = null }) { Text(s.cancel) } },
        )
    }

    val shownCode = codeFor
    if (shownCode != null) {
        AppDialog(
            onDismissRequest = { codeFor = null },
            title = { Text(s.exportCode) },
            text = {
                Box(Modifier.heightIn(max = 420.dp)) {
                    SelectionContainer {
                        Text(
                            shownCode.second,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.verticalScroll(rememberScrollState()).testTag("project-code"),
                        )
                    }
                }
            },
            confirmButton = {
                TextPill(onClick = {
                    val clip = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clip.setPrimaryClip(android.content.ClipData.newPlainText(shownCode.first, shownCode.second))
                    model.notice = s.copy
                }) { Text(s.copy) }
            },
            dismissButton = {
                TextPill(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, shownCode.first)
                        putExtra(Intent.EXTRA_TEXT, shownCode.second)
                    }
                    context.startActivity(Intent.createChooser(send, s.share))
                }) { Text(s.share) }
            },
        )
    }

    if (deleteId != null) {
        AppDialog(
            onDismissRequest = { deleteId = null },
            title = { Text(s.deleteProjectTitle) },
            text = { Text(s.deleteProjectBody) },
            confirmButton = {
                TextPill(onClick = {
                    val id = deleteId
                    if (id != null) model.deleteProject(id)
                    deleteId = null
                }) { Text(s.delete) }
            },
            dismissButton = { TextPill(onClick = { deleteId = null }) { Text(s.cancel) } },
        )
    }

    if (renameId != null) {
        AppDialog(
            onDismissRequest = { renameId = null },
            title = { Text(s.rename) },
            text = {
                AppField(value = renameText, onValueChange = { renameText = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextPill(onClick = {
                    val id = renameId
                    if (id != null) model.renameProject(id, renameText)
                    renameId = null
                }) { Text(s.save) }
            },
            dismissButton = { TextPill(onClick = { renameId = null }) { Text(s.cancel) } },
        )
    }
}

/** the name behind a picked document, which is how a .bnaa is told from a plain zip */
private fun displayName(context: android.content.Context, uri: android.net.Uri): String? = runCatching {
    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (i >= 0 && c.moveToFirst()) c.getString(i) else null
    } ?: uri.lastPathSegment
}.getOrNull()

@Composable
private fun ChoiceRow(name: String, body: String, tag: String, primary: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (primary) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).testTag(tag).heightIn(min = 56.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProjectCard(
    meta: ProjectMeta,
    doc: Doc?,
    model: AppModel,
    onOpen: () -> Unit,
    onCode: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = model.strings
    var menu by remember { mutableStateOf(false) }
    val palette = doc?.let { paletteOf(it.paletteKey, it.customPalette, it.themeOrDefault) } ?: Palettes.PURPLE

    Surface(
        shape = ai.m3ecanvas.ui.theme.Radii.card,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ai.m3ecanvas.ui.theme.Lift.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        /* the whole card opens the project; the click target keeps its own semantics so the name
           and the buttons inside stay readable to a screen reader and to the layout tests */
        Box {
            Box(
                Modifier
                    .matchParentSize()
                    .testTag("project-card")
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen() }
                    .clearAndSetSemantics { contentDescription = meta.title },
            )
        Column {
            /* the live preview: the project's first screen at the card's width */
            Box(
                Modifier
                    .testTag(ai.m3ecanvas.ui.screens.DESIGN_SURFACE)
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(palette.surface.toColor())
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val frame = doc?.frames?.firstOrNull()
                if (doc != null && frame != null) {
                    MiniFrame(doc, frame, palette, model.strings)
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(M3Icons.of("smart_toy"), null, Modifier.size(32.dp), tint = palette.onSurfaceVariant.toColor())
                    }
                }
            }
            val metaLine = "${if (meta.screens == 1) s.screensOne else s.screensMany(meta.screens)} · ${agoText(meta.updatedAt, s.now)}"
            val actions: @Composable RowScope.() -> Unit = {
                Capsule(s.openProjectAction, onOpen, tonal = true)
                Box {
                    IconBtn(M3Icons.of("more_vert"), s.more, { menu = true }, size = 32.dp)
                    AppMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(s.openProjectAction) }, onClick = { menu = false; onOpen() })
                        DropdownMenuItem(text = { Text(s.codeEditor) }, onClick = { menu = false; onCode() })
                        DropdownMenuItem(text = { Text(s.rename) }, onClick = { menu = false; onRename() })
                        DropdownMenuItem(text = { Text(s.duplicate) }, onClick = { menu = false; onDuplicate() })
                        DropdownMenuItem(text = { Text(s.export) }, onClick = { menu = false; onExport() })
                        DropdownMenuItem(text = { Text(s.delete) }, onClick = { menu = false; onDelete() })
                    }
                }
            }
            /* the footer never overlaps the name: the actions get their own room, beside it when the
               card is wide enough and under it when it is not */
            BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 10.dp)) {
                val beside = maxWidth >= 300.dp
                val texts: @Composable () -> Unit = {
                    Text(
                        meta.title.ifBlank { s.untitledProject },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (beside) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { texts() }
                        Spacer(Modifier.width(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                    }
                } else {
                    Column {
                        texts()
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, content = actions)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun MiniFrame(doc: Doc, frame: Frame, palette: Palette, strings: ai.m3ecanvas.core.Strings) {
    val theme = doc.themeOrDefault
    val widths = remember(doc) { estimatedWidths(doc.groups, theme.emphasized) }
    val (w, h) = frameSizeOf(frame)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current.density
        /* the card is a peek: fill its width and let the top of the screen show */
        val scale = constraints.maxWidth.toFloat() / (w * density)
        Box(
            Modifier.align(Alignment.TopCenter).size((w * scale).dp, (h * scale).dp)
                .clip(RoundedCornerShape((40 * scale).dp))
                .background(palette.surface.toColor()),
        ) {
            Box(
                Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    }
                    .size(w.dp, h.dp),
            ) {
                doc.groups
                    .filter { frameOfGroup(it, doc.frames, widths)?.id == frame.id }
                    .forEach { g ->
                        layoutOf(g, widths).forEach { pl ->
                            Box(Modifier.offset(x = (pl.x - frame.x).dp, y = (pl.y - frame.y).dp).size(pl.w.dp, pl.h.dp)) {
                                PartView(pl.item, palette, theme, strings, pl.w, pl.h)
                            }
                        }
                    }
            }
        }
    }
}

private fun agoText(at: Long, now: String): String {
    val diff = System.currentTimeMillis() - at
    return when {
        diff < 60_000 -> now
        diff < 3_600_000 -> "${diff / 60_000}m"
        diff < 86_400_000 -> "${diff / 3_600_000}h"
        diff < 30L * 86_400_000 -> "${diff / 86_400_000}d"
        else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(at))
    }
}

@Composable
private fun TemplateCard(t: ai.m3ecanvas.core.Template, s: ai.m3ecanvas.core.Strings, onClick: () -> Unit) {
    /* the projects screen only ever paints theme colours, so switching the theme repaints it whole */
    val tint = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .width(168.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(12.dp).background(tint, CircleShape))
            Text(t.name(s.lang), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .width(44.dp)
                        .height(64.dp)
                        .background(
                            if (i == 0) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(8.dp),
                        ),
                )
            }
        }
    }
}
