package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPreferencesRepository
import com.example.data.model.AppLocalPreferences
import com.example.data.model.MainTab
import com.example.data.model.PdfCategory
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.registry.ToolCatalog
import com.example.ui.navigation.DeepLinkDestination
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppNavigationState(
    val selectedTab: MainTab = MainTab.HOME,
    val selectedPdfCategory: PdfCategory? = null,
    val activeTool: ToolDefinition? = null,
    val isPgRemoverOpen: Boolean = false,
    val isDiagnosticsOpen: Boolean = false,
    val quickLaunchAction: String? = null, // "OPEN_PDF", "SELECT_IMAGE", "SCAN_DOC"
    val showPrivacyCenter: Boolean = false,
    val showWhatsNew: Boolean = false,
)

class AppViewModel(
    private val localPrefsRepo: LocalPreferencesRepository,
) : ViewModel() {

    val localPrefs: StateFlow<AppLocalPreferences> = localPrefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppLocalPreferences(),
    )

    private val _navState = MutableStateFlow(AppNavigationState())
    val navState: StateFlow<AppNavigationState> = _navState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val feedbackMessage: StateFlow<Pair<Boolean, String>?> = _feedbackMessage.asStateFlow()
    private var feedbackJob: Job? = null

    private val _isHomeRefreshing = MutableStateFlow(false)
    val isHomeRefreshing: StateFlow<Boolean> = _isHomeRefreshing.asStateFlow()

    private val _dashboardRefreshTick = MutableStateFlow(0)
    val dashboardRefreshTick: StateFlow<Int> = _dashboardRefreshTick.asStateFlow()

    val searchResults: StateFlow<List<ToolDefinition>> = _searchQuery
        .combine(localPrefs) { query, _ ->
            if (query.isBlank()) emptyList() else ToolCatalog.search(query)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    fun selectTab(tab: MainTab) {
        _navState.value = _navState.value.copy(
            selectedTab = tab,
            selectedPdfCategory = if (tab != MainTab.PDF) null else _navState.value.selectedPdfCategory,
            activeTool = null,
            isPgRemoverOpen = false,
            isDiagnosticsOpen = false,
            quickLaunchAction = null,
        )
    }

    fun openPdfCategory(category: PdfCategory?) {
        _navState.value = _navState.value.copy(
            selectedTab = MainTab.PDF,
            selectedPdfCategory = category,
            activeTool = null,
            isPgRemoverOpen = false,
        )
    }

    fun openTool(tool: ToolDefinition, quickAction: String? = null) {
        viewModelScope.launch {
            localPrefsRepo.recordToolOpened(tool.id)
        }
        if (tool.executionKind == ToolExecutionKind.PG_REMOVER_STUDIO) {
            _navState.value = _navState.value.copy(
                isPgRemoverOpen = true,
                activeTool = null,
                quickLaunchAction = quickAction,
            )
        } else {
            _navState.value = _navState.value.copy(
                activeTool = tool,
                isPgRemoverOpen = false,
                quickLaunchAction = quickAction,
            )
        }
    }

    fun openToolById(toolId: String, quickAction: String? = null) {
        ToolCatalog.getById(toolId)?.let { openTool(it, quickAction) }
    }

    fun closeActiveTool() {
        _navState.value = _navState.value.copy(
            activeTool = null,
            isPgRemoverOpen = false,
            isDiagnosticsOpen = false,
            quickLaunchAction = null,
        )
    }

    /**
     * Applies a validated [DeepLinkDestination] cleanly by resetting any transient modal/tool overlays
     * so neither cold nor warm deep link launches create duplicate navigation stacks.
     */
    fun applyDeepLink(destination: DeepLinkDestination) {
        when (destination) {
            DeepLinkDestination.Home -> {
                _navState.value = AppNavigationState(selectedTab = MainTab.HOME)
            }
            is DeepLinkDestination.WorkspaceTab -> {
                _navState.value = AppNavigationState(selectedTab = destination.tab)
            }
            is DeepLinkDestination.PdfCategoryScreen -> {
                _navState.value = AppNavigationState(
                    selectedTab = MainTab.PDF,
                    selectedPdfCategory = destination.category,
                )
            }
            is DeepLinkDestination.Tool -> {
                val tool = ToolCatalog.getById(destination.toolId)
                if (tool == null) {
                    _navState.value = AppNavigationState(selectedTab = MainTab.HOME)
                } else {
                    _navState.value = AppNavigationState(selectedTab = destination.parentTab)
                    openTool(tool)
                }
            }
        }
    }

    fun setShowDiagnostics(show: Boolean) {
        _navState.value = _navState.value.copy(isDiagnosticsOpen = show)
    }

    fun setShowPrivacyCenter(show: Boolean) {
        _navState.value = _navState.value.copy(showPrivacyCenter = show)
    }

    fun setShowWhatsNew(show: Boolean) {
        _navState.value = _navState.value.copy(showWhatsNew = show)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun commitSearchQuery(query: String) {
        viewModelScope.launch {
            localPrefsRepo.recordSearchQuery(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            localPrefsRepo.clearSearchHistory()
        }
    }

    fun toggleFavorite(toolId: String) {
        val wasSaved = toolId in localPrefs.value.favoriteToolIds
        val toolName = ToolCatalog.getById(toolId)?.shortName ?: "Tool"
        viewModelScope.launch {
            localPrefsRepo.toggleFavorite(toolId)
        }
        val savedNow = !wasSaved
        showFeedback(
            isPositive = savedNow,
            message = if (savedNow) "Saved \"$toolName\" to Saved Tools" else "Removed \"$toolName\" from Saved Tools",
        )
    }

    fun showFeedback(isPositive: Boolean, message: String) {
        feedbackJob?.cancel()
        _feedbackMessage.value = isPositive to message
        feedbackJob = viewModelScope.launch {
            delay(2200L)
            _feedbackMessage.value = null
        }
    }

    fun dismissFeedback() {
        feedbackJob?.cancel()
        _feedbackMessage.value = null
    }

    /**
     * Refreshes the Home Dashboard cleanly: runs optional background temp cache cleanup,
     * bumps the dashboard refresh tick (updating greeting & workspace lists), and settles smoothly.
     */
    fun refreshHomeDashboard(onCleanupTempFiles: () -> Unit = {}) {
        if (_isHomeRefreshing.value) return
        _isHomeRefreshing.value = true
        viewModelScope.launch {
            runCatching { onCleanupTempFiles() }
            delay(650L)
            _dashboardRefreshTick.value = _dashboardRefreshTick.value + 1
            _isHomeRefreshing.value = false
            showFeedback(isPositive = true, message = "Dashboard refreshed")
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { localPrefsRepo.setThemeMode(mode) }
    }

    fun setDefaultSaveLocation(locationId: String) {
        viewModelScope.launch { localPrefsRepo.setDefaultSaveLocation(locationId) }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch { localPrefsRepo.setLanguage(lang) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { localPrefsRepo.setHapticFeedback(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { localPrefsRepo.setSoundEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { localPrefsRepo.setNotificationsEnabled(enabled) }
    }

    fun setDefaultPdfQuality(quality: String) {
        viewModelScope.launch { localPrefsRepo.setDefaultPdfQuality(quality) }
    }

    fun setDefaultImageFormat(format: String) {
        viewModelScope.launch { localPrefsRepo.setDefaultImageFormat(format) }
    }

    fun markPgOnboardingComplete() {
        viewModelScope.launch { localPrefsRepo.setPgOnboardingCompleted(true) }
    }

    fun clearUsageHistory() {
        viewModelScope.launch { localPrefsRepo.clearUsageHistory() }
    }

    fun applyCloudPreferences(
        themeMode: String,
        language: String,
        hapticFeedback: Boolean,
        notificationsEnabled: Boolean,
        defaultPdfQuality: String,
        defaultImageFormat: String,
    ) {
        viewModelScope.launch {
            localPrefsRepo.applyCloudPreferences(
                themeMode = themeMode,
                language = language,
                hapticFeedback = hapticFeedback,
                notificationsEnabled = notificationsEnabled,
                defaultPdfQuality = defaultPdfQuality,
                defaultImageFormat = defaultImageFormat,
            )
        }
    }
}
