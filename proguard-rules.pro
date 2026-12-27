# Keep JavaScript bridge methods exposed to the ZARA AI WebView
-keepclassmembers class com.zara.personalassistant.MainActivity$ZaraNativeBridge {
    @android.webkit.JavascriptInterface <methods>;
}
