package ai.m3ecanvas.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.core.LibEntry
import ai.m3ecanvas.core.LibField
import ai.m3ecanvas.core.LibraryManager
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.components.AppField
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.components.SectionTitle
import ai.m3ecanvas.ui.theme.Radii

/**
 * The library manager: one white card, one row per library, each row a way in. A row says whether the
 * library is on, and the page behind it is the only place its settings live. Nothing here is a switch
 * that switches nothing: turning a library on writes the setting, adds the coordinate to the build,
 * and puts the parts it owns in the editor.
 */
@Composable
fun LibrariesScreen(model: AppModel) {
    val s = model.strings
    val on = LibraryManager.ALL.count { model.libraryEnabled(it.id) }
    Scaffold(topBar = {
        LibraryTopBar(title = s.libraries, subtitle = "$on / ${LibraryManager.ALL.size}") { model.exitToProjects() }
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            model.libraryNote?.let { note ->
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = Radii.card,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    LibraryManager.ALL.forEachIndexed { index, entry ->
                        LibraryRow(model, entry) { model.openLibrary(entry.id) }
                        if (index != LibraryManager.ALL.lastIndex) {
                            HorizontalDivider(
                                Modifier.padding(start = 68.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "المفعّل يُدمج في الـAPK: تُنزَّل حزمته وتُحوَّل إلى dex وتُدمج صلاحياته وبياناته في البيان. " +
                    "والمعطّل لا يدخل البناء ولا يظهر له مكوّن في المحرر.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LibraryRow(model: AppModel, entry: LibEntry, onClick: () -> Unit) {
    val on = model.libraryEnabled(entry.id)
    val missing = model.libraryMissing(entry.id)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                M3Icons.of(entry.icon), null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                entry.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (missing.isNotEmpty()) {
                Text(
                    missing.first(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        StatusChip(on)
        Spacer(Modifier.width(4.dp))
        Icon(
            M3Icons.of("chevron_right"), null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun StatusChip(on: Boolean) {
    val bg = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
    val fg = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(if (on) "مفعّل" else "معطّل", style = MaterialTheme.typography.labelSmall, color = fg)
    }
}

@Composable
private fun LibraryTopBar(title: String, subtitle: String? = null, onBack: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(M3Icons.of("arrow_back"), "رجوع", onBack)
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** the page behind a row */
@Composable
fun LibraryScreen(model: AppModel) {
    val entry = model.libraryOpen?.let { LibraryManager.of(it) } ?: return
    val config = model.libConfig(entry.id)
    val context = LocalContext.current
    var revealSecret by remember(entry.id) { mutableStateOf(false) }
    var fileNote by remember(entry.id) { mutableStateOf<String?>(null) }
    val missing = model.libraryMissing(entry.id)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()
            if (text == null) {
                fileNote = "تعذّر قراءة الملف المختار"
            } else {
                model.setLibraryField(entry.id, "json", text)
                val error = model.checkGoogleServices(
                    text,
                    model.libConfig(entry.id).value("packageName").ifBlank { model.buildPackageName() },
                )
                fileNote = error ?: "تم قراءة الملف وفحص اسم الحزمة: مطابق"
            }
        }
    }

    Scaffold(topBar = {
        LibraryTopBar(entry.name, if (config.enabled) "مفعّل" else "معطّل") { model.closeLibrary() }
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = Radii.card,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(M3Icons.of(entry.icon), null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                entry.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = config.enabled, onCheckedChange = { model.setLibraryEnabled(entry.id, it) })
                    }
                    if (missing.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        missing.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            SectionTitle("الإعداد")
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = Radii.card,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    entry.fields.forEach { field ->
                        when {
                            field.toggle -> ToggleField(model, entry.id, field)
                            field.choices.isNotEmpty() -> ChoiceField(model, entry.id, field)
                            else -> TextField(
                                model, entry.id, field, revealSecret,
                                onReveal = { revealSecret = !revealSecret },
                                fileNote = fileNote,
                                onPick = { picker.launch(arrayOf("application/json", "text/*", "*/*")) },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    when (entry.id) {
                        LibraryManager.SUPABASE -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryCapsule(
                                    text = if (model.supabaseBusy) "جارٍ الاختبار…" else "اختبار الاتصال",
                                    onClick = { model.testSupabase() },
                                    enabled = !model.supabaseBusy,
                                )
                                Capsule("مسح", { model.clearLibrary(entry.id) })
                            }
                            model.supabaseTest?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "لا تضع مفتاح service_role هنا: يتجاوز كل سياسات الوصول. المفتاح الصحيح هو anon public.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        LibraryManager.UNITY -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Capsule("مسح", { model.clearLibrary(entry.id) })
                        }
                        LibraryManager.FIREBASE -> Text(
                            "١. افتح Firebase وأضف تطبيق أندرويد باسم الحزمة ${model.buildPackageName()}\n" +
                                "٢. نزّل google-services.json\n٣. ارفعه هنا: يُفحص اسم الحزمة قبل الحفظ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LibraryManager.ADMOB -> Text(
                            "١. أنشئ تطبيقاً في AdMob وخذ معرّفه (ca-app-pub-…~…)\n" +
                                "٢. أنشئ وحدة بانر وخذ معرّفها (ca-app-pub-…/…)\n" +
                                "٣. ضع وضع الاختبار أثناء التطوير: النقرات الحقيقية على إعلاناتك مخالفة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LibraryManager.MAPS -> Text(
                            "المفتاح يُقيَّد ببصمة التوقيع واسم الحزمة في Google Cloud، وإلا لن تُعرض الخريطة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LibraryManager.M3 -> Text(
                            "الوضع واللون يُطبَّقان على المعاينة فوراً وعلى التطبيق المصدَّر. " +
                                "المشاريع القديمة قد تحمل ثيماً ناقصة: افتح لوحة الثيم مرة لتثبيتها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LibraryManager.APPCOMPAT -> Text(
                            "المكوّنات التي يضيفها هذا الخيار تظهر في لوحة المكونات تحت «من المكتبات».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (config.enabled) {
                SectionTitle("ما يُدمج فعلاً في البناء")
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = Radii.card,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        entry.merges.forEach { line ->
                            Text("✓ $line", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                        }
                        entry.coordinate?.let {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            entry.notMerged?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            entry.docs?.let { url ->
                Spacer(Modifier.height(10.dp))
                Capsule(
                    "التوثيق",
                    { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                    icon = M3Icons.of("open_in_new"),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToggleField(model: AppModel, id: String, field: LibField) {
    val on = model.libConfig(id).flag(field.key)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { model.setLibraryFlag(id, field.key, !on) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(field.label, style = MaterialTheme.typography.bodyMedium)
            if (field.hint.isNotBlank()) {
                Text(
                    field.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = on, onCheckedChange = { model.setLibraryFlag(id, field.key, it) })
    }
}

@Composable
private fun ChoiceField(model: AppModel, id: String, field: LibField) {
    val current = model.libConfig(id).value(field.key).ifBlank { field.choices.first().first }
    Column {
        Text(field.label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            field.choices.forEach { (value, label) ->
                Capsule(label, { model.setLibraryField(id, field.key, value) }, selected = current == value)
            }
        }
    }
}

@Composable
private fun TextField(
    model: AppModel,
    id: String,
    field: LibField,
    reveal: Boolean,
    onReveal: () -> Unit,
    fileNote: String?,
    onPick: () -> Unit,
) {
    val value = model.libConfig(id).value(field.key)
    val error = model.libraryError(id, field)
    if (field.key == "json") {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Capsule(if (value.isBlank()) "رفع الملف" else "استبدال الملف", onPick, icon = M3Icons.of("upload_file"))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (value.isBlank()) "لم يُرفع" else "مرفوع (${value.length / 1024} KB)",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (value.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
            (error ?: fileNote)?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }
    AppField(
        value = value,
        onValueChange = { model.setLibraryField(id, field.key, it) },
        label = { Text(field.label) },
        placeholder = { Text(field.hint) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
        visualTransformation = if (field.secret && !reveal) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (field.secret) {
            {
                IconBtn(
                    M3Icons.of(if (reveal) "visibility_off" else "visibility"),
                    if (reveal) "إخفاء" else "إظهار",
                    onReveal,
                    size = 40.dp,
                )
            }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
