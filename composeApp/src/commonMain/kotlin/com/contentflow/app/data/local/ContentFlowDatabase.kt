package com.contentflow.app.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.contentflow.app.data.local.dao.CaptionDao
import com.contentflow.app.data.local.dao.HashtagDao
import com.contentflow.app.data.local.dao.NoteDao
import com.contentflow.app.data.local.dao.ScriptDao
import com.contentflow.app.data.local.entity.CaptionTemplateEntity
import com.contentflow.app.data.local.entity.CreatorNoteEntity
import com.contentflow.app.data.local.entity.HashtagGroupEntity
import com.contentflow.app.data.local.entity.ScriptEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [
        ScriptEntity::class,
        CaptionTemplateEntity::class,
        HashtagGroupEntity::class,
        CreatorNoteEntity::class
    ],
    version = 1,
    exportSchema = true
)
@ConstructedBy(ContentFlowDatabaseConstructor::class)
abstract class ContentFlowDatabase : RoomDatabase() {
    abstract fun scriptDao(): ScriptDao
    abstract fun captionDao(): CaptionDao
    abstract fun hashtagDao(): HashtagDao
    abstract fun noteDao(): NoteDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object ContentFlowDatabaseConstructor : RoomDatabaseConstructor<ContentFlowDatabase> {
    override fun initialize(): ContentFlowDatabase
}

fun buildContentFlowDatabase(
    builder: RoomDatabase.Builder<ContentFlowDatabase>
): ContentFlowDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
