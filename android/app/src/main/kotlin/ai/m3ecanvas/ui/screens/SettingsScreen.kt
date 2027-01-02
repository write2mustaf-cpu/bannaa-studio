package ai.m3ecanvas.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.AppCard
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppField
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.PillStyle
import ai.m3ecanvas.ui.components.Pill
import ai.m3ecanvas.ui.components.FieldLabel
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.RoundIcon
import ai.m3ecanvas.ui.components.SwitchRow
import ai.m3ecanvas.ui.components.PalestineFlag
import ai.m3ecanvas.ui.components.JapanFlag
import ai.m3ecanvas.ui.components.SyriaFlag
import ai.m3ecanvas.ui.components.TextPill
import ai.m3ecanvas.ui.components.ThinRule
import ai.m3ecanvas.ui.theme.Radii
import ai.m3ecanvas.ui.theme.toColor

/**
 * Settings is a column of framed cards: the language, the look, the assistant, the tool servers,
 * and the person who wrote this. Each card owns its own actions; nothing else lives here.
 */
@Composable
fun SettingsScreen(model: AppModel) {
    val s = model.strings
    var languageOpen by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(M3Icons.of("arrow_back"), s.back, {
                    model.go(if (model.doc != null) Route.Designer else Route.Projects)
                })
                Text(s.settings, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val settingsContext = LocalContext.current
            if (remember { ai.m3ecanvas.Integrity.isTampered(settingsContext) }) IntegrityCard(model)
            LanguageCard(model) { languageOpen = true }
            AppearanceCard(model)
            AiSettingsCard(model)
            McpSettingsCard(model)
            /* the libraries left the designer's menu, so this is where they are found now */
            /* the two flags stand between the cards, touching none of them */
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .testTag("flags-row"),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SyriaFlag()
                PalestineFlag()
                JapanFlag()
            }

            SettingsCard(s.libraries, "library_books", s.librariesNote) {
                Capsule(s.libraries, { model.go(Route.Libraries) }, tonal = true, icon = M3Icons.of("library_books"))
            }
            DeveloperCard(model)
            /* read from the package, so it cannot drift from the build */
            val context = LocalContext.current
            val version = remember(context) {
                runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
            }
            Text(
                if (version.isBlank()) s.appName else s.appName + " " + version,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
        }
    }

    if (languageOpen) LanguageDialog(model) { languageOpen = false }
}

/** the frame every settings card shares */
@Composable
fun SettingsCard(
    title: String,
    icon: String,
    body: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AppCard(Modifier.fillMaxWidth(), shape = Radii.card) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Icon(M3Icons.of(icon), null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                trailing?.invoke()
            }
            if (body != null) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

/** shown only when the running APK was re-signed: it does not block anything, it tells the truth */
@Composable
private fun IntegrityCard(model: AppModel) {
    val s = model.strings
    Surface(
        shape = Radii.card,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(M3Icons.of("warning"), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(s.tamperedTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(s.tamperedBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun LanguageCard(model: AppModel, onChoose: () -> Unit) {
    val s = model.strings
    val current = if (model.settings.language == "system") s.useSystemLanguage else Lang.of(model.settings.language).label
    SettingsCard(s.language, "language", s.languageBody) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(current, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Capsule(s.chooseLanguage, onChoose, tonal = true, icon = M3Icons.of("translate"))
        }
    }
}

@Composable
private fun LanguageDialog(model: AppModel, onDismiss: () -> Unit) {
    val s = model.strings
    var query by remember { mutableStateOf("") }
    val shown = Lang.entries.filter {
        query.isBlank() || it.label.contains(query, true) || it.code.contains(query, true)
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.chooseLanguage) },
        text = {
            Column {
                AppField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchLanguages) },
                    leadingIcon = { Icon(M3Icons.of("search"), null, Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.fillMaxWidth().height(320.dp)) {
                    item {
                        LanguageRow(
                            label = s.useSystemLanguage,
                            selected = model.settings.language == "system",
                            onClick = { model.setLanguage("system"); onDismiss() },
                        )
                    }
                    items(shown, key = { it.code }) { lang ->
                        LanguageRow(
                            label = lang.label,
                            selected = model.settings.language == lang.code,
                            onClick = { model.setLanguage(lang.code); onDismiss() },
                        )
                    }
                }
            }
        },
        confirmButton = { TextPill(onClick = onDismiss) { Text(s.close) } },
    )
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = Radii.tile,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            if (selected) Icon(M3Icons.of("check"), null, Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AppearanceCard(model: AppModel) {
    val s = model.strings
    SettingsCard(s.appearance, "palette", s.appearanceBody) {
        /* four to a line, so every colour keeps its 48dp target on a 320dp phone */
        Palettes.ALL.chunked(4).forEach { line ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { p ->
                    val source = remember { MutableInteractionSource() }
                    val chosen = model.settings.themePaletteKey == p.key
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .clickable(interactionSource = source, indication = ripple()) { model.setPaletteKey(p.key) }
                            /* a colour circle has no text, so it must say its name to a screen reader */
                            .semantics(mergeDescendants = true) {
                                contentDescription = p.label
                                role = Role.Button
                                selected = chosen
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(shape = CircleShape, color = p.primary.toColor(), modifier = Modifier.size(36.dp)) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (chosen) {
                                    Icon(M3Icons.of("check"), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.surface)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        /* brightness is a choice of three, not a switch: "both" is the phone's own setting */
        FieldLabel(s.brightness)
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("light" to s.light, "dark" to s.dark, "system" to s.bothModes).forEach { (key, label) ->
                Pill(
                    text = label,
                    onClick = { model.updateSettings { it.copy(darkMode = key) } },
                    style = if (model.settings.darkMode == key) PillStyle.Chosen else PillStyle.Quiet,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        FieldLabel(s.contrast)
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("standard" to s.contrastStandard, "medium" to s.contrastMedium, "high" to s.contrastHigh).forEach { (key, label) ->
                Pill(
                    text = label,
                    onClick = { model.updateSettings { it.copy(contrast = key) } },
                    style = if (model.settings.contrast == key) PillStyle.Chosen else PillStyle.Quiet,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        SwitchRow(s.dynamicColor, checked = model.settings.dynamicColor, description = s.dynamicOnHint) { on ->
            model.updateSettings { it.copy(dynamicColor = on) }
        }
    }
}

/** where the person who wrote this can be found: every line works, and copying says so */
@Composable
private fun DeveloperCard(model: AppModel) {
    val s = model.strings
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    fun copy(text: String) {
        clipboard.setText(AnnotatedString(text))
        model.announce(s.copied)
    }

    fun open(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    SettingsCard(
        title = s.developerTitle,
        icon = "person",
        body = s.developerBody,

    ) {
        Text(s.developerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        ThinRule()
        ContactRow(s.contactEmail, "mwings740@gmail.com", "edit_note", copy = { copy("mwings740@gmail.com") }, open = { open("mailto:mwings740@gmail.com") })
        ContactRow(s.contactUpdates, "https://t.me/SourceForging", "send", open = { open("https://t.me/SourceForging") })
        ContactRow(s.contactChannel, "https://t.me/+SiOMr4JAU8thZDFk", "send", open = { open("https://t.me/+SiOMr4JAU8thZDFk") })
        ContactRow(s.contactGroup, "https://t.me/+ZXt8aHvs5ok2ZjM0", "send", open = { open("https://t.me/+ZXt8aHvs5ok2ZjM0") })
        ContactRow(s.contactFacebook, "facebook.com/share/1DuqpyXuTa", "link", open = { open("https://www.facebook.com/share/1DuqpyXuTa/") })
        ContactRow(s.contactShamCash, "963793dbb5e910b81683981b2c8fd9f6", "savings", copy = { copy("963793dbb5e910b81683981b2c8fd9f6") })
    }
}

@Composable
private fun ContactRow(
    label: String,
    value: String,
    icon: String,
    copy: (() -> Unit)? = null,
    open: (() -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(M3Icons.of(icon), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
        if (copy != null) RoundIcon(M3Icons.of("content_copy"), label, copy, size = 36.dp)
        if (open != null) RoundIcon(M3Icons.of("open_in_full"), label, open, size = 36.dp)
    }
}
