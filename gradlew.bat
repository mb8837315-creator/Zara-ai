@rem Gradle startup script for Windows
@echo off
setlocal
set DIRNAME=%~dp0
set CLASSPATH=%DIRNAME%gradle\wrapper\gradle-wrapper.jar

if not exist "%CLASSPATH%" (
  where gradle >nul 2>nul
  if %ERRORLEVEL% equ 0 (
    gradle %*
    exit /b %ERRORLEVEL%
  )
  echo ERROR: gradle\wrapper\gradle-wrapper.jar is missing.
  echo Open this project in Android Studio or use .github\workflows\build-apk.yml on GitHub Actions.
  exit /b 1
)

java -Xmx1536m "-Dorg.gradle.appname=gradlew" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
