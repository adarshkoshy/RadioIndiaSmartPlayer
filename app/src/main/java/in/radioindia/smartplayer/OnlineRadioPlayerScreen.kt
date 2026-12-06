package `in`.radioindia.smartplayer

import android.annotation.SuppressLint
import android.os.Build
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi
import java.net.URI
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Keeps OnlineRadioFM loaded in an invisible in-app WebView.
 *
 * The page owns its playback; no stream URLs are extracted. Top-level
 * navigation is restricted to OnlineRadioFM so links cannot launch an
 * external browser. The attached WebView remains composed while active.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OnlineRadioPlayerScreen(
    modifier: Modifier = Modifier,
    stationTitle: String,
    pageUrl: String,
    muted: Boolean,
    onWebViewCreated: (WebView) -> Unit,
    onTitleChanged: (String) -> Unit,
    onPlaybackStateChanged: (String) -> Unit,
    onPageUrlChanged: (String) -> Unit = {}
) {
    val currentMuted by rememberUpdatedState(muted)
    val currentOnWebViewCreated by rememberUpdatedState(onWebViewCreated)
    val currentOnTitleChanged by rememberUpdatedState(onTitleChanged)
    val currentOnPlaybackStateChanged by rememberUpdatedState(onPlaybackStateChanged)
    val currentOnPageUrlChanged by rememberUpdatedState(onPageUrlChanged)
    var hostedWebView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            hostedWebView?.let { view ->
                view.onPause()
                view.stopLoading()
                view.loadUrl("about:blank")
                view.destroy()
            }
            hostedWebView = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                visibility = android.view.View.INVISIBLE
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        if (newProgress >= 10 && isHttpUrl(view?.url)) {
                            view?.evaluateJavascript(buildMediaObserverScript(currentMuted), null)
                        }
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        if (!title.isNullOrBlank()) currentOnTitleChanged(title)
                    }

                    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                        val prefix = "__RADIO_INDIA_MEDIA__:"
                        val text = message.message()
                        if (text.startsWith(prefix)) {
                            currentOnPlaybackStateChanged(text.removePrefix(prefix))
                            return true
                        }
                        return super.onConsoleMessage(message)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (isHttpUrl(url)) {
                            url?.let(currentOnPageUrlChanged)
                            view?.evaluateJavascript(buildMediaObserverScript(currentMuted), null)
                        }
                    }

                    override fun doUpdateVisitedHistory(
                        view: WebView?,
                        url: String?,
                        isReload: Boolean
                    ) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        if (isHttpUrl(url)) {
                            url?.let(currentOnPageUrlChanged)
                        }
                    }

                    @RequiresApi(Build.VERSION_CODES.N)
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        if (request == null) return true
                        if (!request.isForMainFrame) return false
                        // Returning true blocks external top-level navigation;
                        // same-site station navigation stays inside this WebView.
                        return !isAllowedOnlineRadioNavigation(request.url?.toString())
                    }

                    @Suppress("OVERRIDE_DEPRECATION")
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        url: String?
                    ): Boolean = !isAllowedOnlineRadioNavigation(url)
                }
                tag = ""
                hostedWebView = this
                currentOnWebViewCreated(this)
                if (pageUrl.isNotBlank()) {
                    tag = pageUrl
                    loadUrl(pageUrl)
                }
            }
        },
        update = { view ->
            view.visibility = android.view.View.INVISIBLE
            hostedWebView = view
            if (pageUrl.isBlank()) {
                view.tag = ""
            } else {
                if (view.tag != pageUrl) {
                    view.tag = pageUrl
                    view.loadUrl(pageUrl)
                }
                if (isHttpUrl(view.url)) {
                    view.evaluateJavascript("window.__radioIndiaMuted = $currentMuted;", null)
                }
            }
            currentOnWebViewCreated(view)
        }
    )
}

internal fun isAllowedOnlineRadioNavigation(url: String?): Boolean {
    val trimmed = url?.trim().orEmpty()
    if (!isHttpUrl(trimmed)) return false
    val host = try {
        URI(trimmed).host.orEmpty()
    } catch (_: Exception) {
        return false
    }
    return host.equals("onlineradiofm.in", ignoreCase = true) ||
        host.equals("www.onlineradiofm.in", ignoreCase = true)
}

private fun isHttpUrl(url: String?): Boolean =
    !url.isNullOrBlank() &&
        !url.equals("about:blank", ignoreCase = true) &&
        (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true))

private fun buildMediaObserverScript(muted: Boolean): String =
    "(function(){" +
        "window.__radioIndiaMuted=$muted;" +
        "window.__radioIndiaAudioInstances=window.__radioIndiaAudioInstances||[];" +
        "function report(s){console.log('__RADIO_INDIA_MEDIA__:'+s);}" +
        "function emitState(a){if(!a)return;if(a.error){report('error');return;}if(a.paused){report('paused');return;}report(a.readyState<3?'buffering':'playing');}" +
        "function attach(a){" +
        "if(!a||typeof a.addEventListener!=='function')return;" +
        "if(window.__radioIndiaAudioInstances.indexOf(a)===-1)window.__radioIndiaAudioInstances.push(a);" +
        "a.muted=window.__radioIndiaMuted===true;" +
        "if(a.__radioIndiaObserved)return;" +
        "a.__radioIndiaObserved=true;" +
        "a.addEventListener('play',function(){report('playing');});" +
        "a.addEventListener('playing',function(){report('playing');});" +
        "a.addEventListener('pause',function(){report('paused');});" +
        "a.addEventListener('volumechange',function(){report(a.muted?'muted':'unmuted');});" +
        "a.addEventListener('waiting',function(){report('buffering');});" +
        "a.addEventListener('stalled',function(){report('buffering');});" +
        "a.addEventListener('ended',function(){report('paused');});" +
        "a.addEventListener('error',function(){report('error');});" +
        "emitState(a);" +
        "}" +
        "if(!window.__radioIndiaAudioHooked){" +
        "window.__radioIndiaAudioHooked=true;" +
        "var OrigAudio=window.Audio;" +
        "if(typeof OrigAudio==='function'){" +
        "window.Audio=function(src){var el=arguments.length?new OrigAudio(src):new OrigAudio();attach(el);return el;};" +
        "window.Audio.prototype=OrigAudio.prototype;" +
        "}" +
        "if(typeof HTMLMediaElement!=='undefined'&&HTMLMediaElement.prototype&&HTMLMediaElement.prototype.play){" +
        "var origPlay=HTMLMediaElement.prototype.play;" +
        "HTMLMediaElement.prototype.play=function(){attach(this);return origPlay.apply(this,arguments);};" +
        "}" +
        "}" +
        "if(window.aud&&typeof window.aud.addEventListener==='function')attach(window.aud);" +
        "document.querySelectorAll('audio,video').forEach(attach);" +
        "if(!window.__radioIndiaDomObserved&&document.documentElement){" +
        "window.__radioIndiaDomObserved=true;" +
        "new MutationObserver(function(rs){rs.forEach(function(r){r.addedNodes.forEach(function(n){" +
        "if(n.nodeType!==1)return;" +
        "if(n.matches&&n.matches('audio,video'))attach(n);" +
        "if(n.querySelectorAll)n.querySelectorAll('audio,video').forEach(attach);" +
        "});});}).observe(document.documentElement,{childList:true,subtree:true});" +
        "}" +
        "})()"
