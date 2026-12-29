package com.foxapk.browser.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.foxapk.browser.model.BrowserProfile
import com.foxapk.browser.storage.ProfileStore
import com.foxapk.browser.ua.UserAgentManager
import java.util.UUID

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen() {
    val context = LocalContext.current
    val store = remember { ProfileStore(context) }

    var profiles by remember { mutableStateOf(store.loadProfiles()) }
    var activeProfileId by remember {
        mutableStateOf(store.loadActiveProfileId(profiles.first().id))
    }
    var customUserAgents by remember { mutableStateOf(store.loadCustomUserAgents()) }
    var autoRotateEnabled by remember { mutableStateOf(store.isAutoRotateEnabled()) }
    var showUaSheet by remember { mutableStateOf(false) }

    val activeProfile = profiles.find { it.id == activeProfileId } ?: profiles.first()

    var addressText by remember(activeProfile.id) { mutableStateOf(activeProfile.homeUrl) }
    var currentUrl by remember(activeProfile.id) { mutableStateOf(activeProfile.homeUrl) }
    var progress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var popupWebView by remember { mutableStateOf<WebView?>(null) }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${trimmed.replace(" ", "+")}"
        }
    }

    fun updateActiveProfileUserAgent(newUa: String, reload: Boolean = true) {
        val isDesktop = UserAgentManager.isDesktopUserAgent(newUa)
        profiles = profiles.map {
            if (it.id == activeProfile.id) {
                it.copy(userAgent = newUa, isDesktopMode = isDesktop)
            } else {
                it
            }
        }
        store.saveProfiles(profiles)
        webViewRef?.let { wv ->
            wv.settings.userAgentString = newUa
            wv.settings.useWideViewPort = true
            wv.settings.loadWithOverviewMode = true
            if (reload) wv.reload()
        }
    }

    fun switchProfile(target: BrowserProfile) {
        if (target.id == activeProfile.id) return
        store.saveCookiesForProfile(activeProfile.id, currentUrl)
        activeProfileId = target.id
        store.saveActiveProfileId(target.id)
        store.restoreCookiesForProfile(target.id, target.homeUrl)
        addressText = target.homeUrl
        currentUrl = target.homeUrl
        webViewRef?.let { wv ->
            wv.settings.userAgentString = target.userAgent
            wv.settings.useWideViewPort = true
            wv.settings.loadWithOverviewMode = true
            wv.loadUrl(target.homeUrl)
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { webViewRef?.goBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    IconButton(onClick = { webViewRef?.goForward() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
                    }
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        singleLine = true,
                        placeholder = { Text("Enter URL or search") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val target = normalizeUrl(addressText)
                                if (autoRotateEnabled) {
                                    val nextUa = UserAgentManager.nextRotatedUserAgent(
                                        activeProfile.userAgent,
                                        customUserAgents
                                    )
                                    updateActiveProfileUserAgent(nextUa, reload = false)
                                }
                                currentUrl = target
                                webViewRef?.loadUrl(target)
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload")
                    }
                    IconButton(onClick = { showUaSheet = true }) {
                        Icon(Icons.Default.Devices, contentDescription = "User-Agent Manager")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    profiles.forEach { profile ->
                        FilterChip(
                            selected = profile.id == activeProfile.id,
                            onClick = { switchProfile(profile) },
                            label = { Text(profile.name) }
                        )
                    }
                    IconButton(
                        onClick = {
                            val nextNumber = profiles.size + 1
                            val newProfile = BrowserProfile(
                                id = "profile_${UUID.randomUUID().toString().take(8)}",
                                name = "Profile $nextNumber",
                                userAgent = UserAgentManager.defaultPresets.first().value
                            )
                            profiles = profiles + newProfile
                            store.saveProfiles(profiles)
                            switchProfile(newProfile)
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New Profile")
                    }
                    IconButton(
                        onClick = {
                            val cookieManager = CookieManager.getInstance()
                            cookieManager.flush()
                            val cookies = cookieManager.getCookie(currentUrl).orEmpty()
                            if (cookies.isNotBlank()) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Cookies", cookies))
                                Toast.makeText(context, "Cookies copied!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "No cookies found for this URL", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Cookies")
                    }
                    IconButton(
                        onClick = {
                            store.clearProfileCookies(activeProfile.id)
                            webViewRef?.clearCache(true)
                            webViewRef?.reload()
                        }
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Profile Data")
                    }
                }

                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(true)
                        settings.loadsImagesAutomatically = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.allowContentAccess = true
                        settings.userAgentString = activeProfile.userAgent
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                return scheme != "http" && scheme != "https"
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                if (!url.isNullOrBlank()) {
                                    addressText = url
                                    currentUrl = url
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) {
                                    store.saveCookiesForProfile(activeProfile.id, url)
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?
                            ): Boolean {
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                val newWebView = WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.javaScriptCanOpenWindowsAutomatically = true
                                    settings.loadsImagesAutomatically = true
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    settings.userAgentString = activeProfile.userAgent
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            v: WebView?,
                                            req: WebResourceRequest?
                                        ): Boolean {
                                            val scheme = req?.url?.scheme?.lowercase().orEmpty()
                                            return scheme != "http" && scheme != "https"
                                        }
                                    }
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onCloseWindow(window: WebView?) {
                                            popupWebView?.destroy()
                                            popupWebView = null
                                        }
                                    }
                                }
                                popupWebView = newWebView
                                transport.webView = newWebView
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        loadUrl(currentUrl)
                        webViewRef = this
                    }
                }
            )
        }
    }

    popupWebView?.let { activePopup ->
        Dialog(
            onDismissRequest = {
                activePopup.destroy()
                popupWebView = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Scaffold(
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auth / Popup",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        IconButton(
                            onClick = {
                                activePopup.destroy()
                                popupWebView = null
                            }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Popup")
                        }
                    }
                }
            ) { dialogPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(dialogPadding)
                        .imePadding()
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { activePopup }
                    )
                }
            }
        }
    }

    if (showUaSheet) {
        UserAgentSheet(
            currentUserAgent = activeProfile.userAgent,
            customUserAgents = customUserAgents,
            autoRotateEnabled = autoRotateEnabled,
            onToggleAutoRotate = { enabled ->
                autoRotateEnabled = enabled
                store.setAutoRotateEnabled(enabled)
            },
            onSelectUserAgent = { ua ->
                updateActiveProfileUserAgent(ua)
                showUaSheet = false
            },
            onRotateNow = {
                val nextUa = UserAgentManager.nextRotatedUserAgent(
                    activeProfile.userAgent,
                    customUserAgents
                )
                updateActiveProfileUserAgent(nextUa)
            },
            onAddCustomUserAgent = { ua ->
                if (!customUserAgents.contains(ua)) {
                    customUserAgents = customUserAgents + ua
                    store.saveCustomUserAgents(customUserAgents)
                }
            },
            onDeleteCustomUserAgent = { ua ->
                customUserAgents = customUserAgents - ua
                store.saveCustomUserAgents(customUserAgents)
            },
            onDismiss = { showUaSheet = false }
        )
    }
}
