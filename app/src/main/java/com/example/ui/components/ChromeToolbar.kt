package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.BrowserTab
import com.example.data.remote.UserProfile
import com.example.ui.theme.ChromeCornerRadius
import java.net.URI

@Composable
fun ChromeToolbar(
    activeTab: BrowserTab,
    tabCount: Int,
    hasIncognitoTabs: Boolean = false,
    canReopenClosedTab: Boolean = false,
    lastClosedTabTitle: String? = null,
    showHomeButton: Boolean,
    isBookmarked: Boolean,
    textZoomPercent: Int = 100,
    isDarkTheme: Boolean = false,
    isReadingAloud: Boolean = false,
    activeDownloadProgress: Int? = null,
    isFindInPageActive: Boolean,
    findQuery: String,
    findMatchActive: Int,
    findMatchTotal: Int,
    onHomeClick: () -> Unit,
    onOmniboxClick: () -> Unit,
    onPageInfoClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onTabSwitcherClick: () -> Unit,
    onBackClick: () -> Unit,
    onForwardClick: () -> Unit,
    onReloadStopClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onDownloadPage: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onReopenClosedTab: () -> Unit = {},
    onDuplicateTab: () -> Unit = {},
    onCloseCurrentTab: () -> Unit = {},
    onCloseIncognitoTabs: () -> Unit = {},
    onOpenBookmarks: () -> Unit,
    onOpenRecentTabs: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenReadingList: () -> Unit,
    onShareClick: () -> Unit,
    onCopyLinkClick: () -> Unit = {},
    onAddToReadingListClick: () -> Unit = {},
    onFindInPageClick: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCloseFindInPage: () -> Unit,
    onTranslateClick: () -> Unit,
    onToggleReadAloud: () -> Unit = {},
    onOpenReaderView: () -> Unit = {},
    onPrintPageClick: () -> Unit = {},
    onAddShortcutClick: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onOpenZoomDialog: () -> Unit,
    onToggleDarkTheme: () -> Unit = {},
    onOpenSiteSettings: () -> Unit = {},
    onOpenDinoGame: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit = {},
    onOpenClearBrowsingData: () -> Unit = {},
    userProfile: UserProfile? = null,
    isGuestMode: Boolean = false,
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (isFindInPageActive) {
            FindInPageBar(
                query = findQuery,
                activeMatch = findMatchActive,
                totalMatches = findMatchTotal,
                onQueryChange = onFindQueryChange,
                onFindPrev = { onFindNext(false) },
                onFindNext = { onFindNext(true) },
                onClose = onCloseFindInPage
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showHomeButton) {
                    IconButton(
                        onClick = onHomeClick,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("toolbar_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = "Home",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 24dp Rounded Pill Omnibox
                Surface(
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(ChromeCornerRadius))
                        .clickable { onOmniboxClick() }
                        .testTag("toolbar_omnibox")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (activeTab.isNewTabPage || activeTab.isDinoGame) {
                                    onOmniboxClick()
                                } else {
                                    onPageInfoClick()
                                }
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("toolbar_security_icon")
                        ) {
                            val icon = when {
                                activeTab.isIncognito -> Icons.Outlined.VisibilityOff
                                activeTab.isNewTabPage -> Icons.Outlined.Search
                                activeTab.isDinoGame -> Icons.Rounded.SportsEsports
                                activeTab.isSecure -> Icons.Outlined.Lock
                                else -> Icons.Outlined.WarningAmber
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = "Page security info",
                                tint = if (!activeTab.isNewTabPage && !activeTab.isSecure && !activeTab.isIncognito) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        val displayHost = remember(activeTab.url, activeTab.isNewTabPage, activeTab.isDinoGame) {
                            when {
                                activeTab.isNewTabPage -> "Search or type URL"
                                activeTab.isDinoGame -> "chrome://dino"
                                else -> extractCleanHost(activeTab.url)
                            }
                        }

                        Text(
                            text = displayHost,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            color = if (activeTab.isNewTabPage) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (activeTab.isNewTabPage) {
                            IconButton(
                                onClick = onVoiceClick,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toolbar_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Voice search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (!activeTab.isDinoGame) {
                            IconButton(
                                onClick = onReloadStopClick,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toolbar_reload_button")
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Outlined.Refresh,
                                    contentDescription = if (activeTab.isLoading) "Stop loading" else "Reload page",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                AnimatedVisibility(visible = activeDownloadProgress != null) {
                    ToolbarDownloadProgressIndicator(
                        progress = activeDownloadProgress ?: -1,
                        onClick = onOpenDownloads
                    )
                }

                // Tab Switcher Badge Button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(ChromeCornerRadius))
                        .clickable { onTabSwitcherClick() }
                        .testTag("toolbar_tabs_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tabCount > 99) ":D" else tabCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (tabCount > 9) 10.sp else 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Overflow 3-dots Menu
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("toolbar_overflow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    ChromeOverflowMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        activeTab = activeTab,
                        tabCount = tabCount,
                        hasIncognitoTabs = hasIncognitoTabs,
                        canReopenClosedTab = canReopenClosedTab,
                        lastClosedTabTitle = lastClosedTabTitle,
                        isBookmarked = isBookmarked,
                        textZoomPercent = textZoomPercent,
                        isDarkTheme = isDarkTheme,
                        isReadingAloud = isReadingAloud,
                        userProfile = userProfile,
                        isGuestMode = isGuestMode,
                        onForwardClick = onForwardClick,
                        onBookmarkToggle = onBookmarkToggle,
                        onDownloadPage = onDownloadPage,
                        onPageInfoClick = onPageInfoClick,
                        onReloadStopClick = onReloadStopClick,
                        onNewTab = onNewTab,
                        onNewIncognitoTab = onNewIncognitoTab,
                        onReopenClosedTab = onReopenClosedTab,
                        onDuplicateTab = onDuplicateTab,
                        onCloseCurrentTab = onCloseCurrentTab,
                        onCloseIncognitoTabs = onCloseIncognitoTabs,
                        onOpenHistory = onOpenHistory,
                        onOpenClearBrowsingData = onOpenClearBrowsingData,
                        onOpenDownloads = onOpenDownloads,
                        onOpenBookmarks = onOpenBookmarks,
                        onOpenRecentTabs = onOpenRecentTabs,
                        onOpenReadingList = onOpenReadingList,
                        onShareClick = onShareClick,
                        onCopyLinkClick = onCopyLinkClick,
                        onAddToReadingListClick = onAddToReadingListClick,
                        onFindInPageClick = onFindInPageClick,
                        onTranslateClick = onTranslateClick,
                        onToggleReadAloud = onToggleReadAloud,
                        onOpenReaderView = onOpenReaderView,
                        onPrintPageClick = onPrintPageClick,
                        onAddShortcutClick = onAddShortcutClick,
                        onToggleDesktopSite = onToggleDesktopSite,
                        onOpenZoomDialog = onOpenZoomDialog,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onOpenSiteSettings = onOpenSiteSettings,
                        onOpenSettings = onOpenSettings,
                        onOpenDinoGame = onOpenDinoGame,
                        onOpenAbout = onOpenAbout,
                        onOpenProfile = onOpenProfile
                    )
                }
            }
        }

        AnimatedVisibility(visible = activeTab.isLoading && !activeTab.isNewTabPage) {
            LinearProgressIndicator(
                progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    activeMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("find_in_page_input"),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = "Find in page",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                )
                if (query.isNotEmpty()) {
                    Text(
                        text = "$activeMatch/$totalMatches",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
        IconButton(onClick = onFindPrev, modifier = Modifier.size(42.dp)) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
        }
        IconButton(onClick = onFindNext, modifier = Modifier.size(42.dp)) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
        }
        IconButton(onClick = onClose, modifier = Modifier.size(42.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close find in page")
        }
    }
}

fun extractCleanHost(url: String): String {
    if (url.isBlank()) return ""
    return runCatching {
        val host = URI(url).host
        if (!host.isNullOrBlank()) host.removePrefix("www.") else url
    }.getOrDefault(url)
}
