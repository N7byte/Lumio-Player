package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.AccentPreset
import com.example.data.model.LumioThemeMode

data class LumioThemeTokens(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glassFill: Color,
    val glassFillElevated: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val isLight: Boolean
)

val LocalLumioTokens = staticCompositionLocalOf {
    LumioThemeTokens(
        bgTop = Color(0xFFF3F0FF),
        bgMid = Color(0xFFE7E2FA),
        bgBottom = Color(0xFFDAD2F6),
        glassFill = Color(0x8CFFFFFF),
        glassFillElevated = Color(0xB8FFFFFF),
        glassBorder = Color(0xCCFFFFFF),
        textPrimary = Color(0xFF17133B),
        textSecondary = Color(0xFF4F487D),
        textMuted = Color(0xFF7B75A3),
        accent = LumioVioletAccent,
        isLight = true
    )
}

@Composable
fun LumioTheme(
    themeMode: LumioThemeMode = LumioThemeMode.FROSTED_LIGHT,
    accentPreset: AccentPreset = AccentPreset.LUMINOUS_VIOLET,
    content: @Composable () -> Unit
) {
    val rawAccent = Color(accentPreset.hex)
    val tokens = when (themeMode) {
        LumioThemeMode.MIDNIGHT_PURPLE -> LumioThemeTokens(
            bgTop = LumioIndigoTop,
            bgMid = LumioIndigoMid,
            bgBottom = LumioNavyBottom,
            glassFill = GlassFillLight,
            glassFillElevated = GlassFillStrong,
            glassBorder = GlassBorderSubtle,
            textPrimary = TextPrimaryWhite,
            textSecondary = TextSecondaryWhite,
            textMuted = TextMutedWhite,
            accent = rawAccent,
            isLight = false
        )
        LumioThemeMode.AMOLED_BLACK -> LumioThemeTokens(
            bgTop = LumioAmoledTop,
            bgMid = Color(0xFF070712),
            bgBottom = LumioAmoledBottom,
            glassFill = Color(0x16FFFFFF),
            glassFillElevated = Color(0x22FFFFFF),
            glassBorder = Color(0x30FFFFFF),
            textPrimary = TextPrimaryWhite,
            textSecondary = TextSecondaryWhite,
            textMuted = TextMutedWhite,
            accent = rawAccent,
            isLight = false
        )
        LumioThemeMode.FROSTED_LIGHT -> LumioThemeTokens(
            bgTop = Color(0xFFF4F1FF),
            bgMid = Color(0xFFE9E4FB),
            bgBottom = Color(0xFFDAD2F7),
            glassFill = Color(0x8CFFFFFF),
            glassFillElevated = Color(0xBCFFFFFF),
            glassBorder = Color(0xD9FFFFFF),
            textPrimary = Color(0xFF17133B),
            textSecondary = Color(0xFF4F487D),
            textMuted = Color(0xFF7B75A3),
            accent = if (accentPreset == AccentPreset.LUMINOUS_VIOLET) Color(0xFF6F5CE8) else rawAccent,
            isLight = true
        )
    }

    val colorScheme = if (tokens.isLight) {
        lightColorScheme(
            primary = tokens.accent,
            secondary = LumioCoralAccent,
            tertiary = LumioCyanAccent,
            background = tokens.bgTop,
            surface = tokens.glassFill,
            onPrimary = Color.White,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    } else {
        darkColorScheme(
            primary = tokens.accent,
            secondary = LumioCoralAccent,
            tertiary = LumioCyanAccent,
            background = tokens.bgBottom,
            surface = tokens.glassFill,
            onPrimary = Color.White,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    }

    CompositionLocalProvider(LocalLumioTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumioTypography,
            content = content
        )
    }
}
