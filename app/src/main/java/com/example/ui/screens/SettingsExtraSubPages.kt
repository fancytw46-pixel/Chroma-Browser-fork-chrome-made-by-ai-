package com.example.ui.screens

import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Feed
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Https
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.BrowserSettings
import com.example.ui.theme.ChromeCornerRadius

@Composable
fun AddressBarSubPage(
    addressBarAtBottom: Boolean,
    onAddressBarAtBottomChange: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Address bar position")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    AddressBarOptionRow(
                        icon = Icons.Outlined.VerticalAlignTop,
                        title = "Top",
                        subtitle = "Classic position at the top of the screen",
                        selected = !addressBarAtBottom,
                        testTag = "address_bar_top",
                        onClick = { onAddressBarAtBottomChange(false) }
                    )
                    ChromeSettingsRowDivider()
                    AddressBarOptionRow(
                        icon = Icons.Outlined.VerticalAlignBottom,
                        title = "Bottom",
                        subtitle = "Easy one-handed reach near the bottom",
                        selected = addressBarAtBottom,
                        testTag = "address_bar_bottom",
                        onClick = { onAddressBarAtBottomChange(true) }
                    )
                }
            }
        }
        item {
            ChromeSettingsSectionHeader("Preview")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!addressBarAtBottom) {
                        PreviewAddressBarPill()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (addressBarAtBottom) "Page content above" else "Page content below",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (addressBarAtBottom) {
                        PreviewAddressBarPill()
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewAddressBarPill() {
    Surface(
        shape = RoundedCornerShape(ChromeCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Search or type URL",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddressBarOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(ChromeCornerRadius))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SafetyCheckSubPage(
    settings: BrowserSettings,
    onSafeBrowsingChange: (Boolean) -> Unit,
    onHttpsFirstChange: (Boolean) -> Unit,
    onBlockPopupsChange: (Boolean) -> Unit
) {
    val webViewVersion = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.getCurrentWebViewPackage()?.versionName ?: "System WebView"
        } else {
            "System WebView"
        }
    }
    var lastCheckedAt by remember { mutableStateOf("Just now") }
    var checkCount by remember { mutableStateOf(1) }

    val issueCount = listOf(
        !settings.safeBrowsing,
        !settings.httpsFirstMode,
        !settings.blockPopups
    ).count { it }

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
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (issueCount == 0) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (issueCount == 0) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (issueCount == 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (issueCount == 0) "No safety issues found" else "$issueCount recommendation(s) found",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "Checked: $lastCheckedAt (#$checkCount)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            checkCount += 1
                            lastCheckedAt = "Checked moments ago"
                        },
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("safety_check_run_button")
                    ) {
                        Text("Check now")
                    }
                }
            }
        }

        item {
            ChromeSettingsSectionHeader("Security checks")
        }

        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SafetyCheckItemRow(
                        icon = Icons.Outlined.Shield,
                        title = "Browser engine",
                        subtitle = "Chromium WebView $webViewVersion is active",
                        isHealthy = true
                    )
                    ChromeSettingsRowDivider()
                    SafetyCheckItemRow(
                        icon = Icons.Outlined.Security,
                        title = "Safe Browsing",
                        subtitle = if (settings.safeBrowsing) {
                            "Standard protection is active"
                        } else {
                            "Off — tap Turn on to guard against dangerous sites"
                        },
                        isHealthy = settings.safeBrowsing,
                        actionLabel = if (!settings.safeBrowsing) "Turn on" else null,
                        onAction = { onSafeBrowsingChange(true) }
                    )
                    ChromeSettingsRowDivider()
                    SafetyCheckItemRow(
                        icon = Icons.Outlined.Https,
                        title = "Always use secure connections",
                        subtitle = if (settings.httpsFirstMode) {
                            "HTTPS-First mode is enabled"
                        } else {
                            "Recommended — automatically upgrade sites to HTTPS"
                        },
                        isHealthy = settings.httpsFirstMode,
                        actionLabel = if (!settings.httpsFirstMode) "Turn on" else null,
                        onAction = { onHttpsFirstChange(true) }
                    )
                    ChromeSettingsRowDivider()
                    SafetyCheckItemRow(
                        icon = Icons.Outlined.Security,
                        title = "Pop-ups and redirects",
                        subtitle = if (settings.blockPopups) {
                            "Intrusive pop-ups are blocked"
                        } else {
                            "Pop-ups are currently allowed"
                        },
                        isHealthy = settings.blockPopups,
                        actionLabel = if (!settings.blockPopups) "Block" else null,
                        onAction = { onBlockPopupsChange(true) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SafetyCheckItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isHealthy: Boolean,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isHealthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (actionLabel != null) {
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun DefaultBrowserSubPage() {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(false) }

    fun refreshDefaultStatus() {
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
        val resolved = context.packageManager.resolveActivity(browserIntent, PackageManager.MATCH_DEFAULT_ONLY)
        isDefault = resolved?.activityInfo?.packageName == context.packageName
    }

    LaunchedEffect(Unit) {
        refreshDefaultStatus()
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshDefaultStatus()
    }

    fun openDefaultAppsSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
            ) {
                runCatching {
                    roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_BROWSER))
                    return
                }
            }
        }
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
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
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDefault) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = if (isDefault) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDefault) {
                                    "Chroma is your default browser"
                                } else {
                                    "Make Chroma your default browser"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isDefault) {
                                    "Web links from other apps open automatically in Chroma."
                                } else {
                                    "Open links from emails, messages, and other apps right in Chroma."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { openDefaultAppsSettings() },
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("set_default_browser_button")
                    ) {
                        Text(if (isDefault) "Manage default apps" else "Set as default browser")
                    }
                }
            }
        }
    }
}

@Composable
fun AutofillSubPage(
    settings: BrowserSettings,
    onSavePasswordsAndAutofillChange: (Boolean) -> Unit,
    onSavePaymentMethodsChange: (Boolean) -> Unit,
    onSaveAddressesChange: (Boolean) -> Unit,
    onOpenClearData: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Autofill & credentials")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SubPageToggleRow(
                        icon = Icons.Outlined.Key,
                        title = "Passwords & web forms",
                        subtitle = "Offer to save and autofill sign-in form data",
                        checked = settings.savePasswordsAndAutofill,
                        onCheckedChange = onSavePasswordsAndAutofillChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.CreditCard,
                        title = "Payment methods",
                        subtitle = "Save and fill payment details securely on device",
                        checked = settings.savePaymentMethods,
                        onCheckedChange = onSavePaymentMethodsChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.LocationOn,
                        title = "Addresses and more",
                        subtitle = "Save and fill shipping addresses, phone numbers, and emails",
                        checked = settings.saveAddresses,
                        onCheckedChange = onSaveAddressesChange
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(ChromeCornerRadius))
                        .clickable(onClick = onOpenClearData)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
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
                        Text("Clear browsing & autofill data", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Remove cookies, site storage, and cached form data",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TabsAndGroupsSubPage(
    settings: BrowserSettings,
    openTabCount: Int,
    closedTabCount: Int,
    onConfirmCloseAllTabsChange: (Boolean) -> Unit,
    onDefaultDesktopChange: (Boolean) -> Unit,
    onReopenLastClosedTab: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ChromeSettingsSectionHeader("Tab behavior")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SubPageToggleRow(
                        icon = Icons.Outlined.Tab,
                        title = "Confirm before closing all tabs",
                        subtitle = "Show a confirmation dialog when closing multiple tabs at once",
                        checked = settings.confirmCloseAllTabs,
                        onCheckedChange = onConfirmCloseAllTabsChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.DesktopWindows,
                        title = "Open new tabs in desktop view",
                        subtitle = "Request desktop layouts automatically for newly opened tabs",
                        checked = settings.defaultDesktopSite,
                        onCheckedChange = onDefaultDesktopChange
                    )
                }
            }
        }

        item {
            ChromeSettingsSectionHeader("Current session")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "$openTabCount open tab(s) • $closedTabCount recently closed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (closedTabCount > 0) {
                        OutlinedButton(
                            onClick = onReopenLastClosedTab,
                            shape = RoundedCornerShape(ChromeCornerRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reopen last closed tab")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsSubPage(
    settings: BrowserSettings,
    onDiscoverNotificationsChange: (Boolean) -> Unit,
    onDownloadNotificationsChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val systemEnabled = remember {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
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
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (systemEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (systemEnabled) "System notifications allowed" else "System notifications blocked",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Configure Android notification channels for Chroma",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                } else {
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                }
                                context.startActivity(intent)
                            }
                        },
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Android notification settings")
                    }
                }
            }
        }

        item {
            ChromeSettingsSectionHeader("Browser categories")
        }
        item {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SubPageToggleRow(
                        icon = Icons.Outlined.Feed,
                        title = "Discover story updates",
                        subtitle = "Highlights from topics you follow",
                        checked = settings.discoverNotificationsEnabled,
                        onCheckedChange = onDiscoverNotificationsChange
                    )
                    ChromeSettingsRowDivider()
                    SubPageToggleRow(
                        icon = Icons.Outlined.Download,
                        title = "Downloads",
                        subtitle = "Show progress and completion alerts for saved files",
                        checked = settings.downloadNotificationsEnabled,
                        onCheckedChange = onDownloadNotificationsChange
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsHelpDialog(
    onOpenSafetyCheck: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDino: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ChromeCornerRadius),
        title = {
            Text("Help & feedback")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick tips for Chroma Browser:",
                    style = MaterialTheme.typography.titleSmall
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("• Switch Address bar between Top and Bottom anytime.", style = MaterialTheme.typography.bodySmall)
                        Text("• Use New Incognito tab for private browsing without saving history.", style = MaterialTheme.typography.bodySmall)
                        Text("• Run Safety check to review Safe Browsing & HTTPS-First status.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSafetyCheck()
                    },
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Run Safety check")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenDino()
                    },
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play Dino Runner")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenAbout()
                    },
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("About Chroma")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
