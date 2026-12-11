package com.pulse.emr.ui.theme

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.pulse.emr.data.Accent
import com.pulse.emr.data.ThemeMode
import com.pulse.emr.data.UiStyle

private fun c(v: Long) = Color(v)

@Immutable
data class PulseExtras(
    val stream: Boolean = false,
    val glass: Boolean = true,
    val dockColor: Color = Color.White,
    val dockBorder: Color = Color(0x1A000000),
    val dockElevation: Dp = 14.dp,
    val isDark: Boolean = false,
)

val LocalPulse = staticCompositionLocalOf { PulseExtras() }

val ClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp), extraLarge = RoundedCornerShape(28.dp),
)
val StreamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(32.dp),
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Modern style ground: soft accent glow top-left, violet/cyan glows. */
fun Modifier.streamGlow(primary: Color, base: Color, strength: Float, topPx: Float = 0f): Modifier = drawWithContent {
    drawRect(base)
    val w = size.width; val h = size.height
    drawRect(Brush.radialGradient(listOf(primary.copy(alpha = .42f * strength), primary.copy(alpha = .10f * strength), Color.Transparent), Offset(w * .10f, h * .06f), w * 1.05f))
    drawRect(Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = .30f * strength), Color.Transparent), Offset(w * .95f, h * .30f), w * .95f))
    drawRect(Brush.radialGradient(listOf(Color(0xFF06B6D4).copy(alpha = .22f * strength), Color.Transparent), Offset(w * .25f, h * .95f), w * 1.10f))
    drawRect(Brush.radialGradient(listOf(primary.copy(alpha = .10f * strength), Color.Transparent), Offset(w * .75f, h * .72f), w * .80f))
    drawContent()
    if (topPx > 0f) drawRect(Brush.verticalGradient(listOf(base.copy(alpha = .92f), Color.Transparent), 0f, topPx + 36f), size = Size(size.width, topPx + 36f))
}

@Composable
fun Modifier.pulseGround(): Modifier {
    val cs = MaterialTheme.colorScheme
    val x = LocalPulse.current
    val topPx = with(LocalDensity.current) { 36.dp.toPx() }
    return if (x.stream) this.streamGlow(cs.primary, cs.background, if (x.isDark) 1f else .72f, topPx)
    else this.background(cs.background)
}

private fun classicLight(accent: Accent) = lightColorScheme(
    primary = when (accent) {
        Accent.Teal -> Color(0xFF0F9488)
        Accent.Seafoam -> Color(0xFF047857)
        Accent.Indigo -> Color(0xFF4338CA)
        Accent.Rose -> Color(0xFFBE123C)
        Accent.Graphite -> Color(0xFF475555)
        Accent.Lime -> Color(0xFF4D7C0F)
    },
    onPrimary = Color.White,
    primaryContainer = when (accent) {
        Accent.Teal -> Color(0xFF0F9488)
        Accent.Seafoam -> Color(0xFF047857)
        Accent.Indigo -> Color(0xFF4338CA)
        Accent.Rose -> Color(0xFFBE123C)
        Accent.Graphite -> Color(0xFF475555)
        Accent.Lime -> Color(0xFF4D7C0F)
    }.copy(alpha = 0.12f),
    onPrimaryContainer = when (accent) {
        Accent.Teal -> Color(0xFF0F9488)
        Accent.Seafoam -> Color(0xFF047857)
        Accent.Indigo -> Color(0xFF4338CA)
        Accent.Rose -> Color(0xFFBE123C)
        Accent.Graphite -> Color(0xFF475555)
        Accent.Lime -> Color(0xFF4D7C0F)
    },
    background = Color(0xFFEEF5F4), surface = Color(0xFFEEF5F4),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFE3EEED),
    onSurface = Color(0xFF0C2826), onSurfaceVariant = Color(0xFF587471),
    outlineVariant = Color(0x1A000000), error = Color(0xFFBE123C)
)

private fun classicDark(accent: Accent, amoled: Boolean) = darkColorScheme(
    primary = when (accent) {
        Accent.Teal -> Color(0xFF2DD4BF)
        Accent.Seafoam -> Color(0xFF6EE7B7)
        Accent.Indigo -> Color(0xFF818CF8)
        Accent.Rose -> Color(0xFFFB7185)
        Accent.Graphite -> Color(0xFFA8B3B3)
        Accent.Lime -> Color(0xFFC6F432)
    },
    onPrimary = Color(0xFF04201C),
    primaryContainer = when (accent) {
        Accent.Teal -> Color(0xFF2DD4BF)
        Accent.Seafoam -> Color(0xFF6EE7B7)
        Accent.Indigo -> Color(0xFF818CF8)
        Accent.Rose -> Color(0xFFFB7185)
        Accent.Graphite -> Color(0xFFA8B3B3)
        Accent.Lime -> Color(0xFFC6F432)
    }.copy(alpha = 0.18f),
    onPrimaryContainer = when (accent) {
        Accent.Teal -> Color(0xFF2DD4BF)
        Accent.Seafoam -> Color(0xFF6EE7B7)
        Accent.Indigo -> Color(0xFF818CF8)
        Accent.Rose -> Color(0xFFFB7185)
        Accent.Graphite -> Color(0xFFA8B3B3)
        Accent.Lime -> Color(0xFFC6F432)
    },
    background = if (amoled) Color.Black else Color(0xFF081214),
    surface = if (amoled) Color.Black else Color(0xFF081214),
    surfaceContainer = if (amoled) Color(0xFF0B0F10) else Color(0xFF101C1F),
    surfaceContainerHigh = if (amoled) Color(0xFF15191A) else Color(0xFF172629),
    onSurface = Color(0xFFE8F3F2), onSurfaceVariant = Color(0xFF8BA5A3),
    outlineVariant = Color(0x17FFFFFF), error = Color(0xFFFB7185)
)

private data class AccentPair(val light: Color, val lightContainer: Color, val onLightContainer: Color, val dark: Color, val darkContainer: Color, val onDarkContainer: Color, val darkOnPrimary: Color = Color(0xFF0D1214))
private fun accentPair(accent: Accent): AccentPair = when (accent) {
    Accent.Lime -> AccentPair(c(0xFF4D7C0F), c(0xFFE4F2C4), c(0xFF1F3A05), c(0xFFC6F432), c(0xFF2B3510), c(0xFFE6FA9C), c(0xFF14170A))
    Accent.Teal -> AccentPair(c(0xFF0F766E), c(0xFFD3F0EB), c(0xFF053F3A), c(0xFF2DD4BF), c(0xFF14403F), c(0xFFA8F0E4), c(0xFF04201D))
    Accent.Seafoam -> AccentPair(c(0xFF15803D), c(0xFFD5F0DE), c(0xFF0A3B1D), c(0xFF4ADE80), c(0xFF143A22), c(0xFFD3F8E0))
    Accent.Indigo -> AccentPair(c(0xFF4F46E5), c(0xFFE0E1FB), c(0xFF1B1A5E), c(0xFF818CF8), c(0xFF25264F), c(0xFFE0E3FF))
    Accent.Rose -> AccentPair(c(0xFFBE185D), c(0xFFF9D9E7), c(0xFF4F0A29), c(0xFFF472B6), c(0xFF4D1733), c(0xFFFFD9EA))
    Accent.Graphite -> AccentPair(c(0xFF475569), c(0xFFE2E8F0), c(0xFF1E293B), c(0xFF94A3B8), c(0xFF243041), c(0xFFE2E8F0))
}

private fun streamLight(accent: Accent): ColorScheme {
    val a = accentPair(accent)
    return lightColorScheme(
        primary = a.light, onPrimary = Color.White, primaryContainer = a.lightContainer, onPrimaryContainer = a.onLightContainer,
        secondary = c(0xFF5E6358), onSecondary = Color.White,
        background = c(0xFFF5F1E8), onBackground = c(0xFF14150F), surface = c(0xFFF5F1E8), onSurface = c(0xFF14150F),
        surfaceVariant = c(0xFFECE7DA), onSurfaceVariant = c(0xFF6B6D62), outline = c(0xFF8D8F82), outlineVariant = c(0xFFDDD7C6),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White.copy(alpha = 0.88f), surfaceContainer = c(0xFFF7F3EA).copy(alpha = 0.90f),
        surfaceContainerHigh = Color.White.copy(alpha = 0.92f), surfaceContainerHighest = c(0xFFE8E2D3), error = c(0xFFC0392B),
    )
}
private fun streamDark(accent: Accent, amoled: Boolean): ColorScheme {
    val a = accentPair(accent)
    val base = darkColorScheme(
        primary = a.dark, onPrimary = a.darkOnPrimary, primaryContainer = a.darkContainer, onPrimaryContainer = a.onDarkContainer,
        secondary = c(0xFFB8BBA9), onSecondary = c(0xFF1E2014),
        background = c(0xFF0B0C0F), onBackground = c(0xFFF5F1E8), surface = c(0xFF0B0C0F), onSurface = c(0xFFF5F1E8),
        surfaceVariant = c(0xFF1C1F26), onSurfaceVariant = c(0xFFA3A597), outline = c(0xFF6E7068), outlineVariant = c(0xFF262930),
        surfaceContainerLowest = c(0xFF08090B), surfaceContainerLow = c(0xFF14161B).copy(alpha = 0.92f), surfaceContainer = c(0xFF1A1D23).copy(alpha = 0.88f),
        surfaceContainerHigh = c(0xFF1C1F26).copy(alpha = 0.94f), surfaceContainerHighest = c(0xFF252830), error = c(0xFFFF8A73),
    )
    return if (!amoled) base else base.copy(
        background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
        surfaceContainerLow = c(0xFF0B0C0F).copy(alpha = 0.92f), surfaceContainer = c(0xFF111317).copy(alpha = 0.88f), surfaceContainerHigh = c(0xFF15171B).copy(alpha = 0.94f),
        surfaceContainerHighest = c(0xFF1E2126), surfaceVariant = c(0xFF1E2126), outlineVariant = c(0xFF22252A),
    )
}

@Composable
fun PulseTheme(mode: ThemeMode, accent: Accent, uiStyle: UiStyle = UiStyle.Classic, glassCards: Boolean = true, content: @Composable () -> Unit) {
    // Modern is a single fixed look (dark glass); the theme mode only applies to Classic.
    val effectiveMode = if (uiStyle == UiStyle.Stream) ThemeMode.Dark else mode
    val dark = when (effectiveMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Amoled -> true
    }
    val amoled = effectiveMode == ThemeMode.Amoled
    val stream = uiStyle == UiStyle.Stream
    val scheme = when {
        stream && dark -> streamDark(accent, amoled)
        stream -> streamLight(accent)
        dark -> classicDark(accent, amoled)
        else -> classicLight(accent)
    }
    val dockColor = when {
        !dark && stream -> Color.White.copy(alpha = 0.82f)
        !dark -> scheme.surfaceContainer.copy(alpha = 0.97f)
        amoled && stream -> c(0xFF0B0C0F).copy(alpha = 0.84f)
        amoled -> scheme.surfaceContainer.copy(alpha = 0.97f)
        stream -> c(0xFF101216).copy(alpha = 0.82f)
        else -> scheme.surfaceContainer.copy(alpha = 0.97f)
    }
    val dockBorder = when {
        !dark && stream -> Color.White.copy(alpha = 0.75f)
        !dark -> scheme.outlineVariant
        amoled && stream -> Color.White.copy(alpha = 0.10f)
        stream -> Color.White.copy(alpha = 0.10f)
        else -> scheme.outlineVariant
    }
    val extras = PulseExtras(
        stream = stream,
        glass = if (stream) true else glassCards,
        dockColor = dockColor,
        dockBorder = dockBorder,
        dockElevation = if (dark && !amoled) 10.dp else 14.dp,
        isDark = dark,
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    CompositionLocalProvider(LocalPulse provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = if (stream) StreamTypography else ClassicTypography,
            shapes = if (stream) StreamShapes else ClassicShapes,
            content = content
        )
    }
}

/**
 * Glass surface: a light-tinted translucent fill (it lifts the glow behind it instead of darkening it)
 * plus a gradient edge highlight. Use this for every card, chip, tile and round button in Modern.
 * When glass is disabled (settings toggle), falls back to a solid themed surface.
 */
@Composable
fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape, strength: Float = 1f): Modifier {
    val x = LocalPulse.current
    val dark = x.isDark
    val cs = MaterialTheme.colorScheme
    if (!x.glass) {
        val solid = if (dark) Color(0xFF15171B) else cs.surfaceContainerHigh
        return this.clip(shape).background(solid, shape).border(1.dp, cs.outlineVariant, shape)
    }
    val w = Color.White
    val fill = if (dark) Brush.verticalGradient(listOf(w.copy(alpha = .13f * strength), w.copy(alpha = .05f * strength)))
    else Brush.verticalGradient(listOf(w.copy(alpha = .80f), w.copy(alpha = .52f)))
    val edge = if (dark) Brush.linearGradient(listOf(w.copy(alpha = .34f), w.copy(alpha = .06f), w.copy(alpha = .16f)))
    else Brush.linearGradient(listOf(w, Color(0x14000000), w.copy(alpha = .8f)))
    return this.clip(shape).background(fill, shape).border(1.dp, edge, shape)
}
