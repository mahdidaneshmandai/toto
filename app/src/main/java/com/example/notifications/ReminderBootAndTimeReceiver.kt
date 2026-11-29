package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// گیرنده برودکست برای زمان‌بندی مجدد یادآورها پس از ریستارت گوشی، تغییر ساعت/منطقه زمانی یا بروزرسانی برنامه
class ReminderBootAndTimeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                rescheduleAllFromStorage(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    internal suspend fun rescheduleAllFromStorage(
        appContext: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val enabled = runCatching {
            SettingsDataStore(appContext).settingsFlow.first().notificationsEnabled
        }.getOrDefault(true)
        val repo = ParrotRepository(ParrotDatabase.getInstance(appContext).parrotDao())
        val reminders = repo.getAllRemindersOnce()
        NotificationService.rescheduleAll(appContext, reminders, enabled, nowMillis)
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
