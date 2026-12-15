package com.example.browser

import android.graphics.Bitmap
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New tab",
    val url: String = "",
    val isIncognito: Boolean = false,
    val isNewTabPage: Boolean = true,
    val isDinoGame: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopSite: Boolean = false,
    val isSecure: Boolean = true,
    val sslIssuer: String? = null,
    val errorMessage: String? = null,
    val faviconBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null
)

data class ClosedTabRecord(
    val title: String,
    val url: String,
    val isIncognito: Boolean,
    val closedAt: Long = System.currentTimeMillis()
)

sealed class BrowserDestination {
    data object Browser : BrowserDestination()
    data object TabSwitcher : BrowserDestination()
    data object Bookmarks : BrowserDestination()
    data object History : BrowserDestination()
    data object Downloads : BrowserDestination()
    data object ReadingList : BrowserDestination()
    data object RecentTabs : BrowserDestination()
    data object Settings : BrowserDestination()
    data object GoogleLens : BrowserDestination()
}

data class ContextMenuPayload(
    val url: String,
    val isImage: Boolean = false,
    val title: String = "",
    val imageUrl: String? = null
)

data class DiscoverArticle(
    val id: String,
    val title: String,
    val source: String,
    val timeAgo: String,
    val url: String,
    val imageUrl: String?
)

sealed class DiscoverFeedUiState {
    data object Loading : DiscoverFeedUiState()
    data class Success(val articles: List<DiscoverArticle>) : DiscoverFeedUiState()
    data class Error(val message: String) : DiscoverFeedUiState()
}

data class ReaderPageContent(
    val title: String,
    val url: String,
    val paragraphs: List<String>
)

enum class DownloadPhase {
    DOWNLOADING,
    COMPLETED,
    FAILED
}

data class ActiveDownloadNotification(
    val id: Long,
    val systemDownloadId: Long? = null,
    val fileName: String,
    val url: String,
    val progress: Int = 0, // 0..100, -1 for indeterminate
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val phase: DownloadPhase = DownloadPhase.DOWNLOADING,
    val localPath: String? = null
)
