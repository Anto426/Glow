package com.anto426.glo.ui.component

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.anto426.glo.R

/** Hosts only the official HTTPS login page and consumes its `myglo://open` callback. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfficialLoginWebView(
    url: String,
    onCallback: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }

    BackHandler {
        val current = webView
        if (current?.canGoBack() == true) current.goBack() else onClose()
    }

    Column(modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.official_myglo_login),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { context ->
                WebView(context).apply webViewSetup@ {
                    webView = this
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.setSupportMultipleWindows(false)
                    clearCache(true)
                    WebStorage.getInstance().deleteAllData()
                    val cookieManager = CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(this@webViewSetup, true)
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest,
                        ): Boolean = handleNavigation(request.url, onCallback)

                        @Deprecated("Compatibility callback for older WebView implementations")
                        override fun shouldOverrideUrlLoading(view: WebView, targetUrl: String): Boolean =
                            handleNavigation(Uri.parse(targetUrl), onCallback)

                        override fun onPageStarted(view: WebView, targetUrl: String, favicon: Bitmap?) {
                            val uri = Uri.parse(targetUrl)
                            if (uri.isOfficialCallback()) onCallback(targetUrl)
                        }
                    }
                    cookieManager.removeAllCookies {
                        cookieManager.flush()
                        post { runCatching { loadUrl(url) } }
                    }
                }
            },
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            webView?.apply {
                stopLoading()
                webViewClient = WebViewClient()
                clearHistory()
                removeAllViews()
                destroy()
            }
            webView = null
        }
    }
}

private fun handleNavigation(uri: Uri, onCallback: (String) -> Unit): Boolean = when {
    uri.isOfficialCallback() -> {
        onCallback(uri.toString())
        true
    }
    uri.scheme.equals("https", ignoreCase = true) -> false
    else -> true
}

private fun Uri.isOfficialCallback(): Boolean =
    scheme.equals("myglo", ignoreCase = true) && host.equals("open", ignoreCase = true)
