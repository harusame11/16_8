package com.example.fastingguardian.ui.screens.monitoredapps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.MonitoredAppEntity
import com.example.fastingguardian.data.local.db.entity.RiskLevel
import com.example.fastingguardian.data.repository.MonitoredAppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

data class MonitoredAppsUiState(
    val apps: List<MonitoredAppEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val installedSearchQuery: String = ""
)

class MonitoredAppsViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(MonitoredAppsUiState())
    val uiState: StateFlow<MonitoredAppsUiState> = _uiState.asStateFlow()

    private var allApps: List<MonitoredAppEntity> = emptyList()
    private var allInstalledApps: List<InstalledAppInfo> = emptyList()

    init {
        viewModelScope.launch {
            app.monitoredAppRepository.getAll().collect { apps ->
                allApps = apps
                publishMonitoredApps(isLoading = false)
                publishInstalledApps()
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        publishMonitoredApps(isLoading = false)
    }

    fun onInstalledSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(installedSearchQuery = query)
        publishInstalledApps()
    }

    fun setInstalledApps(apps: List<InstalledAppInfo>) {
        allInstalledApps = apps
        publishInstalledApps()
    }

    fun toggleAppEnabled(appEntity: MonitoredAppEntity) {
        viewModelScope.launch {
            app.monitoredAppRepository.setEnabled(appEntity.id, !appEntity.enabled)
        }
    }

    fun removeApp(appEntity: MonitoredAppEntity) {
        viewModelScope.launch {
            app.monitoredAppRepository.remove(appEntity)
        }
    }

    fun updateRiskLevel(appEntity: MonitoredAppEntity, riskLevel: RiskLevel) {
        viewModelScope.launch {
            app.monitoredAppRepository.update(
                appEntity.copy(riskLevel = riskLevel, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun addInstalledApp(installedApp: InstalledAppInfo) {
        viewModelScope.launch {
            val existing = app.monitoredAppRepository.getByPackageName(installedApp.packageName)
            if (existing == null) {
                app.monitoredAppRepository.add(
                    MonitoredAppEntity(
                        packageName = installedApp.packageName,
                        appName = installedApp.appName,
                        category = "custom",
                        riskLevel = RiskLevel.MEDIUM,
                        enabled = true
                    )
                )
            } else {
                app.monitoredAppRepository.update(
                    existing.copy(
                        appName = installedApp.appName,
                        enabled = true,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun addDefaultApps() {
        viewModelScope.launch {
            val existingApps = app.monitoredAppRepository.getAll().first()
            val existingByPackage = existingApps.associateBy { it.packageName }
            val defaults = MonitoredAppRepository.createDefaultList()
            val newApps = defaults.filter { it.packageName !in existingByPackage }
            if (newApps.isNotEmpty()) {
                app.monitoredAppRepository.addAll(newApps)
            }
            defaults.forEach { defaultApp ->
                val existing = existingByPackage[defaultApp.packageName] ?: return@forEach
                if (!existing.enabled) {
                    app.monitoredAppRepository.update(
                        existing.copy(
                            enabled = true,
                            appName = defaultApp.appName,
                            category = defaultApp.category,
                            riskLevel = defaultApp.riskLevel,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    private fun publishMonitoredApps(isLoading: Boolean) {
        val query = _uiState.value.searchQuery.trim().lowercase()
        val filtered = if (query.isBlank()) {
            allApps
        } else {
            allApps.filter {
                it.appName.lowercase().contains(query) ||
                    it.packageName.lowercase().contains(query)
            }
        }
        _uiState.value = _uiState.value.copy(apps = filtered, isLoading = isLoading)
    }

    private fun publishInstalledApps() {
        val query = _uiState.value.installedSearchQuery.trim().lowercase()
        val monitoredPackages = allApps.map { it.packageName }.toSet()
        val filtered = allInstalledApps
            .filter { installedApp ->
                installedApp.packageName !in monitoredPackages &&
                    (query.isBlank() ||
                        installedApp.appName.lowercase().contains(query) ||
                        installedApp.packageName.lowercase().contains(query))
            }
            .sortedWith(compareBy({ it.appName.lowercase() }, { it.packageName }))
        _uiState.value = _uiState.value.copy(installedApps = filtered)
    }
}
