package com.solarcleaner.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Insert
    suspend fun insert(event: EventEntity)

    @Query("SELECT * FROM events WHERE type IN (:types) ORDER BY timestamp DESC, id DESC")
    fun observeByTypes(types: List<String>): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<EventEntity>>

    @Query("SELECT COUNT(*) FROM events WHERE type IN (:types)")
    fun observeCount(types: List<String>): Flow<Int>

    @Query("SELECT * FROM events WHERE type IN (:types) ORDER BY timestamp DESC, id DESC LIMIT 1")
    fun observeLatest(types: List<String>): Flow<EventEntity?>

    /** Keeps the table bounded so months of use never bloat the phone. */
    @Query("DELETE FROM events WHERE id NOT IN (SELECT id FROM events ORDER BY timestamp DESC, id DESC LIMIT 5000)")
    suspend fun prune()

    @Query("DELETE FROM events")
    suspend fun clear()
}
