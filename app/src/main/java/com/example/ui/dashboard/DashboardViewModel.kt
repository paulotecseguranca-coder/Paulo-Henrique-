package com.example.ui.dashboard

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CalendarRepository
import com.example.data.CalendarSource
import com.example.data.Event
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CalendarRepository
    private val context: Context get() = getApplication()

    init {
        val database = AppDatabase.getInstance(application)
        repository = CalendarRepository(database)

        // Seed default calendar sources if empty
        viewModelScope.launch {
            repository.allSources.first().let { sources ->
                if (sources.isEmpty()) {
                    // Seed standard sources
                    val localSource = CalendarSource(
                        name = "Calendário do Dispositivo",
                        type = "LOCAL",
                        urlOrAccount = "Android System",
                        colorHex = "#4CAF50" // Green
                    )
                    val googleMock = CalendarSource(
                        name = "Google Calendar (Pessoal)",
                        type = "GOOGLE",
                        urlOrAccount = "paulotecseguranca@gmail.com",
                        colorHex = "#4285F4" // Google Blue
                    )
                    val outlookMock = CalendarSource(
                        name = "Outlook (Trabalho)",
                        type = "OUTLOOK",
                        urlOrAccount = "paulo.silva@empresa.com",
                        colorHex = "#0078D4" // Outlook Blue
                    )

                    repository.insertSource(localSource)
                    repository.insertSource(googleMock)
                    repository.insertSource(outlookMock)
                }
            }
        }
    }

    val sources: StateFlow<List<CalendarSource>> = repository.allSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<Event>> = repository.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected Date for calendar grid
    private val _selectedDate = MutableStateFlow(Calendar.getInstance())
    val selectedDate: StateFlow<Calendar> = _selectedDate.asStateFlow()

    // Filter states
    private val _selectedSourceFilters = MutableStateFlow<Set<Int>>(emptySet())
    val selectedSourceFilters: StateFlow<Set<Int>> = _selectedSourceFilters.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Syncing UI state
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    // Computed filtered events for selected date & selected filters
    val filteredEvents: StateFlow<List<Event>> = combine(
        events,
        selectedDate,
        selectedSourceFilters,
        searchQuery
    ) { allEvents, selDate, activeFilters, query ->
        allEvents.filter { event ->
            // Date match (same day, month, year)
            val eventCal = Calendar.getInstance().apply { timeInMillis = event.startTime }
            val sameDay = eventCal.get(Calendar.YEAR) == selDate.get(Calendar.YEAR) &&
                    eventCal.get(Calendar.DAY_OF_YEAR) == selDate.get(Calendar.DAY_OF_YEAR)

            // Source filter match (if activeFilters is not empty, sourceId must be in activeFilters)
            val sourceMatch = activeFilters.isEmpty() || activeFilters.contains(event.calendarSourceId)

            // Search query match
            val queryMatch = query.isEmpty() ||
                    event.title.contains(query, ignoreCase = true) ||
                    (event.description?.contains(query, ignoreCase = true) ?: false) ||
                    (event.location?.contains(query, ignoreCase = true) ?: false)

            sameDay && sourceMatch && queryMatch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All events filtered by source & search query (not restricted to selected date) for list search view
    val allFilteredEvents: StateFlow<List<Event>> = combine(
        events,
        selectedSourceFilters,
        searchQuery
    ) { allEvents, activeFilters, query ->
        allEvents.filter { event ->
            val sourceMatch = activeFilters.isEmpty() || activeFilters.contains(event.calendarSourceId)
            val queryMatch = query.isEmpty() ||
                    event.title.contains(query, ignoreCase = true) ||
                    (event.description?.contains(query, ignoreCase = true) ?: false) ||
                    (event.location?.contains(query, ignoreCase = true) ?: false)

            sourceMatch && queryMatch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectDate(calendar: Calendar) {
        _selectedDate.value = calendar
    }

    fun toggleSourceFilter(sourceId: Int) {
        val current = _selectedSourceFilters.value.toMutableSet()
        if (current.contains(sourceId)) {
            current.remove(sourceId)
        } else {
            current.add(sourceId)
        }
        _selectedSourceFilters.value = current
    }

    fun clearFilters() {
        _selectedSourceFilters.value = emptySet()
        _searchQuery.value = ""
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun syncAll() {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Sincronizando todas as contas..."
            try {
                repository.syncAllActiveSources(context)
                _syncMessage.value = "Sincronização concluída com sucesso!"
            } catch (e: Exception) {
                _syncMessage.value = "Erro ao sincronizar: ${e.localizedMessage}"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun syncSource(sourceId: Int) {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Sincronizando conta..."
            val result = repository.syncSource(context, sourceId)
            _isSyncing.value = false
            if (result.isSuccess) {
                _syncMessage.value = "Sincronização concluída com sucesso!"
            } else {
                _syncMessage.value = "Erro ao sincronizar: ${result.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun addSource(name: String, type: String, urlOrAccount: String, colorHex: String) {
        viewModelScope.launch {
            val newSource = CalendarSource(
                name = name,
                type = type,
                urlOrAccount = urlOrAccount,
                colorHex = colorHex,
                isActive = true
            )
            val id = repository.insertSource(newSource)
            // Trigger automatic sync for the newly added source
            syncSource(id.toInt())
        }
    }

    fun toggleSourceActive(source: CalendarSource) {
        viewModelScope.launch {
            val updated = source.copy(isActive = !source.isActive)
            repository.updateSource(updated)
            if (updated.isActive) {
                syncSource(updated.id)
            }
        }
    }

    fun deleteSource(sourceId: Int) {
        viewModelScope.launch {
            repository.deleteSource(sourceId)
        }
    }

    fun saveEvent(
        id: String?,
        title: String,
        description: String?,
        location: String?,
        startTime: Long,
        endTime: Long,
        allDay: Boolean,
        reminderMinutes: Int,
        calendarSourceId: Int,
        isImportant: Boolean
    ) {
        viewModelScope.launch {
            val event = Event(
                id = id ?: UUID.randomUUID().toString(),
                calendarSourceId = calendarSourceId,
                title = title,
                description = description,
                location = location,
                startTime = startTime,
                endTime = endTime,
                allDay = allDay,
                reminderMinutes = reminderMinutes,
                isSynced = id != null && id.startsWith("sim_") || id?.startsWith("ics_") == true || id?.startsWith("local_") == true,
                isImportant = isImportant
            )
            repository.insertEvent(context, event)
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch {
            repository.deleteEvent(context, event)
        }
    }
}
