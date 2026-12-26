package moe.shizuku.manager.compose.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import moe.shizuku.manager.R
import moe.shizuku.manager.compose.components.miuix.AppSymbols
import moe.shizuku.manager.compose.components.miuix.Os4Scaffold
import moe.shizuku.manager.starter.Starter
import rikka.compatibility.DeviceCompatibility
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun ShellTutorialScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val directoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: Exception) {}

            Starter.copyAssetToUri(context, uri, "rish", "rish")
            Starter.copyAssetToUri(context, uri, "rish_shizuku.dex", "rish_shizuku.dex")
        }
    }

    Os4Scaffold(
        title = stringResource(R.string.home_terminal_title),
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
            ShellTutorialContent(onExport = { directoryLauncher.launch(null) })
        }
    }
}

@Composable
private fun ShellTutorialContent(onExport: () -> Unit) {
    val context = LocalContext.current

    Text(
        text = stringResource(R.string.home_terminal_description),
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )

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
                        text = stringResource(R.string.terminal_tutorial_miui),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.terminal_tutorial_miui_2),
                        style = MiuixTheme.textStyles.footnote1,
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
            TerminalStepRow(
                iconRes = R.drawable.ic_numeric_1_circle_outline_24,
                title = stringResource(R.string.terminal_tutorial_1),
                description = stringResource(R.string.terminal_tutorial_1_description, "rish", "rish_shizuku.dex"),
                action = {
                    Button(
                        onClick = onExport,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 14.dp,
                        minHeight = 42.dp,
                    ) {
                        Text(
                            text = stringResource(R.string.terminal_export_files),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                },
            )
            TerminalStepRow(
                iconRes = R.drawable.ic_numeric_2_circle_outline_24,
                title = stringResource(R.string.terminal_tutorial_2),
                description = stringResource(R.string.terminal_tutorial_2_description, "rish", "rish", ".bashrc or .zshrc"),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { copyTextWithToast(context, "rish_command", "sh rish") }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_numeric_3_circle_outline_24),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 1.dp).size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.terminal_tutorial_3),
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "sh rish",
                        style = MiuixTheme.textStyles.body1.copy(fontFamily = FontFamily.Monospace),
                        color = MiuixTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.terminal_tap_to_copy),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Icon(
                    imageVector = AppSymbols.Copy,
                    contentDescription = stringResource(R.string.home_adb_dialog_view_command_copy_button),
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp).size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun TerminalStepRow(
    iconRes: Int,
    title: String,
    description: String,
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
                text = title,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            if (action != null) {
                Spacer(Modifier.height(12.dp))
                action()
            }
        }
    }
}
