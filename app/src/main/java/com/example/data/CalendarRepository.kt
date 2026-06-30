package com.example.data

import android.content.Context
import com.example.sync.AndroidCalendarSyncer
import com.example.sync.IcsParser
import com.example.notification.EventNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Calendar
import java.util.UUID

class CalendarRepository(private val database: AppDatabase) {

    private val sourceDao = database.calendarSourceDao()
    private val eventDao = database.eventDao()

    val allSources: Flow<List<CalendarSource>> = sourceDao.getAllSources()
    val allEvents: Flow<List<Event>> = eventDao.getAllEvents()

    fun getEventsBySource(sourceId: Int): Flow<List<Event>> = eventDao.getEventsBySource(sourceId)

    suspend fun getSourceById(id: Int): CalendarSource? = sourceDao.getSourceById(id)

    suspend fun insertSource(source: CalendarSource): Long = sourceDao.insertSource(source)

    suspend fun updateSource(source: CalendarSource) = sourceDao.updateSource(source)

    suspend fun deleteSource(sourceId: Int) {
        val source = sourceDao.getSourceById(sourceId)
        if (source != null) {
            sourceDao.deleteSource(source)
            eventDao.deleteEventsBySource(sourceId)
        }
    }

    suspend fun insertEvent(context: Context, event: Event) {
        eventDao.insertEvent(event)
        // Schedule custom alarm notification for this event
        EventNotificationScheduler.schedule(context, event)
    }

    suspend fun deleteEvent(context: Context, event: Event) {
        eventDao.deleteEvent(event)
        // Cancel notification alarm for this event
        EventNotificationScheduler.cancel(context, event)
    }

    suspend fun getEventById(id: String): Event? = eventDao.getEventById(id)

    suspend fun syncAllActiveSources(context: Context) {
        val activeSources = withContext(Dispatchers.IO) {
            sourceDao.getAllSourcesSync().filter { it.isActive }
        }
        for (source in activeSources) {
            syncSource(context, source.id)
        }
    }

    suspend fun syncSource(context: Context, sourceId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val source = sourceDao.getSourceById(sourceId) ?: return@withContext Result.failure(Exception("Fonte não encontrada"))

        try {
            val syncedEvents = when (source.type) {
                "LOCAL" -> {
                    AndroidCalendarSyncer.syncLocalCalendars(context, sourceId)
                }
                "ICAL_URL" -> {
                    fetchAndParseIcs(source.urlOrAccount, sourceId)
                }
                // Google & Outlook mock sync for simulated account connections
                "GOOGLE", "OUTLOOK", "ICLOUD" -> {
                    generateSimulatedSyncEvents(sourceId, source.type, source.urlOrAccount)
                }
                else -> emptyList()
            }

            // Replace events in database
            eventDao.deleteEventsBySource(sourceId)
            eventDao.insertEvents(syncedEvents)

            // Update source synced timestamp
            val updatedSource = source.copy(lastSynced = System.currentTimeMillis())
            sourceDao.updateSource(updatedSource)

            // Reschedule notification alarms for the new events
            for (event in syncedEvents) {
                EventNotificationScheduler.schedule(context, event)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun fetchAndParseIcs(url: String, sourceId: Int): List<Event> {
        val client = OkHttpClient()
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Erro ao baixar feed ICS: $response")
            val bodyString = response.body?.string() ?: ""
            return IcsParser.parse(bodyString, sourceId)
        }
    }

    private fun generateSimulatedSyncEvents(sourceId: Int, type: String, account: String): List<Event> {
        // Generates realistic sync data to keep the UI fully rich even if external URLs aren't set
        val list = mutableListOf<Event>()
        val baseTime = Calendar.getInstance().apply {
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }

        val platformName = when(type) {
            "GOOGLE" -> "Google"
            "OUTLOOK" -> "Outlook"
            "ICLOUD" -> "iCloud"
            else -> "Outro"
        }

        // Event 1: Today
        val todayStart = baseTime.clone() as Calendar
        todayStart.add(Calendar.HOUR_OF_DAY, 2)
        val todayEnd = todayStart.clone() as Calendar
        todayEnd.add(Calendar.HOUR_OF_DAY, 1)

        list.add(
            Event(
                id = "sim_${sourceId}_1",
                calendarSourceId = sourceId,
                title = "[$platformName] Alinhamento Semanal de Projetos",
                description = "Reunião de status do projeto com a equipe. Revisão de entregas e cronograma de deploy.",
                location = "Google Meet (meet.google.com/abc-defg-hij)",
                startTime = todayStart.timeInMillis,
                endTime = todayEnd.timeInMillis,
                reminderMinutes = 15,
                isSynced = true,
                isImportant = true
            )
        )

        // Event 2: Tomorrow
        val tomorrowStart = baseTime.clone() as Calendar
        tomorrowStart.add(Calendar.DAY_OF_YEAR, 1)
        tomorrowStart.set(Calendar.HOUR_OF_DAY, 14)
        val tomorrowEnd = tomorrowStart.clone() as Calendar
        tomorrowEnd.add(Calendar.HOUR_OF_DAY, 2)

        list.add(
            Event(
                id = "sim_${sourceId}_2",
                calendarSourceId = sourceId,
                title = "[$platformName] Mentoria de Carreira & Feedback",
                description = "Sessão mensal de mentoria e alinhamento de objetivos profissionais com o gestor.",
                location = "Escritório Central - Sala 4A",
                startTime = tomorrowStart.timeInMillis,
                endTime = tomorrowEnd.timeInMillis,
                reminderMinutes = 30,
                isSynced = true,
                isImportant = false
            )
        )

        // Event 3: Next week
        val nextWeekStart = baseTime.clone() as Calendar
        nextWeekStart.add(Calendar.DAY_OF_YEAR, 3)
        nextWeekStart.set(Calendar.HOUR_OF_DAY, 10)
        val nextWeekEnd = nextWeekStart.clone() as Calendar
        nextWeekEnd.add(Calendar.HOUR_OF_DAY, 1)

        list.add(
            Event(
                id = "sim_${sourceId}_3",
                calendarSourceId = sourceId,
                title = "[$platformName] Revisão Médica Anual",
                description = "Checkup anual de saúde preventiva.",
                location = "Clínica Saúde & Vida",
                startTime = nextWeekStart.timeInMillis,
                endTime = nextWeekEnd.timeInMillis,
                reminderMinutes = 60,
                isSynced = true,
                isImportant = true
            )
        )

        return list
    }
}
