package com.example

import android.app.Application
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.notifications.NotificationService

// کلاس Application جهت راه‌اندازی متمرکز پایگاه داده، تنظیمات و کانال اعلان
class ParrotYarApp : Application() {
    val database: ParrotDatabase by lazy { ParrotDatabase.getInstance(this) }
    val repository: ParrotRepository by lazy { ParrotRepository(database.parrotDao()) }
    val settingsStore: SettingsDataStore by lazy { SettingsDataStore(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationService.createChannel(this)
    }
}
