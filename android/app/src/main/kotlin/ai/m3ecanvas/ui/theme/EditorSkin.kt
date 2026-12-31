package ai.m3ecanvas.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The code editor and the assistant wear the same fixed skin: a white page with the rhythm of a dark
 * editor — flat bars, one accent, hairlines instead of shadows. It is fixed on purpose, so the two
 * screens look the same whatever theme the project carries.
 */
object EditorSkin {
    val page = Color(0xFFFFFFFF)
    val bar = Color(0xFFF7F2FA)
    val ink = Color(0xFF1D1B20)
    val muted = Color(0xFF6B6870)
    val accent = Color(0xFF6750A4)
    val active = Color(0xFFE8DEF8)
    val line = Color(0xFFE6E0E9)

    /* syntax, chosen for contrast on white rather than for colourfulness */
    val keyword = Color(0xFF6750A4)
    val string = Color(0xFF1E6B3A)
    val number = Color(0xFF9A4A00)
    val comment = Color(0xFF6B6870)
    val annotation = Color(0xFF00629B)
    val tag = Color(0xFF7A3E9D)

    /* the two layers behind the text */
    val currentLine = Color(0xFFF3EEFA)
    val guide = Color(0xFFEDE7F6)
    val match = Color(0x2E6750A4)
    val activeMatch = Color(0x596750A4)

    val codeSize = 13f
    val codeLine = 20f
}
