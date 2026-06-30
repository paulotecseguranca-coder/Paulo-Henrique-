package com.example.sync

import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.data.Event
import java.util.*

object AndroidCalendarSyncer {

    fun syncLocalCalendars(context: Context, sourceId: Int): List<Event> {
        if (ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_CALENDAR
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }

        val events = mutableListOf<Event>()
        val contentResolver = context.contentResolver

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.CALENDAR_ID
        )

        // Sync events from 14 days ago up to 60 days in the future
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -14)
        val startMillis = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, 74) // -14 + 74 = +60 days
        val endMillis = calendar.timeInMillis

        val selection = "(${CalendarContract.Events.DTSTART} >= ?) AND (${CalendarContract.Events.DTSTART} <= ?) AND (${CalendarContract.Events.DELETED} != 1)"
        val selectionArgs = arrayOf(startMillis.toString(), endMillis.toString())

        try {
            contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Events._ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Events.TITLE)
                val descIdx = cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION)
                val locIdx = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
                val startIdx = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
                val endIdx = cursor.getColumnIndex(CalendarContract.Events.DTEND)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Events.ALL_DAY)
                val calIdIdx = cursor.getColumnIndex(CalendarContract.Events.CALENDAR_ID)

                while (cursor.moveToNext()) {
                    val localId = cursor.getString(idIdx)
                    val title = cursor.getString(titleIdx) ?: "Sem Título"
                    val description = cursor.getString(descIdx)
                    val location = cursor.getString(locIdx)
                    val eventStart = cursor.getLong(startIdx)
                    val eventEnd = cursor.getLong(endIdx)
                    val allDayValue = cursor.getInt(allDayIdx) == 1
                    val calId = cursor.getLong(calIdIdx)

                    events.add(
                        Event(
                            id = "local_${sourceId}_${calId}_$localId",
                            calendarSourceId = sourceId,
                            title = title,
                            description = description,
                            location = location,
                            startTime = eventStart,
                            endTime = if (eventEnd > eventStart) eventEnd else (eventStart + 3600000),
                            allDay = allDayValue,
                            reminderMinutes = 15, // Default reminder
                            isSynced = true,
                            isImportant = title.contains("urgente", ignoreCase = true) || title.contains("importante", ignoreCase = true),
                            originalUid = localId
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return events
    }
}
