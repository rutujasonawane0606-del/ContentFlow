package com.contentflow.app.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.contentflow.app.data.local.dao.CaptionDao
import com.contentflow.app.data.local.dao.HashtagDao
import com.contentflow.app.data.local.dao.LinkDao
import com.contentflow.app.data.local.dao.NoteDao
import com.contentflow.app.data.local.dao.ScriptDao
import com.contentflow.app.data.local.entity.CaptionTemplateEntity
import com.contentflow.app.data.local.entity.CreatorLinkEntity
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
        CreatorNoteEntity::class,
        CreatorLinkEntity::class
    ],
    version = 6,
    exportSchema = true
)
@ConstructedBy(ContentFlowDatabaseConstructor::class)
abstract class ContentFlowDatabase : RoomDatabase() {
    abstract fun scriptDao(): ScriptDao
    abstract fun captionDao(): CaptionDao
    abstract fun hashtagDao(): HashtagDao
    abstract fun noteDao(): NoteDao
    abstract fun linkDao(): LinkDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object ContentFlowDatabaseConstructor : RoomDatabaseConstructor<ContentFlowDatabase> {
    override fun initialize(): ContentFlowDatabase
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `creator_links` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `url` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `isFavorite` INTEGER NOT NULL,
                `updatedAtMillis` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `scripts` ADD COLUMN `links` TEXT NOT NULL DEFAULT ''"
        )
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `scripts` ADD COLUMN `sentAtMillis` INTEGER")
        connection.execSQL("ALTER TABLE `scripts` ADD COLUMN `reminderSentAtMillis` INTEGER")
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `scripts` ADD COLUMN `recordedVideoUri` TEXT NOT NULL DEFAULT ''"
        )
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `scripts` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0"
        )
    }
}

fun buildContentFlowDatabase(
    builder: RoomDatabase.Builder<ContentFlowDatabase>
): ContentFlowDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
