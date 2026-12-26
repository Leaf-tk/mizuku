package moe.shizuku.manager.home

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.adb.AdbPairingService
import moe.shizuku.manager.adb.AdbStarter
import moe.shizuku.manager.app.AppActivity
import moe.shizuku.manager.compose.screens.MiuixMainScreen
import moe.shizuku.manager.compose.theme.ShizukuAppTheme
import moe.shizuku.manager.management.AppsViewModel
import moe.shizuku.manager.receiver.NotifCancelReceiver
import moe.shizuku.manager.settings.AppearanceActivity
import moe.shizuku.manager.utils.EnvironmentUtils
import moe.shizuku.manager.utils.ShizukuStateMachine
import rikka.lifecycle.Status

open class HomeActivity : AppActivity() {

    private val homeModel: HomeViewModel by viewModels()
    private val appsModel: AppsViewModel by viewModels()
    private val starterModel: moe.shizuku.manager.starter.ViewModel by viewModels()
    private var showStarterSheet by mutableStateOf(false)

    private val stateListener: (ShizukuStateMachine.State) -> Unit = {
        if (ShizukuStateMachine.isRunning()) {
            homeModel.reload()
            appsModel.load()
        } else if (ShizukuStateMachine.isDead()) {
            homeModel.reload()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        window.isNavigationBarContrastEnforced = false

        homeModel.serviceStatus.observe(this) {
            if (it.status == Status.SUCCESS) {
                val status = it.data ?: return@observe
                if (status.uid == -1) return@observe // service not running, keep last known launch mode
                ShizukuSettings.setLastLaunchMode(
                    if (status.uid == 0) ShizukuSettings.LaunchMethod.ROOT
                    else ShizukuSettings.LaunchMethod.ADB,
                )
            }
        }

        setContent {
            ShizukuAppTheme {
                MiuixMainScreen(
                    homeViewModel = homeModel,
                    appsViewModel = appsModel,
                    starterViewModel = starterModel,
                    showStarterSheet = showStarterSheet,
                    onStarterSheetDismiss = { showStarterSheet = false },
                    onNavigateToStarter = { isRoot, port ->
                        launchStarter(isRoot, port)
                    },
                    onNavigateToShellTutorial = {
                        startActivity(Intent(this, moe.shizuku.manager.shell.ShellTutorialActivity::class.java))
                    },
                    onNavigateToAdbPairingTutorial = {
                        startActivity(Intent(this, moe.shizuku.manager.adb.AdbPairingTutorialActivity::class.java))
                    },
                    onNavigateToAppearance = {
                        startActivity(Intent(this, AppearanceActivity::class.java))
                    },
                )
            }
        }

        ShizukuStateMachine.addListener(stateListener)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.let {
            val showDialog = it.getBooleanExtra(EXTRA_SHOW_PAIRING_DIALOG, false)
            if (showDialog) showAccessibilityDialog()

            val startWadb = it.getBooleanExtra(EXTRA_START_SERVICE_VIA_WADB, false)
            if (startWadb) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(AdbPairingService.NOTIFICATION_ID)
                sendBroadcast(Intent(this, NotifCancelReceiver::class.java))
                startWirelessAdb()
            }
        }
    }

    private fun startWirelessAdb() {
        if (ShizukuStateMachine.get() == ShizukuStateMachine.State.STARTING) return

        val cr = contentResolver
        if (checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            android.provider.Settings.Global.putInt(cr, android.provider.Settings.Global.ADB_ENABLED, 1)
            android.provider.Settings.Global.putLong(cr, "adb_allowed_connection_time", 0L)
        }

        val adbEnabled = android.provider.Settings.Global.getInt(cr, android.provider.Settings.Global.ADB_ENABLED, 0)
        if (adbEnabled == 0) return

        val tcpPort = EnvironmentUtils.getAdbTcpPort()
        val tcpMode = ShizukuSettings.getTcpMode()

        if (tcpPort <= 0 && !EnvironmentUtils.isTlsSupported()) {
            return
        } else if (tcpPort <= 0) {
            launchStarter(false, 0)
        } else if (!tcpMode) {
            lifecycleScope.launch {
                AdbStarter.stopTcp(this@HomeActivity, tcpPort)
                launchStarter(false, 0)
            }
        } else {
            launchStarter(false, tcpPort)
        }
    }

    private fun launchStarter(isRoot: Boolean, port: Int) {
        starterModel.resetAndStart(isRoot, port)
        showStarterSheet = true
    }

    override fun onResume() {
        super.onResume()
        homeModel.reload()
        if (ShizukuStateMachine.isRunning()) {
            appsModel.load()
        }
    }

    override fun onDestroy() {
        ShizukuStateMachine.removeListener(stateListener)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SHOW_PAIRING_DIALOG = "show_pairing_dialog"
        const val EXTRA_START_SERVICE_VIA_WADB = "start_service_via_wadb"
    }
}
