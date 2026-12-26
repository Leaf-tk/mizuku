package moe.shizuku.manager.compose.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import moe.shizuku.manager.theme.ColorSource
import moe.shizuku.manager.theme.DarkMode
import moe.shizuku.manager.theme.ThemeState
import moe.shizuku.manager.theme.ThemeStore
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec as MiuixColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController as MiuixThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle as MiuixPaletteStyle

/** The active appearance configuration, readable from anywhere in the tree. */
val LocalThemeState = staticCompositionLocalOf { ThemeState() }

/** True when the app is currently rendering dark, regardless of how that was decided. */
val LocalIsDark = staticCompositionLocalOf { false }

object AppTheme {
    val state: ThemeState
        @Composable @ReadOnlyComposable get() = LocalThemeState.current

    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalIsDark.current
}

/**
 * Root theme for the whole app.
 *
 * Reads appearance settings from [ThemeStore], whose state is Compose snapshot state. Any
 * change to a setting recomposes this function and repaints the app on the next frame — no
 * activity recreation, and no restart.
 */
@Composable
fun ShizukuAppTheme(
    state: ThemeState = ThemeStore.state,
    content: @Composable () -> Unit,
) {
    val isDark = when (state.darkMode) {
        DarkMode.Light -> false
        DarkMode.Dark -> true
        DarkMode.FollowSystem -> isSystemInDarkTheme()
    }

    SystemBarsEffect(isDark)

    CompositionLocalProvider(
        LocalThemeState provides state,
        LocalIsDark provides isDark,
    ) {
        MiuixAppTheme(state, isDark, content)
    }
}

/**
 * Keeps status/navigation bar icon contrast in step with the resolved theme.
 */
@Composable
private fun SystemBarsEffect(isDark: Boolean) {
    val context = LocalContext.current
    DisposableEffect(isDark) {
        val window = (context as? Activity)?.window
        if (window != null) {
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
        onDispose { }
    }
}

@Composable
private fun MiuixAppTheme(
    state: ThemeState,
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val seed: Color? = when {
        state.colorSource == ColorSource.Custom -> Color(state.seedColor)
        state.colorSource == ColorSource.Wallpaper && supportsDynamic ->
            if (isDark) dynamicDarkColorScheme(context).primary
            else dynamicLightColorScheme(context).primary
        else -> null
    }

    val mode = if (state.isSeeded) {
        when (state.darkMode) {
            DarkMode.FollowSystem -> ColorSchemeMode.MonetSystem
            DarkMode.Light -> ColorSchemeMode.MonetLight
            DarkMode.Dark -> ColorSchemeMode.MonetDark
        }
    } else {
        when (state.darkMode) {
            DarkMode.FollowSystem -> ColorSchemeMode.System
            DarkMode.Light -> ColorSchemeMode.Light
            DarkMode.Dark -> ColorSchemeMode.Dark
        }
    }

    val paletteStyle = remember(state.paletteStyle) {
        runCatching { MiuixPaletteStyle.valueOf(state.paletteStyle.name) }
            .getOrDefault(MiuixPaletteStyle.TonalSpot)
    }
    val colorSpec = when (state.effectiveColorSpec) {
        moe.shizuku.manager.theme.ColorSpec.Spec2025 -> MiuixColorSpec.Spec2025
        moe.shizuku.manager.theme.ColorSpec.Spec2021 -> MiuixColorSpec.Spec2021
    }

    val controller = remember(mode, seed, paletteStyle, colorSpec, isDark) {
        if (seed != null) {
            MiuixThemeController(
                colorSchemeMode = mode,
                keyColor = seed,
                paletteStyle = paletteStyle,
                colorSpec = colorSpec,
                isDark = isDark,
            )
        } else {
            MiuixThemeController(colorSchemeMode = mode, isDark = isDark)
        }
    }

    MiuixTheme(controller = controller, content = content)
}
