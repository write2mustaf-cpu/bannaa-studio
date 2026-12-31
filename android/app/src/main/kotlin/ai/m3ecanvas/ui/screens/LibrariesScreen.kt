package ai.m3ecanvas.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.data.RepoLibrary
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.AppField
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.theme.Radii

/**
 * The library shelf: a real search over the two repositories Android code comes from, the ones this
 * project already carries, and one card per artifact that says what it is, how big, which version,
 * and what you can do with it. No switches — every action is a button that names itself.
 */
@Composable
fun LibrariesScreen(model: AppModel) {
    val s = model.strings
    val added = model.addedLibraries()
    var example by remember { mutableStateOf<RepoLibrary?>(null) }
    var configuring by remember { mutableStateOf<RepoLibrary?>(null) }
    var versions by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        if (model.libraryResults.isEmpty() && !model.libraryBusy) model.searchLibraries("")
    }

    Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBtn(M3Icons.of("arrow_back"), s.back, { model.go(Route.Designer) }, modifier = Modifier.size(48.dp))
                    Text(s.libraries, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconBtn(M3Icons.of("search"), s.search, { model.searchLibraries(model.libraryQuery) })
                }
                AppField(
                    value = model.libraryQuery,
                    onValueChange = { model.libraryQuery = it },
                    placeholder = { Text(s.librariesSearch) },
                    singleLine = true,
                    leadingIcon = { Icon(M3Icons.of("search"), null, Modifier.size(20.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATEGORIES.forEach { (id, label) ->
                        Capsule(label, { model.searchLibraries(model.libraryQuery, id) }, selected = model.libraryCategory == id)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (model.libraryBusy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
            }
        },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
            if (added.isNotEmpty()) {
                item { SectionLabel(s.librariesAddedSection) }
                items(added, key = { "added-" + it.id }) { lib ->
                    LibraryCard(
                        lib = lib,
                        status = if (lib.latest.isNotBlank() && lib.latest != lib.version) "↑ ${lib.latest}" else s.librariesAddedSection,
                        primaryLabel = s.add,
                        onPrimary = {},
                        onConfigure = { configuring = lib; model.libraryVersions(lib) { versions = it } },
                        onUpdate = { model.updateLibrary(lib) },
                        onRemove = { model.removeLibrary(lib) },
                        onExample = { example = lib },
                        showAdd = false,
                    )
                }
                item { SectionLabel(s.librariesResults) }
            }
            items(model.libraryResults, key = { it.id }) { lib ->
                LibraryCard(
                    lib = lib,
                    status = if (model.isAdded(lib)) s.librariesAddedSection else "",
                    primaryLabel = s.add,
                    onPrimary = { model.addLibrary(lib) },
                    onConfigure = { configuring = lib; model.libraryVersions(lib) { versions = it } },
                    onUpdate = { model.updateLibrary(lib) },
                    onRemove = { model.removeLibrary(lib) },
                    onExample = { example = lib },
                    showAdd = !model.isAdded(lib),
                )
            }
            model.libraryNote?.let { note -> item { Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) } }
        }
    }

    example?.let { lib ->
        AlertDialog(
            onDismissRequest = { example = null },
            title = { Text(lib.artifact) },
            text = { Text(usageOf(lib), style = MaterialTheme.typography.bodySmall) },
            confirmButton = { TextButton(onClick = { example = null }) { Text(s.close) } },
            shape = Radii.dialog,
        )
    }

    configuring?.let { lib ->
        AlertDialog(
            onDismissRequest = { configuring = null },
            title = { Text("${lib.artifact} · ${s.libraryVersion}") },
            text = {
                Column(Modifier.heightIn(max = 320.dp)) {
                    if (versions.isEmpty()) Text(s.loading)
                    versions.take(12).forEach { v ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = {
                                model.addLibrary(lib.copy(version = v, latest = v))
                                configuring = null
                            }) { Text(v, style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { configuring = null }) { Text(s.close) } },
            shape = Radii.dialog,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp),
    )
}

/** one artifact: what it is on the left, what you can do on the right, nothing hidden behind a switch */
@Composable
private fun LibraryCard(
    lib: RepoLibrary,
    status: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onConfigure: () -> Unit,
    onUpdate: () -> Unit,
    onRemove: () -> Unit,
    onExample: () -> Unit,
    showAdd: Boolean,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Surface(
        shape = Radii.tile,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = Radii.tile, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(M3Icons.of(iconFor(lib.category)), null, Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(lib.artifact, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(lib.group, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (status.isNotBlank()) {
                    Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(descriptionOf(lib), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(
                buildString {
                    append(s.libraryVersion).append(": ").append(lib.version.ifBlank { "—" })
                    append("  ·  ").append(s.librarySize).append(": ")
                    append(lib.sizeBytes?.let { humanSize(it) } ?: "—")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showAdd) Capsule(primaryLabel, onPrimary, selected = true)
                Capsule(s.libraryConfigure, onConfigure)
                if (!showAdd) Capsule(s.libraryUpdate, onUpdate)
                Capsule(s.libraryExample, onExample)
                if (!showAdd) Capsule(s.libraryRemove, onRemove)
            }
        }
    }
}

private val CATEGORIES = listOf(
    "all" to "الكل",
    "ui" to "واجهات",
    "images" to "صور",
    "network" to "شبكة",
    "database" to "قواعد بيانات",
    "analytics" to "تحليلات",
    "ads" to "إعلانات",
    "maps" to "خرائط",
    "di" to "حقن",
    "charts" to "رسوم",
)

private fun iconFor(category: String): String = when (category) {
    "images" -> "image"
    "network" -> "cloud"
    "database" -> "storage"
    "analytics" -> "analytics"
    "ads" -> "campaign"
    "maps" -> "map"
    "di" -> "hub"
    "charts" -> "bar_chart"
    else -> "widgets"
}

private fun descriptionOf(lib: RepoLibrary): String {
    ai.m3ecanvas.core.Libraries.of(lib.id)?.let { return it.adds }
    return when (lib.category) {
        "images" -> "تحميل وعرض الصور من الشبكة بذاكرة تخزين مؤقت."
        "network" -> "طلبات HTTP وتحويلها إلى كائنات."
        "database" -> "تخزين محلي أو سحابي بجداول واستعلامات."
        "analytics" -> "قياس الاستخدام وتقارير الأعطال."
        "ads" -> "شبكة إعلانات داخل التطبيق."
        "maps" -> "خرائط ومواقع."
        "ui" -> "مكونات واجهة إضافية."
        "di" -> "ربط الكائنات وتسليم الاعتماديات."
        "charts" -> "رسوم بيانية."
        else -> "${lib.group}:${lib.artifact}"
    }
}

private fun usageOf(lib: RepoLibrary): String = when (lib.category) {
    "images" -> """
        AsyncImage(
            model = "https://picsum.photos/600",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
    """.trimIndent()
    "network" -> """
        val api = Retrofit.Builder()
            .baseUrl("https://example.com/")
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    """.trimIndent()
    "database" -> """
        @Entity data class Note(@PrimaryKey val id: Int, val text: String)
        @Dao interface Notes { @Query("SELECT * FROM Note") fun all(): List<Note> }
    """.trimIndent()
    else -> "implementation(\"${lib.group}:${lib.artifact}:${lib.version}\")"
}

private fun humanSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
