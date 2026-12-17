package com.contentflow.app.di

import androidx.room.RoomDatabase
import com.contentflow.app.data.local.ContentFlowDatabase
import com.contentflow.app.data.local.SeedDataInitializer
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

    single { SeedDataInitializer(get(), get(), get(), get()) }
    single<CreatorRepository> {
        CreatorRepositoryImpl(
            scriptDao = get(),
            captionDao = get(),
            hashtagDao = get(),
            noteDao = get(),
            seedDataInitializer = get(),
            reminderScheduler = get(),
            cloudSyncService = get()
        )
    }

    viewModel { DashboardViewModel(get(), get()) }
    viewModel { ScriptsViewModel(get()) }
    viewModel { ScriptEditorViewModel(get(), get()) }
    viewModel { CalendarViewModel(get()) }
    viewModel { CaptionHashtagViewModel(get(), get()) }
    viewModel { NotesViewModel(get()) }
    viewModel { AccountSyncViewModel(get(), get()) }
}
