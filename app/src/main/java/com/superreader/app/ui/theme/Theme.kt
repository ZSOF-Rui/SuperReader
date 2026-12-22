package com.superreader.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.superreader.app.data.ThemeStyle

data class AppPalette(
    val ink: Color,
    val inkSecondary: Color,
    val mist: Color,
    val canvasBg: Color,
    val paper: Color,
    val pine: Color,
    val pineDeep: Color,
    val pineSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val hairline: Color,
    val bankBlue: Color,
    val bankBlueSoft: Color,
    val subtle: Color,
    val inset: Color,
    val warmBg: Color,
    val warmBorder: Color,
    val heroBg: Color,
    val amberDeep: Color,
    val docFg: Color,
    val docBg: Color,
    val onPine: Color,
    val onAccent: Color,
    val metro: Color,
    val metroSoft: Color,
    val bus: Color,
    val busSoft: Color,
    val ferry: Color,
    val ferrySoft: Color,
    val taxi: Color,
    val taxiSoft: Color,
    val retail: Color,
    val retailSoft: Color,
    val unionpay: Color,
    val unionpaySoft: Color,
    val amex: Color,
    val amexSoft: Color,
    val jcb: Color,
    val jcbSoft: Color,
    val discover: Color,
    val discoverSoft: Color,
    val slate: Color,
    val slateSoft: Color
)

private val LightPalette = AppPalette(
    ink = Color(0xFF16211E),
    inkSecondary = Color(0xFF5D6B66),
    mist = Color(0xFF64726C),
    canvasBg = Color(0xFFF3F5F2),
    paper = Color(0xFFFFFFFF),
    pine = Color(0xFF0B6B5D),
    pineDeep = Color(0xFF06483F),
    pineSoft = Color(0xFFD9EFE9),
    amber = Color(0xFFB45309),
    amberSoft = Color(0xFFFDF0DC),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFFBE4E2),
    hairline = Color(0xFFDCE3DE),
    bankBlue = Color(0xFF1D4ED8),
    bankBlueSoft = Color(0xFFE3EAFD),
    subtle = Color(0xFFEDF1EE),
    inset = Color(0xFFF4F7F4),
    warmBg = Color(0xFFFBF7EF),
    warmBorder = Color(0xFFF0E2C8),
    heroBg = Color(0xFFF0F6F2),
    amberDeep = Color(0xFF5B3A12),
    docFg = Color(0xFF475569),
    docBg = Color(0xFFE8ECF2),
    onPine = Color.White,
    onAccent = Color.White,
    metro = Color(0xFF1D4ED8),
    metroSoft = Color(0xFFE3ECFB),
    bus = Color(0xFFC2410C),
    busSoft = Color(0xFFFFEDD5),
    ferry = Color(0xFF0E7490),
    ferrySoft = Color(0xFFDFF4F8),
    taxi = Color(0xFF9A6700),
    taxiSoft = Color(0xFFFEF3C7),
    retail = Color(0xFF7C3AED),
    retailSoft = Color(0xFFF0E9FE),
    unionpay = Color(0xFFB91C1C),
    unionpaySoft = Color(0xFFFDE4E3),
    amex = Color(0xFF1E3A8A),
    amexSoft = Color(0xFFE4E8F8),
    jcb = Color(0xFF7C3AED),
    jcbSoft = Color(0xFFF0E9FE),
    discover = Color(0xFFC2410C),
    discoverSoft = Color(0xFFFFEDD5),
    slate = Color(0xFF475569),
    slateSoft = Color(0xFFE8ECF2)
)

private val DarkPalette = AppPalette(
    ink = Color(0xFFE7EFEB),
    inkSecondary = Color(0xFFB3C2BC),
    // 次级文字在深色背景上不低于 #A0A0A0 的亮度，避免全文像幽灵一样发灰。
    mist = Color(0xFFA8B6B0),
    canvasBg = Color(0xFF0D1210),
    paper = Color(0xFF161D1A),
    pine = Color(0xFF63D6C0),
    pineDeep = Color(0xFF0A3A33),
    pineSoft = Color(0xFF123A33),
    amber = Color(0xFFF2B36A),
    amberSoft = Color(0xFF3B2A16),
    danger = Color(0xFFF2B8B5),
    dangerSoft = Color(0xFF3D1B19),
    hairline = Color(0xFF2A3530),
    bankBlue = Color(0xFF8FB6FF),
    bankBlueSoft = Color(0xFF1B2A47),
    subtle = Color(0xFF202A25),
    inset = Color(0xFF1A231F),
    warmBg = Color(0xFF241E14),
    warmBorder = Color(0xFF4C3B22),
    heroBg = Color(0xFF12211C),
    amberDeep = Color(0xFFF3D3A6),
    docFg = Color(0xFFC5D2E0),
    docBg = Color(0xFF243039),
    onPine = Color(0xFF08201B),
    onAccent = Color(0xFF101513),
    metro = Color(0xFF8FB6FF),
    metroSoft = Color(0xFF1B2A47),
    bus = Color(0xFFFFB088),
    busSoft = Color(0xFF3A2317),
    ferry = Color(0xFF7FD8E8),
    ferrySoft = Color(0xFF103038),
    taxi = Color(0xFFF5CE6A),
    taxiSoft = Color(0xFF3A2E12),
    retail = Color(0xFFC7B0FF),
    retailSoft = Color(0xFF2B2140),
    unionpay = Color(0xFFFF9E9E),
    unionpaySoft = Color(0xFF3D1B19),
    amex = Color(0xFFA9C0FF),
    amexSoft = Color(0xFF1B2440),
    jcb = Color(0xFFC7B0FF),
    jcbSoft = Color(0xFF2B2140),
    discover = Color(0xFFFFB088),
    discoverSoft = Color(0xFF3A2317),
    slate = Color(0xFFB9C6D8),
    slateSoft = Color(0xFF243039)
)

private val BusinessLightPalette = AppPalette(
    ink = Color(0xFF142B25),
    inkSecondary = Color(0xFF4D5A54),
    mist = Color(0xFF8B8F83),
    canvasBg = Color(0xFFF3EEE4),
    paper = Color(0xFFFFFCF6),
    pine = Color(0xFF0E2B25),
    pineDeep = Color(0xFF081B17),
    pineSoft = Color(0xFFE4DECF),
    amber = Color(0xFFA9854E),
    amberSoft = Color(0xFFF4EBD9),
    danger = Color(0xFF8C2F2F),
    dangerSoft = Color(0xFFF6E2DE),
    hairline = Color(0xFFD9CFBE),
    bankBlue = Color(0xFF2F5D7C),
    bankBlueSoft = Color(0xFFE4EBEF),
    subtle = Color(0xFFE9E1D2),
    inset = Color(0xFFF8F3E9),
    warmBg = Color(0xFFF7F0E2),
    warmBorder = Color(0xFFD9CFBE),
    heroBg = Color(0xFFEDE5D6),
    amberDeep = Color(0xFF5C4322),
    docFg = Color(0xFF6B5B45),
    docBg = Color(0xFFEDE4D3),
    onPine = Color(0xFFFBF7EF),
    onAccent = Color(0xFFFFFCF6),
    metro = Color(0xFF2F4F6B),
    metroSoft = Color(0xFFE3E8EC),
    bus = Color(0xFF8A5A2B),
    busSoft = Color(0xFFF1E5D6),
    ferry = Color(0xFF3C6B6E),
    ferrySoft = Color(0xFFE0EDEC),
    taxi = Color(0xFF8A6A1F),
    taxiSoft = Color(0xFFF3EBD3),
    retail = Color(0xFF6B4B7A),
    retailSoft = Color(0xFFEEE5F0),
    unionpay = Color(0xFF8C2F2F),
    unionpaySoft = Color(0xFFF4E1DE),
    amex = Color(0xFF2F4F6B),
    amexSoft = Color(0xFFE3E8EC),
    jcb = Color(0xFF6B4B7A),
    jcbSoft = Color(0xFFEEE5F0),
    discover = Color(0xFF8A5A2B),
    discoverSoft = Color(0xFFF1E5D6),
    slate = Color(0xFF5B5A50),
    slateSoft = Color(0xFFE6E2D8)
)

private val BusinessDarkPalette = AppPalette(
    ink = Color(0xFFF1E9DA),
    inkSecondary = Color(0xFFC9BFAE),
    mist = Color(0xFFB4A997),
    canvasBg = Color(0xFF14110C),
    paper = Color(0xFF1E1A13),
    pine = Color(0xFFD6BD8E),
    pineDeep = Color(0xFFB08F5A),
    pineSoft = Color(0xFF3A2F1F),
    amber = Color(0xFFD6BD8E),
    amberSoft = Color(0xFF3A2F1F),
    danger = Color(0xFFE8A39E),
    dangerSoft = Color(0xFF3D1E1B),
    hairline = Color(0xFF3A3226),
    bankBlue = Color(0xFFA9C0D4),
    bankBlueSoft = Color(0xFF22303A),
    subtle = Color(0xFF2A241A),
    inset = Color(0xFF241F17),
    warmBg = Color(0xFF2A2318),
    warmBorder = Color(0xFF4C3B22),
    heroBg = Color(0xFF241F16),
    amberDeep = Color(0xFFF0D7AA),
    docFg = Color(0xFFC7B9A2),
    docBg = Color(0xFF2A241A),
    onPine = Color(0xFF14110C),
    onAccent = Color(0xFF14110C),
    metro = Color(0xFFA9C0D4),
    metroSoft = Color(0xFF22303A),
    bus = Color(0xFFD8A77A),
    busSoft = Color(0xFF3A2A1A),
    ferry = Color(0xFF8FC4C7),
    ferrySoft = Color(0xFF1C3234),
    taxi = Color(0xFFE0C27A),
    taxiSoft = Color(0xFF3A321A),
    retail = Color(0xFFC9B0D8),
    retailSoft = Color(0xFF2E2236),
    unionpay = Color(0xFFE8A39E),
    unionpaySoft = Color(0xFF3D1E1B),
    amex = Color(0xFFA9C0D4),
    amexSoft = Color(0xFF22303A),
    jcb = Color(0xFFC9B0D8),
    jcbSoft = Color(0xFF2E2236),
    discover = Color(0xFFD8A77A),
    discoverSoft = Color(0xFF3A2A1A),
    slate = Color(0xFFC9BFAE),
    slateSoft = Color(0xFF2A241A)
)

private val TechLightPalette = AppPalette(
    ink = Color(0xFF06181C),
    inkSecondary = Color(0xFF35565B),
    mist = Color(0xFF6B8A8E),
    canvasBg = Color(0xFFF0FAFA),
    paper = Color(0xFFFFFFFF),
    pine = Color(0xFF0B6E7A),
    pineDeep = Color(0xFF064A52),
    pineSoft = Color(0xFFCFF3F7),
    amber = Color(0xFFB45309),
    amberSoft = Color(0xFFFDF0DC),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFFBE4E2),
    hairline = Color(0xFFCFE6E8),
    bankBlue = Color(0xFF0E5A8A),
    bankBlueSoft = Color(0xFFDDEFF9),
    subtle = Color(0xFFE6F4F5),
    inset = Color(0xFFF4FBFB),
    warmBg = Color(0xFFFFF8EC),
    warmBorder = Color(0xFFF0E2C8),
    heroBg = Color(0xFFE6FAFB),
    amberDeep = Color(0xFF5B3A12),
    docFg = Color(0xFF35565B),
    docBg = Color(0xFFE1EFF0),
    onPine = Color(0xFFF4FFFF),
    onAccent = Color.White,
    metro = Color(0xFF0E5A8A),
    metroSoft = Color(0xFFDDEFF9),
    bus = Color(0xFFB45309),
    busSoft = Color(0xFFFDF0DC),
    ferry = Color(0xFF0B6E7A),
    ferrySoft = Color(0xFFCFF3F7),
    taxi = Color(0xFF8A6A1F),
    taxiSoft = Color(0xFFF5EDD8),
    retail = Color(0xFF6B4B9A),
    retailSoft = Color(0xFFEEE8FA),
    unionpay = Color(0xFFB3261E),
    unionpaySoft = Color(0xFFFBE4E2),
    amex = Color(0xFF0E3A7A),
    amexSoft = Color(0xFFE0E8F8),
    jcb = Color(0xFF6B4B9A),
    jcbSoft = Color(0xFFEEE8FA),
    discover = Color(0xFFB45309),
    discoverSoft = Color(0xFFFDF0DC),
    slate = Color(0xFF35565B),
    slateSoft = Color(0xFFE1EFF0)
)

private val TechDarkPalette = AppPalette(
    ink = Color(0xFFEAF6F4),
    inkSecondary = Color(0xFF93AAA9),
    mist = Color(0xFFA7BDBF),
    canvasBg = Color(0xFF04080D),
    paper = Color(0xFF0B1218),
    pine = Color(0xFF4DE2FF),
    pineDeep = Color(0xFF1C8B6D),
    pineSoft = Color(0xFF0E2A30),
    amber = Color(0xFFFFB454),
    amberSoft = Color(0xFF33230F),
    danger = Color(0xFFFF8A8A),
    dangerSoft = Color(0xFF331416),
    hairline = Color(0xFF163038),
    bankBlue = Color(0xFF7CC8FF),
    bankBlueSoft = Color(0xFF102A3A),
    subtle = Color(0xFF0E1A20),
    inset = Color(0xFF081016),
    warmBg = Color(0xFF241A0E),
    warmBorder = Color(0xFF4A3318),
    heroBg = Color(0xFF07141A),
    amberDeep = Color(0xFFFFD7A0),
    docFg = Color(0xFF9DB4B4),
    docBg = Color(0xFF10242A),
    onPine = Color(0xFF021014),
    onAccent = Color(0xFF080D10),
    metro = Color(0xFF7CC8FF),
    metroSoft = Color(0xFF102A3A),
    bus = Color(0xFFFFB454),
    busSoft = Color(0xFF33230F),
    ferry = Color(0xFF4DE2FF),
    ferrySoft = Color(0xFF0E2A30),
    taxi = Color(0xFFFFD166),
    taxiSoft = Color(0xFF332A0F),
    retail = Color(0xFFC7B0FF),
    retailSoft = Color(0xFF241A3A),
    unionpay = Color(0xFFFF8A8A),
    unionpaySoft = Color(0xFF331416),
    amex = Color(0xFF8FB6FF),
    amexSoft = Color(0xFF12203A),
    jcb = Color(0xFFC7B0FF),
    jcbSoft = Color(0xFF241A3A),
    discover = Color(0xFFFFB454),
    discoverSoft = Color(0xFF33230F),
    slate = Color(0xFF9DB4B4),
    slateSoft = Color(0xFF10242A)
)

private val AzureLightPalette = AppPalette(
    ink = Color(0xFF173F70),
    inkSecondary = Color(0xFF40658F),
    mist = Color(0xFF7396B8),
    canvasBg = Color(0xFFE9F6FF),
    paper = Color(0xFFFFFFFF),
    pine = Color(0xFF2F7FD1),
    pineDeep = Color(0xFF1B5AA0),
    pineSoft = Color(0xFFD8ECFF),
    amber = Color(0xFFC27A1E),
    amberSoft = Color(0xFFFFF2B8),
    danger = Color(0xFFC0395A),
    dangerSoft = Color(0xFFFFD9E8),
    hairline = Color(0xFFCBE4F7),
    bankBlue = Color(0xFF2F7FD1),
    bankBlueSoft = Color(0xFFD8ECFF),
    subtle = Color(0xFFDFF1FF),
    inset = Color(0xFFF2FAFF),
    warmBg = Color(0xFFFFF8E8),
    warmBorder = Color(0xFFF2E3B8),
    heroBg = Color(0xFFD6ECFF),
    amberDeep = Color(0xFF6B4A12),
    docFg = Color(0xFF40658F),
    docBg = Color(0xFFE4F0FB),
    onPine = Color.White,
    onAccent = Color.White,
    metro = Color(0xFF2F7FD1),
    metroSoft = Color(0xFFD8ECFF),
    bus = Color(0xFFC27A1E),
    busSoft = Color(0xFFFFF2B8),
    ferry = Color(0xFF1F8CA8),
    ferrySoft = Color(0xFFD6F4FA),
    taxi = Color(0xFFB08A1E),
    taxiSoft = Color(0xFFFFF6CC),
    retail = Color(0xFF7A5BC7),
    retailSoft = Color(0xFFEBE4FF),
    unionpay = Color(0xFFC0395A),
    unionpaySoft = Color(0xFFFFD9E8),
    amex = Color(0xFF1B5AA0),
    amexSoft = Color(0xFFD8ECFF),
    jcb = Color(0xFF7A5BC7),
    jcbSoft = Color(0xFFEBE4FF),
    discover = Color(0xFFC27A1E),
    discoverSoft = Color(0xFFFFF2B8),
    slate = Color(0xFF40658F),
    slateSoft = Color(0xFFE4F0FB)
)

private val AzureDarkPalette = AppPalette(
    ink = Color(0xFFEAF4FF),
    inkSecondary = Color(0xFFA9C7E4),
    mist = Color(0xFFA6C0DA),
    canvasBg = Color(0xFF0A1624),
    paper = Color(0xFF102133),
    pine = Color(0xFF7FC4F5),
    pineDeep = Color(0xFF4A9BD6),
    pineSoft = Color(0xFF16324A),
    amber = Color(0xFFFFD98A),
    amberSoft = Color(0xFF3A2E12),
    danger = Color(0xFFFFB3C6),
    dangerSoft = Color(0xFF3A1A24),
    hairline = Color(0xFF1E3A52),
    bankBlue = Color(0xFF7FC4F5),
    bankBlueSoft = Color(0xFF16324A),
    subtle = Color(0xFF142A3E),
    inset = Color(0xFF0E1E2E),
    warmBg = Color(0xFF2A2314),
    warmBorder = Color(0xFF4A3A1A),
    heroBg = Color(0xFF0E2236),
    amberDeep = Color(0xFFFFE7B3),
    docFg = Color(0xFFA9C7E4),
    docBg = Color(0xFF16324A),
    onPine = Color(0xFF061421),
    onAccent = Color(0xFF061421),
    metro = Color(0xFF7FC4F5),
    metroSoft = Color(0xFF16324A),
    bus = Color(0xFFFFD98A),
    busSoft = Color(0xFF3A2E12),
    ferry = Color(0xFF8FE3E8),
    ferrySoft = Color(0xFF123338),
    taxi = Color(0xFFFFE7A3),
    taxiSoft = Color(0xFF3A3214),
    retail = Color(0xFFC7B0FF),
    retailSoft = Color(0xFF2B2140),
    unionpay = Color(0xFFFFB3C6),
    unionpaySoft = Color(0xFF3A1A24),
    amex = Color(0xFFA9C7E4),
    amexSoft = Color(0xFF16324A),
    jcb = Color(0xFFC7B0FF),
    jcbSoft = Color(0xFF2B2140),
    discover = Color(0xFFFFD98A),
    discoverSoft = Color(0xFF3A2E12),
    slate = Color(0xFFA9C7E4),
    slateSoft = Color(0xFF16324A)
)

val LocalAppPalette = staticCompositionLocalOf { LightPalette }

val Ink: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.ink

val InkSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.inkSecondary

val Mist: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.mist

val CanvasBg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.canvasBg

val Paper: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.paper

val Pine: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.pine

val PineDeep: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.pineDeep

val PineSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.pineSoft

val Amber: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.amber

val AmberSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.amberSoft

val Danger: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.danger

val DangerSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.dangerSoft

val Hairline: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.hairline

val BankBlue: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.bankBlue

val BankBlueSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.bankBlueSoft

val Subtle: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.subtle

val Inset: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.inset

val WarmBg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.warmBg

val WarmBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.warmBorder

val HeroBg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.heroBg

val AmberDeep: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.amberDeep

val DocFg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.docFg

val DocBg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.docBg

val OnPine: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.onPine

val OnAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.onAccent

val Metro: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.metro

val MetroSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.metroSoft

val Bus: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.bus

val BusSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.busSoft

val Ferry: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.ferry

val FerrySoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.ferrySoft

val Taxi: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.taxi

val TaxiSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.taxiSoft

val Retail: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.retail

val RetailSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppPalette.current.retailSoft

private fun paletteScheme(palette: AppPalette, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = palette.pine,
        onPrimary = palette.onPine,
        primaryContainer = palette.pineSoft,
        onPrimaryContainer = palette.ink,
        secondary = Color(0xFFA9C6BE),
        onSecondary = Color(0xFF0B1F1A),
        secondaryContainer = Color(0xFF243530),
        onSecondaryContainer = Color(0xFFDFEAE5),
        tertiary = palette.amber,
        onTertiary = Color(0xFF2D1A05),
        tertiaryContainer = palette.amberSoft,
        onTertiaryContainer = palette.amberDeep,
        background = palette.canvasBg,
        onBackground = palette.ink,
        surface = palette.paper,
        onSurface = palette.ink,
        surfaceVariant = palette.subtle,
        onSurfaceVariant = palette.inkSecondary,
        outline = palette.hairline,
        outlineVariant = Color(0xFF232E29),
        error = palette.danger,
        onError = Color(0xFF3A0907),
        errorContainer = palette.dangerSoft,
        onErrorContainer = Color(0xFFFFDAD7)
    )
} else {
    lightColorScheme(
        primary = palette.pine,
        onPrimary = palette.onPine,
        primaryContainer = palette.pineSoft,
        onPrimaryContainer = palette.pineDeep,
        secondary = Color(0xFF41615A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE3ECE8),
        onSecondaryContainer = Color(0xFF14241F),
        tertiary = palette.amber,
        onTertiary = Color.White,
        tertiaryContainer = palette.amberSoft,
        onTertiaryContainer = Color(0xFF462000),
        background = palette.canvasBg,
        onBackground = palette.ink,
        surface = palette.paper,
        onSurface = palette.ink,
        surfaceVariant = palette.subtle,
        onSurfaceVariant = palette.inkSecondary,
        outline = palette.hairline,
        outlineVariant = Color(0xFFE8EDE9),
        error = palette.danger,
        onError = Color.White,
        errorContainer = palette.dangerSoft,
        onErrorContainer = Color(0xFF410E0B)
    )
}

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun paletteFor(style: ThemeStyle, dark: Boolean): AppPalette = when (style) {
    ThemeStyle.BRAND -> if (dark) DarkPalette else LightPalette
    ThemeStyle.BUSINESS -> if (dark) BusinessDarkPalette else BusinessLightPalette
    ThemeStyle.TECH -> if (dark) TechDarkPalette else TechLightPalette
    ThemeStyle.AZURE -> if (dark) AzureDarkPalette else AzureLightPalette
}

@Composable
fun SuperReaderTheme(
    style: ThemeStyle = ThemeStyle.BRAND,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = paletteFor(style, darkTheme)
    CompositionLocalProvider(
        LocalAppPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = paletteScheme(palette, darkTheme),
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
