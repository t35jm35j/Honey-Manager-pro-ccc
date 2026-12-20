package com.example

import android.app.Application
import com.example.data.local.HoneyDatabase
import com.example.data.repository.HoneyRepository
import com.example.notifications.NotificationHelper
import com.example.security.PinSecurityManager

class HoneyManagerApp : Application() {
    val database: HoneyDatabase by lazy { HoneyDatabase.getInstance(this) }
    val repository: HoneyRepository by lazy { HoneyRepository(database) }
    val pinSecurity: PinSecurityManager by lazy { PinSecurityManager(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
    }
}
