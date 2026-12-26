package moe.shizuku.manager.settings

import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.res.stringResource
import moe.shizuku.manager.R
import moe.shizuku.manager.app.AppActivity
import moe.shizuku.manager.compose.components.miuix.Os4Scaffold
import moe.shizuku.manager.compose.screens.AppearanceScreen
import moe.shizuku.manager.compose.theme.ShizukuAppTheme

/**
 * Hosts the consolidated appearance settings.
 */
class AppearanceActivity : AppActivity() {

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

        setContent {
            ShizukuAppTheme {
                Os4Scaffold(
                    title = stringResource(R.string.settings_user_interface),
                    onBack = { finish() },
                ) { padding, scrollBehavior, contentModifier ->
                    AppearanceScreen(
                        scrollBehavior = scrollBehavior,
                        scaffoldPadding = padding,
                        modifier = contentModifier,
                    )
                }
            }
        }
    }
}
