package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.BrowserTab
import com.example.data.remote.UserProfile
import com.example.ui.theme.ChromeCornerRadius

@Composable
fun ChromeOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    activeTab: BrowserTab,
    tabCount: Int,
    hasIncognitoTabs: Boolean,
    canReopenClosedTab: Boolean,
    lastClosedTabTitle: String?,
    isBookmarked: Boolean,
    textZoomPercent: Int,
    isDarkTheme: Boolean,
    isReadingAloud: Boolean,
    userProfile: UserProfile?,
    isGuestMode: Boolean,
    onForwardClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onDownloadPage: () -> Unit,
    onPageInfoClick: () -> Unit,
    onReloadStopClick: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onReopenClosedTab: () -> Unit,
    onDuplicateTab: () -> Unit,
    onCloseCurrentTab: () -> Unit,
    onCloseIncognitoTabs: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenClearBrowsingData: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenRecentTabs: () -> Unit,
    onOpenReadingList: () -> Unit,
    onShareClick: () -> Unit,
    onCopyLinkClick: () -> Unit,
    onAddToReadingListClick: () -> Unit,
    onFindInPageClick: () -> Unit,
    onTranslateClick: () -> Unit,
    onToggleReadAloud: () -> Unit,
    onOpenReaderView: () -> Unit,
    onPrintPageClick: () -> Unit,
    onAddShortcutClick: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onOpenZoomDialog: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenSiteSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDinoGame: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val isWebPage = !activeTab.isNewTabPage && !activeTab.isDinoGame

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(ChromeCornerRadius),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        modifier = Modifier
            .widthIn(min = 286.dp, max = 312.dp)
            .testTag("overflow_menu")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Google Chrome's Signature Pinned Top Action Strip
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OverflowTopIcon(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        description = "Forward",
                        enabled = activeTab.canGoForward,
                        testTag = "overflow_action_forward",
                        onClick = {
                            onDismissRequest()
                            onForwardClick()
                        }
                    )
                    OverflowTopIcon(
                        icon = if (isBookmarked) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                        description = "Bookmark",
                        enabled = isWebPage,
                        tintActive = isBookmarked,
                        testTag = "overflow_action_bookmark",
                        onClick = {
                            onDismissRequest()
                            onBookmarkToggle()
                        }
                    )
                    OverflowTopIcon(
                        icon = Icons.Outlined.Download,
                        description = "Download page",
                        enabled = isWebPage,
                        testTag = "overflow_action_download",
                        onClick = {
                            onDismissRequest()
                            onDownloadPage()
                        }
                    )
                    OverflowTopIcon(
                        icon = Icons.Outlined.Info,
                        description = "Page info",
                        enabled = !activeTab.isNewTabPage,
                        testTag = "overflow_action_info",
                        onClick = {
                            onDismissRequest()
                            onPageInfoClick()
                        }
                    )
                    OverflowTopIcon(
                        icon = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Outlined.Refresh,
                        description = if (activeTab.isLoading) "Stop" else "Reload",
                        enabled = isWebPage,
                        testTag = "overflow_action_reload",
                        onClick = {
                            onDismissRequest()
                            onReloadStopClick()
                        }
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(top = 4.dp)
            )

            Column(
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            ) {
                // Tab & Window Actions
                ChromeMenuItem(
                    icon = Icons.Outlined.AddBox,
                    title = "New tab",
                    testTag = "menu_new_tab",
                    onClick = { onDismissRequest(); onNewTab() }
                )
                ChromeMenuItem(
                    icon = Icons.Outlined.VisibilityOff,
                    title = "New Incognito tab",
                    testTag = "menu_new_incognito",
                    onClick = { onDismissRequest(); onNewIncognitoTab() }
                )
                if (canReopenClosedTab) {
                    ChromeMenuItem(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        title = "Reopen closed tab",
                        subtitle = lastClosedTabTitle?.takeIf { it.isNotBlank() },
                        testTag = "menu_reopen_closed_tab",
                        onClick = { onDismissRequest(); onReopenClosedTab() }
                    )
                }
                if (isWebPage) {
                    ChromeMenuItem(
                        icon = Icons.Outlined.Tab,
                        title = "Duplicate tab",
                        testTag = "menu_duplicate_tab",
                        onClick = { onDismissRequest(); onDuplicateTab() }
                    )
                }
                if (hasIncognitoTabs) {
                    ChromeMenuItem(
                        icon = Icons.Outlined.VisibilityOff,
                        title = "Close all Incognito tabs",
                        testTag = "menu_close_incognito_tabs",
                        onClick = { onDismissRequest(); onCloseIncognitoTabs() }
                    )
                }
                if (tabCount > 1) {
                    ChromeMenuItem(
                        icon = Icons.Rounded.Close,
                        title = "Close current tab",
                        testTag = "menu_close_current_tab",
                        onClick = { onDismissRequest(); onCloseCurrentTab() }
                    )
                }

                MenuSectionDivider()

                // Browser Collections & History
                ChromeMenuItem(
                    icon = Icons.Outlined.History,
                    title = "History",
                    testTag = "menu_history",
                    onClick = { onDismissRequest(); onOpenHistory() }
                )
                ChromeMenuItem(
                    icon = Icons.Outlined.DeleteSweep,
                    title = "Delete browsing data",
                    testTag = "menu_delete_data",
                    onClick = { onDismissRequest(); onOpenClearBrowsingData() }
                )
                ChromeMenuItem(
                    icon = Icons.Outlined.Download,
                    title = "Downloads",
                    testTag = "menu_downloads",
                    onClick = { onDismissRequest(); onOpenDownloads() }
                )
                ChromeMenuItem(
                    icon = Icons.Outlined.Bookmarks,
                    title = "Bookmarks",
                    testTag = "menu_bookmarks",
                    onClick = { onDismissRequest(); onOpenBookmarks() }
                )
                ChromeMenuItem(
                    icon = Icons.Rounded.Devices,
                    title = "Recent tabs",
                    testTag = "menu_recent_tabs",
                    onClick = { onDismissRequest(); onOpenRecentTabs() }
                )
                ChromeMenuItem(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = "Reading list",
                    testTag = "menu_reading_list",
                    onClick = { onDismissRequest(); onOpenReadingList() }
                )

                MenuSectionDivider()

                // Page Tools (Webpages)
                if (isWebPage) {
                    ChromeMenuItem(
                        icon = Icons.Outlined.Share,
                        title = "Share...",
                        testTag = "menu_share",
                        onClick = { onDismissRequest(); onShareClick() }
                    )
                    ChromeMenuItem(
                        icon = Icons.Outlined.ContentCopy,
                        title = "Copy link",
                        testTag = "menu_copy_link",
                        onClick = { onDismissRequest(); onCopyLinkClick() }
                    )
                    ChromeMenuItem(
                        icon = Icons.Outlined.BookmarkAdd,
                        title = "Add to Reading list",
                        testTag = "menu_add_reading_list",
                        onClick = { onDismissRequest(); onAddToReadingListClick() }
                    )
                    ChromeMenuItem(
                        icon = Icons.Outlined.FindInPage,
                        title = "Find in page",
                        testTag = "menu_find_in_page",
                        onClick = { onDismissRequest(); onFindInPageClick() }
                    )
                    ChromeMenuItem(
                        icon = Icons.Outlined.Translate,
                        title = "Translate...",
                        testTag = "menu_translate",
                        onClick = { onDismissRequest(); onTranslateClick() }
                    )
                    ChromeMenuItem(
                        icon = if (isReadingAloud) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                        title = if (isReadingAloud) "Stop listening" else "Listen to this page",
                        iconTint = if (isReadingAloud) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        trailingBadge = if (isReadingAloud) "Playing" else null,
                        testTag = "menu_listen_page",
                        onClick = { onDismissRequest(); onToggleReadAloud() }
                    )
                    ChromeMenuItem(
                        icon = Icons.Outlined.Article,
                        title = "Simplified view",
                        testTag = "menu_reader_view",
                        onClick = { onDismissRequest(); onOpenReaderView() }
                    )
                    ChromeMenuItem(
                        icon = Icons.Outlined.Print,
                        title = "Print / Save as PDF",
                        testTag = "menu_print_pdf",
                        onClick = { onDismissRequest(); onPrintPageClick() }
                    )
                    ChromeMenuItem(
                        icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                        title = "Add to main screen",
                        testTag = "menu_add_shortcut",
                        onClick = { onDismissRequest(); onAddShortcutClick() }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(ChromeCornerRadius))
                            .clickable {
                                onDismissRequest()
                                onToggleDesktopSite()
                            }
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("menu_desktop_site"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DesktopWindows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Desktop site",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = activeTab.isDesktopSite,
                            onCheckedChange = {
                                onDismissRequest()
                                onToggleDesktopSite()
                            }
                        )
                    }

                    ChromeMenuItem(
                        icon = Icons.Outlined.ZoomIn,
                        title = "Zoom",
                        trailingBadge = "$textZoomPercent%",
                        testTag = "menu_zoom",
                        onClick = { onDismissRequest(); onOpenZoomDialog() }
                    )

                    MenuSectionDivider()
                }

                // Quick Appearance & Settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(ChromeCornerRadius))
                        .clickable {
                            onDismissRequest()
                            onToggleDarkTheme()
                        }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("menu_dark_theme"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Dark theme",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = {
                            onDismissRequest()
                            onToggleDarkTheme()
                        }
                    )
                }

                ChromeMenuItem(
                    icon = Icons.Outlined.Tune,
                    title = "Site settings",
                    testTag = "menu_site_settings",
                    onClick = { onDismissRequest(); onOpenSiteSettings() }
                )
                ChromeMenuItem(
                    icon = Icons.Outlined.Settings,
                    title = "Settings",
                    testTag = "menu_settings",
                    onClick = { onDismissRequest(); onOpenSettings() }
                )
                ChromeMenuItem(
                    icon = Icons.Rounded.SportsEsports,
                    title = "Dino Runner",
                    testTag = "menu_dino",
                    onClick = { onDismissRequest(); onOpenDinoGame() }
                )
                ChromeMenuItem(
                    icon = Icons.Outlined.Info,
                    title = "About Chroma",
                    testTag = "menu_about",
                    onClick = { onDismissRequest(); onOpenAbout() }
                )

                if (userProfile != null || isGuestMode) {
                    MenuSectionDivider()
                    if (userProfile != null) {
                        Surface(
                            shape = RoundedCornerShape(ChromeCornerRadius),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(ChromeCornerRadius))
                                .clickable {
                                    onDismissRequest()
                                    onOpenProfile()
                                }
                                .testTag("overflow_profile_row")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OfficialGoogleAvatar(
                                    photoUrl = userProfile.photoUrl,
                                    displayName = userProfile.displayName,
                                    email = userProfile.email,
                                    size = 32.dp,
                                    showVerifiedBadge = true,
                                    isVerified = userProfile.emailVerified
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userProfile.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = userProfile.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(ChromeCornerRadius),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(ChromeCornerRadius))
                                .clickable {
                                    onDismissRequest()
                                    onOpenProfile()
                                }
                                .testTag("overflow_guest_row")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = "Guest mode",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Guest mode",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap to sign in with Google",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuSectionDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun OverflowTopIcon(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    tintActive: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = when {
                !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                tintActive -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun ChromeMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingBadge: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(ChromeCornerRadius))
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!trailingBadge.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
