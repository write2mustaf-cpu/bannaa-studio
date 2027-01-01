package ai.m3ecanvas.data

import ai.m3ecanvas.core.Action
import ai.m3ecanvas.core.Corners
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.EventKind
import ai.m3ecanvas.core.Frame
import ai.m3ecanvas.core.Group
import ai.m3ecanvas.core.Item
import ai.m3ecanvas.core.Kind
import ai.m3ecanvas.core.NavTab
import ai.m3ecanvas.core.ShapeAxis
import ai.m3ecanvas.core.Transition
import ai.m3ecanvas.core.Variant
import org.json.JSONArray
import org.json.JSONObject

/**
 * The edits an answer may make, and the only way they reach a project.
 *
 * The model is asked for a list of operations, not for the whole document: a whole document it did
 * not finish is still valid JSON, and applying one used to empty a screen while the card said the
 * design was ready. Every operation here is checked before any of it is applied, and the whole list
 * is applied to a copy, so a bad third operation leaves the project exactly as it was.
 */
object DesignOps {

    /** what one answer did, in the words the card shows */
    data class Result(
        val doc: Doc,
        val added: Int,
        val updated: Int,
        val deleted: Int,
        val moved: Int,
        val summary: String,
    ) {
        val changes: Int get() = added + updated + deleted + moved
    }

    /** either the whole list happened, or nothing did */
    sealed interface Outcome {
        data class Ok(val result: Result) : Outcome
        data class Bad(val message: String) : Outcome

        /** a question was asked: prose came back, nothing was meant to change */
        data class Answer(val text: String) : Outcome
    }

    /** the item fields an update may touch, by the name the model writes */
    private val ITEM_TEXT = setOf("label", "text", "title")
    private val ITEM_NUMBERS = setOf(
        "size", "size2", "radiusTop", "radiusBottom", "elevation", "borderWidth",
        "marginH", "marginV", "padH", "padV", "imageSize", "trackThickness", "value",
    )
    private val ITEM_STRINGS = setOf(
        "supporting", "icon", "icon2", "fill", "textColor", "borderColor", "imagePos",
        "contentAlign", "textAlign", "fontFamily", "iconFill", "src", "layout", "note",
    )
    private val ITEM_FLAGS = setOf(
        "checked", "bold", "noImage", "wavy", "contained", "switch", "clock24", "inline",
        "horizontal", "hideOnScroll", "collapseOnScroll", "railExpanded", "railModal",
    )
    private val GROUP_FIELDS = setOf("x", "y", "axis", "locked", "free")
    private val FRAME_FIELDS = setOf("name", "x", "y", "bg", "note", "place", "length", "w", "h")

    /**
     * Reads an answer and applies it to [base]. A reply that carries a whole document (a new design
     * from an empty project) is refused here: that path belongs to [AiClient.parseDoc], which
     * insists on components. This one only ever reads `{"summary":…, "ops":[…]}`, and also accepts a
     * bare array of operations so a model that forgot the wrapper is not punished for it.
     */
    fun apply(base: Doc, raw: String): Outcome {
        val json = runCatching { extract(raw) }.getOrElse {
            /* no JSON at all: the person asked something, so the prose is the whole answer */
            return if (raw.contains("{") || raw.contains("[")) Outcome.Bad("الرد لا يحتوي JSON صالحاً")
            else Outcome.Answer(raw)
        }
        val ops: JSONArray = when {
            json.has("ops") -> json.optJSONArray("ops") ?: return Outcome.Bad("ops ليست قائمة")
            json.has("operations") -> json.optJSONArray("operations") ?: return Outcome.Bad("operations ليست قائمة")
            raw.trimStart().startsWith("[") -> runCatching { JSONArray(extractArray(raw)) }.getOrElse {
                return Outcome.Bad("قائمة العمليات غير صالحة")
            }
            else -> return Outcome.Answer(raw)
        }
        if (ops.length() == 0) return Outcome.Answer(raw)

        var doc = base
        var added = 0
        var updated = 0
        var deleted = 0
        var moved = 0

        for (i in 0 until ops.length()) {
            val op = ops.optJSONObject(i) ?: return Outcome.Bad("العملية ${i + 1} ليست كائناً")
            when (op.optString("op").lowercase()) {
                "add" -> {
                    val next = add(doc, op) ?: return Outcome.Bad(why("add", i, op))
                    doc = next
                    added++
                }
                "update" -> {
                    val next = update(doc, op) ?: return Outcome.Bad(why("update", i, op))
                    doc = next
                    updated++
                }
                "delete", "remove" -> {
                    val next = delete(doc, op) ?: return Outcome.Bad(why("delete", i, op))
                    doc = next
                    deleted++
                }
                "move" -> {
                    val next = move(doc, op) ?: return Outcome.Bad(why("move", i, op))
                    doc = next
                    moved++
                }
                else -> return Outcome.Bad("عملية غير معروفة: ${op.optString("op")}")
            }
        }
        if (doc.frames.isEmpty()) return Outcome.Bad("العمليات كانت ستحذف كل الشاشات")
        return Outcome.Ok(Result(doc, added, updated, deleted, moved, json.optString("summary")))
    }

    /** the sentence the retry carries back to the model */
    private fun why(op: String, index: Int, json: JSONObject): String {
        val id = json.optString("id").ifBlank { json.optString("parentId") }
        return when (op) {
            "add" -> "العملية ${index + 1} (add): نوع المكوّن أو الأب غير معروف — node.type=${json.optJSONObject("node")?.optString("type")}, parentId=$id"
            "update" -> "العملية ${index + 1} (update): لا يوجد مكوّن بالمعرّف $id، أو خاصية غير مدعومة"
            "delete" -> "العملية ${index + 1} (delete): لا يوجد مكوّن بالمعرّف $id"
            else -> "العملية ${index + 1} (move): لا يوجد مكوّن بالمعرّف $id"
        }
    }

    /* ---------- the four operations ---------- */

    private fun add(doc: Doc, op: JSONObject): Doc? {
        val node = op.optJSONObject("node") ?: return null
        val kind = Kind.fromKey(node.optString("type").ifBlank { node.optString("kind") }) ?: return null
        val item = item(node, kind, node.optString("id").ifBlank { "n" + System.nanoTime() })
        val parentId = op.optString("parentId").ifBlank { "root" }
        val index = op.optInt("index", -1)

        if (parentId == "root" || parentId.isBlank()) {
            val frameId = op.optString("screenId")
            val frame = doc.frames.firstOrNull { it.id == frameId }
            val x = op.optInt("x", frame?.x ?: doc.frames.firstOrNull()?.x ?: 0)
            val y = op.optInt("y", 88)
            val group = Group(
                id = op.optString("groupId").ifBlank { "g" + System.nanoTime() },
                x = x,
                y = y,
                axis = ShapeAxis.Y,
                items = listOf(item),
            )
            return doc.copy(groups = doc.groups + group)
        }
        val at = doc.groups.indexOfFirst { it.id == parentId }
        if (at < 0) return null
        val group = doc.groups[at]
        val items = group.items.toMutableList()
        val where = if (index in 0..items.size) index else items.size
        items.add(where, item)
        return doc.copy(groups = doc.groups.toMutableList().also { it[at] = group.copy(items = items) })
    }

    private fun update(doc: Doc, op: JSONObject): Doc? {
        val id = op.optString("id").ifBlank { return null }
        val props = op.optJSONObject("props") ?: op.optJSONObject("node") ?: JSONObject()
        val keys = props.keys().asSequence().toList()
        if (keys.isEmpty()) return null

        val itemAt = doc.groups.indexOfFirst { g -> g.items.any { it.id == id } }
        if (itemAt >= 0) {
            if (keys.any { !supported(it) }) return null
            val group = doc.groups[itemAt]
            val items = group.items.map { if (it.id != id) it else patch(it, props) }
            return doc.copy(groups = doc.groups.toMutableList().also { it[itemAt] = group.copy(items = items) })
        }
        val groupAt = doc.groups.indexOfFirst { it.id == id }
        if (groupAt >= 0) {
            if (keys.any { it !in GROUP_FIELDS }) return null
            val g = doc.groups[groupAt]
            val next = g.copy(
                x = props.optInt("x", g.x),
                y = props.optInt("y", g.y),
                axis = if (props.has("axis")) axisOf(props.optString("axis")) else g.axis,
                locked = props.optBoolean("locked", g.locked),
                free = props.optBoolean("free", g.free),
            )
            return doc.copy(groups = doc.groups.toMutableList().also { it[groupAt] = next })
        }
        val frameAt = doc.frames.indexOfFirst { it.id == id }
        if (frameAt >= 0) {
            if (keys.any { it !in FRAME_FIELDS }) return null
            val f = doc.frames[frameAt]
            val next = f.copy(
                name = props.optString("name", f.name),
                x = props.optInt("x", f.x),
                y = props.optInt("y", f.y),
                bg = if (props.has("bg")) props.optString("bg") else f.bg,
                note = if (props.has("note")) props.optString("note") else f.note,
                place = if (props.has("place")) props.optString("place") else f.place,
                w = if (props.has("w")) props.optInt("w") else f.w,
                h = if (props.has("h")) props.optInt("h") else f.h,
            )
            return doc.copy(frames = doc.frames.toMutableList().also { it[frameAt] = next })
        }
        /* a document-wide property, so "make it brown" can be one operation */
        return when {
            keys.all { it == "paletteKey" } ->
                doc.copy(paletteKey = props.optString("paletteKey").ifBlank { doc.paletteKey })
            keys.all { it in setOf("paletteKey", "title") } -> doc.copy(
                paletteKey = props.optString("paletteKey").ifBlank { doc.paletteKey },
                title = props.optString("title").ifBlank { doc.title },
            )
            else -> null
        }
    }

    private fun delete(doc: Doc, op: JSONObject): Doc? {
        val id = op.optString("id").ifBlank { return null }
        val groups = doc.groups.mapNotNull { g ->
            when {
                g.id == id -> null
                g.items.any { it.id == id } -> g.copy(items = g.items.filterNot { it.id == id })
                else -> g
            }
        }
        if (groups.size != doc.groups.size || groups.any { it.items.size < doc.groups.first { g0 -> g0.id == it.id }.items.size }) {
            return doc.copy(groups = groups.filterNot { it.items.isEmpty() && it.id != id })
        }
        val frames = doc.frames.filterNot { it.id == id }
        if (frames.size != doc.frames.size) return doc.copy(frames = frames)
        return null
    }

    private fun move(doc: Doc, op: JSONObject): Doc? {
        val id = op.optString("id").ifBlank { return null }
        val parentId = op.optString("parentId")
        val index = op.optInt("index", -1)

        val from = doc.groups.indexOfFirst { g -> g.items.any { it.id == id } }
        if (from < 0) return null
        val item = doc.groups[from].items.first { it.id == id }
        val to = if (parentId.isBlank()) from else doc.groups.indexOfFirst { it.id == parentId }
        if (to < 0) return null

        val groups = doc.groups.toMutableList()
        val source = groups[from]
        groups[from] = source.copy(items = source.items.filterNot { it.id == id })
        val target = groups[to]
        val items = target.items.toMutableList()
        val where = if (index in 0..items.size) index else items.size
        items.add(where, item)
        groups[to] = target.copy(items = items)
        return doc.copy(groups = groups)
    }

    /* ---------- reading one item ---------- */

    private fun item(node: JSONObject, kind: Kind, id: String): Item {
        val props = node.optJSONObject("props") ?: node
        var item = Item(id = id, kind = kind)
        item = item.copy(label = props.optString("text").ifBlank { props.optString("label") })
        return patch(item, props)
    }

    /** every field an update may touch, applied in one place so add and update agree */
    private fun patch(item: Item, props: JSONObject): Item {
        var out = item
        props.keys().forEach { key ->
            when {
                key in ITEM_TEXT -> out = out.copy(label = props.optString(key))
                key in ITEM_NUMBERS -> out = out.copy(
                    size = if (key == "size") props.optInt(key) else out.size,
                    size2 = if (key == "size2") props.optInt(key) else out.size2,
                    radiusTop = if (key == "radiusTop") props.optInt(key) else out.radiusTop,
                    radiusBottom = if (key == "radiusBottom") props.optInt(key) else out.radiusBottom,
                    elevation = if (key == "elevation") props.optInt(key) else out.elevation,
                    borderWidth = if (key == "borderWidth") props.optInt(key) else out.borderWidth,
                    marginH = if (key == "marginH") props.optInt(key) else out.marginH,
                    marginV = if (key == "marginV") props.optInt(key) else out.marginV,
                    padH = if (key == "padH") props.optInt(key) else out.padH,
                    padV = if (key == "padV") props.optInt(key) else out.padV,
                    imageSize = if (key == "imageSize") props.optInt(key) else out.imageSize,
                    trackThickness = if (key == "trackThickness") props.optInt(key) else out.trackThickness,
                    value = if (key == "value") props.optInt(key) else out.value,
                )
                key in ITEM_STRINGS -> out = out.copy(
                    supporting = if (key == "supporting") props.optString(key) else out.supporting,
                    icon = if (key == "icon") props.optString(key) else out.icon,
                    icon2 = if (key == "icon2") props.optString(key) else out.icon2,
                    fill = if (key == "fill") props.optString(key) else out.fill,
                    textColor = if (key == "textColor") props.optString(key) else out.textColor,
                    borderColor = if (key == "borderColor") props.optString(key) else out.borderColor,
                    imagePos = if (key == "imagePos") props.optString(key) else out.imagePos,
                    contentAlign = if (key == "contentAlign") props.optString(key) else out.contentAlign,
                    textAlign = if (key == "textAlign") props.optString(key) else out.textAlign,
                    fontFamily = if (key == "fontFamily") props.optString(key) else out.fontFamily,
                    iconFill = if (key == "iconFill") props.optString(key) else out.iconFill,
                    src = if (key == "src") props.optString(key) else out.src,
                    layout = if (key == "layout") props.optString(key) else out.layout,
                    note = if (key == "note") props.optString(key) else out.note,
                )
                key in ITEM_FLAGS -> out = out.copy(
                    checked = if (key == "checked") props.optBoolean(key) else out.checked,
                    bold = if (key == "bold") props.optBoolean(key) else out.bold,
                    noImage = if (key == "noImage") props.optBoolean(key) else out.noImage,
                    wavy = if (key == "wavy") props.optBoolean(key) else out.wavy,
                    contained = if (key == "contained") props.optBoolean(key) else out.contained,
                    switchTrailing = if (key == "switch") props.optBoolean(key) else out.switchTrailing,
                    clock24 = if (key == "clock24") props.optBoolean(key) else out.clock24,
                    inline = if (key == "inline") props.optBoolean(key) else out.inline,
                    horizontal = if (key == "horizontal") props.optBoolean(key) else out.horizontal,
                    hideOnScroll = if (key == "hideOnScroll") props.optBoolean(key) else out.hideOnScroll,
                    collapseOnScroll = if (key == "collapseOnScroll") props.optBoolean(key) else out.collapseOnScroll,
                    railExpanded = if (key == "railExpanded") props.optBoolean(key) else out.railExpanded,
                    railModal = if (key == "railModal") props.optBoolean(key) else out.railModal,
                )
                key == "variant" -> out = out.copy(variant = variantOf(props.optString(key), out.variant))
                key == "radius" -> out = out.copy(radiusTop = props.optInt(key), radiusBottom = props.optInt(key))
                key == "corners" -> props.optJSONObject(key)?.let { c ->
                    out = out.copy(corners = Corners(c.optInt("tl"), c.optInt("tr"), c.optInt("bl"), c.optInt("br")))
                }
                key == "tabs" -> props.optJSONArray(key)?.let { arr -> out = out.copy(tabs = tabsOf(arr)) }
                key == "selected" -> out = out.copy(selected = props.optInt(key))
                key == "action" -> props.optJSONObject(key)?.let { out = out.copy(action = actionOf(it)) }
                key == "longAction" -> props.optJSONObject(key)?.let { out = out.copy(longAction = actionOf(it)) }
                key == "type" || key == "kind" || key == "id" -> Unit
                /* an unknown name is not silently swallowed by the caller: it is checked first */
                else -> Unit
            }
        }
        return out
    }

    private fun supported(key: String): Boolean =
        key in ITEM_TEXT || key in ITEM_NUMBERS || key in ITEM_STRINGS || key in ITEM_FLAGS ||
            key in setOf("variant", "radius", "corners", "tabs", "selected", "action", "longAction", "type", "kind", "id")

    private fun variantOf(name: String, fallback: Variant): Variant = when (name.lowercase()) {
        "filled" -> Variant.Filled
        "tonal" -> Variant.Tonal
        "elevated" -> Variant.Elevated
        "outlined" -> Variant.Outlined
        "text" -> Variant.Text
        else -> fallback
    }

    private fun axisOf(name: String): ShapeAxis = if (name.lowercase() == "y") ShapeAxis.Y else ShapeAxis.X

    private fun tabsOf(arr: JSONArray): List<NavTab> = (0 until arr.length()).mapNotNull { i ->
        arr.optJSONObject(i)?.let { NavTab(it.optString("icon"), it.optString("label")) }
    }

    private fun actionOf(json: JSONObject): Action = Action(
        to = json.optString("to"),
        transition = transitionOf(json.optString("transition")),
        url = json.optString("url").ifBlank { null },
        kind = EventKind.fromKey(json.optString("kind").ifBlank { "navigate" }),
        message = json.optString("message").ifBlank { null },
        title = json.optString("title").ifBlank { null },
        phone = json.optString("phone").ifBlank { null },
        text = json.optString("text").ifBlank { null },
    )

    private fun transitionOf(name: String): Transition = when (name.lowercase()) {
        "slideleft" -> Transition.SlideLeft
        "slideup" -> Transition.SlideUp
        "slidedown" -> Transition.SlideDown
        "fade" -> Transition.Fade
        "expand" -> Transition.Expand
        "none" -> Transition.None
        else -> Transition.Slide
    }

    /* ---------- reading the text ---------- */

    fun extract(raw: String): JSONObject {
        val cleaned = raw
            .replace("```json", "")
            .replace("```JSON", "")
            .replace("```", "")
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        require(start >= 0 && end > start) { "no json" }
        return JSONObject(cleaned.substring(start, end + 1))
    }

    private fun extractArray(raw: String): String {
        val cleaned = raw.replace("```json", "").replace("```", "")
        val start = cleaned.indexOf('[')
        val end = cleaned.lastIndexOf(']')
        require(start >= 0 && end > start) { "no array" }
        return cleaned.substring(start, end + 1)
    }
}
