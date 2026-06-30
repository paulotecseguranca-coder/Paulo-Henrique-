package com.example.sync

import com.example.data.Event
import java.text.SimpleDateFormat
import java.util.*

object IcsParser {

    fun parse(icsText: String, sourceId: Int): List<Event> {
        val events = mutableListOf<Event>()
        
        // Step 1: Unfold lines (ICS files wrap lines using a newline followed by a space)
        val unfoldedText = icsText.replace("\r\n ", "").replace("\n ", "")
        val lines = unfoldedText.split(Regex("\\r?\\n"))

        var inEvent = false
        var currentUid = ""
        var currentSummary = ""
        var currentDescription = ""
        var currentLocation = ""
        var currentStartStr = ""
        var currentEndStr = ""
        var isAllDay = false
        var isImportant = false

        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.isEmpty()) continue

            if (trimmedLine == "BEGIN:VEVENT") {
                inEvent = true
                currentUid = ""
                currentSummary = ""
                currentDescription = ""
                currentLocation = ""
                currentStartStr = ""
                currentEndStr = ""
                isAllDay = false
                isImportant = false
                continue
            }

            if (trimmedLine == "END:VEVENT") {
                if (inEvent) {
                    val startMillis = parseIcsDate(currentStartStr)
                    if (startMillis != null) {
                        val endMillis = parseIcsDate(currentEndStr) ?: (startMillis + 3600000) // Default 1hr if end is missing
                        events.add(
                            Event(
                                id = "ics_${sourceId}_${currentUid.ifEmpty { UUID.randomUUID().toString() }}",
                                calendarSourceId = sourceId,
                                title = currentSummary.ifEmpty { "Sem Título" },
                                description = currentDescription.ifEmpty { null },
                                location = currentLocation.ifEmpty { null },
                                startTime = startMillis,
                                endTime = endMillis,
                                allDay = isAllDay,
                                reminderMinutes = 15, // Default reminder 15 minutes before
                                isSynced = true,
                                isImportant = isImportant || currentSummary.contains("urgente", ignoreCase = true) || currentSummary.contains("importante", ignoreCase = true),
                                originalUid = currentUid
                            )
                        )
                    }
                }
                inEvent = false
                continue
            }

            if (inEvent) {
                val colonIdx = trimmedLine.indexOf(':')
                if (colonIdx == -1) continue
                val rawKey = trimmedLine.substring(0, colonIdx)
                val rawValue = trimmedLine.substring(colonIdx + 1)
                
                // Extract parameters if any (e.g. DTSTART;TZID=America/New_York)
                val key = rawKey.split(';')[0].uppercase()

                // Decodes standard ics text escaping (\n, \t, \, etc.)
                val value = rawValue
                    .replace("\\n", "\n")
                    .replace("\\t", "\t")
                    .replace("\\,", ",")
                    .replace("\\;", ";")
                    .replace("\\\\", "\\")

                when (key) {
                    "UID" -> currentUid = value
                    "SUMMARY" -> currentSummary = value
                    "DESCRIPTION" -> currentDescription = value
                    "LOCATION" -> currentLocation = value
                    "DTSTART" -> {
                        currentStartStr = value
                        if (!value.contains("T")) {
                            isAllDay = true
                        }
                    }
                    "DTEND" -> currentEndStr = value
                    "PRIORITY" -> {
                        val prio = value.toIntOrNull() ?: 0
                        if (prio in 1..4) { // high priority in iCal is 1-4
                            isImportant = true
                        }
                    }
                }
            }
        }

        return events
    }

    private fun parseIcsDate(dateStr: String): Long? {
        val cleanStr = dateStr.trim()
        if (cleanStr.isEmpty()) return null

        val formats = listOf(
            SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") },
            SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US),
            SimpleDateFormat("yyyyMMdd", Locale.US)
        )

        for (format in formats) {
            try {
                val date = format.parse(cleanStr)
                if (date != null) {
                    return date.time
                }
            } catch (e: Exception) {
                // Continue trying other formats
            }
        }
        return null
    }
}
