package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BrowserSettings
import com.example.data.local.SearchEngine
import com.example.data.local.ThemeMode
import com.example.data.remote.UserProfile
import com.example.ui.components.OfficialGoogleAvatar
import com.example.ui.theme.ChromeCornerRadius

enum class SettingsSubPage(val title: String) {
    MAIN("Settings"),
    GOOGLE_SERVICES("Google services"),
    SEARCH_ENGINE("Search engine"),
    ADDRESS_BAR("Address bar"),
    PRIVACY("Privacy and security"),
    SAFETY_CHECK("Safety check"),
    DEFAULT_BROWSER("Default browser"),
    AUTOFILL("Autofill and passwords"),
    TABS("Tabs and tab groups"),
    HOMEPAGE("Homepage"),
    NOTIFICATIONS("Notifications"),
    APPEARANCE("Appearance"),
    ACCESSIBILITY("Accessibility"),
    SITE_SETTINGS("Site settings"),
    LANGUAGES("Languages"),
    DOWNLOADS("Downloads"),
    ABOUT("About Chroma")
}

private data class ChromeSettingsRowModel(
    val page: SettingsSubPage,
    val title: String,
    val subtitle: String? = null,
    val keywords: String = ""
)

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onAddressBarAtBottomChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHomeButtonChange: (Boolean) -> Unit,
    onUseCustomHomepageChange: (Boolean) -> Unit,
    onCustomHomepageUrlChange: (String) -> Unit,
    onDefaultDesktopChange: (Boolean) -> Unit,
    onJavaScriptChange: (Boolean) -> Unit,
    onBlockPopupsChange: (Boolean) -> Unit,
    onDoNotTrackChange: (Boolean) -> Unit,
    onSafeBrowsingChange: (Boolean) -> Unit,
    onHttpsFirstChange: (Boolean) -> Unit,
    onThirdPartyCookiesChange: (Boolean) -> Unit,
    onForceEnableZoomChange: (Boolean) -> Unit,
    onPreferredLanguageChange: (String) -> Unit,
    onShowDiscoverChange: (Boolean) -> Unit,
    onTextZoomChange: (Int) -> Unit,
    onSavePasswordsAndAutofillChange: (Boolean) -> Unit,
    onSavePaymentMethodsChange: (Boolean) -> Unit,
    onSaveAddressesChange: (Boolean) -> Unit,
    onConfirmCloseAllTabsChange: (Boolean) -> Unit,
    onDiscoverNotificationsChange: (Boolean) -> Unit,
    onDownloadNotificationsChange: (Boolean) -> Unit,
    openTabCount: Int,
    closedTabCount: Int,
    onReopenLastClosedTab: () -> Unit,
    onOpenClearData: () -> Unit,
    onOpenDownloadsList: () -> Unit,
    onOpenDinoGame: () -> Unit,
    onBack: () -> Unit,
    userProfile: UserProfile? = null,
    isGuestMode: Boolean = false,
    onOpenProfile: () -> Unit = {},
    initialSubPageKey: String = "MAIN"
) {
    val resolvedInitial = remember(initialSubPageKey) {
        when (initialSubPageKey) {
            "THEME" -> SettingsSubPage.APPEARANCE
            else -> SettingsSubPage.entries.find { it.name == initialSubPageKey } ?: SettingsSubPage.MAIN
        }
    }
    var currentSubPage by remember(resolvedInitial) { mutableStateOf(resolvedInitial) }
    var searchQuery by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = currentSubPage != SettingsSubPage.MAIN || searchQuery.isNotEmpty()) {
        if (currentSubPage != SettingsSubPage.MAIN) {
            currentSubPage = SettingsSubPage.MAIN
        } else {
            searchQuery = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Google Chrome Settings Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (currentSubPage != SettingsSubPage.MAIN) {
                        currentSubPage = SettingsSubPage.MAIN
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = if (currentSubPage == SettingsSubPage.MAIN) {
                    stringResource(R.string.settings)
                } else {
                    currentSubPage.title
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )

            IconButton(
                onClick = { showHelpDialog = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_help_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = "Help & feedback",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (currentSubPage) {
            SettingsSubPage.MAIN -> ChromeSettingsMainList(
                settings = settings,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                userProfile = userProfile,
                isGuestMode = isGuestMode,
                onOpenProfile = onOpenProfile,
                onNavigate = { currentSubPage = it }
            )
            SettingsSubPage.GOOGLE_SERVICES -> GoogleServicesSubPage(
                settings = settings,
                userProfile = userProfile,
                isGuestMode = isGuestMode,
                onOpenProfile = onOpenProfile,
                onSafeBrowsingChange = onSafeBrowsingChange,
                onShowDiscoverChange = onShowDiscoverChange,
                onHttpsFirstChange = onHttpsFirstChange
            )
            SettingsSubPage.SEARCH_ENGINE -> SearchEngineSubPage(
                selected = settings.searchEngine,
                onSelect = onSearchEngineChange
            )
            SettingsSubPage.ADDRESS_BAR -> AddressBarSubPage(
                addressBarAtBottom = settings.addressBarAtBottom,
                onAddressBarAtBottomChange = onAddressBarAtBottomChange
            )
            SettingsSubPage.PRIVACY -> PrivacySubPage(
                settings = settings,
                onOpenClearData = onOpenClearData,
                onSafeBrowsingChange = onSafeBrowsingChange,
                onHttpsFirstChange = onHttpsFirstChange,
                onDoNotTrackChange = onDoNotTrackChange,
                onThirdPartyCookiesChange = onThirdPartyCookiesChange
            )
            SettingsSubPage.SAFETY_CHECK -> SafetyCheckSubPage(
                settings = settings,
                onSafeBrowsingChange = onSafeBrowsingChange,
                onHttpsFirstChange = onHttpsFirstChange,
                onBlockPopupsChange = onBlockPopupsChange
            )
            SettingsSubPage.DEFAULT_BROWSER -> DefaultBrowserSubPage()
            SettingsSubPage.AUTOFILL -> AutofillSubPage(
                settings = settings,
                onSavePasswordsAndAutofillChange = onSavePasswordsAndAutofillChange,
                onSavePaymentMethodsChange = onSavePaymentMethodsChange,
                onSaveAddressesChange = onSaveAddressesChange,
                onOpenClearData = onOpenClearData
            )
            SettingsSubPage.TABS -> TabsAndGroupsSubPage(
                settings = settings,
                openTabCount = openTabCount,
                closedTabCount = closedTabCount,
                onConfirmCloseAllTabsChange = onConfirmCloseAllTabsChange,
                onDefaultDesktopChange = onDefaultDesktopChange,
                onReopenLastClosedTab = onReopenLastClosedTab
            )
            SettingsSubPage.HOMEPAGE -> HomepageSubPage(
                settings = settings,
                onHomeButtonChange = onHomeButtonChange,
                onUseCustomHomepageChange = onUseCustomHomepageChange,
                onCustomHomepageUrlChange = onCustomHomepageUrlChange
            )
            SettingsSubPage.NOTIFICATIONS -> NotificationsSubPage(
                settings = settings,
                onDiscoverNotificationsChange = onDiscoverNotificationsChange,
                onDownloadNotificationsChange = onDownloadNotificationsChange
            )
            SettingsSubPage.APPEARANCE -> AppearanceSubPage(
                settings = settings,
                onThemeModeChange = onThemeModeChange,
                onHomeButtonChange = onHomeButtonChange,
                onShowDiscoverChange = onShowDiscoverChange
            )
            SettingsSubPage.ACCESSIBILITY -> AccessibilitySubPage(
                settings = settings,
                onTextZoomChange = onTextZoomChange,
                onForceEnableZoomChange = onForceEnableZoomChange
            )
            SettingsSubPage.SITE_SETTINGS -> SiteSettingsSubPage(
                settings = settings,
                onThirdPartyCookiesChange = onThirdPartyCookiesChange,
                onJavaScriptChange = onJavaScriptChange,
                onBlockPopupsChange = onBlockPopupsChange,
                onDefaultDesktopChange = onDefaultDesktopChange
            )
            SettingsSubPage.LANGUAGES -> LanguagesSubPage(
                selectedCode = settings.preferredLanguageCode,
                onSelectLanguage = onPreferredLanguageChange
            )
            SettingsSubPage.DOWNLOADS -> DownloadsSettingsSubPage(
                onOpenDownloadsList = onOpenDownloadsList
            )
            SettingsSubPage.ABOUT -> AboutChromaSubPage(safeBrowsingEnabled = settings.safeBrowsing)
        }
    }

    if (showHelpDialog) {
        SettingsHelpDialog(
            onOpenSafetyCheck = { currentSubPage = SettingsSubPage.SAFETY_CHECK },
            onOpenAbout = { currentSubPage = SettingsSubPage.ABOUT },
            onOpenDino = onOpenDinoGame,
            onDismiss = { showHelpDialog = false }
        )
    }
}

@Composable
private fun ChromeSettingsMainList(
    settings: BrowserSettings,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    userProfile: UserProfile?,
    isGuestMode: Boolean,
    onOpenProfile: () -> Unit,
    onNavigate: (SettingsSubPage) -> Unit
) {
    val q = searchQuery.trim()
    fun matches(title: String, subtitle: String?, keywords: String = ""): Boolean {
        return q.isEmpty() ||
            title.contains(q, ignoreCase = true) ||
            (subtitle?.contains(q, ignoreCase = true) == true) ||
            keywords.contains(q, ignoreCase = true)
    }

    val profileTitle = when {
        userProfile != null -> userProfile.displayName.ifBlank { "Google Account" }
        isGuestMode -> "Guest mode"
        else -> "Sign in to Chroma"
    }
    val profileSubtitle = when {
        userProfile != null -> userProfile.email.ifBlank { "Signed in with Google" }
        isGuestMode -> "Browsing locally • Tap to sign in with Google"
        else -> "Sync bookmarks and personalize Chrome"
    }
    val showAccountRow = matches(
        title = profileTitle,
        subtitle = profileSubtitle,
        keywords = "profile account gmail google sign in sync"
    )
    val showGoogleServicesRow = matches(
        title = "Google services",
        subtitle = null,
        keywords = "safe browsing discover feed sync https"
    )

    val basicsItems = listOf(
        ChromeSettingsRowModel(
            page = SettingsSubPage.SEARCH_ENGINE,
            title = "Search engine",
            subtitle = settings.searchEngine.displayName,
            keywords = "google bing duckduckgo yahoo ecosia"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.ADDRESS_BAR,
            title = "Address bar",
            subtitle = if (settings.addressBarAtBottom) "Bottom" else "Top",
            keywords = "omnibox toolbar position top bottom"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.PRIVACY,
            title = "Privacy and security",
            keywords = "clear browsing data history cookies safe browsing https do not track"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.SAFETY_CHECK,
            title = "Safety check",
            keywords = "security check updates safe browsing passwords"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.DEFAULT_BROWSER,
            title = "Default browser",
            keywords = "default app links open"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.AUTOFILL,
            title = "Autofill and passwords",
            keywords = "passwords payment cards addresses forms"
        )
    ).filter { matches(it.title, it.subtitle, it.keywords) }

    val advancedItems = listOf(
        ChromeSettingsRowModel(
            page = SettingsSubPage.TABS,
            title = "Tabs and tab groups",
            keywords = "tabs groups close confirm desktop reopen"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.HOMEPAGE,
            title = "Homepage",
            subtitle = if (settings.homeButtonEnabled) "On" else "Off",
            keywords = "home button url start page"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.NOTIFICATIONS,
            title = "Notifications",
            keywords = "alerts discover downloads channels"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.APPEARANCE,
            title = "Appearance",
            keywords = "theme dark light system discover toolbar"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.ACCESSIBILITY,
            title = "Accessibility",
            keywords = "text scaling zoom font size force enable"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.SITE_SETTINGS,
            title = "Site settings",
            keywords = "cookies javascript popups desktop permissions"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.LANGUAGES,
            title = "Languages",
            keywords = "translate reading english spanish"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.DOWNLOADS,
            title = "Downloads",
            keywords = "folder storage files location"
        ),
        ChromeSettingsRowModel(
            page = SettingsSubPage.ABOUT,
            title = "About Chroma",
            keywords = "version chrome chromium webview android"
        )
    ).filter { matches(it.title, it.subtitle, it.keywords) }

    val youAndGoogleCount = (if (showAccountRow) 1 else 0) + (if (showGoogleServicesRow) 1 else 0)
    val hasAnyResults = youAndGoogleCount > 0 || basicsItems.isNotEmpty() || advancedItems.isNotEmpty()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Chrome's Signature Always-Visible Pill Search Bar
        item(key = "settings_search_pill") {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .height(50.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_search_input"),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search settings",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!hasAnyResults) {
            item(key = "no_results") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No settings found for \"$q\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (youAndGoogleCount > 0) {
            item(key = "header_you_and_google") {
                ChromeSettingsSectionHeader("You and Google")
            }
            item(key = "group_you_and_google") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (showAccountRow) {
                        val shape = segmentedCardShape(
                            index = 0,
                            total = youAndGoogleCount
                        )
                        Surface(
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .clickable {
                                    if (userProfile != null || isGuestMode) {
                                        onOpenProfile()
                                    } else {
                                        onNavigate(SettingsSubPage.GOOGLE_SERVICES)
                                    }
                                }
                                .testTag("settings_profile_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 76.dp)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (userProfile != null) {
                                    OfficialGoogleAvatar(
                                        photoUrl = userProfile.photoUrl,
                                        displayName = userProfile.displayName,
                                        email = userProfile.email,
                                        size = 46.dp,
                                        showVerifiedBadge = false,
                                        isVerified = userProfile.emailVerified
                                    )
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.PersonOutline,
                                                contentDescription = "Guest profile",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profileTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = profileSubtitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (showGoogleServicesRow) {
                        val idx = if (showAccountRow) 1 else 0
                        val shape = segmentedCardShape(index = idx, total = youAndGoogleCount)
                        Surface(
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .clickable { onNavigate(SettingsSubPage.GOOGLE_SERVICES) }
                                .testTag("settings_google_services_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 66.dp)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "G",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "Google services",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        if (basicsItems.isNotEmpty()) {
            item(key = "header_basics") {
                ChromeSettingsSectionHeader("Basics")
            }
            item(key = "group_basics") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    basicsItems.forEachIndexed { index, item ->
                        ChromeSegmentedTextRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            shape = segmentedCardShape(index = index, total = basicsItems.size),
                            testTag = "settings_row_${item.page.name.lowercase()}",
                            onClick = { onNavigate(item.page) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        if (advancedItems.isNotEmpty()) {
            item(key = "header_advanced") {
                ChromeSettingsSectionHeader("Advanced")
            }
            item(key = "group_advanced") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    advancedItems.forEachIndexed { index, item ->
                        ChromeSegmentedTextRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            shape = segmentedCardShape(index = index, total = advancedItems.size),
                            testTag = "settings_row_${item.page.name.lowercase()}",
                            onClick = { onNavigate(item.page) }
                        )
                    }
                }
            }
        }
    }
}

private fun segmentedCardShape(index: Int, total: Int): Shape {
    val outer = ChromeCornerRadius
    val inner = 6.dp
    return when {
        total <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner
        )
        index == total - 1 -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer
        )
        else -> RoundedCornerShape(inner)
    }
}

@Composable
internal fun ChromeSettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)
    )
}

@Composable
internal fun ChromeSettingsRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
        thickness = 0.8.dp,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
}

@Composable
private fun ChromeSegmentedTextRow(
    title: String,
    subtitle: String?,
    shape: Shape,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (subtitle != null) 70.dp else 60.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
