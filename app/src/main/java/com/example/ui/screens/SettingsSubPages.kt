package com.example.ui.screens

import android.os.Build
import android.webkit.WebView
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Feed
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Https
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BrowserLanguage
import com.example.data.local.BrowserSettings
import com.example.data.local.SearchEngine
import com.example.data.local.ThemeMode
import com.example.data.remote.UserProfile
import com.example.ui.components.OfficialGoogleAvatar
import com.example.ui.theme.ChromeCornerRadius
import kotlin.math.roundToInt

@Composable
fun GoogleServicesSubPage(
    settings: BrowserSettings,
    userProfile: UserProfile?,
    isGuestMode: Boolean,
    onOpenProfile: () -> Unit,
    onSafeBrowsingChange: (Boolean) -> Unit,
    onShowDiscoverChange: (Boolean) -> Unit,
    onHttpsFirstChange: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    if (userProfile != null || isGuestMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .clickable(onClick = onOpenProfile)
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (userProfile != null) {
                                OfficialGoogleAvatar(
                                    photoUrl = userProfile.photoUrl,
                                    displayName = userProfile.displayName,
                                    email = userProfile.email,
                                    size = 40.dp,
                                    showVerifiedBadge = true,
                                    isVerified = userProfile.emailVerified
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.PersonOutline,
                                            contentDescription = "Guest mode",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (userProfile != null) {
                                        "Signed in as ${userProfile.displayName.ifBlank { userProfile.email }}"
                                    } else {
                                        "Guest mode"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (userProfile != null) {
                                        "Manage Google Account & Chrome Sync"
                                    } else {
                                        "Sign in with Google to sync bookmarks"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ManageAccounts,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        ChromeSettingsRowDivider()
                    }

                    SubPageToggleRow(
                        icon = Icons.Outlined.Security,
                        title = "Safe Browsing",
                        subtitle = "Protects you and your device from dangerous sites",
                        checked = settings.safeBrowsing,
                        onCheckedChange = onSafeBrowsingChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Feed,
                        title = "Discover feed",
                        subtitle = "Show personalized stories on the New Tab page",
                        checked = settings.showDiscoverFeed,
                        onCheckedChange = onShowDiscoverChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Https,
                        title = "Always use secure connections",
                        subtitle = "Upgrade navigations to HTTPS whenever possible",
                        checked = settings.httpsFirstMode,
                        onCheckedChange = onHttpsFirstChange
                    )
                }
            }
        }
    }
}

@Composable
fun SearchEngineSubPage(
    selected: SearchEngine,
    onSelect: (SearchEngine) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Search engine used in the address bar")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SearchEngine.entries.forEachIndexed { index, engine ->
                        if (index > 0) {
                            ChromeSettingsRowDivider()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clip(RoundedCornerShape(ChromeCornerRadius))
                                .clickable { onSelect(engine) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected == engine,
                                onClick = { onSelect(engine) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = engine.displayName,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = engine.domainLabel,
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

@Composable
fun HomepageSubPage(
    settings: BrowserSettings,
    onHomeButtonChange: (Boolean) -> Unit,
    onUseCustomHomepageChange: (Boolean) -> Unit,
    onCustomHomepageUrlChange: (String) -> Unit
) {
    var draftUrl by remember(settings.customHomepageUrl) { mutableStateOf(settings.customHomepageUrl) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = if (settings.homeButtonEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable { onHomeButtonChange(!settings.homeButtonEnabled) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (settings.homeButtonEnabled) "On" else "Off",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (settings.homeButtonEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.homeButtonEnabled,
                        onCheckedChange = onHomeButtonChange
                    )
                }
            }
        }

        if (settings.homeButtonEnabled) {
            item {
                ChromeSettingsSectionHeader("Open this page")
            }
            item {
                Surface(
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(ChromeCornerRadius))
                                .clickable { onUseCustomHomepageChange(false) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !settings.useCustomHomepage,
                                onClick = { onUseCustomHomepageChange(false) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Chrome’s homepage", style = MaterialTheme.typography.bodyLarge)
                        }

                        ChromeSettingsRowDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(ChromeCornerRadius))
                                .clickable { onUseCustomHomepageChange(true) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.useCustomHomepage,
                                onClick = { onUseCustomHomepageChange(true) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Enter custom web address", style = MaterialTheme.typography.bodyLarge)
                        }

                        if (settings.useCustomHomepage) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = draftUrl,
                                    onValueChange = { draftUrl = it },
                                    singleLine = true,
                                    label = { Text("Custom URL") },
                                    shape = RoundedCornerShape(ChromeCornerRadius),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onCustomHomepageUrlChange(draftUrl.trim()) },
                                    shape = RoundedCornerShape(ChromeCornerRadius),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Save")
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
fun AppearanceSubPage(
    settings: BrowserSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHomeButtonChange: (Boolean) -> Unit,
    onShowDiscoverChange: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Theme")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        if (index > 0) {
                            ChromeSettingsRowDivider()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(ChromeCornerRadius))
                                .clickable { onThemeModeChange(mode) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(mode.displayName, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
        item {
            ChromeSettingsSectionHeader("Toolbar & New Tab")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SubPageToggleRow(
                        icon = Icons.Outlined.Public,
                        title = "Show Home button",
                        subtitle = "Display the Home button beside the address bar",
                        checked = settings.homeButtonEnabled,
                        onCheckedChange = onHomeButtonChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Feed,
                        title = "Discover feed",
                        subtitle = "Show curated articles on the New Tab page",
                        checked = settings.showDiscoverFeed,
                        onCheckedChange = onShowDiscoverChange
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacySubPage(
    settings: BrowserSettings,
    onOpenClearData: () -> Unit,
    onSafeBrowsingChange: (Boolean) -> Unit,
    onHttpsFirstChange: (Boolean) -> Unit,
    onDoNotTrackChange: (Boolean) -> Unit,
    onThirdPartyCookiesChange: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Privacy")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(ChromeCornerRadius))
                            .clickable(onClick = onOpenClearData)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("privacy_clear_browsing_data"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Delete browsing data",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Clear history, cookies, site data, and cache",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = "Send a 'Do Not Track' request",
                        subtitle = "Include DNT preference with browsing traffic",
                        checked = settings.doNotTrack,
                        onCheckedChange = onDoNotTrackChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Cookie,
                        title = "Allow third-party cookies",
                        subtitle = "Off blocks cross-site cookies in normal tabs",
                        checked = settings.allowThirdPartyCookies,
                        onCheckedChange = onThirdPartyCookiesChange
                    )
                }
            }
        }

        item {
            ChromeSettingsSectionHeader("Security")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SubPageToggleRow(
                        icon = Icons.Outlined.Security,
                        title = "Safe Browsing",
                        subtitle = if (settings.safeBrowsing) {
                            "Standard protection is on"
                        } else {
                            "No protection (not recommended)"
                        },
                        checked = settings.safeBrowsing,
                        onCheckedChange = onSafeBrowsingChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Https,
                        title = "Always use secure connections",
                        subtitle = "Upgrade navigations to HTTPS automatically",
                        checked = settings.httpsFirstMode,
                        onCheckedChange = onHttpsFirstChange
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadsSettingsSubPage(
    onOpenDownloadsList: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Download location")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("Download location", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Device Downloads folder",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenDownloadsList,
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Open Downloads")
                    }
                }
            }
        }
    }
}

@Composable
fun LanguagesSubPage(
    selectedCode: String,
    onSelectLanguage: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Preferred translate & reading language")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    BrowserLanguage.entries.forEachIndexed { index, lang ->
                        if (index > 0) {
                            ChromeSettingsRowDivider()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(ChromeCornerRadius))
                                .clickable { onSelectLanguage(lang.code) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedCode == lang.code,
                                onClick = { onSelectLanguage(lang.code) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(lang.displayName, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccessibilitySubPage(
    settings: BrowserSettings,
    onTextZoomChange: (Int) -> Unit,
    onForceEnableZoomChange: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Text scaling (${settings.textZoomPercent}%)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Slider(
                        value = settings.textZoomPercent.toFloat(),
                        onValueChange = { onTextZoomChange((it / 5f).roundToInt() * 5) },
                        valueRange = 50f..200f
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Drag the slider until you can read this comfortably. Text should look at least this big after double-tapping on a paragraph.",
                            fontSize = (14f * settings.textZoomPercent / 100f).sp,
                            lineHeight = (20f * settings.textZoomPercent / 100f).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                SubPageToggleRow(
                    icon = Icons.Outlined.ZoomIn,
                    title = "Force enable zoom",
                    subtitle = "Override a website’s request to prevent zooming in",
                    checked = settings.forceEnableZoom,
                    onCheckedChange = onForceEnableZoomChange
                )
            }
        }
    }
}

@Composable
fun SiteSettingsSubPage(
    settings: BrowserSettings,
    onThirdPartyCookiesChange: (Boolean) -> Unit,
    onJavaScriptChange: (Boolean) -> Unit,
    onBlockPopupsChange: (Boolean) -> Unit,
    onDefaultDesktopChange: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Content & permissions")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SubPageToggleRow(
                        icon = Icons.Outlined.Cookie,
                        title = "Third-party cookies",
                        subtitle = if (settings.allowThirdPartyCookies) "Allowed" else "Blocked",
                        checked = settings.allowThirdPartyCookies,
                        onCheckedChange = onThirdPartyCookiesChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Code,
                        title = "JavaScript",
                        subtitle = if (settings.javaScriptEnabled) "Allowed (recommended)" else "Blocked",
                        checked = settings.javaScriptEnabled,
                        onCheckedChange = onJavaScriptChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Block,
                        title = "Pop-ups and redirects",
                        subtitle = if (settings.blockPopups) "Blocked (recommended)" else "Allowed",
                        checked = settings.blockPopups,
                        onCheckedChange = onBlockPopupsChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.DesktopWindows,
                        title = "Desktop site",
                        subtitle = if (settings.defaultDesktopSite) "On by default" else "Mobile view by default",
                        checked = settings.defaultDesktopSite,
                        onCheckedChange = onDefaultDesktopChange
                    )
                }
            }
        }
    }
}

@Composable
fun AboutChromaSubPage(safeBrowsingEnabled: Boolean = true) {
    val context = LocalContext.current
    val webViewVersion = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.getCurrentWebViewPackage()?.versionName ?: "System WebView"
        } else {
            "System WebView"
        }
    }
    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        }.getOrDefault("1.0")
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Chroma Browser",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Chromium-powered mobile browser",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    AboutInfoItem(
                        icon = Icons.Outlined.Info,
                        label = "Application version",
                        value = "Chroma $appVersion"
                    )
                    ChromeSettingsRowDivider()
                    AboutInfoItem(
                        icon = Icons.Outlined.Code,
                        label = "WebView engine",
                        value = "Chromium $webViewVersion"
                    )
                    ChromeSettingsRowDivider()
                    AboutInfoItem(
                        icon = Icons.Outlined.Security,
                        label = "Safe Browsing protection",
                        value = if (safeBrowsingEnabled) "Standard protection active" else "Disabled",
                        iconTint = if (safeBrowsingEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    ChromeSettingsRowDivider()
                    AboutInfoItem(
                        icon = Icons.Outlined.Info,
                        label = "Operating system",
                        value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutInfoItem(
    icon: ImageVector,
    label: String,
    value: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun SubPageToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(ChromeCornerRadius))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
