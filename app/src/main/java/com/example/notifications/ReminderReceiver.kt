package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// گیرنده برودکست برای نمایش اعلان یادآور در زمان مقرر
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationService.EXTRA_TITLE) ?: "یادآور طوطی‌یار"
        val body = intent.getStringExtra(NotificationService.EXTRA_BODY) ?: "زمان رسیدگی به طوطی شماست."
        val id = intent.getIntExtra(NotificationService.EXTRA_NOTIF_ID, title.hashCode())
        NotificationService.showNotification(context, id, title, body)
    }
}
