package com.example.turnipcrossing.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun get(id: Long): UserEntity?

    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    suspend fun listAll(): List<UserEntity>

    @Insert
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Delete
    suspend fun delete(user: UserEntity)
}

@Dao
interface StalkDao {
    @Query("SELECT * FROM stalk_records WHERE userId = :userId ORDER BY realDate DESC, createdAt DESC")
    fun observeByUser(userId: Long): Flow<List<StalkRecordEntity>>

    @Query("SELECT * FROM stalk_records WHERE id = :id")
    fun observe(id: Long): Flow<StalkRecordEntity?>

    @Query("SELECT * FROM stalk_records WHERE userId = :userId")
    suspend fun listByUser(userId: Long): List<StalkRecordEntity>

    @Query("SELECT * FROM stalk_records WHERE id = :id")
    suspend fun get(id: Long): StalkRecordEntity?

    @Query("SELECT * FROM stalk_records")
    suspend fun listAll(): List<StalkRecordEntity>

    @Insert
    suspend fun insert(record: StalkRecordEntity): Long

    @Update
    suspend fun update(record: StalkRecordEntity)

    @Delete
    suspend fun delete(record: StalkRecordEntity)
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM visit_records WHERE userId = :userId ORDER BY date DESC, createdAt DESC")
    fun observeByUser(userId: Long): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visit_records WHERE id = :id")
    fun observe(id: Long): Flow<VisitEntity?>

    @Query("SELECT * FROM visit_records WHERE id = :id")
    suspend fun get(id: Long): VisitEntity?

    @Query("SELECT * FROM visit_records WHERE userId = :userId")
    suspend fun listByUser(userId: Long): List<VisitEntity>

    @Query("SELECT * FROM visit_records")
    suspend fun listAll(): List<VisitEntity>

    @Insert
    suspend fun insert(record: VisitEntity): Long

    @Update
    suspend fun update(record: VisitEntity)

    @Delete
    suspend fun delete(record: VisitEntity)
}

@Dao
interface GuideDao {
    @Query("SELECT * FROM guide_entries ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<GuideEntryEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM guide_entries")
    suspend fun maxSort(): Int

    @Query("SELECT * FROM guide_entries ORDER BY sortOrder ASC, id ASC")
    suspend fun listAll(): List<GuideEntryEntity>

    @Insert
    suspend fun insert(entry: GuideEntryEntity): Long

    @Update
    suspend fun update(entry: GuideEntryEntity)

    @Delete
    suspend fun delete(entry: GuideEntryEntity)
}

@Dao
interface IslandSetDao {
    @Query("SELECT * FROM island_sets WHERE userId = :userId ORDER BY sortOrder ASC, id ASC")
    fun observeByUser(userId: Long): Flow<List<IslandSetEntity>>

    @Query("SELECT * FROM island_sets WHERE userId = :userId ORDER BY sortOrder ASC, id ASC")
    suspend fun listByUser(userId: Long): List<IslandSetEntity>

    @Query("SELECT * FROM island_sets ORDER BY userId ASC, sortOrder ASC, id ASC")
    suspend fun listAll(): List<IslandSetEntity>

    @Insert
    suspend fun insert(set: IslandSetEntity): Long

    @Update
    suspend fun update(set: IslandSetEntity)

    @Delete
    suspend fun delete(set: IslandSetEntity)
}

@Dao
interface StalkNoteDao {
    @Query("SELECT * FROM stalk_notes WHERE userId = :userId ORDER BY updatedAt DESC, id DESC")
    fun observeByUser(userId: Long): Flow<List<StalkNoteEntity>>

    @Query("SELECT * FROM stalk_notes WHERE id = :id")
    suspend fun get(id: Long): StalkNoteEntity?

    @Query("SELECT * FROM stalk_notes")
    suspend fun listAll(): List<StalkNoteEntity>

    @Insert
    suspend fun insert(note: StalkNoteEntity): Long

    @Update
    suspend fun update(note: StalkNoteEntity)

    @Delete
    suspend fun delete(note: StalkNoteEntity)
}
