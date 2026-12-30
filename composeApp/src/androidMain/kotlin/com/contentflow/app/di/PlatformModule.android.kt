package com.contentflow.app.di

import com.contentflow.app.data.local.getAndroidDatabaseBuilder
import com.contentflow.app.platform.AndroidAuthService
import com.contentflow.app.platform.AndroidClipboardHelper
import com.contentflow.app.platform.AndroidCloudSyncService
import com.contentflow.app.platform.AndroidReminderScheduler
import com.contentflow.app.platform.AndroidShareHelper
import com.contentflow.app.platform.AndroidVoiceInputHelper
import com.contentflow.app.platform.AuthService
import com.contentflow.app.platform.ClipboardHelper
import com.contentflow.app.platform.CloudSyncService
import com.contentflow.app.platform.ReminderScheduler
import com.contentflow.app.platform.ShareHelper
import com.contentflow.app.platform.VoiceInputHelper
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<com.contentflow.app.platform.PrompterSettingsStore> {
        com.contentflow.app.platform.AndroidPrompterSettingsStore(androidContext())
    }
    single { getAndroidDatabaseBuilder(androidContext()) }
    single<ClipboardHelper> { AndroidClipboardHelper(androidContext()) }
    single<ShareHelper> { AndroidShareHelper(androidContext()) }
    single<ReminderScheduler> { AndroidReminderScheduler(androidContext()) }
    single<CloudSyncService> { AndroidCloudSyncService(androidContext()) }
    single<AuthService> { AndroidAuthService(androidContext()) }
    single<VoiceInputHelper> { AndroidVoiceInputHelper(androidContext()) }
}
