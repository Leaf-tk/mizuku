package moe.shizuku.manager.compose.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Immutable
data class ServiceStatusPalette(
    val container: Color,
    val content: Color,
    val symbol: Color,
)

enum class HomeActionKind { Stop, Restart }

@Immutable
data class HomeActionPalette(
    val container: Color,
    val content: Color,
)

/** Service semantics remain recognisable when wallpaper colours change. */
@Composable
@ReadOnlyComposable
fun serviceStatusPalette(running: Boolean, pending: Boolean): ServiceStatusPalette {
    val colors = MiuixTheme.colorScheme
    val dark = LocalIsDark.current
    val container = when {
        pending -> if (dark) Color(0xFF3A3420) else Color(0xFFFFF8E1)
        running && MiuixTheme.isDynamicColor -> colors.secondaryContainer
        running -> if (dark) Color(0xFF1A3825) else Color(0xFFDFFAE4)
        else -> if (dark) Color(0xFF381A1A) else Color(0xFFFAEEEE)
    }
    val symbol = when {
        pending -> if (dark) Color(0xFFF9A825) else Color(0xFFFFB300)
        running && MiuixTheme.isDynamicColor -> colors.primary
        running -> if (dark) Color(0xFF81C784) else Color(0xFF36B85D)
        else -> if (dark) Color(0xFFEF9A9A) else Color(0xFFD13636)
    }
    return ServiceStatusPalette(
        container = container,
        content = if (running && MiuixTheme.isDynamicColor) colors.onSecondaryContainer else colors.onSurface,
        symbol = symbol,
    )
}

/** Mishka-inspired soft semantic action button colors for stop / restart controls. */
@Composable
@ReadOnlyComposable
fun homeActionPalette(kind: HomeActionKind): HomeActionPalette {
    val colors = MiuixTheme.colorScheme
    val dark = LocalIsDark.current
    val dynamic = MiuixTheme.isDynamicColor
    return when (kind) {
        HomeActionKind.Stop -> when {
            dynamic -> HomeActionPalette(colors.errorContainer, colors.onErrorContainer)
            dark -> HomeActionPalette(Color(0xFF3A1B1B), Color(0xFFEF5350))
            else -> HomeActionPalette(Color(0xFFFDE8E8), Color(0xFFC92A2A))
        }
        HomeActionKind.Restart -> when {
            dynamic -> HomeActionPalette(colors.primaryContainer, colors.onPrimaryContainer)
            dark -> HomeActionPalette(Color(0xFF1B3A26), Color(0xFF66BB6A))
            else -> HomeActionPalette(Color(0xFFDFF5E3), Color(0xFF2B7A3B))
        }
    }
}
