package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.browser.BrowserViewModel
import com.example.data.local.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Chroma`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Chroma", appName)
    }

    @Test
    fun `url resolution handles domains and search queries`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BrowserViewModel(app)
        assertEquals(
            "https://example.com",
            vm.resolveInputToUrl("example.com", SearchEngine.GOOGLE)
        )
        assertEquals(
            "https://www.google.com/search?q=android+compose",
            vm.resolveInputToUrl("android compose", SearchEngine.GOOGLE)
        )
        assertEquals(
            "https://duckduckgo.com/?q=privacy",
            vm.resolveInputToUrl("privacy", SearchEngine.DUCKDUCKGO)
        )
    }

    @Test
    fun `tab management creates incognito and tracks closed tabs`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BrowserViewModel(app)
        val initialId = vm.activeTabId.value
        vm.openNewTab(url = "https://example.org", isIncognito = false)
        assertEquals(2, vm.tabs.value.size)
        val secondId = vm.activeTabId.value
        assertFalse(vm.activeTab.value.isIncognito)

        vm.closeTab(secondId)
        assertEquals(1, vm.tabs.value.size)
        assertEquals(initialId, vm.activeTabId.value)
        assertTrue(vm.closedTabs.value.any { it.url == "https://example.org" })

        vm.openNewTab(isIncognito = true)
        assertTrue(vm.activeTab.value.isIncognito)
    }
}
