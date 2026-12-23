package com.example

import com.example.data.model.MainTab
import com.example.ui.navigation.DeepLinkDestination
import com.example.ui.navigation.DeepLinkRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepLinkRouterTest {

    @Test
    fun parsesCoreRoutesAccurately() {
        assertEquals(
            DeepLinkDestination.Home,
            DeepLinkRouter.parse("fasynq://home"),
        )
        assertEquals(
            DeepLinkDestination.WorkspaceTab(MainTab.SUBSCRIPTION),
            DeepLinkRouter.parse("fasynq://pdf"),
        )
        assertEquals(
            DeepLinkDestination.Tool(toolId = "compress_pdf", parentTab = MainTab.HOME),
            DeepLinkRouter.parse("fasynq://pdf/compress"),
        )
        assertEquals(
            DeepLinkDestination.WorkspaceTab(MainTab.SUBSCRIPTION),
            DeepLinkRouter.parse("fasynq://image"),
        )
        assertEquals(
            DeepLinkDestination.Tool(toolId = "pg_remover", parentTab = MainTab.HOME),
            DeepLinkRouter.parse("fasynq://image/bg-remover"),
        )
        assertEquals(
            DeepLinkDestination.WorkspaceTab(MainTab.ACCOUNT),
            DeepLinkRouter.parse("fasynq://account"),
        )
    }

    @Test
    fun handlesCaseInsensitivityTrailingSlashesAndSafeQueryStrings() {
        assertEquals(
            DeepLinkDestination.Tool(toolId = "compress_pdf", parentTab = MainTab.HOME),
            DeepLinkRouter.parse("FASYNQ://PDF/COMPRESS/?source=notification#top"),
        )
        assertEquals(
            DeepLinkDestination.Tool(toolId = "pg_remover", parentTab = MainTab.HOME),
            DeepLinkRouter.parse("  Fasynq://Image/BG-Remover/  "),
        )
        assertEquals(
            DeepLinkDestination.WorkspaceTab(MainTab.ACCOUNT),
            DeepLinkRouter.parse("FASYNQ://ACCOUNT?tab=settings"),
        )
        assertTrue(DeepLinkRouter.isFasynqScheme("FASYNQ"))
        assertFalse(DeepLinkRouter.isFasynqScheme("https"))
    }

    @Test
    fun fallsBackSafelyToHomeOnNullMalformedOrUnknownLinks() {
        val unsafeOrUnknown = listOf(
            null,
            "",
            "   ",
            "fasynq:",
            "fasynq://",
            "fasynq:///",
            "fasynq://unknown",
            "fasynq://pdf/does-not-exist",
            "fasynq://image/../../../etc/passwd",
            "fasynq://user:pass@pdf/compress",
            "fasynq://pdf/compress/extra/path",
            "fasynq://home\nmalicious",
            "https://minesaf.in/pdf/compress",
            "javascript:alert(1)",
            "fasynq://" + "a".repeat(600),
        )
        unsafeOrUnknown.forEach { raw ->
            assertEquals("Expected Home fallback for: $raw", DeepLinkDestination.Home, DeepLinkRouter.parse(raw))
        }
    }
}
