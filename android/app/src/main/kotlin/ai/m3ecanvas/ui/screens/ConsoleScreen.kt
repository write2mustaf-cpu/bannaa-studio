package ai.m3ecanvas.ui.screens

import ai.m3ecanvas.build.ConsoleProject
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.theme.LocalStrings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The package a main class lives in, read from the entry file the project opened with */
fun packageOfEntry(entry: String?): String {
    val path = entry ?: return "com.example.app"
    val afterJava = path.substringAfter("java/", path)
    val dir = afterJava.substringBeforeLast('/', "")
    return if (dir.isEmpty()) "com.example.app" else dir.replace('/', '.')
}

/**
 * A terminal for one console project: it compiles, dexes and runs in that order, prints every line the
 * program writes, sends typed lines back to its Scanner, and can stop it. The button that starts the
 * run says what the last step was, so a failure is never a blank screen.
 */
@Composable
fun ConsoleScreen(model: AppModel) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val console = remember { ConsoleProject(context) }
    val lines = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()
    var typed by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    val pkg = remember(model.codeEntry) { packageOfEntry(model.codeEntry) }

    fun start() {
        val root = model.workspace()?.root
        if (root == null) {
            lines.add(s.t("No project is open.", "لا مشروع مفتوح.", "Проект не открыт."))
            return
        }
        lines.clear()
        running = true
        console.start(
            root = root,
            pkg = pkg,
            onLine = { line -> lines.add(line) },
            onExit = { trouble ->
                running = false
                trouble?.let { lines.add(s.t("Stopped: ", "توقف: ", "Остановлено: ") + (it.message ?: "")) }
            },
        )
    }

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    Column(Modifier.fillMaxSize().testTag("console-screen")) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(M3Icons.of("arrow_back"), s.close, { model.go(Route.ProjectKind) }, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    s.t("Console", "الطرفية", "Консоль"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    pkg + ".Main",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PrimaryCapsule(
                text = if (running) s.t("Stop", "إيقاف", "Стоп") else s.t("Run", "شغّل", "Запуск"),
                onClick = {
                    if (running) {
                        console.stop()
                        lines.add(s.t("Stopping…", "إيقاف…", "Останавливаю…"))
                    } else start()
                },
                modifier = Modifier.testTag("console-run"),
            )
        }

        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .testTag("console-lines"),
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(lines) { _, line ->
                Text(
                    line,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                singleLine = true,
                label = { Text(s.t("Type a line", "اكتب سطراً", "Введите строку")) },
                modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("console-input"),
            )
            Spacer(Modifier.width(8.dp))
            PrimaryCapsule(
                text = s.t("Send", "أرسل", "Отправить"),
                onClick = {
                    console.send(typed)
                    lines.add("> " + typed)
                    typed = ""
                },
                modifier = Modifier.testTag("console-send"),
            )
        }
    }
}
