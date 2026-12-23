package com.example

import com.example.data.model.AppLocalPreferences
import com.example.data.registry.ToolCatalog
import com.example.engine.PgBackgroundMode
import com.example.viewmodel.PgEditorUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PgBackdropAndVisitorGuideTest {

    @Test
    fun `pg background modes include blur original and curated studio templates`() {
        val modes = PgBackgroundMode.entries.toSet()
        assertTrue(PgBackgroundMode.BLUR_ORIGINAL in modes)
        assertTrue(PgBackgroundMode.TEMPLATE_PASSPORT_WHITE in modes)
        assertTrue(PgBackgroundMode.TEMPLATE_VISA_BLUE in modes)
        assertTrue(PgBackgroundMode.TEMPLATE_ECOM_PODIUM in modes)
        assertTrue(PgBackgroundMode.TEMPLATE_LINKEDIN_EXEC in modes)
        assertTrue(PgBackgroundMode.TEMPLATE_EDITORIAL_CREAM in modes)
        assertTrue(PgBackgroundMode.TEMPLATE_BOTANICAL_MINT in modes)
        assertTrue(PgBackgroundMode.TEMPLATE_NEON_RIM in modes)
        assertTrue(modes.size >= 17)
    }

    @Test
    fun `pg editor ui state has expected blur and shadow defaults`() {
        val state = PgEditorUiState()
        assertEquals(PgBackgroundMode.TRANSPARENT, state.bgMode)
        assertEquals(16f, state.bgBlurRadius, 0.01f)
        assertFalse(state.subjectShadowEnabled)
    }

    @Test
    fun `first visit visitor guide defaults to incomplete and pg remover tool exists`() {
        val prefs = AppLocalPreferences()
        assertFalse(prefs.firstVisitGuideCompleted)
        val pgRemover = ToolCatalog.getById("pg_remover")
        assertNotNull(pgRemover)
    }
}
