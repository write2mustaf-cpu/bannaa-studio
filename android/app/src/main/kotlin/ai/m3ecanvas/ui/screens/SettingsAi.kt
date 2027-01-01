package ai.m3ecanvas.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import kotlin.math.absoluteValue
import androidx.compose.foundation.text.KeyboardOptions
import ai.m3ecanvas.data.Kind
import ai.m3ecanvas.data.AiClient
import ai.m3ecanvas.data.AiSettings
import ai.m3ecanvas.data.ConnResult
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.data.Provider
import ai.m3ecanvas.data.ModelCompat
import ai.m3ecanvas.data.RemoteModel
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.components.AppCard
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppField
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.components.ProviderLogo
import ai.m3ecanvas.ui.components.ThinRule
import ai.m3ecanvas.ui.components.TextPill
import ai.m3ecanvas.ui.theme.Radii
import kotlinx.coroutines.launch

/**
 * The assistant's own card: a grid of providers, and for the chosen one its endpoint, its key and
 * its model — each kept apart from the others. The advanced settings and the connection test sit
 * under it, so a failure says why and how long it took.
 */
@Composable
fun AiSettingsCard(model: AppModel) {
    val s = model.strings
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var ai by remember(model.settings.ai) { mutableStateOf(model.settings.ai) }
    var query by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var advanced by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var modelsOpen by remember { mutableStateOf(false) }

    fun commit(next: AiSettings) {
        ai = next.remember()
        model.setAi(ai)
    }

    val providers = AiClient.PROVIDERS.filter {
        query.isBlank() || it.label.contains(query, true) || it.key.contains(query, true)
    }

    SettingsCard(s.ai, "smart_toy", s.aiSectionBody) {
        AppField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.searchProviders) },
            leadingIcon = { Icon(M3Icons.of("search"), null, Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        providers.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { p ->
                    ProviderTile(
                        provider = p,
                        selected = ai.provider == p.key,
                        state = providerState(model, ai, p),
                        s = s,
                        modifier = Modifier.weight(1f),
                        onClick = { commit(ai.forProvider(p.key, p.baseUrl, p.model)) },
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
        }

        ThinRule()
        Spacer(Modifier.height(8.dp))

        AppField(
            value = ai.baseUrl,
            onValueChange = { commit(ai.copy(baseUrl = it)) },
            label = { Text(s.endpointLabel) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        if (AiClient.provider(ai.provider).kind == Kind.Ollama || AiClient.isLoopback(ai.baseUrl)) {
            Text(
                s.localServerHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp).testTag("local-server-hint"),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Capsule(s.resetEndpoint, {
                val p = AiClient.provider(ai.provider)
                commit(ai.copy(baseUrl = p.baseUrl))
            }, tonal = true, icon = M3Icons.of("refresh"))
            Capsule(s.modelsTitle, { modelsOpen = true }, tonal = true, icon = M3Icons.of("layers"))
        }
        Spacer(Modifier.height(6.dp))

        AppField(
            value = ai.model,
            onValueChange = { commit(ai.copy(model = it)) },
            label = { Text(s.model) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!ModelCompat.isChatModel(ai.model)) {
            Text(
                s.aiAgentNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp).testTag("agent-notice"),
            )
        }
        if (AiClient.provider(ai.provider).kind == Kind.Azure) {
            Text(
                s.azureDeploymentHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            AppField(
                value = ai.apiVersion,
                onValueChange = { commit(ai.copy(apiVersion = it)) },
                label = { Text(s.apiVersionLabel) },
                placeholder = { Text("2024-10-21") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("api-version-field"),
            )
        }
        Spacer(Modifier.height(6.dp))

        AppField(
            value = ai.key,
            onValueChange = { commit(ai.copy(key = it)) },
            label = { Text(s.apiKey) },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Capsule(if (showKey) s.hideKey else s.showKey, { showKey = !showKey }, tonal = true, icon = M3Icons.of("info"))
            Capsule(s.pasteKey, {
                val text = clipboard.getText()?.text.orEmpty()
                if (text.isNotBlank()) commit(ai.copy(key = text.trim()))
            }, tonal = true, icon = M3Icons.of("content_copy"))
        }
        Text(
            if (AiClient.provider(ai.provider).needsKey) s.keyStoredEncrypted else s.keyNotNeeded,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 6.dp),
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Capsule(s.getKey, {
                val p = AiClient.provider(ai.provider)
                if (p.keysUrl.isNotBlank()) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.keysUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }, tonal = true, icon = M3Icons.of("link"), modifier = Modifier.weight(1f))
            Capsule(s.advancedSettings, { advanced = !advanced }, selected = advanced, icon = M3Icons.of("tune"), modifier = Modifier.weight(1f))
        }

        if (advanced) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("advanced-card"),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        /* the assistant's own mark on the area it governs */
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                M3Icons.of("smart_toy"), null, Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.advancedSettings, style = MaterialTheme.typography.titleSmall)
                            Text(
                                s.temperatureLabel + " · " + s.aiRetriesLabel + " · " + s.aiFallbackLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(s.temperatureLabel + ": " + String.format(java.util.Locale.US, "%.1f", ai.advanced.temperature), style = MaterialTheme.typography.bodySmall)
            Slider(
                value = ai.advanced.temperature,
                onValueChange = { commit(ai.copy(advanced = ai.advanced.copy(temperature = it))) },
                valueRange = 0f..2f,
                steps = 19,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppField(
                    value = ai.advanced.maxTokens.toString(),
                    onValueChange = { v -> v.filter { it.isDigit() }.toIntOrNull()?.let { n -> commit(ai.copy(advanced = ai.advanced.copy(maxTokens = n))) } },
                    label = { Text(s.maxTokensLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                AppField(
                    value = ai.advanced.timeoutSeconds.toString(),
                    onValueChange = { v -> v.filter { it.isDigit() }.toIntOrNull()?.let { n -> commit(ai.copy(advanced = ai.advanced.copy(timeoutSeconds = n))) } },
                    label = { Text(s.timeoutLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppField(
                    value = ai.advanced.retries.toString(),
                    onValueChange = { v ->
                        v.filter { it.isDigit() }.toIntOrNull()?.let { n ->
                            commit(ai.copy(advanced = ai.advanced.copy(retries = n.coerceIn(0, 5))))
                        }
                    },
                    label = { Text(s.aiRetriesLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("retries-field"),
                )
                AppField(
                    value = ai.advanced.fallbackModel,
                    onValueChange = { commit(ai.copy(advanced = ai.advanced.copy(fallbackModel = it))) },
                    label = { Text(s.aiFallbackLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f).testTag("fallback-field"),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(s.streamingLabel, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        s.streamingBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = ai.advanced.stream,
                    onCheckedChange = { on -> commit(ai.copy(advanced = ai.advanced.copy(stream = on))) },
                )
            }
            Spacer(Modifier.height(8.dp))
            AppField(
                value = ai.advanced.systemPrompt,
                onValueChange = { commit(ai.copy(advanced = ai.advanced.copy(systemPrompt = it))) },
                label = { Text(s.systemPromptLabel) },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        PrimaryCapsule(
            if (testing) s.aiThinking else s.testConnection,
            { if (!testing) model.testConnection() },
            icon = M3Icons.of("run"),
            enabled = !testing,
        )
        model.aiCheck(ai.provider, ai)?.let { r ->
            Column(Modifier.padding(top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        M3Icons.of(if (r.ok) "check_circle" else "info"),
                        null,
                        Modifier.size(16.dp),
                        tint = if (r.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (r.ok) s.connectionOk else s.connectionFailed,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (r.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(s.latencyLabel + ": " + s.millisText(r.millis), style = MaterialTheme.typography.labelSmall)
                }
                if (!r.ok) {
                    val raw = r.message.trim()
                    val status = Regex("^(\\d{3})\\b").find(raw)?.groupValues?.getOrNull(1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            s.aiStatusLabel + ": " + (status ?: "—"),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.testTag("conn-status"),
                        )
                    }
                    Text(
                        raw.take(400),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp).testTag("conn-server-message"),
                    )
                }
                Text(
                    when (r.code) {
                        "key" -> s.keyMissing
                        "model" -> s.aiNoModel
                        "endpoint" -> s.aiNoEndpoint
                        "insecure" -> s.aiInsecure
                        "lan" -> s.lanRefused
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }

    if (modelsOpen) {
        ModelsDialog(
            s = s,
            ai = ai,
            onPick = { id -> commit(ai.copy(model = id)); modelsOpen = false },
            onFavorite = { id -> commit(ai.toggleFavorite(id)) },
            onDismiss = { modelsOpen = false },
        )
    }
}

/** the dot beside a provider's name: tested and answered, set up but unproven, or never set up */
private enum class ProviderState { Ready, Untested, Unset, Error }

/**
 * "Connected" means one thing only: a test against these exact settings came back well. Set up but
 * untested stays untested, so the screen never promises a connection it has not seen.
 */
private fun providerState(model: AppModel, ai: AiSettings, p: Provider): ProviderState {
    val own = if (ai.provider == p.key) ai else ai.forProvider(p.key, p.baseUrl, p.model)
    val check = model.aiCheck(p.key, own)
    if (check != null) return if (check.ok) ProviderState.Ready else ProviderState.Error
    val configured = ai.isConfigured(p.key) || (ai.provider == p.key && ai.baseUrl.isNotBlank() && ai.model.isNotBlank())
    val hasKey = if (ai.provider == p.key) ai.key.isNotBlank() else ai.saved[p.key]?.key?.isNotBlank() == true
    return if (configured && (hasKey || !p.needsKey)) ProviderState.Untested else ProviderState.Unset
}

@Composable
private fun ProviderTile(
    provider: Provider,
    selected: Boolean,
    state: ProviderState,
    s: Strings,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        label = "tile-bg",
    )
    val fg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        label = "tile-fg",
    )
    val lift by animateDpAsState(if (selected) 4.dp else 1.dp, label = "tile-lift")
    val shape = RoundedCornerShape(20.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = bg,
        contentColor = fg,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.shadow(lift, shape, clip = false),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderLogo(provider.key, provider.label, 30.dp, onPrimary = selected)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(provider.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Text(
                    when (state) {
                        ProviderState.Ready -> s.providerConnected
                        ProviderState.Untested -> s.aiNotTested
                        ProviderState.Unset -> s.providerNotSet
                        ProviderState.Error -> s.providerErrorState
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when (state) {
                        ProviderState.Ready -> if (selected) fg else MaterialTheme.colorScheme.primary
                        ProviderState.Error -> MaterialTheme.colorScheme.error
                        ProviderState.Untested -> if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant
                        ProviderState.Unset -> if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

/** the provider's own model list: search, favourites, whatever capabilities it publishes */
@Composable
private fun ModelsDialog(
    s: Strings,
    ai: AiSettings,
    onPick: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var models by remember { mutableStateOf<List<RemoteModel>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf("") }

    LaunchedEffect(ai.provider, ai.baseUrl) {
        loading = true
        error = null
        val outcome = runCatching { AiClient().models(ai) }
        models = outcome.getOrDefault(emptyList())
        error = outcome.exceptionOrNull()?.message
        loading = false
    }

    val favorites = ai.favoritesOf(ai.provider).toSet()
    /* the picker offers only models the chat endpoint answers; agents stay out, and say why */
    val excluded = models.filter { !ModelCompat.isChatModel(it.id) }
    val shown = models.filter { ModelCompat.isChatModel(it.id) }
        .filter { query.isBlank() || it.id.contains(query, true) }
        .sortedWith(compareByDescending<RemoteModel> { it.id in favorites }.thenBy { it.id })

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.modelsTitle) },
        text = {
            Column {
                AppField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchModels) },
                    leadingIcon = { Icon(M3Icons.of("search"), null, Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                when {
                    loading -> Text(s.loading, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                    error != null && models.isEmpty() -> Text(
                        s.connectionFailed + ": " + error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    models.isEmpty() -> Text(s.noModels, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
                if (excluded.isNotEmpty()) {
                    Text(
                        s.t(
                            "Left out: " + excluded.size + " agent model(s) that need a different endpoint.",
                            "مستبعدة: " + excluded.size + " من النماذج الوكيلة التي تحتاج نقطة اتصال مختلفة.",
                            "Исключено: " + excluded.size + " агентных моделей с другим endpoint.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                LazyColumn(Modifier.fillMaxWidth().height(300.dp).padding(top = 6.dp)) {
                    items(shown, key = { it.id }) { m ->
                        Surface(
                            onClick = { onPick(m.id) },
                            shape = Radii.tile,
                            color = if (m.id == ai.model) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            contentColor = if (m.id == ai.model) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.id, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                    val caps = buildList {
                                        m.context?.let { add(s.contextLabel + " " + compact(it)) }
                                        m.vision?.let { if (it) add(s.imagesLabel) }
                                        m.tools?.let { if (it) add(s.toolsCapLabel) }
                                    }
                                    if (caps.isNotEmpty()) {
                                        Text(
                                            caps.joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (m.id == ai.model) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(onClick = { onFavorite(m.id) }) {
                                    Icon(
                                        M3Icons.of(if (m.id in favorites) "star" else "star_border"),
                                        s.favoriteModels,
                                        Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                AppField(
                    value = manual,
                    onValueChange = { manual = it },
                    placeholder = { Text(s.manualModel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (manual.isNotBlank()) {
                    Capsule(s.done, { onPick(manual.trim()) }, tonal = true, icon = M3Icons.of("check"), modifier = Modifier.padding(top = 6.dp))
                }
            }
        },
        confirmButton = { TextPill(onClick = onDismiss) { Text(s.close) } },
    )
}

private fun compact(n: Int): String = when {
    n >= 1_000_000 -> (n / 1_000_000) .toString() + "M"
    n >= 1000 -> (n / 1000).toString() + "K"
    else -> n.toString()
}
