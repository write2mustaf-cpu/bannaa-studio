package ai.m3ecanvas.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.resolvedDark
import ai.m3ecanvas.ui.resolvedPalette

/**
 * The colour behind Compose and the polarity of the system bars, both taken from the palette the
 * settings resolve to. Without this the window shows the fixed background from the XML theme for a
 * frame — a white flash in dark mode and a purple flash in every other palette — and the status bar
 * icons keep the light-mode polarity in dark mode.
 */
@Composable
internal fun WindowChrome(model: AppModel) {
    val view = LocalView.current
    val dark = resolvedDark(model.settings, model.doc)
    val palette = resolvedPalette(model.settings, model.doc, dark)
    val surface = palette.surface.toColor()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.setBackgroundDrawable(ColorDrawable(surface.toArgb()))
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}
