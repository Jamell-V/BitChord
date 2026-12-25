package com.music.bitchord.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppFont

// Apple Music's signature red. No longer the primary accent, but kept for the
// spots (Replay's rank badge) that want that specific red regardless of theme.
val AccentRed = Color(0xFFFA2D48)

private val DarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0D0D0F),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF8E8E93),
    outline = Color(0xFF2C2C2E),
)

private val LightColors = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF7F7F9),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF6E6E73),
    outline = Color(0xFFE5E5EA),
)

/**
 * SF Pro Display, the face Apple Music itself is set in, drawn one weight
 * lighter than it is asked for.
 *
 * Measured against Apple Music's own screens, every weight here came out a
 * cut heavier than the same text there: its titles are Semibold where these
 * asked for Bold, its metadata Medium where these asked for Semibold. The
 * shift is made once, in the family, so it reaches the type scale and every
 * weight set in place alike and keeps the steps between them: Heavy draws
 * Bold, Bold draws Semibold, Semibold draws Medium, Medium draws Regular.
 * Regular stays Regular — no lighter cut is bundled, and Apple's body text is
 * Regular too. A FontWeight in this app therefore names the step it sits at in
 * the scale, not the cut it draws.
 *
 * Compose synthesises nothing, so a weight outside these falls back to the
 * nearest one listed.
 */
val SFProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_regular, FontWeight.W500),
    Font(R.font.sf_pro_display_medium, FontWeight.W600),
    Font(R.font.sf_pro_display_semibold, FontWeight.W700),
    Font(R.font.sf_pro_display_bold, FontWeight.W800),
)

/*
 * Letter spacing measured off Apple Music's own screens: the spacing the
 * bundled Display cut needs, at the weight it draws, to set a line to the
 * width Apple sets it. Apple sets text under 20pt in SF Pro Text, which is
 * spaced looser than Display, so the small sizes open up — about +0.25 to
 * +0.4 at 12 to 14 — and the spacing closes as the size grows, to just under
 * nothing for semibold titles at 18 to 24. The large titles had nothing to
 * measure against and follow the same trend.
 */
private val BitChordTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.25).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = 0.05.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp, letterSpacing = 0.25.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp, letterSpacing = 0.3.sp),
).withFamily(SFProDisplay)

/**
 * SF Pro Display as the app first shipped it, before [SFProDisplay] moved every
 * weight a cut lighter: each weight draws its own cut, Heavy included. Kept for
 * [AppFont.LEGACY].
 */
val SFProDisplayLegacy = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_medium, FontWeight.W500),
    Font(R.font.sf_pro_display_semibold, FontWeight.W600),
    Font(R.font.sf_pro_display_bold, FontWeight.W700),
    Font(R.font.sf_pro_display_heavy, FontWeight.W800),
)

// Heavy, tight typography — the original scale [AppFont.LEGACY] restores.
private val LegacyTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = (-0.2).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp),
).withFamily(SFProDisplayLegacy)

/**
 * Allo, Dial's own typeface: one variable file drawn at each weight the scale
 * asks for, at Dial's default roundness (50) and optical size (25).
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val AlloFamily = FontFamily(
    (1..9).map { step ->
        val asked = step * 100
        Font(
            R.font.allo_variable,
            weight = FontWeight(asked),
            variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                androidx.compose.ui.text.font.FontVariation.weight(asked),
                androidx.compose.ui.text.font.FontVariation.Setting("ROND", 50f),
                androidx.compose.ui.text.font.FontVariation.Setting("opsz", 25f),
            ),
        )
    },
)

// ── Audiomix: Prism's look ─────────────────────────────────────────────────
// Ported from Prism (github.com/Yigder/Prism, GPL-3.0-or-later): its typefaces,
// its type scale, its ink and its soft corners.

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun prismFamily(res: Int, lighten: Int = 0, vararg extra: androidx.compose.ui.text.font.FontVariation.Setting) = FontFamily(
    listOf(200, 300, 400, 500, 600, 700, 800, 900).map { w ->
        Font(
            res, FontWeight(w), androidx.compose.ui.text.font.FontStyle.Normal,
            variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
                androidx.compose.ui.text.font.FontVariation.weight((w - lighten).coerceAtLeast(100)), *extra,
            ),
        )
    },
)

private val prismFamilies = HashMap<AppFont, FontFamily>()

/** The typeface for one of Prism's [AppFont]s, made once. */
fun prismFontFamily(font: AppFont): FontFamily = synchronized(prismFamilies) {
    prismFamilies.getOrPut(font) {
        when (font) {
            AppFont.MANROPE -> prismFamily(R.font.prism_manrope)
            AppFont.JAKARTA -> prismFamily(R.font.prism_plus_jakarta_sans)
            AppFont.URBANIST -> prismFamily(R.font.prism_urbanist)
            AppFont.NUNITO -> prismFamily(R.font.prism_nunito)
            // Fraunces at a middle optical size, without its wonky letters, a step lighter so it sits with the rest.
            AppFont.FRAUNCES -> prismFamily(
                R.font.prism_fraunces, 100,
                androidx.compose.ui.text.font.FontVariation.Setting("opsz", 48f),
                androidx.compose.ui.text.font.FontVariation.Setting("WONK", 0f),
            )
            AppFont.GEIST -> prismFamily(R.font.prism_geist_mono)
            AppFont.ATKINSON -> prismFamily(R.font.prism_atkinson_hyperlegible_next)
            else -> prismFamily(R.font.prism_outfit)
        }
    }
}

/**
 * Prism's type scale: thin and large at the top, calm in the middle, firm only for
 * the small labels. Nothing under 400 below 21sp, so thin strokes never blur.
 */
private fun prismTypography(family: FontFamily): Typography {
    fun style(size: Float, line: Float, weight: Int, trk: Float = 0f) = TextStyle(
        fontFamily = family, fontSize = size.sp, lineHeight = line.sp,
        fontWeight = FontWeight(weight), letterSpacing = androidx.compose.ui.unit.TextUnit(trk, androidx.compose.ui.unit.TextUnitType.Em),
    )
    return Typography(
        displayLarge = style(56f, 60f, 200, -0.03f),
        displayMedium = style(44f, 50f, 200, -0.025f),
        displaySmall = style(36f, 42f, 200, -0.02f),
        headlineLarge = style(36f, 42f, 200, -0.02f),
        headlineMedium = style(28f, 34f, 300, -0.015f),
        headlineSmall = style(24f, 30f, 300, -0.01f),
        titleLarge = style(22f, 28f, 300, -0.01f),
        titleMedium = style(16f, 22f, 500, -0.003f),
        titleSmall = style(14f, 20f, 500),
        bodyLarge = style(16f, 22f, 400),
        bodyMedium = style(14.5f, 20f, 400),
        bodySmall = style(13f, 18f, 400, 0.003f),
        labelLarge = style(14f, 18f, 500, 0.01f),
        labelMedium = style(12.5f, 16f, 500, 0.02f),
        labelSmall = style(11.5f, 14f, 500, 0.05f),
    )
}

/** Prism's soft corners, for dialogs, sheets, menus, cards and fields. */
private val PrismShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
)

/** Prism's ink: near-black words and calm grey notes on a light page, soft white on a dark one. */
private fun androidx.compose.material3.ColorScheme.withPrismInk(dark: Boolean): androidx.compose.material3.ColorScheme =
    if (!dark) copy(
        onBackground = Color(0xFF141414), onSurface = Color(0xFF141414),
        onSurfaceVariant = Color(0xFF575757), outline = Color(0xFF858585), outlineVariant = Color(0xFFD1D1D1),
    ) else copy(
        onBackground = Color(0xFFF2F2F2), onSurface = Color(0xFFF2F2F2),
        onSurfaceVariant = Color(0xFFBDBDBD), outline = Color(0xFF737373), outlineVariant = Color(0xFF424242),
    )

/** Material 3's tonal colours, grown from the app's blue. */
private fun androidx.compose.material3.ColorScheme.material(dark: Boolean): androidx.compose.material3.ColorScheme {
    fun g(l: Float) = Color(l, l, l)
    return if (!dark) copy(
        background = g(0.985f), surface = g(0.985f), onBackground = Color(0xFF1A1B21), onSurface = Color(0xFF1A1B21),
        primary = Color(0xFF3B5BA8), onPrimary = Color.White, primaryContainer = Color(0xFFDBE1FF), onPrimaryContainer = Color(0xFF001A4D),
        secondary = Color(0xFF585E71), onSecondary = Color.White, secondaryContainer = Color(0xFFDCE2FA), onSecondaryContainer = Color(0xFF151B2C),
        tertiary = Color(0xFF735572), onTertiary = Color.White, tertiaryContainer = Color(0xFFFED7F9), onTertiaryContainer = Color(0xFF2A122C),
        surfaceVariant = Color(0xFFE2E2EC), onSurfaceVariant = Color(0xFF45464F), outline = Color(0xFF757680), outlineVariant = Color(0xFFC5C6D0),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF3F3FA), surfaceContainer = Color(0xFFEDEEF6),
        surfaceContainerHigh = Color(0xFFE8E8F1), surfaceContainerHighest = Color(0xFFE2E2EB), surfaceTint = Color(0xFF3B5BA8),
    ) else copy(
        background = g(0.055f), surface = g(0.055f), onBackground = Color(0xFFE3E1E9), onSurface = Color(0xFFE3E1E9),
        primary = Color(0xFFB3C5FF), onPrimary = Color(0xFF0A2A6B), primaryContainer = Color(0xFF22417F), onPrimaryContainer = Color(0xFFDBE1FF),
        secondary = Color(0xFFC0C6DD), onSecondary = Color(0xFF2A3042), secondaryContainer = Color(0xFF404659), onSecondaryContainer = Color(0xFFDCE2F9),
        tertiary = Color(0xFFE1BBDD), onTertiary = Color(0xFF422741), tertiaryContainer = Color(0xFF5A3D59), onTertiaryContainer = Color(0xFFFED7F9),
        surfaceVariant = Color(0xFF45464F), onSurfaceVariant = Color(0xFFC5C6D0), outline = Color(0xFF8F909A), outlineVariant = Color(0xFF45464F),
        surfaceContainerLowest = g(0.04f), surfaceContainerLow = Color(0xFF1A1B21), surfaceContainer = Color(0xFF1E1F25),
        surfaceContainerHigh = Color(0xFF282A2F), surfaceContainerHighest = Color(0xFF33343A), surfaceTint = Color(0xFFB3C5FF),
    )
}

/** Applies [family] to every style in the scale, so nothing is left on Roboto. */
private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BitChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.DEFAULT,
    content: @Composable () -> Unit,
) {
    // Audiomix: Settings → Customize → Accent colour.
    val accent by com.music.bitchord.ui.Customize.accent.collectAsState()
    val darkStyle by com.music.bitchord.ui.Customize.darkStyle.collectAsState()
    val lightStyle by com.music.bitchord.ui.Customize.lightStyle.collectAsState()
    val boldText by com.music.bitchord.ui.Customize.boldText.collectAsState()
    // Audiomix looks: the page colour behind everything, for dark and light mode.
    val ownBase = if (darkTheme) {
        when (darkStyle) {
            1 -> DarkColors.copy(background = Color(0xFF141416), surface = Color(0xFF1B1B1F), surfaceVariant = Color(0xFF26262B))
            2 -> DarkColors.copy(background = Color(0xFF0A0F1E), surface = Color(0xFF101830), surfaceVariant = Color(0xFF18223D))
            3 -> DarkColors.copy(background = Color(0xFF0B1410), surface = Color(0xFF111D17), surfaceVariant = Color(0xFF1A2A22))
            4 -> DarkColors.copy(background = Color(0xFF140B1F), surface = Color(0xFF1C1229), surfaceVariant = Color(0xFF2A1C3B))
            else -> DarkColors
        }
    } else {
        when (lightStyle) {
            1 -> LightColors.copy(background = Color(0xFFFBF7F0), surface = Color(0xFFF6F0E6), surfaceVariant = Color(0xFFF1E9DC))
            2 -> LightColors.copy(background = Color(0xFFF5F8FD), surface = Color(0xFFEEF3FB), surfaceVariant = Color(0xFFE6EDF8))
            // Prism: soft grey-white page, white cards.
            3 -> LightColors.copy(background = Color(0xFFEDECEF), surface = Color(0xFFF6F5F8), surfaceVariant = Color(0xFFFFFFFF))
            4 -> LightColors.copy(background = Color(0xFFFFF1EC), surface = Color(0xFFFFF7F3), surfaceVariant = Color(0xFFFFE6DC))
            // Audiomix: a soft warm grey with white cards, measured from Prism's own screens.
            5 -> LightColors.copy(background = Color(0xFFEEEBEA), surface = Color(0xFFFFFFFF), surfaceVariant = Color(0xFFF5F3F2))
            else -> LightColors
        }
    }
    // Audiomix: Orion Store's palettes colour the whole app — light, dark, dusk or OLED.
    val orionPick by com.music.bitchord.ui.Customize.orionPalette.collectAsState()
    val darkTone by com.music.bitchord.ui.Customize.darkTone.collectAsState()
    val base = ORION_PALETTES.getOrNull(orionPick)?.scheme(
        if (!darkTheme) "light" else when (darkTone) { 1 -> "dusk"; 2 -> "oled"; else -> "dark" },
    ) ?: ownBase
    val accentColor = AUDIOMIX_ACCENTS.getOrNull(accent)
    // Audiomix: the Spotify, Apple Music and Tidal looks recolour the whole app, every screen and menu.
    val appLook by com.music.bitchord.ui.Customize.appLook.collectAsState()
    val tinted = when (appLook) {
        1 -> base.copy(
            background = Color(0xFF121212), surface = Color(0xFF1A1A1A), surfaceVariant = Color(0xFF2A2A2A),
            primary = Color(0xFF6A44F0), onPrimary = Color.White,
        )
        3 -> base.copy(
            background = Color(0xFF000000), surface = Color(0xFF0D0D0D), surfaceVariant = Color(0xFF1C1C1E),
            primary = Color(0xFF00FFFF), onPrimary = Color.Black,
        )
        2 -> base.copy(primary = Color(0xFFFA2D48))
        else -> null
    }
    // Audiomix: a chosen Home design dresses every screen in its palette.
    val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
    val designed = design?.palette?.let { designColorScheme(it) }
    var scheme = designed ?: tinted ?: if (accentColor == null) base else base.copy(primary = accentColor)
    // Audiomix: a quiet background sets the page and the ink that reads on it.
    val backdropPick by com.music.bitchord.ui.Customize.backdrop.collectAsState()
    com.music.bitchord.ui.Backdrops.all.getOrNull(backdropPick - 1)?.let { b ->
        scheme = scheme.copy(
            background = b.page, onBackground = b.fg, surface = b.card, onSurface = b.fg,
            surfaceVariant = b.card, onSurfaceVariant = b.mute,
        )
    }
    // Audiomix: the Soft light look is the page itself, warm grey #EEEBEA, under every design.
    // Only the page changes: a design's accent, ink and card colours stay its own.
    if (!darkTheme && lightStyle == 5 && backdropPick == 0 && scheme.background.luminance() > 0.5f) {
        val soft = Color(0xFFEEEBEA)
        scheme = scheme.copy(background = soft, surface = soft)
    }
    // Prism's ink, wherever the page is the plain one (no design or backdrop painting its own).
    if (font.isPrism && backdropPick == 0 && (scheme.background.luminance() > 0.5f) == !darkTheme) {
        scheme = scheme.withPrismInk(darkTheme)
    }
    // Audiomix: Material 3's colours in the app's blue on the default look.
    if (appLook == 4 && backdropPick == 0 && design == null) scheme = scheme.material(darkTheme)
    MaterialTheme(
        colorScheme = scheme,
        typography = (when (font) {
            AppFont.ALLO -> LegacyTypography.withFamily(AlloFamily)
            AppFont.DEFAULT -> BitChordTypography
            AppFont.LEGACY -> LegacyTypography
            // Audiomix: the phone's own fonts, set at the same sizes and weights.
            AppFont.ANDROID -> BitChordTypography.withFamily(FontFamily.SansSerif)
            AppFont.CONDENSED -> BitChordTypography.withFamily(
                FontFamily(androidx.compose.ui.text.font.Font(androidx.compose.ui.text.font.DeviceFontFamilyName("sans-serif-condensed"))),
            )
            AppFont.SERIF -> BitChordTypography.withFamily(FontFamily.Serif)
            AppFont.MONO -> BitChordTypography.withFamily(FontFamily.Monospace)
            else -> prismTypography(prismFontFamily(font))
        }).let { if (boldText == 1) it.bolder() else it },
        shapes = if (font.isPrism) PrismShapes else MaterialTheme.shapes,
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalRippleConfiguration provides androidx.compose.material3.RippleConfiguration(color = Color(0xFF4C6FD0)),
                content = {
                    // Inside the other, so it stands in for the ripple MaterialTheme sets.
                    if (appLook == 4) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.foundation.LocalIndication provides SoftPress,
                            content = content,
                        )
                    } else {
                        content()
                    }
                },
            )
        },
    )
}

/**
 * Draws the status and navigation bar glyphs dark or light.
 *
 * `enableEdgeToEdge()` decides this from the *system* dark-mode setting, which
 * is the wrong input the moment the in-app theme disagrees with it: Light theme
 * on a phone in dark mode left white icons on a white bar, invisible. The bars
 * have to follow the content the app is actually painting. The player supplies
 * its own stable light-icon value and paints contrast behind it; every other
 * surface follows the theme. Hence a parameter rather than reading it here.
 */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}


/** Audiomix accent colours, by Customize index; 0 keeps the classic black and white. */
val AUDIOMIX_ACCENTS: List<androidx.compose.ui.graphics.Color?> = listOf(
    null,
    androidx.compose.ui.graphics.Color(0xFFE07A9A),
    androidx.compose.ui.graphics.Color(0xFFE38B72),
    androidx.compose.ui.graphics.Color(0xFF9B86D6),
    androidx.compose.ui.graphics.Color(0xFF6F9BD8),
    androidx.compose.ui.graphics.Color(0xFF6FB58A),
    androidx.compose.ui.graphics.Color(0xFFD4AA4F),
    androidx.compose.ui.graphics.Color(0xFFD47A74),
    androidx.compose.ui.graphics.Color(0xFF6DB596),
    androidx.compose.ui.graphics.Color(0xFFB0845A),
)

/** Audiomix "Bold text": every style one weight step heavier. */
private fun Typography.bolder(): Typography {
    fun TextStyle.up() = copy(fontWeight = FontWeight(((fontWeight ?: FontWeight.Normal).weight + 200).coerceAtMost(900)))
    return Typography(
        displayLarge = displayLarge.up(), displayMedium = displayMedium.up(), displaySmall = displaySmall.up(),
        headlineLarge = headlineLarge.up(), headlineMedium = headlineMedium.up(), headlineSmall = headlineSmall.up(),
        titleLarge = titleLarge.up(), titleMedium = titleMedium.up(), titleSmall = titleSmall.up(),
        bodyLarge = bodyLarge.up(), bodyMedium = bodyMedium.up(), bodySmall = bodySmall.up(),
        labelLarge = labelLarge.up(), labelMedium = labelMedium.up(), labelSmall = labelSmall.up(),
    )
}

/** Audiomix: the whole app's colours for a Home design's palette. */
fun designColorScheme(p: com.music.bitchord.ui.DesignPalette): androidx.compose.material3.ColorScheme {
        val b = if (p.dark) DarkColors else LightColors
        val onAc = com.music.bitchord.ui.HomeDesigns.onAccent(p.accent)
        return b.copy(
            primary = p.accent, onPrimary = onAc, secondary = p.accent, onSecondary = onAc, tertiary = p.accent,
            primaryContainer = p.accent.copy(alpha = 0.18f).compositeOver(p.page), onPrimaryContainer = p.fg,
            background = p.page, onBackground = p.fg,
            surface = p.page, onSurface = p.fg,
            surfaceVariant = p.card, onSurfaceVariant = p.mute,
            surfaceContainer = p.card, surfaceContainerHigh = p.card, surfaceContainerHighest = p.card,
            surfaceContainerLow = p.card, surfaceContainerLowest = p.card,
            outline = p.fg.copy(alpha = 0.12f), outlineVariant = p.fg.copy(alpha = 0.08f),
            inverseSurface = p.fg, inverseOnSurface = p.page,
        )
    }
