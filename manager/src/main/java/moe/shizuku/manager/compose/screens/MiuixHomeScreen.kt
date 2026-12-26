package moe.shizuku.manager.compose.screens

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.method.LinkMovementMethod
import android.widget.TextView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.Helps
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.adb.AdbKey
import moe.shizuku.manager.adb.AdbMdns
import moe.shizuku.manager.adb.AdbPairingClient
import moe.shizuku.manager.adb.PreferenceAdbKeyStore
import moe.shizuku.manager.adb.StartWirelessAdbHelper
import moe.shizuku.manager.compose.components.miuix.AppSymbols
import moe.shizuku.manager.compose.components.miuix.LocalPageBackdrop
import moe.shizuku.manager.compose.theme.HomeActionKind
import moe.shizuku.manager.compose.theme.homeActionPalette
import moe.shizuku.manager.compose.theme.serviceStatusPalette
import moe.shizuku.manager.ktx.toHtml
import moe.shizuku.manager.model.ServiceStatus
import moe.shizuku.manager.utils.CustomTabsHelper
import moe.shizuku.manager.utils.EnvironmentUtils
import moe.shizuku.manager.utils.SettingsHelper
import moe.shizuku.manager.utils.SettingsPage
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.utils.UserHandleCompat
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuApiConstants
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private enum class LaunchChannel { Wireless, Root, Adb }

@Composable
fun MiuixHomeScreen(
    homeViewModel: moe.shizuku.manager.home.HomeViewModel,
    appsViewModel: moe.shizuku.manager.management.AppsViewModel,
    onNavigateToStarter: (isRoot: Boolean, port: Int) -> Unit,
    onNavigateToShellTutorial: () -> Unit,
    onNavigateToAdbPairingTutorial: () -> Unit,
    onNavigateToApps: () -> Unit = {},
    scrollBehavior: ScrollBehavior,
    scaffoldPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val serviceStatusResource by homeViewModel.serviceStatus.observeAsState()
    val grantedCountResource by appsViewModel.grantedCount.observeAsState()
    val shouldShowBatteryOpt by homeViewModel.shouldShowBatteryOptimizationSnackbar.observeAsState(false)

    val runState by remember { ShizukuStateMachine.asFlow() }.collectAsStateWithLifecycle(initialValue = ShizukuStateMachine.get())
    val status = serviceStatusResource?.data ?: ServiceStatus()
    val grantedCount = grantedCountResource?.data ?: 0
    val isRunning = status.isRunning
    val isRoot = status.uid == 0
    val adbPermission = status.permission
    val isPrimaryUser = UserHandleCompat.myUserId() == 0
    val pending = runState == ShizukuStateMachine.State.STARTING || runState == ShizukuStateMachine.State.STOPPING

    val wirelessAvailable = remember {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ||
            EnvironmentUtils.isTelevision() ||
            EnvironmentUtils.getAdbTcpPort() > 0
    }
    val rootAvailable = remember { EnvironmentUtils.isRooted() }
    val availableChannels = remember(wirelessAvailable, rootAvailable) {
        buildList {
            if (wirelessAvailable) add(LaunchChannel.Wireless)
            if (rootAvailable) add(LaunchChannel.Root)
            add(LaunchChannel.Adb)
        }
    }
    val defaultChannelIndex = remember(availableChannels) {
        val lastMode = ShizukuSettings.getLastLaunchMode()
        val preferred = when {
            lastMode == ShizukuSettings.LaunchMethod.ROOT && rootAvailable -> LaunchChannel.Root
            wirelessAvailable -> LaunchChannel.Wireless
            else -> availableChannels.first()
        }
        availableChannels.indexOf(preferred).coerceAtLeast(0)
    }
    var selectedChannelIndex by rememberSaveable { mutableIntStateOf(defaultChannelIndex) }
    val safeChannelIndex = selectedChannelIndex.coerceIn(0, availableChannels.lastIndex)
    val selectedChannel = availableChannels[safeChannelIndex]

    var watchdogEnabled by remember { mutableStateOf(ShizukuSettings.isWatchdogRunning()) }
    var batteryOptPending by remember { mutableStateOf(false) }
    var batteryOptNewValue by remember { mutableStateOf(false) }
    val batteryOptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        if (batteryOptPending) {
            batteryOptPending = false
            if (SettingsHelper.isIgnoringBatteryOptimizations(context)) {
                ShizukuSettings.setWatchdog(context, batteryOptNewValue)
                watchdogEnabled = batteryOptNewValue
            }
        }
    }
    val onToggleWatchdog: (Boolean) -> Unit = { newValue ->
        if (!newValue || SettingsHelper.isIgnoringBatteryOptimizations(context) || EnvironmentUtils.isTelevision()) {
            ShizukuSettings.setWatchdog(context, newValue)
            watchdogEnabled = newValue
        } else {
            batteryOptNewValue = true
            batteryOptPending = true
            SettingsHelper.requestIgnoreBatteryOptimizations(context, batteryOptLauncher)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        watchdogEnabled = ShizukuSettings.isWatchdogRunning()
    }

    var showAboutDialog by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }
    var showAutomationSheet by remember { mutableStateOf(false) }
    var showAdbCommandDialog by remember { mutableStateOf(false) }
    var showAdbDiscoveryDialog by remember { mutableStateOf(false) }
    var showAdbPairDialog by remember { mutableStateOf(false) }
    var showWadbNotEnabledDialog by remember { mutableStateOf(false) }
    var showUsbDebuggingNotEnabledDialog by remember { mutableStateOf(false) }
    var showAccessibilityDialog by remember { mutableStateOf(false) }
    val onOverscrollChanged: (Float) -> Unit = remember(scrollBehavior.state) {
        { scrollBehavior.state.overscrollOffset = it }
    }

    LaunchedEffect(Unit) {
        homeViewModel.checkBatteryOptimization()
    }

    LaunchedEffect(shouldShowBatteryOpt) {
        if (shouldShowBatteryOpt) {
            SettingsHelper.requestIgnoreBatteryOptimizations(context, null)
        }
    }

    val startWireless = {
        StartWirelessAdbHelper.start(
            context = context,
            scope = scope,
            onNavigateToStarter = onNavigateToStarter,
            onShowAdbDiscovery = { showAdbDiscoveryDialog = true },
            onShowWadbNotEnabled = { showWadbNotEnabledDialog = true },
            onShowUsbDebuggingNotEnabled = { showUsbDebuggingNotEnabledDialog = true },
        )
    }

    MiuixAboutDialog(show = showAboutDialog, onDismiss = { showAboutDialog = false })
    MiuixStopShizukuDialog(
        show = showStopDialog,
        onDismiss = { showStopDialog = false },
        onConfirm = {
            ShizukuStateMachine.set(ShizukuStateMachine.State.STOPPING)
            runCatching { Shizuku.exit() }
        },
    )
    MiuixAutomationBottomSheet(
        show = showAutomationSheet,
        onDismiss = { showAutomationSheet = false },
        onReopen = { showAutomationSheet = true },
    )
    MiuixAdbCommandDialog(show = showAdbCommandDialog, onDismiss = { showAdbCommandDialog = false })
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        MiuixAdbDiscoveryDialog(
            show = showAdbDiscoveryDialog,
            onDismiss = { showAdbDiscoveryDialog = false },
            onPortDiscovered = { port ->
                showAdbDiscoveryDialog = false
                onNavigateToStarter(false, port)
            },
        )
        MiuixAdbPairDialog(
            show = showAdbPairDialog,
            onDismiss = { showAdbPairDialog = false },
            onPairSuccess = {
                showAdbPairDialog = false
                Toast.makeText(context, context.getString(R.string.notification_adb_pairing_succeed_title), Toast.LENGTH_SHORT).show()
            },
        )
    }
    MiuixWadbNotEnabledDialog(show = showWadbNotEnabledDialog, onDismiss = { showWadbNotEnabledDialog = false })
    MiuixUsbDebuggingNotEnabledDialog(show = showUsbDebuggingNotEnabledDialog, onDismiss = { showUsbDebuggingNotEnabledDialog = false })
    MiuixAccessibilityDialog(
        show = showAccessibilityDialog,
        onDismiss = { showAccessibilityDialog = false },
        onNavigateToSettings = { page ->
            showAccessibilityDialog = false
            page.launch(context)
        },
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollVertical(onOffsetChanged = onOverscrollChanged)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = 12.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            end = 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        overscrollEffect = null,
    ) {
        item {
            MiuixServerStatusCard(
                status = status,
                runState = runState,
            )
        }

        if (isRunning) {
            item {
                MiuixMetricsRow(
                    status = status,
                    grantedCount = grantedCount,
                    onGrantedClick = onNavigateToApps,
                )
            }
        }

        if (isRunning || isPrimaryUser) {
            item {
                MiuixActionBar(
                    isRunning = isRunning,
                    isRoot = isRoot,
                    pending = pending,
                    selectedChannel = selectedChannel,
                    onStop = { showStopDialog = true },
                    onRestart = {
                        if (isRoot) onNavigateToStarter(true, 0)
                        else startWireless()
                    },
                    onStartSelected = {
                        when (selectedChannel) {
                            LaunchChannel.Wireless -> startWireless()
                            LaunchChannel.Root -> onNavigateToStarter(true, 0)
                            LaunchChannel.Adb -> showAdbCommandDialog = true
                        }
                    },
                )
            }
        }

        if (isRunning && !adbPermission) {
            item {
                MiuixAdbPermissionLimitedCard()
            }
        }

        if (isPrimaryUser) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SmallTitle(
                        text = stringResource(R.string.home_section_start_methods),
                        insideMargin = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 6.dp),
                    )
                    val tabLabels = availableChannels.map { channel ->
                        when (channel) {
                            LaunchChannel.Wireless -> stringResource(R.string.home_start_method_wireless)
                            LaunchChannel.Root -> stringResource(R.string.home_start_method_root)
                            LaunchChannel.Adb -> stringResource(R.string.home_start_method_adb)
                        }
                    }
                    val backdrop = LocalPageBackdrop.current
                    if (tabLabels.size > 1) {
                        if (backdrop != null) {
                            GlassSegmentedTabRow(
                                tabs = tabLabels,
                                selectedIndex = safeChannelIndex,
                                onSelect = { selectedChannelIndex = it },
                                backdrop = backdrop,
                                surfaceAlpha = 0f,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            TabRow(
                                tabs = tabLabels,
                                selectedTabIndex = safeChannelIndex,
                                onTabSelected = { selectedChannelIndex = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    MiuixStartMethodCard(
                        channel = selectedChannel,
                        isRunning = isRunning,
                        isRootRunning = isRunning && isRoot,
                        watchdogEnabled = watchdogEnabled,
                        onToggleWatchdog = onToggleWatchdog,
                        onPair = {
                            if (EnvironmentUtils.isTelevision()) {
                                showAccessibilityDialog = true
                            } else if (ShizukuSettings.getLegacyPairing()) {
                                showAdbPairDialog = true
                            } else {
                                onNavigateToAdbPairingTutorial()
                            }
                        },
                        onViewGuide = {
                            CustomTabsHelper.launchUrlOrCopy(context, Helps.ADB_ANDROID11.get())
                        },
                        onStartRoot = { onNavigateToStarter(true, 0) },
                        onOpenSui = { CustomTabsHelper.launchUrlOrCopy(context, Helps.SUI.get()) },
                        onViewAdbCommand = { showAdbCommandDialog = true },
                        onOpenAdbHelp = { CustomTabsHelper.launchUrlOrCopy(context, Helps.ADB.get()) },
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                SmallTitle(
                    text = stringResource(R.string.home_section_utilities),
                    insideMargin = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 6.dp),
                )
                MiuixUtilitiesCard(
                    showTerminal = adbPermission,
                    onOpenTerminal = onNavigateToShellTutorial,
                    onOpenAutomation = { showAutomationSheet = true },
                    onOpenDeveloperGuide = { CustomTabsHelper.launchUrlOrCopy(context, Helps.DEVELOPER.get()) },
                )
            }
        }
    }
}

// --- Home Sections ---

@Composable
private fun MiuixServerStatusCard(
    status: ServiceStatus,
    runState: ShizukuStateMachine.State,
) {
    val isRunning = status.isRunning
    val isRoot = status.uid == 0
    val user = if (isRoot) "root" else "adb"
    val latestApiVersion = Shizuku.getLatestServiceVersion()
    val latestPatchVersion = ShizukuApiConstants.SERVER_PATCH_VERSION
    val hasUpdate = isRunning && (status.apiVersion != latestApiVersion || status.patchVersion != latestPatchVersion)
    val pending = runState == ShizukuStateMachine.State.STARTING || runState == ShizukuStateMachine.State.STOPPING
    val palette = serviceStatusPalette(running = isRunning, pending = pending)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = palette.container),
        insideMargin = PaddingValues(0.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 20.dp, y = 30.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Icon(
                    modifier = Modifier.size(110.dp),
                    imageVector = if (isRunning) Icons.Rounded.CheckCircleOutline else Icons.Rounded.ErrorOutline,
                    tint = palette.symbol.copy(alpha = 0.9f),
                    contentDescription = null,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = when (runState) {
                        ShizukuStateMachine.State.STARTING -> stringResource(R.string.home_status_starting_short)
                        ShizukuStateMachine.State.STOPPING -> stringResource(R.string.home_status_stopping_short)
                        else -> stringResource(
                            if (isRunning) R.string.home_status_running_short else R.string.home_status_stopped_short,
                        )
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.content,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isRunning) {
                        if (hasUpdate) {
                            stringResource(
                                R.string.home_status_service_version_update_plain,
                                user,
                                "${status.apiVersion}.${status.patchVersion}",
                                "${latestApiVersion}.${latestPatchVersion}",
                            )
                        } else {
                            stringResource(
                                R.string.home_status_service_version,
                                user,
                                "${status.apiVersion}.${status.patchVersion}",
                            )
                        }
                    } else {
                        stringResource(R.string.home_status_choose_start_method)
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.content.copy(alpha = 0.78f),
                    modifier = Modifier.padding(end = 68.dp),
                )
            }
        }
    }
}

@Composable
private fun MiuixMetricsRow(
    status: ServiceStatus,
    grantedCount: Int,
    onGrantedClick: () -> Unit,
) {
    val tcpPort = remember(status.isRunning, status.uid) { EnvironmentUtils.getAdbTcpPort() }
    val channelLabel = when {
        status.uid == 0 -> stringResource(R.string.home_channel_root)
        tcpPort > 0 || Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> stringResource(R.string.home_channel_wireless)
        else -> stringResource(R.string.home_channel_adb)
    }
    val thirdTitle = if (tcpPort > 0) stringResource(R.string.home_metric_port) else "API"
    val thirdValue = if (tcpPort > 0) tcpPort.toString() else "${status.apiVersion}.${status.patchVersion}"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MiuixMetricCard(
            modifier = Modifier.weight(1f),
            title = stringResource(R.string.home_metric_authorized),
            value = grantedCount.toString(),
            showChevron = true,
            onClick = onGrantedClick,
        )
        MiuixMetricCard(
            modifier = Modifier.weight(1f),
            title = stringResource(R.string.home_metric_channel),
            value = channelLabel,
            showChevron = false,
            onClick = null,
        )
        MiuixMetricCard(
            modifier = Modifier.weight(1f),
            title = thirdTitle,
            value = thirdValue,
            showChevron = false,
            onClick = null,
        )
    }
}

@Composable
private fun MiuixMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    showChevron: Boolean,
    onClick: (() -> Unit)?,
) {
    Card(
        modifier = modifier,
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        onClick = onClick,
        showIndication = onClick != null,
        pressFeedbackType = if (onClick != null) PressFeedbackType.Tilt else PressFeedbackType.None,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (showChevron) {
                Icon(
                    imageVector = AppSymbols.ChevronForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiuixActionBar(
    isRunning: Boolean,
    isRoot: Boolean,
    pending: Boolean,
    selectedChannel: LaunchChannel,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    onStartSelected: () -> Unit,
) {
    if (isRunning) {
        val stopPalette = homeActionPalette(HomeActionKind.Stop)
        val restartPalette = homeActionPalette(HomeActionKind.Restart)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onStop,
                enabled = !pending,
                cornerRadius = 16.dp,
                minHeight = 46.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    color = stopPalette.container,
                    contentColor = stopPalette.content,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = AppSymbols.Power,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_stop),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = stopPalette.content,
                )
            }
            IconButton(
                onClick = onRestart,
                enabled = !pending,
                backgroundColor = restartPalette.container,
                cornerRadius = 23.dp,
                minWidth = 46.dp,
                minHeight = 46.dp,
            ) {
                Icon(
                    imageVector = AppSymbols.Refresh,
                    contentDescription = stringResource(
                        if (isRoot) R.string.home_root_button_restart else R.string.home_restart_service,
                    ),
                    tint = restartPalette.content,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    } else {
        val (labelRes, icon) = when (selectedChannel) {
            LaunchChannel.Wireless -> R.string.home_start_via_wireless to AppSymbols.Wlan
            LaunchChannel.Root -> R.string.home_start_via_root to null
            LaunchChannel.Adb -> R.string.home_adb_button_view_command to null
        }
        Button(
            onClick = onStartSelected,
            enabled = !pending,
            cornerRadius = 16.dp,
            minHeight = 46.dp,
            colors = ButtonDefaults.buttonColorsPrimary(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    painter = painterResource(
                        if (selectedChannel == LaunchChannel.Root) R.drawable.ic_root_24dp
                        else R.drawable.ic_code_24dp,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(labelRes),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun RowLeadingIcon(
    imageVector: ImageVector,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .padding(end = 14.dp)
            .size(22.dp),
    )
}

@Composable
private fun RowLeadingDrawable(
    resId: Int,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    Icon(
        painter = painterResource(resId),
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .padding(end = 14.dp)
            .size(22.dp),
    )
}

@Composable
private fun MiuixStartMethodCard(
    channel: LaunchChannel,
    isRunning: Boolean,
    isRootRunning: Boolean,
    watchdogEnabled: Boolean,
    onToggleWatchdog: (Boolean) -> Unit,
    onPair: () -> Unit,
    onViewGuide: () -> Unit,
    onStartRoot: () -> Unit,
    onOpenSui: () -> Unit,
    onViewAdbCommand: () -> Unit,
    onOpenAdbHelp: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        when (channel) {
            LaunchChannel.Wireless -> {
                if (EnvironmentUtils.isTlsSupported() || EnvironmentUtils.isTelevision()) {
                    ArrowPreference(
                        title = stringResource(R.string.home_pair_wireless_title),
                        summary = stringResource(R.string.home_pair_wireless_summary),
                        startAction = { RowLeadingIcon(AppSymbols.Link) },
                        onClick = onPair,
                    )
                }
                SwitchPreference(
                    checked = watchdogEnabled,
                    onCheckedChange = onToggleWatchdog,
                    title = stringResource(R.string.settings_watchdog),
                    summary = stringResource(R.string.settings_watchdog_summary),
                    startAction = { RowLeadingIcon(AppSymbols.Security2) },
                )
                ArrowPreference(
                    title = stringResource(R.string.home_wireless_adb_view_guide_button),
                    summary = stringResource(R.string.home_wireless_guide_summary),
                    startAction = { RowLeadingIcon(AppSymbols.Compass) },
                    onClick = onViewGuide,
                )
            }
            LaunchChannel.Root -> {
                ArrowPreference(
                    title = stringResource(
                        if (isRootRunning) R.string.home_restart_service
                        else if (isRunning) R.string.home_start_via_root
                        else R.string.home_root_button_start,
                    ),
                    summary = stringResource(R.string.home_root_title),
                    startAction = { RowLeadingDrawable(R.drawable.ic_root_24dp) },
                    onClick = onStartRoot,
                )
                ArrowPreference(
                    title = stringResource(R.string.home_learn_sui_title),
                    summary = stringResource(R.string.home_learn_sui_summary),
                    startAction = { RowLeadingIcon(AppSymbols.Info) },
                    onClick = onOpenSui,
                )
                SwitchPreference(
                    checked = watchdogEnabled,
                    onCheckedChange = onToggleWatchdog,
                    title = stringResource(R.string.settings_watchdog),
                    summary = stringResource(R.string.settings_watchdog_summary),
                    startAction = { RowLeadingIcon(AppSymbols.Security2) },
                )
            }
            LaunchChannel.Adb -> {
                ArrowPreference(
                    title = stringResource(R.string.home_adb_button_view_command),
                    summary = stringResource(R.string.home_adb_command_summary),
                    startAction = { RowLeadingDrawable(R.drawable.ic_code_24dp) },
                    onClick = onViewAdbCommand,
                )
                ArrowPreference(
                    title = stringResource(R.string.home_adb_button_view_help),
                    summary = stringResource(R.string.home_adb_help_summary),
                    startAction = { RowLeadingIcon(AppSymbols.Book) },
                    onClick = onOpenAdbHelp,
                )
            }
        }
    }
}

@Composable
private fun MiuixAdbPermissionLimitedCard() {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth()) {
        ArrowPreference(
            title = stringResource(R.string.home_adb_is_limited_short_title),
            summary = stringResource(R.string.home_adb_is_limited_short_summary),
            startAction = {
                RowLeadingDrawable(
                    resId = R.drawable.ic_warning_24,
                    tint = MiuixTheme.colorScheme.error,
                )
            },
            onClick = { CustomTabsHelper.launchUrlOrCopy(context, Helps.ADB.get()) },
        )
    }
}

@Composable
private fun MiuixUtilitiesCard(
    showTerminal: Boolean,
    onOpenTerminal: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenDeveloperGuide: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        if (showTerminal) {
            ArrowPreference(
                title = stringResource(R.string.home_terminal_short_title),
                summary = stringResource(R.string.home_terminal_description),
                startAction = { RowLeadingDrawable(R.drawable.ic_terminal_24) },
                onClick = onOpenTerminal,
            )
        }
        ArrowPreference(
            title = stringResource(R.string.home_automation_short_title),
            summary = stringResource(R.string.home_automation_short_summary),
            startAction = { RowLeadingDrawable(R.drawable.ic_integration_instructions_24) },
            onClick = onOpenAutomation,
        )
        ArrowPreference(
            title = stringResource(R.string.home_learn_more_title),
            summary = stringResource(R.string.home_learn_more_description),
            startAction = { RowLeadingIcon(AppSymbols.Book) },
            onClick = onOpenDeveloperGuide,
        )
    }
}

// --- Dialogs & Sheets ---

@Composable
private fun MiuixAboutDialog(show: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    val textColor = MiuixTheme.colorScheme.onSurface.toArgb()

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.app_name),
    ) {
        Column {
            AndroidView(
                factory = { ctx ->
                    TextView(ctx).apply {
                        movementMethod = LinkMovementMethod.getInstance()
                        setTextColor(textColor)
                        text = ctx.getString(
                            R.string.about_view_source_code,
                            "<b><a href=\"https://github.com/RikkaApps/Shizuku\">GitHub</a></b>",
                        ).toHtml()
                    }
                },
                update = { textView -> textView.setTextColor(textColor) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Version: $versionName",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(modifier = Modifier.height(16.dp))
            GlassDialogButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.about_dialog_button_close), style = MiuixTheme.textStyles.button) }
        }
    }
}

@Composable
private fun MiuixStopShizukuDialog(show: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.app_name),
    ) {
        Column {
            Text(
                text = stringResource(R.string.dialog_stop_message),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                Spacer(modifier = Modifier.width(20.dp))
                GlassDialogButton(
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                ) { Text(stringResource(android.R.string.ok), style = MiuixTheme.textStyles.button) }
            }
        }
    }
}

@Composable
private fun MiuixAdbCommandDialog(show: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val command = "adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh"

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.home_adb_button_view_command),
    ) {
        Column {
            Text(
                text = stringResource(R.string.home_adb_dialog_view_command_message_plain, command),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                Spacer(modifier = Modifier.width(20.dp))
                GlassDialogButton(
                    onClick = {
                        copyTextWithToast(context, "shizuku_command", command)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) { Text(stringResource(R.string.home_adb_dialog_view_command_copy_button), style = MiuixTheme.textStyles.button) }
            }
        }
    }
}

@Composable
private fun MiuixAutomationBottomSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    onReopen: () -> Unit,
) {
    val context = LocalContext.current
    var authToken by remember { mutableStateOf(ShizukuSettings.getAuthToken()) }
    var selectedAction by rememberSaveable { mutableIntStateOf(0) }
    var showRegenerateDialog by remember { mutableStateOf(false) }
    var openRegenerateAfterDismiss by remember { mutableStateOf(false) }
    val startAction = "${BuildConfig.APPLICATION_ID}.START"
    val stopAction = "${BuildConfig.APPLICATION_ID}.STOP"
    val currentAction = if (selectedAction == 0) startAction else stopAction
    val extrasValue = "auth_token=$authToken"
    val targetValue = stringResource(R.string.home_automation_target_broadcast)

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (openRegenerateAfterDismiss) {
                openRegenerateAfterDismiss = false
                showRegenerateDialog = true
            }
        },
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        sheetMaxWidth = Dp.Unspecified,
        outsideMargin = DpSize(0.dp, 0.dp),
        progressiveBlur = true,
        title = stringResource(R.string.home_automation_bottom_sheet_intents),
        endAction = {
            GlassIconButton(onClick = onDismiss) {
                Icon(
                    imageVector = AppSymbols.Close1,
                    contentDescription = stringResource(R.string.about_dialog_button_close),
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = innerPadding.calculateTopPadding(), bottom = 16.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = stringResource(R.string.home_automation_description),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            SmallTitle(
                text = stringResource(R.string.home_automation_section_action),
                insideMargin = PaddingValues(start = 4.dp, top = 16.dp, end = 4.dp, bottom = 6.dp),
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                RadioButtonPreference(
                    title = stringResource(R.string.home_automation_action_start_title),
                    summary = startAction,
                    selected = selectedAction == 0,
                    onClick = { selectedAction = 0 },
                    radioButtonLocation = RadioButtonLocation.End,
                )
                RadioButtonPreference(
                    title = stringResource(R.string.home_automation_action_stop_title),
                    summary = stopAction,
                    selected = selectedAction == 1,
                    onClick = { selectedAction = 1 },
                    radioButtonLocation = RadioButtonLocation.End,
                )
            }

            SmallTitle(
                text = stringResource(R.string.home_automation_section_params),
                insideMargin = PaddingValues(start = 4.dp, top = 16.dp, end = 4.dp, bottom = 6.dp),
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                MiuixAutomationCopyRow(
                    label = stringResource(R.string.home_automation_bottom_sheet_label_action),
                    value = currentAction,
                    monospace = true,
                    onCopy = { copyTextWithToast(context, "shizuku_action", currentAction) },
                )
                MiuixAutomationCopyRow(
                    label = stringResource(R.string.home_automation_bottom_sheet_label_package),
                    value = context.packageName,
                    monospace = true,
                    onCopy = { copyTextWithToast(context, "shizuku_package", context.packageName) },
                )
                MiuixAutomationCopyRow(
                    label = stringResource(R.string.home_automation_bottom_sheet_label_target),
                    value = targetValue,
                    monospace = false,
                    onCopy = { copyTextWithToast(context, "shizuku_target", "Broadcast Receiver") },
                )
                MiuixAutomationCopyRow(
                    label = stringResource(R.string.home_automation_bottom_sheet_label_extras),
                    value = extrasValue,
                    monospace = true,
                    onCopy = { copyTextWithToast(context, "shizuku_auth_token", extrasValue) },
                )
            }

            SmallTitle(
                text = stringResource(R.string.home_automation_section_token),
                insideMargin = PaddingValues(start = 4.dp, top = 16.dp, end = 4.dp, bottom = 6.dp),
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ArrowPreference(
                    title = stringResource(R.string.home_automation_regenerate_token_title),
                    summary = stringResource(R.string.home_automation_regenerate_token_summary),
                    startAction = { RowLeadingIcon(AppSymbols.Refresh) },
                    onClick = {
                        openRegenerateAfterDismiss = true
                        onDismiss()
                    },
                )
            }
        }
    }

    GlassDialog(
        show = showRegenerateDialog,
        onDismissRequest = { showRegenerateDialog = false },
        onDismissFinished = onReopen,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        title = stringResource(R.string.home_automation_regenerate_token),
    ) {
        Column {
            Text(
                text = stringResource(R.string.home_automation_regenerate_token_message),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = { showRegenerateDialog = false },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                Spacer(modifier = Modifier.width(20.dp))
                GlassDialogButton(
                    onClick = {
                        authToken = ShizukuSettings.generateAuthToken()
                        showRegenerateDialog = false
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) { Text(stringResource(android.R.string.ok), style = MiuixTheme.textStyles.button) }
            }
        }
    }
}

@Composable
private fun MiuixAutomationCopyRow(
    label: String,
    value: String,
    monospace: Boolean,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = if (monospace) {
                    MiuixTheme.textStyles.body1.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MiuixTheme.textStyles.body1
                },
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = AppSymbols.Copy,
            contentDescription = stringResource(R.string.home_adb_dialog_view_command_copy_button),
            tint = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}

internal fun copyTextWithToast(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, context.getString(R.string.toast_copied_to_clipboard), Toast.LENGTH_SHORT).show()
}

// --- ADB Discovery Dialog (mDNS) ---

@RequiresApi(Build.VERSION_CODES.R)
@Composable
private fun MiuixAdbDiscoveryDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onPortDiscovered: (Int) -> Unit,
) {
    val context = LocalContext.current
    var port by remember { mutableIntStateOf(-1) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val adbMdns = remember {
        AdbMdns(context, AdbMdns.TLS_CONNECT) { discoveredPort ->
            mainHandler.post { port = discoveredPort }
        }
    }

    DisposableEffect(show) {
        if (show) {
            port = -1
            adbMdns.start()
            if (context.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED) {
                Settings.Global.putInt(context.contentResolver, "adb_wifi_enabled", 1)
            }
        }
        onDispose {
            adbMdns.stop()
        }
    }

    LaunchedEffect(show, port) {
        if (show && port in 1..65535) {
            adbMdns.stop()
            onPortDiscovered(port)
        }
    }

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = {
            adbMdns.stop()
            onDismiss()
        },
        title = stringResource(R.string.dialog_adb_discovery),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.dialog_adb_discovery_message),
                style = MiuixTheme.textStyles.body2,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dialog_adb_discovery_message_toggle_wireless_debugging),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = {
                        adbMdns.stop()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                Spacer(modifier = Modifier.width(20.dp))
                GlassDialogButton(
                    onClick = {
                        adbMdns.stop()
                        onDismiss()
                        SettingsPage.Developer.HighlightWirelessDebugging.launch(context)
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) { Text(stringResource(R.string.development_settings), style = MiuixTheme.textStyles.button) }
            }
        }
    }
}

// --- ADB Pair Dialog ---

@RequiresApi(Build.VERSION_CODES.R)
@Composable
private fun MiuixAdbPairDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onPairSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val portInput = rememberTextFieldState()
    val pairingCodeInput = rememberTextFieldState()
    var isDiscovering by remember { mutableStateOf(true) }
    var portError by remember { mutableStateOf<String?>(null) }
    var codeError by remember { mutableStateOf<String?>(null) }
    var isPairing by remember { mutableStateOf(false) }
    var discoveredPort by remember { mutableIntStateOf(-1) }

    val adbMdns = remember {
        AdbMdns(context, AdbMdns.TLS_PAIRING) { discoveredPortValue ->
            discoveredPort = discoveredPortValue
        }
    }

    DisposableEffect(show) {
        if (show) adbMdns.start()
        onDispose {
            adbMdns.stop()
        }
    }

    LaunchedEffect(show) {
        if (show) {
            portInput.setTextAndPlaceCursorAtEnd("")
            pairingCodeInput.setTextAndPlaceCursorAtEnd("")
            isDiscovering = true
            portError = null
            codeError = null
            isPairing = false
            discoveredPort = -1
        }
    }

    LaunchedEffect(show, discoveredPort) {
        if (show && discoveredPort > 0) {
            portInput.setTextAndPlaceCursorAtEnd(discoveredPort.toString())
            isDiscovering = false
        }
    }
    LaunchedEffect(portInput.text.toString()) { portError = null }
    LaunchedEffect(pairingCodeInput.text.toString()) { codeError = null }

    val inMultiScreenOrDisplay = remember {
        val activity = context as? android.app.Activity
        activity?.isInMultiWindowMode == true ||
            (activity?.window?.decorView?.display?.displayId ?: -1) > 0
    }

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = {
            adbMdns.stop()
            onDismiss()
        },
        title = stringResource(
            if (isDiscovering && inMultiScreenOrDisplay) R.string.dialog_adb_pairing_discovery
            else R.string.dialog_adb_pairing_title,
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isDiscovering && inMultiScreenOrDisplay) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
                Text(
                    text = stringResource(R.string.dialog_adb_pairing_message),
                    style = MiuixTheme.textStyles.body2,
                )
            } else {
                Text(
                    text = stringResource(R.string.dialog_adb_pairing_message),
                    style = MiuixTheme.textStyles.body2,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.dialog_adb_port),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                GlassTextField(
                    state = portInput,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (portError != null) {
                    Text(
                        text = portError!!,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.dialog_adb_pairing_paring_code),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                GlassTextField(
                    state = pairingCodeInput,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (codeError != null) {
                    Text(
                        text = codeError!!,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = {
                        adbMdns.stop()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                if (!isDiscovering || !inMultiScreenOrDisplay) {
                    Spacer(modifier = Modifier.width(20.dp))
                    GlassDialogButton(
                        onClick = {
                            val portNum = portInput.text.toString().toIntOrNull()
                            if (portNum == null || portNum !in 1..65535) {
                                portError = context.getString(R.string.dialog_adb_invalid_port)
                                return@GlassDialogButton
                            }
                            val pairingCode = pairingCodeInput.text.toString()
                            if (pairingCode.isBlank()) {
                                codeError = context.getString(R.string.paring_code_is_wrong)
                                return@GlassDialogButton
                            }

                            isPairing = true
                            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                try {
                                    val key = AdbKey(PreferenceAdbKeyStore(ShizukuSettings.getPreferences()), "shizuku")
                                    val result = AdbPairingClient("127.0.0.1", portNum, pairingCode, key).runCatching {
                                        start()
                                    }.getOrNull()

                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        if (result == true) {
                                            adbMdns.stop()
                                            onPairSuccess()
                                        } else {
                                            codeError = context.getString(R.string.paring_code_is_wrong)
                                        }
                                        isPairing = false
                                    }
                                } catch (e: Exception) {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        when (e) {
                                            is moe.shizuku.manager.adb.AdbInvalidPairingCodeException -> {
                                                codeError = context.getString(R.string.paring_code_is_wrong)
                                            }
                                            is moe.shizuku.manager.adb.AdbKeyException -> {
                                                Toast.makeText(context, context.getString(R.string.adb_error_key_store), Toast.LENGTH_LONG).show()
                                            }
                                            else -> {
                                                portError = context.getString(R.string.cannot_connect_port)
                                            }
                                        }
                                        isPairing = false
                                    }
                                }
                            }
                        },
                        enabled = !isPairing,
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(
                            text = if (isPairing) "" else stringResource(android.R.string.ok),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        }
    }
}

// --- Wadb Not Enabled Dialog ---

@Composable
private fun MiuixWadbNotEnabledDialog(show: Boolean, onDismiss: () -> Unit) {
    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.app_name),
    ) {
        Column {
            Text(
                text = stringResource(R.string.dialog_wireless_adb_not_enabled),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(24.dp))
            GlassDialogButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text(stringResource(android.R.string.ok), style = MiuixTheme.textStyles.button) }
        }
    }
}

// --- USB Debugging Not Enabled Dialog ---

@Composable
private fun MiuixUsbDebuggingNotEnabledDialog(show: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.app_name),
    ) {
        Column {
            Text(
                text = stringResource(R.string.dialog_usb_debugging_not_enabled),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                Spacer(modifier = Modifier.width(20.dp))
                GlassDialogButton(
                    onClick = {
                        onDismiss()
                        SettingsPage.Developer.HighlightUsbDebugging.launch(context)
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) { Text(stringResource(R.string.development_settings), style = MiuixTheme.textStyles.button) }
            }
        }
    }
}

// --- Accessibility Dialog (for TV devices) ---

@Composable
private fun MiuixAccessibilityDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onNavigateToSettings: (SettingsPage) -> Unit,
) {
    val context = LocalContext.current
    val hasWriteSecureSettings = remember {
        context.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }
    val installer = remember { context.packageManager.getInstallerPackageName(context.packageName) }
    val isInstalledByPlayOrAdb = remember { installer == "com.android.vending" || installer == null }
    val hasAccessRestrictedSettings = remember {
        isInstalledByPlayOrAdb || Build.VERSION.SDK_INT > Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    }
    val isAccessibilityEnabled = remember { isAccessibilityEnabled(context) }
    var dialogKind by remember { mutableIntStateOf(-1) }
    val permissionName = "ACCESS_RESTRICTED_SETTINGS"
    val permissionCommand = "adb shell cmd appops set ${context.packageName} $permissionName allow"

    LaunchedEffect(show) {
        if (show) {
            dialogKind = when {
                isAccessibilityEnabled -> 0
                hasWriteSecureSettings -> if (enableAccessibilityService(context)) 0 else 1
                !hasAccessRestrictedSettings -> 1
                else -> 2
            }
        }
    }

    GlassDialog(
        show = show && dialogKind >= 0,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        onDismissRequest = onDismiss,
        title = stringResource(
            if (dialogKind == 1) android.R.string.dialog_alert_title
            else R.string.dialog_adb_pairing_title,
        ),
    ) {
        when (dialogKind) {
            0 -> {
                Column {
                    Text(
                        text = stringResource(R.string.dialog_adb_pairing_accessibility_navigate),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        GlassDialogButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                        Spacer(modifier = Modifier.width(20.dp))
                        GlassDialogButton(
                            onClick = {
                                onDismiss()
                                SettingsPage.Developer.HighlightWirelessDebugging.launch(context)
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Primary,
                        ) { Text(stringResource(R.string.development_settings), style = MiuixTheme.textStyles.button) }
                    }
                }
            }
            1 -> {
                Column {
                    Text(
                        text = stringResource(
                            R.string.dialog_adb_pairing_accessibility_permission,
                            permissionName,
                            permissionCommand,
                        ),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        GlassDialogButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                        Spacer(modifier = Modifier.width(20.dp))
                        GlassDialogButton(
                            onClick = {
                                onDismiss()
                                onNavigateToSettings(SettingsPage.Accessibility)
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Primary,
                        ) { Text(stringResource(R.string.enable), style = MiuixTheme.textStyles.button) }
                    }
                }
            }
            2 -> {
                Column {
                    Text(
                        text = stringResource(R.string.dialog_adb_pairing_accessibility_enable),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        GlassDialogButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button) }
                        Spacer(modifier = Modifier.width(20.dp))
                        GlassDialogButton(
                            onClick = {
                                onDismiss()
                                SettingsPage.Accessibility.launch(context)
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Primary,
                        ) { Text(stringResource(R.string.enable), style = MiuixTheme.textStyles.button) }
                    }
                }
            }
            else -> Unit
        }
    }
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val accessibilityServiceName = "${context.packageName}/${moe.shizuku.manager.adb.AdbPairingAccessibilityService::class.java.canonicalName}"
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    )?.split(":")
    return enabledServices?.any { it.equals(accessibilityServiceName) } ?: false
}

private fun enableAccessibilityService(context: Context): Boolean {
    if (isAccessibilityEnabled(context)) return true

    val accessibilityServiceName = "${context.packageName}/${moe.shizuku.manager.adb.AdbPairingAccessibilityService::class.java.canonicalName}"
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    )?.split(":")
    val newServices = if (enabledServices.isNullOrEmpty()) {
        accessibilityServiceName
    } else {
        enabledServices.joinToString(":") + ":$accessibilityServiceName"
    }

    Settings.Secure.putString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        newServices,
    )

    return isAccessibilityEnabled(context)
}
