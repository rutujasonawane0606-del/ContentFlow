package com.contentflow.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun getAndroidDatabaseBuilder(context: Context): RoomDatabase.Builder<ContentFlowDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("contentflow.db")
    return Room.databaseBuilder<ContentFlowDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
}
