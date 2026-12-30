package com.contentflow.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contentflow.app.data.local.entity.CaptionTemplateEntity
import com.contentflow.app.data.local.entity.CreatorLinkEntity
import com.contentflow.app.data.local.entity.CreatorNoteEntity
import com.contentflow.app.data.local.entity.HashtagGroupEntity
import com.contentflow.app.data.local.entity.ScriptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScriptDao {
    @Query("SELECT * FROM scripts ORDER BY isPinned DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<ScriptEntity>>

    @Query("SELECT * FROM scripts")
    suspend fun getAllOnce(): List<ScriptEntity>

    @Query("SELECT * FROM scripts WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ScriptEntity?>

    @Query("SELECT * FROM scripts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScriptEntity?

    @Query("SELECT COUNT(*) FROM scripts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ScriptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ScriptEntity>)

    @Query("DELETE FROM scripts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM scripts")
    suspend fun deleteAll()

    @Query("DELETE FROM scripts WHERE id LIKE 'seed_%'")
    suspend fun deleteSeedRecords()
}

@Dao
interface CaptionDao {
    @Query("SELECT * FROM caption_templates ORDER BY isFavorite DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<CaptionTemplateEntity>>

    @Query("SELECT * FROM caption_templates")
    suspend fun getAllOnce(): List<CaptionTemplateEntity>

    @Query("SELECT COUNT(*) FROM caption_templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CaptionTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CaptionTemplateEntity>)

    @Query("DELETE FROM caption_templates WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM caption_templates")
    suspend fun deleteAll()

    @Query("DELETE FROM caption_templates WHERE id LIKE 'seed_%'")
    suspend fun deleteSeedRecords()
}

@Dao
interface HashtagDao {
    @Query("SELECT * FROM hashtag_groups ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<HashtagGroupEntity>>

    @Query("SELECT * FROM hashtag_groups")
    suspend fun getAllOnce(): List<HashtagGroupEntity>

    @Query("SELECT COUNT(*) FROM hashtag_groups")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HashtagGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<HashtagGroupEntity>)

    @Query("DELETE FROM hashtag_groups WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM hashtag_groups")
    suspend fun deleteAll()

    @Query("DELETE FROM hashtag_groups WHERE id LIKE 'seed_%'")
    suspend fun deleteSeedRecords()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM creator_notes ORDER BY isPinned DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<CreatorNoteEntity>>

    @Query("SELECT * FROM creator_notes")
    suspend fun getAllOnce(): List<CreatorNoteEntity>

    @Query("SELECT COUNT(*) FROM creator_notes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CreatorNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CreatorNoteEntity>)

    @Query("DELETE FROM creator_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM creator_notes")
    suspend fun deleteAll()

    @Query("DELETE FROM creator_notes WHERE id LIKE 'seed_%'")
    suspend fun deleteSeedRecords()
}

@Dao
interface LinkDao {
    @Query("SELECT * FROM creator_links ORDER BY isFavorite DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<CreatorLinkEntity>>

    @Query("SELECT * FROM creator_links")
    suspend fun getAllOnce(): List<CreatorLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CreatorLinkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CreatorLinkEntity>)

    @Query("DELETE FROM creator_links WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM creator_links")
    suspend fun deleteAll()
}
