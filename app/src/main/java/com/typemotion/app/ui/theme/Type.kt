package com.typemotion.app.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// TypeMotion typography — Cormorant (serif display) / Montserrat (sans body)
// with Poppins for UI headlines, per the UI/UX Pro Max pairing (luxury).
//
// Fonts are loaded from app/src/main/assets/fonts/ (copied there by Part 2
// from the reference app's extracted font bundle).
// EVERY file referenced here was verified to exist in that source dir:
//   fonts/CormorantGaramond-Light.ttf            (display serif; there is
//                                                  NO Cormorant Regular)
//   fonts/CormorantGaramond-SemiBoldItalic.ttf   (italic display accents)
//   fonts/Montserrat-Regular.ttf                 (body sans)
//   fonts/Poppins-Bold.ttf / Poppins-ExtraBold.ttf / Poppins-Regular.ttf
//                                                  (UI headlines / labels)
// Each load is wrapped in try/catch: a missing file falls back to
// FontFamily.Default, so a font problem can never crash the app or break
// the placeholder home screen.
// ---------------------------------------------------------------------------

private fun loadAssetFontFamily(context: android.content.Context, assetPath: String): FontFamily {
    return try {
        FontFamily(Typeface.createFromAsset(context.assets, assetPath))
    } catch (e: Exception) {
        FontFamily.Default
    }
}

/** All bundled font families, loaded once and remembered. */
object TypeMotionFonts {
    /** Cormorant Garamond Light — display serif (no Regular exists). */
    const val DisplaySerifPath = "fonts/CormorantGaramond-Light.ttf"

    /** Cormorant Garamond SemiBold Italic — italic display accents. */
    const val DisplaySerifItalicPath = "fonts/CormorantGaramond-SemiBoldItalic.ttf"

    /** Montserrat Regular — body text. */
    const val BodySansPath = "fonts/Montserrat-Regular.ttf"

    /** Poppins — UI headlines and labels. */
    const val HeadlineBoldPath = "fonts/Poppins-Bold.ttf"
    const val HeadlineExtraBoldPath = "fonts/Poppins-ExtraBold.ttf"
    const val HeadlineRegularPath = "fonts/Poppins-Regular.ttf"
}

@Composable
fun rememberTypeMotionFontFamilies(): TypeMotionFontSet {
    val context = LocalContext.current
    return remember(context) {
        TypeMotionFontSet(
            displaySerif = loadAssetFontFamily(context, TypeMotionFonts.DisplaySerifPath),
            displaySerifItalic = loadAssetFontFamily(
                context, TypeMotionFonts.DisplaySerifItalicPath
            ),
            bodySans = loadAssetFontFamily(context, TypeMotionFonts.BodySansPath),
            headlineBold = loadAssetFontFamily(context, TypeMotionFonts.HeadlineBoldPath),
            headlineExtraBold = loadAssetFontFamily(
                context, TypeMotionFonts.HeadlineExtraBoldPath
            ),
            headlineRegular = loadAssetFontFamily(
                context, TypeMotionFonts.HeadlineRegularPath
            )
        )
    }
}

data class TypeMotionFontSet(
    val displaySerif: FontFamily,
    val displaySerifItalic: FontFamily,
    val bodySans: FontFamily,
    val headlineBold: FontFamily,
    val headlineExtraBold: FontFamily,
    val headlineRegular: FontFamily
)

// --- Type scale ------------------------------------------------------------
// Default (system) families are used in the Material3 Typography object so
// Theme.kt compiles and the placeholder home renders identically even
// before Part 2 copies the fonts. Screens that want the brand fonts use
// rememberTypeMotionFontFamilies() and apply the family explicitly, e.g.
//   style = MaterialTheme.typography.displayLarge.copy(
//       fontFamily = fonts.displaySerif)
// This keeps the theme independent of asset loading (no Context needed in
// Theme.kt) and keeps every existing screen working unchanged.

val TypeMotionTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Light,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Light,
        fontSize = 45.sp,
        lineHeight = 52.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Light,
        fontSize = 36.sp,
        lineHeight = 44.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)
