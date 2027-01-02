package ai.m3ecanvas.ui.screens

import ai.m3ecanvas.data.ProjectCapabilities
import ai.m3ecanvas.data.ProjectKind
import ai.m3ecanvas.data.Tool
import ai.m3ecanvas.data.Toolchain
import ai.m3ecanvas.data.packageProblem
import ai.m3ecanvas.data.projectNameProblem
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.theme.LocalStrings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * What is being built, before any file is written. Six kinds, each saying what it produces, then the
 * three things every project needs: a name, a package, and the lowest version it runs on.
 */
@Composable
fun ProjectKindScreen(model: AppModel) {
    val s = LocalStrings.current
    var chosen by remember { mutableStateOf(ProjectKind.Compose) }
    var name by remember { mutableStateOf("") }
    var pkg by remember { mutableStateOf("com.example.app") }
    var minSdk by remember { mutableStateOf("24") }
    var trouble by remember { mutableStateOf<String?>(null) }
    var explaining by remember { mutableStateOf<ProjectKind?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val nameProblem = projectNameProblem(name)
    val packageTrouble = packageProblem(pkg)
    val canCreate = nameProblem == null && packageTrouble == null

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(M3Icons.of("arrow_back"), s.close, { model.go(Route.Welcome) }, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    s.t("Choose your project", "اختر نوع مشروعك", "Выберите тип проекта"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    s.t(
                        "Each kind writes its own files and builds its own result.",
                        "كل نوع يكتب ملفاته ويبني ناتجه.",
                        "Каждый тип создаёт свои файлы и результат.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }

        Text(
            ProjectCapabilities.BANNER,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(10.dp)
                .testTag("kind-banner"),
        )

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("kind-list"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ProjectKind.entries) { kind ->
                KindCard(kind, chosen == kind, onExplain = { explaining = kind }) { chosen = kind }
            }
            item {
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; trouble = null },
                    label = { Text(s.t("Project name", "اسم المشروع", "Имя проекта")) },
                    singleLine = true,
                    isError = name.isNotEmpty() && nameProblem != null,
                    supportingText = {
                        val said = nameProblem
                        Text(if (name.isEmpty()) "" else said ?: s.t("Looks good", "صالح", "Верно"))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("kind-name"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it; trouble = null },
                    label = { Text(s.t("Package name", "اسم الحزمة", "Имя пакета")) },
                    singleLine = true,
                    isError = packageTrouble != null,
                    supportingText = {
                        Text(packageTrouble ?: s.t("Used as the application id", "يُستخدم كمعرّف التطبيق", "Используется как id приложения"))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("kind-package"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minSdk,
                    onValueChange = { text -> minSdk = text.filter { it.isDigit() }.take(2) },
                    label = { Text(s.t("Minimum Android version (API)", "أقل إصدار أندرويد (API)", "Минимальная версия (API)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("kind-minsdk"),
                )
                trouble?.let { said ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        said,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(12.dp))
                PrimaryCapsule(
                    text = s.t("Create project", "أنشئ المشروع", "Создать проект"),
                    onClick = {
                        val api = minSdk.toIntOrNull()?.coerceIn(21, 35) ?: 24
                        val made = model.createCodeProject(chosen, name.trim(), pkg.trim(), api)
                        if (!made) {
                            trouble = s.t(
                                "The project could not be created: the workspace refused the files. Try another name.",
                                "تعذّر إنشاء المشروع: رفضت مساحة العمل كتابة الملفات. جرّب اسماً آخر.",
                                "Не удалось создать проект: рабочая папка отклонила файлы.",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("kind-create"),
                    enabled = canCreate,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    s.t(
                        "Already have a code project? Open the editor.",
                        "لديك مشروع أكواد؟ افتح المحرر.",
                        "Уже есть проект? Откройте редактор.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .fillMaxWidth()
                        .clickable {
                            model.openExistingCode()
                        }
                        .padding(vertical = 14.dp)
                        .testTag("kind-open-editor"),
                )
                if (model.codeKind == ProjectKind.JavaLib) {
                    Spacer(Modifier.height(8.dp))
                    var said by remember { mutableStateOf<String?>(null) }
                    val scope = rememberCoroutineScope()
                    PrimaryCapsule(
                        text = s.t("Build JAR", "ابنِ JAR", "Собрать JAR"),
                        onClick = {
                            val root = model.workspace()?.root
                            if (root == null) {
                                said = s.t("No project is open.", "لا مشروع مفتوح.", "Проект не открыт.")
                                return@PrimaryCapsule
                            }
                            scope.launch {
                                said = s.t("Compiling…", "ترجمة…", "Сборка…")
                                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    ai.m3ecanvas.build.LibraryBuild(context).jar(root)
                                }
                                said = result.fold(
                                    { jar ->
                                        val uri = androidx.core.content.FileProvider.getUriForFile(
                                            context, context.packageName + ".files", jar,
                                        )
                                        context.startActivity(
                                            android.content.Intent.createChooser(
                                                android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                    type = "application/java-archive"
                                                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                },
                                                jar.name,
                                            ),
                                        )
                                        s.t("JAR ready: ", "JAR جاهز: ", "JAR готов: ") + jar.name + " · " + jar.length() + " B"
                                    },
                                    { e -> s.t("Failed: ", "فشل: ", "Ошибка: ") + (e.message ?: "") },
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("build-jar"),
                    )
                    said?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (model.codeKind == ProjectKind.JavaConsole) {
                    Spacer(Modifier.height(8.dp))
                    PrimaryCapsule(
                        text = s.t("Open the console", "افتح الطرفية", "Открыть консоль"),
                        onClick = { model.go(Route.Console) },
                        modifier = Modifier.fillMaxWidth().testTag("open-console"),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    s.t(
                        "Export my current project (ZIP)",
                        "صدّر مشروعي الحالي (ZIP)",
                        "Экспорт текущего проекта (ZIP)",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .fillMaxWidth()
                        .clickable {
                            val zip = model.exportCodeProject()
                            if (zip == null) {
                                trouble = s.t(
                                    "Nothing to export yet: create a project first.",
                                    "لا شيء للتصدير بعد: أنشئ مشروعاً أولاً.",
                                    "Пока нечего экспортировать.",
                                )
                            } else {
                                val uri = androidx.core.content.FileProvider.getUriForFile(
                                    context, context.packageName + ".files", zip,
                                )
                                context.startActivity(
                                    android.content.Intent.createChooser(
                                        android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "application/zip"
                                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        },
                                        zip.name,
                                    ),
                                )
                            }
                        }
                        .padding(vertical = 14.dp)
                        .testTag("kind-export"),
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    explaining?.let { kind ->
        val cap = ProjectCapabilities.of(kind)
        AlertDialog(
            onDismissRequest = { explaining = null },
            title = { Text(kind.title) },
            text = {
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    Text(cap.short, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(cap.why)
                    Spacer(Modifier.height(8.dp))
                    Text(cap.fix)
                    Spacer(Modifier.height(12.dp))
                    BuildTools(kind)
                }
            },
            confirmButton = {
                TextButton(onClick = { explaining = null }) {
                    Text(s.t("Understood", "فهمت", "Понятно"))
                }
            },
            modifier = Modifier.testTag("cap-dialog"),
        )
    }
}

/**
 * The tools this kind needs, what each weighs, and the licence it comes under. The download runs in
 * one job that can be cancelled, and says which tool it is on and how far it has come.
 */
@Composable
private fun BuildTools(kind: ProjectKind) {
    val s = LocalStrings.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val root = remember { context.filesDir }
    val scope = rememberCoroutineScope()
    val tools = remember(kind) { Toolchain.forKind(kind) }
    var present by remember(kind) { mutableStateOf(tools.count { Toolchain.present(root, it) }) }
    var job by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var line by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxWidth().testTag("tools-block")) {
        Text(
            s.t("Build tools this needs", "أدوات البناء التي يحتاجها", "Нужные инструменты") +
                " · " + Toolchain.totalOf(tools),
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(6.dp))
        tools.forEach { tool: Tool ->
            val here = Toolchain.present(root, tool)
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(
                    (if (here) "✓ " else "• ") + tool.title,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    tool.megabytes + " · " + tool.licence,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            line ?: s.t(
                "Downloaded " + present + " of " + tools.size,
                "المُنزَّل " + present + " من " + tools.size,
                "Загружено " + present + " из " + tools.size,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryCapsule(
                text = s.t("Download the tools", "نزّل الأدوات", "Скачать инструменты"),
                onClick = {
                    if (job?.isActive == true) return@PrimaryCapsule
                    job = scope.launch {
                        var ok = 0
                        tools.filterNot { Toolchain.present(root, it) }.forEach { tool ->
                            if (!Toolchain.enoughRoom(root, tool)) {
                                line = s.t(
                                    "Not enough space for " + tool.title,
                                    "لا مساحة كافية لـ " + tool.title,
                                    "Мало места для " + tool.title,
                                )
                                return@launch
                            }
                            val result = Toolchain.download(root, tool) { progress, title ->
                                line = title + " · " + (progress * 100).toInt() + "%"
                            }
                            if (result.isSuccess) ok++ else {
                                line = s.t("Failed: ", "فشل: ", "Ошибка: ") + (result.exceptionOrNull()?.message ?: "")
                                return@launch
                            }
                        }
                        present = tools.count { Toolchain.present(root, it) }
                        line = s.t(
                            "Done: " + ok + " tool(s) in place",
                            "تم: " + ok + " أداة في مكانها",
                            "Готово: " + ok,
                        )
                    }
                },
                modifier = Modifier.testTag("tools-download"),
            )
            if (job?.isActive == true) {
                PrimaryCapsule(
                    text = s.t("Cancel", "إلغاء", "Отмена"),
                    onClick = { job?.cancel(); line = s.t("Cancelled", "أُلغي", "Отменено") },
                    modifier = Modifier.testTag("tools-cancel"),
                )
            }
        }
    }
}

@Composable
private fun KindCard(
    kind: ProjectKind,
    selected: Boolean,
    onExplain: () -> Unit,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("kind-${kind.key}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(14.dp))
                .background(if (selected) scheme.primary else scheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                M3Icons.of(kind.icon),
                null,
                Modifier.size(20.dp),
                tint = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                kind.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                kind.body,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                ProjectCapabilities.of(kind).short,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) scheme.onPrimaryContainer else scheme.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .testTag("cap-${kind.key}")
                    .clickable(onClick = onExplain)
                    .padding(vertical = 4.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            kind.output,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.onPrimaryContainer else scheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) scheme.surface else scheme.surfaceContainerHighest)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
