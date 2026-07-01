package com.dds.discipline.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dds.discipline.data.model.MonitoredAppEntity
import com.dds.discipline.data.repository.AppRepository
import com.dds.discipline.data.repository.UsageRepository
import com.dds.discipline.database.AppDatabase
import com.dds.discipline.ui.models.AppUsageUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val apps: List<AppUsageUiState> = emptyList(),
    val hasPermission: Boolean = false,
    val lastUpdated: Long = 0L
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository = AppRepository(
        dao = AppDatabase.getInstance(application).monitoredAppDao()
    )
    
    private val usageRepository = UsageRepository(application)

    // A trigger to forcefully refresh usage stats from Android
    private val _refreshTrigger = MutableStateFlow(System.currentTimeMillis())

    // Raw flow of entities for other parts of the app if needed
    val allApps: StateFlow<List<MonitoredAppEntity>> =
        repository.allApps.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
            initialValue = emptyList()
        )

    val dashboardState: StateFlow<DashboardUiState> = combine(
        repository.allApps,
        _refreshTrigger
    ) { apps, triggerTime ->
        val hasPermission = usageRepository.hasUsagePermission()
        
        if (!hasPermission) {
            return@combine DashboardUiState(
                apps = emptyList(),
                hasPermission = false,
                lastUpdated = triggerTime
            )
        }

        val usageMap = usageRepository.getDailyUsageInMinutes()
        
        val uiStates = apps.map { entity ->
            val usedMinutes = usageMap[entity.packageName] ?: 0
            AppUsageUiState(
                packageName = entity.packageName,
                appName = entity.appName,
                dailyLimitMinutes = entity.dailyLimitMinutes,
                usedTodayMinutes = usedMinutes,
                isEnabled = entity.isEnabled
            )
        }

        DashboardUiState(
            apps = uiStates,
            hasPermission = true,
            lastUpdated = System.currentTimeMillis() // Capture actual time of processing completion
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState()
    )

    fun refreshUsage() {
        _refreshTrigger.value = System.currentTimeMillis()
    }

    // ── Write operations ──────────────────────────────────────────────────────

    fun insert(app: MonitoredAppEntity) {
        viewModelScope.launch { repository.insert(app) }
    }

    fun update(app: MonitoredAppEntity) {
        viewModelScope.launch { repository.update(app) }
    }

    fun delete(app: MonitoredAppEntity) {
        viewModelScope.launch { repository.delete(app) }
    }
}
