package com.example

import android.app.Application
import com.example.data.local.EverydayDatabase
import com.example.data.preferences.AppPreferences
import com.example.system.NotificationChannels

class EverydayApp : Application() {
    val database: EverydayDatabase by lazy { EverydayDatabase.getInstance(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureChannels(this)
    }
}
