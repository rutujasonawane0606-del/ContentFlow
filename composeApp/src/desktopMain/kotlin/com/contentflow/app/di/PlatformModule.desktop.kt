package com.contentflow.app.di

import com.contentflow.app.data.local.getDesktopDatabaseBuilder
import com.contentflow.app.platform.AuthService
import com.contentflow.app.platform.ClipboardHelper
import com.contentflow.app.platform.CloudSyncService
import com.contentflow.app.platform.DesktopAuthService
import com.contentflow.app.platform.DesktopClipboardHelper
import com.contentflow.app.platform.DesktopCloudSyncService
import com.contentflow.app.platform.DesktopReminderScheduler
import com.contentflow.app.platform.DesktopShareHelper
import com.contentflow.app.platform.ReminderScheduler
import com.contentflow.app.platform.ShareHelper
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single { getDesktopDatabaseBuilder() }
    single<ClipboardHelper> { DesktopClipboardHelper() }
    single<ShareHelper> { DesktopShareHelper(get()) }
    single<ReminderScheduler> { DesktopReminderScheduler() }
    single<CloudSyncService> { DesktopCloudSyncService() }
    single<AuthService> { DesktopAuthService() }
}
