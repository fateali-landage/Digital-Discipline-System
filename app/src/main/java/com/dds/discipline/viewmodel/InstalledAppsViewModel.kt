package com.dds.discipline.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dds.discipline.data.model.InstalledApp
import com.dds.discipline.data.model.MonitoredAppEntity
import com.dds.discipline.data.repository.AppRepository
import com.dds.discipline.database.AppDatabase
import com.dds.discipline.utils.InstalledAppsManager
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for [com.dds.discipline.ui.screens.InstalledAppsScreen].
 * 
 * Manages the state of the installed applications list, search filtering,
 * and user selections. Handles saving selected apps to the database.
 *
 * @param application The application instance used to access PackageManager and AppDatabase.
 */
class InstalledAppsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository = AppRepository(
        dao = AppDatabase.getInstance(application).monitoredAppDao()
    )

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    // Holds the raw list of apps fetched from the system
    private val _allApps = MutableStateFlow<List<InstalledApp>>(emptyList())

    // A reactive combination of the raw apps and the current search query.
    // Compose will collect this to display the UI.
    val filteredApps: StateFlow<List<InstalledApp>> = combine(_allApps, _searchQuery) { apps, query ->
        if (query.isBlank()) {
            apps
        } else {
            apps.filter {
                it.appName.contains(query, ignoreCase = true) || 
                it.packageName.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    // One-time events like navigation
    private val _navigationEvent = Channel<NavigationEvent>()
    val navigationEvent = _navigationEvent.receiveAsFlow()

    init {
        loadApps()
    }

    /**
     * Fetches the installed apps asynchronously.
     */
    private fun loadApps() {
        viewModelScope.launch {
            _isLoading.value = true
            val apps = InstalledAppsManager.getInstalledApps(getApplication())
            _allApps.value = apps
            _isLoading.value = false
        }
    }

    /**
     * Updates the current search query, triggering a re-evaluation of [filteredApps].
     */
    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    /**
     * Toggles the selection state of a specific app.
     */
    fun toggleAppSelection(packageName: String) {
        _allApps.value = _allApps.value.map {
            if (it.packageName == packageName) {
                it.copy(selected = !it.selected)
            } else {
                it
            }
        }
    }

    /**
     * Saves all currently selected apps into the Room database and triggers
     * navigation back to the previous screen.
     */
    fun saveSelectedApps() {
        val selectedApps = _allApps.value.filter { it.selected }
        if (selectedApps.isEmpty()) {
            // Nothing to save, just return
            viewModelScope.launch {
                _navigationEvent.send(NavigationEvent.NavigateToMonitoredApps)
            }
            return
        }

        viewModelScope.launch {
            val currentTime = System.currentTimeMillis()
            selectedApps.forEach { app ->
                val entity = MonitoredAppEntity(
                    packageName = app.packageName,
                    appName = app.appName,
                    dailyLimitMinutes = 30, // Default value
                    isEnabled = true,
                    createdAt = currentTime
                )
                repository.insert(entity) // Duplicates ignored by Room OnConflictStrategy
            }
            _navigationEvent.send(NavigationEvent.NavigateToMonitoredApps)
        }
    }

    sealed class NavigationEvent {
        data object NavigateToMonitoredApps : NavigationEvent()
    }
}
