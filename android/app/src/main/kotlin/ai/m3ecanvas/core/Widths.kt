package ai.m3ecanvas.core

import kotlin.math.ceil

/* The widths of content-sized parts, worked out without drawing them: the part's own padding,
 * its icon, its gaps, and its words at their size. The glyph advances are the small table the
 * web editor's prompt-side estimator uses, which lands within a few percent of a real line. */

private fun advance(ch: Char): Double {
    val code = ch.code
    if (code in 0x1100..0x11FF) return 1.0
    if (ch == ' ') return 0.25
    if ("ijl.,:;'|!".contains(ch)) return 0.25
    if ("ftrI()[]-\"/\\".contains(ch)) return 0.34
    if (ch == 'm' || ch == 'M' || ch == 'W' || ch == '@') return 0.88
    if (ch == 'w') return 0.76
    if (ch in '0'..'9') return 0.55
    if (ch in 'A'..'Z') return 0.62
    if (ch in 'a'..'z') return 0.52
    /* Arabic runs a little narrower than the Latin table's default */
    if (code in 0x0600..0x06FF) return 0.48
    return 0.55
}

fun textWidth(text: String, fontSize: Int, weight: Int = 400, letterSpacing: Double = 0.0): Int {
    var ems = 0.0
    var glyphs = 0
    for (ch in text) { ems += advance(ch); glyphs++ }
    val heavier = when {
        weight >= 800 -> 1.07
        weight >= 700 -> 1.05
        weight >= 600 -> 1.035
        weight >= 500 -> 1.02
        else -> 1.0
    }
    return (ems * fontSize * heavier + glyphs * letterSpacing).toInt()
}

private fun oneLine(t: String) = t.replace(Regex("\\s+"), " ").trim()

val MEASURED = listOf(
    Kind.Button, Kind.ExtendedFab, Kind.Chip, Kind.Switch, Kind.Checkbox, Kind.Text, Kind.SplitButton,
    Kind.Radio, Kind.FabMenu,
)

fun isMeasured(it: Item) = (it.kind in MEASURED && !((it.kind == Kind.Switch || it.kind == Kind.Button) && it.size != null))

fun estimatedWidth(it: Item, emphasized: Boolean = false): Int? {
    if (!isMeasured(it)) return null
    val label = oneLine(it.label)
    val hasLabel = label.isNotEmpty()
    val border = if (it.variant == Variant.Outlined && it.kind in listOf(Kind.Button, Kind.Chip, Kind.ExtendedFab)) 2 else 0
    fun w(normal: Int, strong: Int) = if (emphasized) strong else normal
    return when (it.kind) {
        Kind.Button -> {
            val m = buttonMetrics(buttonHeightOf(it))
            val padX = if (hasLabel) m.padX else (m.h - m.icon) / 2
            ceil(padX * 2.0 + (if (it.icon != null) m.icon else 0) + (if (it.icon != null && hasLabel) m.gap else 0) + (if (hasLabel) textWidth(label, m.font, w(500, 700), 0.1) else 0) + border).toInt()
        }
        Kind.ExtendedFab -> {
            val m = extendedFabMetrics(extendedFabHeight(it))
            ceil(m.padX * 2.0 + (if (it.icon != null) m.icon else 0) + (if (it.icon != null && hasLabel) m.gap else 0) + (if (hasLabel) textWidth(label, m.font, w(500, 700)) else 0) + border).toInt()
        }
        Kind.Chip -> {
            val m = chipMetrics(chipHeightOf(it))
            val lead = it.checked || it.icon != null
            ceil((if (lead) m.padX - 8 + m.icon + m.gap else m.padX).toDouble() + textWidth(label, m.font, 500) + m.padX + border).toInt()
        }
        Kind.Switch -> ceil((if (hasLabel) textWidth(label, 16) + 14.0 else 0.0) + 52).toInt()
        Kind.Checkbox, Kind.Radio -> ceil(40.0 + if (hasLabel) 4.0 + textWidth(label, 16) + 8 else 0.0).toInt()
        Kind.Text -> {
            val size = it.size ?: 28
            val weight = if (it.bold) w(700, 800) else w(400, if (size >= 22) 600 else 500)
            ceil(textWidth(label.ifEmpty { " " }, size, weight, if (size >= 28) -0.25 else 0.0) + 4.0).toInt()
        }
        Kind.SplitButton -> {
            val m = buttonMetrics(buttonHeightOf(it))
            val padX = if (hasLabel) m.padX else (m.h - m.icon) / 2
            val main = padX * 2.0 + (if (it.icon != null) m.icon else 0) + (if (it.icon != null && hasLabel) m.gap else 0) + (if (hasLabel) textWidth(label, m.font, w(500, 700)) else 0)
            val trailW = m.icon + ((m.padX * 0.6).toInt() * 2)
            ceil(main + SPLIT_GAP + trailW + (if (it.variant == Variant.Outlined) 4 else 0)).toInt()
        }
        Kind.FabMenu -> null
        else -> null
    }
}

/** the width every part of a design that has one comes out at */
fun estimatedWidths(groups: List<Group>, emphasized: Boolean = false): Map<String, Int> {
    val out = mutableMapOf<String, Int>()
    for (g in groups) for (item in g.items) estimatedWidth(item, emphasized)?.let { w -> out[item.id] = w }
    return out
}
