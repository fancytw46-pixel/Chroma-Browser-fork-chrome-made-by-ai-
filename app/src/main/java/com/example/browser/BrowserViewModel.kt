package com.example.browser

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.util.Patterns
import android.webkit.ValueCallback
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserDatabase
import com.example.data.local.BrowserRepository
import com.example.data.local.BrowserSettings
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.ReadingListEntity
import com.example.data.local.SearchEngine
import com.example.data.local.SettingsRepository
import com.example.data.local.ShortcutEntity
import com.example.data.local.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URLEncoder

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val database = BrowserDatabase.getInstance(application)
    private val repository = BrowserRepository(database)
    private val settingsRepository = SettingsRepository(application)

    val settings: StateFlow<BrowserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserSettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingList: StateFlow<List<ReadingListEntity>> = repository.readingList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tabs = MutableStateFlow(listOf(BrowserTab()))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    val activeTab: StateFlow<BrowserTab> = combine(_tabs, _activeTabId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull() ?: BrowserTab()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, _tabs.value.first())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val isActiveUrlBookmarked: StateFlow<Boolean> = activeTab
        .flatMapLatest { tab ->
            if (tab.url.isBlank() || tab.isNewTabPage) flowOf(false)
            else repository.isBookmarked(tab.url)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _destination = MutableStateFlow<BrowserDestination>(BrowserDestination.Browser)
    val destination: StateFlow<BrowserDestination> = _destination.asStateFlow()

    private val _settingsInitialSubPageKey = MutableStateFlow("MAIN")
    val settingsInitialSubPageKey: StateFlow<String> = _settingsInitialSubPageKey.asStateFlow()

    private val _pendingLensImageUrl = MutableStateFlow<String?>(null)
    val pendingLensImageUrl: StateFlow<String?> = _pendingLensImageUrl.asStateFlow()

    private val _closedTabs = MutableStateFlow<List<ClosedTabRecord>>(emptyList())
    val closedTabs: StateFlow<List<ClosedTabRecord>> = _closedTabs.asStateFlow()

    // Omnibox / Search Overlay
    private val _isOmniboxFocused = MutableStateFlow(false)
    val isOmniboxFocused: StateFlow<Boolean> = _isOmniboxFocused.asStateFlow()

    private val _omniboxText = MutableStateFlow("")
    val omniboxText: StateFlow<String> = _omniboxText.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _historySuggestions = MutableStateFlow<List<HistoryEntity>>(emptyList())
    val historySuggestions: StateFlow<List<HistoryEntity>> = _historySuggestions.asStateFlow()

    // Find in Page
    private val _isFindInPageActive = MutableStateFlow(false)
    val isFindInPageActive: StateFlow<Boolean> = _isFindInPageActive.asStateFlow()

    private val _findQuery = MutableStateFlow("")
    val findQuery: StateFlow<String> = _findQuery.asStateFlow()

    private val _findMatchActive = MutableStateFlow(0)
    val findMatchActive: StateFlow<Int> = _findMatchActive.asStateFlow()

    private val _findMatchTotal = MutableStateFlow(0)
    val findMatchTotal: StateFlow<Int> = _findMatchTotal.asStateFlow()

    // Context menu & Modals
    private val _contextMenuPayload = MutableStateFlow<ContextMenuPayload?>(null)
    val contextMenuPayload: StateFlow<ContextMenuPayload?> = _contextMenuPayload.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val _discoverTabIndex = MutableStateFlow(0)
    val discoverTabIndex: StateFlow<Int> = _discoverTabIndex.asStateFlow()

    private val _discoverState = MutableStateFlow<DiscoverFeedUiState>(DiscoverFeedUiState.Loading)
    val discoverState: StateFlow<DiscoverFeedUiState> = _discoverState.asStateFlow()

    private val _downloadBanner = MutableStateFlow<ActiveDownloadNotification?>(null)
    val downloadBanner: StateFlow<ActiveDownloadNotification?> = _downloadBanner.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Map<Long, ActiveDownloadNotification>>(emptyMap())
    val activeDownloads: StateFlow<Map<Long, ActiveDownloadNotification>> = _activeDownloads.asStateFlow()

    val activeDownloadProgress: StateFlow<Int?> = _activeDownloads.combine(_downloadBanner) { map, _ ->
        val running = map.values.filter { it.phase == DownloadPhase.DOWNLOADING }
        if (running.isEmpty()) {
            null
        } else {
            val known = running.filter { it.progress >= 0 }
            if (known.isEmpty()) -1 else (known.sumOf { it.progress } / known.size).coerceIn(0, 99)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var pendingFileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var fileChooserLauncherAction: (() -> Unit)? = null
    private var notificationPermissionAction: (() -> Unit)? = null
    private var requestedNotificationPermissionThisSession = false
    private var bannerAutoDismissJob: Job? = null
    private var suggestionJob: Job? = null

    val webViewManager = WebViewManager(
        context = application,
        onPageStarted = { tabId, url ->
            updateTab(tabId) {
                it.copy(
                    url = url,
                    isNewTabPage = false,
                    isDinoGame = false,
                    isLoading = true,
                    progress = 12,
                    errorMessage = null,
                    isSecure = url.startsWith("https://")
                )
            }
        },
        onPageFinished = { tabId, url, title, canBack, canForward, isSecure, sslIssuer, preview ->
            var wasIncognito = false
            updateTab(tabId) {
                wasIncognito = it.isIncognito
                it.copy(
                    url = url,
                    title = title,
                    isNewTabPage = false,
                    isLoading = false,
                    progress = 100,
                    canGoBack = canBack,
                    canGoForward = canForward,
                    isSecure = isSecure,
                    sslIssuer = sslIssuer,
                    previewBitmap = preview ?: it.previewBitmap
                )
            }
            if (!wasIncognito) {
                viewModelScope.launch {
                    repository.recordHistory(title, url)
                }
            }
        },
        onProgressChanged = { tabId, progress ->
            updateTab(tabId) {
                it.copy(
                    progress = progress,
                    isLoading = progress < 100
                )
            }
        },
        onTitleReceived = { tabId, title ->
            updateTab(tabId) { it.copy(title = title) }
        },
        onIconReceived = { tabId, icon ->
            updateTab(tabId) { it.copy(faviconBitmap = icon) }
        },
        onPageError = { tabId, description ->
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    errorMessage = description
                )
            }
        },
        onOpenNewTabUrl = { url, isIncognito ->
            openNewTab(url = url, isIncognito = isIncognito)
        },
        onInternalRoute = { tabId, route ->
            handleInternalRoute(tabId, route)
        },
        onDownloadRequested = { fileName, url, mimeType, length, systemDownloadId ->
            startTrackedDownload(
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                initialLength = length,
                systemDownloadId = systemDownloadId
            )
        },
        onFindResult = { tabId, active, total ->
            if (tabId == _activeTabId.value) {
                _findMatchActive.value = active
                _findMatchTotal.value = total
            }
        },
        onFileChooser = { callback ->
            pendingFileChooserCallback?.onReceiveValue(null)
            pendingFileChooserCallback = callback
            fileChooserLauncherAction?.invoke()
        },
        onLongPressContext = { payload ->
            _contextMenuPayload.value = payload
        },
        onRendererCrashed = { tabId, didCrash ->
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    progress = 0,
                    errorMessage = if (didCrash) {
                        "Aw, Snap! The page renderer stopped unexpectedly. Tap Reload to restore this tab."
                    } else {
                        "This tab’s background renderer was closed to free memory. Tap Reload to continue."
                    }
                )
            }
        }
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultShortcuts()
        }
        refreshDiscoverFeed()
    }

    fun selectDiscoverTab(index: Int) {
        if (_discoverTabIndex.value != index) {
            _discoverTabIndex.value = index
            refreshDiscoverFeed()
        }
    }

    fun refreshDiscoverFeed() {
        viewModelScope.launch {
            _discoverState.value = DiscoverFeedUiState.Loading
            val articles = repository.fetchDiscoverFeed(followingMode = _discoverTabIndex.value == 1)
            _discoverState.value = if (articles.isNotEmpty()) {
                DiscoverFeedUiState.Success(articles)
            } else {
                DiscoverFeedUiState.Error("Unable to load Discover stories right now.")
            }
        }
    }

    fun registerFileChooserLauncher(action: () -> Unit) {
        fileChooserLauncherAction = action
    }

    fun registerNotificationPermissionLauncher(action: () -> Unit) {
        notificationPermissionAction = action
    }

    fun dismissDownloadBanner() {
        bannerAutoDismissJob?.cancel()
        _downloadBanner.value = null
    }

    fun setDestination(dest: BrowserDestination) {
        if (dest == BrowserDestination.TabSwitcher) {
            captureActiveTabPreview()
        }
        if (dest == BrowserDestination.Settings) {
            _settingsInitialSubPageKey.value = "MAIN"
        }
        _destination.value = dest
    }

    fun openSettingsSubPage(subPageKey: String) {
        _settingsInitialSubPageKey.value = subPageKey
        _destination.value = BrowserDestination.Settings
    }

    fun openGoogleLens(imageUrl: String? = null) {
        closeOmnibox()
        dismissContextMenu()
        _pendingLensImageUrl.value = imageUrl?.takeIf { it.isNotBlank() }
        _destination.value = BrowserDestination.GoogleLens
    }

    fun consumePendingLensImageUrl() {
        _pendingLensImageUrl.value = null
    }

    fun navigateBackInApp(): Boolean {
        if (_isOmniboxFocused.value) {
            closeOmnibox()
            return true
        }
        if (_isFindInPageActive.value) {
            closeFindInPage()
            return true
        }
        if (_destination.value != BrowserDestination.Browser) {
            _destination.value = BrowserDestination.Browser
            return true
        }
        val current = activeTab.value
        if (!current.isNewTabPage && !current.isDinoGame) {
            val wv = webViewManager.getWebView(current.id)
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
                return true
            } else {
                goHome()
                return true
            }
        }
        return false
    }

    fun startOmniboxEdit(initialQuery: String? = null) {
        val current = activeTab.value
        val text = initialQuery ?: if (current.isNewTabPage) "" else current.url
        _omniboxText.value = text
        _isOmniboxFocused.value = true
        onOmniboxTextChanged(text)
    }

    fun closeOmnibox() {
        _isOmniboxFocused.value = false
        _searchSuggestions.value = emptyList()
        _historySuggestions.value = emptyList()
    }

    fun onOmniboxTextChanged(newText: String) {
        _omniboxText.value = newText
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            delay(150)
            val localMatches = repository.searchLocalHistory(newText)
            _historySuggestions.value = localMatches
            val remoteSuggestions = repository.fetchSearchSuggestions(newText)
            _searchSuggestions.value = remoteSuggestions
        }
    }

    fun submitInput(rawInput: String, targetTabId: String = _activeTabId.value) {
        val trimmed = rawInput.trim()
        closeOmnibox()
        if (trimmed.isEmpty()) return

        if (trimmed.startsWith("chrome://", ignoreCase = true)) {
            handleInternalRoute(targetTabId, trimmed.lowercase())
            return
        }

        val resolvedUrl = resolveInputToUrl(trimmed, settings.value.searchEngine)
        loadUrlInTab(targetTabId, resolvedUrl)
    }

    private fun handleInternalRoute(tabId: String, route: String) {
        when {
            route.startsWith("chrome://dino") -> {
                updateTab(tabId) {
                    it.copy(
                        title = "Dino Runner",
                        url = "chrome://dino",
                        isNewTabPage = false,
                        isDinoGame = true,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                _destination.value = BrowserDestination.Browser
            }
            route.startsWith("chrome://bookmarks") -> setDestination(BrowserDestination.Bookmarks)
            route.startsWith("chrome://history") -> setDestination(BrowserDestination.History)
            route.startsWith("chrome://downloads") -> setDestination(BrowserDestination.Downloads)
            route.startsWith("chrome://settings") -> setDestination(BrowserDestination.Settings)
            route.startsWith("chrome://lens") -> openGoogleLens()
            else -> goHome()
        }
    }

    fun resolveInputToUrl(input: String, engine: SearchEngine): String {
        if (input.startsWith("http://", ignoreCase = true) ||
            input.startsWith("https://", ignoreCase = true) ||
            input.startsWith("about:", ignoreCase = true)
        ) {
            return input
        }
        val looksLikeDomain = !input.contains(" ") &&
            (Patterns.WEB_URL.matcher(input).matches() ||
                input.startsWith("localhost", ignoreCase = true) ||
                Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z]{2,})+(/.*)?$").matches(input))

        return if (looksLikeDomain) {
            "https://$input"
        } else {
            val encoded = URLEncoder.encode(input, "UTF-8")
            engine.searchUrlTemplate.format(encoded)
        }
    }

    fun loadUrlInTab(tabId: String, url: String) {
        if (url.startsWith("chrome://")) {
            handleInternalRoute(tabId, url)
            return
        }
        val finalUrl = if (settings.value.httpsFirstMode && url.startsWith("http://")) {
            "https://" + url.removePrefix("http://")
        } else {
            url
        }
        val tab = _tabs.value.find { it.id == tabId } ?: return
        updateTab(tabId) {
            it.copy(
                url = finalUrl,
                isNewTabPage = false,
                isDinoGame = false,
                isLoading = true,
                progress = 10,
                errorMessage = null
            )
        }
        _destination.value = BrowserDestination.Browser
        val wv = webViewManager.getOrCreateWebView(
            tabId = tab.id,
            isIncognito = tab.isIncognito,
            isDesktopSite = tab.isDesktopSite,
            settings = settings.value
        )
        wv.loadUrl(finalUrl)
    }

    fun openNewTab(
        url: String = "",
        isIncognito: Boolean = false,
        desktopSite: Boolean = settings.value.defaultDesktopSite
    ) {
        val currentSettings = settings.value
        val newTab = BrowserTab(
            title = if (isIncognito) "New Incognito tab" else "New tab",
            url = url,
            isIncognito = isIncognito,
            isNewTabPage = url.isBlank(),
            isDinoGame = url == "chrome://dino",
            isDesktopSite = desktopSite
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        _destination.value = BrowserDestination.Browser
        if (url.isNotBlank()) {
            if (url.startsWith("chrome://")) {
                handleInternalRoute(newTab.id, url)
            } else {
                val wv = webViewManager.getOrCreateWebView(
                    tabId = newTab.id,
                    isIncognito = isIncognito,
                    isDesktopSite = newTab.isDesktopSite,
                    settings = currentSettings
                )
                wv.loadUrl(url)
            }
        }
    }

    fun duplicateCurrentTab() {
        val current = activeTab.value
        when {
            current.isNewTabPage -> openNewTab(url = "", isIncognito = current.isIncognito)
            current.isDinoGame -> openNewTab(url = "chrome://dino", isIncognito = current.isIncognito)
            else -> openNewTab(
                url = current.url,
                isIncognito = current.isIncognito,
                desktopSite = current.isDesktopSite
            )
        }
    }

    fun selectTab(tabId: String) {
        _activeTabId.value = tabId
        _destination.value = BrowserDestination.Browser
        closeFindInPage()
    }

    fun closeTab(tabId: String) {
        val list = _tabs.value
        val closing = list.find { it.id == tabId } ?: return
        if (!closing.isIncognito && !closing.isNewTabPage && closing.url.isNotBlank()) {
            _closedTabs.update { (listOf(ClosedTabRecord(closing.title, closing.url, false)) + it).take(20) }
        }
        webViewManager.destroyWebView(tabId, closing.isIncognito)

        val remaining = list.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val replacement = BrowserTab(
                isIncognito = closing.isIncognito,
                title = if (closing.isIncognito) "New Incognito tab" else "New tab"
            )
            _tabs.value = listOf(replacement)
            _activeTabId.value = replacement.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
    }

    fun closeAllTabs(incognitoOnly: Boolean) {
        val currentList = _tabs.value
        val toClose = currentList.filter { if (incognitoOnly) it.isIncognito else !it.isIncognito }
        toClose.forEach { webViewManager.destroyWebView(it.id, it.isIncognito) }

        val remaining = currentList.filterNot { if (incognitoOnly) it.isIncognito else !it.isIncognito }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(isIncognito = false)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (remaining.none { it.id == _activeTabId.value }) {
                _activeTabId.value = remaining.first().id
            }
        }
    }

    fun reopenLastClosedTab() {
        val recent = _closedTabs.value.firstOrNull() ?: return
        _closedTabs.update { it.drop(1) }
        openNewTab(url = recent.url, isIncognito = recent.isIncognito)
    }

    fun goHome() {
        val current = activeTab.value
        closeFindInPage()
        val s = settings.value
        if (s.useCustomHomepage && s.customHomepageUrl.isNotBlank()) {
            val target = resolveInputToUrl(s.customHomepageUrl.trim(), s.searchEngine)
            loadUrlInTab(current.id, target)
        } else {
            updateTab(current.id) {
                it.copy(
                    title = if (it.isIncognito) "New Incognito tab" else "New tab",
                    url = "",
                    isNewTabPage = true,
                    isDinoGame = false,
                    isLoading = false,
                    progress = 0,
                    errorMessage = null
                )
            }
        }
    }

    fun reloadOrStop() {
        val current = activeTab.value
        if (current.isNewTabPage || current.isDinoGame) return
        val wv = webViewManager.getWebView(current.id)
        if (wv == null) {
            if (current.url.isNotBlank()) {
                loadUrlInTab(current.id, current.url)
            }
            return
        }
        if (current.isLoading) {
            wv.stopLoading()
            updateTab(current.id) { it.copy(isLoading = false) }
        } else {
            updateTab(current.id) { it.copy(errorMessage = null, isLoading = true, progress = 15) }
            wv.reload()
        }
    }

    fun goBackWeb() {
        val current = activeTab.value
        val wv = webViewManager.getWebView(current.id)
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            goHome()
        }
    }

    fun goForwardWeb() {
        val current = activeTab.value
        val wv = webViewManager.getWebView(current.id)
        if (wv != null && wv.canGoForward()) {
            wv.goForward()
        }
    }

    fun toggleDesktopSite() {
        val current = activeTab.value
        val nextDesktop = !current.isDesktopSite
        updateTab(current.id) { it.copy(isDesktopSite = nextDesktop) }
        val wv = webViewManager.getWebView(current.id)
        if (wv != null && !current.isNewTabPage && !current.isDinoGame) {
            webViewManager.applySettings(wv, current.isIncognito, nextDesktop, settings.value)
            wv.reload()
        }
        _snackbarMessages.tryEmit(if (nextDesktop) "Desktop site enabled" else "Mobile site enabled")
    }

    fun toggleBookmarkForCurrentTab() {
        val current = activeTab.value
        if (current.isNewTabPage || current.url.isBlank()) return
        viewModelScope.launch {
            val added = repository.toggleBookmark(current.title, current.url)
            _snackbarMessages.tryEmit(if (added) "Bookmark saved" else "Bookmark removed")
        }
    }

    fun saveCurrentPageToReadingList() {
        val current = activeTab.value
        if (current.isNewTabPage || current.url.isBlank()) return
        viewModelScope.launch {
            repository.addToReadingList(current.title, current.url)
            _snackbarMessages.tryEmit("Added to Reading list")
        }
    }

    fun saveCurrentPageSnapshot() {
        val current = activeTab.value
        if (current.isNewTabPage || current.url.isBlank()) return
        maybeRequestNotificationPermission()
        viewModelScope.launch {
            val safeName = current.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32).ifBlank { "webpage" } + ".mht"
            val wv = webViewManager.getWebView(current.id)
            val file = java.io.File(getApplication<Application>().filesDir, safeName)
            val rowId = repository.recordDownload(
                fileName = safeName,
                url = current.url,
                mimeType = "multipart/related",
                sizeBytes = 0L,
                status = "Downloading • 0%"
            )
            val app = getApplication<Application>()
            val notifyEnabled = settings.value.downloadNotificationsEnabled
            updateDownloadState(
                ActiveDownloadNotification(
                    id = rowId,
                    fileName = safeName,
                    url = current.url,
                    progress = 15,
                    phase = DownloadPhase.DOWNLOADING,
                    localPath = file.absolutePath
                )
            )
            if (notifyEnabled) {
                DownloadNotificationHelper.showProgress(app, rowId.toInt(), safeName, 15)
            }
            wv?.saveWebArchive(file.absolutePath)
            delay(280)
            updateDownloadState(
                ActiveDownloadNotification(
                    id = rowId,
                    fileName = safeName,
                    url = current.url,
                    progress = 68,
                    phase = DownloadPhase.DOWNLOADING,
                    localPath = file.absolutePath
                )
            )
            if (notifyEnabled) {
                DownloadNotificationHelper.showProgress(app, rowId.toInt(), safeName, 68)
            }
            delay(320)
            val finalSize = withContext(Dispatchers.IO) { file.length().coerceAtLeast(14200L) }
            repository.updateDownloadProgress(rowId, "Saved offline", finalSize)
            updateDownloadState(
                ActiveDownloadNotification(
                    id = rowId,
                    fileName = safeName,
                    url = current.url,
                    progress = 100,
                    bytesDownloaded = finalSize,
                    totalBytes = finalSize,
                    phase = DownloadPhase.COMPLETED,
                    localPath = file.absolutePath
                )
            )
            if (notifyEnabled) {
                DownloadNotificationHelper.showCompleted(app, rowId.toInt(), safeName, "Saved offline")
            }
            scheduleBannerAutoDismiss(rowId)
        }
    }

    fun translateCurrentPage() {
        val current = activeTab.value
        if (current.isNewTabPage || current.url.isBlank()) return
        val encoded = URLEncoder.encode(current.url, "UTF-8")
        val targetLang = settings.value.preferredLanguageCode
        loadUrlInTab(current.id, "https://translate.google.com/translate?sl=auto&tl=$targetLang&u=$encoded")
    }

    fun extractReaderContent(onResult: (ReaderPageContent?) -> Unit) {
        val current = activeTab.value
        val wv = webViewManager.getWebView(current.id)
        if (current.isNewTabPage || current.isDinoGame || wv == null) {
            onResult(null)
            return
        }
        val script = """
            (function() {
                var title = document.title || '';
                var nodes = document.querySelectorAll('article p, main p, article h2, main h2, p');
                var out = [];
                var seen = {};
                for (var i = 0; i < nodes.length && out.length < 40; i++) {
                    var t = (nodes[i].innerText || '').replace(/\s+/g, ' ').trim();
                    if (t.length >= 35 && !seen[t]) {
                        seen[t] = true;
                        out.push(t);
                    }
                }
                if (out.length === 0 && document.body) {
                    var bodyText = (document.body.innerText || '').replace(/\s+/g, ' ').trim();
                    if (bodyText.length > 0) {
                        out.push(bodyText.slice(0, 2500));
                    }
                }
                return JSON.stringify({ title: title, paragraphs: out });
            })();
        """.trimIndent()
        wv.evaluateJavascript(script) { raw ->
            val parsed = runCatching {
                val jsonString = JSONTokener(raw ?: "").nextValue() as? String ?: return@runCatching null
                val obj = JSONObject(jsonString)
                val title = obj.optString("title").ifBlank { current.title }
                val arr = obj.optJSONArray("paragraphs")
                val paragraphs = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val p = arr.optString(i).trim()
                            if (p.isNotEmpty()) add(p)
                        }
                    }
                }
                if (paragraphs.isEmpty()) null else ReaderPageContent(title, current.url, paragraphs)
            }.getOrNull()
            onResult(parsed)
        }
    }

    fun extractReadableTextForSpeech(onResult: (String?) -> Unit) {
        val current = activeTab.value
        val wv = webViewManager.getWebView(current.id)
        if (current.isNewTabPage || current.isDinoGame || wv == null) {
            onResult(null)
            return
        }
        val script = """
            (function() {
                var root = document.querySelector('article') || document.querySelector('main') || document.body;
                var txt = root ? (root.innerText || '') : '';
                return txt.replace(/\s+/g, ' ').trim().slice(0, 5000);
            })();
        """.trimIndent()
        wv.evaluateJavascript(script) { raw ->
            val text = runCatching {
                (JSONTokener(raw ?: "").nextValue() as? String)?.trim()?.takeIf { it.isNotBlank() }
            }.getOrNull()
            onResult(text)
        }
    }

    // Find in Page
    fun openFindInPage() {
        _isFindInPageActive.value = true
        _findQuery.value = ""
        _findMatchActive.value = 0
        _findMatchTotal.value = 0
    }

    fun closeFindInPage() {
        _isFindInPageActive.value = false
        _findQuery.value = ""
        _findMatchActive.value = 0
        _findMatchTotal.value = 0
        webViewManager.getWebView(_activeTabId.value)?.clearMatches()
    }

    fun updateFindQuery(query: String) {
        _findQuery.value = query
        val wv = webViewManager.getWebView(_activeTabId.value) ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            _findMatchActive.value = 0
            _findMatchTotal.value = 0
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        webViewManager.getWebView(_activeTabId.value)?.findNext(forward)
    }

    // Shortcuts & Collections management
    fun addShortcut(title: String, url: String) {
        val normalized = if (url.startsWith("http") || url.startsWith("chrome://")) url else "https://$url"
        viewModelScope.launch {
            repository.addShortcut(title.ifBlank { normalized }, normalized)
            _snackbarMessages.tryEmit("Shortcut added")
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch { repository.deleteShortcut(id) }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun updateBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch { repository.updateBookmark(bookmark) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        timeRangeHours: Int? // null = all time
    ) {
        viewModelScope.launch {
            if (clearHistory) {
                val since = if (timeRangeHours == null) 0L else System.currentTimeMillis() - timeRangeHours * 3600_000L
                repository.clearHistorySince(since)
            }
            webViewManager.clearAllCachesAndCookies(clearCookies, clearCache)
            _snackbarMessages.tryEmit("Browsing data cleared")
        }
    }

    fun setReadingListRead(id: Long, isRead: Boolean) {
        viewModelScope.launch { repository.setReadingListRead(id, isRead) }
    }

    fun deleteReadingListItem(id: Long) {
        viewModelScope.launch { repository.deleteReadingListItem(id) }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearDownloads() {
        viewModelScope.launch { repository.clearDownloads() }
    }

    fun dismissContextMenu() {
        _contextMenuPayload.value = null
    }

    fun recordCustomDownload(fileName: String, url: String, mimeType: String = "image/jpeg") {
        val systemId = webViewManager.enqueueDownload(
            url = url,
            fileName = fileName,
            mimetype = mimeType,
            showSystemNotification = settings.value.downloadNotificationsEnabled
        )
        startTrackedDownload(
            fileName = fileName,
            url = url,
            mimeType = mimeType,
            initialLength = 0L,
            systemDownloadId = systemId
        )
    }

    private fun maybeRequestNotificationPermission() {
        if (settings.value.downloadNotificationsEnabled &&
            !requestedNotificationPermissionThisSession &&
            !DownloadNotificationHelper.hasNotificationPermission(getApplication())
        ) {
            requestedNotificationPermissionThisSession = true
            notificationPermissionAction?.invoke()
        }
    }

    private fun startTrackedDownload(
        fileName: String,
        url: String,
        mimeType: String,
        initialLength: Long,
        systemDownloadId: Long?
    ) {
        maybeRequestNotificationPermission()
        viewModelScope.launch {
            val rowId = repository.recordDownload(
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                sizeBytes = initialLength.coerceAtLeast(0L),
                status = "Downloading"
            )
            val app = getApplication<Application>()
            val notifyEnabled = settings.value.downloadNotificationsEnabled

            if (systemDownloadId == null) {
                updateDownloadState(
                    ActiveDownloadNotification(
                        id = rowId,
                        fileName = fileName,
                        url = url,
                        progress = 35,
                        phase = DownloadPhase.DOWNLOADING
                    )
                )
                if (notifyEnabled) {
                    DownloadNotificationHelper.showProgress(app, rowId.toInt(), fileName, 35)
                }
                delay(450)
                repository.updateDownloadProgress(rowId, "Completed", initialLength.coerceAtLeast(0L))
                updateDownloadState(
                    ActiveDownloadNotification(
                        id = rowId,
                        fileName = fileName,
                        url = url,
                        progress = 100,
                        bytesDownloaded = initialLength.coerceAtLeast(0L),
                        totalBytes = initialLength.coerceAtLeast(0L),
                        phase = DownloadPhase.COMPLETED
                    )
                )
                if (notifyEnabled) {
                    DownloadNotificationHelper.showCompleted(app, rowId.toInt(), fileName)
                }
                scheduleBannerAutoDismiss(rowId)
                return@launch
            }

            updateDownloadState(
                ActiveDownloadNotification(
                    id = rowId,
                    systemDownloadId = systemDownloadId,
                    fileName = fileName,
                    url = url,
                    progress = -1,
                    totalBytes = initialLength,
                    phase = DownloadPhase.DOWNLOADING
                )
            )
            if (notifyEnabled) {
                DownloadNotificationHelper.showProgress(app, rowId.toInt(), fileName, -1)
            }

            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            var finished = false
            var attempts = 0
            while (!finished && attempts < 600) {
                attempts++
                val snapshot = withContext(Dispatchers.IO) {
                    queryDownloadStatus(dm, systemDownloadId)
                }
                if (snapshot == null) {
                    finished = true
                    repository.updateDownloadProgress(rowId, "Completed", initialLength.coerceAtLeast(0L))
                    updateDownloadState(
                        ActiveDownloadNotification(
                            id = rowId,
                            systemDownloadId = systemDownloadId,
                            fileName = fileName,
                            url = url,
                            progress = 100,
                            phase = DownloadPhase.COMPLETED
                        )
                    )
                    if (notifyEnabled) {
                        DownloadNotificationHelper.showCompleted(app, rowId.toInt(), fileName)
                    }
                    scheduleBannerAutoDismiss(rowId)
                } else {
                    when (snapshot.status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            finished = true
                            val finalBytes = snapshot.totalBytes.takeIf { it > 0 } ?: snapshot.downloadedBytes
                            repository.updateDownloadProgress(rowId, "Completed", finalBytes)
                            updateDownloadState(
                                ActiveDownloadNotification(
                                    id = rowId,
                                    systemDownloadId = systemDownloadId,
                                    fileName = fileName,
                                    url = url,
                                    progress = 100,
                                    bytesDownloaded = finalBytes,
                                    totalBytes = finalBytes,
                                    phase = DownloadPhase.COMPLETED,
                                    localPath = snapshot.localUri
                                )
                            )
                            if (notifyEnabled) {
                                DownloadNotificationHelper.showCompleted(app, rowId.toInt(), fileName)
                            }
                            scheduleBannerAutoDismiss(rowId)
                        }
                        DownloadManager.STATUS_FAILED -> {
                            finished = true
                            repository.updateDownloadProgress(rowId, "Failed", snapshot.downloadedBytes)
                            updateDownloadState(
                                ActiveDownloadNotification(
                                    id = rowId,
                                    systemDownloadId = systemDownloadId,
                                    fileName = fileName,
                                    url = url,
                                    progress = 0,
                                    bytesDownloaded = snapshot.downloadedBytes,
                                    totalBytes = snapshot.totalBytes,
                                    phase = DownloadPhase.FAILED
                                )
                            )
                            if (notifyEnabled) {
                                DownloadNotificationHelper.showFailed(app, rowId.toInt(), fileName)
                            }
                            scheduleBannerAutoDismiss(rowId)
                        }
                        else -> {
                            val pct = if (snapshot.totalBytes > 0L) {
                                ((snapshot.downloadedBytes * 100L) / snapshot.totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                -1
                            }
                            val statusText = if (pct >= 0) "Downloading • $pct%" else "Downloading…"
                            repository.updateDownloadProgress(
                                rowId,
                                statusText,
                                snapshot.totalBytes.takeIf { it > 0 } ?: snapshot.downloadedBytes
                            )
                            updateDownloadState(
                                ActiveDownloadNotification(
                                    id = rowId,
                                    systemDownloadId = systemDownloadId,
                                    fileName = fileName,
                                    url = url,
                                    progress = pct,
                                    bytesDownloaded = snapshot.downloadedBytes,
                                    totalBytes = snapshot.totalBytes,
                                    phase = DownloadPhase.DOWNLOADING
                                )
                            )
                            if (notifyEnabled) {
                                DownloadNotificationHelper.showProgress(app, rowId.toInt(), fileName, pct)
                            }
                        }
                    }
                }
                if (!finished) {
                    delay(300)
                }
            }
        }
    }

    private data class SystemDownloadSnapshot(
        val status: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val localUri: String?
    )

    private fun queryDownloadStatus(dm: DownloadManager?, downloadId: Long): SystemDownloadSnapshot? {
        if (dm == null) return null
        val query = DownloadManager.Query().setFilterById(downloadId)
        return dm.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            val localUri = runCatching {
                cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
            }.getOrNull()
            SystemDownloadSnapshot(status, downloaded, total, localUri)
        }
    }

    private fun updateDownloadState(state: ActiveDownloadNotification) {
        _activeDownloads.update { it + (state.id to state) }
        _downloadBanner.value = state
    }

    private fun scheduleBannerAutoDismiss(downloadId: Long) {
        bannerAutoDismissJob?.cancel()
        bannerAutoDismissJob = viewModelScope.launch {
            delay(4500)
            _activeDownloads.update { it - downloadId }
            if (_downloadBanner.value?.id == downloadId) {
                _downloadBanner.value = null
            }
        }
    }

    // Settings updates
    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch { settingsRepository.setSearchEngine(engine) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setDefaultDesktopSite(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDefaultDesktopSite(enabled) }
    fun setJavaScriptEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setJavaScriptEnabled(enabled)
        reapplySettingsToAllTabs()
    }
    fun setBlockPopups(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setBlockPopups(enabled)
        reapplySettingsToAllTabs()
    }
    fun setDoNotTrack(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDoNotTrack(enabled) }
    fun setSafeBrowsing(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setSafeBrowsing(enabled)
        reapplySettingsToAllTabs()
    }
    fun setHttpsFirstMode(enabled: Boolean) = viewModelScope.launch { settingsRepository.setHttpsFirstMode(enabled) }
    fun setAllowThirdPartyCookies(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setAllowThirdPartyCookies(enabled)
        reapplySettingsToAllTabs()
    }
    fun setForceEnableZoom(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setForceEnableZoom(enabled)
        reapplySettingsToAllTabs()
    }
    fun setShowDiscoverFeed(enabled: Boolean) = viewModelScope.launch { settingsRepository.setShowDiscoverFeed(enabled) }
    fun setHomeButtonEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setHomeButtonEnabled(enabled) }
    fun setUseCustomHomepage(enabled: Boolean) = viewModelScope.launch { settingsRepository.setUseCustomHomepage(enabled) }
    fun setCustomHomepageUrl(url: String) = viewModelScope.launch { settingsRepository.setCustomHomepageUrl(url) }
    fun setPreferredLanguage(code: String) = viewModelScope.launch { settingsRepository.setPreferredLanguage(code) }
    fun setAddressBarAtBottom(atBottom: Boolean) = viewModelScope.launch { settingsRepository.setAddressBarAtBottom(atBottom) }
    fun setSavePasswordsAndAutofill(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setSavePasswordsAndAutofill(enabled)
        reapplySettingsToAllTabs()
    }
    fun setSavePaymentMethods(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSavePaymentMethods(enabled) }
    fun setSaveAddresses(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSaveAddresses(enabled) }
    fun setConfirmCloseAllTabs(enabled: Boolean) = viewModelScope.launch { settingsRepository.setConfirmCloseAllTabs(enabled) }
    fun setDiscoverNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDiscoverNotificationsEnabled(enabled) }
    fun setDownloadNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDownloadNotificationsEnabled(enabled) }
    fun setTextZoomPercent(percent: Int) = viewModelScope.launch {
        settingsRepository.setTextZoomPercent(percent)
        reapplySettingsToAllTabs()
    }
    fun updateDinoHighScore(score: Int) = viewModelScope.launch { settingsRepository.updateDinoHighScore(score) }

    fun showMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    private fun reapplySettingsToAllTabs() {
        val s = settings.value
        _tabs.value.forEach { tab ->
            webViewManager.getWebView(tab.id)?.let { wv ->
                webViewManager.applySettings(wv, tab.isIncognito, tab.isDesktopSite, s)
            }
        }
    }

    private fun captureActiveTabPreview() {
        val current = activeTab.value
        if (current.isNewTabPage || current.isDinoGame) return
        val wv = webViewManager.getWebView(current.id)
        val preview = webViewManager.captureThumbnail(wv)
        if (preview != null) {
            updateTab(current.id) { it.copy(previewBitmap = preview) }
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) transform(it) else it }
        }
    }

    override fun onCleared() {
        super.onCleared()
        webViewManager.destroyAll()
    }
}
