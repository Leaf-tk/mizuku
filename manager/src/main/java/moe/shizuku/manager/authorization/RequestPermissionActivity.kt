package moe.shizuku.manager.authorization

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import moe.shizuku.manager.Helps
import moe.shizuku.manager.R
import moe.shizuku.manager.app.AppActivity
import moe.shizuku.manager.compose.components.miuix.AppSymbols
import moe.shizuku.manager.compose.theme.ShizukuAppTheme
import moe.shizuku.manager.utils.AppIconCache
import moe.shizuku.manager.utils.Logger.LOGGER
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.utils.UserHandleCompat
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuApiConstants.REQUEST_PERMISSION_REPLY_ALLOWED
import rikka.shizuku.ShizukuApiConstants.REQUEST_PERMISSION_REPLY_IS_ONETIME
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.layout.DialogMotion
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

class RequestPermissionActivity : AppActivity() {

    private var dispatched = false

    private fun dispatchResult(requestUid: Int, requestPid: Int, requestCode: Int, allowed: Boolean, onetime: Boolean) {
        if (dispatched) return
        dispatched = true
        val data = Bundle()
        data.putBoolean(REQUEST_PERMISSION_REPLY_ALLOWED, allowed)
        data.putBoolean(REQUEST_PERMISSION_REPLY_IS_ONETIME, onetime)
        try {
            Shizuku.dispatchPermissionConfirmationResult(requestUid, requestPid, requestCode, data)
        } catch (e: Throwable) {
            LOGGER.e("dispatchPermissionConfirmationResult")
        }
    }

    private suspend fun waitForBinder(): Boolean {
        return try {
            withTimeout(5000) {
                ShizukuStateMachine.asFlow().first { it == ShizukuStateMachine.State.RUNNING }
            }
            true
        } catch (e: TimeoutCancellationException) {
            LOGGER.e(e, "Binder not received in 5s")
            false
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val uid = intent.getIntExtra("uid", -1)
        val pid = intent.getIntExtra("pid", -1)
        val requestCode = intent.getIntExtra("requestCode", -1)
        @Suppress("DEPRECATION")
        val ai = intent.getParcelableExtra<ApplicationInfo>("applicationInfo")
        if (uid == -1 || pid == -1 || ai == null) {
            finish()
            return
        }

        val hasPermission = Shizuku.checkRemotePermission("android.permission.GRANT_RUNTIME_PERMISSIONS") == PackageManager.PERMISSION_GRANTED
        val userId = UserHandleCompat.getUserId(uid)
        val label = try {
            ai.loadLabel(packageManager).toString()
        } catch (e: Exception) {
            ai.packageName
        }

        setContent {
            ShizukuAppTheme {
                var binderReady by remember { mutableStateOf(false) }
                var binderFailed by remember { mutableStateOf(false) }
                var showDialog by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    binderReady = waitForBinder()
                    if (!binderReady) {
                        binderFailed = true
                    }
                }

                if (binderFailed) {
                    LaunchedEffect(Unit) { finish() }
                } else if (binderReady) {
                    if (hasPermission) {
                        PermissionConfirmDialog(
                            show = showDialog,
                            applicationInfo = ai,
                            userId = userId,
                            label = label,
                            onAllow = {
                                dispatchResult(uid, pid, requestCode, allowed = true, onetime = false)
                                showDialog = false
                            },
                            onDeny = {
                                dispatchResult(uid, pid, requestCode, allowed = false, onetime = true)
                                showDialog = false
                            },
                            onDismissFinished = {
                                if (!showDialog) finish()
                            },
                        )
                    } else {
                        AdbLimitedDialog(
                            show = showDialog,
                            onDismiss = {
                                dispatchResult(uid, pid, requestCode, allowed = false, onetime = true)
                                showDialog = false
                            },
                            onDismissFinished = {
                                if (!showDialog) finish()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionConfirmDialog(
    show: Boolean,
    applicationInfo: ApplicationInfo,
    userId: Int,
    label: String,
    onAllow: () -> Unit,
    onDeny: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconSizePx = remember(density) { with(density) { 60.dp.roundToPx() } }
    val iconBitmap by produceState<Bitmap?>(initialValue = null, applicationInfo.packageName, userId, iconSizePx) {
        value = withContext(AppIconCache.dispatcher()) {
            runCatching {
                AppIconCache.getOrLoadBitmap(context, applicationInfo, userId, iconSizePx)
            }.getOrNull() ?: runCatching {
                applicationInfo.loadIcon(context.packageManager).toBitmap(iconSizePx, iconSizePx)
            }.getOrNull()
        }
    }

    val allowText = stringResource(R.string.grant_dialog_button_allow_always)
    val denyText = stringResource(R.string.grant_dialog_button_deny)

    WindowDialog(
        show = show,
        onDismissRequest = onDeny,
        onDismissFinished = onDismissFinished,
        title = null,
        insideMargin = DpSize(24.dp, 24.dp),
        motion = DialogMotion.Glass,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val loaded = iconBitmap
                if (loaded != null) {
                    val imageBitmap = remember(loaded) { loaded.asImageBitmap() }
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = label,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MiuixTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppSymbols.Apps,
                            contentDescription = label,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = label,
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.permission_dialog_request_summary),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = denyText,
                    onClick = onDeny,
                    modifier = Modifier.weight(1f),
                    minHeight = 48.dp,
                )
                TextButton(
                    text = allowText,
                    onClick = onAllow,
                    modifier = Modifier.weight(1f),
                    minHeight = 48.dp,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun AdbLimitedDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val title = "Shizuku: ${stringResource(R.string.app_management_dialog_adb_is_limited_title)}"
    val okText = stringResource(android.R.string.ok)
    val messagePlain = stringResource(R.string.app_management_dialog_adb_is_limited_message_plain, Helps.ADB.get())

    WindowDialog(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        title = title,
        motion = DialogMotion.Glass,
    ) {
        Column {
            Text(
                text = messagePlain,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(24.dp))
            TextButton(
                text = okText,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}
