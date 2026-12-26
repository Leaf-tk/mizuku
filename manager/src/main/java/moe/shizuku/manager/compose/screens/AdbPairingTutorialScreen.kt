package moe.shizuku.manager.compose.screens

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.R
import moe.shizuku.manager.adb.AdbPairingService
import moe.shizuku.manager.compose.components.miuix.Os4Scaffold
import moe.shizuku.manager.utils.SettingsHelper
import moe.shizuku.manager.utils.SettingsPage
import rikka.compatibility.DeviceCompatibility
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun AdbPairingTutorialScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val notificationEnabled by remember {
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.getNotificationChannel(AdbPairingService.NOTIFICATION_CHANNEL)
        } else null
        mutableStateOf(
            nm.areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE),
        )
    }

    Os4Scaffold(
        title = stringResource(R.string.adb_pairing_tutorial_title),
        onBack = onNavigateBack,
    ) { paddingValues, scrollBehavior, contentModifier ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(contentModifier)
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = paddingValues.calculateTopPadding() + 12.dp,
                    bottom = paddingValues.calculateBottomPadding() + 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PairingTutorialContent(notificationEnabled)
        }
    }
}

@Composable
private fun PairingTutorialContent(notificationEnabled: Boolean) {
    val context = LocalContext.current

    if (notificationEnabled) {
        if (DeviceCompatibility.isMiui()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.errorContainer),
                insideMargin = PaddingValues(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_warning_24),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.adb_pairing_tutorial_content_miui),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.adb_pairing_tutorial_content_miui_2),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            SmallTitle(
                text = stringResource(R.string.tutorial_section_steps),
                insideMargin = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 6.dp),
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                PairingStepRow(
                    iconRes = R.drawable.ic_numeric_1_circle_outline_24,
                    text = stringResource(R.string.adb_pairing_tutorial_content_steps),
                    action = {
                        Button(
                            onClick = { SettingsHelper.launchOrHighlightWirelessDebugging(context) },
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            cornerRadius = 14.dp,
                            minHeight = 42.dp,
                        ) {
                            Text(
                                text = stringResource(R.string.development_settings),
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                    },
                )
                PairingStepRow(
                    iconRes = R.drawable.ic_numeric_2_circle_outline_24,
                    text = stringResource(R.string.adb_pairing_tutorial_content_enter_pairing_code),
                )
                PairingStepRow(
                    iconRes = R.drawable.ic_numeric_3_circle_outline_24,
                    text = stringResource(R.string.adb_pairing_tutorial_content_finish),
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            SmallTitle(
                text = stringResource(R.string.tutorial_section_notes),
                insideMargin = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 6.dp),
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                ArrowPreference(
                    title = stringResource(R.string.notification_settings),
                    summary = stringResource(R.string.adb_pairing_tutorial_content_notification),
                    startAction = {
                        Icon(
                            painter = painterResource(R.drawable.ic_outline_notifications_active_24),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(end = 14.dp).size(22.dp),
                        )
                    },
                    onClick = { SettingsPage.Notifications.NotificationSettings.launch(context) },
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = stringResource(R.string.adb_pairing_tutorial_content_network),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.adb_pairing_tutorial_content_network_limation_not_foreground),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.errorContainer),
            insideMargin = PaddingValues(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_warning_24),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.adb_pairing_tutorial_content_notification_blocked),
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                },
                            )
                        },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 14.dp,
                        minHeight = 42.dp,
                    ) {
                        Text(
                            text = stringResource(R.string.notification_settings),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PairingStepRow(
    iconRes: Int,
    text: String,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 1.dp).size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
            if (action != null) {
                Spacer(Modifier.height(12.dp))
                action()
            }
        }
    }
}
