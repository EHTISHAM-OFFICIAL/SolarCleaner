package com.solarcleaner.app.data.repo

import com.solarcleaner.app.data.db.EventDao
import com.solarcleaner.app.data.db.EventEntity
import com.solarcleaner.app.domain.EventFilter
import com.solarcleaner.app.domain.EventType
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: EventDao) {
    fun events(filter: EventFilter): Flow<List<EventEntity>> =
        dao.observeByTypes(filter.types.map { it.name })

    fun recent(limit: Int): Flow<List<EventEntity>> = dao.observeRecent(limit)

    /** Number of recorded command events (start/stop/pump), as the dashboard "operations" count. */
    fun commandCount(): Flow<Int> = dao.observeCount(EventType.COMMANDS.map { it.name })

    fun lastCommand(): Flow<EventEntity?> = dao.observeLatest(EventType.COMMANDS.map { it.name })

    suspend fun clear() = dao.clear()
}
