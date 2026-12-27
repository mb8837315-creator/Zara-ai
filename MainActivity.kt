package com.zara.personalassistant

import android.Manifest
import android.annotation.SuppressLint
import android.app.SearchManager
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject

/**
 * ZARA AI — Personal AI Voice Assistant (English, Urdu, Hindi)
 * Hosts the ZARA AI web app inside a secure dark-themed WebView and exposes
 * a permission-gated native bridge (window.ZaraNativeBridge) for Android app
 * launching, alarms, timers, flashlight, music, settings, calls, and SMS drafts.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar

    private val zaraUrl: String by lazy {
        val configured = "https://ais-dev-attsf5tjm2cwyzz5dtbl5x-405161763404.asia-southeast1.run.app"
        if (configured.startsWith("https://") || configured.startsWith("http://")) {
            configured
        } else {
            getString(R.string.zara_default_url)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        window.statusBarColor = ContextCompat.getColor(this, R.color.zara_navy)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.zara_navy)

        webView = findViewById(R.id.zaraWebView)
        progressBar = findViewById(R.id.zaraProgress)

        webView.setBackgroundColor(ContextCompat.getColor(this, R.color.zara_navy))
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
        }

        webView.addJavascriptInterface(ZaraNativeBridge(), "ZaraNativeBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    progressBar.visibility = View.GONE
                    showOfflineFallback()
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress in 1..99) {
                    progressBar.visibility = View.VISIBLE
                    progressBar.progress = newProgress
                } else {
                    progressBar.visibility = View.GONE
                }
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    val hasMic = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasMic) {
                        request.grant(request.resources)
                    } else {
                        ActivityCompat.requestPermissions(
                            this@MainActivity,
                            arrayOf(Manifest.permission.RECORD_AUDIO),
                            REQ_MIC_PERMISSION
                        )
                        request.deny()
                    }
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQ_MIC_PERMISSION
            )
        }

        webView.loadUrl(zaraUrl)
    }

    private fun showOfflineFallback() {
        val safeUrlDisplay = zaraUrl.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val html = """
            <!doctype html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <style>
                body { margin:0; padding:32px; background:#0C1023; color:#F1F5F9; font-family:sans-serif; display:flex; min-height:90vh; flex-direction:column; align-items:center; justify-content:center; text-align:center; }
                h1 { color:#22D3EE; font-size:28px; margin-bottom:10px; }
                p { color:#8A99B8; font-size:14px; line-height:1.6; max-width:340px; }
                a { margin-top:20px; display:inline-block; padding:12px 24px; border-radius:10px; background:#22D3EE; color:#06101F; text-decoration:none; font-weight:600; font-size:14px; }
              </style>
            </head>
            <body>
              <h1>ZARA AI</h1>
              <p>Could not connect to:<br/>$safeUrlDisplay</p>
              <p>Check your internet connection and tap Retry.</p>
              <a href="$safeUrlDisplay">Retry</a>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    inner class ZaraNativeBridge {

        @JavascriptInterface
        fun getBridgeVersion(): String = "2.0.0"

        @JavascriptInterface
        fun hasPermission(permission: String): Boolean {
            return ContextCompat.checkSelfPermission(
                this@MainActivity,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }

        @JavascriptInterface
        fun requestPermission(permission: String) {
            runOnUiThread {
                ActivityCompat.requestPermissions(
                    this@MainActivity,
                    arrayOf(permission),
                    REQ_BRIDGE_PERMISSION
                )
            }
        }

        @JavascriptInterface
        fun dispatchAction(payloadJson: String): String {
            return try {
                val payload = JSONObject(payloadJson)
                val type = payload.optString("type")
                val target = payload.optString("target")
                val detail = payload.optString("detail")

                when (type) {
                    "open_app" -> handleOpenApp(target)
                    "set_alarm" -> handleSetAlarm(target, detail)
                    "set_timer" -> handleSetTimer(target, detail)
                    "toggle_flashlight" -> handleTorch(target.equals("on", ignoreCase = true))
                    "play_music" -> handlePlayMusic(target.ifBlank { detail })
                    "search_web" -> handleSearchWeb(target.ifBlank { detail })
                    "open_settings" -> handleOpenSettings(target)
                    "call_contact" -> handleDial(target)
                    "send_message" -> handleSmsDraft(target, detail)
                    "toggle_bluetooth" -> handleOpenSettings("bluetooth")
                    else -> "Action prepared: $type"
                }
            } catch (e: Exception) {
                "Could not execute action: ${e.message ?: "unknown error"}"
            }
        }
    }

    private fun resolvePackageAlias(input: String): String {
        return when (input.lowercase().trim()) {
            "whatsapp", "واٹس ایپ", "व्हाट्सएप" -> "com.whatsapp"
            "youtube", "یوٹیوب", "यूट्यूब" -> "com.google.android.youtube"
            "maps", "google maps", "میپس", "मैप्स" -> "com.google.android.apps.maps"
            "spotify", "اسپاٹیفائی", "स्पॉटिफाई" -> "com.spotify.music"
            "chrome", "کروم", "क्रोम" -> "com.android.chrome"
            "clock", "کلاک", "क्लॉक" -> "com.google.android.deskclock"
            "calculator", "کیلکولیٹر", "कैलकुलेटर" -> "com.google.android.calculator"
            else -> input
        }
    }

    private fun handleOpenApp(appNameOrPackage: String): String {
        val target = resolvePackageAlias(appNameOrPackage)
        if (target == "android.media.action.IMAGE_CAPTURE" || target.equals("camera", true)) {
            startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            return "Opened Camera"
        }
        if (target == "android.settings.SETTINGS" || target.equals("settings", true)) {
            return handleOpenSettings("")
        }
        val launchIntent = packageManager.getLaunchIntentForPackage(target)
            ?: return "App not installed on this device: $target"
        startActivity(launchIntent)
        return "Launched $appNameOrPackage"
    }

    private fun handleSetAlarm(timeSpec: String, label: String): String {
        val parts = timeSpec.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "ZARA Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        startActivity(intent)
        return "Opened alarm for %02d:%02d".format(hour, minute)
    }

    private fun handleSetTimer(durationInput: String, label: String): String {
        val seconds = durationInput.filter { it.isDigit() }.toIntOrNull() ?: 600
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "ZARA Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        startActivity(intent)
        return "Started timer for $seconds seconds"
    }

    private fun handleTorch(enabled: Boolean): String {
        val manager = getSystemService(CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull() ?: return "No camera flash found."
        manager.setTorchMode(cameraId, enabled)
        return if (enabled) "Flashlight turned on." else "Flashlight turned off."
    }

    private fun handlePlayMusic(query: String): String {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
        }
        startActivity(intent)
        return "Searching music: $query"
    }

    private fun handleSearchWeb(query: String): String {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
        }
        startActivity(intent)
        return "Searching web: $query"
    }

    private fun handleOpenSettings(section: String): String {
        val action = when (section.lowercase()) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        startActivity(Intent(action))
        return "Opened Android settings"
    }

    private fun handleDial(phoneOrName: String): String {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneOrName"))
        startActivity(intent)
        return "Opened dialer for $phoneOrName"
    }

    private fun handleSmsDraft(recipient: String, body: String): String {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$recipient")).apply {
            putExtra("sms_body", body)
        }
        startActivity(intent)
        return "Prepared message draft for $recipient"
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        private const val REQ_MIC_PERMISSION = 101
        private const val REQ_BRIDGE_PERMISSION = 202
    }
}
