package com.maksimowiczm.foodyou.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.maksimowiczm.foodyou.activity.HealthConnectActivitySync
import com.maksimowiczm.foodyou.activity.RecentStepsResult
import com.maksimowiczm.foodyou.app.widget.gauge.CalorieGaugeWidget
import com.maksimowiczm.foodyou.app.widget.gauge.CalorieGaugeWidgetReceiver
import com.maksimowiczm.foodyou.app.widget.ring.CalorieRingWidget
import com.maksimowiczm.foodyou.app.widget.ring.CalorieRingWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.context.GlobalContext

/**
 * Keeps the steps and the calories they burned current in the widgets every
 * [REFRESH_INTERVAL_MILLIS] while the device is awake. Nothing is synced: the app itself keeps
 * showing the steps and calories of the last regular sync.
 */
class WidgetStepsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val applicationContext = context.applicationContext
        val pendingResult = goAsync()
        launcher.launch(finish = pendingResult::finish) { refresh(applicationContext) }
    }

    companion object {
        private const val TAG = "WidgetSteps"
        private const val REFRESH_INTERVAL_MILLIS = 2 * 60_000L
        private const val RETRY_INTERVAL_MILLIS = 60_000L

        /** Leaves time to update the widgets within the 10 s a foreground broadcast may take. */
        private const val READ_TIMEOUT_MILLIS = 7_000L

        private val launcher =
            ReceiverUpdateLauncher(CoroutineScope(SupervisorJob() + Dispatchers.Default))

        fun refreshNow(context: Context) {
            context.sendBroadcast(refreshIntent(context))
        }

        /** Starts the refresh chain; it ends by itself once the last widget is removed. */
        fun schedule(context: Context) {
            if (hasWidgets(context)) schedule(context, REFRESH_INTERVAL_MILLIS)
        }

        private suspend fun refresh(context: Context) {
            if (!hasWidgets(context)) return
            // Schedule first, so the chain survives if the process dies while reading.
            schedule(context, REFRESH_INTERVAL_MILLIS)

            val koin = GlobalContext.get()
            val result =
                withTimeoutOrNull(READ_TIMEOUT_MILLIS) {
                    koin.get<HealthConnectActivitySync>().readRecentSteps()
                } ?: RecentStepsResult.Failed
            when (result) {
                is RecentStepsResult.Read -> {
                    val updater = koin.get<CalorieWidgetUpdater>()
                    // Without new steps the widgets still show when they were last checked.
                    updater.saveSteps(result.steps)
                    CalorieWidgetProvider.updateAllShown(context)
                    CalorieRingWidget(updater::loadShownModel).updateAllSuspending(context)
                    CalorieGaugeWidget(updater::loadShownModel).updateAllSuspending(context)
                }
                RecentStepsResult.NoAccess -> Unit
                RecentStepsResult.Failed -> {
                    Log.w(TAG, "Reading steps failed")
                    schedule(context, RETRY_INTERVAL_MILLIS)
                }
            }
        }

        /**
         * A non-wakeup alarm never wakes a sleeping device, and one that became due during sleep is
         * delivered as soon as the device is in use again. It is exact because Android may postpone
         * inexact alarms by several minutes, leaving old steps visible after unlocking.
         */
        private fun schedule(context: Context, delayMillis: Long) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            val triggerAt = SystemClock.elapsedRealtime() + delayMillis
            val pendingIntent =
                PendingIntent.getBroadcast(
                    context,
                    0,
                    refreshIntent(context),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME,
                    triggerAt,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME,
                    triggerAt,
                    pendingIntent,
                )
            }
        }

        private fun refreshIntent(context: Context): Intent =
            Intent(context, WidgetStepsReceiver::class.java)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)

        private fun hasWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context) ?: return false
            return listOf(
                    CalorieWidgetProvider::class.java,
                    CalorieRingWidgetReceiver::class.java,
                    CalorieGaugeWidgetReceiver::class.java,
                )
                .any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
        }
    }
}
