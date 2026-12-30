package ai.m3ecanvas.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The exact scheme generator the web canvas uses (lib/color.ts): one seed colour becomes a
 * light / dark scheme by placing each role at a fixed CIE L* tone with a role-specific chroma,
 * reducing chroma until it fits sRGB. Ported line by line so a palette generated here matches
 * the one the browser draws.
 */
object ColorScience {

    data class Lab(val l: Double, val a: Double, val b: Double)
    data class Lch(val l: Double, val c: Double, val h: Double)

    private fun clamp01(v: Double) = min(1.0, max(0.0, v))

    fun hexToRgb(hex: String): Triple<Int, Int, Int>? {
        val m = Regex("^#?([0-9a-fA-F]{6})$").find(hex.trim()) ?: return null
        val n = m.groupValues[1].toInt(16)
        return Triple((n shr 16) and 255, (n shr 8) and 255, n and 255)
    }

    fun rgbToHex(r: Double, g: Double, b: Double): String {
        fun part(v: Double) = (clamp01(v / 255) * 255).roundToInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(part(r), part(g), part(b))
    }

    private fun lin(c: Double): Double {
        val v = c / 255.0
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun gam(v: Double) = if (v <= 0.0031308) 12.92 * v else 1.055 * v.pow(1 / 2.4) - 0.055

    private val WHITE = doubleArrayOf(0.95047, 1.0, 1.08883)
    private fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
    private fun fInv(t: Double) = if (t > 0.2069) t * t * t else (t - 16.0 / 116) / 7.787

    fun rgbToLab(r: Double, g: Double, b: Double): Lab {
        val rr = lin(r)
        val gg = lin(g)
        val bb = lin(b)
        val x = (rr * 0.4124 + gg * 0.3576 + bb * 0.1805) / WHITE[0]
        val y = (rr * 0.2126 + gg * 0.7152 + bb * 0.0722) / WHITE[1]
        val z = (rr * 0.0193 + gg * 0.1192 + bb * 0.9505) / WHITE[2]
        val fx = f(x)
        val fy = f(y)
        val fz = f(z)
        return Lab(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun labToRgb(lab: Lab): Triple<Double, Double, Double>? {
        val fy = (lab.l + 16) / 116
        val fx = lab.a / 500 + fy
        val fz = fy - lab.b / 200
        val x = fInv(fx) * WHITE[0]
        val y = fInv(fy) * WHITE[1]
        val z = fInv(fz) * WHITE[2]
        val r = x * 3.2406 + y * -1.5372 + z * -0.4986
        val g = x * -0.9689 + y * 1.8758 + z * 0.0415
        val b = x * 0.0557 + y * -0.204 + z * 1.057
        val out = doubleArrayOf(gam(r), gam(g), gam(b))
        if (out.any { it < -0.002 || it > 1.002 }) return null
        /* the rest of this file speaks 0..255: a 0..1 triple would round every tone down to black */
        return Triple(out[0] * 255.0, out[1] * 255.0, out[2] * 255.0)
    }

    fun labToLch(lab: Lab): Lch {
        val c = hypot(lab.a, lab.b)
        var h = atan2(lab.b, lab.a) * 180 / Math.PI
        if (h < 0) h += 360.0
        return Lch(lab.l, c, h)
    }

    fun tone(l: Double, c0: Double, h: Double): String {
        val rad = h * Math.PI / 180
        var c = c0
        repeat(40) {
            val rgb = labToRgb(Lab(l, c * cos(rad), c * sin(rad)))
            if (rgb != null) return rgbToHex(rgb.first, rgb.second, rgb.third)
            c *= 0.88
        }
        val rgb = labToRgb(Lab(l, 0.0, 0.0)) ?: Triple(128.0, 128.0, 128.0)
        return rgbToHex(rgb.first, rgb.second, rgb.third)
    }

    enum class Contrast { Standard, Medium, High }

    private class Tones {
        var primary = 40.0; var onPrimary = 100.0; var primaryContainer = 90.0; var onPrimaryContainer = 10.0
        var inversePrimary = 80.0; var secondary = 40.0; var secondaryContainer = 90.0
        var onSecondaryContainer = 10.0; var tertiaryContainer = 90.0; var onTertiaryContainer = 10.0
        var surface = 98.0; var surfaceContainerLow = 96.0; var surfaceContainer = 94.0
        var surfaceContainerHigh = 92.0; var surfaceContainerHighest = 90.0; var onSurface = 10.0
        var onSurfaceVariant = 30.0; var outline = 50.0; var outlineVariant = 80.0
        var inverseSurface = 20.0; var inverseOnSurface = 95.0
    }

    private fun tonesFor(dark: Boolean, contrast: Contrast): Tones {
        val t = Tones()
        if (dark) {
            t.primary = 80.0; t.onPrimary = 20.0; t.primaryContainer = 30.0; t.onPrimaryContainer = 90.0
            t.inversePrimary = 40.0; t.secondary = 80.0; t.secondaryContainer = 30.0; t.onSecondaryContainer = 90.0
            t.tertiaryContainer = 30.0; t.onTertiaryContainer = 90.0
            t.surface = 6.0; t.surfaceContainerLow = 10.0; t.surfaceContainer = 12.0; t.surfaceContainerHigh = 17.0
            t.surfaceContainerHighest = 22.0; t.onSurface = 90.0; t.onSurfaceVariant = 80.0; t.outline = 60.0
            t.outlineVariant = 30.0; t.inverseSurface = 90.0; t.inverseOnSurface = 20.0
        }
        when (contrast) {
            Contrast.Medium -> {
                t.secondary = if (dark) 85.0 else 30.0
                if (dark) {
                    t.primary = 85.0; t.onPrimaryContainer = 95.0; t.onSecondaryContainer = 95.0
                    t.onTertiaryContainer = 95.0; t.onSurfaceVariant = 85.0; t.outline = 70.0; t.outlineVariant = 50.0
                } else {
                    t.primary = 30.0; t.onPrimaryContainer = 20.0; t.onSecondaryContainer = 20.0
                    t.onTertiaryContainer = 20.0; t.onSurfaceVariant = 25.0; t.outline = 40.0; t.outlineVariant = 65.0
                }
            }
            Contrast.High -> {
                t.secondary = if (dark) 95.0 else 20.0
                if (dark) {
                    t.primary = 95.0; t.onPrimary = 0.0; t.primaryContainer = 80.0; t.onPrimaryContainer = 0.0
                    t.secondaryContainer = 80.0; t.onSecondaryContainer = 0.0; t.tertiaryContainer = 80.0
                    t.onTertiaryContainer = 0.0; t.onSurface = 100.0; t.onSurfaceVariant = 95.0; t.outline = 90.0
                    t.outlineVariant = 90.0
                } else {
                    t.primary = 20.0; t.primaryContainer = 30.0; t.onPrimaryContainer = 100.0
                    t.secondaryContainer = 30.0; t.onSecondaryContainer = 100.0; t.tertiaryContainer = 30.0
                    t.onTertiaryContainer = 100.0; t.onSurface = 0.0; t.onSurfaceVariant = 10.0; t.outline = 20.0
                    t.outlineVariant = 20.0
                }
            }
            Contrast.Standard -> Unit
        }
        return t
    }

    data class SchemeOptions(val dark: Boolean = false, val contrast: Contrast = Contrast.Standard, val keepChroma: Boolean = false)

    fun schemeFromSeed(seedHex: String, label: String = "Custom", opts: SchemeOptions = SchemeOptions()): Palette {
        val parsed = hexToRgb(seedHex)
        val rgb = parsed ?: Triple(103, 80, 164)
        val lch = labToLch(rgbToLab(rgb.first.toDouble(), rgb.second.toDouble(), rgb.third.toDouble()))
        val h = lch.h
        val primaryC = if (opts.keepChroma) min(lch.c, 60.0) else max(36.0, min(lch.c, 60.0))
        val secondaryC = primaryC / 3
        val tertiaryH = (h + 60) % 360
        val tertiaryC = primaryC / 2
        val neutralC = 3.0
        val neutralVarC = 7.0
        fun p(l: Double) = tone(l, primaryC, h)
        fun s(l: Double) = tone(l, secondaryC, h)
        fun ter(l: Double) = tone(l, tertiaryC, tertiaryH)
        fun n(l: Double) = tone(l, neutralC, h)
        fun nv(l: Double) = tone(l, neutralVarC, h)
        val k = tonesFor(opts.dark, opts.contrast)
        val err = if (opts.dark) {
            listOf("#F2B8B5", "#601410", "#8C1D18", "#F9DEDC")
        } else {
            listOf("#B3261E", "#FFFFFF", "#F9DEDC", "#410E0B")
        }
        return Palette(
            key = "custom",
            label = label,
            seed = if (parsed != null) rgbToHex(rgb.first.toDouble(), rgb.second.toDouble(), rgb.third.toDouble()) else seedHex.uppercase(),
            primary = p(k.primary), onPrimary = p(k.onPrimary), primaryContainer = p(k.primaryContainer),
            onPrimaryContainer = p(k.onPrimaryContainer), inversePrimary = p(k.inversePrimary),
            secondary = s(k.secondary), secondaryContainer = s(k.secondaryContainer),
            onSecondaryContainer = s(k.onSecondaryContainer), tertiaryContainer = ter(k.tertiaryContainer),
            onTertiaryContainer = ter(k.onTertiaryContainer), surface = n(k.surface),
            surfaceContainerLow = n(k.surfaceContainerLow), surfaceContainer = n(k.surfaceContainer),
            surfaceContainerHigh = n(k.surfaceContainerHigh), surfaceContainerHighest = n(k.surfaceContainerHighest),
            onSurface = n(k.onSurface), onSurfaceVariant = nv(k.onSurfaceVariant), outline = nv(k.outline),
            outlineVariant = nv(k.outlineVariant), inverseSurface = n(k.inverseSurface),
            inverseOnSurface = n(k.inverseOnSurface), error = err[0], onError = err[1],
            errorContainer = err[2], onErrorContainer = err[3],
        )
    }

    /** readable text colour for an arbitrary background: the same hue at tone 10 or 100 */
    fun onColorFor(hex: String): String {
        val rgb = hexToRgb(hex) ?: return "#000000"
        val lch = labToLch(rgbToLab(rgb.first.toDouble(), rgb.second.toDouble(), rgb.third.toDouble()))
        return if (lch.l > 60) tone(10.0, min(lch.c, 30.0), lch.h) else tone(100.0, 0.0, lch.h)
    }

    fun isHex(v: String) = Regex("^#[0-9a-fA-F]{6}$").matches(v.trim())

    fun luminance(hex: String): Double {
        val rgbt = hexToRgb(hex) ?: Triple(0, 0, 0)
        val r = lin(rgbt.first.toDouble()); val g = lin(rgbt.second.toDouble()); val b = lin(rgbt.third.toDouble())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun isLightColor(hex: String) = luminance(hex) > 0.35

    fun contrastRatio(a: String, b: String): Double {
        val x = luminance(a); val y = luminance(b)
        return (max(x, y) + 0.05) / (min(x, y) + 0.05)
    }

    /** the rail's selected label is the secondary colour only where it stays readable */
    fun railSelectedLabelColor(p: Palette, expanded: Boolean): String {
        val background = if (expanded) p.secondaryContainer else p.surfaceContainer
        return if (contrastRatio(p.secondary, background) >= 4.5) p.secondary
        else if (expanded) p.onSecondaryContainer else p.onSurface
    }

    fun argb(hex: String): Long {
        val rgb = hexToRgb(hex) ?: return 0xFF000000L
        val a = 0xFFL
        return (a shl 24) or (rgb.first.toLong() shl 16) or (rgb.second.toLong() shl 8) or rgb.third.toLong()
    }

    fun distance(a: String, b: String): Double {
        val x = hexToRgb(a) ?: return 0.0
        val y = hexToRgb(b) ?: return 0.0
        return abs(x.first - y.first) + abs(x.second - y.second) + abs(x.third - y.third).toDouble()
    }
}
