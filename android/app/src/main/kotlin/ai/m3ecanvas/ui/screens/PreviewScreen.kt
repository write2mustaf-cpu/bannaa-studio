package ai.m3ecanvas.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import ai.m3ecanvas.ui.components.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import ai.m3ecanvas.ui.components.TextPill
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.EventHost
import ai.m3ecanvas.core.play
import ai.m3ecanvas.core.summary
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.NavTab
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.PHONE_H
import ai.m3ecanvas.core.PHONE_W
import ai.m3ecanvas.core.Transition
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameLengthOf
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.frameSizeOf
import ai.m3ecanvas.core.layoutOf
import ai.m3ecanvas.core.pullInto
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.canvas.PartView
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.theme.toColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.content.Intent
import android.net.Uri
import java.io.File

/**
 * The preview: one screen standing large, its parts live. A tap that carries an action moves to
 * the screen it names, with the transition it was given; the body of a longer screen scrolls under
 * its bars; a running timer counts down and can be paused and reset.
 */
@Composable
fun PreviewScreen(model: AppModel) {
    val s = model.strings
    val doc = model.doc ?: return
    val palette = model.paletteFor(doc)
    val theme = doc.themeOrDefault
    val widths = remember(doc) { estimatedWidths(doc.groups, theme.emphasized) }
    val configuration = LocalConfiguration.current

    var current by remember { mutableStateOf(doc.frames.firstOrNull()?.id) }
    var transition by remember { mutableStateOf(Transition.Slide) }
    var backStack by remember { mutableStateOf(listOf<String>()) }
    val tabState = remember { mutableStateMapOf<String, Int>() }
    val checkedState = remember { mutableStateMapOf<String, Boolean>() }
    /* the number a stepper shows during a run: the document keeps the value it was designed with */
    val valueState = remember { mutableStateMapOf<String, Int>() }
    val textState = remember { mutableStateMapOf<String, String>() }

    /* the timer a screen carries: a mm:ss label with a pause and a reset beside it */
    val timerItem = remember(current, doc) {
        doc.groups
            .filter { frameOfGroup(it, doc.frames, widths)?.id == current }
            .flatMap { it.items }
            .firstOrNull { it.kind == Kind.Text && Regex("^\\d{1,2}:\\d{2}$").matches(it.label.trim()) }
    }
    val timerStart = remember(timerItem?.id) {
        timerItem?.label?.split(":")?.let { parts ->
            (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
        } ?: 0
    }
    var remaining by remember(timerItem?.id) { mutableStateOf(timerStart) }
    var running by remember(timerItem?.id) { mutableStateOf(timerItem != null) }
    LaunchedEffect(timerItem?.id, running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining -= 1
        }
    }

    var message by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pickFor by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    /* picking an image is real: the chosen picture is copied into the project and becomes the part's src */
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = pickFor
        pickFor = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        val copy = runCatching {
            val name = "img_" + System.currentTimeMillis() + ".png"
            val dir = File(context.filesDir, "images").apply { mkdirs() }
            val file = File(dir, name)
            context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
            file.absolutePath
        }.getOrNull()
        if (copy == null) {
            message = s.eventPickImage
        } else {
            model.updatePart(target) { it.copy(src = copy) }
            message = s.eventPickImage
        }
    }

    fun goTo(action: Action) {
        when (action.to) {
            "back" -> {
                val prev = backStack.lastOrNull()
                if (prev != null) {
                    backStack = backStack.dropLast(1)
                    transition = action.transition
                    current = prev
                }
            }
            "link" -> Unit
            else -> if (doc.frames.any { it.id == action.to } && action.to != current) {
                backStack = backStack + listOfNotNull(current)
                transition = action.transition
                current = action.to
            }
        }
    }

    val host = remember(doc, current) {
        object : EventHost {
            override fun navigate(frameId: String, transition: Transition) =
                goTo(Action(to = frameId, transition = transition))

            override fun back() = goTo(Action(to = "back"))

            override fun openLink(url: String) {
                if (url.isBlank()) return
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure { message = url }
            }

            override fun showMessage(text: String) {
                message = text
                scope.launch { snackbar.showSnackbar(text) }
            }

            override fun showDialog(title: String, text: String) {
                dialog = title to text
            }

            override fun call(phone: String) {
                if (phone.isBlank()) return
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure { message = phone }
            }

            override fun share(text: String) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(intent, s.eventShare).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }

            override fun pickImage() {
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }

            override fun send(text: String) {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                runCatching { context.startActivity(Intent.createChooser(intent, s.eventSend).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .onFailure { message = text }
            }
        }
    }

    fun run(action: Action?, partId: String? = null) {
        if (action == null) return
        pickFor = partId
        action.play(host)
    }

    val frame = doc.frames.firstOrNull { it.id == current } ?: doc.frames.firstOrNull() ?: return
    val (w, h) = frameSizeOf(frame)
    val length = frameLengthOf(frame)
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)
            ,
    ) {
        /* the control card: back, the screen's name, close, on its own lifted surface */
        Surface(
            shape = ai.m3ecanvas.ui.theme.Radii.pill,
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = ai.m3ecanvas.ui.theme.Lift.raised,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(M3Icons.of("arrow_back"), s.back, {
                    val prev = backStack.lastOrNull()
                    if (prev != null) { backStack = backStack.dropLast(1); current = prev }
                }, enabled = backStack.isNotEmpty(), container = androidx.compose.ui.graphics.Color.Transparent)
                Text(
                    frame.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconBtn(M3Icons.of("close"), s.previewClose, { model.go(Route.Designer) }, container = androidx.compose.ui.graphics.Color.Transparent)
            }
        }

        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val maxH = constraints.maxHeight.toFloat()
            val maxW = constraints.maxWidth.toFloat()
            val density = this@BoxWithConstraints
            val d = androidx.compose.ui.platform.LocalDensity.current
            val scale = minOf(
                (maxW - 32.dp.value * d.density) / (w * d.density),
                (maxH - 32.dp.value * d.density) / (h * d.density),
            )
            AnimatedContent(
                targetState = frame,
                transitionSpec = {
                    when (transition) {
                        Transition.Slide -> slideInHorizontally(tween(280)) { it } togetherWith slideOutHorizontally(tween(280)) { -it / 3 }
                        Transition.SlideLeft -> slideInHorizontally(tween(280)) { -it } togetherWith slideOutHorizontally(tween(280)) { it / 3 }
                        Transition.SlideUp -> slideInVertically(tween(280)) { it } togetherWith slideOutVertically(tween(280)) { -it / 3 }
                        Transition.SlideDown -> slideInVertically(tween(280)) { -it } togetherWith slideOutVertically(tween(280)) { it / 3 }
                        Transition.Expand -> fadeIn(tween(280)) togetherWith fadeOut(tween(200))
                        Transition.None -> fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        Transition.Fade -> fadeIn(tween(280)) togetherWith fadeOut(tween(280))
                    }
                },
                label = "screen",
                modifier = Modifier.fillMaxSize(),
            ) { shown ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .testTag(ai.m3ecanvas.ui.screens.DESIGN_SURFACE)
                            .size((w * scale).dp, (h * scale).dp)
                            .clip(RoundedCornerShape((40 * scale).dp))
                            .background(palette.surface.toColor())
                            .border(
                                1.dp,
                                palette.outlineVariant.toColor().copy(alpha = 0.5f),
                                RoundedCornerShape((40 * scale).dp),
                            ),
                    ) {
                        Box(
                            Modifier.size((w * scale).dp, (h * scale).dp).verticalScroll(rememberScrollState()),
                        ) {
                            Box(
                                Modifier
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                                    }
                                    .size(w.dp, length.dp),
                            ) {
                                doc.groups
                                    .filter { frameOfGroup(it, doc.frames, widths)?.id == shown.id }
                                    .forEach { g ->
                                        layoutOf(g, widths)
                                            .map { ai.m3ecanvas.core.fitInto(shown, it, rtl) }
                                            .forEach { pl ->
                                            var item = pl.item
                                            val tabIndex = tabState[item.id]
                                            if (tabIndex != null && (item.kind == Kind.Tabs || item.kind == Kind.BottomNav || item.kind == Kind.NavRail)) {
                                                item = item.copy(selected = tabIndex)
                                            }
                                            val checked = checkedState[item.id]
                                            if (checked != null) item = item.copy(checked = checked)
                                            if (timerItem != null && item.id == timerItem.id) {
                                                item = item.copy(label = "%02d:%02d".format(remaining / 60, remaining % 60))
                                            }
                                            if (item.kind == Kind.IconButton && timerItem != null) {
                                                when (item.icon) {
                                                    "pause" -> item = item.copy(icon = if (running) "pause" else "play_arrow")
                                                    "refresh" -> item = item.copy(icon = "refresh")
                                                }
                                            }
                                            Box(
                                                Modifier
                                                    .offset(x = (pl.x - shown.x).dp, y = (pl.y - shown.y).dp)
                                                    .size(pl.w.dp, pl.h.dp),
                                            ) {
                                                PartView(
                                                    item.copy(value = valueState[item.id] ?: item.value), palette, theme, s, pl.w, pl.h,
                                                    onAction = { run(it, item.id) },
                                                    onLongAction = { run(it, item.id) },
                                                    onTab = { i ->
                                                        tabState[item.id] = i
                                                        item.actions["tab:$i"]?.let { run(it, item.id) }
                                                    },
                                                    onText = { typed -> textState[item.id] = typed },
                                                    onToggle = { on -> checkedState[item.id] = on },
                                                    onValue = { n -> valueState[item.id] = n },
                                                    onIconPress = { icon ->
                                                        if (timerItem == null) {
                                                            item.action?.let { run(it, item.id) }
                                                        } else {
                                                            when (icon) {
                                                                "pause", "play_arrow" -> running = !running
                                                                "refresh" -> { remaining = timerStart; running = true }
                                                                else -> item.action?.let { run(it, item.id) }
                                                            }
                                                        }
                                                    },
                                                    textValue = textState[item.id],
                                                    animate = true,
                                                )
                                            }
                                        }
                                    }
                            }
                        }
                    }
                }
            }
        }
    }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        dialog?.let { (title, text) ->
            AppDialog(
                onDismissRequest = { dialog = null },
                title = { Text(title.ifBlank { s.eventDialog }) },
                text = { Text(text) },
                confirmButton = { TextPill(onClick = { dialog = null }) { Text(s.close) } },
            )
        }
    }
}
