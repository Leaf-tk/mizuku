package moe.shizuku.manager.adb

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.utils.EnvironmentUtils
import moe.shizuku.manager.utils.ShizukuStateMachine

internal object StartWirelessAdbHelper {
    fun start(
        context: Context,
        scope: CoroutineScope,
        onNavigateToStarter: (Boolean, Int) -> Unit,
        onShowAdbDiscovery: () -> Unit,
        onShowWadbNotEnabled: () -> Unit = {},
        onShowUsbDebuggingNotEnabled: () -> Unit = {},
    ) {
        if (ShizukuStateMachine.get() == ShizukuStateMachine.State.STARTING) {
            Toast.makeText(context, context.getString(R.string.toast_shizuku_already_starting), Toast.LENGTH_SHORT).show()
            return
        }
        val cr = context.contentResolver
        if (context.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED) {
            Settings.Global.putInt(cr, Settings.Global.ADB_ENABLED, 1)
            Settings.Global.putLong(cr, "adb_allowed_connection_time", 0L)
        }
        val adbEnabled = Settings.Global.getInt(cr, Settings.Global.ADB_ENABLED, 0)
        if (adbEnabled == 0) {
            onShowUsbDebuggingNotEnabled()
            return
        }
        val tcpPort = EnvironmentUtils.getAdbTcpPort()
        val tcpMode = ShizukuSettings.getTcpMode()
        if (tcpPort <= 0 && !EnvironmentUtils.isTlsSupported()) {
            onShowWadbNotEnabled()
        } else if (tcpPort <= 0) {
            onShowAdbDiscovery()
        } else if (!tcpMode) {
            scope.launch {
                AdbStarter.stopTcp(context, tcpPort)
                withContext(Dispatchers.Main) {
                    onShowAdbDiscovery()
                }
            }
        } else {
            onNavigateToStarter(false, tcpPort)
        }
    }
}
