package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarSourceDao {
    @Query("SELECT * FROM calendar_sources ORDER BY name ASC")
    fun getAllSources(): Flow<List<CalendarSource>>

    @Query("SELECT * FROM calendar_sources ORDER BY name ASC")
    suspend fun getAllSourcesSync(): List<CalendarSource>

    @Query("SELECT * FROM calendar_sources WHERE id = :id")
    suspend fun getSourceById(id: Int): CalendarSource?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: CalendarSource): Long

    @Update
    suspend fun updateSource(source: CalendarSource)

    @Delete
    suspend fun deleteSource(source: CalendarSource)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY startTime ASC")
    fun getAllEvents(): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE calendarSourceId = :sourceId ORDER BY startTime ASC")
    fun getEventsBySource(sourceId: Int): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventById(id: String): Event?

    @Query("SELECT * FROM events WHERE id = :id")
    fun getEventByIdFlow(id: String): Flow<Event?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<Event>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: Event)

    @Delete
    suspend fun deleteEvent(event: Event)

    @Query("DELETE FROM events WHERE calendarSourceId = :sourceId")
    suspend fun deleteEventsBySource(sourceId: Int)

    @Query("SELECT * FROM events WHERE startTime > :now AND reminderMinutes >= 0")
    suspend fun getFutureEventsWithReminders(now: Long): List<Event>
}
