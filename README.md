# ZARA AI — Android Studio Project

Complete Android Studio (Kotlin) project wrapping **ZARA AI** (English, Urdu, Hindi) with secure Android permissions, app launching, smart commands, and a ready-to-run **GitHub Actions cloud APK builder**.

Preconfigured Assistant URL:
`https://ais-dev-attsf5tjm2cwyzz5dtbl5x-405161763404.asia-southeast1.run.app`

---

## Option 1: Build APK in the Cloud (No Computer Needed!)

1. Extract this ZIP or upload the contents of `ZARA-AI-Android/` into a new **GitHub repository** (you can upload directly in the GitHub web browser or mobile app).
2. Make sure the hidden folder `.github/workflows/build-apk.yml` is included in the repository root.
3. Open your repository on GitHub and go to **Actions → Build ZARA AI APK**.
4. Click **Run workflow** (or push to `main`). GitHub Actions installs Java 17, Android SDK, and Gradle 8.7 automatically—no local PC required!
5. When the workflow finishes (about 2–3 minutes), scroll down to **Artifacts** and download **ZARA-AI-debug-apk**.
6. Unzip and install `app-debug.apk` on your Android phone (Android 8.0 / API 26 or newer).

---

## Option 2: Build APK with Codemagic (Alternative Cloud Builder)

1. Connect the same GitHub repository to **codemagic.io** (free tier works from a mobile browser).
2. Codemagic automatically detects the included `codemagic.yaml` workflow (`zara-android-debug`).
3. Start the build—it installs Android SDK 34 and Gradle 8.7 if `gradle-wrapper.jar` is absent, then outputs `app-debug.apk` for download.

---

## Option 3: Open in Android Studio

1. Open Android Studio and choose **Open → ZARA-AI-Android**.
2. Wait for **Gradle Sync** to finish (Android Studio automatically fetches Gradle 8.7 and generates `gradle-wrapper.jar` if needed).
3. Connect your Android phone with USB Debugging enabled and press **Run**.

---

## Included Project Files

- `.github/workflows/build-apk.yml` — Automated GitHub Actions cloud APK build workflow
- `codemagic.yaml` — Ready-to-run Codemagic cloud APK build configuration
- `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` — Root Gradle config
- `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.properties` — Gradle 8.7 wrapper scripts
- `app/build.gradle.kts` — Android app module (`minSdk = 26`, `targetSdk = 34`, JDK 17)
- `app/proguard-rules.pro` — Preserves `@JavascriptInterface` bridge methods
- `app/src/main/AndroidManifest.xml` — Permissions + Android 11+ `<queries>` for launching apps
- `app/src/main/java/com/zara/personalassistant/MainActivity.kt` — WebView + `ZaraNativeBridge`
- `app/src/main/res/layout/activity_main.xml` — Midnight-navy WebView layout + cyan progress bar
- `app/src/main/res/values/` — `colors.xml`, `strings.xml`, `themes.xml`
- `app/src/main/res/xml/network_security_config.xml` — HTTPS-only security policy
- `app/src/main/res/drawable/` & `mipmap-anydpi-v26/` — Adaptive cyan ZARA launcher icon

## Updating the Backend URL

To point the APK to a different deployed ZARA AI web server URL later, edit `app/src/main/res/values/strings.xml` and `zaraUrl` in `MainActivity.kt`, then re-run your cloud build workflow.
