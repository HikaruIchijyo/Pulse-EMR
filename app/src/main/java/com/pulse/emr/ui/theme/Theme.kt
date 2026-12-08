package com.pulse.emr.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.pulse.emr.data.Accent
import com.pulse.emr.data.ThemeMode

@Composable
fun PulseTheme(mode: ThemeMode, accent: Accent, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Amoled -> true
    }
    val accentDark = when (accent) {
        Accent.Teal -> Color(0xFF2DD4BF)
        Accent.Seafoam -> Color(0xFF6EE7B7)
        Accent.Indigo -> Color(0xFF818CF8)
        Accent.Rose -> Color(0xFFFB7185)
        Accent.Graphite -> Color(0xFFA8B3B3)
    }
    val accentLight = when (accent) {
        Accent.Teal -> Color(0xFF0F9488)
        Accent.Seafoam -> Color(0xFF047857)
        Accent.Indigo -> Color(0xFF4338CA)
        Accent.Rose -> Color(0xFFBE123C)
        Accent.Graphite -> Color(0xFF475555)
    }
    val scheme = if (dark) {
        val amoled = mode == ThemeMode.Amoled
        darkColorScheme(
            primary = accentDark, onPrimary = Color(0xFF04201C),
            primaryContainer = accentDark.copy(alpha = 0.18f),
            onPrimaryContainer = accentDark,
            background = if (amoled) Color(0xFF000000) else Color(0xFF0D1516),
            surface = if (amoled) Color(0xFF000000) else Color(0xFF0D1516),
            surfaceContainerLowest = if (amoled) Color(0xFF0A0D0D) else Color(0xFF0A1213),
            surfaceContainerLow = if (amoled) Color(0xFF131717) else Color(0xFF141D1E),
            surfaceContainer = if (amoled) Color(0xFF1A1F1F) else Color(0xFF182223),
            surfaceContainerHigh = if (amoled) Color(0xFF232828) else Color(0xFF202C2D),
            surfaceContainerHighest = if (amoled) Color(0xFF2C3232) else Color(0xFF283536),
            onSurface = Color(0xFFE8F3F2), onSurfaceVariant = Color(0xFF9AB3B1),
            outlineVariant = if (amoled) Color(0xFF2A3232) else Color(0xFF263334),
            error = Color(0xFFFB7185)
        )
    } else {
        lightColorScheme(
            primary = accentLight, onPrimary = Color.White,
            primaryContainer = accentLight.copy(alpha = 0.12f),
            onPrimaryContainer = accentLight,
            background = Color(0xFFEEF5F4), surface = Color(0xFFEEF5F4),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7FAFA),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFE8F1F0),
            surfaceContainerHighest = Color(0xFFDDEAE9),
            onSurface = Color(0xFF0C2826), onSurfaceVariant = Color(0xFF587471),
            outlineVariant = Color(0xFFE0EAE9), error = Color(0xFFBE123C)
        )
    }
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
