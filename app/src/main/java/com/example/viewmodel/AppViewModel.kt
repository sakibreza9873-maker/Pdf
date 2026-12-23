package com.example.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.OfflineActivityQueueRepository
import com.example.data.model.AppLocalPreferences
import com.example.data.model.MainTab
import com.example.data.model.PdfCategory
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.registry.ToolCatalog
import com.example.ui.navigation.DeepLinkDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppNavigationState(
    val selectedTab: MainTab = MainTab.HOME,
    val activeTool: ToolDefinition? = null,
    val isPgRemoverOpen: Boolean = false,
    val isDiagnosticsOpen: Boolean = false,
    val quickLaunchAction: String? = null, // "OPEN_PDF", "SELECT_IMAGE", "SCAN_DOC"
    val showPrivacyCenter: Boolean = false,
    val showWhatsNew: Boolean = false,
)

class AppViewModel(
    private val localPrefsRepo: LocalPreferencesRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private companion object {
        const val KEY_SELECTED_TAB = "nav_selected_tab"
        const val KEY_ACTIVE_TOOL_ID = "nav_active_tool_id"
        const val KEY_PG_REMOVER_OPEN = "nav_pg_remover_open"
    }

    private fun restoreInitialNavState(): AppNavigationState {
        val savedTabName = savedStateHandle.get<String>(KEY_SELECTED_TAB)
        val restoredTab = MainTab.entries.firstOrNull { it.name == savedTabName } ?: MainTab.HOME
        val restoredToolId = savedStateHandle.get<String>(KEY_ACTIVE_TOOL_ID)
        val restoredTool = restoredToolId?.let { ToolCatalog.getById(it) }
        val restoredPgRemover = savedStateHandle.get<Boolean>(KEY_PG_REMOVER_OPEN) == true
        return AppNavigationState(
            selectedTab = restoredTab,
            activeTool = if (restoredPgRemover) null else restoredTool,
            isPgRemoverOpen = restoredPgRemover,
        )
    }

    private fun persistNavState(state: AppNavigationState) {
        savedStateHandle[KEY_SELECTED_TAB] = state.selectedTab.name
        savedStateHandle[KEY_ACTIVE_TOOL_ID] = state.activeTool?.id
        savedStateHandle[KEY_PG_REMOVER_OPEN] = state.isPgRemoverOpen
    }

    private fun updateNavState(transform: (AppNavigationState) -> AppNavigationState) {
        val next = transform(_navState.value)
        _navState.value = next
        persistNavState(next)
    }

    val localPrefs: StateFlow<AppLocalPreferences> = localPrefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppLocalPreferences(),
    )

    val firstVisitGuideCompleted: StateFlow<Boolean?> = localPrefsRepo.firstVisitGuideCompletedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    private val _showVisitorGuide = MutableStateFlow(false)
    val showVisitorGuide: StateFlow<Boolean> = _showVisitorGuide.asStateFlow()

    private val _navState = MutableStateFlow(restoreInitialNavState())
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

    private val _aiAssistantSeedText = MutableStateFlow("")
    val aiAssistantSeedText: StateFlow<String> = _aiAssistantSeedText.asStateFlow()

    val searchResults: StateFlow<List<ToolDefinition>> = _searchQuery
        .combine(localPrefs) { query, _ ->
            if (query.isBlank()) emptyList() else ToolCatalog.search(query)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    fun selectTab(tab: MainTab) {
        updateNavState { current ->
            current.copy(
                selectedTab = tab,
                activeTool = null,
                isPgRemoverOpen = false,
                isDiagnosticsOpen = false,
                quickLaunchAction = null,
            )
        }
    }

    fun openTool(tool: ToolDefinition, quickAction: String? = null) {
        viewModelScope.launch {
            localPrefsRepo.recordToolOpened(tool.id)
        }
        OfflineActivityQueueRepository.enqueueEvent(
            actionType = "TOOL_USED",
            details = "Opened ${tool.name} (${tool.id})",
        )
        if (tool.executionKind == ToolExecutionKind.PG_REMOVER_STUDIO) {
            updateNavState { current ->
                current.copy(
                    isPgRemoverOpen = true,
                    activeTool = null,
                    quickLaunchAction = quickAction,
                )
            }
        } else {
            updateNavState { current ->
                current.copy(
                    activeTool = tool,
                    isPgRemoverOpen = false,
                    quickLaunchAction = quickAction,
                )
            }
        }
    }

    fun openToolById(toolId: String, quickAction: String? = null) {
        ToolCatalog.getById(toolId)?.let { openTool(it, quickAction) }
    }

    fun openAiAssistantWithText(seedText: String) {
        _aiAssistantSeedText.value = seedText
        openToolById("ai_doc_assistant")
    }

    fun closeActiveTool() {
        updateNavState { current ->
            current.copy(
                activeTool = null,
                isPgRemoverOpen = false,
                isDiagnosticsOpen = false,
                quickLaunchAction = null,
            )
        }
    }

    /**
     * Applies a validated [DeepLinkDestination] cleanly by resetting any transient modal/tool overlays
     * so neither cold nor warm deep link launches create duplicate navigation stacks.
     */
    fun applyDeepLink(destination: DeepLinkDestination) {
        when (destination) {
            DeepLinkDestination.Home -> {
                updateNavState { AppNavigationState(selectedTab = MainTab.HOME) }
            }
            is DeepLinkDestination.WorkspaceTab -> {
                updateNavState { AppNavigationState(selectedTab = destination.tab) }
            }
            is DeepLinkDestination.PdfCategoryScreen -> {
                updateNavState { AppNavigationState(selectedTab = MainTab.HOME) }
            }
            is DeepLinkDestination.Tool -> {
                val tool = ToolCatalog.getById(destination.toolId)
                if (tool == null) {
                    updateNavState { AppNavigationState(selectedTab = MainTab.HOME) }
                } else {
                    updateNavState { AppNavigationState(selectedTab = destination.parentTab) }
                    openTool(tool)
                }
            }
        }
    }

    fun setShowDiagnostics(show: Boolean) {
        updateNavState { it.copy(isDiagnosticsOpen = show) }
    }

    fun setShowPrivacyCenter(show: Boolean) {
        updateNavState { it.copy(showPrivacyCenter = show) }
    }

    fun setShowWhatsNew(show: Boolean) {
        updateNavState { it.copy(showWhatsNew = show) }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun commitSearchQuery(query: String) {
        val clean = query.trim()
        viewModelScope.launch {
            localPrefsRepo.recordSearchQuery(clean)
        }
        if (clean.length >= 2) {
            OfflineActivityQueueRepository.enqueueEvent(
                actionType = "TOOL_SEARCH",
                details = "Searched: ${clean.take(80)}",
            )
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

    fun toggleCustomHomeTool(toolId: String) {
        val wasPinned = toolId in localPrefs.value.customHomeToolIds
        val toolName = ToolCatalog.getById(toolId)?.shortName ?: "Tool"
        viewModelScope.launch {
            localPrefsRepo.toggleCustomHomeTool(toolId)
        }
        showFeedback(
            isPositive = !wasPinned,
            message = if (!wasPinned) "Added \"$toolName\" to Home Workspace" else "Updated Home Workspace tools",
        )
    }

    fun resetCustomHomeTools() {
        viewModelScope.launch {
            localPrefsRepo.resetCustomHomeTools()
        }
        showFeedback(
            isPositive = true,
            message = "Reset Home Workspace to Editorial defaults",
        )
    }

    fun showFeedback(isPositive: Boolean, message: String) {
        feedbackJob?.cancel()
        _feedbackMessage.value = isPositive to message
        feedbackJob = viewModelScope.launch {
            delay(1800L)
            _feedbackMessage.value = null
        }
    }

    fun dismissFeedback() {
        feedbackJob?.cancel()
        _feedbackMessage.value = null
    }

    /**
     * Refreshes the Home Dashboard cleanly in <0.1s: runs background temp cache cleanup,
     * bumps the dashboard refresh tick (updating greeting & workspace lists), and settles immediately.
     */
    fun refreshHomeDashboard(onCleanupTempFiles: () -> Unit = {}) {
        if (_isHomeRefreshing.value) return
        _isHomeRefreshing.value = true
        viewModelScope.launch {
            launch(Dispatchers.IO) { runCatching { onCleanupTempFiles() } }
            OfflineActivityQueueRepository.triggerFlushAsync(reason = "home_refresh")
            delay(35L)
            _dashboardRefreshTick.value = _dashboardRefreshTick.value + 1
            _isHomeRefreshing.value = false
            showFeedback(isPositive = true, message = "Dashboard refreshed (<0.1s)")
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { localPrefsRepo.setThemeMode(mode) }
    }

    fun setColorTheme(colorThemeId: String) {
        viewModelScope.launch { localPrefsRepo.setColorTheme(colorThemeId) }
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

    fun openVisitorGuide() {
        _showVisitorGuide.value = true
    }

    fun dismissVisitorGuide(markCompleted: Boolean = true) {
        _showVisitorGuide.value = false
        if (markCompleted) {
            viewModelScope.launch { localPrefsRepo.setFirstVisitGuideCompleted(true) }
        }
    }

    fun setPendingReferralCode(code: String) {
        viewModelScope.launch { localPrefsRepo.setPendingReferralCode(code) }
    }

    fun clearUsageHistory() {
        viewModelScope.launch { localPrefsRepo.clearUsageHistory() }
    }

    fun saveCustomWorkflow(workflow: com.example.data.model.CustomWorkflow) {
        viewModelScope.launch { localPrefsRepo.saveCustomWorkflow(workflow) }
        OfflineActivityQueueRepository.enqueueEvent(
            actionType = "WORKFLOW_SAVED",
            details = "Saved custom workflow: ${workflow.name} (${workflow.steps.size} steps)",
        )
        showFeedback(isPositive = true, message = "Saved workflow \"${workflow.name}\"")
    }

    fun togglePinWorkflow(workflowId: String) {
        viewModelScope.launch { localPrefsRepo.togglePinWorkflow(workflowId) }
        showFeedback(isPositive = true, message = "Updated Home pinned workflows")
    }

    fun deleteCustomWorkflow(workflowId: String) {
        viewModelScope.launch { localPrefsRepo.deleteCustomWorkflow(workflowId) }
        showFeedback(isPositive = false, message = "Removed custom workflow")
    }

    fun applyCloudPreferences(
        themeMode: String,
        colorTheme: String = "TEAL_PROFESSIONAL",
        language: String,
        hapticFeedback: Boolean,
        notificationsEnabled: Boolean,
        defaultPdfQuality: String,
        defaultImageFormat: String,
    ) {
        viewModelScope.launch {
            localPrefsRepo.applyCloudPreferences(
                themeMode = themeMode,
                colorTheme = colorTheme,
                language = language,
                hapticFeedback = hapticFeedback,
                notificationsEnabled = notificationsEnabled,
                defaultPdfQuality = defaultPdfQuality,
                defaultImageFormat = defaultImageFormat,
            )
        }
    }
}
