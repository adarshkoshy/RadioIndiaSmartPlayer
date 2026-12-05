package `in`.radioindia.smartplayer

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.ConsoleMessage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.net.URI

/**
 * Keeps OnlineRadioFM loaded in an invisible in-app WebView.
 *
 * The page owns its playback; no stream URLs are extracted. Top-level
 * navigation is restricted to OnlineRadioFM so links cannot launch an
 * external browser. The attached WebView remains composed while native
 * app screens are displayed.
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
    onPlaybackStateChanged: (String) -> Unit
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                visibility = android.view.View.INVISIBLE
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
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
                        view?.evaluateJavascript(
                            "(function(){window.__radioIndiaMuted=$muted;function report(s){console.log('__RADIO_INDIA_MEDIA__:'+s);}function attach(a){if(a.dataset.radioIndiaObserved==='1')return;a.dataset.radioIndiaObserved='1';a.muted=window.__radioIndiaMuted===true;if(a.muted)a.volume=0;a.addEventListener('play',function(){report('playing');});a.addEventListener('playing',function(){report('playing');});a.addEventListener('pause',function(){report('paused');});a.addEventListener('volumechange',function(){report(a.muted?'muted':'unmuted');});a.addEventListener('waiting',function(){report('buffering');});a.addEventListener('stalled',function(){report('buffering');});a.addEventListener('ended',function(){report('paused');});a.addEventListener('error',function(){report('error');});report(a.paused?'paused':(a.readyState<3?'buffering':'playing'));}function scan(root){root.querySelectorAll('audio,video').forEach(attach);}scan(document);new MutationObserver(function(rs){rs.forEach(function(r){r.addedNodes.forEach(function(n){if(n.nodeType!==1)return;if(n.matches&&n.matches('audio,video'))attach(n);if(n.querySelectorAll)n.querySelectorAll('audio,video').forEach(attach);});});}).observe(document.documentElement,{childList:true,subtree:true});})()",
                            null
                        )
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
            view.visibility = android.view.View.INVISIBLE
            if (pageUrl.isNotBlank() && view.tag != pageUrl) {
                view.tag = pageUrl
                view.loadUrl(pageUrl)
            }
            view.evaluateJavascript("window.__radioIndiaMuted = $muted", null)
            onWebViewCreated(view)
        }
    )
}
