package ai.m3ecanvas.core

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* ---------- geometry (dp), straight from lib/tokens.ts ---------- */
const val H = 56
const val GAP = 3
const val R_FULL = 28
const val R_INNER = 8
const val PHONE_W = 412
const val PHONE_H = 892
const val PHONE_R = 40
const val DESKTOP_W = 1280
const val DESKTOP_H = 800
const val DESKTOP_R = 28
const val EXPANDED_W = 840
const val RAIL_W = 80
const val RAIL_TOP = 44
const val RAIL_ITEM_H = 52
const val RAIL_GAP = 12
const val RAIL_COLLAPSED_W = 96
const val RAIL_EXPANDED_W = 220
const val STATUS_BAR_H = 24
const val NAV_BAR_H = 24
const val PHONE_MARGIN = 16
const val CONTENT_W = PHONE_W - PHONE_MARGIN * 2
const val HALF_W = (CONTENT_W - PHONE_MARGIN) / 2
const val BEZEL = 10
const val FRAME_LABEL_H = 44
const val FRAME_GAP = 120
const val SPLIT_GAP = 2
const val PROGRESS_DEFAULT_VALUE = 60
const val SLIDER_DEFAULT_VALUE = 40
const val TRACK_MIN = 2
const val TRACK_MAX = 16
const val TRACK_DEFAULT = 4

fun lerp(a: Double, b: Double, t: Double) = a + (b - a) * t
fun clampD(v: Double, lo: Double, hi: Double) = min(hi, max(lo, v))
fun clampI(v: Int, lo: Int, hi: Int) = min(hi, max(lo, v))
fun contentWidth(width: Int) = width - PHONE_MARGIN * 2
fun halfWidth(width: Int) = (contentWidth(width) - PHONE_MARGIN) / 2
fun isExpanded(w: Int) = w >= EXPANDED_W

/** a seven-character random id, the same shape uid() makes in the browsery editor */
fun uid(): String {
    val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
    return (1..8).map { chars.random() }.joinToString("")
}

data class Radii(val tl: Int, val tr: Int, val bl: Int, val br: Int) {
    companion object {
        fun uniform(r: Int) = Radii(r, r, r, r)
    }
}

enum class Category { Actions, Navigation, Containment, Inputs, Content, Progress }

enum class Variant { Filled, Tonal, Elevated, Outlined, Text }

enum class ShapeScale { Square, Rounded, Full }

/* the four the platform can be asked for, then the families the app ships itself */
enum class FontKey {
    Roboto, RobotoFlex, RobotoSerif, System,
    WorkSans, Lora, CrimsonPro, Bricolage, JetBrainsMono, RedHatMono, BigShoulders, PlexSerif,
    DMMono, GeistMono, PlexMono, InstrumentSans, Outfit, Jura, Gloock, YoungSerif, LibreBaskerville, Italiana, PoiretOne, SmoochSans, Tektur,
}

enum class MotionScheme { Standard, Expressive }

enum class ShapeAxis { X, Y }

enum class Transition { Slide, SlideLeft, SlideUp, SlideDown, Fade, Expand, None }

enum class Kind(val specName: String) {
    Box("box"), BottomSheet("bottomSheet"), Button("button"), IconButton("iconButton"), Fab("fab"),
    ExtendedFab("extendedFab"), Chip("chip"), TopAppBar("topAppBar"), BottomNav("bottomNav"), NavRail("navRail"),
    SearchBar("searchBar"), Card("card"), ListItem("listItem"), Dialog("dialog"), Snackbar("snackbar"),
    TextField("textField"), Select("select"), Switch("switch"), Checkbox("checkbox"), Slider("slider"),
    Text("text"), Image("image"), Camera("camera"), Map("map"), Divider("divider"),
    LoadingIndicator("loadingIndicator"), LinearProgress("linearProgress"), CircularProgress("circularProgress"),
    SplitButton("splitButton"), FabMenu("fabMenu"), Toolbar("toolbar"), Tabs("tabs"), Radio("radio"),
    Carousel("carousel"), DatePicker("datePicker"), TimePicker("timePicker"),
    Rating("rating"), Quantity("quantity"), Skeleton("skeleton"),
    Spacer("spacer"), Accordion("accordion"), SignIn("signIn");

    companion object {
        fun fromKey(key: String): Kind? = entries.firstOrNull { it.specName == key }
    }
}

@Serializable
data class Palette(
    val key: String,
    val label: String,
    val seed: String? = null,
    val primary: String = "#6750A4",
    val onPrimary: String = "#FFFFFF",
    val primaryContainer: String = "#EADDFF",
    val onPrimaryContainer: String = "#21005D",
    val inversePrimary: String = "#D0BCFF",
    val secondary: String = "#625B71",
    val secondaryContainer: String = "#E8DEF8",
    val onSecondaryContainer: String = "#1D192B",
    val tertiaryContainer: String = "#FFD8E4",
    val onTertiaryContainer: String = "#31111D",
    val surface: String = "#FEF7FF",
    val surfaceContainerLow: String = "#F7F2FA",
    val surfaceContainer: String = "#F3EDF7",
    val surfaceContainerHigh: String = "#ECE6F0",
    val surfaceContainerHighest: String = "#E6E0E9",
    val onSurface: String = "#1D1B20",
    val onSurfaceVariant: String = "#49454F",
    val outline: String = "#79747E",
    val outlineVariant: String = "#CAC4D0",
    val inverseSurface: String = "#322F35",
    val inverseOnSurface: String = "#F5EFF7",
    val error: String = "#B3261E",
    val onError: String = "#FFFFFF",
    val errorContainer: String = "#F9DEDC",
    val onErrorContainer: String = "#410E0B",
) {
    fun byToken(token: String): String = when {
        token == "surface" -> surface
        token == "surfaceContainerLow" -> surfaceContainerLow
        token == "surfaceContainer" -> surfaceContainer
        token == "surfaceContainerHigh" -> surfaceContainerHigh
        token == "surfaceContainerHighest" -> surfaceContainerHighest
        token == "primaryContainer" -> primaryContainer
        token == "secondaryContainer" -> secondaryContainer
        token == "tertiaryContainer" -> tertiaryContainer
        token == "primary" -> primary
        token == "inverseSurface" -> inverseSurface
        token == "onSurface" -> onSurface
        token == "onSurfaceVariant" -> onSurfaceVariant
        token == "secondary" -> secondary
        token == "errorContainer" -> errorContainer
        token == "error" -> error
        token == "none" -> "transparent"
        /* a literal colour the model or the picker wrote: it is already what the screen needs */
        token.startsWith("#") && (token.length == 7 || token.length == 9) -> token
        else -> surface
    }
}

val colorTokens = listOf(
    "surface", "surfaceContainerLow", "surfaceContainer", "surfaceContainerHigh", "surfaceContainerHighest",
    "primaryContainer", "secondaryContainer", "tertiaryContainer", "primary", "inverseSurface",
)

private val ERROR_LIGHT = listOf("#B3261E", "#FFFFFF", "#F9DEDC", "#410E0B")

/** the seven presets, authored exactly as lib/tokens.ts authors them; secondary is derived */
object Palettes {
    private fun p(
        key: String, label: String, primary: String, onPrimary: String, primaryContainer: String,
        onPrimaryContainer: String, inversePrimary: String, secondaryContainer: String, onSecondaryContainer: String,
        tertiaryContainer: String, onTertiaryContainer: String, surface: String, low: String, cont: String,
        high: String, highest: String, onSurface: String, onSurfaceVariant: String, outline: String,
        outlineVariant: String, inverseSurface: String, inverseOnSurface: String,
    ): Palette = Palette(
        key = key, label = label, primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer, inversePrimary = inversePrimary,
        secondary = ColorScience.schemeFromSeed(primary, label, ColorScience.SchemeOptions(keepChroma = true)).secondary,
        secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer,
        surface = surface, surfaceContainerLow = low, surfaceContainer = cont, surfaceContainerHigh = high,
        surfaceContainerHighest = highest, onSurface = onSurface, onSurfaceVariant = onSurfaceVariant,
        outline = outline, outlineVariant = outlineVariant, inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface, error = ERROR_LIGHT[0], onError = ERROR_LIGHT[1],
        errorContainer = ERROR_LIGHT[2], onErrorContainer = ERROR_LIGHT[3],
    )

    val PURPLE = p(
        "purple", "Purple", "#6750A4", "#FFFFFF", "#EADDFF", "#21005D", "#D0BCFF", "#E8DEF8", "#1D192B",
        "#FFD8E4", "#31111D", "#FEF7FF", "#F7F2FA", "#F3EDF7", "#ECE6F0", "#E6E0E9", "#1D1B20", "#49454F",
        "#79747E", "#CAC4D0", "#322F35", "#F5EFF7",
    )
    val BLUE = p(
        "blue", "Blue", "#0B57D0", "#FFFFFF", "#D3E3FD", "#041E49", "#A8C7FA", "#DCE2F9", "#131C2B",
        "#FFD8EE", "#2E1125", "#FAF9FD", "#F3F3FA", "#EEEDF3", "#E9E8EF", "#E3E2E6", "#1B1B1F", "#44474E",
        "#74777F", "#C4C6D0", "#303034", "#F2F0F4",
    )
    val GREEN = p(
        "green", "Green", "#2E6A45", "#FFFFFF", "#B0F1C2", "#00210F", "#95D5A7", "#D3E8D8", "#102016",
        "#C2E8FF", "#001E2C", "#F6FBF4", "#F0F5EE", "#EAF0E8", "#E4EAE2", "#DEE4DC", "#181D18", "#414941",
        "#707972", "#BFC9C0", "#2D322D", "#EEF2EB",
    )
    val CORAL = p(
        "coral", "Coral", "#984061", "#FFFFFF", "#FFD9E2", "#3E001D", "#FFB0C8", "#F6DDE4", "#31101D",
        "#FFDBCA", "#2C1600", "#FFF8F8", "#FCF0F2", "#F6EBED", "#F3E5E9", "#EEE0E3", "#201A1B", "#524346",
        "#847377", "#D5C2C6", "#352F30", "#FAEEEF",
    )
    val AMBER = p(
        "amber", "Amber", "#8B5000", "#FFFFFF", "#FFDCC2", "#2C1600", "#FFB77C", "#F6DFC8", "#271905",
        "#D5EDC0", "#0E2004", "#FFF8F5", "#FCF1EA", "#F7ECE4", "#F3E6DE", "#EDE0D8", "#211A14", "#51443B",
        "#83746A", "#D6C3B6", "#362F28", "#FBEEE5",
    )
    val TEAL = p(
        "teal", "Teal", "#00696E", "#FFFFFF", "#9CF1F6", "#002022", "#80D5DA", "#CCE8E9", "#051F20",
        "#D2E4FF", "#001C3B", "#F4FBFB", "#EEF5F5", "#E8EFEF", "#E2EAEA", "#DDE4E4", "#161D1D", "#3F4948",
        "#6F7979", "#BEC8C8", "#2B3232", "#ECF2F2",
    )
    val MONO = p(
        "mono", "Mono", "#4A4459", "#FFFFFF", "#E6E0F0", "#1A1626", "#CFC3E0", "#E6E1E6", "#1B1B1F",
        "#E9E0EA", "#1E1A22", "#FCF8FD", "#F5F1F6", "#EFEBF0", "#E9E5EA", "#E4E0E5", "#1C1B1F", "#48454E",
        "#79747E", "#CAC4D0", "#313033", "#F4EFF4",
    )

    val ALL = listOf(PURPLE, BLUE, GREEN, CORAL, AMBER, TEAL, MONO)

    fun byKey(key: String): Palette = ALL.firstOrNull { it.key == key } ?: PURPLE
}

data class Theme(
    val dark: Boolean = false,
    val bothModes: Boolean = false,
    val contrast: ColorScience.Contrast = ColorScience.Contrast.Standard,
    val shape: ShapeScale = ShapeScale.Rounded,
    val font: FontKey = FontKey.Roboto,
    val emphasized: Boolean = false,
    val motion: MotionScheme = MotionScheme.Standard,
) {
    companion object {
        val DEFAULT = Theme()
    }
}

/** the scheme a document renders with: none of its own, or dark / higher contrast from its seed */
/** the three contrast steps the settings offer, by the word they are stored under */
fun contrastKeyOf(c: ColorScience.Contrast): String = when (c) {
    ColorScience.Contrast.Medium -> "medium"
    ColorScience.Contrast.High -> "high"
    else -> "standard"
}

fun contrastOf(key: String): ColorScience.Contrast = when (key) {
    "medium" -> ColorScience.Contrast.Medium
    "high" -> ColorScience.Contrast.High
    else -> ColorScience.Contrast.Standard
}

fun paletteOf(key: String, custom: Palette?, theme: Theme?): Palette {
    val base = if (key == "custom" && custom != null) custom else Palettes.byKey(key)
    if (theme == null || (!theme.dark && theme.contrast == ColorScience.Contrast.Standard)) {
        return if (base.secondary.isNotEmpty()) base
        else base.copy(secondary = ColorScience.schemeFromSeed(base.seed ?: base.primary).secondary)
    }
    val seed = base.seed ?: base.primary
    return ColorScience.schemeFromSeed(
        seed, base.label,
        ColorScience.SchemeOptions(theme.dark, theme.contrast, base.key != "custom"),
    ).copy(key = base.key)
}

/** the shape scale's effect on a default corner radius */
fun scaleR(r: Int, shape: ShapeScale): Int = when (shape) {
    ShapeScale.Square -> (r * 0.35).roundToInt()
    ShapeScale.Full -> (r * 1.6).roundToInt()
    ShapeScale.Rounded -> r
}

/* ---------- component specs ---------- */
data class SizeSpec(val min: Int, val max: Int, val step: Int = 4, val presets: List<Int> = emptyList(), val icon: String = "width")

data class KindSpec(
    val label: String,
    val noun: String,
    val category: Category,
    val paletteIcon: String,
    val w: Int,
    val h: Int,
    val radius: Int,
    val hasVariant: Boolean,
    val hasLabel: Boolean,
    val hasSupporting: Boolean,
    val hasIcon: Boolean,
    val hasChecked: Boolean = false,
    val hasTabs: Boolean = false,
    val size2: SizeSpec? = null,
    val hasFill: Boolean = false,
    val hasValue: Boolean = false,
    val hasWavy: Boolean = false,
    val hasContained: Boolean = false,
    val size: SizeSpec? = null,
    val defLabel: String = "",
    val defIcon: String? = null,
    val defSupporting: String? = null,
    val defIcon2: String? = null,
    val defSize: Int? = null,
    val defVariant: Variant? = null,
    val connectAxis: ShapeAxis? = null,
    val connectOuter: Int = 0,
    val connectInner: Int = 0,
)

val BUTTON_SIZES = listOf(32 to 12, 40 to 16, 56 to 24, 96 to 48, 136 to 64)
val CHIP_SIZES = listOf(32 to 16, 40 to 20, 56 to 24)
val TOP_BAR_SIZES = listOf(64 to 22, 112 to 24, 152 to 28)
const val FAB_H_MIN = 40
const val FAB_H_MAX = 96
const val BUTTON_H_MIN = 32
const val BUTTON_H_MAX = 136
const val CHIP_H_MIN = 32
const val CHIP_H_MAX = 56

val KIND_SPEC: Map<Kind, KindSpec> = mapOf(
    Kind.Box to KindSpec("Box", "box", Category.Containment, "check_box_outline_blank", PHONE_W, 220, 28, false, false, false, false,
        size2 = SizeSpec(24, PHONE_H, 4, listOf(PHONE_H / 2, PHONE_H), "height"),
        hasFill = true, size = SizeSpec(40, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defSize = PHONE_W),
    Kind.BottomSheet to KindSpec("Bottom sheet", "bottomSheet", Category.Containment, "bottom_sheets", PHONE_W, 320, 28, false, false, false, false,
        size2 = SizeSpec(24, PHONE_H, 4, listOf(PHONE_H / 2, PHONE_H), "height"),
        hasFill = true, size = SizeSpec(40, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defSize = PHONE_W),
    Kind.Button to KindSpec("Button", "button", Category.Actions, "buttons_alt", 128, H, R_FULL, true, true, false, true,
        size = SizeSpec(56, PHONE_W, 4, listOf(HALF_W, CONTENT_W)), defLabel = "Button", defIcon = "add",
        connectAxis = ShapeAxis.X, connectOuter = R_FULL, connectInner = R_INNER),
    Kind.IconButton to KindSpec("Icon Button", "iconButton", Category.Actions, "radio_button_checked", 48, 48, 24, true, false, false, true,
        size = SizeSpec(BUTTON_H_MIN, BUTTON_H_MAX, 4, BUTTON_SIZES.map { it.first }, "open_in_full"),
        defIcon = "favorite", defSize = H, defVariant = Variant.Tonal,
        connectAxis = ShapeAxis.X, connectOuter = 24, connectInner = R_INNER),
    Kind.Fab to KindSpec("FAB", "fab", Category.Actions, "add_circle", 56, 56, 16, true, false, false, true,
        size = SizeSpec(FAB_H_MIN, FAB_H_MAX, 4, listOf(40, 56, 96), "open_in_full"),
        defIcon = "edit", defSize = 56, defVariant = Variant.Tonal),
    Kind.ExtendedFab to KindSpec("Extended FAB", "extendedFab", Category.Actions, "add_box", 0, 56, 16, true, true, false, true,
        size2 = SizeSpec(56, 96, 4, listOf(56, 80, 96), "height"), defLabel = "Create", defIcon = "edit", defVariant = Variant.Tonal),
    Kind.SignIn to KindSpec(
        "Sign in", "signIn", Category.Containment, "login", 320, 180, 16,
        false, true, true, true,
        defLabel = "تسجيل الدخول", defIcon = "login",
        defSupporting = "بـGoogle أو البريد",
    ),
    Kind.Chip to KindSpec("Chip", "chip", Category.Actions, "label", 0, 32, 8, true, true, false, true,
        hasChecked = true, size2 = SizeSpec(CHIP_H_MIN, CHIP_H_MAX, 4, CHIP_SIZES.map { it.first }, "height"),
        defLabel = "Chip", defIcon = null, defVariant = Variant.Outlined,
        connectAxis = ShapeAxis.X, connectOuter = CHIP_H_MIN / 2, connectInner = 4),
    Kind.TopAppBar to KindSpec("Top App Bar", "topAppBar", Category.Navigation, "toolbar", PHONE_W, 64 + STATUS_BAR_H, 0, false, true, false, true,
        size = SizeSpec(200, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)),
        size2 = SizeSpec(64, 152, 4, TOP_BAR_SIZES.map { it.first }, "height"),
        defLabel = "Title", defIcon = "menu", defIcon2 = "more_vert", defSize = PHONE_W),
    Kind.BottomNav to KindSpec("Navigation Bar", "bottomNav", Category.Navigation, "bottom_navigation", PHONE_W, 80 + NAV_BAR_H, 0, false, false, false, false,
        hasTabs = true, size = SizeSpec(200, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defSize = PHONE_W),
    Kind.NavRail to KindSpec("Navigation Rail", "navRail", Category.Navigation, "side_navigation", RAIL_W, PHONE_H, 0, false, false, false, false,
        hasTabs = true, size2 = SizeSpec(200, PHONE_H, 4, listOf(PHONE_H / 2, PHONE_H), "height")),
    Kind.SearchBar to KindSpec("Search Bar", "searchBar", Category.Navigation, "search", CONTENT_W, 56, 28, true, true, false, true,
        size = SizeSpec(200, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defLabel = "Search", defIcon = "search",
        defIcon2 = "mic", defSize = CONTENT_W, defVariant = Variant.Filled),
    Kind.Card to KindSpec("Card", "card", Category.Containment, "web_asset", CONTENT_W, 223, 20, true, true, true, true,
        size = SizeSpec(160, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)),
        size2 = SizeSpec(96, PHONE_H, 4, listOf(120, 188, 280), "height"), hasFill = true,
        defLabel = "Card headline", defIcon = "image", defSupporting = "Supporting text goes here.",
        defSize = CONTENT_W, defVariant = Variant.Tonal),
    Kind.ListItem to KindSpec("List Item", "listItem", Category.Containment, "list", CONTENT_W, 72, R_FULL, false, true, true, true,
        hasFill = true, size = SizeSpec(200, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)),
        defLabel = "List item", defIcon = "person", defSupporting = "Subtext", defIcon2 = "chevron_right", defSize = CONTENT_W,
        connectAxis = ShapeAxis.Y, connectOuter = R_FULL, connectInner = R_INNER),
    Kind.Dialog to KindSpec("Dialog", "dialog", Category.Containment, "chat_bubble", 312, 220, 28, false, true, true, true,
        defLabel = "Confirm", defIcon = "info", defSupporting = "Do you want to do this?"),
    Kind.Snackbar to KindSpec("Snackbar", "snackbar", Category.Containment, "call_to_action", 344, 48, 8, false, true, true, false,
        defLabel = "Saved", defSupporting = "Undo"),
    Kind.TextField to KindSpec("Text Field", "textField", Category.Inputs, "text_fields", CONTENT_W, 56, 16, true, true, true, true,
        size = SizeSpec(160, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defLabel = "Label", defIcon = "search",
        defSupporting = "", defSize = CONTENT_W, defVariant = Variant.Outlined),
    Kind.Select to KindSpec("Dropdown", "select", Category.Inputs, "arrow_drop_down_circle", CONTENT_W, 56, 16, true, true, true, true,
        hasTabs = true, size = SizeSpec(160, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)),
        defLabel = "Label", defSupporting = "", defSize = CONTENT_W, defVariant = Variant.Outlined),
    Kind.Switch to KindSpec("Switch", "switch", Category.Inputs, "toggle_on", 160, 48, 16, false, true, false, false,
        hasChecked = true, size = SizeSpec(120, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defLabel = "Notifications"),
    Kind.Checkbox to KindSpec("Checkbox", "checkbox", Category.Inputs, "check_box", 0, 40, 4, false, true, false, false,
        hasChecked = true, defLabel = "I agree"),
    Kind.Slider to KindSpec("Slider", "slider", Category.Inputs, "sliders", CONTENT_W, 44, 22, false, false, false, false,
        hasValue = true, size = SizeSpec(120, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defSize = CONTENT_W),
    Kind.Text to KindSpec("Text", "text", Category.Content, "title", 0, 40, 0, false, true, false, false,
        size = SizeSpec(12, 57, 1, listOf(14, 16, 22, 28, 32, 45, 57), "format_size"), defLabel = "Headline", defSize = 28),
    Kind.Image to KindSpec("Image", "image", Category.Content, "image", 200, 200, 20, false, false, false, true,
        size = SizeSpec(48, PHONE_W, 4, listOf(96, HALF_W, CONTENT_W, PHONE_W)),
        size2 = SizeSpec(48, PHONE_H, 4, listOf(96, 200, 280), "height"), defIcon = "image", defSize = 200),
    Kind.Camera to KindSpec("Camera", "camera", Category.Content, "photo_camera", CONTENT_W, (CONTENT_W * 4) / 3, 20, false, false, false, true,
        size = SizeSpec(96, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)),
        size2 = SizeSpec(96, PHONE_H, 4, listOf(280, 507, PHONE_H), "height"), defIcon = "photo_camera", defSize = CONTENT_W),
    Kind.Map to KindSpec("Map", "map", Category.Content, "map", CONTENT_W, (CONTENT_W * 3) / 4, 20, false, false, false, true,
        size = SizeSpec(96, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)),
        size2 = SizeSpec(96, PHONE_H, 4, listOf(200, 285, PHONE_H), "height"), defIcon = "map", defSize = CONTENT_W),
    Kind.Divider to KindSpec("Divider", "divider", Category.Content, "horizontal_rule", CONTENT_W, 16, 0, false, false, false, false,
        size = SizeSpec(40, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defSize = CONTENT_W),
    Kind.LoadingIndicator to KindSpec("Loading", "loadingIndicator", Category.Progress, "motion_blur", 48, 48, 24, false, false, false, false,
        hasContained = true, size = SizeSpec(32, 128, 4, listOf(32, 48, 64, 96), "open_in_full"), defSize = 48),
    Kind.LinearProgress to KindSpec("Progress", "linearProgress", Category.Progress, "linear_scale", CONTENT_W, 24, 12, false, false, false, false,
        hasValue = true, hasWavy = true, size = SizeSpec(120, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defSize = CONTENT_W),
    Kind.CircularProgress to KindSpec("Progress", "circularProgress", Category.Progress, "progress_activity", 48, 48, 24, false, false, false, false,
        hasValue = true, hasWavy = true, size = SizeSpec(24, 120, 4, listOf(24, 48, 64), "open_in_full"), defSize = 48),
    Kind.Carousel to KindSpec("Carousel", "carousel", Category.Content, "view_carousel", PHONE_W, 180, 16, false, false, false, false,
        size = SizeSpec(200, PHONE_W, 4, listOf(CONTENT_W, PHONE_W)),
        size2 = SizeSpec(100, 400, 4, listOf(140, 180, 260), "height"), defSize = PHONE_W),
    Kind.DatePicker to KindSpec("Date Picker", "datePicker", Category.Inputs, "calendar_month", 328, 484, 28, false, false, false, false,
        size = SizeSpec(280, PHONE_W, 4, listOf(328, CONTENT_W, PHONE_W)), defSize = 328),
    Kind.TimePicker to KindSpec("Time Picker", "timePicker", Category.Inputs, "schedule", 304, 472, 28, false, false, false, false,
        size = SizeSpec(264, PHONE_W, 4, listOf(264, 328, CONTENT_W)), defSize = 328),
    Kind.SplitButton to KindSpec("Split Button", "splitButton", Category.Actions, "splitscreen_right", 0, H, R_FULL, true, true, false, true,
        size2 = SizeSpec(BUTTON_H_MIN, BUTTON_H_MAX, 4, BUTTON_SIZES.map { it.first }, "height"),
        defLabel = "Send", defIcon = "send", defVariant = Variant.Filled),
    Kind.FabMenu to KindSpec("FAB Menu", "fabMenu", Category.Actions, "add_circle", 220, 56, 16, true, false, false, true,
        hasTabs = true, size = SizeSpec(160, CONTENT_W, 4, listOf(220, HALF_W, CONTENT_W)),
        defIcon = "close", defSize = 220, defVariant = Variant.Filled),
    Kind.Toolbar to KindSpec("Toolbar", "toolbar", Category.Navigation, "toolbar", 0, 64, 32, true, false, false, false,
        hasTabs = true, defVariant = Variant.Tonal),
    Kind.Tabs to KindSpec("Tabs", "tabs", Category.Navigation, "tab", PHONE_W, 48, 0, false, false, false, false,
        hasTabs = true, size = SizeSpec(200, PHONE_W, 4, listOf(HALF_W, CONTENT_W, PHONE_W)), defSize = PHONE_W),
    Kind.Radio to KindSpec("Radio Button", "radio", Category.Inputs, "radio_button_checked", 0, 40, 20, false, true, false, false,
        hasChecked = true, defLabel = "Option"),
    Kind.Rating to KindSpec("Rating", "rating", Category.Inputs, "star", 0, 32, 16, false, true, true, true,
        hasValue = true, defLabel = "التقييم", defIcon = "star", defSupporting = "٤٫٥ من ٥"),
    Kind.Quantity to KindSpec("Quantity", "quantity", Category.Inputs, "add_circle", 0, 48, 24, false, true, false, true,
        hasValue = true, defLabel = "الكمية", defIcon = "add"),
    Kind.Skeleton to KindSpec("Skeleton", "skeleton", Category.Progress, "view_agenda", 0, 72, 12, false, false, false, false,
        hasValue = true),
    Kind.Spacer to KindSpec("Spacer", "spacer", Category.Containment, "space_bar", 0, 16, 0, false, false, false, false,
        size2 = SizeSpec(8, 200, 8, listOf(8, 12, 16, 24), "height")),
    Kind.Accordion to KindSpec("Accordion", "accordion", Category.Containment, "expand_more", 0, 104, 12, false, true, true, true,
        hasChecked = true, hasTabs = true, defLabel = "تفاصيل الطلب", defSupporting = "الشحن والتغليف", defIcon = "expand_more"),
)

val KIND_ORDER: List<Kind> = listOf(
    Kind.Button, Kind.IconButton, Kind.Fab, Kind.ExtendedFab, Kind.SplitButton, Kind.FabMenu, Kind.Chip,
    Kind.TopAppBar, Kind.BottomNav, Kind.NavRail, Kind.Toolbar, Kind.Tabs, Kind.SearchBar,
    Kind.Card, Kind.ListItem, Kind.Box, Kind.BottomSheet, Kind.Dialog, Kind.Snackbar, Kind.Accordion, Kind.Spacer,
    Kind.TextField, Kind.Select, Kind.Switch, Kind.Checkbox, Kind.Radio, Kind.Slider, Kind.Rating, Kind.Quantity,
    Kind.DatePicker, Kind.TimePicker,
    Kind.Text, Kind.Image, Kind.Carousel, Kind.Camera, Kind.Map, Kind.Divider,
    Kind.LoadingIndicator, Kind.LinearProgress, Kind.CircularProgress, Kind.Skeleton,
)

val PALETTE_HIDDEN = listOf(Kind.ExtendedFab, Kind.FabMenu, Kind.CircularProgress)
val FULL_WIDTH = listOf(Kind.TopAppBar, Kind.BottomNav, Kind.Tabs, Kind.Carousel)

fun spec(k: Kind): KindSpec = KIND_SPEC.getValue(k)

/* ---------- variants ---------- */
data class Paint(val container: String, val content: String, val border: String? = null)

fun variantColors(v: Variant, p: Palette): Paint = when (v) {
    Variant.Filled -> Paint(p.primary, p.onPrimary)
    Variant.Tonal -> Paint(p.secondaryContainer, p.onSecondaryContainer)
    Variant.Elevated -> Paint(p.surfaceContainerLow, p.primary)
    Variant.Outlined -> Paint("transparent", p.onSurface, p.outline)
    Variant.Text -> Paint("transparent", p.primary)
}

/* ---------- sizing ---------- */
fun buttonHeightOf(it: Item) = clampI(if (it.kind == Kind.IconButton) (it.size ?: H) else (it.size2 ?: H), BUTTON_H_MIN, BUTTON_H_MAX)
fun chipHeightOf(it: Item) = clampI(it.size2 ?: CHIP_H_MIN, CHIP_H_MIN, CHIP_H_MAX)
fun topBarHeightOf(it: Item) = clampI(it.size2 ?: TOP_BAR_SIZES[0].first, TOP_BAR_SIZES[0].first, TOP_BAR_SIZES.last().first)
fun topBarFontOf(it: Item) = TOP_BAR_SIZES.filter { step -> topBarHeightOf(it) >= step.first }.last().second
fun extendedFabHeight(it: Item) = clampI(it.size2 ?: 56, 56, FAB_H_MAX)

fun fabCornerRadius(size: Int): Int {
    val corners = listOf(40 to 12, 56 to 16, 80 to 20, 96 to 28)
    if (size <= 40) return 12
    for (i in 1 until corners.size) {
        val (d, r) = corners[i]
        if (size <= d) {
            val (pd, pr) = corners[i - 1]
            return lerp(pr.toDouble(), r.toDouble(), (size - pd).toDouble() / (d - pd)).roundToInt()
        }
    }
    return 28
}

data class ButtonMetrics(val h: Int, val padX: Int, val gap: Int, val icon: Int, val font: Int)

fun buttonMetrics(height: Int): ButtonMetrics {
    val h = clampI(height, BUTTON_H_MIN, BUTTON_H_MAX)
    val sizes = listOf(Triple(32, 12, 20), Triple(40, 16, 20), Triple(56, 24, 24), Triple(96, 48, 32), Triple(136, 64, 40))
    var lo = sizes.first(); var hi = sizes.last()
    for (i in 0 until sizes.size - 1) if (h >= sizes[i].first && h <= sizes[i + 1].first) { lo = sizes[i]; hi = sizes[i + 1]; break }
    val f = if (hi.first == lo.first) 0.0 else (h - lo.first).toDouble() / (hi.first - lo.first)
    fun mix(a: Int, b: Int) = lerp(a.toDouble(), b.toDouble(), f).roundToInt()
    val font = when {
        h <= 32 -> 14; h <= 40 -> 14; h <= 56 -> 16; h <= 96 -> 24; else -> 32
    }
    return ButtonMetrics(h, mix(lo.second, hi.second), if (h < 96) 8 else mix(8, 16), mix(lo.third, hi.third), font)
}

fun chipMetrics(height: Int): ButtonMetrics {
    val h = clampI(height, CHIP_H_MIN, CHIP_H_MAX)
    val sizes = listOf(Triple(32, 16, 18), Triple(40, 20, 20), Triple(56, 24, 24))
    var lo = sizes.first(); var hi = sizes.last()
    for (i in 0 until sizes.size - 1) if (h >= sizes[i].first && h <= sizes[i + 1].first) { lo = sizes[i]; hi = sizes[i + 1]; break }
    val f = if (hi.first == lo.first) 0.0 else (h - lo.first).toDouble() / (hi.first - lo.first)
    fun mix(a: Int, b: Int) = lerp(a.toDouble(), b.toDouble(), f).roundToInt()
    return ButtonMetrics(h, mix(lo.second, hi.second), 8, mix(lo.third, hi.third), if (h <= 40) 14 else 16)
}

fun extendedFabMetrics(h: Int): ButtonMetrics {
    val k = (h - 56).toDouble() / (FAB_H_MAX - 56)
    return ButtonMetrics(
        h, lerp(20.0, 28.0, k).roundToInt(), lerp(12.0, 16.0, k).roundToInt(),
        lerp(24.0, 32.0, k).roundToInt(), lerp(14.0, 20.0, k).roundToInt(),
    )
}

fun sizeOf(it: Item, widths: Map<String, Int>): Pair<Int, Int> {
    val s = spec(it.kind)
    val n = it.size ?: s.defSize ?: s.w
    val w = widths[it.id] ?: 0
    return when (it.kind) {
        Kind.Switch -> (it.size ?: widths[it.id] ?: s.w) to s.h
        Kind.Button -> (it.size ?: widths[it.id] ?: s.w) to buttonHeightOf(it)
        Kind.ExtendedFab -> (widths[it.id] ?: 128) to extendedFabHeight(it)
        Kind.Chip -> (widths[it.id] ?: 128) to chipHeightOf(it)
        Kind.SplitButton -> (widths[it.id] ?: 128) to buttonHeightOf(it)
        Kind.Checkbox, Kind.Radio -> (widths[it.id] ?: 128) to s.h
        Kind.FabMenu -> (widths[it.id] ?: n) to (56 + (it.tabs.size) * 60)
        Kind.Toolbar -> (60 + it.tabs.size * 52) to s.h
        Kind.Tabs -> n to s.h
        Kind.Text -> (widths[it.id] ?: 120) to (n * 1.3).roundToInt()
        Kind.Fab -> n to n
        Kind.IconButton, Kind.CircularProgress, Kind.LoadingIndicator -> n to n
        Kind.Image -> n to (it.size2 ?: n)
        Kind.Camera -> n to (it.size2 ?: (n * 4) / 3)
        Kind.Map -> n to (it.size2 ?: (n * 3) / 4)
        Kind.TopAppBar -> n to (topBarHeightOf(it) + if (n > PHONE_W) 0 else STATUS_BAR_H)
        Kind.SearchBar, Kind.BottomNav, Kind.ListItem, Kind.TextField, Kind.Select, Kind.Slider,
        Kind.LinearProgress, Kind.Divider -> n to s.h
        Kind.Carousel -> n to (it.size2 ?: s.h)
        Kind.DatePicker -> {
            val cell = (n - 24 * 2) / 7
            val h = when (it.layout) {
                "input" -> 96
                "docked" -> 120 + cell * 7
                else -> 164 + cell * 7
            }
            n to h
        }
        Kind.TimePicker -> when (it.layout) {
            "dial" -> if (it.horizontal) 572 to 376 else 304 to 472
            else -> if (it.inline) max(264, n) to 140 else (if (it.clock24) 240 else 304) to 200
        }
        Kind.Card -> n to (it.size2 ?: (n * 0.5875).roundToInt())
        Kind.Box, Kind.BottomSheet -> n to (it.size2 ?: s.h)
        Kind.NavRail -> railWidth(it) to (it.size2 ?: s.h)
        else -> s.w to s.h
    }
}

/**
 * Which parts take a dragged size and which size their own text. A handle is only offered where
 * moving it changes something.
 */
fun resizeWidthHonoured(k: Kind): Boolean = when (k) {
    Kind.Text, Kind.Chip, Kind.ExtendedFab, Kind.Checkbox, Kind.Radio -> false
    else -> true
}

fun resizeHeightHonoured(k: Kind): Boolean = k in setOf(
    Kind.Card, Kind.Box, Kind.BottomSheet, Kind.NavRail, Kind.Image, Kind.Camera, Kind.Map, Kind.Carousel,
)

fun isWideRail(it: Item) = it.railExpanded != null || it.railModal == true
fun railWidth(it: Item): Int = if (it.railExpanded == true) RAIL_EXPANDED_W else if (isWideRail(it)) RAIL_COLLAPSED_W else RAIL_W
fun railLayoutWidth(it: Item): Int = if (it.railModal == true) RAIL_COLLAPSED_W else railWidth(it)

/** corners for a part standing on its own, following the shape scale */
fun baseRadii(it: Item, theme: Theme): Radii {
    val s = spec(it.kind)
    return when (it.kind) {
        Kind.Button -> Radii.uniform(scaleR(buttonHeightOf(it) / 2, theme.shape))
        Kind.IconButton -> {
            val d = it.size ?: H
            Radii.uniform(scaleR(d / 2, theme.shape))
        }
        Kind.Fab -> Radii.uniform(scaleR(fabCornerRadius(it.size ?: 56), theme.shape))
        Kind.ExtendedFab -> Radii.uniform(scaleR(fabCornerRadius(extendedFabHeight(it)), theme.shape))
        Kind.Chip -> Radii.uniform(scaleR(chipHeightOf(it) / 2, theme.shape))
        Kind.SplitButton -> Radii.uniform(scaleR(buttonHeightOf(it) / 2, theme.shape))
        Kind.TopAppBar, Kind.BottomNav, Kind.NavRail, Kind.Tabs, Kind.Divider, Kind.Text -> Radii.uniform(0)
        Kind.Box, Kind.BottomSheet -> {
            val rt = scaleR(it.radiusTop ?: s.radius, theme.shape)
            val rb = scaleR(it.radiusBottom ?: s.radius, theme.shape)
            Radii(rt, rt, rb, rb)
        }
        else -> Radii.uniform(scaleR(it.radiusTop ?: s.radius, theme.shape))
    }
}

fun isFab(k: Kind) = k == Kind.Fab || k == Kind.ExtendedFab
fun isTop(k: Kind) = k == Kind.TopAppBar || k == Kind.Tabs
fun isBottomBar(k: Kind) = k == Kind.BottomNav || k == Kind.BottomSheet
fun isFloatingBottom(k: Kind) = k == Kind.Toolbar || k == Kind.Snackbar
fun isOverlay(k: Kind) = k == Kind.Dialog

fun connectAxisOf(it: Item): ShapeAxis? = spec(it.kind).connectAxis

fun canJoin(a: Item, b: Item): Boolean =
    a.kind == b.kind && spec(a.kind).connectAxis != null && a.variant == b.variant
