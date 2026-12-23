package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLocalPreferences
import com.example.data.model.SaveLocationOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException

private val Context.everyToolDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "everytool_local_prefs",
)

/**
 * Jetpack Preferences DataStore repository persisting user preferences across app restarts,
 * including Theme Mode (Dark/Light/System) and Default File-Saving Location.
 */
class LocalPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode_v35_editorial")
        val COLOR_THEME = stringPreferencesKey("color_theme_v35_editorial")
        val DEFAULT_SAVE_LOCATION = stringPreferencesKey("default_save_location")
        val LANGUAGE = stringPreferencesKey("language")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_PDF_QUALITY = stringPreferencesKey("default_pdf_quality")
        val DEFAULT_IMAGE_FORMAT = stringPreferencesKey("default_image_format")
        val FAVORITE_TOOLS = stringSetPreferencesKey("favorite_tools")
        val CUSTOM_HOME_TOOLS = stringPreferencesKey("custom_home_tools_csv")
        val RECENT_TOOLS = stringPreferencesKey("recent_tools_csv")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_sep")
        val TOOL_USAGE_JSON = stringPreferencesKey("tool_usage_counts_json")
        val PG_ONBOARDING_DONE = booleanPreferencesKey("pg_onboarding_done")
        val FIRST_VISIT_GUIDE_DONE = booleanPreferencesKey("first_visit_guide_done_v1")
        val PENDING_REFERRAL_CODE = stringPreferencesKey("pending_referral_code_v5")
        val CUSTOM_WORKFLOWS_JSON = stringPreferencesKey("custom_workflows_json_v1")
    }

    private val safeDataFlow: Flow<Preferences> = context.everyToolDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val themeModeFlow: Flow<String> = safeDataFlow.map { prefs ->
        normalizeThemeMode(prefs[Keys.THEME_MODE])
    }

    val defaultSaveLocationFlow: Flow<SaveLocationOption> = safeDataFlow.map { prefs ->
        SaveLocationOption.fromId(prefs[Keys.DEFAULT_SAVE_LOCATION])
    }

    val firstVisitGuideCompletedFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[Keys.FIRST_VISIT_GUIDE_DONE] ?: false
    }

    val preferencesFlow: Flow<AppLocalPreferences> = safeDataFlow.map { prefs ->
        val recentTools = prefs[Keys.RECENT_TOOLS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val customHomeTools = prefs[Keys.CUSTOM_HOME_TOOLS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.data.model.DefaultCustomHomeToolIds
        val recentSearches = prefs[Keys.RECENT_SEARCHES]
            ?.split("||")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val usageCounts = parseUsageMap(prefs[Keys.TOOL_USAGE_JSON])

        AppLocalPreferences(
            themeMode = normalizeThemeMode(prefs[Keys.THEME_MODE]),
            colorTheme = com.example.data.model.AppColorTheme.fromId(prefs[Keys.COLOR_THEME]).id,
            defaultSaveLocation = SaveLocationOption.fromId(prefs[Keys.DEFAULT_SAVE_LOCATION]).id,
            language = prefs[Keys.LANGUAGE] ?: "EN",
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            defaultPdfQuality = prefs[Keys.DEFAULT_PDF_QUALITY] ?: "RECOMMENDED",
            defaultImageFormat = prefs[Keys.DEFAULT_IMAGE_FORMAT] ?: "PNG",
            favoriteToolIds = prefs[Keys.FAVORITE_TOOLS]
                ?: setOf("pg_remover", "jpg_to_pdf", "compress_pdf", "merge_pdf"),
            customHomeToolIds = customHomeTools,
            recentToolIds = recentTools,
            recentSearches = recentSearches,
            toolUsageCounts = usageCounts,
            pgOnboardingCompleted = prefs[Keys.PG_ONBOARDING_DONE] ?: false,
            firstVisitGuideCompleted = prefs[Keys.FIRST_VISIT_GUIDE_DONE] ?: false,
            pendingReferralCode = prefs[Keys.PENDING_REFERRAL_CODE].orEmpty(),
            customWorkflows = com.example.data.model.WorkflowCatalogDefaults.decodeWorkflows(prefs[Keys.CUSTOM_WORKFLOWS_JSON]),
        )
    }

    suspend fun getThemeMode(): String {
        return themeModeFlow.first()
    }

    suspend fun getDefaultSaveLocation(): SaveLocationOption {
        return defaultSaveLocationFlow.first()
    }

    suspend fun setThemeMode(mode: String) {
        val normalized = normalizeThemeMode(mode)
        context.everyToolDataStore.edit { it[Keys.THEME_MODE] = normalized }
    }

    suspend fun setColorTheme(colorThemeId: String) {
        val valid = com.example.data.model.AppColorTheme.fromId(colorThemeId)
        context.everyToolDataStore.edit { it[Keys.COLOR_THEME] = valid.id }
    }

    suspend fun setDefaultSaveLocation(locationId: String) {
        val valid = SaveLocationOption.fromId(locationId)
        context.everyToolDataStore.edit { it[Keys.DEFAULT_SAVE_LOCATION] = valid.id }
    }

    suspend fun setLanguage(lang: String) {
        context.everyToolDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.everyToolDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.everyToolDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.everyToolDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDefaultPdfQuality(quality: String) {
        context.everyToolDataStore.edit { it[Keys.DEFAULT_PDF_QUALITY] = quality }
    }

    suspend fun setDefaultImageFormat(format: String) {
        context.everyToolDataStore.edit { it[Keys.DEFAULT_IMAGE_FORMAT] = format }
    }

    suspend fun toggleFavorite(toolId: String) {
        context.everyToolDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_TOOLS]
                ?: setOf("pg_remover", "jpg_to_pdf", "compress_pdf", "merge_pdf")
            prefs[Keys.FAVORITE_TOOLS] = if (toolId in current) {
                current - toolId
            } else {
                current + toolId
            }
        }
    }

    suspend fun toggleCustomHomeTool(toolId: String) {
        context.everyToolDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_HOME_TOOLS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() }
                ?: com.example.data.model.DefaultCustomHomeToolIds
            val updated = if (toolId in current) {
                (current - toolId).ifEmpty { listOf(toolId) }
            } else {
                current + toolId
            }
            prefs[Keys.CUSTOM_HOME_TOOLS] = updated.joinToString(",")
        }
    }

    suspend fun resetCustomHomeTools() {
        context.everyToolDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_HOME_TOOLS] = com.example.data.model.DefaultCustomHomeToolIds.joinToString(",")
        }
    }

    suspend fun recordToolOpened(toolId: String) {
        context.everyToolDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_TOOLS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val updated = (listOf(toolId) + current.filterNot { it == toolId }).take(16)
            prefs[Keys.RECENT_TOOLS] = updated.joinToString(",")

            val counts = parseUsageMap(prefs[Keys.TOOL_USAGE_JSON]).toMutableMap()
            counts[toolId] = (counts[toolId] ?: 0) + 1
            prefs[Keys.TOOL_USAGE_JSON] = encodeUsageMap(counts)
        }
    }

    suspend fun recordSearchQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        context.everyToolDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                ?.split("||")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val updated = (listOf(cleaned) + current.filterNot { it.equals(cleaned, ignoreCase = true) }).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("||")
        }
    }

    suspend fun clearSearchHistory() {
        context.everyToolDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    suspend fun clearUsageHistory() {
        context.everyToolDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_TOOLS)
            prefs.remove(Keys.TOOL_USAGE_JSON)
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    suspend fun setPgOnboardingCompleted(done: Boolean) {
        context.everyToolDataStore.edit { it[Keys.PG_ONBOARDING_DONE] = done }
    }

    suspend fun setFirstVisitGuideCompleted(done: Boolean) {
        context.everyToolDataStore.edit { it[Keys.FIRST_VISIT_GUIDE_DONE] = done }
    }

    suspend fun setPendingReferralCode(code: String) {
        val clean = code.trim().uppercase()
        context.everyToolDataStore.edit { prefs ->
            if (clean.isEmpty()) {
                prefs.remove(Keys.PENDING_REFERRAL_CODE)
            } else {
                prefs[Keys.PENDING_REFERRAL_CODE] = clean
            }
        }
    }

    suspend fun saveCustomWorkflow(workflow: com.example.data.model.CustomWorkflow) {
        context.everyToolDataStore.edit { prefs ->
            val current = com.example.data.model.WorkflowCatalogDefaults.decodeWorkflows(prefs[Keys.CUSTOM_WORKFLOWS_JSON])
            val updated = listOf(workflow) + current.filterNot { it.id == workflow.id }
            prefs[Keys.CUSTOM_WORKFLOWS_JSON] = com.example.data.model.WorkflowCatalogDefaults.encodeWorkflows(updated)
        }
    }

    suspend fun togglePinWorkflow(workflowId: String) {
        context.everyToolDataStore.edit { prefs ->
            val current = com.example.data.model.WorkflowCatalogDefaults.decodeWorkflows(prefs[Keys.CUSTOM_WORKFLOWS_JSON])
            val updated = current.map { wf ->
                if (wf.id == workflowId) wf.copy(isPinnedToHome = !wf.isPinnedToHome) else wf
            }
            prefs[Keys.CUSTOM_WORKFLOWS_JSON] = com.example.data.model.WorkflowCatalogDefaults.encodeWorkflows(updated)
        }
    }

    suspend fun deleteCustomWorkflow(workflowId: String) {
        context.everyToolDataStore.edit { prefs ->
            val current = com.example.data.model.WorkflowCatalogDefaults.decodeWorkflows(prefs[Keys.CUSTOM_WORKFLOWS_JSON])
            val updated = current.filterNot { it.id == workflowId && !it.isBuiltIn }
            prefs[Keys.CUSTOM_WORKFLOWS_JSON] = com.example.data.model.WorkflowCatalogDefaults.encodeWorkflows(updated)
        }
    }

    suspend fun applyCloudPreferences(
        themeMode: String,
        colorTheme: String = "FASYNQ_NIGHT",
        language: String,
        hapticFeedback: Boolean,
        notificationsEnabled: Boolean,
        defaultPdfQuality: String,
        defaultImageFormat: String,
    ) {
        context.everyToolDataStore.edit { prefs ->
            if (prefs[Keys.THEME_MODE] == null) {
                prefs[Keys.THEME_MODE] = normalizeThemeMode(themeMode)
            }
            if (prefs[Keys.COLOR_THEME] == null) {
                prefs[Keys.COLOR_THEME] = com.example.data.model.AppColorTheme.fromId(colorTheme).id
            }
            prefs[Keys.LANGUAGE] = language
            prefs[Keys.HAPTIC_FEEDBACK] = hapticFeedback
            prefs[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
            prefs[Keys.DEFAULT_PDF_QUALITY] = defaultPdfQuality
            prefs[Keys.DEFAULT_IMAGE_FORMAT] = defaultImageFormat
        }
    }

    private fun normalizeThemeMode(raw: String?): String {
        return when (raw?.uppercase()) {
            "DARK" -> "DARK"
            "LIGHT" -> "LIGHT"
            "AMOLED" -> "AMOLED"
            "SYSTEM" -> "SYSTEM"
            else -> "LIGHT"
        }
    }

    private fun parseUsageMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optInt(key, 0)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeUsageMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }
}
