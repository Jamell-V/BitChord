package com.music.bitchord.ui.player

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import com.music.bitchord.data.TrackLog
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** The address the player page is served from: YouTube refuses an embed that does not say who it is. */
private const val ORIGIN = "https://com.audiomix.app"
private const val EMBED_WAIT_MS = 12_000L

private class EmbedBridge(private val onPlaying: () -> Unit, private val onFail: (Int) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun playing() {
        main.post(onPlaying)
    }

    @JavascriptInterface
    fun failed(code: Int) {
        main.post { onFail(code) }
    }
}

/** A picture only: every touch belongs to the player's own controls above it. */
private class PictureWebView(context: Context) : WebView(context) {
    override fun dispatchTouchEvent(event: MotionEvent?): Boolean = false
}

private fun page(videoId: String, start: Int) = """
<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body,#p{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;border:0}</style></head>
<body><div id="p"></div><script>
var p,ready=false,seekAt=0;
function onYouTubeIframeAPIReady(){p=new YT.Player('p',{width:'100%',height:'100%',videoId:'$videoId',
playerVars:{autoplay:1,mute:1,controls:0,disablekb:1,fs:0,playsinline:1,rel:0,iv_load_policy:3,start:$start,origin:'$ORIGIN'},
events:{onReady:function(e){ready=true;e.target.mute();e.target.playVideo();},
onStateChange:function(e){if(e.data==1)App.playing();},
onError:function(e){App.failed(e.data);}}});}
function sync(t,on,rate){if(!ready)return;var s=p.getPlayerState();p.mute();
if(on&&s!=1&&s!=3)p.playVideo();if(!on&&s==1)p.pauseVideo();
if(p.getPlaybackRate()!=rate)p.setPlaybackRate(rate);
var now=Date.now();if(Math.abs(p.getCurrentTime()-t)>0.9&&now-seekAt>3000){seekAt=now;p.seekTo(t+(on?0.4:0),true);}}
</script><script src="https://www.youtube.com/iframe_api"></script></body></html>
""".trimIndent()

/**
 * [videoId]'s picture from YouTube's own embedded player, muted, keeping to the song's clock.
 * It needs no stream address of ours, so nothing has to be dug out before a picture can start.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun EmbeddedMusicVideo(
    videoId: String,
    fit: Boolean,
    onRenderedChanged: (Boolean) -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier,
) = key(videoId) {
    var view by remember { mutableStateOf<WebView?>(null) }
    var rendered by remember { mutableStateOf(false) }
    val report by rememberUpdatedState(onRenderedChanged)
    val fail by rememberUpdatedState(onFailed)
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
    fun say(why: String) = android.widget.Toast.makeText(app, "YouTube player: $why", android.widget.Toast.LENGTH_LONG).show()

    LaunchedEffect(rendered) { report(rendered) }
    LaunchedEffect(Unit) {
        delay(EMBED_WAIT_MS)
        if (!rendered) {
            TrackLog.w("MusicVideo", "embedded player: nothing after ${EMBED_WAIT_MS}ms", about = videoId)
            say("no picture after ${EMBED_WAIT_MS / 1000} seconds")
            fail()
        }
    }
    LaunchedEffect(view, rendered) {
        val target = view ?: return@LaunchedEffect
        target.keepScreenOn = rendered
        while (rendered) {
            MusicVideoEngine.clock(videoId)?.let { (ms, on, rate) ->
                target.evaluateJavascript("sync(${ms / 1000.0},$on,$rate)", null)
                target.keepScreenOn = on
            }
            delay(500)
        }
    }

    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { context ->
                PictureWebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(Color.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    addJavascriptInterface(
                        EmbedBridge(
                            onPlaying = { rendered = true },
                            onFail = { code ->
                                TrackLog.w("MusicVideo", "embedded player refused ($code)", about = videoId)
                                say("error $code")
                                fail()
                            },
                        ),
                        "App",
                    )
                    val start = ((MusicVideoEngine.clock(videoId)?.first ?: 0L) / 1000L).toInt()
                    loadDataWithBaseURL("$ORIGIN/", page(videoId, start), "text/html", "utf-8", null)
                    view = this
                }
            },
            onRelease = {
                if (view === it) view = null
                it.removeJavascriptInterface("App")
                it.destroy()
            },
            modifier = Modifier.alpha(if (rendered) 1f else 0.01f).layout { measurable, constraints ->
                val aspect = 16f / 9f
                val width = constraints.maxWidth
                val height = if (constraints.hasBoundedHeight) constraints.maxHeight else (width / aspect).roundToInt()
                val wider = width.toFloat() / height.coerceAtLeast(1) > aspect
                val (w, h) = if (wider == fit) (height * aspect).roundToInt() to height else width to (width / aspect).roundToInt()
                val placeable = measurable.measure(Constraints.fixed(w.coerceAtLeast(1), h.coerceAtLeast(1)))
                layout(width, height) { placeable.place((width - w) / 2, (height - h) / 2) }
            },
        )
    }
}
