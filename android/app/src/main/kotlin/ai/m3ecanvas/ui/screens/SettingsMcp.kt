package ai.m3ecanvas.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.uid
import ai.m3ecanvas.data.HeaderPair
import ai.m3ecanvas.data.McpAuth
import ai.m3ecanvas.data.McpServer
import ai.m3ecanvas.data.McpStatus
import ai.m3ecanvas.data.McpTransport
import ai.m3ecanvas.data.OAuthConfig
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.components.AppDialog
import ai.m3ecanvas.ui.components.AppField
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.components.RoundIcon
import ai.m3ecanvas.ui.components.TextPill
import ai.m3ecanvas.ui.components.ThinRule
import ai.m3ecanvas.ui.theme.Radii
import kotlinx.coroutines.launch

/**
 * The tool servers, one card: each server with its health, what it offers, and which of its tools
 * run without asking. Every call is written to the log under the list.
 */
@Composable
fun McpSettingsCard(model: AppModel) {
    val s = model.strings
    var editing by remember { mutableStateOf<McpServer?>(null) }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }

    SettingsCard(s.mcpTitle, "layers", s.mcpSectionBody, trailing = {
        RoundIcon(M3Icons.of("add"), s.addServer, { editing = McpServer(id = uid(), name = "", url = "") }, size = 36.dp)
    }) {
        if (model.mcpServers.isEmpty()) {
            Text(s.noServersYet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            /* a named button as well as the header icon: a symbol in a corner is not discoverable */
            Capsule(s.addServer, { editing = McpServer(id = uid(), name = "", url = "") }, tonal = true, icon = M3Icons.of("add"))
        }
        model.mcpServers.forEach { server ->
            val status = model.mcpStatus[server.id] ?: McpStatus.Off
            ServerRow(
                s = s,
                server = server,
                status = status,
                tools = model.mcpTools[server.id].orEmpty().size,
                open = expanded[server.id] == true,
                onToggle = { expanded[server.id] = expanded[server.id] != true },
                onConnect = { if (status is McpStatus.Off || status is McpStatus.Failed) model.connectServer(server.id) else model.disconnectServer(server.id) },
                onEdit = { editing = server },
                onDelete = { model.deleteServer(server.id); model.announce(s.serverDeleted) },
            )
            if (expanded[server.id] == true) {
                ServerDetail(s, model, server)
            }
        }

        Spacer(Modifier.height(10.dp))
        ThinRule()
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.mcpLog, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (model.mcpLog.isNotEmpty()) Capsule(s.clearLog, { model.clearMcpLog() }, tonal = true)
        }
        if (model.mcpLog.isEmpty()) {
            Text(s.noMcpLog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column(Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                model.mcpLog.forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Icon(
                            M3Icons.of(if (line.ok) "check_circle" else "info"),
                            null,
                            Modifier.size(14.dp),
                            tint = if (line.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(line.server + " · " + line.what, style = MaterialTheme.typography.labelMedium)
                            Text(
                                line.output.take(240),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }

    editing?.let { server ->
        ServerEditor(s = s, server = server, onDismiss = { editing = null }) { saved ->
            model.saveServer(saved)
            model.announce(s.serverSaved)
            editing = null
        }
    }
}

@Composable
private fun ServerRow(
    s: Strings,
    server: McpServer,
    status: McpStatus,
    tools: Int,
    open: Boolean,
    onToggle: () -> Unit,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val dot = when (status) {
        is McpStatus.Ready -> MaterialTheme.colorScheme.primary
        is McpStatus.Connecting -> MaterialTheme.colorScheme.tertiary
        is McpStatus.Failed -> MaterialTheme.colorScheme.error
        McpStatus.Off -> MaterialTheme.colorScheme.outline
    }
    val label = when (status) {
        is McpStatus.Ready -> s.statusReady + " · " + tools + " " + s.toolsLabel
        is McpStatus.Connecting -> s.statusConnecting
        is McpStatus.Failed -> s.statusFailed + ": " + status.reason.take(60)
        McpStatus.Off -> s.statusOffline
    }
    Surface(
        onClick = onToggle,
        shape = Radii.tile,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = dot, modifier = Modifier.size(9.dp)) {}
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(server.name.ifBlank { server.url }, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            RoundIcon(M3Icons.of(if (status is McpStatus.Ready) "cloud_off" else "refresh"), s.connectNow, onConnect, size = 34.dp)
            RoundIcon(M3Icons.of("edit"), s.editServer, onEdit, size = 34.dp)
            RoundIcon(M3Icons.of("delete"), s.delete, onDelete, size = 34.dp)
        }
    }
}

/** what the server says it can do, and the switches that decide what it may do without asking */
@Composable
private fun ServerDetail(s: Strings, model: AppModel, server: McpServer) {
    var runningTool by remember { mutableStateOf<String?>(null) }
    val tools = model.mcpTools[server.id].orEmpty()
    val resources = model.mcpResources[server.id].orEmpty()
    val prompts = model.mcpPrompts[server.id].orEmpty()

    Column(Modifier.fillMaxWidth().padding(start = 14.dp, top = 4.dp, bottom = 6.dp)) {
        Text(s.mcpToolsHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (tools.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(s.toolsLabel, style = MaterialTheme.typography.titleSmall)
            tools.forEach { tool ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tool.title.ifBlank { tool.name }, style = MaterialTheme.typography.bodyMedium)
                        if (tool.description.isNotBlank()) {
                            Text(
                                tool.description.take(140),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    RoundIcon(M3Icons.of("run"), tool.name, { runningTool = tool.name }, size = 32.dp)
                    Switch(
                        checked = tool.name in server.autoApprove,
                        onCheckedChange = { on -> model.setToolAutoApprove(server.id, tool.name, on) },
                    )
                }
            }
        }
        if (resources.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(s.resourcesLabel, style = MaterialTheme.typography.titleSmall)
            resources.forEach { res ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(res.name.ifBlank { res.uri }, style = MaterialTheme.typography.bodyMedium)
                        Text(res.uri, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    TextPill(onClick = { model.readResourceIntoChat(server.id, res.uri) }) { Text(s.readResource) }
                }
            }
        }
        if (prompts.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(s.promptsLabel, style = MaterialTheme.typography.titleSmall)
            prompts.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.bodyMedium)
                        if (p.description.isNotBlank()) {
                            Text(p.description.take(120), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextPill(onClick = { model.sendChat(p.name + ": " + p.description) }) { Text(s.usePrompt) }
                }
            }
        }
    }

    runningTool?.let { name ->
        var args by remember(name) { mutableStateOf("{}") }
        AppDialog(
            onDismissRequest = { runningTool = null },
            title = { Text(name) },
            text = {
                AppField(
                    value = args,
                    onValueChange = { args = it },
                    label = { Text("JSON") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextPill(onClick = {
                    model.runTool(server.id, name, args)
                    runningTool = null
                }) { Text(s.done) }
            },
            dismissButton = { TextPill(onClick = { runningTool = null }) { Text(s.cancel) } },
        )
    }
}

/** one server, all its parts, in one dialog that scrolls */
@Composable
private fun ServerEditor(s: Strings, server: McpServer, onDismiss: () -> Unit, onSave: (McpServer) -> Unit) {
    var draft by remember { mutableStateOf(server) }
    var newHeaderName by remember { mutableStateOf("") }
    var newHeaderValue by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (server.name.isBlank()) s.addServer else s.editServer) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                AppField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = { Text(s.serverName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                AppField(
                    value = draft.url,
                    onValueChange = { draft = draft.copy(url = it) },
                    label = { Text(s.serverUrl) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(s.transportLabel, style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Capsule(s.transportHttp, { draft = draft.copy(transport = McpTransport.Http) }, selected = draft.transport == McpTransport.Http, modifier = Modifier.weight(1f))
                    Capsule(s.transportSse, { draft = draft.copy(transport = McpTransport.Sse) }, selected = draft.transport == McpTransport.Sse, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(s.authLabel, style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Capsule(s.authNone, { draft = draft.copy(auth = McpAuth.None) }, selected = draft.auth == McpAuth.None, modifier = Modifier.weight(1f))
                    Capsule(s.authBearer, { draft = draft.copy(auth = McpAuth.Bearer) }, selected = draft.auth == McpAuth.Bearer, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Capsule(s.authHeaders, { draft = draft.copy(auth = McpAuth.Headers) }, selected = draft.auth == McpAuth.Headers, modifier = Modifier.weight(1f))
                    Capsule(s.authOauth, { draft = draft.copy(auth = McpAuth.OAuth) }, selected = draft.auth == McpAuth.OAuth, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))

                when (draft.auth) {
                    McpAuth.Bearer -> AppField(
                        value = draft.bearer,
                        onValueChange = { draft = draft.copy(bearer = it) },
                        label = { Text(s.authBearer) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    McpAuth.Headers -> Column {
                        draft.headers.forEachIndexed { i, h ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(h.name + ": " + h.value, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                RoundIcon(M3Icons.of("delete"), s.delete, {
                                    draft = draft.copy(headers = draft.headers.filterIndexed { k, _ -> k != i })
                                }, size = 32.dp)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppField(newHeaderName, { newHeaderName = it }, label = { Text(s.headerName) }, singleLine = true, modifier = Modifier.weight(1f))
                            AppField(newHeaderValue, { newHeaderValue = it }, label = { Text(s.headerValue) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Capsule(s.addHeader, {
                            if (newHeaderName.isNotBlank()) {
                                draft = draft.copy(headers = draft.headers + HeaderPair(newHeaderName.trim(), newHeaderValue))
                                newHeaderName = ""
                                newHeaderValue = ""
                            }
                        }, tonal = true, icon = M3Icons.of("add"))
                    }
                    McpAuth.OAuth -> Column {
                        AppField(
                            value = draft.oauth.tokenUrl,
                            onValueChange = { draft = draft.copy(oauth = draft.oauth.copy(tokenUrl = it)) },
                            label = { Text(s.oauthTokenUrl) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        AppField(
                            value = draft.oauth.clientId,
                            onValueChange = { draft = draft.copy(oauth = draft.oauth.copy(clientId = it)) },
                            label = { Text(s.oauthClientId) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        AppField(
                            value = draft.oauth.clientSecret,
                            onValueChange = { draft = draft.copy(oauth = draft.oauth.copy(clientSecret = it)) },
                            label = { Text(s.oauthClientSecret) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        AppField(
                            value = draft.oauth.scope,
                            onValueChange = { draft = draft.copy(oauth = draft.oauth.copy(scope = it)) },
                            label = { Text(s.oauthScope) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Capsule(s.oauthGetToken, {
                            scope.launch {
                                val token = ai.m3ecanvas.data.OAuth.fetchToken(draft.oauth)
                                draft = draft.copy(accessToken = token.first, refreshToken = token.second, expiresAt = token.third)
                            }
                        }, tonal = true, icon = M3Icons.of("link"))
                        if (draft.accessToken.isNotBlank()) {
                            Text(
                                "token " + draft.accessToken.take(6) + "…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    McpAuth.None -> Unit
                }

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.enabledLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = draft.enabled, onCheckedChange = { draft = draft.copy(enabled = it) })
                }
            }
        },
        confirmButton = {
            PrimaryCapsule(s.save, { onSave(draft.copy(name = draft.name.ifBlank { draft.url })) })
        },
        dismissButton = { TextPill(onClick = onDismiss) { Text(s.cancel) } },
    )
}
