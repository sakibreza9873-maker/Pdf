package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLocalPreferences
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.EveryToolTheme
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
class ToolsScreenVisualModeTest {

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
    fun toolsScreenSwitchesCleanlyBetweenReferenceGridAndListModes() {
        composeRule.setContent {
            EveryToolTheme {
                ToolsScreen(
                    prefs = AppLocalPreferences(),
                    onOpenTool = {},
                    onToggleFavorite = {},
                )
            }
        }

        composeRule.onNodeWithTag("tools_hub_view_mode_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_screen_grid")
            .performScrollToNode(hasTestTag("tool_hub_card_merge_pdf"))
        composeRule.onNodeWithTag("tool_hub_card_merge_pdf").assertIsDisplayed()
        composeRule.onNodeWithTag("tool_hub_preview_merge_pdf").assertIsDisplayed()

        // Toggle to List view -> renders ToolListRowCard with reference thumbnail
        composeRule.onNodeWithTag("tools_screen_grid").performScrollToIndex(0)
        composeRule.onNodeWithTag("tools_hub_view_mode_toggle").performClick()
        composeRule.onNodeWithTag("tools_screen_grid")
            .performScrollToNode(hasTestTag("tool_row_merge_pdf"))
        composeRule.onNodeWithTag("tool_row_merge_pdf").assertIsDisplayed()

        // Toggle back to Grid view -> renders redesigned reference preview Grid card
        composeRule.onNodeWithTag("tools_screen_grid").performScrollToIndex(0)
        composeRule.onNodeWithTag("tools_hub_view_mode_toggle").performClick()
        composeRule.onNodeWithTag("tools_screen_grid")
            .performScrollToNode(hasTestTag("tool_hub_card_merge_pdf"))
        composeRule.onNodeWithTag("tool_hub_card_merge_pdf").assertIsDisplayed()

        // Open Full-Screen Adobe/iLovePDF Blueprint Preview dialog & close cleanly
        composeRule.onNodeWithTag("tool_hub_preview_merge_pdf").performClick()
        composeRule.onNodeWithTag("tool_full_screen_preview_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_from_full_preview_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("close_tool_full_preview_btn").performClick()
        composeRule.onNodeWithTag("tool_full_screen_preview_modal").assertDoesNotExist()
    }

    @Test
    fun toolsScreenRendersCrispVectorStagesInDarkTheme() {
        composeRule.setContent {
            EveryToolTheme(themeMode = com.example.ui.theme.AppThemeMode.DARK) {
                ToolsScreen(
                    prefs = AppLocalPreferences(),
                    onOpenTool = {},
                    onToggleFavorite = {},
                )
            }
        }

        composeRule.onNodeWithTag("tools_hub_view_mode_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_screen_grid")
            .performScrollToNode(hasTestTag("tool_hub_card_merge_pdf"))
        composeRule.onNodeWithTag("tool_hub_card_merge_pdf").assertIsDisplayed()
    }

    @Test
    fun everyCatalogToolResolvesUnifiedFlatVectorSpecAndHidesHardcodedCounts() {
        val allTools = com.example.data.registry.ToolCatalog.allTools
        org.junit.Assert.assertTrue(allTools.isNotEmpty())
        allTools.forEach { tool ->
            val spec = com.example.ui.components.ToolVisualCatalog.specForTool(tool)
            org.junit.Assert.assertTrue(
                "Missing transformBadge for ${tool.id}",
                spec.beforeLabel.isNotBlank() && spec.afterLabel.isNotBlank(),
            )
            org.junit.Assert.assertTrue(
                "Missing quickHintEn for ${tool.id}",
                spec.quickHintEn.isNotBlank(),
            )
        }

        composeRule.setContent {
            EveryToolTheme {
                ToolsScreen(
                    prefs = AppLocalPreferences(),
                    onOpenTool = {},
                    onToggleFavorite = {},
                )
            }
        }
        composeRule.onNodeWithTag("tools_filter_chip_all").assertIsDisplayed()
        composeRule.onNodeWithTag("tools_hub_category_filters")
            .performScrollToNode(hasTestTag("tools_filter_chip_featured_suite"))
        composeRule.onNodeWithTag("tools_filter_chip_featured_suite").assertIsDisplayed()
        composeRule.onNodeWithText("32 Pro Suite").assertDoesNotExist()
    }
}
