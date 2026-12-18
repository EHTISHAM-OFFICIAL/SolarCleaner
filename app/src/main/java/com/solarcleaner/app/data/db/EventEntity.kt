package com.solarcleaner.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.solarcleaner.app.domain.EventType

/** One observed or confirmed event. Only real events are ever stored. */
@Entity(tableName = "events", indices = [Index("timestamp")])
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val type: String,
    val message: String,
) {
    val eventType: EventType? get() = runCatching { EventType.valueOf(type) }.getOrNull()
}
