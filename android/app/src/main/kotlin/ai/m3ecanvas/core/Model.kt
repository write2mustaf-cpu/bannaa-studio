package ai.m3ecanvas.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.min

/* ---------- serialisers that keep the browser's JSON spelling ---------- */
object KindSerializer : KSerializer<Kind> {
    override val descriptor = PrimitiveSerialDescriptor("Kind", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Kind) = encoder.encodeString(value.specName)
    override fun deserialize(decoder: Decoder): Kind = Kind.fromKey(decoder.decodeString()) ?: Kind.Box
}

object VariantSerializer : KSerializer<Variant> {
    override val descriptor = PrimitiveSerialDescriptor("Variant", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Variant) = encoder.encodeString(value.name.lowercase())
    override fun deserialize(decoder: Decoder): Variant {
        val raw = decoder.decodeString()
        return Variant.entries.firstOrNull { it.name.equals(raw, true) } ?: Variant.Filled
    }
}

object AxisSerializer : KSerializer<ShapeAxis> {
    override val descriptor = PrimitiveSerialDescriptor("Axis", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: ShapeAxis) = encoder.encodeString(if (value == ShapeAxis.X) "x" else "y")
    override fun deserialize(decoder: Decoder): ShapeAxis = if (decoder.decodeString() == "y") ShapeAxis.Y else ShapeAxis.X
}

object TransitionSerializer : KSerializer<Transition> {
    private val names = mapOf(
        Transition.Slide to "slide", Transition.SlideLeft to "slideLeft", Transition.SlideUp to "slideUp",
        Transition.SlideDown to "slideDown", Transition.Fade to "fade", Transition.Expand to "expand",
        Transition.None to "none",
    )
    override val descriptor = PrimitiveSerialDescriptor("Transition", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Transition) = encoder.encodeString(names.getValue(value))
    override fun deserialize(decoder: Decoder): Transition {
        val v = decoder.decodeString()
        return names.entries.firstOrNull { it.value == v }?.key ?: Transition.Slide
    }
}

object ContrastSerializer : KSerializer<ColorScience.Contrast> {
    override val descriptor = PrimitiveSerialDescriptor("Contrast", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: ColorScience.Contrast) = encoder.encodeString(value.name.lowercase())
    override fun deserialize(decoder: Decoder): ColorScience.Contrast {
        val raw = decoder.decodeString()
        return ColorScience.Contrast.entries.firstOrNull { it.name.equals(raw, true) } ?: ColorScience.Contrast.Standard
    }
}

object ShapeScaleSerializer : KSerializer<ShapeScale> {
    override val descriptor = PrimitiveSerialDescriptor("ShapeScale", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: ShapeScale) = encoder.encodeString(value.name.lowercase())
    override fun deserialize(decoder: Decoder): ShapeScale {
        val raw = decoder.decodeString()
        return ShapeScale.entries.firstOrNull { it.name.equals(raw, true) } ?: ShapeScale.Rounded
    }
}

object FontKeySerializer : KSerializer<FontKey> {
    override val descriptor = PrimitiveSerialDescriptor("FontKey", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: FontKey) {
        val name = when (value) {
            FontKey.Roboto -> "roboto"; FontKey.RobotoFlex -> "robotoFlex"
            FontKey.RobotoSerif -> "robotoSerif"; FontKey.System -> "system"
            FontKey.WorkSans -> "workSans"
            FontKey.Lora -> "lora"
            FontKey.CrimsonPro -> "crimsonPro"
            FontKey.Bricolage -> "bricolage"
            FontKey.JetBrainsMono -> "jetBrainsMono"
            FontKey.RedHatMono -> "redHatMono"
            FontKey.BigShoulders -> "bigShoulders"
            FontKey.PlexSerif -> "plexSerif"
            FontKey.DMMono -> "dmMono"
            FontKey.GeistMono -> "geistMono"
            FontKey.PlexMono -> "plexMono"
            FontKey.InstrumentSans -> "instrumentSans"
            FontKey.Outfit -> "outfit"
            FontKey.Jura -> "jura"
            FontKey.Gloock -> "gloock"
            FontKey.YoungSerif -> "youngSerif"
            FontKey.LibreBaskerville -> "libreBaskerville"
            FontKey.Italiana -> "italiana"
            FontKey.PoiretOne -> "poiretOne"
            FontKey.SmoochSans -> "smoochSans"
            FontKey.Tektur -> "tektur"
        }
        encoder.encodeString(name)
    }

    override fun deserialize(decoder: Decoder): FontKey = when (decoder.decodeString()) {
        "robotoFlex" -> FontKey.RobotoFlex
        "robotoSerif" -> FontKey.RobotoSerif
        "system" -> FontKey.System
        "workSans" -> FontKey.WorkSans
        "lora" -> FontKey.Lora
        "crimsonPro" -> FontKey.CrimsonPro
        "bricolage" -> FontKey.Bricolage
        "jetBrainsMono" -> FontKey.JetBrainsMono
        "redHatMono" -> FontKey.RedHatMono
        "bigShoulders" -> FontKey.BigShoulders
        "plexSerif" -> FontKey.PlexSerif
        "dmMono" -> FontKey.DMMono
        "geistMono" -> FontKey.GeistMono
        "plexMono" -> FontKey.PlexMono
        "instrumentSans" -> FontKey.InstrumentSans
        "outfit" -> FontKey.Outfit
        "jura" -> FontKey.Jura
        "gloock" -> FontKey.Gloock
        "youngSerif" -> FontKey.YoungSerif
        "libreBaskerville" -> FontKey.LibreBaskerville
        "italiana" -> FontKey.Italiana
        "poiretOne" -> FontKey.PoiretOne
        "smoochSans" -> FontKey.SmoochSans
        "tektur" -> FontKey.Tektur
        else -> FontKey.Roboto
    }
}

object MotionSerializer : KSerializer<MotionScheme> {
    override val descriptor = PrimitiveSerialDescriptor("Motion", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: MotionScheme) =
        encoder.encodeString(if (value == MotionScheme.Expressive) "expressive" else "standard")

    override fun deserialize(decoder: Decoder): MotionScheme =
        if (decoder.decodeString() == "expressive") MotionScheme.Expressive else MotionScheme.Standard
}

/* ---------- the document ---------- */
@Serializable
data class NavTab(val icon: String = "", val label: String = "", val src: String? = null)

@Serializable
data class Corners(val tl: Int, val tr: Int, val bl: Int, val br: Int)

@Serializable
data class Item(
    val id: String,
    @Serializable(with = KindSerializer::class) val kind: Kind,
    val label: String = "",
    val icon: String? = null,
    val icon2: String? = null,
    @Serializable(with = VariantSerializer::class) val variant: Variant = Variant.Filled,
    val supporting: String? = null,
    val size: Int? = null,
    val radiusTop: Int? = null,
    val radiusBottom: Int? = null,
    val corners: Corners? = null,
    val tabs: List<NavTab> = emptyList(),
    val selected: Int? = null,
    @SerialName("switch") val switchTrailing: Boolean = false,
    val noImage: Boolean = false,
    val imagePos: String? = null,
    val imageSize: Int? = null,
    val contentAlign: String? = null,
    val textAlign: String? = null,
    val textColor: String? = null,
    val checked: Boolean = false,
    val value: Int? = null,
    val wavy: Boolean = false,
    val railExpanded: Boolean? = null,
    val railModal: Boolean? = null,
    val trackThickness: Int? = null,
    val contained: Boolean = false,
    val note: String? = null,
    val noteHistory: List<String> = emptyList(),
    val bold: Boolean = false,
    val size2: Int? = null,
    val collapseOnScroll: Boolean = false,
    val hideOnScroll: Boolean = false,
    val clock24: Boolean = false,
    val inline: Boolean = false,
    val horizontal: Boolean = false,
    val fill: String? = null,
    /* the spacing and the frame a part draws for itself, all in dp and all optional so older files
       keep the exact look they were saved with */
    val marginH: Int? = null,
    val marginV: Int? = null,
    val padH: Int? = null,
    val padV: Int? = null,
    val borderWidth: Int? = null,
    val borderColor: String? = null,
    val elevation: Int? = null,
    val fontFamily: String? = null,
    val iconFill: String? = null,
    val src: String? = null,
    val action: Action? = null,
    /** what a long press does, next to the tap */
    val longAction: Action? = null,
    val actions: Map<String, Action> = emptyMap(),
    val toggle: ToggleLook? = null,
    val layout: String? = null,
    val count: Int? = null,
) {
    val radiiOr: Radii
        get() = corners?.let { Radii(it.tl, it.tr, it.bl, it.br) }
            ?: Radii.uniform(radiusTop ?: 0)
}

@Serializable
data class ToggleLook(val icon: String? = null, @Serializable(with = VariantSerializer::class) val variant: Variant? = null, val label: String? = null)

/** what a tap or a long press does; the first three keep the shape older designs used */
@Serializable
enum class EventKind {
    Navigate, Back, Link, Message, Dialog, Call, Share, PickImage, Send;

    companion object {
        fun fromKey(key: String): EventKind = entries.firstOrNull { it.name.equals(key, true) } ?: Navigate
    }
}

object EventKindSerializer : KSerializer<EventKind> {
    override val descriptor = PrimitiveSerialDescriptor("EventKind", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: EventKind) = encoder.encodeString(value.name.lowercase())
    override fun deserialize(decoder: Decoder): EventKind = EventKind.fromKey(decoder.decodeString())
}

@Serializable
data class Action(
    val to: String = "",
    @Serializable(with = TransitionSerializer::class) val transition: Transition = Transition.Slide,
    val url: String? = null,
    @Serializable(with = EventKindSerializer::class) val kind: EventKind = EventKind.Navigate,
    /** the words a message or a dialog shows, and the dialog's title */
    val message: String? = null,
    val title: String? = null,
    /** where a call goes, and what a share or a send carries */
    val phone: String? = null,
    val text: String? = null,
) {
    val isNavigate: Boolean get() = kind == EventKind.Navigate || kind == EventKind.Back
}

@Serializable
data class Group(
    val id: String,
    val x: Int,
    val y: Int,
    @Serializable(with = AxisSerializer::class) val axis: ShapeAxis = ShapeAxis.X,
    val items: List<Item> = emptyList(),
    val locked: Boolean = false,
    val free: Boolean = false,
    val pos: Map<String, Offset> = emptyMap(),
)

@Serializable
data class Offset(val x: Int = 0, val y: Int = 0)

@Serializable
data class Frame(
    val id: String,
    val name: String,
    val x: Int,
    val y: Int,
    val w: Int? = null,
    val h: Int? = null,
    val bg: String? = null,
    val note: String? = null,
    val noteHistory: List<String> = emptyList(),
    val swipe: Map<String, String> = emptyMap(),
    val place: String? = null,
    val length: Int? = null,
)

@Serializable
data class ThemeDoc(
    val dark: Boolean = false,
    val bothModes: Boolean = false,
    @Serializable(with = ContrastSerializer::class) val contrast: ColorScience.Contrast = ColorScience.Contrast.Standard,
    @Serializable(with = ShapeScaleSerializer::class) val shape: ShapeScale = ShapeScale.Rounded,
    @Serializable(with = FontKeySerializer::class) val font: FontKey = FontKey.Roboto,
    val emphasized: Boolean = false,
    @Serializable(with = MotionSerializer::class) val motion: MotionScheme = MotionScheme.Standard,
) {
    fun toTheme() = Theme(dark, bothModes, contrast, shape, font, emphasized, motion)

    companion object {
        fun of(t: Theme) = ThemeDoc(t.dark, t.bothModes, t.contrast, t.shape, t.font, t.emphasized, t.motion)
    }
}

@Serializable
data class Doc(
    val groups: List<Group> = emptyList(),
    val frames: List<Frame> = emptyList(),
    val paletteKey: String = "purple",
    val customPalette: Palette? = null,
    val dynamicColor: Boolean = false,
    val frame: String = "phone",
    val platform: String = "android",
    val title: String = "",
    val brief: String = "",
    val promptEdit: String? = null,
    val promptOptions: List<String>? = null,
    val theme: ThemeDoc? = null,
    /** ids from [Libraries.ALL] the design asked for */
    val libraries: List<String> = emptyList(),
    /** what the library manager holds for each of its seven pages, saved with the project */
    val libs: Map<String, LibConfig> = emptyMap(),
) {
    val themeOrDefault: Theme get() = theme?.toTheme() ?: Theme.DEFAULT
}

/** the JSON the editor writes and reads: camelCase keys, defaults left out, unknown keys tolerated */
val DocJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
    prettyPrint = true
    isLenient = true
    explicitNulls = false
}

/* ---------- item construction ---------- */
/** the entries a new part of this kind starts with */
fun defaultTabsFor(kind: Kind, strings: Strings): List<NavTab> = when (kind) {
    Kind.Tabs -> strings.tabLabels.map { NavTab("", it) }
    Kind.Select -> strings.selectOptions.map { NavTab("", it) }
    Kind.FabMenu -> strings.fabMenuTabs
    Kind.SplitButton -> strings.splitMenuTabs
    Kind.Toolbar -> listOf("format_bold", "format_italic", "format_underlined", "attach_file", "format_color_text", "more_vert")
        .map { NavTab(it, "") }
    else -> strings.navTabs
}

fun makeItem(kind: Kind, strings: Strings): Item {
    val s = spec(kind)
    val base = Item(
        id = uid(),
        kind = kind,
        label = strings.kindLabel(kind) ?: s.defLabel,
        icon = s.defIcon,
        variant = s.defVariant ?: Variant.Filled,
        supporting = (strings.kindSupporting(kind) ?: s.defSupporting),
        icon2 = s.defIcon2,
        size = s.defSize,
        checked = s.hasChecked && kind != Kind.Chip,
        tabs = if (s.hasTabs) defaultTabsFor(kind, strings) else emptyList(),
    )
    var it = base
    if (kind == Kind.Box) it = it.copy(size2 = 220, radiusTop = 28, radiusBottom = 28, fill = "surfaceContainerHigh")
    if (kind == Kind.BottomSheet) it = it.copy(size2 = 320, radiusTop = 28, fill = "surfaceContainerLow")
    if (kind == Kind.Slider) it = it.copy(value = 40)
    if (kind == Kind.Carousel) it = it.copy(layout = "multiBrowse", count = 4, size2 = 180)
    if (kind == Kind.DatePicker) it = it.copy(layout = "modal")
    if (kind == Kind.TimePicker) it = it.copy(layout = "dial")
    return it
}

fun carouselCountOf(it: Item) = clampI(it.count ?: 4, 2, 8)

fun carouselCardsOf(it: Item): List<NavTab> =
    (0 until carouselCountOf(it)).map { i -> it.tabs.getOrNull(i) ?: NavTab("", "") }

/* ---------- frame helpers ---------- */
fun frameSizeOf(f: Frame) = (f.w ?: PHONE_W) to (f.h ?: PHONE_H)
fun isPhoneFrame(f: Frame) = frameSizeOf(f) == PHONE_W to PHONE_H
fun framePresetOf(f: Frame) = if (isPhoneFrame(f)) "phone" else "desktop"
fun frameRadius(f: Frame) = if (isPhoneFrame(f)) PHONE_R else DESKTOP_R
fun frameLengthOf(f: Frame) = max(f.length ?: 0, frameSizeOf(f).second)
fun scrollsOf(f: Frame) = frameLengthOf(f) > frameSizeOf(f).second

data class Rect(val l: Int, val t: Int, val r: Int, val b: Int) {
    val w get() = r - l
    val h get() = b - t
}

fun frameRect(f: Frame) = Rect(f.x, f.y, f.x + frameSizeOf(f).first, f.y + frameLengthOf(f))

/* ---------- group layout ---------- */
data class Placed(val item: Item, val index: Int, val x: Int, val y: Int, val w: Int, val h: Int)

fun layoutOf(g: Group, widths: Map<String, Int>): List<Placed> {
    val out = mutableListOf<Placed>()
    var off = 0
    g.items.forEachIndexed { index, it ->
        val (w, h) = sizeOf(it, widths)
        if (g.free) {
            val o = g.pos[it.id] ?: Offset()
            out += Placed(it, index, g.x + o.x, g.y + o.y, w, h)
            return@forEachIndexed
        }
        out += Placed(it, index, if (g.axis == ShapeAxis.X) g.x + off else g.x, if (g.axis == ShapeAxis.X) g.y else g.y + off, w, h)
        off += (if (g.axis == ShapeAxis.X) w else h) + GAP
    }
    return out
}

fun groupBounds(g: Group, widths: Map<String, Int>): Rect {
    var l = g.x; var t = g.y; var r = g.x; var b = g.y
    for (p in layoutOf(g, widths)) {
        l = min(l, p.x); t = min(t, p.y); r = max(r, p.x + p.w); b = max(b, p.y + p.h)
    }
    return Rect(l, t, r, b)
}

/** the frame a group stands on: the one whose rect holds most of it */
fun frameOfGroup(g: Group, frames: List<Frame>, widths: Map<String, Int>): Frame? {
    val bb = groupBounds(g, widths)
    var best: Frame? = null
    var bestArea = 0
    for (f in frames) {
        val fr = frameRect(f)
        val w = min(fr.r, bb.r) - max(fr.l, bb.l)
        val h = min(fr.b, bb.b) - max(fr.t, bb.t)
        if (w > 0 && h > 0 && w * h > bestArea) { bestArea = w * h; best = f }
    }
    if (best != null) return best
    /* not on a screen: the nearest one by centre, so a loose part can still be meant for it */
    if (frames.isEmpty()) return null
    val cx = (bb.l + bb.r) / 2
    val cy = (bb.t + bb.b) / 2
    return frames.minByOrNull { f ->
        val r = frameRect(f)
        kotlin.math.abs((r.l + r.r) / 2 - cx) + kotlin.math.abs((r.t + r.b) / 2 - cy)
    }
}
