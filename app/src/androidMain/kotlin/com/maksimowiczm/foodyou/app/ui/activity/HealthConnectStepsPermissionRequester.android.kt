package com.maksimowiczm.foodyou.app.ui.activity

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.PermissionController
import com.maksimowiczm.foodyou.activity.ActivityHealthConnectPermissions
import com.maksimowiczm.foodyou.app.widget.WidgetStepsReceiver

@Composable
internal actual fun rememberHealthConnectStepsPermissionRequester(
    onResult: (Boolean) -> Unit
): HealthConnectStepsPermissionRequester {
    val launcher =
        rememberLauncherForActivityResult(
            PermissionController.createRequestPermissionResultContract()
        ) { granted ->
            onResult(ActivityHealthConnectPermissions.readSteps in granted)
        }

    return remember(launcher) {
        object : HealthConnectStepsPermissionRequester {
            override fun request() {
                launcher.launch(setOf(ActivityHealthConnectPermissions.readSteps))
            }
        }
    }
}

@Composable
internal actual fun rememberBackgroundStepsPermissionRequester():
    HealthConnectStepsPermissionRequester {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(
            PermissionController.createRequestPermissionResultContract()
        ) {
            WidgetStepsReceiver.refreshNow(context)
        }

    return remember(launcher) {
        object : HealthConnectStepsPermissionRequester {
            override fun request() {
                launcher.launch(setOf(ActivityHealthConnectPermissions.backgroundRead))
            }
        }
    }
}
