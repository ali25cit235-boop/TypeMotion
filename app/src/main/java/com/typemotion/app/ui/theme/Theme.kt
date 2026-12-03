package com.typemotion.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------
// TypeMotion — Liquid Glass design system (Part 1: Theme Foundation).
//
// Locked decisions: NO ads, NO meme/copyrighted stickers, watermark
// "TypeMotion", NO BLUE anywhere in the UI.
//
// Frosted translucency only: semi-transparent surfaces + hairline borders +
// soft shadows over a rich gradient background (see GlassBackground).
// There is NO system Liquid Glass on Android, and NO AGSL refraction
// shader is used (too risky for minSdk 26). See DESIGN_TOKENS.md.
// ---------------------------------------------------------------------------

// --- Locked palette --------------------------------------------------------

// Light mode — warm charcoal / warm ivory / champagne gold. Muted tokens
// were warmed from the skill search (#E8ECF0 -> #E7E5E4,
// #475569 -> #57534E) so the palette contains ZERO blue.
val TypeMotionLightPrimary = Color(0xFF1C1917)      // warm charcoal
val TypeMotionLightOnPrimary = Color(0xFFFFFFFF)
val TypeMotionLightSecondary = Color(0xFF44403C)
val TypeMotionLightAccentGold = Color(0xFFA16207)   // CTA gold
val TypeMotionLightBackground = Color(0xFFFAFAF9)   // warm ivory
val TypeMotionLightForeground = Color(0xFF0C0A09)
val TypeMotionLightCard = Color(0xFFFFFFFF)
val TypeMotionLightBorder = Color(0xFFD6D3D1)
val TypeMotionLightMuted = Color(0xFFE7E5E4)
val TypeMotionLightMutedForeground = Color(0xFF57534E)
val TypeMotionDestructive = Color(0xFFDC2626)      // red, destructive only

// Dark mode — champagne gold brightened so gold text stays >= 4.5:1.
val TypeMotionDarkBackground = Color(0xFF0C0A09)
val TypeMotionDarkSurface = Color(0xFF1C1917)
val TypeMotionDarkForeground = Color(0xFFFAFAF9)
val TypeMotionDarkAccentGold = Color(0xFFCA8A04)   // champagne gold
val TypeMotionDarkMuted = Color(0xFF292524)
val TypeMotionDarkMutedForeground = Color(0xFFA8A29E)
// Dark glass tokens are white alpha over the background (see GlassTokens).
val TypeMotionDarkCardAlpha = 0.08f
val TypeMotionDarkBorderAlpha = 0.12f

private val LightColors = lightColorScheme(
    primary = TypeMotionLightPrimary,
    onPrimary = TypeMotionLightOnPrimary,
    primaryContainer = TypeMotionLightMuted,
    onPrimaryContainer = TypeMotionLightForeground,
    secondary = TypeMotionLightSecondary,
    onSecondary = TypeMotionLightOnPrimary,
    secondaryContainer = TypeMotionLightMuted,
    onSecondaryContainer = TypeMotionLightForeground,
    tertiary = TypeMotionLightAccentGold,
    onTertiary = TypeMotionLightOnPrimary,
    tertiaryContainer = TypeMotionLightMuted,
    onTertiaryContainer = TypeMotionLightAccentGold,
    error = TypeMotionDestructive,
    onError = TypeMotionLightOnPrimary,
    errorContainer = TypeMotionLightMuted,
    onErrorContainer = TypeMotionDestructive,
    background = TypeMotionLightBackground,
    onBackground = TypeMotionLightForeground,
    surface = TypeMotionLightCard,
    onSurface = TypeMotionLightForeground,
    surfaceVariant = TypeMotionLightMuted,
    onSurfaceVariant = TypeMotionLightMutedForeground,
    surfaceTint = TypeMotionLightAccentGold,
    inverseSurface = TypeMotionDarkSurface,
    inverseOnSurface = TypeMotionDarkForeground,
    inversePrimary = TypeMotionDarkAccentGold,
    outline = TypeMotionLightBorder,
    outlineVariant = TypeMotionLightMuted,
    scrim = Color(0xFF0C0A09)
)

private val DarkColors = darkColorScheme(
    primary = TypeMotionDarkForeground,
    onPrimary = TypeMotionDarkBackground,
    primaryContainer = TypeMotionDarkMuted,
    onPrimaryContainer = TypeMotionDarkForeground,
    secondary = TypeMotionDarkMutedForeground,
    onSecondary = TypeMotionDarkBackground,
    secondaryContainer = TypeMotionDarkMuted,
    onSecondaryContainer = TypeMotionDarkForeground,
    tertiary = TypeMotionDarkAccentGold,
    onTertiary = TypeMotionDarkBackground,
    tertiaryContainer = TypeMotionDarkMuted,
    onTertiaryContainer = TypeMotionDarkAccentGold,
    error = TypeMotionDestructive,
    onError = TypeMotionLightOnPrimary,
    errorContainer = TypeMotionDarkMuted,
    onErrorContainer = TypeMotionDestructive,
    background = TypeMotionDarkBackground,
    onBackground = TypeMotionDarkForeground,
    surface = TypeMotionDarkSurface,
    onSurface = TypeMotionDarkForeground,
    surfaceVariant = TypeMotionDarkMuted,
    onSurfaceVariant = TypeMotionDarkMutedForeground,
    surfaceTint = TypeMotionDarkAccentGold,
    inverseSurface = TypeMotionLightBackground,
    inverseOnSurface = TypeMotionLightForeground,
    inversePrimary = TypeMotionLightAccentGold,
    outline = Color.White.copy(alpha = TypeMotionDarkBorderAlpha),
    outlineVariant = TypeMotionDarkMuted,
    scrim = Color(0xFF000000)
)

// --- Theme mode ------------------------------------------------------------

enum class ThemeMode { LIGHT, DARK }

/**
 * State holder for the app theme mode. Part 3+ can hoist this to the
 * Activity / ViewModel and persist the choice (e.g. DataStore) without
 * changing any component API — the theme is driven by this one value.
 */
@Composable
fun rememberTypeMotionThemeMode(
    initial: ThemeMode = ThemeMode.LIGHT
): MutableState<ThemeMode> = remember { mutableStateOf(initial) }

/** True when the current TypeMotionTheme is dark. Glass components read
 *  this instead of guessing from colours, so light/dark stay correct
 *  even when the mode is app-controlled rather than system-controlled. */
val LocalTypeMotionDark = compositionLocalOf { false }

/**
 * Text-based segmented pill toggle: "Light | Dark".
 * No icon dependency. Minimum touch height 48dp per row.
 */
@Composable
fun ThemeModeToggle(
    mode: ThemeMode,
    onModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(GlassTokens.RadiusPill)
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(GlassTokens.BorderWidth, MaterialTheme.colorScheme.outline, shape)
            .padding(GlassTokens.SpacingXxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThemeMode.values().forEach { candidate ->
            val selected = candidate == mode
            Box(
                modifier = Modifier
                    .height(GlassTokens.MinTouchTarget - GlassTokens.SpacingXxs * 2)
                    .clip(RoundedCornerShape(GlassTokens.RadiusPill - GlassTokens.SpacingXxs))
                    .background(
                        if (selected) MaterialTheme.colorScheme.tertiary
                        else Color.Transparent
                    )
                    .clickable { onModeChange(candidate) }
                    .padding(
                        horizontal = GlassTokens.SpacingMd,
                        vertical = GlassTokens.SpacingXs
                    )
                    .semantics { this.selected = selected },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (candidate == ThemeMode.LIGHT) "Light" else "Dark",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onTertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// --- Theme -----------------------------------------------------------------

/**
 * TypeMotion theme. Signature kept exactly as MainActivity calls it:
 * TypeMotionTheme(darkTheme, content). The ThemeMode overload below is
 * additive only — nothing existing was changed.
 */
@Composable
fun TypeMotionTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTypeMotionDark provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = TypeMotionTypography,
            content = content
        )
    }
}

/** ThemeMode overload — same theme, driven by the persisted mode state. */
@Composable
fun TypeMotionTheme(
    mode: ThemeMode,
    content: @Composable () -> Unit
) {
    TypeMotionTheme(darkTheme = mode == ThemeMode.DARK, content = content)
}

// --- Glass tokens ----------------------------------------------------------
// ONE source of truth for every glass value. Components must read these
// (never hardcode colours, alphas, radii or sizes) so Steps 2-6 can reuse
// the same tokens and the whole app stays consistent.

object GlassTokens {
    // Frosted surface alphas (applied over GlassBackground's rich gradient).
    const val SurfaceAlphaLight = 0.72f   // white surface, light mode
    const val SurfaceAlphaDark = 0.08f    // white at 8%, dark mode
    const val SurfaceStrongAlphaLight = 0.85f
    const val SurfaceStrongAlphaDark = 0.14f
    const val BorderAlphaLight = 1.0f     // light border is the solid token
    const val BorderAlphaDark = 0.12f     // white at 12%, dark mode

    // Shape.
    val RadiusCard = 20.dp
    val RadiusPill = 999.dp
    val RadiusSheet = 28.dp
    val RadiusChip = 999.dp
    val BorderWidth = 1.dp

    // Elevation (soft shadows; glass depth comes from translucency first).
    val ElevationCard = 8.dp
    val ElevationNav = 12.dp
    val ElevationSheet = 16.dp

    // Spacing scale (4dp base).
    val SpacingXxs = 4.dp
    val SpacingXs = 8.dp
    val SpacingSm = 12.dp
    val SpacingMd = 16.dp
    val SpacingLg = 24.dp
    val SpacingXl = 32.dp

    // Accessibility: minimum touch target (UI/UX Pro Max priority 2).
    val MinTouchTarget = 48.dp

    // Motion — the ONE motion language for the whole app (Steps 2-6 reuse
    // these values; see DESIGN_TOKENS.md). Animate transform + opacity
    // only; never width/height. Respect reduced motion where the platform
    // exposes it (no auto-playing looping motion without a pause path).
    const val PressScale = 0.96f
    const val SpringDampingRatio = 0.7f
    const val SpringStiffnessMedium = 400f
    const val SpringStiffnessLow = 200f
    const val DurationFastMs = 150
    const val DurationStandardMs = 250
    const val DurationSlowMs = 400
}

/** Glass surface colour for the current theme (translucent by design). */
@Composable
fun glassSurfaceColor(strong: Boolean = false): Color {
    val isDark = LocalTypeMotionDark.current
    return if (isDark) {
        Color.White.copy(
            alpha = if (strong) GlassTokens.SurfaceStrongAlphaDark
            else GlassTokens.SurfaceAlphaDark
        )
    } else {
        Color.White.copy(
            alpha = if (strong) GlassTokens.SurfaceStrongAlphaLight
            else GlassTokens.SurfaceAlphaLight
        )
    }
}

/** Hairline glass border colour for the current theme. */
@Composable
fun glassBorderColor(): Color {
    val isDark = LocalTypeMotionDark.current
    return if (isDark) {
        Color.White.copy(alpha = GlassTokens.BorderAlphaDark)
    } else {
        MaterialTheme.colorScheme.outline
    }
}
