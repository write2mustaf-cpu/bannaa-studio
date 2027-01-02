package ai.m3ecanvas.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.Palette
import ai.m3ecanvas.core.Palettes
import ai.m3ecanvas.data.AppSettings
import ai.m3ecanvas.core.Theme
import ai.m3ecanvas.core.contrastOf
import ai.m3ecanvas.core.paletteOf
import ai.m3ecanvas.ui.screens.AiChatScreen
import ai.m3ecanvas.ui.screens.BuildScreen
import ai.m3ecanvas.ui.screens.LibrariesScreen
import ai.m3ecanvas.ui.screens.LibraryScreen
import ai.m3ecanvas.ui.screens.CodeEditorScreen
import ai.m3ecanvas.ui.screens.DesignerScreen
import ai.m3ecanvas.ui.screens.PreviewScreen
import ai.m3ecanvas.ui.screens.ProjectsScreen
import ai.m3ecanvas.ui.screens.SettingsScreen
import ai.m3ecanvas.ui.screens.WelcomeScreen
import ai.m3ecanvas.ui.theme.M3ETheme
import kotlinx.coroutines.delay

/** the brightness the interface is drawn in: the settings first, then the project, then the phone */
@Composable
fun resolvedDark(settings: AppSettings, doc: Doc?): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (settings.darkMode) {
        "dark" -> true
        "light" -> false
        else -> if (doc != null && !doc.themeOrDefault.bothModes) doc.themeOrDefault.dark else systemDark
    }
}

/**
 * The palette every screen, sheet, bar and icon is drawn in. The settings own it and the project's
 * theme only supplies the axes the settings do not carry, so a swatch can never show a tick while
 * the interface keeps another colour.
 */
fun resolvedPalette(settings: AppSettings, doc: Doc?, dark: Boolean): Palette =
    paletteOf(
        settings.themePaletteKey,
        doc?.customPalette,
        (doc?.themeOrDefault ?: Theme.DEFAULT).copy(
            dark = dark,
            bothModes = settings.darkMode == "system",
            contrast = contrastOf(settings.contrast),
        ),
    )

@Composable
fun App(model: AppModel) {
    val docTheme = model.doc?.themeOrDefault ?: Theme.DEFAULT
    val dark = resolvedDark(model.settings, model.doc)
    val palette = resolvedPalette(model.settings, model.doc, dark)
    val direction = if (model.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        M3ETheme(
            palette = palette,
            documentTheme = docTheme,
            appLang = model.lang,
            dark = dark,
            dynamicColor = model.settings.dynamicColor,
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                // One place handles the window insets for every screen: nothing is drawn under the
                // status bar, the navigation bar, a cutout or the keyboard. Screens below must not
                // add their own.
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    /* every change of screen arrives with the same short, quiet motion */
                    AnimatedContent(
                        targetState = model.route,
                        transitionSpec = {
                            (
                                fadeIn(tween(ai.m3ecanvas.ui.theme.Timings.standard, easing = ai.m3ecanvas.ui.theme.AppEase)) +
                                    scaleIn(
                                        initialScale = 0.98f,
                                        animationSpec = tween(ai.m3ecanvas.ui.theme.Timings.standard, easing = ai.m3ecanvas.ui.theme.AppEase),
                                    )
                                ).togetherWith(fadeOut(tween(ai.m3ecanvas.ui.theme.Timings.press)))
                        },
                        label = "route",
                    ) { route ->
                        when (route) {
                            Route.Welcome -> WelcomeScreen(model)
                            Route.Projects -> ProjectsScreen(model)
                            Route.Designer -> if (model.doc != null) DesignerScreen(model) else ProjectsScreen(model)
                            Route.Preview -> if (model.doc != null) PreviewScreen(model) else ProjectsScreen(model)
                            Route.ProjectKind -> ai.m3ecanvas.ui.screens.ProjectKindScreen(model)
                            Route.Console -> ai.m3ecanvas.ui.screens.ConsoleScreen(model)
                            Route.Code -> CodeEditorScreen(model)
                            Route.Settings -> SettingsScreen(model)
                            Route.Build -> BuildScreen(model)
                            Route.Libraries -> LibrariesScreen(model)
                            Route.Library -> LibraryScreen(model)
                            Route.AiChat -> AiChatScreen(model)
                        }
                    }
                    model.notice?.let { text ->
                        LaunchedEffect(text) {
                            delay(2600)
                            if (model.notice == text) model.notice = null
                        }
                        Snackbar(
                            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                            shape = ai.m3ecanvas.ui.theme.Radii.tile,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        ) { androidx.compose.material3.Text(text) }
                    }
                }
            }
        }
    }
}
