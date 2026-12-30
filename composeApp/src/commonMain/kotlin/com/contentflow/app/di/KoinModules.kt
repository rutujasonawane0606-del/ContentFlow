package com.contentflow.app.di

import androidx.room.RoomDatabase
import com.contentflow.app.data.local.ContentFlowDatabase
import com.contentflow.app.data.local.buildContentFlowDatabase
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.data.repository.CreatorRepositoryImpl
import com.contentflow.app.ui.account.AccountSyncViewModel
import com.contentflow.app.ui.calendar.CalendarViewModel
import com.contentflow.app.ui.captions.CaptionHashtagViewModel
import com.contentflow.app.ui.dashboard.DashboardViewModel
import com.contentflow.app.ui.editor.ScriptEditorViewModel
import com.contentflow.app.ui.notes.NotesViewModel
import com.contentflow.app.ui.scripts.ScriptsViewModel
import com.contentflow.app.ui.teleprompter.TeleprompterViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

expect val platformModule: Module

val commonModule = module {
    single<ContentFlowDatabase> {
        val builder = get<RoomDatabase.Builder<ContentFlowDatabase>>()
        buildContentFlowDatabase(builder)
    }
    single { get<ContentFlowDatabase>().scriptDao() }
    single { get<ContentFlowDatabase>().captionDao() }
    single { get<ContentFlowDatabase>().hashtagDao() }
    single { get<ContentFlowDatabase>().noteDao() }
    single { get<ContentFlowDatabase>().linkDao() }

    single<CreatorRepository> {
        CreatorRepositoryImpl(
            scriptDao = get(),
            captionDao = get(),
            hashtagDao = get(),
            noteDao = get(),
            linkDao = get(),
            reminderScheduler = get(),
            cloudSyncService = get(),
            settingsStore = get()
        )
    }

    viewModel { DashboardViewModel(get(), get()) }
    viewModel { ScriptsViewModel(get()) }
    viewModel { TeleprompterViewModel(get(), get()) }
    viewModel { ScriptEditorViewModel(get(), get(), get(), get()) }
    viewModel { CalendarViewModel(get()) }
    viewModel { CaptionHashtagViewModel(get(), get(), get()) }
    viewModel { NotesViewModel(get()) }
    viewModel { AccountSyncViewModel(get(), get(), get(), get(), get(), get()) }
}
