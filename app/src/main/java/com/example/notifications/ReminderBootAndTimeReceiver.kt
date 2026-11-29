package com.example.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

// گیرنده برودکست برای زمان‌بندی مجدد یادآورها پس از ریستارت، تغییر ساعت/منطقه زمانی، مجوز آلارم دقیق یا بروزرسانی برنامه
class ReminderBootAndTimeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        ReceiverAsyncRunner.run(this, context) { appContext ->
            rescheduleAllFromStorage(appContext)
        }
    }

    internal suspend fun rescheduleAllFromStorage(
        appContext: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val enabled = try {
            SettingsDataStore(appContext).settingsFlow.first().notificationsEnabled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading notificationsEnabled during reschedule; defaulting to true", e)
            true
        }
        val repo = ParrotRepository(ParrotDatabase.getInstance(appContext).parrotDao())
        val reminders = repo.getAllRemindersOnce()
        NotificationService.rescheduleAll(appContext, reminders, enabled, nowMillis)
    }

    companion object {
        private const val TAG = "ReminderBootReceiver"
        const val ACTION_EXACT_ALARM_CHANGED = "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        internal val SUPPORTED_ACTIONS: Set<String> = buildSet {
            add(Intent.ACTION_BOOT_COMPLETED)
            add(Intent.ACTION_TIME_CHANGED)
            add(Intent.ACTION_TIMEZONE_CHANGED)
            add(Intent.ACTION_MY_PACKAGE_REPLACED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
            } else {
                add(ACTION_EXACT_ALARM_CHANGED)
            }
        }
    }
}
