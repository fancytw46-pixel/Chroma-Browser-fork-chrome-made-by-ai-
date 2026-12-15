package com.example

import com.example.data.local.SearchEngine
import com.example.ui.components.buildFaviconUrl
import com.example.ui.components.extractCleanHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun extractCleanHost_stripsWwwAndScheme() {
        assertEquals("en.m.wikipedia.org", extractCleanHost("https://en.m.wikipedia.org/wiki/Android"))
        assertEquals("google.com", extractCleanHost("https://www.google.com/search?q=test"))
        assertEquals("", extractCleanHost(""))
    }

    @Test
    fun buildFaviconUrl_handlesWebAndInternalUrls() {
        val favicon = buildFaviconUrl("https://github.com")
        assertTrue(favicon != null && favicon.contains("github.com"))
        assertNull(buildFaviconUrl("chrome://dino"))
        assertNull(buildFaviconUrl(""))
    }

    @Test
    fun searchEngineTemplates_containPlaceholder() {
        SearchEngine.entries.forEach { engine ->
            val formatted = engine.searchUrlTemplate.format("kotlin")
            assertEquals(true, formatted.contains("kotlin"))
        }
    }
}
