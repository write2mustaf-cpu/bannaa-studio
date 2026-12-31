package ai.m3ecanvas.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.data.AiClient
import ai.m3ecanvas.data.ChatMessage
import ai.m3ecanvas.data.Provider
import ai.m3ecanvas.data.ToolCallCard
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.components.ProviderLogo
import ai.m3ecanvas.ui.components.TextPill
import ai.m3ecanvas.ui.editor.CodeText
import ai.m3ecanvas.ui.editor.Token
import ai.m3ecanvas.ui.editor.TokenKind
import ai.m3ecanvas.ui.theme.EditorSkin
import androidx.compose.foundation.layout.imePadding

/** the assistant's face: the spark in a rounded square, the same mark the screen's head carries */
@Composable
fun AssistantFace(size: Int = 40) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.3f).dp)).background(EditorSkin.active),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            M3Icons.of("auto_awesome"), null,
            Modifier.size((size * 0.52f).dp),
            tint = EditorSkin.accent,
        )
    }
}

/**
 * The assistant, whole screen: its own head with the spark and the model in use, the conversation
 * with code in its own left-to-right box, and a field that grows as the question does.
 */
@Composable
fun AiChatScreen(model: AppModel) {
    val s = model.strings
    val ai = model.settings.ai
    val provider = AiClient.provider(ai.provider)
    val configured = ai.key.isNotBlank() || !provider.needsKey

    var askOnly by remember { mutableStateOf(false) }
    var providerMenu by remember { mutableStateOf(false) }
    val input = model.chatDraft

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = EditorSkin.page,
    ) { pad ->
        /* the keyboard pushes the field up instead of covering the last message */
        Column(Modifier.fillMaxSize().padding(pad).imePadding().background(EditorSkin.page)) {
            ChatHead(
                title = s.aiTitle,
                subtitle = if (configured) ai.model.ifBlank { provider.label } else s.providerUnsetHint,
                provider = provider,
                configured = configured,
                askOnly = askOnly,
                onAsk = { askOnly = !askOnly },
                onProvider = { providerMenu = true },
                providerMenu = providerMenu,
                onDismissProvider = { providerMenu = false },
                onPickProvider = { q ->
                    providerMenu = false
                    model.setAi(ai.forProvider(q.key, q.baseUrl, q.model).remember())
                },
                onKey = { model.go(Route.Settings) },
                onNew = {
                    model.clearChat()
                    model.chatDraft = ""
                },
                onClose = { model.go(if (model.doc != null) Route.Designer else Route.Projects) },
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Conversation(
                    model = model,
                    configured = configured,
                    askOnly = askOnly,
                    onSuggestion = { model.sendChat(it) },
                    onAddKey = { model.go(Route.Settings) },
                )
            }
            Composer(
                value = input,
                onValue = { model.chatDraft = it },
                askOnly = askOnly,
                onAskOff = { askOnly = false },
                enabled = !model.aiBusy,
                onSend = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        model.sendChat(if (askOnly) askPrefix + text else text)
                        model.chatDraft = ""
                    }
                },
            )
        }
    }
}

/** what a question in ask mode is wrapped in, so the design is read and not touched */
private const val askPrefix = "[Ask mode: answer the question in words only. Do not change the design.]\n\n"

/** the assistant inside the designer: the same head, the same conversation, less room */
@Composable
fun AiPanel(model: AppModel, embedded: Boolean = true) {
    val s = model.strings
    val ai = model.settings.ai
    val provider = AiClient.provider(ai.provider)
    val configured = ai.key.isNotBlank() || !provider.needsKey
    var input by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(EditorSkin.page)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssistantFace(34)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    s.aiTitle,
                    style = TextStyle(fontSize = 13.5.sp, color = EditorSkin.ink, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (configured) ai.model.ifBlank { provider.label } else s.providerUnsetHint,
                    style = TextStyle(fontSize = 11.sp, color = EditorSkin.muted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconBtn(M3Icons.of("add_comment"), s.aiNewChat, { model.clearChat() }, container = Color.Transparent, tint = EditorSkin.ink, size = 36.dp)
            IconBtn(M3Icons.of("settings"), s.settings, { model.go(Route.Settings) }, container = Color.Transparent, tint = EditorSkin.ink, size = 36.dp)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Conversation(
                model = model,
                configured = configured,
                askOnly = false,
                onSuggestion = { model.sendChat(it) },
                onAddKey = { model.go(Route.Settings) },
                compact = true,
            )
        }
        Composer(
            value = input,
            onValue = { input = it },
            askOnly = false,
            onAskOff = {},
            enabled = !model.aiBusy,
            onSend = {
                val text = input.trim()
                if (text.isNotEmpty()) {
                    model.sendChat(text)
                    input = ""
                }
            },
        )
    }
}

/** the head: the spark, the name in one line, the model under it, and the four ways out of here */
@Composable
private fun ChatHead(
    title: String,
    subtitle: String,
    provider: Provider,
    configured: Boolean,
    askOnly: Boolean,
    onAsk: () -> Unit,
    onProvider: () -> Unit,
    providerMenu: Boolean,
    onDismissProvider: () -> Unit,
    onPickProvider: (Provider) -> Unit,
    onKey: () -> Unit,
    onNew: () -> Unit,
    onClose: () -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().background(EditorSkin.bar)) {
            val roomy = maxWidth >= 380.dp
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(4.dp))
                AssistantFace(42)
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onProvider).padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        title,
                        style = TextStyle(fontSize = 15.sp, color = EditorSkin.ink, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProviderLogo(provider.key, provider.label, 14.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            subtitle,
                            style = TextStyle(fontSize = 11.sp, color = EditorSkin.muted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (roomy) {
                    Capsule(s.aiAskMode, onAsk, selected = askOnly, tonal = !askOnly, icon = M3Icons.of("chat_bubble"))
                    Spacer(Modifier.width(2.dp))
                } else {
                    IconBtn(
                        M3Icons.of("chat_bubble"), s.aiAskMode, onAsk,
                        container = if (askOnly) EditorSkin.active else Color.Transparent,
                        tint = if (askOnly) EditorSkin.accent else EditorSkin.ink,
                    )
                }
                IconBtn(
                    M3Icons.of("key"), s.aiAddKey, onKey,
                    container = if (configured) Color.Transparent else EditorSkin.active,
                    tint = if (configured) EditorSkin.ink else EditorSkin.accent,
                )
                IconBtn(M3Icons.of("add_comment"), s.aiNewChat, onNew, container = Color.Transparent, tint = EditorSkin.ink)
                IconBtn(M3Icons.of("close"), s.close, onClose, container = Color.Transparent, tint = EditorSkin.ink)
            }
            DropdownMenu(expanded = providerMenu, onDismissRequest = onDismissProvider) {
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
                            if (q.key == provider.key) Icon(M3Icons.of("check"), null, Modifier.size(16.dp), tint = EditorSkin.accent)
                        },
                        onClick = { onPickProvider(q) },
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
    }
}

/** the conversation, or the invitation when it is empty */
@Composable
private fun Conversation(
    model: AppModel,
    configured: Boolean,
    askOnly: Boolean,
    onSuggestion: (String) -> Unit,
    onAddKey: () -> Unit,
    compact: Boolean = false,
) {
    val s = model.strings
    val listState = rememberLazyListState()

    LaunchedEffect(model.chat.size, model.aiBusy) {
        if (model.chat.isNotEmpty()) listState.animateScrollToItem(model.chat.lastIndex)
    }

    if (model.chat.isEmpty()) {
        EmptyState(model, configured, onSuggestion, onAddKey, compact)
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag("chat-list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(model.chat) { message ->
            if (message.role == "user") UserBubble(message) else AssistantMessage(model, message, askOnly)
        }
        if (model.aiBusy) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistantFace(28)
                    Spacer(Modifier.width(10.dp))
                    TypingDots()
                }
            }
        }
        model.aiError?.let { error ->
            item { ErrorCard(error, model) }
        }
    }
}

@Composable
private fun EmptyState(
    model: AppModel,
    configured: Boolean,
    onSuggestion: (String) -> Unit,
    onAddKey: () -> Unit,
    compact: Boolean,
) {
    val s = model.strings
    val suggestions = listOf(
        s.t("Design a recipes app with three screens", "صمّم تطبيق وصفات بثلاث شاشات", "Создай приложение рецептов с тремя экранами"),
        s.t("Add a settings screen with a green palette", "أضف شاشة إعدادات بلوحة ألوان خضراء", "Добавь экран настроек с зелёной палитрой"),
        s.t("Make this design dark with full corners", "اجعل هذا التصميم داكناً وبزوايا كاملة", "Сделай этот дизайн тёмным с полными скруглениями"),
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.padding(vertical = 8.dp).size(if (compact) 64.dp else 96.dp)
                .clip(RoundedCornerShape(if (compact) 20.dp else 28.dp)).background(EditorSkin.active),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                M3Icons.of("auto_awesome"), null,
                Modifier.size(if (compact) 32.dp else 48.dp),
                tint = EditorSkin.accent,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            s.aiAgentTitle,
            style = TextStyle(
                fontSize = if (compact) 16.sp else 19.sp,
                color = EditorSkin.ink,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            s.aiAgentBody,
            style = TextStyle(fontSize = 13.sp, color = EditorSkin.muted, lineHeight = 20.sp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(22.dp))
        if (configured) {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                suggestions.forEach { suggestion ->
                    SuggestionPill(suggestion) { onSuggestion(suggestion) }
                }
            }
        } else {
            Text(
                s.aiAddKeyToStart,
                style = TextStyle(fontSize = 13.sp, color = EditorSkin.ink),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(12.dp))
            PrimaryCapsule(s.aiAddKey, onAddKey, icon = M3Icons.of("key"))
        }
    }
}

/** a suggestion is a capsule, and a capsule that holds a sentence has to wrap inside itself */
@Composable
private fun SuggestionPill(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
            .background(EditorSkin.bar).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(M3Icons.of("auto_awesome"), null, Modifier.size(16.dp), tint = EditorSkin.accent)
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = TextStyle(fontSize = 13.sp, color = EditorSkin.ink, lineHeight = 19.sp),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun UserBubble(message: ChatMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(
            Modifier.widthIn(max = 320.dp).clip(
                RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
            ).background(EditorSkin.accent).padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                message.text,
                style = TextStyle(fontSize = 14.sp, color = Color.White, lineHeight = 21.sp),
            )
        }
    }
}

/** an answer is not a bubble: it is a column of wide, readable paragraphs */
@Composable
private fun AssistantMessage(model: AppModel, message: ChatMessage, askOnly: Boolean) {
    val s = model.strings
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AssistantFace(28)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (message.text.isNotBlank()) {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        message.text.splitIntoBlocks().forEach { block ->
                            when (block) {
                                is Block.Prose -> Text(
                                    block.text,
                                    style = TextStyle(fontSize = 14.sp, color = EditorSkin.ink, lineHeight = 22.sp),
                                )
                                is Block.Code -> CodeBlock(block.code, block.language, model)
                            }
                        }
                    }
                }
            }
            message.calls.forEach { call -> ToolCard(model, call) }
            message.design?.let { design ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(EditorSkin.bar)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(M3Icons.of("layers"), null, Modifier.size(18.dp), tint = EditorSkin.accent)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            design.title.ifBlank { s.aiDesignReady },
                            style = TextStyle(fontSize = 13.sp, color = EditorSkin.ink, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            s.screensMany(design.frames.size) + " · " + design.paletteKey,
                            style = TextStyle(fontSize = 11.sp, color = EditorSkin.muted),
                            maxLines = 1,
                        )
                    }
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

/** one tool call: what the assistant asked for, what came back, and the switch that ends the asking */
@Composable
private fun ToolCard(model: AppModel, call: ToolCallCard) {
    val s = model.strings
    val allowed = model.mcpServers.firstOrNull { it.id == call.serverId }?.autoApprove?.contains(call.tool) == true
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(EditorSkin.bar).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(M3Icons.of("layers"), null, Modifier.size(16.dp), tint = EditorSkin.accent)
            Spacer(Modifier.width(6.dp))
            Text(
                call.server + " · " + call.tool,
                style = TextStyle(fontSize = 12.5.sp, color = EditorSkin.ink, fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    call.running -> s.statusConnecting
                    call.output.isNotBlank() -> s.toolRan
                    else -> s.needsApproval
                },
                style = TextStyle(fontSize = 10.5.sp, color = EditorSkin.muted),
                maxLines = 1,
            )
        }
        Text(
            call.input,
            style = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = EditorSkin.muted),
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (call.output.isNotBlank()) {
            Text(
                call.output.take(600),
                style = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = EditorSkin.ink),
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryCapsule(s.approveTool, { model.runTool(call.serverId, call.tool, call.input) }, icon = M3Icons.of("run"))
                TextPill(onClick = { model.setToolAutoApprove(call.serverId, call.tool, true) }) { Text(s.alwaysAllow) }
            }
            if (allowed) Text(s.alwaysAllow, style = TextStyle(fontSize = 10.5.sp, color = EditorSkin.accent))
        }
    }
}

/** a fenced block gets its own box, its own direction, its own colours and a way to take it */
@Composable
private fun CodeBlock(code: String, language: String, model: AppModel) {
    val s = model.strings
    val clipboard = LocalClipboardManager.current
    val tokens = remember(code, language) { CodeText.tokens(code, if (language.isBlank()) "json" else language) }
    val styled = remember(tokens) { highlight(code, tokens) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(EditorSkin.bar),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                language.ifBlank { "code" },
                style = TextStyle(fontSize = 11.sp, color = EditorSkin.muted),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            IconBtn(
                M3Icons.of("content_copy"), s.copy,
                {
                    clipboard.setText(AnnotatedString(code))
                    model.announce(s.copied)
                },
                container = Color.Transparent, tint = EditorSkin.ink, size = 32.dp,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    styled,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = EditorSkin.ink,
                    ),
                )
            }
        }
    }
}

private fun highlight(code: String, tokens: List<Token>): AnnotatedString = buildAnnotatedString {
    append(code)
    tokens.forEach { token ->
        val color = when (token.kind) {
            TokenKind.Comment -> EditorSkin.comment
            TokenKind.String -> EditorSkin.string
            TokenKind.Number -> EditorSkin.number
            TokenKind.Keyword -> EditorSkin.keyword
            TokenKind.Annotation -> EditorSkin.annotation
            TokenKind.Tag -> EditorSkin.tag
        }
        addStyle(SpanStyle(color = color), token.start.coerceIn(0, code.length), token.end.coerceIn(0, code.length))
    }
}

/** three dots that breathe, so waiting has a face */
@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = i * 160),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$i",
            )
            Box(
                Modifier.size(7.dp).alpha(alpha).clip(CircleShape).background(EditorSkin.accent),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(ai.m3ecanvas.ui.theme.LocalStrings.current.aiThinking, style = TextStyle(fontSize = 11.5.sp, color = EditorSkin.muted))
    }
}

@Composable
private fun ErrorCard(error: String, model: AppModel) {
    val s = model.strings
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFDECEA)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(M3Icons.of("warning"), null, Modifier.size(16.dp), tint = Color(0xFF8C1D18))
            Spacer(Modifier.width(6.dp))
            Text(
                error,
                style = TextStyle(fontSize = 12.5.sp, color = Color(0xFF8C1D18), lineHeight = 18.sp),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextPill(onClick = { model.clearChat() }) { Text(s.retry) }
            TextPill(onClick = { model.go(Route.Settings) }) { Text(s.settings) }
        }
    }
}

/** the field: round, growing with the text, with the send button beside it */
@Composable
private fun Composer(
    value: String,
    onValue: (String) -> Unit,
    askOnly: Boolean,
    onAskOff: () -> Unit,
    enabled: Boolean,
    onSend: () -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column(Modifier.fillMaxWidth().background(EditorSkin.page)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(EditorSkin.line))
        if (askOnly) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(M3Icons.of("chat_bubble"), null, Modifier.size(14.dp), tint = EditorSkin.accent)
                Spacer(Modifier.width(6.dp))
                Text(
                    s.aiAskModeOn,
                    style = TextStyle(fontSize = 11.sp, color = EditorSkin.accent),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconBtn(M3Icons.of("close"), s.close, onAskOff, container = Color.Transparent, tint = EditorSkin.muted, size = 24.dp)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(
                Modifier.weight(1f).heightIn(min = 56.dp, max = 176.dp)
                    .clip(RoundedCornerShape(24.dp)).background(EditorSkin.bar),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        s.aiPlaceholder,
                        style = TextStyle(fontSize = 14.sp, color = EditorSkin.muted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValue,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("chat-input"),
                    textStyle = TextStyle(fontSize = 14.sp, color = EditorSkin.ink, lineHeight = 20.sp),
                    cursorBrush = SolidColor(EditorSkin.accent),
                    maxLines = 6,
                    decorationBox = { inner ->
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), contentAlignment = Alignment.CenterStart) {
                            inner()
                        }
                    },
                )
            }
            Spacer(Modifier.width(8.dp))
            IconBtn(
                M3Icons.of("send"), s.aiSend, onSend,
                enabled = enabled && value.isNotBlank(),
                container = EditorSkin.accent, tint = Color.White, size = 48.dp,
            )
        }
    }
}

/** a reply is prose with code fences; this keeps the two apart without losing either */
internal sealed interface Block {
    data class Prose(val text: String) : Block
    data class Code(val code: String, val language: String) : Block
}

internal fun splitReply(text: String): List<Block> = text.splitIntoBlocks()

private fun String.splitIntoBlocks(): List<Block> {
    val out = mutableListOf<Block>()
    var rest = this
    while (true) {
        val open = rest.indexOf("```")
        if (open < 0) {
            if (rest.isNotBlank()) out += Block.Prose(rest.trim())
            break
        }
        val before = rest.substring(0, open)
        if (before.isNotBlank()) out += Block.Prose(before.trim())
        val afterFence = rest.substring(open + 3)
        val newline = afterFence.indexOf('\n')
        val language = if (newline >= 0) afterFence.substring(0, newline).trim() else ""
        val body = if (newline >= 0) afterFence.substring(newline + 1) else afterFence
        val close = body.indexOf("```")
        if (close < 0) {
            out += Block.Code(body.trimEnd(), language)
            break
        }
        out += Block.Code(body.substring(0, close).trimEnd(), language)
        rest = body.substring(close + 3)
    }
    return out
}
