package com.contentflow.app.di

import com.contentflow.app.data.local.getIosDatabaseBuilder
import com.contentflow.app.platform.AuthService
import com.contentflow.app.platform.ClipboardHelper
import com.contentflow.app.platform.CloudSyncService
import com.contentflow.app.platform.IosAuthService
import com.contentflow.app.platform.IosClipboardHelper
import com.contentflow.app.platform.IosCloudSyncService
import com.contentflow.app.platform.IosReminderScheduler
import com.contentflow.app.platform.IosShareHelper
import com.contentflow.app.platform.IosVoiceInputHelper
import com.contentflow.app.platform.ReminderScheduler
import com.contentflow.app.platform.ShareHelper
import com.contentflow.app.platform.VoiceInputHelper
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<com.contentflow.app.platform.PrompterSettingsStore> {
        com.contentflow.app.platform.IosPrompterSettingsStore()
    }
    single { getIosDatabaseBuilder() }
    single<ClipboardHelper> { IosClipboardHelper() }
    single<ShareHelper> { IosShareHelper() }
    single<ReminderScheduler> { IosReminderScheduler() }
    single<CloudSyncService> { IosCloudSyncService() }
    single<AuthService> { IosAuthService() }
    single<VoiceInputHelper> { IosVoiceInputHelper() }
}
