package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.ActiveDownloadNotification
import com.example.browser.DownloadPhase
import com.example.ui.theme.ChromeCornerRadius
import java.util.Locale

@Composable
fun DownloadNotificationBanner(
    download: ActiveDownloadNotification?,
    fromBottom: Boolean = false,
    onOpenDownloads: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = download != null,
        enter = slideInVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { if (fromBottom) it else -it }
        ) + expandVertically() + fadeIn(tween(220)),
        exit = slideOutVertically(
            animationSpec = tween(220),
            targetOffsetY = { if (fromBottom) it else -it }
        ) + shrinkVertically() + fadeOut(tween(180)),
        modifier = modifier
    ) {
        if (download != null) {
            Surface(
                shape = RoundedCornerShape(ChromeCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(ChromeCornerRadius))
                    .clickable(onClick = onOpenDownloads)
                    .testTag("download_notification_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedDownloadStatusBadge(
                        phase = download.phase,
                        progress = download.progress
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = download.fileName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = formatDownloadSubtitle(download),
                            style = MaterialTheme.typography.bodySmall,
                            color = when (download.phase) {
                                DownloadPhase.FAILED -> MaterialTheme.colorScheme.error
                                DownloadPhase.COMPLETED -> MaterialTheme.colorScheme.primary
                                DownloadPhase.DOWNLOADING -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        AnimatedVisibility(visible = download.phase == DownloadPhase.DOWNLOADING) {
                            Column {
                                Spacer(modifier = Modifier.height(2.dp))
                                if (download.progress >= 0) {
                                    val animatedFraction by animateFloatAsState(
                                        targetValue = (download.progress / 100f).coerceIn(0.04f, 1f),
                                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                                        label = "download_bar_progress"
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

                    Spacer(modifier = Modifier.width(4.dp))

                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenDownloads()
                        },
                        modifier = Modifier.testTag("download_banner_view_button")
                    ) {
                        Text(
                            text = if (download.phase == DownloadPhase.COMPLETED) "Open" else "Details",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("download_banner_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss download notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedDownloadStatusBadge(
    phase: DownloadPhase,
    progress: Int,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = phase,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
        label = "download_badge_phase",
        modifier = modifier
    ) { targetPhase ->
        when (targetPhase) {
            DownloadPhase.DOWNLOADING -> {
                val infiniteTransition = rememberInfiniteTransition(label = "download_arrow_loop")
                val arrowOffset by infiniteTransition.animateFloat(
                    initialValue = -3.5f,
                    targetValue = 3.5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(650, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "arrow_bounce"
                )
                val arrowAlpha by infiniteTransition.animateFloat(
                    initialValue = 0.65f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(650, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "arrow_alpha"
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (progress >= 0) {
                            val animatedRing by animateFloatAsState(
                                targetValue = (progress / 100f).coerceIn(0.05f, 1f),
                                animationSpec = tween(250),
                                label = "download_ring"
                            )
                            CircularProgressIndicator(
                                progress = { animatedRing },
                                strokeWidth = 2.6.dp,
                                strokeCap = StrokeCap.Round,
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                modifier = Modifier.size(36.dp)
                            )
                        } else {
                            CircularProgressIndicator(
                                strokeWidth = 2.6.dp,
                                strokeCap = StrokeCap.Round,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Downloading",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    translationY = arrowOffset.dp.toPx()
                                    alpha = arrowAlpha
                                }
                        )
                    }
                }
            }

            DownloadPhase.COMPLETED -> {
                val popScale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "completed_pop"
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(42.dp)
                        .graphicsLayer {
                            scaleX = popScale
                            scaleY = popScale
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Download complete",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            DownloadPhase.FAILED -> {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = "Download failed",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToolbarDownloadProgressIndicator(
    progress: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "toolbar_dl_anim")
    val arrowBounce by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "toolbar_arrow_bounce"
    )

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(ChromeCornerRadius))
            .clickable(onClick = onClick)
            .testTag("toolbar_active_download_indicator"),
        contentAlignment = Alignment.Center
    ) {
        if (progress >= 0) {
            val animatedPct by animateFloatAsState(
                targetValue = (progress / 100f).coerceIn(0.08f, 1f),
                animationSpec = tween(240),
                label = "toolbar_dl_ring"
            )
            CircularProgressIndicator(
                progress = { animatedPct },
                strokeWidth = 2.4.dp,
                strokeCap = StrokeCap.Round,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(26.dp)
            )
        } else {
            CircularProgressIndicator(
                strokeWidth = 2.4.dp,
                strokeCap = StrokeCap.Round,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.ArrowDownward,
            contentDescription = "Active download",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer {
                    translationY = arrowBounce.dp.toPx()
                }
        )
    }
}

private fun formatDownloadSubtitle(download: ActiveDownloadNotification): String {
    return when (download.phase) {
        DownloadPhase.DOWNLOADING -> {
            val pctText = if (download.progress >= 0) "${download.progress}%" else null
            val bytesText = if (download.totalBytes > 0L) {
                "${formatBytes(download.bytesDownloaded)} / ${formatBytes(download.totalBytes)}"
            } else if (download.bytesDownloaded > 0L) {
                formatBytes(download.bytesDownloaded)
            } else {
                null
            }
            listOfNotNull("Downloading", pctText, bytesText).joinToString(" • ")
        }
        DownloadPhase.COMPLETED -> {
            val sizeText = if (download.totalBytes > 0L) formatBytes(download.totalBytes) else null
            listOfNotNull("Download complete", sizeText).joinToString(" • ")
        }
        DownloadPhase.FAILED -> "Download failed"
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}
