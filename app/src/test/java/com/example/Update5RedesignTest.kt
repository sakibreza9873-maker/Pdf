package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.billing.BillingConfig
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLocalPreferences
import com.example.data.registry.ToolCatalog
import com.example.data.store.StoreSectionTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.EveryToolTheme
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioLightBg
import com.example.ui.theme.StudioLightGlow
import com.example.ui.theme.StudioTealAccentLight
import com.example.ui.theme.StudioTealLight
import com.example.ui.theme.StudioTextPrimaryLight
import com.example.viewmodel.StoreViewModel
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
class Update5RedesignTest {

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
    fun update5BentoEditorialGlassTokensMatchLightDarkAndAmoledSpecs() {
        // Default first-launch Mint-Teal Bento Editorial Glass tokens (zero pink)
        assertEquals(Color(0xFFF6FAF8), StudioLightBg)
        assertEquals(Color(0xFFE4FAF4), StudioLightGlow)
        assertEquals(Color(0xFF005F55), StudioTealLight)
        assertEquals(Color(0xFF0B7A6E), StudioTealAccentLight)
        assertEquals(Color(0xFF181C1B), StudioTextPrimaryLight)
        assertEquals(Color(0xFFF6FAF8), SplashAuthColors.Light.surface)
        assertEquals(Color(0xFF005F55), SplashAuthColors.Light.primary)
        assertEquals(Color(0xFF0B7A6E), SplashAuthColors.Light.secondary)

        // Dark & AMOLED mode alignment
        assertEquals(Color(0xFF0B0F17), DeepCharcoal)
        assertEquals(Color(0xFF14B8A6), LuminousCyan)
        assertEquals(Color(0xFF3B82F6), StudioBlue)
        assertEquals(Color(0xFF0B0F17), SplashAuthColors.Dark.surface)
        assertEquals(Color(0xFF000000), SplashAuthColors.Amoled.surface)
    }

    @Test
    fun authScreenShowsUpdate50BadgeAndPersistsPreLoginReferralCode() {
        var savedReferral = ""
        composeRule.setContent {
            EveryToolTheme(
                themeMode = AppThemeMode.LIGHT,
                colorTheme = AppColorTheme.FASYNQ_NIGHT,
            ) {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueOffline = {},
                    pendingReferralCode = savedReferral,
                    onSavePendingReferralCode = { savedReferral = it },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("everytool_brand_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_update_50_badge").assertIsDisplayed()
        composeRule.onNodeWithText("UPDATE 5.0").assertIsDisplayed()

        composeRule.onNodeWithTag("auth_referral_input")
            .performScrollTo()
            .performTextInput("fsqvip5")
        composeRule.onNodeWithTag("auth_referral_apply_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("FSQVIP5", savedReferral)
        composeRule.onNodeWithTag("auth_referral_status").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun toolsScreenUsesDynamicCatalogWithoutHardcodedCountsAndExposesPairedPreviewButtons() {
        assertTrue(ToolCatalog.allTools.isNotEmpty())
        composeRule.setContent {
            EveryToolTheme(
                themeMode = AppThemeMode.LIGHT,
                colorTheme = AppColorTheme.FASYNQ_NIGHT,
            ) {
                ToolsScreen(
                    prefs = AppLocalPreferences(),
                    onOpenTool = {},
                    onToggleFavorite = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tools_hub_count_badge").assertIsDisplayed()
        composeRule.onNodeWithText("170+").assertDoesNotExist()
        composeRule.onNodeWithText("32 Pro Suite").assertDoesNotExist()

        composeRule.onNodeWithTag("tools_screen_grid")
            .performScrollToNode(hasTestTag("tool_hub_card_merge_pdf"))
        composeRule.onNodeWithTag("tool_hub_quick_preview_merge_pdf").assertIsDisplayed()
        composeRule.onNodeWithTag("tool_hub_preview_merge_pdf").assertIsDisplayed()
    }

    @Test
    fun storeScreenElasticSubtabsSwitchShoppingEbooksAndCourses() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val storeViewModel = StoreViewModel(app)

        composeRule.setContent {
            EveryToolTheme(
                themeMode = AppThemeMode.LIGHT,
                colorTheme = AppColorTheme.FASYNQ_NIGHT,
            ) {
                StoreScreen(
                    storeViewModel = storeViewModel,
                    billingConfig = BillingConfig(),
                    userProfile = null,
                    isHindi = false,
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("store_main_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("store_subtab_ebooks").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(StoreSectionTab.EBOOKS, storeViewModel.uiState.value.selectedTab)

        composeRule.onNodeWithTag("store_subtab_courses").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(StoreSectionTab.COURSES, storeViewModel.uiState.value.selectedTab)
    }
}
