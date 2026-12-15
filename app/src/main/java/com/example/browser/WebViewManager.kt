package com.example.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.BrowserSettings

class WebViewManager(
    private val context: Context,
    private val onPageStarted: (tabId: String, url: String) -> Unit,
    private val onPageFinished: (tabId: String, url: String, title: String, canBack: Boolean, canForward: Boolean, isSecure: Boolean, sslIssuer: String?, preview: Bitmap?) -> Unit,
    private val onProgressChanged: (tabId: String, progress: Int) -> Unit,
    private val onTitleReceived: (tabId: String, title: String) -> Unit,
    private val onIconReceived: (tabId: String, icon: Bitmap?) -> Unit,
    private val onPageError: (tabId: String, errorDescription: String) -> Unit,
    private val onOpenNewTabUrl: (url: String, isIncognito: Boolean) -> Unit,
    private val onInternalRoute: (tabId: String, route: String) -> Unit,
    private val onDownloadRequested: (fileName: String, url: String, mimeType: String, contentLength: Long, systemDownloadId: Long?) -> Unit,
    private val onFindResult: (tabId: String, activeOrdinal: Int, totalMatches: Int) -> Unit,
    private val onFileChooser: (ValueCallback<Array<Uri>>?) -> Unit,
    private val onLongPressContext: (ContextMenuPayload) -> Unit,
    private val onRendererCrashed: (tabId: String, didCrash: Boolean) -> Unit
) {
    private val webViews = mutableMapOf<String, WebView>()
    @Volatile
    private var downloadNotificationsEnabled: Boolean = true

    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(
        tabId: String,
        isIncognito: Boolean,
        isDesktopSite: Boolean,
        settings: BrowserSettings
    ): WebView {
        webViews[tabId]?.let { existing ->
            applySettings(existing, isIncognito, isDesktopSite, settings)
            return existing
        }

        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setOnLongClickListener {
                val result = hitTestResult
                val extra = result.extra
                if (!extra.isNullOrBlank()) {
                    when (result.type) {
                        WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                            onLongPressContext(ContextMenuPayload(url = extra, isImage = false))
                            true
                        }
                        WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                            val handler = android.os.Handler(android.os.Looper.getMainLooper()) { msg ->
                                val src = msg.data?.getString("src")?.takeIf { it.isNotBlank() }
                                val href = msg.data?.getString("url")?.takeIf { it.isNotBlank() } ?: extra
                                onLongPressContext(
                                    ContextMenuPayload(
                                        url = href,
                                        isImage = src != null,
                                        imageUrl = src
                                    )
                                )
                                true
                            }
                            val msg = handler.obtainMessage()
                            requestFocusNodeHref(msg)
                            true
                        }
                        WebView.HitTestResult.IMAGE_TYPE -> {
                            onLongPressContext(
                                ContextMenuPayload(url = extra, isImage = true, imageUrl = extra)
                            )
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        }
        applySettings(webView, isIncognito, isDesktopSite, settings)
        configureClients(webView, tabId, isIncognito)
        webViews[tabId] = webView
        return webView
    }

    fun getWebView(tabId: String): WebView? = webViews[tabId]

    @SuppressLint("SetJavaScriptEnabled")
    fun applySettings(
        webView: WebView,
        isIncognito: Boolean,
        isDesktopSite: Boolean,
        settings: BrowserSettings
    ) {
        downloadNotificationsEnabled = settings.downloadNotificationsEnabled
        val defaultUa = WebSettings.getDefaultUserAgent(context)
        webView.settings.apply {
            javaScriptEnabled = settings.javaScriptEnabled
            domStorageEnabled = !isIncognito
            databaseEnabled = !isIncognito
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            javaScriptCanOpenWindowsAutomatically = !settings.blockPopups
            setSupportMultipleWindows(true)
            textZoom = settings.textZoomPercent
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = settings.safeBrowsing
            } else {
                @Suppress("DEPRECATION")
                saveFormData = !isIncognito && settings.savePasswordsAndAutofill
            }
            userAgentString = if (isDesktopSite) DESKTOP_USER_AGENT else defaultUa
            cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(
            webView,
            !isIncognito && settings.allowThirdPartyCookies
        )
    }

    private fun configureClients(webView: WebView, tabId: String, isIncognito: Boolean) {
        webView.setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                val displayActive = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
                onFindResult(tabId, displayActive, numberOfMatches)
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
            val downloadId = enqueueSystemDownload(
                url = url,
                userAgent = userAgent,
                mimetype = mimetype,
                fileName = fileName,
                showSystemNotification = downloadNotificationsEnabled
            )
            onDownloadRequested(
                fileName,
                url,
                mimetype ?: "application/octet-stream",
                contentLength,
                downloadId
            )
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val urlString = uri.toString()
                if (urlString.startsWith("chrome://")) {
                    onInternalRoute(tabId, urlString)
                    return true
                }
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme == "http" || scheme == "https" || scheme == "about" || scheme == "data") {
                    return false
                }
                // External schemes like mailto:, tel:, intent:
                return runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                }.getOrDefault(true)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank()) {
                    onPageStarted(tabId, url)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val currentUrl = url ?: view?.url ?: ""
                val title = view?.title?.takeIf { it.isNotBlank() } ?: currentUrl
                val cert = view?.certificate
                val isSecure = currentUrl.startsWith("https://") || currentUrl.startsWith("chrome://")
                val issuer = cert?.issuedBy?.dName
                onPageFinished(
                    tabId,
                    currentUrl,
                    title,
                    view?.canGoBack() == true,
                    view?.canGoForward() == true,
                    isSecure,
                    issuer,
                    null
                )
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString() ?: "Page could not be loaded"
                    onPageError(tabId, desc)
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    detail?.didCrash() == true
                } else {
                    true
                }
                webViews.remove(tabId)
                view?.let { deadView ->
                    runCatching {
                        deadView.stopLoading()
                        (deadView.parent as? ViewGroup)?.removeView(deadView)
                        deadView.destroy()
                    }
                }
                onRendererCrashed(tabId, didCrash)
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    onTitleReceived(tabId, title)
                }
            }

            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                onIconReceived(tabId, icon)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                onFileChooser(filePathCallback)
                return true
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val hit = view?.hitTestResult
                val targetUrl = hit?.extra
                if (!targetUrl.isNullOrBlank()) {
                    onOpenNewTabUrl(targetUrl, isIncognito)
                    return true
                }
                return false
            }
        }
    }

    fun enqueueDownload(
        url: String,
        fileName: String,
        mimetype: String?,
        showSystemNotification: Boolean
    ): Long? = enqueueSystemDownload(
        url = url,
        userAgent = null,
        mimetype = mimetype,
        fileName = fileName,
        showSystemNotification = showSystemNotification
    )

    private fun enqueueSystemDownload(
        url: String,
        userAgent: String?,
        mimetype: String?,
        fileName: String,
        showSystemNotification: Boolean
    ): Long? {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        return runCatching {
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Downloading via Chroma Browser")
                if (!mimetype.isNullOrBlank()) {
                    setMimeType(mimetype)
                }
                addRequestHeader("User-Agent", userAgent ?: DESKTOP_USER_AGENT)
                val cookie = CookieManager.getInstance().getCookie(url)
                if (!cookie.isNullOrEmpty()) {
                    addRequestHeader("Cookie", cookie)
                }
                setNotificationVisibility(
                    if (showSystemNotification) {
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                    } else {
                        DownloadManager.Request.VISIBILITY_HIDDEN
                    }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                } else {
                    setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
                }
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            dm?.enqueue(request)
        }.getOrNull()
    }

    fun captureThumbnail(webView: WebView?): Bitmap? {
        if (webView == null ||
            !webView.isAttachedToWindow ||
            webView.windowVisibility != View.VISIBLE ||
            webView.width <= 0 ||
            webView.height <= 0
        ) {
            return null
        }
        return runCatching {
            val targetWidth = 240
            val aspect = webView.height.toFloat() / webView.width.toFloat()
            val targetHeight = (targetWidth * aspect).toInt().coerceIn(140, 420)
            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            val scale = targetWidth.toFloat() / webView.width.toFloat()
            canvas.scale(scale, scale)
            webView.draw(canvas)
            bitmap
        }.getOrNull()
    }

    fun destroyWebView(tabId: String, isIncognito: Boolean) {
        webViews.remove(tabId)?.let { wv ->
            runCatching {
                wv.stopLoading()
                wv.onPause()
                if (isIncognito) {
                    wv.clearHistory()
                    wv.clearCache(true)
                    wv.clearFormData()
                }
                wv.loadUrl("about:blank")
                wv.removeAllViews()
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.destroy()
            }
        }
    }

    fun clearAllCachesAndCookies(clearCookies: Boolean, clearCache: Boolean) {
        if (clearCache) {
            webViews.values.forEach { it.clearCache(true) }
        }
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    fun destroyAll() {
        webViews.keys.toList().forEach { id ->
            destroyWebView(id, isIncognito = false)
        }
    }
}
