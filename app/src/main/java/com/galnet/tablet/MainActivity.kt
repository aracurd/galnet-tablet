package com.galnet.tablet

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var web: WebView
    private lateinit var waiting: View
    private lateinit var reason: TextView
    private lateinit var detail: TextView
    private var dialog: AlertDialog? = null
    @Volatile private var address: Address? = null // The WebView's network thread reads it too.
    private var link = Link()
    private var started = false
    private var pageFailed = false
    private var clearHistory = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        address = getPreferences(MODE_PRIVATE).getString(ADDRESS, null)?.let(Address::parse)
        web = createWebView()
        waiting = createWaitingScreen()
        setContentView(FrameLayout(this).apply {
            addView(web, MATCH_PARENT, MATCH_PARENT)
            addView(waiting, MATCH_PARENT, MATCH_PARENT)
        })
        showWaiting(Probe.UNREACHABLE)
        if (address == null) askAddress()
    }

    override fun onStart() {
        super.onStart()
        started = true
        web.onResume()
        check()
    }

    override fun onStop() {
        started = false
        main.removeCallbacksAndMessages(null)
        web.onPause()
        super.onStop()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        worker.shutdownNow()
        web.destroy()
        super.onDestroy()
    }

    @Suppress("DEPRECATION") // The replacement needs Android 11.
    override fun onWindowFocusChanged(focused: Boolean) {
        super.onWindowFocusChanged(focused)
        if (focused) window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    @Deprecated("The replacement needs Android 13")
    override fun onBackPressed() {
        if (waiting.visibility != View.VISIBLE && web.canGoBack()) web.goBack() else askAddress()
    }

    private fun check() {
        val target = address ?: return
        worker.execute {
            val result = probe(target)
            main.post {
                // The user may have left the app or changed the address meanwhile.
                if (!started || target != address) return@post
                when (link.on(result)) {
                    Link.Action.LOAD -> load(target)
                    Link.Action.WAIT -> showWaiting(result)
                    Link.Action.NONE -> Unit
                }
                main.removeCallbacksAndMessages(null)
                main.postDelayed(::check, RETRY_MS)
            }
        }
    }

    private fun load(target: Address) {
        pageFailed = false
        // Stay on the same page after a reconnect.
        val current = web.url
        if (current != null && target.owns(current)) web.reload() else web.loadUrl(target.origin + "/")
    }

    private fun showWaiting(result: Probe) {
        reason.setText(when (result) {
            Probe.REFUSED -> R.string.refused
            Probe.NOT_GALNET -> R.string.not_galnet
            else -> R.string.unreachable
        })
        detail.text = address?.let { getString(R.string.retrying, it.toString()) }.orEmpty()
        waiting.visibility = View.VISIBLE
    }

    private fun askAddress() {
        if (dialog?.isShowing == true) return
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine()
            imeOptions = EditorInfo.IME_ACTION_GO
            setHint(R.string.address_hint)
            setText(address?.let { if (it.port == Address.DEFAULT_PORT) it.host else it.toString() })
            setSelection(text.length)
        }
        val pad = dp(24)
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.address_title)
            .setMessage(R.string.address_help)
            .setView(FrameLayout(this).apply { setPadding(pad, 0, pad, 0); addView(input) })
            .setPositiveButton(R.string.connect, null)
            .setNegativeButton(R.string.cancel, null)
            .setNeutralButton(R.string.close_app) { _, _ -> finish() }
            .show()
            .apply {
                // Set here so that a wrong address keeps the dialog open.
                val connect = getButton(AlertDialog.BUTTON_POSITIVE)
                input.setOnEditorActionListener { _, _, _ -> connect.performClick() }
                connect.setOnClickListener {
                    val entered = Address.parse(input.text.toString())
                    if (entered == null) input.error = getString(R.string.address_invalid)
                    else { dismiss(); connect(entered) }
                }
            }
    }

    private fun connect(entered: Address) {
        getPreferences(MODE_PRIVATE).edit().putString(ADDRESS, entered.toString()).apply()
        if (entered != address) clearHistory = true
        address = entered
        link = Link()
        showWaiting(Probe.UNREACHABLE)
        check()
    }

    @SuppressLint("SetJavaScriptEnabled") // GalNet's page is a script.
    private fun createWebView() = WebView(this).apply {
        setBackgroundColor(getColor(R.color.background))
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        WebView.setWebContentsDebuggingEnabled(applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
        webViewClient = object : WebViewClient() {
            // Android 6 calls only this version.
            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, url: String) = address?.owns(url) != true

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val url = request.url.toString()
                if (address?.owns(url) != true || request.url.path?.endsWith(".css") != true) return null
                return stylesheet(url)?.let { WebResourceResponse("text/css", "utf-8", it.byteInputStream()) }
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { pageFailed = false }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                pageFailed = true
                link.pageFailed()
                showWaiting(Probe.UNREACHABLE)
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (pageFailed || address?.owns(url) != true) return
                if (clearHistory) { clearHistory = false; view.clearHistory() }
                waiting.visibility = View.GONE
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                recreate()
                return true
            }
        }
    }

    private fun createWaitingScreen() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        isClickable = true // Keeps taps from reaching the page behind.
        setBackgroundColor(getColor(R.color.background))
        setPadding(dp(24), dp(24), dp(24), dp(24))
        fun line(size: Float) = TextView(context).apply { textSize = size; gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(12)) }
        addView(line(28f).apply { setText(R.string.waiting) })
        reason = line(18f).also(::addView)
        detail = line(16f).also(::addView)
        addView(Button(context).apply { setText(R.string.change_address); setOnClickListener { askAddress() } },
            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val ADDRESS = "address"
        const val RETRY_MS = 3000L
    }
}
