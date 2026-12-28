package com.yugahashimoto.andcode.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Helper that builds a harmonious [ThemeColors] palette from concise semantic inputs.
 */
@Suppress("LongParameterList")
private fun buildPalette(
    surface0: Long,
    surface1: Long,
    surface2: Long,
    surface3: Long,
    surface4: Long,
    surfaceSidebar: Long,
    foreground: Long,
    foregroundMuted: Long,
    foregroundExtraMuted: Long,
    border: Long,
    accent: Long,
    accentBright: Long,
    accentForeground: Long,
    secondary: Long,
    destructive: Long = 0xFFEF5350,
    success: Long = 0xFF4CAF50,
    warning: Long = 0xFFFFC107,
): ThemeColors {
    val ok = Color(success)
    val err = Color(destructive)
    return ThemeColors(
        surface0 = Color(surface0),
        surface1 = Color(surface1),
        surface2 = Color(surface2),
        surface3 = Color(surface3),
        surface4 = Color(surface4),
        surfaceSidebar = Color(surfaceSidebar),
        foreground = Color(foreground),
        foregroundMuted = Color(foregroundMuted),
        foregroundExtraMuted = Color(foregroundExtraMuted),
        border = Color(border),
        borderAccent = Color(accent).copy(alpha = 0.45f),
        accent = Color(accent),
        accentBright = Color(accentBright),
        accentForeground = Color(accentForeground),
        secondary = Color(secondary),
        destructive = err,
        success = ok,
        warning = Color(warning),
        diffAddition = ok.copy(alpha = 0.16f),
        diffDeletion = err.copy(alpha = 0.16f),
        statusRunning = ok,
        statusWaiting = Color(accent),
        statusError = err,
        statusPermission = Color(warning),
        statusIdle = Color(foregroundExtraMuted),
        statusUnread = Color(accentBright),
    )
}

val AmoledTheme =
    buildPalette(
        surface0 = 0xFF000000,
        surface1 = 0xFF0A0A0D,
        surface2 = 0xFF121218,
        surface3 = 0xFF1B1B24,
        surface4 = 0xFF252531,
        surfaceSidebar = 0xFF050507,
        foreground = 0xFFF5F7FA,
        foregroundMuted = 0xFF9EA6B8,
        foregroundExtraMuted = 0xFF5D6475,
        border = 0xFF23232E,
        accent = 0xFF60A5FA,
        accentBright = 0xFF93C5FD,
        accentForeground = 0xFF050810,
        secondary = 0xFF34D399,
    )

val CyberpunkTheme =
    buildPalette(
        surface0 = 0xFF0B0714,
        surface1 = 0xFF140D24,
        surface2 = 0xFF1E1336,
        surface3 = 0xFF2A1B4A,
        surface4 = 0xFF36245E,
        surfaceSidebar = 0xFF0E081B,
        foreground = 0xFFFCE7F3,
        foregroundMuted = 0xFFC4B5FD,
        foregroundExtraMuted = 0xFF7C6A9A,
        border = 0xFF3B2264,
        accent = 0xFFFF2E97,
        accentBright = 0xFFFF6BB5,
        accentForeground = 0xFF120610,
        secondary = 0xFF00F0FF,
        destructive = 0xFFFF3860,
        success = 0xFF00E676,
        warning = 0xFFFFEA00,
    )

val MatrixTheme =
    buildPalette(
        surface0 = 0xFF050A06,
        surface1 = 0xFF0A140C,
        surface2 = 0xFF112014,
        surface3 = 0xFF182C1D,
        surface4 = 0xFF203A27,
        surfaceSidebar = 0xFF070E08,
        foreground = 0xFFD9FFE0,
        foregroundMuted = 0xFF81C784,
        foregroundExtraMuted = 0xFF49704D,
        border = 0xFF1D3B24,
        accent = 0xFF00E676,
        accentBright = 0xFF69F0AE,
        accentForeground = 0xFF041207,
        secondary = 0xFF26A69A,
    )

val DraculaTheme =
    buildPalette(
        surface0 = 0xFF1E1F29,
        surface1 = 0xFF282A36,
        surface2 = 0xFF313442,
        surface3 = 0xFF3B3E50,
        surface4 = 0xFF44475A,
        surfaceSidebar = 0xFF21222C,
        foreground = 0xFFF8F8F2,
        foregroundMuted = 0xFFBFBFBF,
        foregroundExtraMuted = 0xFF6272A4,
        border = 0xFF44475A,
        accent = 0xFFBD93F9,
        accentBright = 0xFFD6BCFA,
        accentForeground = 0xFF1E1F29,
        secondary = 0xFF8BE9FD,
        destructive = 0xFFFF5555,
        success = 0xFF50FA7B,
        warning = 0xFFF1FA8C,
    )

val NordTheme =
    buildPalette(
        surface0 = 0xFF242933,
        surface1 = 0xFF2E3440,
        surface2 = 0xFF3B4252,
        surface3 = 0xFF434C5E,
        surface4 = 0xFF4C566A,
        surfaceSidebar = 0xFF272C36,
        foreground = 0xFFECEFF4,
        foregroundMuted = 0xFFD8DEE9,
        foregroundExtraMuted = 0xFF8190A8,
        border = 0xFF434C5E,
        accent = 0xFF88C0D0,
        accentBright = 0xFF8FBCBB,
        accentForeground = 0xFF242933,
        secondary = 0xFF81A1C1,
        destructive = 0xFFBF616A,
        success = 0xFFA3BE8C,
        warning = 0xFFEBCB8B,
    )

val CatppuccinMochaTheme =
    buildPalette(
        surface0 = 0xFF11111B,
        surface1 = 0xFF1E1E2E,
        surface2 = 0xFF262637,
        surface3 = 0xFF313244,
        surface4 = 0xFF45475A,
        surfaceSidebar = 0xFF181825,
        foreground = 0xFFCDD6F4,
        foregroundMuted = 0xFFA6ADC8,
        foregroundExtraMuted = 0xFF6C7086,
        border = 0xFF313244,
        accent = 0xFFCBA6F7,
        accentBright = 0xFFF5C2E7,
        accentForeground = 0xFF11111B,
        secondary = 0xFF89DCEB,
        destructive = 0xFFF38BA8,
        success = 0xFFA6E3A1,
        warning = 0xFFF9E2AF,
    )

val TokyoNightTheme =
    buildPalette(
        surface0 = 0xFF16161E,
        surface1 = 0xFF1A1B26,
        surface2 = 0xFF24283B,
        surface3 = 0xFF2F3549,
        surface4 = 0xFF3B4261,
        surfaceSidebar = 0xFF13141C,
        foreground = 0xFFC0CAF5,
        foregroundMuted = 0xFF9AA5CE,
        foregroundExtraMuted = 0xFF565F89,
        border = 0xFF292E42,
        accent = 0xFF7AA2F7,
        accentBright = 0xFF7DCFFF,
        accentForeground = 0xFF15161E,
        secondary = 0xFFBB9AF7,
        destructive = 0xFFF7768E,
        success = 0xFF9ECE6A,
        warning = 0xFFE0AF68,
    )

val GruvboxDarkTheme =
    buildPalette(
        surface0 = 0xFF1D2021,
        surface1 = 0xFF282828,
        surface2 = 0xFF32302F,
        surface3 = 0xFF3C3836,
        surface4 = 0xFF504945,
        surfaceSidebar = 0xFF222222,
        foreground = 0xFFEBDBB2,
        foregroundMuted = 0xFFD5C4A1,
        foregroundExtraMuted = 0xFF928374,
        border = 0xFF504945,
        accent = 0xFFFE8019,
        accentBright = 0xFFFABD2F,
        accentForeground = 0xFF1D2021,
        secondary = 0xFF8EC07C,
        destructive = 0xFFFB4934,
        success = 0xFFB8BB26,
        warning = 0xFFFABD2F,
    )

val SolarizedDarkTheme =
    buildPalette(
        surface0 = 0xFF00212B,
        surface1 = 0xFF002B36,
        surface2 = 0xFF073642,
        surface3 = 0xFF0E4554,
        surface4 = 0xFF165363,
        surfaceSidebar = 0xFF00252F,
        foreground = 0xFFEEE8D5,
        foregroundMuted = 0xFF93A1A1,
        foregroundExtraMuted = 0xFF657B83,
        border = 0xFF154E5C,
        accent = 0xFF268BD2,
        accentBright = 0xFF2AA198,
        accentForeground = 0xFF00212B,
        secondary = 0xFF859900,
        destructive = 0xFFDC322F,
        success = 0xFF859900,
        warning = 0xFFB58900,
    )

val SolarizedLightTheme =
    buildPalette(
        surface0 = 0xFFFDF6E3,
        surface1 = 0xFFEEE8D5,
        surface2 = 0xFFE6DFCB,
        surface3 = 0xFFDAD3BE,
        surface4 = 0xFFCEC7B2,
        surfaceSidebar = 0xFFF5EEDB,
        foreground = 0xFF073642,
        foregroundMuted = 0xFF586E75,
        foregroundExtraMuted = 0xFF839496,
        border = 0xFFD5CEB9,
        accent = 0xFF268BD2,
        accentBright = 0xFF2AA198,
        accentForeground = 0xFFFDF6E3,
        secondary = 0xFF859900,
        destructive = 0xFFDC322F,
        success = 0xFF2E7D32,
        warning = 0xFFB58900,
    )

val RosePineTheme =
    buildPalette(
        surface0 = 0xFF191724,
        surface1 = 0xFF1F1D2E,
        surface2 = 0xFF26233A,
        surface3 = 0xFF312D4A,
        surface4 = 0xFF403D52,
        surfaceSidebar = 0xFF1B1926,
        foreground = 0xFFE0DEF4,
        foregroundMuted = 0xFF908CAA,
        foregroundExtraMuted = 0xFF6E6A86,
        border = 0xFF36324C,
        accent = 0xFFEBBCBA,
        accentBright = 0xFFF6C177,
        accentForeground = 0xFF191724,
        secondary = 0xFF9CCFD8,
        destructive = 0xFFEB6F92,
        success = 0xFF31748F,
        warning = 0xFFF6C177,
    )

val MonokaiTheme =
    buildPalette(
        surface0 = 0xFF1E1F1C,
        surface1 = 0xFF272822,
        surface2 = 0xFF31322B,
        surface3 = 0xFF3E3D32,
        surface4 = 0xFF49483E,
        surfaceSidebar = 0xFF22231E,
        foreground = 0xFFF8F8F2,
        foregroundMuted = 0xFFC0C0B5,
        foregroundExtraMuted = 0xFF75715E,
        border = 0xFF49483E,
        accent = 0xFFA6E22E,
        accentBright = 0xFFE6DB74,
        accentForeground = 0xFF1E1F1C,
        secondary = 0xFF66D9EF,
        destructive = 0xFFF92672,
        success = 0xFFA6E22E,
        warning = 0xFFFD971F,
    )

val GithubDarkTheme =
    buildPalette(
        surface0 = 0xFF0D1117,
        surface1 = 0xFF161B22,
        surface2 = 0xFF21262D,
        surface3 = 0xFF30363D,
        surface4 = 0xFF484F58,
        surfaceSidebar = 0xFF010409,
        foreground = 0xFFC9D1D9,
        foregroundMuted = 0xFF8B949E,
        foregroundExtraMuted = 0xFF6E7681,
        border = 0xFF30363D,
        accent = 0xFF58A6FF,
        accentBright = 0xFF79C0FF,
        accentForeground = 0xFF0D1117,
        secondary = 0xFF3FB950,
        destructive = 0xFFF85149,
        success = 0xFF3FB950,
        warning = 0xFFD29922,
    )

val RoyalVioletTheme =
    buildPalette(
        surface0 = 0xFF0D0916,
        surface1 = 0xFF150F24,
        surface2 = 0xFF1F1634,
        surface3 = 0xFF2A1F46,
        surface4 = 0xFF36285A,
        surfaceSidebar = 0xFF100B1B,
        foreground = 0xFFF3EEFF,
        foregroundMuted = 0xFFB8A9D9,
        foregroundExtraMuted = 0xFF756894,
        border = 0xFF332652,
        accent = 0xFFA78BFA,
        accentBright = 0xFFC4B5FD,
        accentForeground = 0xFF0D0916,
        secondary = 0xFFF472B6,
    )

val OceanTealTheme =
    buildPalette(
        surface0 = 0xFF061317,
        surface1 = 0xFF0C1E24,
        surface2 = 0xFF122B33,
        surface3 = 0xFF1A3A44,
        surface4 = 0xFF234B57,
        surfaceSidebar = 0xFF08181D,
        foreground = 0xFFE2F5F8,
        foregroundMuted = 0xFF91BCC6,
        foregroundExtraMuted = 0xFF527D87,
        border = 0xFF1B3F4A,
        accent = 0xFF2DD4BF,
        accentBright = 0xFF5EEAD4,
        accentForeground = 0xFF041412,
        secondary = 0xFF38BDF8,
    )

val SunsetAmberTheme =
    buildPalette(
        surface0 = 0xFF140C08,
        surface1 = 0xFF1E130D,
        surface2 = 0xFF2B1C14,
        surface3 = 0xFF3A261B,
        surface4 = 0xFF4A3124,
        surfaceSidebar = 0xFF170F0A,
        foreground = 0xFFFFEFE6,
        foregroundMuted = 0xFFD4B09B,
        foregroundExtraMuted = 0xFF8C6B58,
        border = 0xFF452D20,
        accent = 0xFFFB923C,
        accentBright = 0xFFFDBA74,
        accentForeground = 0xFF1A0D05,
        secondary = 0xFFFBBF24,
    )

val CrimsonTheme =
    buildPalette(
        surface0 = 0xFF11090B,
        surface1 = 0xFF1A0F12,
        surface2 = 0xFF25161A,
        surface3 = 0xFF331E24,
        surface4 = 0xFF42272F,
        surfaceSidebar = 0xFF140B0D,
        foreground = 0xFFFCEEEF,
        foregroundMuted = 0xFFD1A9AD,
        foregroundExtraMuted = 0xFF876166,
        border = 0xFF3D2229,
        accent = 0xFFF43F5E,
        accentBright = 0xFFFB7185,
        accentForeground = 0xFF19060A,
        secondary = 0xFFF59E0B,
    )

val SepiaTheme =
    buildPalette(
        surface0 = 0xFFF6EFE2,
        surface1 = 0xFFECE2D0,
        surface2 = 0xFFE2D5BE,
        surface3 = 0xFFD5C5AA,
        surface4 = 0xFFC7B596,
        surfaceSidebar = 0xFFF1E8D8,
        foreground = 0xFF2E241B,
        foregroundMuted = 0xFF665341,
        foregroundExtraMuted = 0xFF8C7761,
        border = 0xFFD2C3AA,
        accent = 0xFF8B5A2B,
        accentBright = 0xFFA6703D,
        accentForeground = 0xFFFAF5EC,
        secondary = 0xFF4A7C59,
        destructive = 0xFFB83227,
        success = 0xFF2E6F40,
        warning = 0xFFB87D14,
    )
