package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.ActiveDownloadNotification
import com.example.browser.DownloadPhase
import com.example.data.local.DownloadEntity
import com.example.ui.components.AnimatedDownloadStatusBadge
import com.example.ui.components.extractCleanHost
import com.example.ui.theme.ChromeCornerRadius
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class DownloadCategory(val label: String) {
    ALL("All"),
    PAGES("Pages"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCUMENTS("Documents")
}

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    activeDownloads: Map<Long, ActiveDownloadNotification> = emptyMap(),
    onOpenUrl: (String) -> Unit,
    onShareDownload: (DownloadEntity) -> Unit = {},
    onCopyUrl: (String) -> Unit = {},
    onDeleteDownload: (Long) -> Unit,
    onClearDownloads: () -> Unit,
    onOpenDownloadSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DownloadCategory.ALL) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = searchQuery.isNotEmpty() || selectedCategory != DownloadCategory.ALL) {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        } else {
            selectedCategory = DownloadCategory.ALL
        }
    }

    val filteredDownloads = remember(downloads, searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        downloads.filter { item ->
            val matchesCategory = selectedCategory == DownloadCategory.ALL ||
                classifyDownload(item) == selectedCategory
            val matchesQuery = q.isEmpty() ||
                item.fileName.contains(q, ignoreCase = true) ||
                item.url.contains(q, ignoreCase = true) ||
                item.status.contains(q, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    val activeItems = remember(filteredDownloads, activeDownloads) {
        filteredDownloads.filter { item ->
            val live = activeDownloads[item.id]
            live?.phase == DownloadPhase.DOWNLOADING ||
                item.status.startsWith("Downloading", ignoreCase = true)
        }
    }

    val completedItems = remember(filteredDownloads, activeItems) {
        val activeIds = activeItems.map { it.id }.toSet()
        filteredDownloads.filterNot { it.id in activeIds }
    }

    val groupedCompleted = remember(completedItems) {
        completedItems.groupBy { formatDownloadDateGroup(it.createdAt) }
    }

    val totalBytes = remember(downloads) {
        downloads.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Chrome Downloads Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("downloads_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = stringResource(R.string.downloads),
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
                onClick = onOpenDownloadSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("downloads_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Download settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (downloads.isNotEmpty()) {
                IconButton(
                    onClick = { showClearAllDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("downloads_clear_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear all downloads",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Pill Search Bar
            item(key = "downloads_search_bar") {
                Surface(
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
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
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("downloads_search_input"),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search your downloads",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                innerTextField()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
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

            // Category Filter Chips
            item(key = "downloads_filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DownloadCategory.entries.forEach { category ->
                        val selected = selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = category },
                            label = {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            shape = RoundedCornerShape(ChromeCornerRadius),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("downloads_chip_${category.name.lowercase()}")
                        )
                    }
                }
            }

            // Summary Header Strip
            if (downloads.isNotEmpty()) {
                item(key = "downloads_summary") {
                    Surface(
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${downloads.size} downloaded item${if (downloads.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (totalBytes > 0L) {
                                        "Total size: ${formatDownloadSize(totalBytes)} • Device Downloads"
                                    } else {
                                        "Saved in device Downloads"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (activeItems.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(ChromeCornerRadius),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${activeItems.size} active",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State
            if (filteredDownloads.isEmpty()) {
                item(key = "downloads_empty") {
                    DownloadsEmptyCard(
                        hasAnyDownloads = downloads.isNotEmpty(),
                        onResetFilters = {
                            searchQuery = ""
                            selectedCategory = DownloadCategory.ALL
                        }
                    )
                }
            } else {
                // In-Progress Section
                if (activeItems.isNotEmpty()) {
                    item(key = "header_in_progress") {
                        ChromeSettingsSectionHeader("Downloading now")
                    }
                    itemsIndexed(
                        items = activeItems,
                        key = { _, item -> "active_${item.id}" }
                    ) { index, item ->
                        Column {
                            ActiveDownloadItemCard(
                                item = item,
                                live = activeDownloads[item.id],
                                shape = downloadSegmentedShape(index, activeItems.size),
                                onOpenUrl = { onOpenUrl(item.url) },
                                onDelete = { onDeleteDownload(item.id) }
                            )
                            if (index < activeItems.lastIndex) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                    item(key = "spacer_after_active") {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                // Completed Date Groups
                groupedCompleted.forEach { (dateLabel, groupItems) ->
                    item(key = "date_header_$dateLabel") {
                        ChromeSettingsSectionHeader(dateLabel)
                    }
                    itemsIndexed(
                        items = groupItems,
                        key = { _, item -> "done_${item.id}" }
                    ) { index, item ->
                        Column {
                            CompletedDownloadItemCard(
                                item = item,
                                shape = downloadSegmentedShape(index, groupItems.size),
                                onOpenUrl = { onOpenUrl(item.url) },
                                onShare = { onShareDownload(item) },
                                onCopyLink = { onCopyUrl(item.url) },
                                onDelete = { onDeleteDownload(item.id) }
                            )
                            if (index < groupItems.lastIndex) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                    item(key = "spacer_after_$dateLabel") {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            shape = RoundedCornerShape(ChromeCornerRadius),
            title = { Text("Clear download history?") },
            text = {
                Text("This clears all ${downloads.size} entries from Chroma’s Downloads list.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllDialog = false
                        onClearDownloads()
                    },
                    shape = RoundedCornerShape(ChromeCornerRadius)
                ) {
                    Text("Clear all")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ActiveDownloadItemCard(
    item: DownloadEntity,
    live: ActiveDownloadNotification?,
    shape: Shape,
    onOpenUrl: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = live?.progress ?: -1
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpenUrl)
            .testTag("download_active_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedDownloadStatusBadge(
                    phase = live?.phase ?: DownloadPhase.DOWNLOADING,
                    progress = progress
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val host = extractCleanHost(item.url).ifBlank { item.url }
                    val statusLabel = if (progress >= 0) "$progress% • $host" else "${item.status} • $host"
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove download",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (progress >= 0) {
                val animatedFraction by animateFloatAsState(
                    targetValue = (progress / 100f).coerceIn(0.05f, 1f),
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    label = "downloads_screen_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedFraction },
                    strokeCap = StrokeCap.Round,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                )
            } else {
                LinearProgressIndicator(
                    strokeCap = StrokeCap.Round,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                )
            }
        }
    }
}

@Composable
private fun CompletedDownloadItemCard(
    item: DownloadEntity,
    shape: Shape,
    onOpenUrl: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val category = remember(item.mimeType, item.fileName) { classifyDownload(item) }
    val (icon, badgeColor, iconTint) = downloadTypeVisuals(category)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpenUrl)
            .testTag("download_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = badgeColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val host = extractCleanHost(item.url).ifBlank { item.url }
                val sizePart = if (item.sizeBytes > 0L) formatDownloadSize(item.sizeBytes) else null
                val metaLine = listOfNotNull(sizePart, host, item.status.takeIf { it != "Completed" })
                    .joinToString(" • ")
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.status.equals("Failed", ignoreCase = true)) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("download_more_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More actions for ${item.fileName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(ChromeCornerRadius),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Open") },
                        leadingIcon = { Icon(Icons.Outlined.OpenInBrowser, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenUrl()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Copy link") },
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCopyLink()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadsEmptyCard(
    hasAnyDownloads: Boolean,
    onResetFilters: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(ChromeCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (hasAnyDownloads) Icons.Outlined.Search else Icons.Outlined.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Text(
                text = if (hasAnyDownloads) "No matching downloads" else "Files you download appear here",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (hasAnyDownloads) {
                    "Try a different search term or switch back to All."
                } else {
                    "Download images, documents, or save webpages offline from the browser menu."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            AnimatedVisibility(visible = hasAnyDownloads) {
                OutlinedButton(
                    onClick = onResetFilters,
                    shape = RoundedCornerShape(ChromeCornerRadius)
                ) {
                    Text("Show all downloads")
                }
            }
        }
    }
}

private fun downloadSegmentedShape(index: Int, total: Int): Shape {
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

private fun classifyDownload(item: DownloadEntity): DownloadCategory {
    val mime = item.mimeType.lowercase()
    val name = item.fileName.lowercase()
    return when {
        mime.startsWith("image/") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
            name.endsWith(".png") || name.endsWith(".webp") || name.endsWith(".gif") -> DownloadCategory.IMAGES
        mime == "multipart/related" || mime.contains("html") ||
            name.endsWith(".mht") || name.endsWith(".mhtml") || name.endsWith(".html") -> DownloadCategory.PAGES
        mime.startsWith("video/") || name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".webm") -> DownloadCategory.VIDEOS
        mime.startsWith("audio/") || name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".m4a") -> DownloadCategory.AUDIO
        mime.contains("pdf") || mime.contains("document") || mime.contains("zip") ||
            name.endsWith(".pdf") || name.endsWith(".doc") || name.endsWith(".docx") ||
            name.endsWith(".txt") || name.endsWith(".zip") -> DownloadCategory.DOCUMENTS
        else -> DownloadCategory.DOCUMENTS
    }
}

@Composable
private fun downloadTypeVisuals(category: DownloadCategory): Triple<ImageVector, Color, Color> {
    return when (category) {
        DownloadCategory.PAGES -> Triple(
            Icons.Outlined.Article,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        DownloadCategory.IMAGES -> Triple(
            Icons.Outlined.Image,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        DownloadCategory.VIDEOS -> Triple(
            Icons.Outlined.Movie,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        DownloadCategory.AUDIO -> Triple(
            Icons.Outlined.AudioFile,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        DownloadCategory.DOCUMENTS -> Triple(
            Icons.Outlined.Description,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        DownloadCategory.ALL -> Triple(
            Icons.Outlined.InsertDriveFile,
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatDownloadSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

private fun formatDownloadDateGroup(timestamp: Long): String {
    val cal = Calendar.getInstance()
    val todayYear = cal.get(Calendar.YEAR)
    val todayDay = cal.get(Calendar.DAY_OF_YEAR)

    val itemCal = Calendar.getInstance().apply { timeInMillis = timestamp }
    val itemYear = itemCal.get(Calendar.YEAR)
    val itemDay = itemCal.get(Calendar.DAY_OF_YEAR)

    return when {
        itemYear == todayYear && itemDay == todayDay -> "Today"
        itemYear == todayYear && itemDay == todayDay - 1 -> "Yesterday"
        else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(timestamp))
    }
}
