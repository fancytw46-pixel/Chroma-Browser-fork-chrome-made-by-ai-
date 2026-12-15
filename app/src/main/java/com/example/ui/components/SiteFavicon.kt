package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import java.net.URLEncoder

@Composable
fun SiteFavicon(
    url: String,
    title: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    fallbackColor: Color = Color(0xFF4285F4),
    cachedBitmap: Bitmap? = null
) {
    val context = LocalContext.current

    if (url.startsWith("chrome://dino")) {
        Icon(
            imageVector = Icons.Rounded.SportsEsports,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = modifier.size(size)
        )
        return
    }

    if (cachedBitmap != null) {
        Image(
            bitmap = cachedBitmap.asImageBitmap(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
        )
        return
    }

    val faviconRequestUrl = remember(url) {
        buildFaviconUrl(url)
    }

    if (faviconRequestUrl == null) {
        MonogramFallback(
            title = title,
            color = fallbackColor,
            size = size,
            modifier = modifier
        )
        return
    }

    val request = remember(faviconRequestUrl) {
        ImageRequest.Builder(context)
            .data(faviconRequestUrl)
            .crossfade(true)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = title,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp)),
        loading = {
            MonogramFallback(
                title = title,
                color = fallbackColor,
                size = size
            )
        },
        error = {
            MonogramFallback(
                title = title,
                color = fallbackColor,
                size = size
            )
        }
    )
}

@Composable
private fun MonogramFallback(
    title: String,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title.trim().firstOrNull()?.uppercase() ?: "W",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier
        )
    }
}

fun buildFaviconUrl(siteUrl: String): String? {
    if (siteUrl.isBlank() || siteUrl.startsWith("chrome://") || siteUrl.startsWith("about:")) {
        return null
    }
    return runCatching {
        val normalized = if (siteUrl.startsWith("http://") || siteUrl.startsWith("https://")) {
            siteUrl
        } else {
            "https://$siteUrl"
        }
        val encoded = URLEncoder.encode(normalized, "UTF-8")
        "https://www.google.com/s2/favicons?sz=128&domain_url=$encoded"
    }.getOrNull()
}
