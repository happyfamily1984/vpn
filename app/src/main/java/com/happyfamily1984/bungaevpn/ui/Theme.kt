package com.happyfamily1984.bungaevpn.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object C {
    val Bg = Color(0xFF0B0D2E)
    val BgTop = Color(0xFF14175A)
    val Card = Color(0xFF1A1C56)
    val CardHi = Color(0xFF23266E)
    val Line = Color(0x33A9B2FF)
    val Fg = Color(0xFFF2F3FF)
    val Muted = Color(0xFF9CA3D9)
    val Purple = Color(0xFF7B4DFF)
    val Violet = Color(0xFFA77BFF)
    val Blue = Color(0xFF3D6BFF)
    val Cyan = Color(0xFF4FD1FF)
    val Green = Color(0xFF3FE0A0)
    val Bolt = Color(0xFFFFC83D)
    val Red = Color(0xFFFF6B7A)

    val accent = Brush.horizontalGradient(listOf(Purple, Blue))
    val screen = Brush.verticalGradient(listOf(BgTop, Bg, Color(0xFF0A0B28)))
}

@Composable
fun BungaeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Purple,
            secondary = C.Blue,
            background = C.Bg,
            surface = C.Card,
            onSurface = C.Fg,
            onBackground = C.Fg,
        ),
        content = content,
    )
}
