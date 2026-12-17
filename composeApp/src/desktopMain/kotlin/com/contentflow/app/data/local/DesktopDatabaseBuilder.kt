package com.contentflow.app.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

fun getDesktopDatabaseBuilder(): RoomDatabase.Builder<ContentFlowDatabase> {
    val dbDir = File(System.getProperty("user.home"), ".contentflow").apply { mkdirs() }
    val dbFile = File(dbDir, "contentflow.db")
    return Room.databaseBuilder<ContentFlowDatabase>(
        name = dbFile.absolutePath
    )
}
