#!/bin/sh
# Gradle startup script for ZARA AI (POSIX / Linux / macOS / Cloud CI)
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$CLASSPATH" ]; then
  if command -v gradle >/dev/null 2>&1; then
    echo "gradle-wrapper.jar not found locally; running system gradle..."
    exec gradle "$@"
  else
    echo "ERROR: gradle/wrapper/gradle-wrapper.jar is missing."
    echo "Open this folder in Android Studio or run via the included GitHub Actions workflow (.github/workflows/build-apk.yml)."
    exit 1
  fi
fi

exec java -Xmx1536m -Dorg.gradle.appname="gradlew" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
