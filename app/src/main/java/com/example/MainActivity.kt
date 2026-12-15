package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.speech.RecognizerIntent
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.ProfileUiState
import com.example.auth.ProfileViewModel
import com.example.auth.SyncedBookmarksUiState
import com.example.auth.authStateFlow
import com.example.browser.BrowserDestination
import com.example.browser.BrowserTab
import com.example.browser.BrowserViewModel
import com.example.browser.ReaderPageContent
import com.example.data.local.ThemeMode
import com.example.data.remote.ProfileRepository
import com.example.data.remote.UserProfile
import com.example.ui.components.AddShortcutDialog
import com.example.ui.components.ChromeToolbar
import com.example.ui.components.ClearBrowsingDataDialog
import com.example.ui.components.GuestProfileDialog
import com.example.ui.components.OfficialGmailProfileDialog
import com.example.ui.components.OmniboxOverlay
import com.example.ui.components.PageInfoBottomSheet
import com.example.ui.components.ReadAloudBanner
import com.example.ui.components.ReaderModeDialog
import com.example.ui.components.TextZoomDialog
import com.example.ui.components.WebContextMenuDialog
import com.example.ui.components.rememberPageReadAloudController
import com.example.lens.LensViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DinoGameScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.GoogleLensScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.NewTabPage
import com.example.ui.screens.ReadingListScreen
import com.example.ui.screens.RecentTabsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TabSwitcherScreen
import com.example.ui.theme.ChromaBrowserTheme
import com.example.ui.theme.ChromeCornerRadius
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

import android.Manifest
import android.os.Build
import com.example.browser.DownloadNotificationHelper

class MainActivity : ComponentActivity() {
    private var openDownloadsFromIntent by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        DownloadNotificationHelper.ensureChannel(this)

        val initialUrl = intent?.dataString?.takeIf {
            it.startsWith("http://") || it.startsWith("https://")
        }
        openDownloadsFromIntent = intent?.getBooleanExtra(
            DownloadNotificationHelper.EXTRA_OPEN_DOWNLOADS,
            false
        ) == true

        setContent {
            ChromaRootApp(
                initialUrl = initialUrl,
                openDownloadsRequested = openDownloadsFromIntent,
                onConsumeOpenDownloads = { openDownloadsFromIntent = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(DownloadNotificationHelper.EXTRA_OPEN_DOWNLOADS, false)) {
            openDownloadsFromIntent = true
        }
    }
}

@Composable
fun ChromaRootApp(
    initialUrl: String?,
    openDownloadsRequested: Boolean = false,
    onConsumeOpenDownloads: () -> Unit = {}
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isGuestMode by rememberSaveable { mutableStateOf(false) }
    val user = currentUser

    if (user != null) {
        LaunchedEffect(user.uid) {
            isGuestMode = false
        }
        key(user.uid) {
            AuthenticatedChromaShell(
                firebaseUser = user,
                initialUrl = initialUrl,
                openDownloadsRequested = openDownloadsRequested,
                onConsumeOpenDownloads = onConsumeOpenDownloads
            )
        }
    } else if (isGuestMode) {
        key("guest") {
            GuestChromaShell(
                initialUrl = initialUrl,
                openDownloadsRequested = openDownloadsRequested,
                onConsumeOpenDownloads = onConsumeOpenDownloads,
                onExitGuestMode = { isGuestMode = false }
            )
        }
    } else {
        ChromaBrowserTheme(
            darkTheme = isSystemInDarkTheme(),
            isIncognito = false
        ) {
            GoogleAuthScreen(
                onAuthSuccess = { isGuestMode = false },
                onContinueAsGuest = { isGuestMode = true }
            )
        }
    }
}

@Composable
private fun GuestChromaShell(
    initialUrl: String?,
    openDownloadsRequested: Boolean,
    onConsumeOpenDownloads: () -> Unit,
    onExitGuestMode: () -> Unit
) {
    val browserViewModel: BrowserViewModel = viewModel(key = "guest")

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            browserViewModel.loadUrlInTab(browserViewModel.activeTabId.value, initialUrl)
        }
    }

    LaunchedEffect(openDownloadsRequested) {
        if (openDownloadsRequested) {
            browserViewModel.setDestination(BrowserDestination.Downloads)
            onConsumeOpenDownloads()
        }
    }

    ChromaBrowserApp(
        viewModel = browserViewModel,
        profileViewModel = null,
        firebaseUser = null,
        isGuestMode = true,
        onExitGuestMode = onExitGuestMode
    )
}

@Composable
private fun AuthenticatedChromaShell(
    firebaseUser: FirebaseUser,
    initialUrl: String?,
    openDownloadsRequested: Boolean,
    onConsumeOpenDownloads: () -> Unit
) {
    val currentUserId = firebaseUser.uid
    val browserViewModel: BrowserViewModel = viewModel(key = currentUserId)
    val profileViewModel: ProfileViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ProfileViewModel(ProfileRepository(db), currentUserId)
            }
        }
    )

    LaunchedEffect(
        firebaseUser.uid,
        firebaseUser.displayName,
        firebaseUser.email,
        firebaseUser.photoUrl,
        firebaseUser.isEmailVerified
    ) {
        profileViewModel.syncFromGoogleUser(firebaseUser)
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            browserViewModel.loadUrlInTab(browserViewModel.activeTabId.value, initialUrl)
        }
    }

    LaunchedEffect(openDownloadsRequested) {
        if (openDownloadsRequested) {
            browserViewModel.setDestination(BrowserDestination.Downloads)
            onConsumeOpenDownloads()
        }
    }

    ChromaBrowserApp(
        viewModel = browserViewModel,
        profileViewModel = profileViewModel,
        firebaseUser = firebaseUser,
        isGuestMode = false,
        onExitGuestMode = {}
    )
}

@Composable
fun ChromaBrowserApp(
    viewModel: BrowserViewModel,
    profileViewModel: ProfileViewModel?,
    firebaseUser: FirebaseUser?,
    isGuestMode: Boolean,
    onExitGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val settingsInitialSubPageKey by viewModel.settingsInitialSubPageKey.collectAsStateWithLifecycle()
    val pendingLensImageUrl by viewModel.pendingLensImageUrl.collectAsStateWithLifecycle()
    val lensViewModel: LensViewModel = viewModel()
    val closedTabs by viewModel.closedTabs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val downloadBanner by viewModel.downloadBanner.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val activeDownloadProgress by viewModel.activeDownloadProgress.collectAsStateWithLifecycle()
    val readingList by viewModel.readingList.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isActiveUrlBookmarked.collectAsStateWithLifecycle()
    val discoverTabIndex by viewModel.discoverTabIndex.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()

    val profileState: ProfileUiState? = profileViewModel?.profileState?.collectAsStateWithLifecycle()?.value
    val syncedBookmarksState: SyncedBookmarksUiState =
        profileViewModel?.syncedBookmarksState?.collectAsStateWithLifecycle()?.value
            ?: SyncedBookmarksUiState.Success(emptyList())

    val effectiveProfile = remember(profileState, firebaseUser, isGuestMode) {
        if (isGuestMode || firebaseUser == null) {
            null
        } else {
            val remote = (profileState as? ProfileUiState.Success)?.profile
            val fallbackEmail = firebaseUser.email?.takeIf { it.isNotBlank() } ?: "${firebaseUser.uid}@gmail.com"
            val fallbackName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: fallbackEmail.substringBefore('@')
            val fallbackPhoto = firebaseUser.photoUrl?.toString()?.takeIf { it.isNotBlank() }

            remote?.copy(
                displayName = remote.displayName.ifBlank { fallbackName },
                email = remote.email.ifBlank { fallbackEmail },
                photoUrl = remote.photoUrl ?: fallbackPhoto
            ) ?: UserProfile(
                id = firebaseUser.uid,
                userId = firebaseUser.uid,
                displayName = fallbackName,
                email = fallbackEmail,
                photoUrl = fallbackPhoto,
                emailVerified = firebaseUser.isEmailVerified,
                providerId = "google.com",
                syncEnabled = true,
                statusMessage = "Google Account active"
            )
        }
    }

    val isOmniboxFocused by viewModel.isOmniboxFocused.collectAsStateWithLifecycle()
    val omniboxText by viewModel.omniboxText.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val historySuggestions by viewModel.historySuggestions.collectAsStateWithLifecycle()

    val isFindInPageActive by viewModel.isFindInPageActive.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val findMatchActive by viewModel.findMatchActive.collectAsStateWithLifecycle()
    val findMatchTotal by viewModel.findMatchTotal.collectAsStateWithLifecycle()

    val contextMenuPayload by viewModel.contextMenuPayload.collectAsStateWithLifecycle()

    var showPageInfoSheet by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showAddShortcutDialog by remember { mutableStateOf(false) }
    var addShortcutInitialTitle by remember { mutableStateOf("") }
    var addShortcutInitialUrl by remember { mutableStateOf("") }
    var showZoomDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var readerContent by remember { mutableStateOf<ReaderPageContent?>(null) }

    val readAloudController = rememberPageReadAloudController { msg ->
        viewModel.showMessage(msg)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(profileViewModel) {
        profileViewModel?.events?.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.submitInput(spoken)
            }
        }
    }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        val callback = viewModel.pendingFileChooserCallback
        viewModel.pendingFileChooserCallback = null
        if (uris.isEmpty()) {
            callback?.onReceiveValue(null)
        } else {
            callback?.onReceiveValue(uris.toTypedArray())
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        viewModel.registerFileChooserLauncher {
            fileChooserLauncher.launch(arrayOf("*/*"))
        }
        viewModel.registerNotificationPermissionLauncher {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search")
        }
        runCatching {
            voiceSearchLauncher.launch(intent)
        }.onFailure {
            viewModel.showMessage("Voice input unavailable on this device")
            viewModel.startOmniboxEdit("")
        }
    }

    fun shareUrl(url: String, title: String = "") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            if (title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share link"))
    }

    fun copyToClipboard(text: String, toastMessage: String = "Link copied") {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Text", text))
        viewModel.showMessage(toastMessage)
    }

    fun printCurrentPage() {
        val wv = viewModel.webViewManager.getWebView(activeTab.id)
        if (wv == null || activeTab.isNewTabPage || activeTab.isDinoGame) {
            viewModel.showMessage("Open a webpage to print or save as PDF")
            return
        }
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            viewModel.showMessage("Printing is unavailable on this device")
            return
        }
        runCatching {
            val jobName = activeTab.title.ifBlank { "Chroma Page" }
            val adapter = wv.createPrintDocumentAdapter(jobName)
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        }.onFailure {
            viewModel.showMessage("Unable to open print dialog")
        }
    }

    fun toggleReadAloud() {
        if (readAloudController.isSpeaking) {
            readAloudController.stop()
            return
        }
        viewModel.extractReadableTextForSpeech { text ->
            if (text.isNullOrBlank()) {
                viewModel.showMessage("No readable text found on this page")
            } else {
                readAloudController.speak(activeTab.title, text)
            }
        }
    }

    fun openReaderMode() {
        viewModel.extractReaderContent { content ->
            if (content != null) {
                readerContent = content
            } else {
                viewModel.showMessage("Simplified view unavailable for this page")
            }
        }
    }

    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val canInterceptBack = isOmniboxFocused ||
        isFindInPageActive ||
        destination != BrowserDestination.Browser ||
        (!activeTab.isNewTabPage && !activeTab.isDinoGame)

    BackHandler(enabled = canInterceptBack) {
        viewModel.navigateBackInApp()
    }

    ChromaBrowserTheme(
        darkTheme = useDarkTheme,
        isIncognito = activeTab.isIncognito && destination == BrowserDestination.Browser
    ) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(ChromeCornerRadius)
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 0.dp)
            ) {
                when (destination) {
                    BrowserDestination.Browser -> {
                        val toolbarContent: @Composable () -> Unit = {
                            ChromeToolbar(
                                activeTab = activeTab,
                                tabCount = tabs.size,
                                hasIncognitoTabs = tabs.any { it.isIncognito },
                                canReopenClosedTab = closedTabs.isNotEmpty(),
                                lastClosedTabTitle = closedTabs.firstOrNull()?.title,
                                showHomeButton = settings.homeButtonEnabled,
                                isBookmarked = isBookmarked,
                                textZoomPercent = settings.textZoomPercent,
                                isDarkTheme = useDarkTheme,
                                isReadingAloud = readAloudController.isSpeaking,
                                activeDownloadProgress = activeDownloadProgress,
                                isFindInPageActive = isFindInPageActive,
                                findQuery = findQuery,
                                findMatchActive = findMatchActive,
                                findMatchTotal = findMatchTotal,
                                onHomeClick = { viewModel.goHome() },
                                onOmniboxClick = { viewModel.startOmniboxEdit() },
                                onPageInfoClick = { showPageInfoSheet = true },
                                onVoiceClick = { launchVoiceSearch() },
                                onTabSwitcherClick = { viewModel.setDestination(BrowserDestination.TabSwitcher) },
                                onBackClick = { viewModel.goBackWeb() },
                                onForwardClick = { viewModel.goForwardWeb() },
                                onReloadStopClick = { viewModel.reloadOrStop() },
                                onBookmarkToggle = { viewModel.toggleBookmarkForCurrentTab() },
                                onDownloadPage = { viewModel.saveCurrentPageSnapshot() },
                                onNewTab = { viewModel.openNewTab(isIncognito = false) },
                                onNewIncognitoTab = { viewModel.openNewTab(isIncognito = true) },
                                onReopenClosedTab = { viewModel.reopenLastClosedTab() },
                                onDuplicateTab = { viewModel.duplicateCurrentTab() },
                                onCloseCurrentTab = { viewModel.closeTab(activeTab.id) },
                                onCloseIncognitoTabs = {
                                    viewModel.closeAllTabs(incognitoOnly = true)
                                    viewModel.showMessage("Incognito tabs closed")
                                },
                                onOpenBookmarks = { viewModel.setDestination(BrowserDestination.Bookmarks) },
                                onOpenRecentTabs = { viewModel.setDestination(BrowserDestination.RecentTabs) },
                                onOpenHistory = { viewModel.setDestination(BrowserDestination.History) },
                                onOpenDownloads = { viewModel.setDestination(BrowserDestination.Downloads) },
                                onOpenReadingList = { viewModel.setDestination(BrowserDestination.ReadingList) },
                                onShareClick = { shareUrl(activeTab.url, activeTab.title) },
                                onCopyLinkClick = { copyToClipboard(activeTab.url, "Link copied") },
                                onAddToReadingListClick = { viewModel.saveCurrentPageToReadingList() },
                                onFindInPageClick = { viewModel.openFindInPage() },
                                onFindQueryChange = { viewModel.updateFindQuery(it) },
                                onFindNext = { forward -> viewModel.findNext(forward) },
                                onCloseFindInPage = { viewModel.closeFindInPage() },
                                onTranslateClick = { viewModel.translateCurrentPage() },
                                onToggleReadAloud = { toggleReadAloud() },
                                onOpenReaderView = { openReaderMode() },
                                onPrintPageClick = { printCurrentPage() },
                                onAddShortcutClick = {
                                    addShortcutInitialTitle = activeTab.title
                                    addShortcutInitialUrl = activeTab.url
                                    showAddShortcutDialog = true
                                },
                                onToggleDesktopSite = { viewModel.toggleDesktopSite() },
                                onOpenZoomDialog = { showZoomDialog = true },
                                onToggleDarkTheme = {
                                    viewModel.setThemeMode(if (useDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
                                },
                                onOpenSiteSettings = { viewModel.openSettingsSubPage("SITE_SETTINGS") },
                                onOpenDinoGame = { viewModel.loadUrlInTab(activeTab.id, "chrome://dino") },
                                onOpenSettings = { viewModel.setDestination(BrowserDestination.Settings) },
                                onOpenAbout = { viewModel.openSettingsSubPage("ABOUT") },
                                onOpenClearBrowsingData = { showClearDataDialog = true },
                                userProfile = effectiveProfile,
                                isGuestMode = isGuestMode,
                                onOpenProfile = { showProfileDialog = true }
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            if (!settings.addressBarAtBottom) {
                                toolbarContent()
                                com.example.ui.components.DownloadNotificationBanner(
                                    download = downloadBanner,
                                    fromBottom = false,
                                    onOpenDownloads = { viewModel.setDestination(BrowserDestination.Downloads) },
                                    onDismiss = { viewModel.dismissDownloadBanner() }
                                )
                            }

                            if (readAloudController.isSpeaking) {
                                ReadAloudBanner(
                                    title = readAloudController.speakingTitle,
                                    onStop = { readAloudController.stop() }
                                )
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when {
                                    activeTab.isNewTabPage -> {
                                        NewTabPage(
                                            isIncognito = activeTab.isIncognito,
                                            searchEngine = settings.searchEngine,
                                            shortcuts = shortcuts,
                                            showDiscoverFeed = settings.showDiscoverFeed,
                                            discoverTabIndex = discoverTabIndex,
                                            discoverState = discoverState,
                                            userProfile = effectiveProfile,
                                            isGuestMode = isGuestMode,
                                            onOpenProfile = { showProfileDialog = true },
                                            onOpenGmail = {
                                                viewModel.loadUrlInTab(activeTab.id, "https://mail.google.com")
                                            },
                                            onSelectDiscoverTab = { viewModel.selectDiscoverTab(it) },
                                            onRefreshDiscover = { viewModel.refreshDiscoverFeed() },
                                            onSearchBarClick = { viewModel.startOmniboxEdit("") },
                                            onVoiceSearchClick = { launchVoiceSearch() },
                                            onLensSearchClick = {
                                                viewModel.openGoogleLens()
                                            },
                                            onShortcutClick = { shortcut ->
                                                viewModel.loadUrlInTab(activeTab.id, shortcut.url)
                                            },
                                            onShortcutDelete = { viewModel.deleteShortcut(it) },
                                            onAddShortcutClick = {
                                                addShortcutInitialTitle = ""
                                                addShortcutInitialUrl = ""
                                                showAddShortcutDialog = true
                                            },
                                            onToggleDiscover = { viewModel.setShowDiscoverFeed(it) },
                                            onArticleClick = { article ->
                                                viewModel.loadUrlInTab(activeTab.id, article.url)
                                            },
                                            onArticleShare = { article ->
                                                shareUrl(article.url, article.title)
                                            },
                                            onArticleBookmark = { article ->
                                                viewModel.addShortcut(article.source, article.url)
                                            }
                                        )
                                    }

                                    activeTab.isDinoGame -> {
                                        DinoGameScreen(
                                            highScore = settings.dinoHighScore,
                                            onHighScoreChange = { viewModel.updateDinoHighScore(it) }
                                        )
                                    }

                                    activeTab.errorMessage != null -> {
                                        OfflineErrorCard(
                                            tab = activeTab,
                                            onRetry = { viewModel.reloadOrStop() },
                                            onPlayDino = { viewModel.loadUrlInTab(activeTab.id, "chrome://dino") }
                                        )
                                    }

                                    else -> {
                                        key(activeTab.id) {
                                            AndroidView(
                                                factory = {
                                                    val wv = viewModel.webViewManager.getOrCreateWebView(
                                                        tabId = activeTab.id,
                                                        isIncognito = activeTab.isIncognito,
                                                        isDesktopSite = activeTab.isDesktopSite,
                                                        settings = settings
                                                    )
                                                    (wv.parent as? ViewGroup)?.removeView(wv)
                                                    wv
                                                },
                                                update = { wv ->
                                                    viewModel.webViewManager.applySettings(
                                                        wv,
                                                        activeTab.isIncognito,
                                                        activeTab.isDesktopSite,
                                                        settings
                                                    )
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }

                            if (settings.addressBarAtBottom) {
                                com.example.ui.components.DownloadNotificationBanner(
                                    download = downloadBanner,
                                    fromBottom = true,
                                    onOpenDownloads = { viewModel.setDestination(BrowserDestination.Downloads) },
                                    onDismiss = { viewModel.dismissDownloadBanner() }
                                )
                                toolbarContent()
                            }
                        }
                    }

                    BrowserDestination.TabSwitcher -> {
                        TabSwitcherScreen(
                            tabs = tabs,
                            activeTabId = activeTab.id,
                            closedTabs = closedTabs,
                            confirmCloseAllTabs = settings.confirmCloseAllTabs,
                            onSelectTab = { viewModel.selectTab(it) },
                            onCloseTab = { viewModel.closeTab(it) },
                            onNewTab = { incognito -> viewModel.openNewTab(isIncognito = incognito) },
                            onCloseAllTabs = { incognitoOnly -> viewModel.closeAllTabs(incognitoOnly) },
                            onReopenClosedTab = { viewModel.reopenLastClosedTab() },
                            onBack = { viewModel.setDestination(BrowserDestination.Browser) }
                        )
                    }

                    BrowserDestination.Bookmarks -> {
                        BookmarksScreen(
                            bookmarks = bookmarks,
                            onOpenUrl = { viewModel.loadUrlInTab(activeTab.id, it) },
                            onUpdateBookmark = { viewModel.updateBookmark(it) },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onBack = { viewModel.setDestination(BrowserDestination.Browser) }
                        )
                    }

                    BrowserDestination.History -> {
                        HistoryScreen(
                            history = history,
                            onOpenUrl = { viewModel.loadUrlInTab(activeTab.id, it) },
                            onDeleteItem = { viewModel.deleteHistoryItem(it) },
                            onOpenClearDataDialog = { showClearDataDialog = true },
                            onBack = { viewModel.setDestination(BrowserDestination.Browser) }
                        )
                    }

                    BrowserDestination.Downloads -> {
                        DownloadsScreen(
                            downloads = downloads,
                            activeDownloads = activeDownloads,
                            onOpenUrl = { viewModel.loadUrlInTab(activeTab.id, it) },
                            onShareDownload = { item -> shareUrl(item.url, item.fileName) },
                            onCopyUrl = { url -> copyToClipboard(url, "Download link copied") },
                            onDeleteDownload = { viewModel.deleteDownload(it) },
                            onClearDownloads = { viewModel.clearDownloads() },
                            onOpenDownloadSettings = { viewModel.openSettingsSubPage("DOWNLOADS") },
                            onBack = { viewModel.setDestination(BrowserDestination.Browser) }
                        )
                    }

                    BrowserDestination.ReadingList -> {
                        ReadingListScreen(
                            items = readingList,
                            onOpenUrl = { viewModel.loadUrlInTab(activeTab.id, it) },
                            onToggleRead = { id, read -> viewModel.setReadingListRead(id, read) },
                            onDeleteItem = { viewModel.deleteReadingListItem(it) },
                            onBack = { viewModel.setDestination(BrowserDestination.Browser) }
                        )
                    }

                    BrowserDestination.RecentTabs -> {
                        RecentTabsScreen(
                            closedTabs = closedTabs,
                            openTabs = tabs,
                            onOpenUrl = { viewModel.openNewTab(url = it) },
                            onSelectOpenTab = { viewModel.selectTab(it) },
                            onBack = { viewModel.setDestination(BrowserDestination.Browser) }
                        )
                    }

                    BrowserDestination.Settings -> {
                        SettingsScreen(
                            settings = settings,
                            onSearchEngineChange = { viewModel.setSearchEngine(it) },
                            onAddressBarAtBottomChange = { viewModel.setAddressBarAtBottom(it) },
                            onThemeModeChange = { viewModel.setThemeMode(it) },
                            onHomeButtonChange = { viewModel.setHomeButtonEnabled(it) },
                            onUseCustomHomepageChange = { viewModel.setUseCustomHomepage(it) },
                            onCustomHomepageUrlChange = { viewModel.setCustomHomepageUrl(it) },
                            onDefaultDesktopChange = { viewModel.setDefaultDesktopSite(it) },
                            onJavaScriptChange = { viewModel.setJavaScriptEnabled(it) },
                            onBlockPopupsChange = { viewModel.setBlockPopups(it) },
                            onDoNotTrackChange = { viewModel.setDoNotTrack(it) },
                            onSafeBrowsingChange = { viewModel.setSafeBrowsing(it) },
                            onHttpsFirstChange = { viewModel.setHttpsFirstMode(it) },
                            onThirdPartyCookiesChange = { viewModel.setAllowThirdPartyCookies(it) },
                            onForceEnableZoomChange = { viewModel.setForceEnableZoom(it) },
                            onPreferredLanguageChange = { viewModel.setPreferredLanguage(it) },
                            onShowDiscoverChange = { viewModel.setShowDiscoverFeed(it) },
                            onTextZoomChange = { viewModel.setTextZoomPercent(it) },
                            onSavePasswordsAndAutofillChange = { viewModel.setSavePasswordsAndAutofill(it) },
                            onSavePaymentMethodsChange = { viewModel.setSavePaymentMethods(it) },
                            onSaveAddressesChange = { viewModel.setSaveAddresses(it) },
                            onConfirmCloseAllTabsChange = { viewModel.setConfirmCloseAllTabs(it) },
                            onDiscoverNotificationsChange = { viewModel.setDiscoverNotificationsEnabled(it) },
                            onDownloadNotificationsChange = { viewModel.setDownloadNotificationsEnabled(it) },
                            openTabCount = tabs.size,
                            closedTabCount = closedTabs.size,
                            onReopenLastClosedTab = {
                                viewModel.reopenLastClosedTab()
                                viewModel.setDestination(BrowserDestination.Browser)
                            },
                            onOpenClearData = { showClearDataDialog = true },
                            onOpenDownloadsList = { viewModel.setDestination(BrowserDestination.Downloads) },
                            onOpenDinoGame = { viewModel.loadUrlInTab(activeTab.id, "chrome://dino") },
                            onBack = { viewModel.setDestination(BrowserDestination.Browser) },
                            userProfile = effectiveProfile,
                            isGuestMode = isGuestMode,
                            onOpenProfile = { showProfileDialog = true },
                            initialSubPageKey = settingsInitialSubPageKey
                        )
                    }

                    BrowserDestination.GoogleLens -> {
                        GoogleLensScreen(
                            lensViewModel = lensViewModel,
                            initialImageUrl = pendingLensImageUrl,
                            onConsumeInitialImageUrl = { viewModel.consumePendingLensImageUrl() },
                            onSearchGoogle = { query ->
                                viewModel.submitInput(query)
                                viewModel.setDestination(BrowserDestination.Browser)
                            },
                            onOpenUrl = { url ->
                                viewModel.loadUrlInTab(activeTab.id, url)
                                viewModel.setDestination(BrowserDestination.Browser)
                            },
                            onCopyText = { text, toast -> copyToClipboard(text, toast) },
                            onClose = {
                                lensViewModel.clearCapture()
                                viewModel.setDestination(BrowserDestination.Browser)
                            }
                        )
                    }
                }

                // Omnibox Autocomplete Overlay
                if (isOmniboxFocused) {
                    OmniboxOverlay(
                        query = omniboxText,
                        activeTab = activeTab,
                        searchEngine = settings.searchEngine,
                        searchSuggestions = searchSuggestions,
                        historySuggestions = historySuggestions,
                        onQueryChange = { viewModel.onOmniboxTextChanged(it) },
                        onSubmit = { viewModel.submitInput(it) },
                        onVoiceSearch = { launchVoiceSearch() },
                        onLensSearch = {
                            viewModel.openGoogleLens()
                        },
                        onCopyUrl = { copyToClipboard(it) },
                        onShareUrl = { shareUrl(it) },
                        onDismiss = { viewModel.closeOmnibox() }
                    )
                }

                if (innerPadding.calculateTopPadding() < 0.dp) Unit
            }
        }

        // Modals & Bottom Sheets (24dp corners)
        if (showProfileDialog) {
            if (!isGuestMode && profileViewModel != null && effectiveProfile != null) {
                OfficialGmailProfileDialog(
                    profile = effectiveProfile,
                    syncedBookmarksState = syncedBookmarksState,
                    localBookmarksCount = bookmarks.size,
                    onDismiss = { showProfileDialog = false },
                    onCopyEmail = { email -> copyToClipboard(email, "Email copied") },
                    onToggleSync = { enabled ->
                        profileViewModel.setSyncEnabled(enabled, effectiveProfile.statusMessage)
                    },
                    onSaveStatusMessage = { msg ->
                        profileViewModel.updateStatusMessage(msg, effectiveProfile.syncEnabled)
                    },
                    onSyncBookmarksNow = {
                        profileViewModel.syncBookmarksToCloud(bookmarks)
                    },
                    onOpenGmail = {
                        viewModel.setDestination(BrowserDestination.Browser)
                        viewModel.loadUrlInTab(activeTab.id, "https://mail.google.com")
                    },
                    onOpenGoogleAccount = {
                        viewModel.setDestination(BrowserDestination.Browser)
                        viewModel.loadUrlInTab(activeTab.id, "https://myaccount.google.com")
                    },
                    onShowMessage = { msg -> viewModel.showMessage(msg) }
                )
            } else if (isGuestMode) {
                GuestProfileDialog(
                    onDismiss = { showProfileDialog = false },
                    onExitGuestMode = {
                        showProfileDialog = false
                        onExitGuestMode()
                    },
                    onShowMessage = { msg -> viewModel.showMessage(msg) }
                )
            }
        }

        if (showPageInfoSheet) {
            PageInfoBottomSheet(
                tab = activeTab,
                onDismiss = { showPageInfoSheet = false },
                onCopyUrl = { copyToClipboard(activeTab.url) },
                onAddToReadingList = { viewModel.saveCurrentPageToReadingList() },
                onToggleDesktopSite = { viewModel.toggleDesktopSite() },
                onSiteSettings = { viewModel.openSettingsSubPage("SITE_SETTINGS") }
            )
        }

        if (showClearDataDialog) {
            ClearBrowsingDataDialog(
                onDismiss = { showClearDataDialog = false },
                onConfirm = { hist, cookies, cache, hours ->
                    viewModel.clearBrowsingData(hist, cookies, cache, hours)
                }
            )
        }

        if (showAddShortcutDialog) {
            AddShortcutDialog(
                initialTitle = addShortcutInitialTitle,
                initialUrl = addShortcutInitialUrl,
                onDismiss = { showAddShortcutDialog = false },
                onAdd = { title, url -> viewModel.addShortcut(title, url) }
            )
        }

        if (showZoomDialog) {
            TextZoomDialog(
                currentZoom = settings.textZoomPercent,
                onZoomChange = { viewModel.setTextZoomPercent(it) },
                onDismiss = { showZoomDialog = false }
            )
        }

        readerContent?.let { content ->
            ReaderModeDialog(
                content = content,
                isReadingAloud = readAloudController.isSpeaking,
                onToggleReadAloud = {
                    if (readAloudController.isSpeaking) {
                        readAloudController.stop()
                    } else {
                        readAloudController.speak(content.title, content.paragraphs.joinToString("\n\n"))
                    }
                },
                onShare = { shareUrl(content.url, content.title) },
                onDismiss = { readerContent = null }
            )
        }

        contextMenuPayload?.let { payload ->
            WebContextMenuDialog(
                payload = payload,
                onOpenNewTab = { viewModel.openNewTab(url = it, isIncognito = activeTab.isIncognito) },
                onOpenIncognito = { viewModel.openNewTab(url = it, isIncognito = true) },
                onCopyLink = { copyToClipboard(it) },
                onShareLink = { shareUrl(it) },
                onDownloadImage = { url ->
                    val name = url.substringAfterLast('/').substringBefore('?').ifBlank { "image.jpg" }
                    viewModel.recordCustomDownload(name, url)
                },
                onSearchImageWithGoogle = { url ->
                    viewModel.openGoogleLens(imageUrl = url)
                },
                onDismiss = { viewModel.dismissContextMenu() }
            )
        }
    }
}

@Composable
private fun OfflineErrorCard(
    tab: BrowserTab,
    onRetry: () -> Unit,
    onPlayDino: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                val isRendererCrash = tab.errorMessage?.contains("Aw, Snap!") == true ||
                    tab.errorMessage?.contains("renderer", ignoreCase = true) == true
                Text(
                    text = if (isRendererCrash) "Aw, Snap!" else "This site can’t be reached",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = tab.errorMessage ?: "Check your internet connection and try again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onPlayDino,
                        shape = RoundedCornerShape(ChromeCornerRadius)
                    ) {
                        Text("Play Dino")
                    }
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(ChromeCornerRadius)
                    ) {
                        Text("Reload")
                    }
                }
            }
        }
    }
}
