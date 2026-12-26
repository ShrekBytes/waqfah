package dev.shrekbytes.waqfah.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import dev.shrekbytes.waqfah.R

enum class AppTheme { SYSTEM, LIGHT, DARK, STONE, MATTE_BLACK, MATERIAL_LIGHT, MATERIAL_DARK }

// STONE is the only theme that ships a hand-tuned fixed accent (see
// BasePalettes), so it is the only one the picker doesn't apply to. Matte Black
// and both Material themes take the five accents exactly like Light and Dark.
val AppTheme.hasAccentPicker: Boolean
    get() = this != AppTheme.STONE

@Composable
fun AppTheme.displayName(): String = when (this) {
    AppTheme.SYSTEM -> stringResource(R.string.lang_system)
    AppTheme.LIGHT -> stringResource(R.string.theme_light)
    AppTheme.DARK -> stringResource(R.string.theme_dark)
    AppTheme.STONE -> stringResource(R.string.theme_stone)
    AppTheme.MATTE_BLACK -> stringResource(R.string.theme_matte_black)
    AppTheme.MATERIAL_LIGHT -> stringResource(R.string.theme_material_light)
    AppTheme.MATERIAL_DARK -> stringResource(R.string.theme_material_dark)
}

data class WaqfahColors(
    val background: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSoft: Color,
    val line: Color,
    val accent: Color,
    val accentInk: Color,
    val accentSoft: Color,
    val danger: Color,
)

private fun WaqfahColors.withAccent(accentColor: AccentColor, isDark: Boolean): WaqfahColors {
    val variant = if (isDark) accentColor.dark else accentColor.light
    return copy(accent = variant.accent, accentInk = variant.ink, accentSoft = variant.soft)
}

// internal so PaletteContrastTest checks the colors each theme really resolves to.
internal fun resolveColors(theme: AppTheme, isSystemDark: Boolean, accentColor: AccentColor): WaqfahColors =
    when (theme) {
        AppTheme.SYSTEM -> if (isSystemDark) BasePalettes.Dark.withAccent(accentColor, isDark = true)
        else BasePalettes.Light.withAccent(accentColor, isDark = false)
        AppTheme.LIGHT -> BasePalettes.Light.withAccent(accentColor, isDark = false)
        AppTheme.DARK -> BasePalettes.Dark.withAccent(accentColor, isDark = true)
        AppTheme.STONE -> BasePalettes.Stone
        // Matte Black is dark-only, so the accent always resolves its dark variant.
        AppTheme.MATTE_BLACK -> BasePalettes.MatteBlack.withAccent(accentColor, isDark = true)
        // Material palettes carry their accent in the surface already, so the
        // accent is part of the lookup rather than swapped in afterwards.
        AppTheme.MATERIAL_LIGHT -> BasePalettes.MaterialLight.getValue(accentColor)
        AppTheme.MATERIAL_DARK -> BasePalettes.MaterialDark.getValue(accentColor)
    }

val LocalWaqfahColors = staticCompositionLocalOf { BasePalettes.Light }

// Recursively unwraps ContextWrapper chains down to the hosting Activity.
// internal so the share flow (ui/sharing) can find the activity to attach its
// off-screen capture view to, the same way the theme itself does for bars.
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun WaqfahTheme(
    theme: AppTheme = AppTheme.SYSTEM,
    accentColor: AccentColor = AccentColor.SAGE,
    content: @Composable () -> Unit,
) {
    val colors = resolveColors(theme, isSystemInDarkTheme(), accentColor)

    // NOTE: app language is NOT applied here. Overriding LocalContext with a
    // configuration-wrapped context breaks hiltViewModel(), which needs a real
    // Activity context. Locale is applied by AppCompatDelegate instead:
    // SettingsViewModel.setAppLanguage calls setApplicationLocales, which every
    // AppCompatActivity (both hosts of this theme) picks up automatically —
    // MainActivity in place, as a configuration change.

    // enableEdgeToEdge()'s icon-contrast guess only follows system light/dark;
    // set it explicitly from whichever theme background actually resolved.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            // Both current hosts attach themselves as the ComposeView context,
            // but unwrap defensively anyway: an OEM LayoutInflater wrapper (or
            // a future non-activity host) must skip bar tinting, not crash
            // every theme application.
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val useLightIcons = colors.background.luminance() > 0.5f
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useLightIcons
            controller.isAppearanceLightNavigationBars = useLightIcons
        }
    }

    CompositionLocalProvider(LocalWaqfahColors provides colors) {
        MaterialTheme(typography = WaqfahTypography) {
            // Surface paints edge-to-edge; only the inner Box gets safe-drawing
            // insets so content clears the bars without exposing an unthemed gap.
            Surface(modifier = Modifier.fillMaxSize(), color = colors.background, contentColor = colors.ink) {
                Box(Modifier.safeDrawingPadding()) {
                    content()
                }
            }
        }
    }
}

object WaqfahTheme {
    val colors: WaqfahColors
        @Composable get() = LocalWaqfahColors.current
}
