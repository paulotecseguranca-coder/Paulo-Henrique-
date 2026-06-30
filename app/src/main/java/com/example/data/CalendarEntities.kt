package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "calendar_sources")
data class CalendarSource(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // GOOGLE, OUTLOOK, ICLOUD, ICAL_URL, LOCAL, MANUAL
    val urlOrAccount: String,
    val colorHex: String,
    val isActive: Boolean = true,
    val lastSynced: Long = 0L
)

@Entity(tableName = "events")
data class Event(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val calendarSourceId: Int, // Refers to CalendarSource.id. If -1, it's manually created
    val title: String,
    val description: String?,
    val location: String?,
    val startTime: Long, // timestamp millis
    val endTime: Long, // timestamp millis
    val allDay: Boolean = false,
    val reminderMinutes: Int = -1, // -1: none, 0: at start, 5, 15, 30, 60, etc.
    val isSynced: Boolean = false,
    val isImportant: Boolean = false,
    val originalUid: String? = null
)
