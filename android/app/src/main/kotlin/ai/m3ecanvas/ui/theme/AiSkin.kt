package ai.m3ecanvas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * The assistant's palette: the same names the code editor uses, but read from the app theme, so the
 * conversation follows the light and the dark mode like every other screen. The editor keeps
 * [EditorSkin] and is untouched.
 */
object AiSkin {
    val page: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background
    val bar: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainerLow
    val ink: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface
    val muted: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val accent: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary
    val active: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primaryContainer
    val line: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant

    /* code fences keep their hues, lifted for the dark so a keyword still reads */
    val keyword: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary
    val string: Color @Composable @ReadOnlyComposable get() = Color(0xFF2E7D4F)
    val number: Color @Composable @ReadOnlyComposable get() = Color(0xFFB25E00)
    val comment: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val annotation: Color @Composable @ReadOnlyComposable get() = Color(0xFF00718C)
    val tag: Color @Composable @ReadOnlyComposable get() = Color(0xFF8A4BB0)
}
