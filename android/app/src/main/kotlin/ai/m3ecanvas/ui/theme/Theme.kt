package ai.m3ecanvas.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.core.ColorScience
import ai.m3ecanvas.core.FontKey
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.core.MotionScheme
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.ShapeScale
import ai.m3ecanvas.core.Strings
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.stringsOf

val LocalStrings: ProvidableCompositionLocal<Strings> = staticCompositionLocalOf { stringsOf(Lang.En) }
val LocalLang: ProvidableCompositionLocal<Lang> = staticCompositionLocalOf { Lang.En }
val LocalPalette: ProvidableCompositionLocal<Palette> = staticCompositionLocalOf { ai.m3ecanvas.core.Palettes.PURPLE }
val LocalDocTheme: ProvidableCompositionLocal<Theme> = staticCompositionLocalOf { Theme.DEFAULT }

/** motion, as the document's motion axis sets it: a standard easing curve or an expressive spring */
class Motion(val scheme: MotionScheme) {
    val ease = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> spec(): FiniteAnimationSpec<T> = when (scheme) {
        MotionScheme.Expressive -> spring(dampingRatio = 0.62f, stiffness = 520f, visibilityThreshold = null)
        MotionScheme.Standard -> tween(280, easing = ease)
    }

    fun <T> offsetSpec(): FiniteAnimationSpec<IntOffset> = when (scheme) {
        MotionScheme.Expressive -> spring(dampingRatio = 0.6f, stiffness = 480f)
        MotionScheme.Standard -> tween(320, easing = ease)
    }

    fun <T> gentle(): FiniteAnimationSpec<T> = when (scheme) {
        MotionScheme.Expressive -> spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
        MotionScheme.Standard -> tween(420, easing = ease)
    }
}

val LocalMotion: ProvidableCompositionLocal<Motion> = compositionLocalOf { Motion(MotionScheme.Standard) }

fun String.toColor(): Color {
    val hex = removePrefix("#")
    val v = hex.toLongOrNull(16) ?: return Color.Unspecified
    return if (hex.length == 8) Color(v) else Color(0xFF000000L or v)
}

fun colorSchemeOf(p: Palette, dark: Boolean): ColorScheme {
    fun c(hex: String) = hex.toColor()
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c(p.primary),
        onPrimary = c(p.onPrimary),
        primaryContainer = c(p.primaryContainer),
        onPrimaryContainer = c(p.onPrimaryContainer),
        inversePrimary = c(p.inversePrimary),
        secondary = c(p.secondary),
        onSecondary = c(ColorScience.onColorFor(p.secondary)),
        secondaryContainer = c(p.secondaryContainer),
        onSecondaryContainer = c(p.onSecondaryContainer),
        tertiary = c(p.inversePrimary),
        onTertiary = c(ColorScience.onColorFor(p.inversePrimary)),
        tertiaryContainer = c(p.tertiaryContainer),
        onTertiaryContainer = c(p.onTertiaryContainer),
        background = c(p.surface),
        onBackground = c(p.onSurface),
        surface = c(p.surface),
        onSurface = c(p.onSurface),
        surfaceVariant = c(p.surfaceContainerHighest),
        onSurfaceVariant = c(p.onSurfaceVariant),
        surfaceTint = c(p.primary),
        inverseSurface = c(p.inverseSurface),
        inverseOnSurface = c(p.inverseOnSurface),
        error = c(p.error),
        onError = c(p.onError),
        errorContainer = c(p.errorContainer),
        onErrorContainer = c(p.onErrorContainer),
        outline = c(p.outline),
        outlineVariant = c(p.outlineVariant),
        scrim = Color(0xFF000000),
        surfaceBright = c(p.surfaceContainerHighest),
        surfaceDim = c(p.surfaceContainer),
        surfaceContainer = c(p.surfaceContainer),
        surfaceContainerHigh = c(p.surfaceContainerHigh),
        surfaceContainerHighest = c(p.surfaceContainerHighest),
        surfaceContainerLow = c(p.surfaceContainerLow),
        surfaceContainerLowest = c(p.surface),
    )
}

fun shapesOf(scale: ShapeScale): Shapes {
    fun r(v: Int) = RoundedCornerShape(((v * when (scale) {
        ShapeScale.Square -> 0.45
        ShapeScale.Full -> 1.45
        ShapeScale.Rounded -> 1.0
    })).toInt().dp)
    return Shapes(
        extraSmall = r(4), small = r(8), medium = r(12), large = r(16), extraLarge = r(28),
    )
}

fun typographyOf(font: FontKey, emphasized: Boolean): Typography {
    val family = when (font) {
        FontKey.RobotoSerif -> FontFamily.Serif
        FontKey.System -> FontFamily.Default
        FontKey.WorkSans -> BundledFamilies.WorkSans
        FontKey.Lora -> BundledFamilies.Lora
        FontKey.CrimsonPro -> BundledFamilies.CrimsonPro
        FontKey.Bricolage -> BundledFamilies.Bricolage
        FontKey.JetBrainsMono -> BundledFamilies.JetBrainsMono
        FontKey.RedHatMono -> BundledFamilies.RedHatMono
        FontKey.BigShoulders -> BundledFamilies.BigShoulders
        FontKey.PlexSerif -> BundledFamilies.PlexSerif
        FontKey.DMMono -> BundledFamilies.DMMono
        FontKey.GeistMono -> BundledFamilies.GeistMono
        FontKey.PlexMono -> BundledFamilies.PlexMono
        FontKey.InstrumentSans -> BundledFamilies.InstrumentSans
        FontKey.Outfit -> BundledFamilies.Outfit
        FontKey.Jura -> BundledFamilies.Jura
        FontKey.Gloock -> BundledFamilies.Gloock
        FontKey.YoungSerif -> BundledFamilies.YoungSerif
        FontKey.LibreBaskerville -> BundledFamilies.LibreBaskerville
        FontKey.Italiana -> BundledFamilies.Italiana
        FontKey.PoiretOne -> BundledFamilies.PoiretOne
        FontKey.SmoochSans -> BundledFamilies.SmoochSans
        FontKey.Tektur -> BundledFamilies.Tektur
        else -> FontFamily.SansSerif
    }
    val t = Typography()
    val heavy = if (emphasized) 100 else 0
    fun fontWeight(base: FontWeight) = if (emphasized) {
        when (base) {
            FontWeight.Normal -> FontWeight.Medium
            FontWeight.Medium -> FontWeight.SemiBold
            FontWeight.SemiBold -> FontWeight.Bold
            else -> base
        }
    } else base
    return t.copy(
        displayLarge = t.displayLarge.copy(fontFamily = family, fontWeight = fontWeight(t.displayLarge.fontWeight ?: FontWeight.Normal)),
        displayMedium = t.displayMedium.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        displaySmall = t.displaySmall.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        headlineLarge = t.headlineLarge.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        headlineMedium = t.headlineMedium.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        headlineSmall = t.headlineSmall.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        titleLarge = t.titleLarge.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Medium)),
        titleMedium = t.titleMedium.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Medium)),
        titleSmall = t.titleSmall.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Medium)),
        bodyLarge = t.bodyLarge.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        bodyMedium = t.bodyMedium.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        bodySmall = t.bodySmall.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Normal)),
        labelLarge = t.labelLarge.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Medium)),
        labelMedium = t.labelMedium.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Medium)),
        labelSmall = t.labelSmall.copy(fontFamily = family, fontWeight = fontWeight(FontWeight.Medium)),
    ).let { if (heavy > 0) it else it }
}

/**
 * The app's theme. `documentTheme` is the design's own theme axis, `appDark` the brightness
 * the interface itself uses (the app follows the system while the document asks for both modes).
 */
@Composable
fun M3ETheme(
    palette: Palette,
    documentTheme: Theme,
    appLang: Lang,
    dark: Boolean,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = if (dynamicColor && android.os.Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        colorSchemeOf(palette, dark)
    }
    val strings = stringsOf(appLang)
    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLang provides appLang,
        LocalPalette provides palette,
        LocalDocTheme provides documentTheme,
        LocalMotion provides Motion(documentTheme.motion),
    ) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = shapesOf(documentTheme.shape),
            typography = typographyOf(documentTheme.font, documentTheme.emphasized),
            content = content,
        )
    }
}
