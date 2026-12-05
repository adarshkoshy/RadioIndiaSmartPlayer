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
 * Displays the OnlineRadioFM station page inside the app.
 *
 * OnlineRadioFM's terms prohibit automated scraping/extraction. This screen
 * therefore uses the directory's own player instead of harvesting stream
 * URLs. Native Media3 controls and lock-screen metadata are not available
 * for audio owned by the website's WebView player.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OnlineRadioPlayerScreen(
    modifier: Modifier = Modifier,
    stationTitle: String,
    pageUrl: String,
    onWebViewCreated: (WebView) -> Unit,
    onTitleChanged: (String) -> Unit,
    onPlaybackStateChanged: (String) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(stationTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    "OnlineRadioFM website player • in app",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Start or stop audio using the station page controls. The website controls its own stream.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = true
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
                                "(function(){function report(s){console.log('__RADIO_INDIA_MEDIA__:'+s);}function attach(a){if(a.dataset.radioIndiaObserved==='1')return;a.dataset.radioIndiaObserved='1';a.addEventListener('play',function(){report('playing');});a.addEventListener('playing',function(){report('playing');});a.addEventListener('pause',function(){report('paused');});a.addEventListener('waiting',function(){report('buffering');});a.addEventListener('stalled',function(){report('buffering');});a.addEventListener('ended',function(){report('paused');});a.addEventListener('error',function(){report('error');});report(a.paused?'paused':(a.readyState<3?'buffering':'playing'));}document.querySelectorAll('audio,video').forEach(attach);new MutationObserver(function(rs){rs.forEach(function(r){r.addedNodes.forEach(function(n){if(n.nodeType!==1)return;if(n.matches&&n.matches('audio,video'))attach(n);if(n.querySelectorAll)n.querySelectorAll('audio,video').forEach(attach);});});}).observe(document.documentElement,{childList:true,subtree:true});})()",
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
                            return !host.equals("onlineradiofm.in", true) &&
                                !host.equals("www.onlineradiofm.in", true)
                        }
                    }
                    tag = pageUrl
                    onWebViewCreated(this)
                    loadUrl(pageUrl)
                }
            },
            update = { view ->
                if (view.tag != pageUrl) {
                    view.tag = pageUrl
                    view.loadUrl(pageUrl)
                }
                onWebViewCreated(view)
            }
        )
    }
}
