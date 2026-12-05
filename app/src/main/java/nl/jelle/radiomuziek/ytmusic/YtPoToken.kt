package nl.jelle.radiomuziek.ytmusic

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Mint een YouTube `po_token` met een echte WebView, zoals de YouTube-client dat
 * zelf doet. Zonder token levert YouTube via server-ABR maar ±80 seconden audio
 * per sessie; met token loopt een nummer door.
 *
 * De BotGuard-VM draait in de WebView (daar zijn `trustedTypes`, `document` en
 * `navigator` aanwezig zoals de VM verwacht); het harnas staat in
 * `assets/po_token.html`. Kotlin doet alleen het lifecycle-werk en het wachten.
 *
 * Tokens zijn uren geldig en per identifier gecacht, zodat per nummer geen
 * nieuwe WebView-start nodig is.
 */
object YtPoToken {

    private const val TAG = "YtPoToken"
    private const val PAGE_LOAD_TIMEOUT_MS = 15_000L
    private const val MINT_TIMEOUT_MS = 30_000L
    private const val TOKEN_TTL_MS = 6 * 60 * 60 * 1000L

    private var appContext: Context? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val results = LinkedBlockingQueue<String>()

    @Volatile
    private var webView: WebView? = null

    @Volatile
    private var pageReady = false

    /**
     * Tokens per identifier. YouTube gebruikt twee verschillende bindingen: één op
     * de bezoeker (sessionId/visitorData) voor het player-request, en één op de
     * **videoId** voor de mediastroom (SABR). Dezelfde token voor beide gebruiken
     * laat de stream na ±70 s op "attestation required" stuiten.
     */
    private val tokenCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String, Long>>()

    /** Moet één keer vanuit de app worden aangeroepen (bijv. in PlaybackService.onCreate). */
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** Geeft een gecacht of nieuw gemint token, of null als minten niet lukt. */
    fun mint(identifier: String): String? {
        val cached = tokenCache[identifier]
        if (cached != null && System.currentTimeMillis() - cached.second < TOKEN_TTL_MS &&
            cached.first.isNotEmpty()
        ) {
            return cached.first
        }
        if (appContext == null) {
            Log.w(TAG, "geen Context; po_token overgeslagen")
            return null
        }
        val token = try {
            mintInternal(identifier)
        } catch (error: Exception) {
            Log.w(TAG, "po_token minten mislukt: ${error.message}")
            null
        }
        if (!token.isNullOrEmpty()) {
            tokenCache[identifier] = Pair(token, System.currentTimeMillis())
        }
        return token
    }

    /** Gooit het gecachte token voor deze identifier weg (na een attestation-verval). */
    fun invalidate(identifier: String) {
        tokenCache.remove(identifier)
    }

    private fun mintInternal(identifier: String): String? {
        ensurePage()
        val view = webView ?: return null
        results.clear()
        val escaped = identifier.replace("\\", "\\\\").replace("'", "\\'")
        mainHandler.post {
            view.evaluateJavascript("window.mintPoToken('$escaped')", null)
        }
        val token = results.poll(MINT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        return token?.takeIf { it.isNotEmpty() }
    }

    private fun ensurePage() {
        if (pageReady && webView != null) return
        val context = appContext ?: return
        val latch = CountDownLatch(1)
        mainHandler.post {
            try {
                if (webView == null) {
                    webView = createWebView(context, latch)
                } else {
                    latch.countDown()
                }
            } catch (error: Exception) {
                Log.w(TAG, "WebView maken mislukt: ${error.message}")
                latch.countDown()
            }
        }
        latch.await(PAGE_LOAD_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        pageReady = webView != null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(context: Context, latch: CountDownLatch): WebView {
        val view = WebView(context)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.userAgentString =
            "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"
        view.addJavascriptInterface(Bridge(), "Bridge")
        view.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                pageReady = true
                latch.countDown()
            }

            override fun onReceivedError(
                view: WebView?,
                request: android.webkit.WebResourceRequest?,
                error: android.webkit.WebResourceError?
            ) {
                latch.countDown()
            }
        }
        val html = context.assets.open("po_token.html").bufferedReader().use { it.readText() }
        view.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null)
        return view
    }

    /** Brug van het JS-harnas naar Kotlin. */
    private class Bridge {
        @JavascriptInterface
        fun log(message: String) {
            Log.i(TAG, message)
        }

        @JavascriptInterface
        fun result(token: String) {
            results.offer(token)
        }

        @JavascriptInterface
        fun fail(message: String) {
            Log.w(TAG, "harnas-fout: $message")
            results.offer("")
        }
    }
}
