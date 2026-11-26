package ua.tehnodron.cameracontrol

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton

/**
 * Головний екран — WebView з автоматичним логіном
 * на Camera Control System.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvStatus: TextView
    private lateinit var fabExitFullscreen: FloatingActionButton
    private lateinit var prefs: PrefsManager
    private var loginAttempted = false
    private var isFullscreen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        tvStatus = findViewById(R.id.tvStatus)
        fabExitFullscreen = findViewById(R.id.fabExitFullscreen)

        supportActionBar?.title = getString(R.string.app_name)

        fabExitFullscreen.setOnClickListener {
            toggleFullscreen()
        }

        setupWebView()

        if (!prefs.isConfigured) {
            tvStatus.text = "Налаштуйте підключення"
            tvStatus.visibility = View.VISIBLE
            startActivity(Intent(this, SettingsActivity::class.java))
        } else {
            loadServer()
        }
    }

    override fun onResume() {
        super.onResume()
        if (prefs.isConfigured && webView.url == null) {
            loadServer()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            setSupportZoom(true)
        }

        webView.webViewClient = object : WebViewClient() {

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressBar.visibility = View.VISIBLE
                tvStatus.visibility = View.GONE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE

                if (url != null && url.contains("/login") && !loginAttempted) {
                    loginAttempted = true
                    autoFillLogin()
                } else if (url != null && !url.contains("/login")) {
                    loginAttempted = false
                }
            }

            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                val serverHost = try {
                    android.net.Uri.parse(prefs.serverUrl).host
                } catch (e: Exception) {
                    null
                }

                val errorHost = error?.url?.let {
                    android.net.Uri.parse(it).host
                }

                if (serverHost != null && serverHost == errorHost) {
                    // Наш сервер — приймаємо self-signed
                    handler?.proceed()
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("⚠️ SSL помилка")
                        .setMessage("Сертифікат сервера не довірений.\nПродовжити?")
                        .setPositiveButton("Так") { _, _ -> handler?.proceed() }
                        .setNegativeButton("Ні") { _, _ -> handler?.cancel() }
                        .show()
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    progressBar.visibility = View.GONE
                    tvStatus.text = "❌ Помилка з'єднання\nПеревірте адресу сервера"
                    tvStatus.visibility = View.VISIBLE
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
            }
        }
    }

    private fun loadServer() {
        loginAttempted = false
        tvStatus.visibility = View.GONE
        val url = prefs.serverUrl
        if (url.isNotBlank()) {
            webView.loadUrl(url)
        }
    }

    /**
     * Автозаповнення форми логіну через JavaScript.
     */
    private fun autoFillLogin() {
        val login = prefs.login.replace("\\", "\\\\").replace("'", "\\'")
        val password = prefs.password.replace("\\", "\\\\").replace("'", "\\'")

        val js = """
            (function() {
                var userField = document.querySelector('input[name="username"]')
                    || document.querySelector('input[type="text"]')
                    || document.querySelector('input[name="login"]');
                var passField = document.querySelector('input[name="password"]')
                    || document.querySelector('input[type="password"]');
                var form = document.querySelector('form');

                if (userField && passField) {
                    userField.value = '$login';
                    passField.value = '$password';
                    userField.dispatchEvent(new Event('input', {bubbles: true}));
                    passField.dispatchEvent(new Event('input', {bubbles: true}));

                    if (form) {
                        form.submit();
                    } else {
                        var submitBtn = document.querySelector('button[type="submit"]')
                            || document.querySelector('input[type="submit"]');
                        if (submitBtn) submitBtn.click();
                    }
                }
            })();
        """.trimIndent()

        webView.evaluateJavascript(js, null)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                webView.reload()
                true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_fullscreen -> {
                toggleFullscreen()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    @Suppress("DEPRECATION")
    private fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        if (isFullscreen) {
            supportActionBar?.hide()
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
            fabExitFullscreen.visibility = View.VISIBLE
        } else {
            supportActionBar?.show()
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
            fabExitFullscreen.visibility = View.GONE
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isFullscreen) {
            toggleFullscreen()
            return
        }
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}
