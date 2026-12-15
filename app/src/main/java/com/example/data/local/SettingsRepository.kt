package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "browser_settings")

enum class SearchEngine(
    val displayName: String,
    val searchUrlTemplate: String,
    val homeUrl: String,
    val domainLabel: String
) {
    GOOGLE("Google", "https://www.google.com/search?q=%s", "https://www.google.com", "google.com"),
    BING("Bing", "https://www.bing.com/search?q=%s", "https://www.bing.com", "bing.com"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com", "duckduckgo.com"),
    YAHOO("Yahoo", "https://search.yahoo.com/search?p=%s", "https://search.yahoo.com", "yahoo.com"),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=%s", "https://www.ecosia.org", "ecosia.org")
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class BrowserLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    SPANISH("es", "Spanish"),
    FRENCH("fr", "French"),
    GERMAN("de", "German"),
    PORTUGUESE("pt", "Portuguese"),
    ARABIC("ar", "Arabic"),
    HINDI("hi", "Hindi"),
    JAPANESE("ja", "Japanese")
}

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultDesktopSite: Boolean = false,
    val javaScriptEnabled: Boolean = true,
    val blockPopups: Boolean = true,
    val doNotTrack: Boolean = false,
    val safeBrowsing: Boolean = true,
    val httpsFirstMode: Boolean = false,
    val allowThirdPartyCookies: Boolean = true,
    val forceEnableZoom: Boolean = false,
    val showDiscoverFeed: Boolean = true,
    val textZoomPercent: Int = 100,
    val homeButtonEnabled: Boolean = true,
    val useCustomHomepage: Boolean = false,
    val customHomepageUrl: String = "https://www.google.com",
    val preferredLanguageCode: String = "en",
    val dinoHighScore: Int = 0,
    val addressBarAtBottom: Boolean = false,
    val savePasswordsAndAutofill: Boolean = true,
    val savePaymentMethods: Boolean = true,
    val saveAddresses: Boolean = true,
    val confirmCloseAllTabs: Boolean = true,
    val discoverNotificationsEnabled: Boolean = true,
    val downloadNotificationsEnabled: Boolean = true
) {
    val preferredLanguage: BrowserLanguage
        get() = BrowserLanguage.entries.find { it.code == preferredLanguageCode } ?: BrowserLanguage.ENGLISH
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DESKTOP_SITE = booleanPreferencesKey("default_desktop_site")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val DO_NOT_TRACK = booleanPreferencesKey("do_not_track")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val HTTPS_FIRST = booleanPreferencesKey("https_first_mode")
        val THIRD_PARTY_COOKIES = booleanPreferencesKey("allow_third_party_cookies")
        val FORCE_ENABLE_ZOOM = booleanPreferencesKey("force_enable_zoom")
        val SHOW_DISCOVER = booleanPreferencesKey("show_discover_feed")
        val TEXT_ZOOM = intPreferencesKey("text_zoom_percent")
        val HOME_BUTTON = booleanPreferencesKey("home_button_enabled")
        val USE_CUSTOM_HOMEPAGE = booleanPreferencesKey("use_custom_homepage")
        val CUSTOM_HOMEPAGE_URL = stringPreferencesKey("custom_homepage_url")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language_code")
        val DINO_HIGH_SCORE = intPreferencesKey("dino_high_score")
        val ADDRESS_BAR_AT_BOTTOM = booleanPreferencesKey("address_bar_at_bottom")
        val SAVE_PASSWORDS_AUTOFILL = booleanPreferencesKey("save_passwords_autofill")
        val SAVE_PAYMENT_METHODS = booleanPreferencesKey("save_payment_methods")
        val SAVE_ADDRESSES = booleanPreferencesKey("save_addresses")
        val CONFIRM_CLOSE_ALL_TABS = booleanPreferencesKey("confirm_close_all_tabs")
        val DISCOVER_NOTIFICATIONS = booleanPreferencesKey("discover_notifications_enabled")
        val DOWNLOAD_NOTIFICATIONS = booleanPreferencesKey("download_notifications_enabled")
    }

    val settingsFlow: Flow<BrowserSettings> = context.dataStore.data.map { prefs ->
        val engineName = prefs[Keys.SEARCH_ENGINE] ?: SearchEngine.GOOGLE.name
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        BrowserSettings(
            searchEngine = SearchEngine.entries.find { it.name == engineName } ?: SearchEngine.GOOGLE,
            themeMode = ThemeMode.entries.find { it.name == themeName } ?: ThemeMode.SYSTEM,
            defaultDesktopSite = prefs[Keys.DESKTOP_SITE] ?: false,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            blockPopups = prefs[Keys.BLOCK_POPUPS] ?: true,
            doNotTrack = prefs[Keys.DO_NOT_TRACK] ?: false,
            safeBrowsing = prefs[Keys.SAFE_BROWSING] ?: true,
            httpsFirstMode = prefs[Keys.HTTPS_FIRST] ?: false,
            allowThirdPartyCookies = prefs[Keys.THIRD_PARTY_COOKIES] ?: true,
            forceEnableZoom = prefs[Keys.FORCE_ENABLE_ZOOM] ?: false,
            showDiscoverFeed = prefs[Keys.SHOW_DISCOVER] ?: true,
            textZoomPercent = prefs[Keys.TEXT_ZOOM] ?: 100,
            homeButtonEnabled = prefs[Keys.HOME_BUTTON] ?: true,
            useCustomHomepage = prefs[Keys.USE_CUSTOM_HOMEPAGE] ?: false,
            customHomepageUrl = prefs[Keys.CUSTOM_HOMEPAGE_URL] ?: "https://www.google.com",
            preferredLanguageCode = prefs[Keys.PREFERRED_LANGUAGE] ?: "en",
            dinoHighScore = prefs[Keys.DINO_HIGH_SCORE] ?: 0,
            addressBarAtBottom = prefs[Keys.ADDRESS_BAR_AT_BOTTOM] ?: false,
            savePasswordsAndAutofill = prefs[Keys.SAVE_PASSWORDS_AUTOFILL] ?: true,
            savePaymentMethods = prefs[Keys.SAVE_PAYMENT_METHODS] ?: true,
            saveAddresses = prefs[Keys.SAVE_ADDRESSES] ?: true,
            confirmCloseAllTabs = prefs[Keys.CONFIRM_CLOSE_ALL_TABS] ?: true,
            discoverNotificationsEnabled = prefs[Keys.DISCOVER_NOTIFICATIONS] ?: true,
            downloadNotificationsEnabled = prefs[Keys.DOWNLOAD_NOTIFICATIONS] ?: true
        )
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.dataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultDesktopSite(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DESKTOP_SITE] = enabled }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setBlockPopups(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BLOCK_POPUPS] = enabled }
    }

    suspend fun setDoNotTrack(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DO_NOT_TRACK] = enabled }
    }

    suspend fun setSafeBrowsing(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAFE_BROWSING] = enabled }
    }

    suspend fun setHttpsFirstMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HTTPS_FIRST] = enabled }
    }

    suspend fun setAllowThirdPartyCookies(enabled: Boolean) {
        context.dataStore.edit { it[Keys.THIRD_PARTY_COOKIES] = enabled }
    }

    suspend fun setForceEnableZoom(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FORCE_ENABLE_ZOOM] = enabled }
    }

    suspend fun setShowDiscoverFeed(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DISCOVER] = enabled }
    }

    suspend fun setTextZoomPercent(zoom: Int) {
        context.dataStore.edit { it[Keys.TEXT_ZOOM] = zoom.coerceIn(50, 200) }
    }

    suspend fun setHomeButtonEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HOME_BUTTON] = enabled }
    }

    suspend fun setUseCustomHomepage(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_CUSTOM_HOMEPAGE] = enabled }
    }

    suspend fun setCustomHomepageUrl(url: String) {
        context.dataStore.edit { it[Keys.CUSTOM_HOMEPAGE_URL] = url }
    }

    suspend fun setPreferredLanguage(code: String) {
        context.dataStore.edit { it[Keys.PREFERRED_LANGUAGE] = code }
    }

    suspend fun setAddressBarAtBottom(atBottom: Boolean) {
        context.dataStore.edit { it[Keys.ADDRESS_BAR_AT_BOTTOM] = atBottom }
    }

    suspend fun setSavePasswordsAndAutofill(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAVE_PASSWORDS_AUTOFILL] = enabled }
    }

    suspend fun setSavePaymentMethods(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAVE_PAYMENT_METHODS] = enabled }
    }

    suspend fun setSaveAddresses(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAVE_ADDRESSES] = enabled }
    }

    suspend fun setConfirmCloseAllTabs(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_CLOSE_ALL_TABS] = enabled }
    }

    suspend fun setDiscoverNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DISCOVER_NOTIFICATIONS] = enabled }
    }

    suspend fun setDownloadNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DOWNLOAD_NOTIFICATIONS] = enabled }
    }

    suspend fun updateDinoHighScore(score: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DINO_HIGH_SCORE] ?: 0
            if (score > current) {
                prefs[Keys.DINO_HIGH_SCORE] = score
            }
        }
    }
}
