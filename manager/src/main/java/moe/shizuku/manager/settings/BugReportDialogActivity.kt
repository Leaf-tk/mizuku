package moe.shizuku.manager.settings

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.R
import moe.shizuku.manager.app.AppActivity
import moe.shizuku.manager.compose.theme.ShizukuAppTheme
import moe.shizuku.manager.utils.CustomTabsHelper
import moe.shizuku.manager.worker.AdbStartWorker
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

class BugReportDialogActivity : AppActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ShizukuAppTheme {
                BugReportDialog(
                    onDismiss = { finish() },
                )
            }
        }
    }
}

@Composable
private fun BugReportDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val title = stringResource(R.string.settings_report_bug)
    val githubText = "GitHub"
    val emailText = stringResource(R.string.bug_report_dialog_button_email)

    val onDismissAction = {
        cancelWorkerNotification(context)
        onDismiss()
    }

    WindowDialog(
        show = true,
        onDismissRequest = onDismissAction,
        title = title,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.bug_report_dialog_before_reporting),
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))

                MiuixLinkText(
                    template = stringResource(R.string.bug_report_dialog_update),
                    linkText = stringResource(R.string.bug_report_dialog_link_update),
                    url = "https://github.com/thedjchi/Shizuku/releases/latest",
                )
                MiuixLinkText(
                    template = stringResource(R.string.bug_report_dialog_wiki),
                    linkText = stringResource(R.string.bug_report_dialog_link_wiki),
                    url = "https://github.com/thedjchi/Shizuku/wiki#troubleshooting",
                )
                MiuixLinkText(
                    template = stringResource(R.string.bug_report_dialog_issues),
                    linkText = stringResource(R.string.bug_report_dialog_link_issues),
                    url = "https://github.com/thedjchi/Shizuku/issues",
                )

                Spacer(modifier = Modifier.height(8.dp))

                MiuixLinkText(
                    template = stringResource(R.string.bug_report_dialog_method),
                    linkText = githubText,
                    url = "https://github.com/thedjchi/Shizuku/issues/new",
                    bold = true,
                )
                Text(
                    text = stringResource(R.string.bug_report_dialog_method_2),
                    color = MiuixTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        text = emailText,
                        onClick = {
                            val plainBody = """
                                Please describe the bug. Include steps to reproduce if possible, as well as any relevant images/logs.

                                Device: ${Build.MANUFACTURER} ${Build.MODEL}
                                Android Version: ${Build.VERSION.RELEASE}
                                Shizuku Version: ${BuildConfig.VERSION_NAME}
                            """.trimIndent()

                            val emailIntent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.parse(
                                    "mailto:" + context.getString(R.string.support_email) +
                                        "?subject=" + Uri.encode("[ISSUE TITLE]") +
                                        "&body=" + Uri.encode(plainBody),
                                ),
                            )
                            try {
                                context.startActivity(emailIntent)
                            } catch (e: ActivityNotFoundException) {
                                Toast.makeText(context, context.getString(R.string.toast_no_email_app), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = githubText,
                        onClick = {
                            CustomTabsHelper.launchUrlOrCopy(context, "https://github.com/thedjchi/Shizuku/issues/new")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        },
    )
}

@Composable
private fun MiuixLinkText(
    template: String,
    linkText: String,
    url: String,
    bold: Boolean = false,
) {
    val context = LocalContext.current
    val annotatedString = buildAnnotatedString {
        val parts = template.split("^1")
        if (parts.size == 2) {
            append(parts[0])
            pushStringAnnotation(tag = "URL", annotation = url)
            withStyle(
                SpanStyle(
                    color = MiuixTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    fontWeight = if (bold) FontWeight.Bold else null,
                ),
            ) {
                append(linkText)
            }
            pop()
            append(parts[1])
        } else {
            append(template)
        }
    }

    @Suppress("DEPRECATION")
    androidx.compose.foundation.text.ClickableText(
        text = annotatedString,
        style = MiuixTheme.textStyles.body2.copy(
            color = MiuixTheme.colorScheme.onSurface,
        ),
        onClick = { offset ->
            annotatedString.getStringAnnotations(tag = "URL", start = offset, end = offset)
                .firstOrNull()?.let { annotation ->
                    CustomTabsHelper.launchUrlOrCopy(context, annotation.item)
                }
        },
    )
}

private fun cancelWorkerNotification(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancel(AdbStartWorker.NOTIFICATION_ID)
}
