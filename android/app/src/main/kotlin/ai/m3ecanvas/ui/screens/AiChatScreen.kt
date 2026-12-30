package ai.m3ecanvas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import ai.m3ecanvas.data.AiClient
import ai.m3ecanvas.ui.components.ProviderLogo
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import ai.m3ecanvas.ui.components.AppCard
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.data.ChatMessage
import ai.m3ecanvas.data.ToolCallCard
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.Logo
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.theme.Radii
import ai.m3ecanvas.ui.theme.toColor

/** the assistant's face: a ring of the theme's colours with the tool mark inside */
@Composable
fun AssistantFace(size: Int = 40) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            M3Icons.of("smart_toy"), null,
            Modifier.size((size * 0.55f).dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/**
 * Who answers, and with what: the provider's own mark, its name, the model in use, a one-tap switch
 * to any other provider, and — when nothing is set up — the way into that provider's settings.
 */
@Composable
private fun ChatProviderHeader(model: AppModel, modifier: Modifier = Modifier, compact: Boolean = false) {
    val s = model.strings
    val ai = model.settings.ai
    val p = AiClient.provider(ai.provider)
    val configured = ai.key.isNotBlank() || !p.needsKey
    var open by remember { mutableStateOf(false) }
    Row(
        modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProviderLogo(p.key, p.label, if (compact) 28.dp else 32.dp)
        Spacer(Modifier.width(8.dp))
        Column(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                .clickable { open = true }.padding(vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                p.label,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (configured) ai.model.ifBlank { s.providerNotSet } else s.providerUnsetHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!configured) {
            Capsule(s.setUpProvider, { model.go(Route.Settings) }, tonal = true, icon = M3Icons.of("settings"))
            Spacer(Modifier.width(4.dp))
        }
        Box {
            IconBtn(M3Icons.of("expand_more"), s.quickSwitch, { open = true }, size = if (compact) 32.dp else 40.dp)
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                /* the models pinned for this provider come first: a model is one tap away too */
                val pinned = model.settings.ai.favoritesOf(ai.provider)
                if (pinned.isNotEmpty()) {
                    pinned.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = {
                                Icon(
                                    M3Icons.of(if (m == ai.model) "check" else "layers"),
                                    null,
                                    Modifier.size(16.dp),
                                    tint = if (m == ai.model) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = {
                                open = false
                                model.setAi(ai.copy(model = m).remember())
                            },
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                }
                AiClient.PROVIDERS.forEach { q ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProviderLogo(q.key, q.label, 20.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(q.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        trailingIcon = {
                            if (q.key == ai.provider) Icon(M3Icons.of("check"), null, Modifier.size(16.dp))
                        },
                        onClick = {
                            open = false
                            model.setAi(model.settings.ai.forProvider(q.key, q.baseUrl, q.model).remember())
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun AiChatScreen(model: AppModel) {
    val s = model.strings
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(M3Icons.of("arrow_back"), s.back, {
                    model.go(if (model.doc != null) Route.Designer else Route.Projects)
                })
                Spacer(Modifier.width(4.dp))
                ChatProviderHeader(model, Modifier.weight(1f))
                IconBtn(M3Icons.of("add"), s.aiNewChat, { model.clearChat() })
                IconBtn(M3Icons.of("settings"), s.settings, { model.go(Route.Settings) })
            }
        },
    ) { pad ->
        AiChatBody(model, Modifier.padding(pad))
    }
}

@Composable
fun AiPanel(model: AppModel, embedded: Boolean = true) {
    val s = model.strings
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ChatProviderHeader(model, compact = true, modifier = Modifier.weight(1f))
            IconBtn(M3Icons.of("add"), s.aiNewChat, { model.clearChat() }, size = 32.dp)
            Spacer(Modifier.width(4.dp))
        }
        AiChatBody(model, Modifier.fillMaxSize(), compact = true)
    }
}

@Composable
fun AiChatBody(model: AppModel, modifier: Modifier = Modifier, compact: Boolean = false) {
    val s = model.strings
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(model.chat.size, model.aiBusy) {
        if (model.chat.isNotEmpty()) listState.animateScrollToItem(model.chat.size)
    }

    Column(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (model.chat.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(14.dp)) {
                            AssistantFace(30)
                            Spacer(Modifier.width(10.dp))
                            Text(s.aiGreeting, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                        listOf(
                            s.t("Design a recipes app with three screens", "صمّم تطبيق وصفات بثلاث شاشات", "Создай приложение рецептов с тремя экранами"),
                            s.t("Add a settings screen with a green palette", "أضف شاشة إعدادات بلوحة ألوان خضراء", "Добавь экран настроек с зелёной палитрой"),
                            s.t("Make this design dark with full corners", "اجعل هذا التصميم داكناً وبزوايا كاملة", "Сделай этот дизайн тёмным с полными скруглениями"),
                        ).forEach { example ->
                            Capsule(example, { model.sendChat(example) }, tonal = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            items(model.chat) { message -> ChatBubble(model, message) }
            if (model.aiBusy) {
                item {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(s.aiThinking, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            model.aiError?.let { error ->
                item {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            Row {
                                TextPill(onClick = { model.clearChat() }) { Text(s.retry) }
                                TextPill(onClick = { model.go(Route.Settings) }) { Text(s.settings) }
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            AppField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(s.aiPlaceholder, maxLines = 2) },
                modifier = Modifier.weight(1f).heightIn(max = 120.dp),
                maxLines = 4,
            )
            Spacer(Modifier.width(8.dp))
            IconBtn(
                M3Icons.of("send"), s.aiSend,
                { model.sendChat(input); if (input.isNotBlank()) input = "" },
                enabled = !model.aiBusy,
                container = MaterialTheme.colorScheme.primary,
                tint = MaterialTheme.colorScheme.onPrimary,
                size = 48.dp,
            )
        }
    }
}

/** one tool call: what the assistant asked for, what came back, and the switch that ends the asking */
@Composable
private fun ToolCard(model: AppModel, call: ToolCallCard) {
    val s = model.strings
    val allowed = model.mcpServers.firstOrNull { it.id == call.serverId }?.autoApprove?.contains(call.tool) == true
    AppCard(Modifier.fillMaxWidth().padding(top = 6.dp), shape = Radii.card) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(M3Icons.of("layers"), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(call.server + " · " + call.tool, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1)
                Text(
                    when {
                        call.running -> s.statusConnecting
                        call.output.isNotBlank() -> s.toolRan
                        else -> s.needsApproval
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                call.input,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (call.output.isNotBlank()) {
                Text(
                    call.output.take(600),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.padding(top = 6.dp),
                )
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrimaryCapsule(s.approveTool, { model.runTool(call.serverId, call.tool, call.input) }, icon = M3Icons.of("run"))
                    TextPill(onClick = { model.setToolAutoApprove(call.serverId, call.tool, true) }) { Text(s.alwaysAllow) }
                }
                if (allowed) Text(s.alwaysAllow, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ChatBubble(model: AppModel, message: ChatMessage) {
    val s = model.strings
    val mine = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        if (!mine) {
            AssistantFace(26)
            Spacer(Modifier.width(8.dp))
        }
        Column(
            Modifier.fillMaxWidth(0.86f),
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomStart = if (mine) 20.dp else 6.dp,
                    bottomEnd = if (mine) 6.dp else 20.dp,
                ),
                color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            ) {
                Text(message.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
            message.calls.forEach { call -> ToolCard(model, call) }
            message.design?.let { design ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(M3Icons.of("layers"), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                design.title.ifBlank { s.aiDesignReady },
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                        }
                        Text(
                            s.screensMany(design.frames.size) + " · " + design.paletteKey,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryCapsule(
                                if (message.applied) s.done else s.aiApplyDesign,
                                { model.applyChatDesign(message) },
                                icon = M3Icons.of(if (message.applied) "check" else "brush"),
                            )
                        }
                    }
                }
            }
        }
    }
}
