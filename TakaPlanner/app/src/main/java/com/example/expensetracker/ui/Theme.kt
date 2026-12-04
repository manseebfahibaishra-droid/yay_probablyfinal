package com.example.expensetracker.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetracker.R

// Type: Gloock (high contrast display serif, like banknote lettering) for headings and big amounts.
// Instrument Sans for everything you read or tap. Both are bundled, so there is no download.
val Display = FontFamily(Font(R.font.gloock_regular, FontWeight.Normal))
val Body = FontFamily(
    Font(R.font.instrument_sans_regular, FontWeight.Normal),
    Font(R.font.instrument_sans_regular, FontWeight.Medium),
    Font(R.font.instrument_sans_bold, FontWeight.SemiBold),
    Font(R.font.instrument_sans_bold, FontWeight.Bold)
)

/** A size that ignores the phone's font setting (same physical size at any font scale). */
@Composable
fun fixedSp(size: Int): TextUnit = with(LocalDensity.current) { size.dp.toSp() }

private fun Density.fx(size: Int): TextUnit = size.dp.toSp()

/**
 * Headings, amounts, labels and buttons keep a fixed size, so they can never outgrow their space.
 * Only the reading text (body styles) follows the phone's font setting.
 */
private fun appTypography(d: Density): Typography {
    fun fixedDisplay(size: Int, line: Int) = TextStyle(
        fontFamily = Display, fontSize = d.fx(size), lineHeight = d.fx(line), fontWeight = FontWeight.Normal
    )
    fun fixedBody(size: Int, line: Int, w: FontWeight = FontWeight.Bold) = TextStyle(
        fontFamily = Body, fontSize = d.fx(size), lineHeight = d.fx(line), fontWeight = w
    )
    fun scaledBody(size: Int, line: Int) = TextStyle(
        fontFamily = Body, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Normal
    )
    return Typography(
        displayLarge = fixedDisplay(56, 60),
        displayMedium = fixedDisplay(48, 52),
        displaySmall = fixedDisplay(44, 48),
        headlineLarge = fixedDisplay(34, 40),
        headlineMedium = fixedDisplay(30, 36),
        headlineSmall = fixedDisplay(26, 32),
        titleLarge = fixedDisplay(23, 29),
        titleMedium = fixedDisplay(20, 26),
        titleSmall = fixedBody(18, 24),
        bodyLarge = scaledBody(18, 26),
        bodyMedium = scaledBody(17, 24),
        bodySmall = scaledBody(15, 21),
        labelLarge = fixedBody(17, 22),
        labelMedium = fixedBody(15, 20),
        labelSmall = fixedBody(14, 18)
    )
}

/**
 * Small fixed sizes for the dense screens (Today, Deep dive, Vault). The activity pins the font
 * scale to 1, so these never grow with the phone's font setting.
 */
object CT {
    val big = TextStyle(fontFamily = Display, fontSize = 30.sp, lineHeight = 34.sp)
    val bigSub = TextStyle(fontFamily = Display, fontSize = 15.sp, lineHeight = 20.sp)
    val mid = TextStyle(fontFamily = Display, fontSize = 22.sp, lineHeight = 26.sp)
    val title = TextStyle(fontFamily = Display, fontSize = 18.sp, lineHeight = 22.sp)
    val value = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp)
    val row = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp)
    val input = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp)
    val chip = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
    val label = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp)
    val sub = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 10.sp, lineHeight = 13.sp)
    val nav = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp)
}

/** Smaller scale for the system date picker, which is built for 14 to 16sp text. */
fun Typography.compactForPicker(d: Density): Typography = copy(
    headlineLarge = headlineLarge.copy(fontSize = d.fx(26), lineHeight = d.fx(32)),
    headlineMedium = headlineMedium.copy(fontSize = d.fx(24), lineHeight = d.fx(30)),
    headlineSmall = headlineSmall.copy(fontSize = d.fx(22), lineHeight = d.fx(28)),
    titleLarge = titleLarge.copy(fontSize = d.fx(20), lineHeight = d.fx(26)),
    titleMedium = titleMedium.copy(fontSize = d.fx(18), lineHeight = d.fx(24)),
    titleSmall = titleSmall.copy(fontSize = d.fx(15), lineHeight = d.fx(20)),
    bodyLarge = bodyLarge.copy(fontSize = d.fx(16), lineHeight = d.fx(22)),
    bodyMedium = bodyMedium.copy(fontSize = d.fx(15), lineHeight = d.fx(20)),
    bodySmall = bodySmall.copy(fontSize = d.fx(13), lineHeight = d.fx(18)),
    labelLarge = labelLarge.copy(fontSize = d.fx(15), lineHeight = d.fx(20)),
    labelMedium = labelMedium.copy(fontSize = d.fx(13), lineHeight = d.fx(18)),
    labelSmall = labelSmall.copy(fontSize = d.fx(12), lineHeight = d.fx(16))
)

// Small radii only: 4dp on controls, 6dp on panels.
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

/** Colours the Material scheme has no slot for. */
@Immutable
data class Extra(
    val line: Color,        // 1dp borders and dividers
    val hero: Color,        // the "today left" panel
    val onHero: Color,
    val heroOver: Color,    // same panel when today is overspent
    val vault: Color        // vault panel
)

val LocalExtra = staticCompositionLocalOf {
    Extra(Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified)
}

// AMOLED: the window is pure black. Panels are a hair lighter and outlined so each section reads on its own.
private val BlackColors = darkColorScheme(
    primary = Color(0xFF6CCBE0),
    onPrimary = Color(0xFF04262E),
    primaryContainer = Color(0xFF0E3A46),
    onPrimaryContainer = Color(0xFFD6F0F7),
    secondary = Color(0xFFE5B86A),
    onSecondary = Color(0xFF2E1D04),
    secondaryContainer = Color(0xFF4A3410),
    onSecondaryContainer = Color(0xFFF3DFB8),
    background = Color(0xFF000000),
    onBackground = Color(0xFFEAF5F8),
    surface = Color(0xFF0B1012),
    onSurface = Color(0xFFEAF5F8),
    surfaceVariant = Color(0xFF16201F),
    onSurfaceVariant = Color(0xFFBBD5DC),
    surfaceTint = Color.Transparent,
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF1A2326),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0B1012),
    surfaceContainer = Color(0xFF0F1618),
    surfaceContainerHigh = Color(0xFF141C1F),
    surfaceContainerHighest = Color(0xFF1A2326),
    outline = Color(0xFF8CB0BB),
    outlineVariant = Color(0xFF3D5A64),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3A0905),
    errorContainer = Color(0xFF5C1511),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFEAF5F8),
    inverseOnSurface = Color(0xFF000000),
    inversePrimary = Color(0xFF0B5E70)
)

private val BlackExtra = Extra(
    line = Color(0xFF3D5A64),
    hero = Color(0xFF0B5E70),
    onHero = Color(0xFFFFFFFF),
    heroOver = Color(0xFF8C1D18),
    vault = Color(0xFF07100D)
)

@Composable
fun ExpenseTheme(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val typography = remember(density.density, density.fontScale) { appTypography(density) }
    CompositionLocalProvider(LocalExtra provides BlackExtra) {
        MaterialTheme(
            colorScheme = BlackColors,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
