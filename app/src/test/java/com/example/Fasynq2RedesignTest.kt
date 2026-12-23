package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLocalPreferences
import com.example.data.registry.ToolCatalog
import com.example.ui.screens.AccountPrefsTabPanel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EveryToolTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class Fasynq2RedesignTest {

    private val composeRule = createComposeRule()

    private val registerComponentActivityRule = object : ExternalResource() {
        override fun before() {
            val appContext = ApplicationProvider.getApplicationContext<Context>()
            val componentName = ComponentName(appContext, ComponentActivity::class.java)
            Shadows.shadowOf(appContext.packageManager).addOrUpdateActivity(
                ActivityInfo().apply {
                    packageName = componentName.packageName
                    name = componentName.className
                    exported = true
                },
            )
        }
    }

    @get:Rule
    val ruleChain: TestRule = RuleChain.outerRule(registerComponentActivityRule).around(composeRule)

    @Test
    fun naturalLanguageSearchFindsIntendedTools() {
        val reduceResults = ToolCatalog.search("reduce file size")
        assertTrue(
            "Expected compress_pdf or image_compressor for 'reduce file size'",
            reduceResults.any { it.id == "compress_pdf" || it.id == "image_compressor" },
        )

        val combineResults = ToolCatalog.search("combine documents")
        assertTrue(
            "Expected merge_pdf for 'combine documents'",
            combineResults.any { it.id == "merge_pdf" },
        )

        val passportResults = ToolCatalog.search("make passport photo")
        assertTrue(
            "Expected passport_sheet_maker for 'make passport photo'",
            passportResults.any { it.id == "passport_sheet_maker" },
        )
    }

    @Test
    fun amoledPaletteUsesTrueBlackSurfaceAndAccountSelectorUpdatesTheme() {
        assertEquals(Color(0xFF000000), SplashAuthColors.Amoled.surface)
        assertEquals(Color(0xFF14B8A6), SplashAuthColors.Amoled.primary)
        assertEquals(Color(0xFF3B82F6), SplashAuthColors.Amoled.secondary)

        var selectedMode = "DARK"
        composeRule.setContent {
            EveryToolTheme(
                themeMode = AppThemeMode.AMOLED,
                colorTheme = AppColorTheme.FASYNQ_NIGHT,
            ) {
                AccountPrefsTabPanel(
                    palette = SplashAuthColors.current,
                    isHindi = false,
                    prefs = AppLocalPreferences(themeMode = selectedMode),
                    activeColorTheme = AppColorTheme.FASYNQ_NIGHT,
                    onUpdateTheme = { selectedMode = it },
                    onUpdateColorTheme = {},
                    onUpdateLanguage = {},
                    onUpdateDefaultSaveLocation = {},
                    onUpdateDefaultPdfQuality = {},
                    onUpdateDefaultImageFormat = {},
                    onUpdateSound = {},
                    onUpdateHaptic = {},
                    onUpdateNotifications = {},
                    onPlayClick = {},
                    onShowBanner = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setting_theme_light").assertIsDisplayed()
        composeRule.onNodeWithTag("setting_theme_dark").assertIsDisplayed()
        composeRule.onNodeWithTag("setting_theme_amoled").assertIsDisplayed()
        composeRule.onNodeWithTag("setting_theme_system").assertIsDisplayed()

        composeRule.onNodeWithTag("setting_theme_amoled").performClick()
        assertEquals("AMOLED", selectedMode)
    }

    @Test
    fun homeSearchPanelDisplaysTopMatchesAndEmptyGuidance() {
        composeRule.setContent {
            var searchQuery by remember { mutableStateOf("") }
            val searchResults = remember(searchQuery) {
                if (searchQuery.isBlank()) emptyList() else ToolCatalog.search(searchQuery)
            }
            EveryToolTheme(themeMode = AppThemeMode.DARK) {
                HomeScreen(
                    displayName = "Alex",
                    isSignedIn = true,
                    prefs = AppLocalPreferences(
                        recentToolIds = listOf("merge_pdf"),
                        toolUsageCounts = mapOf("merge_pdf" to 4),
                    ),
                    searchQuery = searchQuery,
                    searchResults = searchResults,
                    isRefreshing = false,
                    refreshTick = 0,
                    onRefresh = {},
                    onSearchQueryChange = { searchQuery = it },
                    onCommitSearch = {},
                    onClearSearchHistory = {},
                    onClearRecentHistory = {},
                    onOpenPdfWorkspace = {},
                    onOpenImageWorkspace = {},
                    onOpenAccountTab = {},
                    onOpenSubscriptionTab = {},
                    onOpenTool = {},
                    onQuickAction = {},
                    onToggleFavorite = {},
                    onToggleCustomHomeTool = {},
                    onResetCustomHomeTools = {},
                    onOpenPrivacyCenter = {},
                    onOpenWhatsNew = {},
                    onUpdateColorTheme = {},
                    onUpdateThemeMode = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_theme_toggle_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("home_smart_activity_card").performScrollTo().assertIsDisplayed()

        val topMatchId = ToolCatalog.search("reduce file size").first().id
        composeRule.onNodeWithTag("universal_search_input").performScrollTo().performTextInput("reduce file size")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_interactive_search_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_result_$topMatchId").performScrollTo().assertIsDisplayed()

        // Clear and test unmatched query -> shows smart empty state
        composeRule.onNodeWithTag("clear_search_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("universal_search_input").performScrollTo().performTextInput("zzzznonexistent999")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_search_empty_state").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun toolsScreenDisplaysRecentlyUsedStripAndRealUsageBadge() {
        composeRule.setContent {
            EveryToolTheme(themeMode = AppThemeMode.AMOLED) {
                ToolsScreen(
                    prefs = AppLocalPreferences(
                        recentToolIds = listOf("merge_pdf"),
                        toolUsageCounts = mapOf("merge_pdf" to 5),
                    ),
                    onOpenTool = {},
                    onToggleFavorite = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tools_recent_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_recent_chip_merge_pdf").assertIsDisplayed()
        composeRule.onAllNodesWithText("5x").onFirst().assertIsDisplayed()
    }

    @Test
    fun homeAllToolsHubButtonAndFooterCtaTriggerToolsHub() {
        var openToolsHubCount = 0
        composeRule.setContent {
            EveryToolTheme(themeMode = AppThemeMode.LIGHT) {
                HomeScreen(
                    displayName = "Alex",
                    isSignedIn = true,
                    prefs = AppLocalPreferences(),
                    searchQuery = "",
                    searchResults = emptyList(),
                    isRefreshing = false,
                    refreshTick = 0,
                    onRefresh = {},
                    onSearchQueryChange = {},
                    onCommitSearch = {},
                    onClearSearchHistory = {},
                    onClearRecentHistory = {},
                    onOpenPdfWorkspace = {},
                    onOpenImageWorkspace = {},
                    onOpenToolsHub = { openToolsHubCount += 1 },
                    onOpenAccountTab = {},
                    onOpenSubscriptionTab = {},
                    onOpenTool = {},
                    onQuickAction = {},
                    onToggleFavorite = {},
                    onToggleCustomHomeTool = {},
                    onResetCustomHomeTools = {},
                    onOpenPrivacyCenter = {},
                    onOpenWhatsNew = {},
                    onUpdateColorTheme = {},
                    onUpdateThemeMode = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_refresh_btn").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToKey("home_complete_index_header")
        composeRule.onNodeWithTag("home_view_all_tools_btn").performClick()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToKey("home_browse_all_tools_footer")
        composeRule.onNodeWithTag("home_browse_all_tools_footer_btn").performClick()
        assertEquals(2, openToolsHubCount)
    }
}
