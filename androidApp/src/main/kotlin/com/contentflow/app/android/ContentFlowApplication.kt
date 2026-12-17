package com.contentflow.app.android

import android.app.Application
import com.contentflow.app.di.commonModule
import com.contentflow.app.di.platformModule
import com.contentflow.app.platform.ReminderNotificationChannel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class ContentFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderNotificationChannel.ensureCreated(this)
        startKoin {
            androidContext(this@ContentFlowApplication)
            modules(platformModule, commonModule)
        }
    }
}
