package moe.shizuku.manager.compose.components.miuix

import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Compass
import top.yukonga.miuix.kmp.icon.symbol.Computer
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OuterScreenApps
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SearchBoxClear
import top.yukonga.miuix.kmp.icon.symbol.Security2
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Wlan
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

/** Cached Miuix 0.9.5-rc06 symbol ImageVectors. */
object AppSymbols {
    // Bottom bar solid symbols (SymbolCategory.Content)
    val Home by lazy { MiuixIcons.Symbol.HomeScreen.toImageVector(defaultSize = 28.dp) }
    val Apps by lazy { MiuixIcons.Symbol.OuterScreenApps.toImageVector(weight = SymbolWeights.Max, defaultSize = 28.dp) }
    val Settings by lazy { MiuixIcons.Symbol.AppSettings.toImageVector(defaultSize = 28.dp) }

    // Navigation & actions
    val More by lazy { MiuixIcons.Symbol.More.toImageVector(defaultSize = 28.dp) }
    val Search by lazy { MiuixIcons.Symbol.Search.toImageVector(defaultSize = 28.dp) }
    val SearchBoxClear by lazy { MiuixIcons.Symbol.SearchBoxClear.toImageVector(defaultSize = 28.dp) }
    val Sort1 by lazy { MiuixIcons.Symbol.Sort1.toImageVector(defaultSize = 28.dp) }
    val ChevronBackward by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector(defaultSize = 28.dp) }
    val ChevronForward by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector(defaultSize = 28.dp) }
    val Close1 by lazy { MiuixIcons.Symbol.Close1.toImageVector(defaultSize = 28.dp) }
    val Refresh by lazy { MiuixIcons.Symbol.Refresh.toImageVector(defaultSize = 28.dp) }

    // Domain icons
    val Link by lazy { MiuixIcons.Symbol.Link.toImageVector(defaultSize = 28.dp) }
    val Security2 by lazy { MiuixIcons.Symbol.Security2.toImageVector(defaultSize = 28.dp) }
    val Compass by lazy { MiuixIcons.Symbol.Compass.toImageVector(defaultSize = 28.dp) }
    val Book by lazy { MiuixIcons.Symbol.Book.toImageVector(defaultSize = 28.dp) }
    val Copy by lazy { MiuixIcons.Symbol.Copy.toImageVector(defaultSize = 28.dp) }
    val Wlan by lazy { MiuixIcons.Symbol.Wlan.toImageVector(defaultSize = 28.dp) }
    val Power by lazy { MiuixIcons.Symbol.Power.toImageVector(defaultSize = 28.dp) }
    val Computer by lazy { MiuixIcons.Symbol.Computer.toImageVector(defaultSize = 28.dp) }
    val Info by lazy { MiuixIcons.Symbol.Info.toImageVector(defaultSize = 28.dp) }
    val Ok by lazy { MiuixIcons.Symbol.Ok.toImageVector(defaultSize = 28.dp) }
    val Error by lazy { MiuixIcons.Symbol.Error1.toImageVector(defaultSize = 28.dp) }
}
