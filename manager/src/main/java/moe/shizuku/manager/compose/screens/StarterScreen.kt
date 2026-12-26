package moe.shizuku.manager.compose.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import moe.shizuku.manager.R
import moe.shizuku.manager.adb.AdbKeyException
import moe.shizuku.manager.compose.components.miuix.AppSymbols
import moe.shizuku.manager.compose.components.miuix.LocalPageBackdrop
import moe.shizuku.manager.compose.components.miuix.Os4Scaffold
import moe.shizuku.manager.compose.theme.serviceStatusPalette
import moe.shizuku.manager.starter.NotRootedException
import moe.shizuku.manager.starter.Starter
import moe.shizuku.manager.starter.ViewModel
import rikka.lifecycle.Status
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.net.ConnectException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLProtocolException

private fun mapStarterErrorRes(error: Throwable?): Int? = when (error) {
    is AdbKeyException -> R.string.adb_error_key_store
    is NotRootedException -> R.string.start_with_root_failed
    is SocketTimeoutException -> R.string.cannot_connect_port
    is ConnectException -> R.string.cannot_connect_port
    is SSLProtocolException -> R.string.adb_pair_required
    else -> null
}

/** Full-width Miuix GlassBottomSheet displaying live Shizuku starter logs. */
@Composable
fun MiuixStarterBottomSheet(
    show: Boolean,
    viewModel: ViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val outputResource by viewModel.output.observeAsState()
    val output = outputResource?.data?.trim().orEmpty()
    val isSucceeded = output.endsWith(Starter.serviceStartedMessage)
    val isError = outputResource?.status == Status.ERROR
    val friendlyErrorRes = if (isError) mapStarterErrorRes(outputResource?.error) else null
    val logScrollState = rememberScrollState()
    val runningPalette = serviceStatusPalette(running = true, pending = false)

    LaunchedEffect(show, output, isSucceeded) {
        if (show && output.isNotEmpty()) {
            logScrollState.animateScrollTo(logScrollState.maxValue)
        }
        if (show && isSucceeded) {
            delay(1800)
            onDismiss()
        }
    }

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        backdrop = LocalPageBackdrop.current,
        renderInRootScaffold = true,
        sheetMaxWidth = Dp.Unspecified,
        outsideMargin = DpSize(0.dp, 0.dp),
        progressiveBlur = true,
        title = stringResource(R.string.starter),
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
                .padding(top = innerPadding.calculateTopPadding(), bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        isSucceeded -> Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            tint = runningPalette.symbol,
                            modifier = Modifier.size(24.dp),
                        )
                        isError -> Icon(
                            imageVector = AppSymbols.Error,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        else -> InfiniteProgressIndicator(
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                when {
                                    isSucceeded -> R.string.starter_status_success
                                    isError -> R.string.starter_status_failed
                                    else -> R.string.starter_status_running
                                },
                            ),
                            style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isError) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurface,
                        )
                        val subtitle = when {
                            isSucceeded -> stringResource(R.string.starter_auto_close_hint)
                            friendlyErrorRes != null -> stringResource(friendlyErrorRes)
                            else -> null
                        }
                        if (subtitle != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 380.dp),
                insideMargin = PaddingValues(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(logScrollState),
                ) {
                    Text(
                        text = output.ifEmpty { stringResource(R.string.starting_root_shell) },
                        style = MiuixTheme.textStyles.footnote1.copy(fontFamily = FontFamily.Monospace),
                        color = if (isError) MiuixTheme.colorScheme.error
                        else MiuixTheme.colorScheme.onSurface,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = {
                        copyTextWithToast(
                            context,
                            "shizuku_starter_log",
                            output.ifEmpty { context.getString(R.string.starting_root_shell) },
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.starter_action_copy_log),
                        style = MiuixTheme.textStyles.button,
                    )
                }
                Spacer(Modifier.width(12.dp))
                GlassDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(
                        text = stringResource(R.string.about_dialog_button_close),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}

@Composable
fun StarterScreen(
    viewModel: ViewModel,
    onNavigateBack: () -> Unit,
) {
    val outputResource by viewModel.output.observeAsState()
    val output = outputResource?.data?.trim().orEmpty()
    val isError = outputResource?.status == Status.ERROR

    var errorMessageRes by remember { mutableStateOf<Int?>(null) }
    var retainedErrorMessageRes by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(outputResource) {
        val resource = outputResource ?: return@LaunchedEffect
        val trimmedOutput = resource.data?.trim() ?: return@LaunchedEffect

        if (trimmedOutput.endsWith(Starter.serviceStartedMessage)) {
            delay(3000)
            onNavigateBack()
        } else if (resource.status == Status.ERROR) {
            val messageRes = mapStarterErrorRes(resource.error)
            if (messageRes != null) {
                retainedErrorMessageRes = messageRes
                errorMessageRes = messageRes
            }
        }
    }

    Os4Scaffold(
        title = stringResource(R.string.starter),
        onBack = onNavigateBack,
        closeAction = true,
    ) { paddingValues, scrollBehavior, contentModifier ->
        GlassDialog(
            show = errorMessageRes != null,
            backdrop = LocalPageBackdrop.current,
            onDismissRequest = { errorMessageRes = null },
            title = stringResource(R.string.starter),
            summary = retainedErrorMessageRes?.let { stringResource(it) },
            onDismissFinished = {
                if (errorMessageRes == null) retainedErrorMessageRes = null
            },
        ) {
            GlassDialogButton(
                onClick = { errorMessageRes = null },
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) {
                Text(
                    text = stringResource(android.R.string.ok),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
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
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
            ) {
                Text(
                    text = output.ifEmpty { stringResource(R.string.starting_root_shell) },
                    style = MiuixTheme.textStyles.footnote1.copy(fontFamily = FontFamily.Monospace),
                    color = if (isError) MiuixTheme.colorScheme.error
                    else MiuixTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
