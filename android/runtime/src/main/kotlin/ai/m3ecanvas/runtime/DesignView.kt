package ai.m3ecanvas.runtime

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.text.Editable
import android.text.InputType
import android.view.KeyEvent
import android.view.ViewConfiguration
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.OverScroller
import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.EventHost
import ai.m3ecanvas.core.Transition
import ai.m3ecanvas.core.play
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Placed
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.baseRadii
import ai.m3ecanvas.core.estimatedWidths
import ai.m3ecanvas.core.frameLengthOf
import ai.m3ecanvas.core.frameOfGroup
import ai.m3ecanvas.core.frameRadius
import ai.m3ecanvas.core.frameSizeOf
import ai.m3ecanvas.core.layoutOf
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.core.scaleR
import ai.m3ecanvas.core.sizeOf
import ai.m3ecanvas.core.spec
import ai.m3ecanvas.core.variantColors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws a design and lets it be used: taps follow the part's action, long lists scroll, back returns
 * to the screen that led here. It is plain Canvas work on purpose — a built app carries this view's
 * dex, so every dependency here is a size cost in every APK the builder makes.
 */
class DesignView(context: Context, private val doc: Doc) : View(context) {

    private val theme: Theme = doc.themeOrDefault
    private val palette: Palette = paletteOf(doc.paletteKey, doc.customPalette, theme)
    private val widths: Map<String, Int> = estimatedWidths(doc.groups, theme.emphasized)
    private val screens: List<Frame> = doc.frames.sortedWith(compareBy({ it.x }, { it.y }))
    private val scroller = OverScroller(context)

    init {
        isFocusable = true
        isFocusableInTouchMode = true
    }
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var index = 0
    private val backStack = ArrayDeque<Int>()
    private var scroll = 0f
    private var scale = 1f

    /* a press that lasts long enough is a long press, and the part under it decides what that means */
    private var downAt = 0L
    private var downId: String? = null

    /** pictures a design carries, decoded once per uri */
    private val bitmaps = HashMap<String, android.graphics.Bitmap?>()
    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var velocity: VelocityTracker? = null
    private var enteredAt = 0L

    /* what the person using the app has changed: typed text, toggled switches, picked tabs */
    private val edits = mutableMapOf<String, Item>()
    private var editingId: String? = null
    private var editBuffer: Editable? = null
    private var editingPlaceholder: String? = null
    private var pressedId: String? = null
    private val minTouch = 48f * resources.displayMetrics.density

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { isSubpixelText = true }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private fun current(): Frame = screens[index.coerceIn(0, screens.lastIndex)]

    /** the screen on show, for tests and for the host activity */
    val currentScreenId: String get() = current().id

    /** how many screens the design has */
    val screenCount: Int get() = screens.size

    private fun contentHeight(): Int = frameLengthOf(current())

    private val hidden = mutableSetOf<String>()

    private fun today(): String {
        val c = java.util.Calendar.getInstance()
        return "%04d-%02d-%02d".format(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH))
    }

    private fun nowTime(): String {
        val c = java.util.Calendar.getInstance()
        return "%02d:%02d".format(c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE))
    }

    private fun maxScroll(): Float = max(0f, contentHeight() * scale - height)

    fun back(): Boolean {
        val previous = backStack.removeLastOrNull() ?: return false
        index = previous.coerceIn(0, screens.lastIndex)
        hidden.clear()
        scroll = 0f
        enteredAt = System.currentTimeMillis()
        invalidate()
        return true
    }

    /**
     * What the design's events ask for, answered the way a real app answers: a link opens the
     * browser, a call opens the dialler, a message is a toast, a dialog is a real AlertDialog.
     */
    private val host = object : EventHost {
        override fun navigate(frameId: String, transition: Transition) = go(frameId)

        override fun back() {
            this@DesignView.back()
        }

        override fun openLink(url: String) {
            if (url.isBlank()) return
            start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        override fun showMessage(text: String) {
            if (text.isNotBlank()) Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }

        override fun showDialog(title: String, text: String) {
            val owner = context as? Activity ?: return
            android.app.AlertDialog.Builder(owner)
                .setTitle(title.ifBlank { null })
                .setMessage(text)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }

        override fun call(phone: String) {
            if (phone.isBlank()) return
            start(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.trim())))
        }

        override fun share(text: String) {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            start(Intent.createChooser(send, null))
        }

        override fun pickImage() {
            val owner = context as? Activity ?: return
            pendingPick = pressedId
            runCatching {
                owner.startActivityForResult(
                    Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "image/*"
                    },
                    PICK_IMAGE,
                )
            }.onFailure { pendingPick = null }
        }

        override fun send(text: String) {
            start(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply { putExtra(Intent.EXTRA_TEXT, text) })
        }

        private fun start(intent: Intent) {
            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    private fun play(action: Action) = action.play(host)

    /** the part waiting for a picture from the document picker */
    private var pendingPick: String? = null

    /** called by the activity when the picker comes back; the picture is kept, the part shows it */
    fun onImagePicked(uri: Uri?) {
        val target = pendingPick
        pendingPick = null
        if (uri == null || target == null) return
        val context = context
        val taken = runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        if (taken.isFailure) runCatching { context.contentResolver.openInputStream(uri)?.close() }
        val current = edits[target] ?: placedOf(target)?.item ?: return
        edits[target] = current.copy(src = uri.toString())
        bitmaps.clear()
        invalidate()
    }

    companion object {
        const val PICK_IMAGE = 4129
    }

    private fun go(frameId: String) {
        val target = screens.indexOfFirst { it.id == frameId }
        if (target < 0 || target == index) return
        backStack.addLast(index)
        index = target
        hidden.clear()
        scroll = 0f
        enteredAt = System.currentTimeMillis()
        scroller.forceFinished(true)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        scale = if (w > 0) w.toFloat() / frameSizeOf(current()).first else 1f
        scroll = scroll.coerceIn(0f, maxScroll())
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(argb(palette.surface))
        val frame = current()
        val radius = frameRadius(frame).toFloat()
        val rect = RectF(0f, -scroll, width.toFloat(), contentHeight() * scale - scroll)
        fill.style = Paint.Style.FILL
        fill.color = argb(palette.byToken(frame.bg ?: "surface"))
        canvas.drawRoundRect(rect, radius * scale, radius * scale, fill)

        canvas.save()
        canvas.translate(0f, -scroll)
        canvas.scale(scale, scale)
        canvas.translate(-frame.x.toFloat(), -frame.y.toFloat())

        doc.groups.forEach { group ->
            if (frameOfGroup(group, screens, widths)?.id != frame.id) return@forEach
            layoutOf(group, widths).forEach { placed ->
                if (placed.item.id in hidden) return@forEach
                val shown = edits[placed.item.id]
                drawPart(canvas, if (shown == null) placed else placed.copy(item = shown))
            }
        }

        /* the part under the finger answers at once, even when it leads nowhere */
        val held = pressedId?.let { id -> placedOf(id) }
        if (held != null) {
            fill.style = Paint.Style.FILL
            fill.color = argb(palette.primary)
            fill.alpha = 40
            canvas.drawRoundRect(
                RectF(held.x.toFloat(), held.y.toFloat(), (held.x + held.w).toFloat(), (held.y + held.h).toFloat()),
                16f, 16f, fill,
            )
            fill.alpha = 255
        }

        /* the entering screen fades and lifts, the way the preview does it */
        val age = (System.currentTimeMillis() - enteredAt).coerceIn(0L, 220L) / 220f
        if (age < 1f) {
            fill.color = argb(palette.surface)
            fill.alpha = ((1f - age) * 255).toInt()
            canvas.drawRect(rect.left, rect.top, rect.right, rect.bottom, fill)
            fill.alpha = 255
        }
        canvas.restore()
    }

    /* ---------- parts ---------- */
    /** the picture behind a part: a file, a content uri, or an asset the builder packed */
    private fun bitmapOf(src: String?): android.graphics.Bitmap? {
        if (src.isNullOrBlank()) return null
        bitmaps[src]?.let { return it }
        if (bitmaps.containsKey(src)) return null
        val decoded = runCatching {
            val stream = when {
                src.startsWith("asset:") -> context.assets.open(src.removePrefix("asset:"))
                src.startsWith("content:") || src.startsWith("file:") -> context.contentResolver.openInputStream(Uri.parse(src))
                else -> java.io.File(src).takeIf { it.exists() }?.inputStream()
            }
            stream?.use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull()
        bitmaps[src] = decoded
        return decoded
    }

    private fun drawPart(canvas: Canvas, p: Placed) {
        val it = p.item
        val radii = baseRadii(it, theme)
        val r = RectF(p.x.toFloat(), p.y.toFloat(), (p.x + p.w).toFloat(), (p.y + p.h).toFloat())
        val paint = variantColors(it.variant, palette)
        val bg = it.fill ?: paint.container
        val fg = it.textColor ?: paint.content
        val corner = floatArrayOf(
            scaleR(radii.tl, theme.shape).toFloat(), scaleR(radii.tl, theme.shape).toFloat(),
            scaleR(radii.tr, theme.shape).toFloat(), scaleR(radii.tr, theme.shape).toFloat(),
            scaleR(radii.br, theme.shape).toFloat(), scaleR(radii.br, theme.shape).toFloat(),
            scaleR(radii.bl, theme.shape).toFloat(), scaleR(radii.bl, theme.shape).toFloat(),
        )

        val picture = if (it.kind == Kind.Image) bitmapOf(it.src) else null
        if (picture != null) {
            val path = android.graphics.Path().apply { addRoundRect(r, corner, android.graphics.Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawBitmap(picture, null, r, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            return
        }

        when (it.kind) {
            Kind.Text -> {
                text.color = argb(fg)
                text.textSize = (it.size ?: 16).toFloat()
                text.isFakeBoldText = it.bold
                text.textAlign = if (it.textAlign == "center") Paint.Align.CENTER else Paint.Align.LEFT
                val x = if (it.textAlign == "center") r.centerX() else r.left
                drawTextBlock(canvas, it.label, x, r.centerY(), r.width(), fg, it.size ?: 16, it.bold)
            }
            Kind.Divider -> {
                line.color = argb(palette.outlineVariant)
                canvas.drawLine(r.left, r.centerY(), r.right, r.centerY(), line)
            }
            Kind.LinearProgress, Kind.CircularProgress -> drawProgress(canvas, r, it)
            Kind.SignIn -> {
                /* the same block the designer draws: a heading, its line, and two capsules */
                textOn(canvas, it.label, r.left + 16f, r.top + 26f, 18, fg, true)
                if (!it.supporting.isNullOrBlank()) {
                    textOn(canvas, it.supporting, r.left + 16f, r.top + 50f, 13, palette.onSurfaceVariant, false)
                }
                val gap = 10f
                val buttonW = (r.width() - 32f - gap) / 2f
                val top = r.top + 74f
                val height = 40f
                val first = android.graphics.RectF(r.left + 16f, top, r.left + 16f + buttonW, top + height)
                val second = android.graphics.RectF(first.right + gap, top, first.right + gap + buttonW, top + height)
                box(canvas, first, FloatArray(4) { height / 2f }, palette.primary, null)
                textOn(canvas, "Google", first.left + 16f, first.centerY(), 14, palette.onPrimary, true)
                box(canvas, second, FloatArray(4) { height / 2f }, palette.primaryContainer, null)
                textOn(canvas, "Email", second.left + 16f, second.centerY(), 14, palette.onPrimaryContainer, true)
            }
            Kind.Chip -> {
                /* a chosen filter chip is filled and carries a tick, exactly as the preview draws it */
                val container = if (it.checked) it.fill ?: palette.secondaryContainer else bg
                val content = if (it.checked) it.textColor ?: palette.onSecondaryContainer else fg
                box(canvas, r, corner, container, if (it.variant == ai.m3ecanvas.core.Variant.Outlined) palette.outline else null)
                if (it.checked) {
                    drawGlyph(canvas, "check", r.left + 22f, r.centerY(), 18f, content)
                    textOn(canvas, it.label, r.left + 38f, r.centerY(), 15, content, false)
                } else {
                    if (it.icon != null) {
                        drawGlyph(canvas, it.icon, r.left + 22f, r.centerY(), 18f, content)
                        textOn(canvas, it.label, r.left + 38f, r.centerY(), 15, content, false)
                    } else {
                        textOn(canvas, it.label, r.left + 16f, r.centerY(), 15, content, false)
                    }
                }
            }
            Kind.Switch -> drawSwitch(canvas, r, it)
            Kind.Checkbox, Kind.Radio -> drawCheck(canvas, r, it)
            Kind.Slider -> drawSlider(canvas, r, it)
            Kind.BottomNav -> drawNavBar(canvas, r, it)
            Kind.NavRail -> drawRail(canvas, r, it)
            Kind.Tabs -> drawTabs(canvas, r, it)
            Kind.TopAppBar -> {
                box(canvas, r, corner, bg, if (it.variant == ai.m3ecanvas.core.Variant.Outlined) palette.outline else null)
                textOn(canvas, it.label, r.left + 16f, r.centerY(), it.size2?.let { 20 } ?: 22, fg, bold = true)
                drawGlyph(canvas, it.icon2 ?: "more_vert", r.right - 28f, r.centerY(), 24f, fg)
                if (it.icon != null) drawGlyph(canvas, it.icon, r.left + 28f, r.centerY(), 24f, fg)
                if (it.icon != null) textOn(canvas, it.label, r.left + 52f, r.centerY(), 22, fg, bold = true)
            }
            Kind.Toolbar -> {
                box(canvas, r, corner, bg, null)
                val icons = it.tabs.map { t -> t.icon }
                val step = r.width() / max(1, icons.size + 1)
                icons.forEachIndexed { i, icon -> drawGlyph(canvas, icon, r.left + step * (i + 1), r.centerY(), 22f, fg) }
            }
            Kind.SearchBar -> {
                box(canvas, r, corner, it.fill ?: palette.surfaceContainerHigh, null)
                drawGlyph(canvas, "search", r.left + 24f, r.centerY(), 22f, palette.onSurfaceVariant)
                textOn(canvas, it.label, r.left + 48f, r.centerY(), 16, palette.onSurfaceVariant, false)
                if (it.icon2 != null) drawGlyph(canvas, it.icon2, r.right - 28f, r.centerY(), 22f, palette.onSurfaceVariant)
            }
            Kind.ListItem -> {
                if (it.fill != null) box(canvas, r, corner, it.fill, null)
                var x = r.left + 8f
                if (it.icon != null) {
                    fill.color = argb(palette.secondaryContainer)
                    canvas.drawCircle(x + 20f, r.centerY(), 20f, fill)
                    drawGlyph(canvas, it.icon, x + 20f, r.centerY(), 20f, palette.onSecondaryContainer)
                    x += 52f
                }
                textOn(canvas, it.label, x, if (it.supporting.isNullOrEmpty()) r.centerY() else r.centerY() - 9f, 16, palette.onSurface, false)
                if (!it.supporting.isNullOrEmpty()) {
                    textOn(canvas, it.supporting!!, x, r.centerY() + 11f, 13, palette.onSurfaceVariant, false)
                }
                if (it.icon2 != null) drawGlyph(canvas, it.icon2, r.right - 24f, r.centerY(), 22f, palette.onSurfaceVariant)
            }
            Kind.BottomSheet -> {
                box(canvas, r, corner, it.fill ?: palette.surfaceContainerLow, null)
                fill.color = argb(palette.outlineVariant)
                canvas.drawRoundRect(RectF(r.centerX() - 16f, r.top + 8f, r.centerX() + 16f, r.top + 12f), 2f, 2f, fill)
                textOn(canvas, it.label, r.left + 20f, r.top + 40f, 18, palette.onSurface, true)
            }
            Kind.Image, Kind.Map, Kind.Camera -> {
                box(canvas, r, corner, it.fill ?: palette.surfaceContainerHighest, null)
                drawGlyph(canvas, it.icon ?: "image", r.centerX(), r.centerY(), 36f, palette.onSurfaceVariant)
            }
            Kind.Card, Kind.Box, Kind.Dialog, Kind.DatePicker, Kind.TimePicker, Kind.Snackbar -> {
                box(canvas, r, corner, bg, if (it.variant == ai.m3ecanvas.core.Variant.Outlined) palette.outline else null)
                if (it.kind == Kind.Card && it.imagePos != null) {
                    fill.color = argb(palette.secondaryContainer)
                    val h = min(r.height() * 0.55f, 140f)
                    canvas.drawRoundRect(RectF(r.left, r.top, r.right, r.top + h), corner[0], corner[1], fill)
                    drawGlyph(canvas, "image", r.centerX(), r.top + h / 2, 32f, palette.onSecondaryContainer)
                }
                val title = it.label
                if (title.isNotEmpty()) {
                    val top = if (it.kind == Kind.Card && it.imagePos != null) r.top + min(r.height() * 0.55f, 140f) + 18f else r.centerY() - if (it.supporting.isNullOrEmpty()) 0f else 10f
                    textOn(canvas, title, r.left + 16f, top, 16, fg, true)
                    if (!it.supporting.isNullOrEmpty()) textOn(canvas, it.supporting!!, r.left + 16f, top + 20f, 13, palette.onSurfaceVariant, false)
                }
                if (it.kind == Kind.Snackbar) {
                    textOn(canvas, "OK", r.right - 24f, r.centerY(), 14, palette.inversePrimary, true)
                }
            }
            Kind.Select -> {
                box(canvas, r, corner, it.fill ?: palette.surfaceContainerHigh, palette.outline)
                textOn(canvas, it.label, r.left + 16f, r.centerY(), 16, fg, false)
                drawGlyph(canvas, "expand_more", r.right - 24f, r.centerY(), 22f, palette.onSurfaceVariant)
            }
            Kind.TextField -> {
                box(canvas, r, corner, if (it.variant == ai.m3ecanvas.core.Variant.Filled) palette.surfaceContainerHighest else "transparent", palette.outline)
                textOn(canvas, it.label, r.left + 16f, r.centerY(), 16, palette.onSurfaceVariant, false)
            }
            Kind.Carousel -> {
                val count = (it.count ?: 4).coerceIn(2, 8)
                val gap = 12f
                val w = (r.width() - gap * (count - 1)) / count
                repeat(count) { i ->
                    val left = r.left + i * (w + gap)
                    box(canvas, RectF(left, r.top, left + w, r.bottom), corner, palette.surfaceContainerHigh, null)
                }
            }
            Kind.FabMenu -> {
                val main = RectF(r.right - r.height(), r.bottom - r.height(), r.right, r.bottom)
                box(canvas, main, floatArrayOf(r.height() / 2, r.height() / 2, r.height() / 2, r.height() / 2, r.height() / 2, r.height() / 2, r.height() / 2, r.height() / 2), palette.primaryContainer, null)
                drawGlyph(canvas, "add", main.centerX(), main.centerY(), 24f, palette.onPrimaryContainer)
            }
            Kind.ExtendedFab -> {
                box(canvas, r, corner, bg, null)
                drawGlyph(canvas, it.icon ?: "add", r.left + 28f, r.centerY(), 22f, fg)
                textOn(canvas, it.label, r.left + 52f, r.centerY(), 16, fg, true)
            }
            Kind.Fab, Kind.IconButton -> {
                box(canvas, r, corner, bg, if (it.variant == ai.m3ecanvas.core.Variant.Outlined) palette.outline else null)
                drawGlyph(canvas, it.icon ?: "add", r.centerX(), r.centerY(), min(r.width(), r.height()) * 0.45f, fg)
            }
            Kind.SplitButton -> {
                box(canvas, r, corner, bg, null)
                textOn(canvas, it.label, r.left + 20f, r.centerY(), 15, fg, true)
                drawGlyph(canvas, "expand_more", r.right - 24f, r.centerY(), 22f, fg)
            }
            else -> {
                box(canvas, r, corner, bg, if (it.variant == ai.m3ecanvas.core.Variant.Outlined) palette.outline else null)
                if (it.icon != null && it.label.isNotEmpty()) {
                    drawGlyph(canvas, it.icon, r.left + 28f, r.centerY(), 22f, fg)
                    textOn(canvas, it.label, r.left + 52f, r.centerY(), it.size2?.toFloat() ?: 16f, fg, true)
                } else if (it.icon != null) {
                    drawGlyph(canvas, it.icon, r.centerX(), r.centerY(), min(r.width(), r.height()) * 0.45f, fg)
                } else if (it.label.isNotEmpty()) {
                    val size = it.size2?.toFloat() ?: 15f
                    if (it.kind == Kind.Button) textCentered(canvas, it.label, r, size, fg, true)
                    else textOn(canvas, it.label, r.left + 20f, r.centerY(), size, fg, true)
                }
            }
        }
    }

    private fun box(canvas: Canvas, r: RectF, corner: FloatArray, bg: String, stroke: String?) {
        val color = argb(bg)
        if (Color.alpha(color) > 0) {
            fill.color = color
            fill.style = Paint.Style.FILL
            canvas.drawRoundRect(r, corner[0], corner[0], fill)
        }
        if (stroke != null) {
            line.color = argb(stroke)
            canvas.drawRoundRect(r, corner[0], corner[0], line)
        }
    }

    private fun textOn(canvas: Canvas, label: String, x: Float, cy: Float, size: Number, color: String, bold: Boolean) {
        if (label.isEmpty()) return
        text.color = argb(color)
        text.textSize = size.toFloat()
        text.isFakeBoldText = bold
        text.textAlign = Paint.Align.LEFT
        val fm = text.fontMetrics
        canvas.drawText(label, x, cy - (fm.ascent + fm.descent) / 2, text)
    }

    private fun textCentered(canvas: Canvas, label: String, r: RectF, size: Number, color: String, bold: Boolean) {
        text.color = argb(color)
        text.textSize = size.toFloat()
        text.isFakeBoldText = bold
        text.textAlign = Paint.Align.CENTER
        val fm = text.fontMetrics
        canvas.drawText(label, r.centerX(), r.centerY() - (fm.ascent + fm.descent) / 2, text)
        text.textAlign = Paint.Align.LEFT
    }

    /** long labels wrap instead of running past the screen edge */
    private fun drawTextBlock(canvas: Canvas, label: String, x: Float, cy: Float, width: Float, color: String, size: Int, bold: Boolean) {
        if (label.isEmpty()) return
        text.color = argb(color)
        text.textSize = size.toFloat()
        text.isFakeBoldText = bold
        val lines = wrap(label, width)
        val lh = size.toFloat() * 1.35f
        val start = cy - (lines.size - 1) * lh / 2
        lines.forEachIndexed { i, l -> textOn(canvas, l, x, start + i * lh, size.toFloat(), color, bold) }
    }

    private fun wrap(label: String, width: Float): List<String> {
        val words = label.split(" ")
        val out = mutableListOf<String>()
        var lineText = ""
        for (w in words) {
            val candidate = if (lineText.isEmpty()) w else "$lineText $w"
            if (text.measureText(candidate) <= width || lineText.isEmpty()) lineText = candidate
            else { out += lineText; lineText = w }
        }
        if (lineText.isNotEmpty()) out += lineText
        return out
    }

    private fun drawProgress(canvas: Canvas, r: RectF, it: Item) {
        val value = (it.value ?: 40).coerceIn(0, 100) / 100f
        if (it.kind == Kind.LinearProgress) {
            val h = 6f
            fill.color = argb(palette.secondaryContainer)
            canvas.drawRoundRect(RectF(r.left, r.centerY() - h / 2, r.right, r.centerY() + h / 2), h, h, fill)
            fill.color = argb(palette.primary)
            canvas.drawRoundRect(RectF(r.left, r.centerY() - h / 2, r.left + r.width() * value, r.centerY() + h / 2), h, h, fill)
        } else {
            val d = min(r.width(), r.height())
            line.color = argb(palette.secondaryContainer)
            line.strokeWidth = 8f
            canvas.drawArc(RectF(r.centerX() - d / 2, r.centerY() - d / 2, r.centerX() + d / 2, r.centerY() + d / 2), -90f, 360f, false, line)
            line.color = argb(palette.primary)
            canvas.drawArc(RectF(r.centerX() - d / 2, r.centerY() - d / 2, r.centerX() + d / 2, r.centerY() + d / 2), -90f, 360f * value, false, line)
            line.strokeWidth = 1.5f
        }
    }

    private fun drawSwitch(canvas: Canvas, r: RectF, it: Item) {
        val on = it.checked
        val trackH = min(r.height(), 32f)
        val track = RectF(r.right - 52f, r.centerY() - trackH / 2, r.right, r.centerY() + trackH / 2)
        fill.color = argb(if (on) palette.primary else palette.surfaceContainerHighest)
        canvas.drawRoundRect(track, trackH / 2, trackH / 2, fill)
        fill.color = argb(if (on) palette.onPrimary else palette.outline)
        val knob = if (on) track.right - trackH / 2 else track.left + trackH / 2
        canvas.drawCircle(knob, track.centerY(), trackH / 2 - 6f, fill)
        textOn(canvas, it.label, r.left, r.centerY(), 16, palette.onSurface, false)
    }

    private fun drawCheck(canvas: Canvas, r: RectF, it: Item) {
        val d = min(r.height(), 24f)
        val cx = r.left + d / 2
        val cy = r.centerY()
        if (it.kind == Kind.Radio) {
            line.color = argb(if (it.checked) palette.primary else palette.outline)
            canvas.drawCircle(cx, cy, d / 2, line)
            if (it.checked) { fill.color = argb(palette.primary); canvas.drawCircle(cx, cy, d / 4, fill) }
        } else {
            fill.color = argb(if (it.checked) palette.primary else "transparent")
            canvas.drawRoundRect(RectF(cx - d / 2, cy - d / 2, cx + d / 2, cy + d / 2), 4f, 4f, fill)
            line.color = argb(if (it.checked) palette.primary else palette.outline)
            canvas.drawRoundRect(RectF(cx - d / 2, cy - d / 2, cx + d / 2, cy + d / 2), 4f, 4f, line)
            if (it.checked) drawGlyph(canvas, "check", cx, cy, d * 0.7f, palette.onPrimary)
        }
        textOn(canvas, it.label, cx + d, cy, 16, palette.onSurface, false)
    }

    private fun drawSlider(canvas: Canvas, r: RectF, it: Item) {
        val value = (it.value ?: 40).coerceIn(0, 100) / 100f
        fill.color = argb(palette.secondaryContainer)
        canvas.drawRoundRect(RectF(r.left, r.centerY() - 2f, r.right, r.centerY() + 2f), 2f, 2f, fill)
        fill.color = argb(palette.primary)
        canvas.drawRoundRect(RectF(r.left, r.centerY() - 2f, r.left + r.width() * value, r.centerY() + 2f), 2f, 2f, fill)
        canvas.drawCircle(r.left + r.width() * value, r.centerY(), 8f, fill)
    }

    private fun drawNavBar(canvas: Canvas, r: RectF, it: Item) {
        box(canvas, r, floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), it.fill ?: palette.surfaceContainer, null)
        val tabs = it.tabs.ifEmpty { listOf(ai.m3ecanvas.core.NavTab("home", "Home")) }
        val step = r.width() / tabs.size
        tabs.forEachIndexed { i, tab ->
            val cx = r.left + step * i + step / 2
            val on = (it.selected ?: 0) == i
            val tint = if (on) palette.primary else palette.onSurfaceVariant
            if (on) {
                fill.color = argb(palette.secondaryContainer)
                canvas.drawRoundRect(RectF(cx - 26f, r.top + 8f, cx + 26f, r.top + 40f), 16f, 16f, fill)
            }
            drawGlyph(canvas, tab.icon.ifEmpty { "home" }, cx, r.top + 24f, 22f, tint)
            textOn(canvas, tab.label, cx - text.measureText(tab.label) / 2, r.top + 54f, 12, tint, false)
        }
    }

    private fun drawRail(canvas: Canvas, r: RectF, it: Item) {
        box(canvas, r, floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), it.fill ?: palette.surfaceContainer, null)
        val tabs = it.tabs.ifEmpty { listOf(ai.m3ecanvas.core.NavTab("home", "Home")) }
        val step = r.height() / tabs.size
        tabs.forEachIndexed { i, tab ->
            val cy = r.top + step * i + step / 2
            val on = (it.selected ?: 0) == i
            val tint = if (on) palette.primary else palette.onSurfaceVariant
            drawGlyph(canvas, tab.icon.ifEmpty { "home" }, r.centerX(), cy, 22f, tint)
        }
    }

    private fun drawTabs(canvas: Canvas, r: RectF, it: Item) {
        val tabs = it.tabs.ifEmpty { listOf(ai.m3ecanvas.core.NavTab("", "Tab")) }
        val step = r.width() / tabs.size
        tabs.forEachIndexed { i, tab ->
            val cx = r.left + step * i + step / 2
            val on = (it.selected ?: 0) == i
            textOn(canvas, tab.label, cx - text.measureText(tab.label) / 2, r.centerY(), 14, if (on) palette.primary else palette.onSurfaceVariant, on)
            if (on) {
                fill.color = argb(palette.primary)
                canvas.drawRoundRect(RectF(cx - 20f, r.bottom - 4f, cx + 20f, r.bottom), 2f, 2f, fill)
            }
        }
    }

    /* ---------- icons ---------- */
    private fun drawGlyph(canvas: Canvas, name: String, cx: Float, cy: Float, size: Number, color: String) {
        val c = argb(color)
        glyph.color = c
        glyph.strokeWidth = max(1.6f, size.toFloat() / 12f)
        fill.color = c
        val h = size.toFloat() / 2
        when (name) {
            "add" -> { canvas.drawLine(cx - h * 0.7f, cy, cx + h * 0.7f, cy, glyph); canvas.drawLine(cx, cy - h * 0.7f, cx, cy + h * 0.7f, glyph) }
            "close" -> { canvas.drawLine(cx - h * 0.6f, cy - h * 0.6f, cx + h * 0.6f, cy + h * 0.6f, glyph); canvas.drawLine(cx + h * 0.6f, cy - h * 0.6f, cx - h * 0.6f, cy + h * 0.6f, glyph) }
            "menu" -> repeat(3) { i -> val y = cy - h * 0.5f + i * h * 0.5f; canvas.drawLine(cx - h * 0.7f, y, cx + h * 0.7f, y, glyph) }
            "search" -> { canvas.drawCircle(cx - h * 0.15f, cy - h * 0.15f, h * 0.55f, glyph); canvas.drawLine(cx + h * 0.25f, cy + h * 0.25f, cx + h * 0.7f, cy + h * 0.7f, glyph) }
            "arrow_back" -> { canvas.drawLine(cx - h * 0.6f, cy, cx + h * 0.6f, cy, glyph); canvas.drawLine(cx - h * 0.6f, cy, cx - h * 0.2f, cy - h * 0.4f, glyph); canvas.drawLine(cx - h * 0.6f, cy, cx - h * 0.2f, cy + h * 0.4f, glyph) }
            "more_vert" -> repeat(3) { i -> canvas.drawCircle(cx, cy - h * 0.5f + i * h * 0.5f, size.toFloat() / 14f, fill) }
            "home" -> { val p = Path(); p.moveTo(cx - h * 0.7f, cy); p.lineTo(cx, cy - h * 0.6f); p.lineTo(cx + h * 0.7f, cy); p.lineTo(cx + h * 0.7f, cy + h * 0.6f); p.lineTo(cx - h * 0.7f, cy + h * 0.6f); p.close(); canvas.drawPath(p, glyph) }
            "favorite" -> { val p = Path(); p.moveTo(cx, cy + h * 0.6f); p.cubicTo(cx - h * 1.2f, cy - h * 0.2f, cx - h * 0.4f, cy - h, cx, cy - h * 0.35f); p.cubicTo(cx + h * 0.4f, cy - h, cx + h * 1.2f, cy - h * 0.2f, cx, cy + h * 0.6f); canvas.drawPath(p, glyph) }
            "settings" -> { canvas.drawCircle(cx, cy, h * 0.45f, glyph); canvas.drawCircle(cx, cy, h * 0.15f, fill); repeat(8) { i -> val a = Math.toRadians(i * 45.0); canvas.drawLine(cx + (h * 0.55f) * kotlin.math.cos(a).toFloat(), cy + (h * 0.55f) * kotlin.math.sin(a).toFloat(), cx + h * 0.8f * kotlin.math.cos(a).toFloat(), cy + h * 0.8f * kotlin.math.sin(a).toFloat(), glyph) } }
            "person" -> { canvas.drawCircle(cx, cy - h * 0.35f, h * 0.35f, glyph); canvas.drawArc(RectF(cx - h * 0.6f, cy + h * 0.05f, cx + h * 0.6f, cy + h * 0.95f), 200f, 140f, false, glyph) }
            "play_arrow" -> { val p = Path(); p.moveTo(cx - h * 0.45f, cy - h * 0.6f); p.lineTo(cx + h * 0.6f, cy); p.lineTo(cx - h * 0.45f, cy + h * 0.6f); p.close(); canvas.drawPath(p, fill) }
            "pause" -> { canvas.drawRect(cx - h * 0.45f, cy - h * 0.55f, cx - h * 0.15f, cy + h * 0.55f, fill); canvas.drawRect(cx + h * 0.15f, cy - h * 0.55f, cx + h * 0.45f, cy + h * 0.55f, fill) }
            "refresh" -> { canvas.drawArc(RectF(cx - h * 0.6f, cy - h * 0.6f, cx + h * 0.6f, cy + h * 0.6f), -60f, 300f, false, glyph); canvas.drawLine(cx + h * 0.1f, cy - h * 0.75f, cx + h * 0.55f, cy - h * 0.5f, glyph) }
            "check" -> { val p = Path(); p.moveTo(cx - h * 0.5f, cy); p.lineTo(cx - h * 0.1f, cy + h * 0.4f); p.lineTo(cx + h * 0.55f, cy - h * 0.4f); canvas.drawPath(p, glyph) }
            "check_circle" -> { canvas.drawCircle(cx, cy, h * 0.7f, glyph); val p = Path(); p.moveTo(cx - h * 0.3f, cy); p.lineTo(cx - h * 0.05f, cy + h * 0.25f); p.lineTo(cx + h * 0.35f, cy - h * 0.25f); canvas.drawPath(p, glyph) }
            "mic" -> { canvas.drawRoundRect(RectF(cx - h * 0.25f, cy - h * 0.7f, cx + h * 0.25f, cy + h * 0.15f), h * 0.25f, h * 0.25f, glyph); canvas.drawArc(RectF(cx - h * 0.5f, cy - h * 0.35f, cx + h * 0.5f, cy + h * 0.5f), 0f, 180f, false, glyph); canvas.drawLine(cx, cy + h * 0.5f, cx, cy + h * 0.8f, glyph) }
            "star" -> { val p = Path(); for (i in 0 until 10) { val a = Math.toRadians(-90.0 + i * 36.0); val rad = if (i % 2 == 0) h * 0.75f else h * 0.32f; val x = cx + rad * kotlin.math.cos(a).toFloat(); val y = cy + rad * kotlin.math.sin(a).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); canvas.drawPath(p, fill) }
            "expand_more" -> { canvas.drawLine(cx - h * 0.45f, cy - h * 0.2f, cx, cy + h * 0.25f, glyph); canvas.drawLine(cx, cy + h * 0.25f, cx + h * 0.45f, cy - h * 0.2f, glyph) }
            "arrow_forward" -> { canvas.drawLine(cx - h * 0.6f, cy, cx + h * 0.6f, cy, glyph); canvas.drawLine(cx + h * 0.6f, cy, cx + h * 0.2f, cy - h * 0.4f, glyph); canvas.drawLine(cx + h * 0.6f, cy, cx + h * 0.2f, cy + h * 0.4f, glyph) }
            else -> canvas.drawCircle(cx, cy, h * 0.55f, glyph)
        }
    }

    /* ---------- touch ---------- */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x; downY = event.y
                downAt = event.eventTime
                downId = hitAt(event.x, event.y)?.item?.id
                dragging = false
                pressedId = hitAt(event.x, event.y)?.item?.id
                invalidate()
                scroller.forceFinished(true)
                velocity = VelocityTracker.obtain().apply { addMovement(event) }
            }
            MotionEvent.ACTION_MOVE -> {
                velocity?.addMovement(event)
                val dy = downY - event.y
                if (!dragging && abs(dy) > touchSlop) dragging = true
                if (dragging) {
                    scroll = (scroll + dy).coerceIn(0f, maxScroll())
                    downY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                pressedId = null
                velocity?.let {
                    it.addMovement(event)
                    if (dragging) {
                        it.computeCurrentVelocity(1000)
                        scroller.fling(0, scroll.toInt(), 0, -it.yVelocity.toInt(), 0, 0, 0, maxScroll().toInt())
                        invalidate()
                    } else if (abs(event.x - downX) < touchSlop && abs(event.y - downY) < touchSlop) {
                        val held = event.eventTime - downAt >= android.view.ViewConfiguration.getLongPressTimeout()
                        val part = downId?.let { id -> edits[id] ?: placedOf(id)?.item }
                        val long = part?.longAction
                        if (held && long != null) play(long) else tap(event.x, event.y)
                    }
                    it.recycle()
                }
                velocity = null
                dragging = false
            }
            MotionEvent.ACTION_CANCEL -> { velocity?.recycle(); velocity = null; dragging = false; pressedId = null; invalidate() }
        }
        return true
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            scroll = scroller.currY.toFloat().coerceIn(0f, maxScroll())
            invalidate()
        }
    }

    private fun placedOf(id: String): Placed? {
        val frame = current()
        doc.groups.forEach { group ->
            if (frameOfGroup(group, screens, widths)?.id != frame.id) return@forEach
            layoutOf(group, widths).forEach { if (it.item.id == id) return it }
        }
        return null
    }

    /** the part under a finger, with the 48dp target a finger actually needs */
    private fun hitAt(px: Float, py: Float): Placed? {
        val frame = current()
        val x = px / scale + frame.x
        val y = (py + scroll) / scale + frame.y
        var best: Placed? = null
        doc.groups.asReversed().forEach { group ->
            if (frameOfGroup(group, screens, widths)?.id != frame.id) return@forEach
            layoutOf(group, widths).asReversed().forEach { p ->
                if (p.item.id in hidden) return@forEach
                val slop = max(0f, (minTouch / scale - min(p.w, p.h)) / 2f)
                if (x >= p.x - slop && x <= p.x + p.w + slop && y >= p.y - slop && y <= p.y + p.h + slop && best == null) best = p
            }
        }
        return best
    }

    private fun tap(px: Float, py: Float) {
        val placed = hitAt(px, py) ?: run { finishEditing(); return }
        if (editingId != null && editingId != placed.item.id) finishEditing()
        val part = edits[placed.item.id] ?: placed.item
        val frame = current()
        val x = px / scale + frame.x
        val y = (py + scroll) / scale + frame.y

        /* a tab bar knows which of its tabs was pressed, and remembers it */
        if (part.kind == Kind.BottomNav || part.kind == Kind.Tabs || part.kind == Kind.NavRail) {
            val count = part.tabs.size.coerceAtLeast(1)
            val fraction = if (part.kind == Kind.NavRail) (y - placed.y) / placed.h else (x - placed.x) / placed.w
            val i = (fraction * count).toInt().coerceIn(0, count - 1)
            edits[part.id] = part.copy(selected = i)
            invalidate()
            part.actions["tab:$i"]?.let { play(it); return }
        }

        when (part.kind) {
            Kind.SearchBar, Kind.TextField -> { beginEditing(part); return }
            Kind.Chip, Kind.Switch, Kind.Checkbox, Kind.Radio -> {
                edits[part.id] = part.copy(checked = !part.checked)
                invalidate()
            }
            Kind.Slider -> {
                edits[part.id] = part.copy(value = (((x - placed.x) / placed.w).coerceIn(0f, 1f) * 100).roundToInt())
                invalidate()
            }
            Kind.Dialog, Kind.BottomSheet, Kind.Snackbar -> {
                /* an overlay leaves the way it would in a real app: one tap and it is gone */
                hidden.add(part.id)
                invalidate()
            }
            Kind.Select -> {
                val options = part.tabs.map { it.label }.ifEmpty { listOfNotNull(part.supporting) }
                if (options.isNotEmpty()) {
                    val next = ((part.selected ?: 0) + 1) % options.size
                    edits[part.id] = part.copy(selected = next, label = options[next])
                    invalidate()
                }
            }
            Kind.DatePicker -> {
                edits[part.id] = part.copy(label = today())
                invalidate()
            }
            Kind.TimePicker -> {
                edits[part.id] = part.copy(label = nowTime())
                invalidate()
            }
            Kind.TopAppBar -> {
                val local = (x - placed.x) / placed.w
                val picked = if (local < 0.3f) part.actions["icon"] ?: part.action else part.actions["icon2"]
                picked?.let { play(it); return }
            }
            else -> Unit
        }
        part.action?.let { play(it) }
    }

    /* ---------- typing ---------- */

    /** the text a part shows now: what was typed, or what the design says */
    internal fun textOf(id: String): String = edits[id]?.label ?: placedOf(id)?.item?.label.orEmpty()

    /** the effective state of a part after the person using the app has touched it */
    internal fun stateOf(id: String): Item = edits[id] ?: placedOf(id)?.item ?: error("the design has no part called $id")

    private fun beginEditing(part: Item) {
        finishEditing()
        editingId = part.id
        editingPlaceholder = part.label
        editBuffer = Editable.Factory.getInstance().newEditable("")
        edits[part.id] = part.copy(label = "")
        requestFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.restartInput(this)
        imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
        invalidate()
    }

    private fun finishEditing() {
        val id = editingId ?: return
        val typed = editBuffer?.toString().orEmpty()
        if (typed.isEmpty()) {
            val placed = placedOf(id)
            if (placed != null) edits[id] = placed.item.copy(label = editingPlaceholder.orEmpty())
            else edits.remove(id)
        }
        editingId = null
        editBuffer = null
        editingPlaceholder = null
        invalidate()
    }

    private fun typed(text: CharSequence) {
        val id = editingId ?: return
        val buffer = editBuffer ?: return
        buffer.append(text)
        val base = edits[id] ?: placedOf(id)?.item ?: return
        edits[id] = base.copy(label = buffer.toString())
        invalidate()
    }

    private fun backspace(count: Int) {
        val buffer = editBuffer ?: return
        val id = editingId ?: return
        repeat(count) { if (buffer.isNotEmpty()) buffer.delete(buffer.length - 1, buffer.length) }
        val base = edits[id] ?: placedOf(id)?.item ?: return
        edits[id] = base.copy(label = buffer.toString())
        invalidate()
    }

    override fun onCheckIsTextEditor(): Boolean = editingId != null

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val id = editingId ?: return null
        outAttrs.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        outAttrs.imeOptions = EditorInfo.IME_ACTION_DONE
        outAttrs.initialSelStart = editBuffer?.length ?: 0
        outAttrs.initialSelEnd = editBuffer?.length ?: 0
        outAttrs.hintText = editingPlaceholder
        return object : BaseInputConnection(this@DesignView, true) {
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                typed(text?.toString().orEmpty())
                return true
            }
            override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean = true
            override fun finishComposingText(): Boolean = true
            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                backspace(beforeLength)
                return true
            }
            override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence =
                editBuffer?.toString().orEmpty().takeLast(n)
            override fun getTextAfterCursor(n: Int, flags: Int): CharSequence = ""
            override fun getEditable(): Editable? = editBuffer
            override fun sendKeyEvent(event: KeyEvent): Boolean {
                if (event.action != KeyEvent.ACTION_DOWN) return true
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DEL -> backspace(1)
                    KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        finishEditing()
                        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                            .hideSoftInputFromWindow(windowToken, 0)
                    }
                    else -> return false
                }
                return true
            }
        }.also { if (editingId != id) Unit }
    }

    private fun argb(hex: String): Int = runCatching {
        if (hex == "transparent") Color.TRANSPARENT else Color.parseColor(hex)
    }.getOrDefault(Color.TRANSPARENT)
}
