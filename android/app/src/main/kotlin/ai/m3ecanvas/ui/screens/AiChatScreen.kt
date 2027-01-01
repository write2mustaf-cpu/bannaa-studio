package ai.m3ecanvas.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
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
import ai.m3ecanvas.ui.theme.AiSkin
import androidx.compose.foundation.layout.imePadding
import ai.m3ecanvas.ui.components.ChatAction
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.style.TextDirection
import ai.m3ecanvas.data.ChatStatus

/** the assistant's face: the spark in a rounded square, the same mark the screen's head carries */
@Composable
fun AssistantFace(size: Int = 40) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.3f).dp)).background(AiSkin.active),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            M3Icons.of("auto_awesome"), null,
            Modifier.size((size * 0.52f).dp),
            tint = AiSkin.accent,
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
    var history by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    val input = model.chatDraft
    val context = LocalContext.current

    /* the microphone: the system recogniser's own words into the field, or a plain refusal */
    val dictate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val said = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!said.isNullOrBlank()) model.chatDraft = (model.chatDraft + " " + said).trim()
    }
    val attach = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
        }.getOrNull()
        if (text.isNullOrBlank()) model.announce(s.aiFileUnreadable)
        else model.chatDraft = (model.chatDraft + "\n\n" + text.trim().take(20_000)).trim()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = AiSkin.page,
    ) { pad ->
        /* the keyboard pushes the field up instead of covering the last message */
        Column(Modifier.fillMaxSize().padding(pad).imePadding().background(AiSkin.page)) {
            ChatHead(
                title = s.aiTitle,
                subtitle = if (configured) ai.model.ifBlank { provider.label } else s.providerUnsetHint,
                provider = provider,
                configured = configured,
                onProvider = { providerMenu = true },
                providerMenu = providerMenu,
                onDismissProvider = { providerMenu = false },
                onPickProvider = { q ->
                    providerMenu = false
                    model.setAi(ai.forProvider(q.key, q.baseUrl, q.model).remember())
                },
                onKey = { model.go(Route.Settings) },
                onNew = {
                    model.archiveCurrentChat()
                    model.clearChat()
                    model.chatDraft = ""
                },
                onHistory = { history = true },
                onSaved = { saved = true },
                onClose = { model.go(if (model.doc != null) Route.Designer else Route.Projects) },
            )
            if (saved) {
                SavedDesignsSheet(
                    model = model,
                    onDismiss = { saved = false },
                    onApplied = { saved = false },
                )
            }
            if (history) {
                ChatHistorySheet(
                    model = model,
                    onDismiss = { history = false },
                    onOpen = { id ->
                        model.openArchivedChat(id)
                        history = false
                    },
                )
            }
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
                enabled = !model.aiBusy,
                onSend = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        model.sendChat(if (askOnly) askPrefix + text else text)
                        model.chatDraft = ""
                    }
                },
                onStop = { model.stopChat() },
                onToggleAsk = { askOnly = !askOnly },
                onAttach = { attach.launch("text/*") },
                onDictate = {
                    val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, s.aiDictate)
                    try {
                        dictate.launch(ask)
                    } catch (e: ActivityNotFoundException) {
                        model.announce(s.aiVoiceUnavailable)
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

    Column(Modifier.fillMaxSize().background(AiSkin.page)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssistantFace(34)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    s.aiTitle,
                    style = TextStyle(fontSize = 13.5.sp, color = AiSkin.ink, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (configured) ai.model.ifBlank { provider.label } else s.providerUnsetHint,
                    style = TextStyle(fontSize = 11.sp, color = AiSkin.muted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconBtn(M3Icons.of("add_comment"), s.aiNewChat, { model.clearChat() }, container = Color.Transparent, tint = AiSkin.ink, size = 36.dp)
            IconBtn(M3Icons.of("settings"), s.settings, { model.go(Route.Settings) }, container = Color.Transparent, tint = AiSkin.ink, size = 36.dp)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AiSkin.line))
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
            enabled = !model.aiBusy,
            onSend = {
                val text = input.trim()
                if (text.isNotEmpty()) {
                    model.sendChat(text)
                    input = ""
                }
            },
            onStop = { model.stopChat() },
            onAttach = {},
            onDictate = {},
        )
    }
}

/**
 * One row, as asked: the way out, the model in use, then new chat, history, saved and the key.
 * The model capsule takes whatever width the screen leaves and ellipsizes there, so no button is
 * ever pushed off the edge; the whole name is in the sheet the capsule opens.
 */
@Composable
private fun ChatHead(
    title: String,
    subtitle: String,
    provider: Provider,
    configured: Boolean,
    onProvider: () -> Unit,
    providerMenu: Boolean,
    onDismissProvider: () -> Unit,
    onPickProvider: (Provider) -> Unit,
    onKey: () -> Unit,
    onNew: () -> Unit,
    onHistory: () -> Unit,
    onSaved: () -> Unit,
    onClose: () -> Unit,
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Box(Modifier.fillMaxWidth().background(AiSkin.bar)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChatAction(M3Icons.of("close"), s.close, onClose, size = 36.dp, iconSize = 20.dp)
            Row(
                Modifier.weight(1f).padding(horizontal = 2.dp).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp)).background(AiSkin.page)
                    .clickable(onClick = onProvider).padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProviderLogo(provider.key, provider.label, 18.dp)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = TextStyle(fontSize = 13.sp, color = AiSkin.ink, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        subtitle,
                        style = TextStyle(fontSize = 10.5.sp, color = AiSkin.muted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(M3Icons.of("expand_more"), null, Modifier.size(16.dp), tint = AiSkin.muted)
            }
            ChatAction(M3Icons.of("add_comment"), s.aiNewChat, onNew, size = 36.dp, iconSize = 20.dp)
            ChatAction(M3Icons.of("schedule"), s.aiHistory, onHistory)
            ChatAction(M3Icons.of("bookmark"), s.savedState, onSaved)
            ChatAction(
                M3Icons.of("key"),
                s.aiManageKeys,
                onKey,
                tint = if (configured) Color.Unspecified else AiSkin.accent,
            )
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
                        if (q.key == provider.key) Icon(M3Icons.of("check"), null, Modifier.size(16.dp), tint = AiSkin.accent)
                    },
                    onClick = { onPickProvider(q) },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Column {
                        Text(s.modelsTitle, style = TextStyle(fontSize = 13.sp, color = AiSkin.ink))
                        Text(
                            subtitle.ifBlank { "—" },
                            style = TextStyle(fontSize = 11.sp, color = AiSkin.muted),
                            maxLines = 2,
                        )
                    }
                },
                trailingIcon = { Icon(M3Icons.of("tune"), null, Modifier.size(16.dp), tint = AiSkin.muted) },
                onClick = onDismissProvider,
            )
        }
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
        items(model.chat, key = { it.id.ifBlank { it.hashCode().toString() } }) { message ->
            if (message.role == "user") {
                UserBubble(model, message)
            } else {
                when (message.status) {
                    ChatStatus.Failed -> FailedBubble(model, message)
                    ChatStatus.Cancelled -> StoppedBubble(model, message)
                    ChatStatus.Sending, ChatStatus.Streaming ->
                        if (message.hasContent) AssistantMessage(model, message, askOnly)
                        else Row(verticalAlignment = Alignment.CenterVertically) {
                            AssistantFace(28)
                            Spacer(Modifier.width(10.dp))
                            TypingDots()
                        }
                    ChatStatus.Done -> AssistantMessage(model, message, askOnly)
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
                .clip(RoundedCornerShape(if (compact) 20.dp else 28.dp)).background(AiSkin.active),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                M3Icons.of("auto_awesome"), null,
                Modifier.size(if (compact) 32.dp else 48.dp),
                tint = AiSkin.accent,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            s.aiWelcomeTitle,
            style = TextStyle(
                fontSize = if (compact) 16.sp else 22.sp,
                color = AiSkin.ink,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            s.aiGreeting,
            style = TextStyle(fontSize = 13.sp, color = AiSkin.muted, lineHeight = 20.sp),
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
                style = TextStyle(fontSize = 13.sp, color = AiSkin.ink),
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
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp))
            .background(AiSkin.bar).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(M3Icons.of("auto_awesome"), null, Modifier.size(16.dp), tint = AiSkin.accent)
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = TextStyle(fontSize = 13.sp, color = AiSkin.ink, lineHeight = 19.sp),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun UserBubble(model: AppModel, message: ChatMessage) {
    val s = model.strings
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Box(
            Modifier.widthIn(max = 320.dp).clip(
                RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
            ).background(AiSkin.accent).padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                message.text,
                style = TextStyle(fontSize = 14.sp, color = Color.White, lineHeight = 21.sp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            ChatAction(M3Icons.of("content_copy"), s.aiCopy, { model.copyText(message.text) }, size = 30.dp, iconSize = 16.dp)
            ChatAction(M3Icons.of("edit"), s.aiEditMessage, { model.editChatMessage(message) }, enabled = !model.aiBusy)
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
                                    style = TextStyle(fontSize = 14.sp, color = AiSkin.ink, lineHeight = 22.sp),
                                )
                                is Block.Code -> CodeBlock(block.code, block.language, model)
                            }
                        }
                    }
                }
            }
            if (message.status == ChatStatus.Done) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (message.text.isNotBlank()) {
                        ChatAction(M3Icons.of("content_copy"), s.aiCopy, { model.copyText(message.text) }, size = 30.dp, iconSize = 16.dp)
                    }
                    ChatAction(
                        M3Icons.of("refresh"),
                        s.aiRegenerate,
                        { model.regenerate(message) },
                        enabled = !model.aiBusy,
                    )
                }
            }
            message.calls.forEach { call -> ToolCard(model, call) }
            message.design?.let { design ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AiSkin.bar)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(M3Icons.of("layers"), null, Modifier.size(18.dp), tint = AiSkin.accent)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            design.title.ifBlank { s.aiDesignReady },
                            style = TextStyle(fontSize = 13.sp, color = AiSkin.ink, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            s.screensMany(design.frames.size) + " · " + design.paletteKey,
                            style = TextStyle(fontSize = 11.sp, color = AiSkin.muted),
                            maxLines = 1,
                        )
                    }
                    if (message.applied && model.canUndo(message.id)) {
                        ChatAction(M3Icons.of("undo"), s.aiUndoDesign, { model.undoAppliedDesign() }, size = 30.dp, iconSize = 16.dp)
                    }
                    if (message.applied) {
                        ChatAction(M3Icons.of("layers"), s.aiView, { model.go(Route.Designer) }, size = 30.dp, iconSize = 16.dp)
                    }
                    PrimaryCapsule(
                        if (message.applied) s.done else s.aiApplyDesign,
                        { model.applyChatDesign(message) },
                        icon = M3Icons.of(if (message.applied) "check" else "brush"),
                    )
                }
                /* what the operations did, in counts, not in symbols */
                if (message.changes > 0) {
                    Text(
                        countsLine(model, message),
                        style = TextStyle(fontSize = 12.sp, color = AiSkin.ink, fontWeight = FontWeight.Medium),
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }
                if (message.noChange) {
                    TextButton(onClick = { model.regenerate(message) }, modifier = Modifier.padding(start = 0.dp)) {
                        Text(s.aiRetry, style = TextStyle(fontSize = 13.sp, color = AiSkin.accent))
                    }
                }
                /* what the design will change, said before the button is pressed */
                model.designDiff(message).takeIf { it.isNotEmpty() }?.let { lines ->
                    Column(
                        Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        lines.forEach { line ->
                            Text(
                                line,
                                style = TextStyle(fontSize = 11.sp, color = AiSkin.muted, lineHeight = 16.sp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** "أُضيف 3 · عُدّل 2 · حُذف 0": only the counts that happened */
private fun countsLine(model: AppModel, message: ChatMessage): String {
    val s = model.strings
    val parts = mutableListOf<String>()
    if (message.added > 0) parts += s.aiAdded + " " + message.added
    if (message.updated > 0) parts += s.aiUpdated + " " + message.updated
    if (message.deleted > 0) parts += s.aiDeleted + " " + message.deleted
    if (message.moved > 0) parts += s.aiMoved + " " + message.moved
    return parts.joinToString(" · ")
}

/** a failed turn: the cause, a way to ask again, and the provider body kept under Details */
@Composable
private fun FailedBubble(model: AppModel, message: ChatMessage) {
    val s = model.strings
    var open by remember(message.id) { mutableStateOf(false) }
    val incompatible = message.error == s.aiModelNotCompatible
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AssistantFace(28)
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                message.error.ifBlank { s.connectionFailed },
                style = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onErrorContainer),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Capsule(s.aiRetry, { model.retryChat(message) }, tonal = true, icon = M3Icons.of("refresh"))
                if (incompatible) {
                    Capsule(
                        s.aiChangeModel,
                        { model.go(Route.Settings) },
                        icon = M3Icons.of("tune"),
                    )
                }
                if (message.detail.isNotBlank()) {
                    Capsule(s.aiDetails, { open = !open }, icon = M3Icons.of(if (open) "expand_less" else "expand_more"))
                }
            }
            if (open && message.detail.isNotBlank()) {
                DetailBox(model, message.detail)
            }
        }
    }
}

/** the provider's own words: monospaced, left to right whatever the interface language is */
@Composable
private fun DetailBox(model: AppModel, body: String) {
    val s = model.strings
    val pretty = remember(body) {
        runCatching {
            val t = body.trim()
            when {
                t.startsWith("{") -> org.json.JSONObject(t).toString(2)
                t.startsWith("[") -> org.json.JSONArray(t).toString(2)
                else -> t
            }
        }.getOrDefault(body)
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            pretty.take(4000),
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDirection = TextDirection.Ltr,
            ),
            modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
        )
        Capsule(s.copy, { model.copyText(pretty) }, icon = M3Icons.of("content_copy"))
    }
}

/** a turn the person stopped: what arrived is kept, and the question can be asked again */
@Composable
private fun StoppedBubble(model: AppModel, message: ChatMessage) {
    val s = model.strings
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AssistantFace(28)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (message.text.isNotBlank()) {
                Text(
                    message.text,
                    style = TextStyle(fontSize = 14.sp, color = AiSkin.muted, lineHeight = 22.sp),
                )
            }
            Capsule(s.aiRetry, { model.retryChat(message) }, tonal = true, icon = M3Icons.of("refresh"))
        }
    }
}

/** one tool call: what the assistant asked for, what came back, and the switch that ends the asking */
@Composable
private fun ToolCard(model: AppModel, call: ToolCallCard) {
    val s = model.strings
    val allowed = model.mcpServers.firstOrNull { it.id == call.serverId }?.autoApprove?.contains(call.tool) == true
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AiSkin.bar).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(M3Icons.of("layers"), null, Modifier.size(16.dp), tint = AiSkin.accent)
            Spacer(Modifier.width(6.dp))
            Text(
                call.server + " · " + call.tool,
                style = TextStyle(fontSize = 12.5.sp, color = AiSkin.ink, fontWeight = FontWeight.Medium),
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
                style = TextStyle(fontSize = 10.5.sp, color = AiSkin.muted),
                maxLines = 1,
            )
        }
        Text(
            call.input,
            style = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = AiSkin.muted),
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (call.output.isNotBlank()) {
            Text(
                call.output.take(600),
                style = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = AiSkin.ink),
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryCapsule(s.approveTool, { model.runTool(call.serverId, call.tool, call.input) }, icon = M3Icons.of("run"))
                TextPill(onClick = { model.setToolAutoApprove(call.serverId, call.tool, true) }) { Text(s.alwaysAllow) }
            }
            if (allowed) Text(s.alwaysAllow, style = TextStyle(fontSize = 10.5.sp, color = AiSkin.accent))
        }
    }
}

/** a fenced block gets its own box, its own direction, its own colours and a way to take it */
@Composable
private fun CodeBlock(code: String, language: String, model: AppModel) {
    val s = model.strings
    val clipboard = LocalClipboardManager.current
    val tokens = remember(code, language) { CodeText.tokens(code, if (language.isBlank()) "json" else language) }
    val styled = highlight(code, tokens)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AiSkin.bar),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                language.ifBlank { "code" },
                style = TextStyle(fontSize = 11.sp, color = AiSkin.muted),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            IconBtn(
                M3Icons.of("content_copy"), s.copy,
                {
                    clipboard.setText(AnnotatedString(code))
                    model.announce(s.copied)
                },
                container = Color.Transparent, tint = AiSkin.ink, size = 32.dp,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AiSkin.line))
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
                        color = AiSkin.ink,
                    ),
                )
            }
        }
    }
}

@Composable
private fun highlight(code: String, tokens: List<Token>): AnnotatedString {
    val comment = AiSkin.comment
    val string = AiSkin.string
    val number = AiSkin.number
    val keyword = AiSkin.keyword
    val annotation = AiSkin.annotation
    val tag = AiSkin.tag
    return buildAnnotatedString {
    append(code)
    tokens.forEach { token ->
        val color = when (token.kind) {
            TokenKind.Comment -> comment
            TokenKind.String -> string
            TokenKind.Number -> number
            TokenKind.Keyword -> keyword
            TokenKind.Annotation -> annotation
            TokenKind.Tag -> tag
        }
        addStyle(SpanStyle(color = color), token.start.coerceIn(0, code.length), token.end.coerceIn(0, code.length))
    }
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
                Modifier.size(7.dp).alpha(alpha).clip(CircleShape).background(AiSkin.accent),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(ai.m3ecanvas.ui.theme.LocalStrings.current.aiThinking, style = TextStyle(fontSize = 11.5.sp, color = AiSkin.muted))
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
    enabled: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onAttach: () -> Unit,
    onDictate: () -> Unit,
    onToggleAsk: () -> Unit = {},
) {
    val s = ai.m3ecanvas.ui.theme.LocalStrings.current
    Column(Modifier.fillMaxWidth().background(AiSkin.page)) {
        /* ask mode: answers in words and leaves the design alone. It says so, and it is one tap away */
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
                    .background(if (askOnly) AiSkin.active else AiSkin.bar)
                    .clickable(onClick = onToggleAsk)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    M3Icons.of("chat_bubble"), null, Modifier.size(16.dp),
                    tint = if (askOnly) AiSkin.accent else AiSkin.muted,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    s.aiAskMode,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        color = if (askOnly) AiSkin.accent else AiSkin.muted,
                        fontWeight = if (askOnly) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    maxLines = 1,
                )
            }
        }
        if (askOnly) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(M3Icons.of("chat_bubble"), null, Modifier.size(13.dp), tint = AiSkin.accent)
                Spacer(Modifier.width(6.dp))
                Text(
                    s.aiAskModeOn,
                    style = TextStyle(fontSize = 11.sp, color = AiSkin.accent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(AiSkin.bar)
                .border(1.dp, AiSkin.line, RoundedCornerShape(28.dp))
                .padding(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ChatAction(M3Icons.of("attach_file"), s.aiAttach, onAttach)
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp, max = 168.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        s.aiPlaceholder,
                        style = TextStyle(fontSize = 14.sp, color = AiSkin.muted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValue,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("chat-input"),
                    textStyle = TextStyle(fontSize = 14.sp, color = AiSkin.ink, lineHeight = 20.sp),
                    cursorBrush = SolidColor(AiSkin.accent),
                    maxLines = 6,
                    decorationBox = { inner ->
                        Box(
                            Modifier.padding(horizontal = 8.dp, vertical = 13.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) { inner() }
                    },
                )
            }
            ChatAction(M3Icons.of("mic"), s.aiDictate, onDictate)
            ChatAction(
                icon = M3Icons.of(if (enabled) "send" else "pause"),
                description = if (enabled) s.aiSend else s.aiStop,
                onClick = { if (enabled) onSend() else onStop() },
                container = if (enabled) AiSkin.accent else AiSkin.bar,
                tint = if (enabled) Color.White else AiSkin.ink,
                edge = Color.Transparent,
                enabled = if (enabled) value.isNotBlank() else true,
            )
        }
    }
}

/**
 * The designs the assistant produced in this conversation and the person kept. "Saved" is not a second
 * list to keep in step: it is a view over the turns already here, so it can never disagree with them.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SavedDesignsSheet(model: AppModel, onDismiss: () -> Unit, onApplied: () -> Unit) {
    val s = model.strings
    val saved = model.chat.filter { it.role == "assistant" && it.design != null }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AiSkin.page) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(
                s.savedState,
                style = TextStyle(fontSize = 16.sp, color = AiSkin.ink, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(bottom = 10.dp),
            )
            if (saved.isEmpty()) {
                Text(
                    s.aiGreeting,
                    style = TextStyle(fontSize = 13.sp, color = AiSkin.muted, lineHeight = 19.sp),
                )
            } else {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    saved.forEach { message ->
                        val design = message.design ?: return@forEach
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(AiSkin.bar).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(M3Icons.of("layers"), null, Modifier.size(18.dp), tint = AiSkin.accent)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    design.title.ifBlank { s.aiDesignReady },
                                    style = TextStyle(fontSize = 13.sp, color = AiSkin.ink, fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    s.screensMany(design.frames.size) + " · " + design.paletteKey,
                                    style = TextStyle(fontSize = 11.sp, color = AiSkin.muted),
                                    maxLines = 1,
                                )
                            }
                            PrimaryCapsule(
                                if (message.applied) s.done else s.aiApplyDesign,
                                {
                                    model.applyChatDesign(message)
                                    onApplied()
                                },
                                icon = M3Icons.of(if (message.applied) "check" else "brush"),
                            )
                        }
                    }
                }
            }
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

/** the conversations put away: words only, newest first, each opened with a tap */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ChatHistorySheet(model: AppModel, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val s = model.strings
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = ai.m3ecanvas.ui.theme.Radii.sheet,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    s.aiHistory,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                )
                ChatAction(M3Icons.of("close"), s.close, onDismiss)
            }
            if (model.chatArchive.isEmpty()) {
                Text(
                    s.t("Nothing saved yet", "لا يوجد محفوظ بعد", "Пока ничего нет"),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                    style = TextStyle(fontSize = 13.sp, color = AiSkin.muted),
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(model.chatArchive) { saved ->
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { onOpen(saved.id) }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(
                                    saved.title.ifBlank { s.aiNewChat },
                                    style = TextStyle(fontSize = 14.sp, color = AiSkin.ink, fontWeight = FontWeight.Medium),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${saved.turns.size}",
                                    style = TextStyle(fontSize = 11.sp, color = AiSkin.muted),
                                    maxLines = 1,
                                )
                            }
                            ChatAction(M3Icons.of("delete"), s.delete, { model.deleteArchivedChat(saved.id) }, size = 30.dp, iconSize = 16.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
