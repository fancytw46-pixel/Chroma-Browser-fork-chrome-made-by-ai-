package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.BrowserTab
import com.example.browser.ContextMenuPayload
import com.example.ui.theme.ChromeCornerRadius
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageInfoBottomSheet(
    tab: BrowserTab,
    onDismiss: () -> Unit,
    onCopyUrl: () -> Unit,
    onAddToReadingList: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onSiteSettings: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = ChromeCornerRadius, topEnd = ChromeCornerRadius),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (tab.isSecure) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = if (tab.isSecure) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (tab.isSecure) stringResource(R.string.page_info_secure) else stringResource(R.string.page_info_not_secure),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (!tab.sslIssuer.isNullOrBlank()) {
                            Text(
                                text = "Certificate: ${tab.sslIssuer}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onCopyUrl) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy URL")
                    }
                }
            }

            Text(
                text = tab.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            SheetActionRow(
                icon = Icons.Outlined.MenuBook,
                label = "Add to Reading list",
                onClick = {
                    onAddToReadingList()
                    onDismiss()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.DesktopWindows,
                label = if (tab.isDesktopSite) "Switch to Mobile site" else "Switch to Desktop site",
                onClick = {
                    onToggleDesktopSite()
                    onDismiss()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.BookmarkAdd,
                label = "Site & privacy settings",
                onClick = {
                    onDismiss()
                    onSiteSettings()
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(ChromeCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ChromeCornerRadius))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun ClearBrowsingDataDialog(
    onDismiss: () -> Unit,
    onConfirm: (clearHistory: Boolean, clearCookies: Boolean, clearCache: Boolean, timeRangeHours: Int?) -> Unit
) {
    var clearHistory by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }
    var selectedRangeIndex by remember { mutableIntStateOf(2) } // 0 = 1h, 1 = 24h, 2 = All time

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ChromeCornerRadius),
        title = { Text("Clear browsing data") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Last hour", "24 hours", "All time").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedRangeIndex == idx,
                            onClick = { selectedRangeIndex = idx },
                            label = { Text(label) },
                            shape = RoundedCornerShape(ChromeCornerRadius)
                        )
                    }
                }
                DataCheckboxRow("Browsing history", clearHistory) { clearHistory = it }
                DataCheckboxRow("Cookies and site data", clearCookies) { clearCookies = it }
                DataCheckboxRow("Cached images and files", clearCache) { clearCache = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hours = when (selectedRangeIndex) {
                        0 -> 1
                        1 -> 24
                        else -> null
                    }
                    onConfirm(clearHistory, clearCookies, clearCache, hours)
                    onDismiss()
                },
                shape = RoundedCornerShape(ChromeCornerRadius)
            ) {
                Text("Clear data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DataCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ChromeCornerRadius))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun AddShortcutDialog(
    initialTitle: String = "",
    initialUrl: String = "",
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ChromeCornerRadius),
        title = { Text("Add shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(ChromeCornerRadius)
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(ChromeCornerRadius)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        onAdd(title, url)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(ChromeCornerRadius)
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun TextZoomDialog(
    currentZoom: Int,
    onZoomChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ChromeCornerRadius),
        title = { Text("Page zoom ($currentZoom%)") },
        text = {
            Column {
                Slider(
                    value = currentZoom.toFloat(),
                    onValueChange = { onZoomChange((it / 5f).roundToInt() * 5) },
                    valueRange = 50f..200f
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(ChromeCornerRadius)) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = { onZoomChange(100) }) { Text("Reset") }
        }
    )
}

@Composable
fun WebContextMenuDialog(
    payload: ContextMenuPayload,
    onOpenNewTab: (String) -> Unit,
    onOpenIncognito: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onShareLink: (String) -> Unit,
    onDownloadImage: (String) -> Unit,
    onSearchImageWithGoogle: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ChromeCornerRadius),
        title = {
            Text(
                text = payload.url,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetActionRow(Icons.Rounded.Add, "Open in new tab") {
                    onOpenNewTab(payload.url)
                    onDismiss()
                }
                SheetActionRow(Icons.Outlined.VisibilityOff, "Open in Incognito tab") {
                    onOpenIncognito(payload.url)
                    onDismiss()
                }
                SheetActionRow(Icons.Outlined.ContentCopy, "Copy link address") {
                    onCopyLink(payload.url)
                    onDismiss()
                }
                SheetActionRow(Icons.Outlined.Share, "Share link") {
                    onShareLink(payload.url)
                    onDismiss()
                }
                val resolvedImageUrl = payload.imageUrl ?: payload.url.takeIf { payload.isImage }
                if (!resolvedImageUrl.isNullOrBlank()) {
                    SheetActionRow(Icons.Outlined.PhotoCamera, "Search image with Google") {
                        onSearchImageWithGoogle(resolvedImageUrl)
                        onDismiss()
                    }
                    SheetActionRow(Icons.Outlined.Download, "Download image") {
                        onDownloadImage(resolvedImageUrl)
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
