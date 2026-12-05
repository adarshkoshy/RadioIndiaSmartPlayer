package `in`.radioindia.smartplayer

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Hosts OnlineRadioFM's own site in an in-app WebView while the source is active.
 *
 * The page owns its playback; no stream URLs are extracted. Top-level
 * navigation is restricted to OnlineRadioFM so links cannot launch an
 * external browser. The attached WebView remains alive while the app is active, and is visible
 * during site-native station browsing.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OnlineRadioPlayerScreen(
    modifier: Modifier = Modifier,
    stationTitle: String,
    pageUrl: String,
    muted: Boolean,
    visible: Boolean,
    onWebViewCreated: (WebView) -> Unit,
    onTitleChanged: (String) -> Unit,
    onPlaybackStateChanged: (String) -> Unit
) {
    val currentMuted by rememberUpdatedState(muted)

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                visibility = if (visible) android.view.View.VISIBLE else android.view.View.INVISIBLE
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
                        if (!title.isNullOrBlank()) onTitleChanged(title)
                    }

                    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                        val prefix = "__RADIO_INDIA_MEDIA__:"
                        val text = message.message()
                        if (text.startsWith(prefix)) {
                            onPlaybackStateChanged(text.removePrefix(prefix))
                            return true
                        }
                        return super.onConsoleMessage(message)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (isHttpUrl(url)) {
                            view?.evaluateJavascript(buildMediaObserverScript(currentMuted), null)
                        }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        if (request == null) return true
                        if (!request.isForMainFrame) return false
                        val host = request.url.host.orEmpty()
                        // Returning true blocks external top-level navigation;
                        // same-site station navigation stays inside this WebView.
                        return !host.equals("onlineradiofm.in", true) &&
                            !host.equals("www.onlineradiofm.in", true)
                    }
                }
                tag = ""
                onWebViewCreated(this)
                if (pageUrl.isNotBlank()) {
                    tag = pageUrl
                    loadUrl(pageUrl)
                }
            }
        },
        update = { view ->
            view.visibility = if (visible) android.view.View.VISIBLE else android.view.View.INVISIBLE
            if (pageUrl.isBlank()) {
                view.tag = ""
            } else {
                if (view.tag != pageUrl) {
                    view.tag = pageUrl
                    view.loadUrl(pageUrl)
                }
                if (isHttpUrl(view.url)) {
                    view.evaluateJavascript("window.__radioIndiaMuted = $muted;", null)
                }
            }
            onWebViewCreated(view)
        }
    )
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