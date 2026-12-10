#!/bin/sh
# Minimal Gradle wrapper — resolves the distribution from
# gradle/wrapper/gradle-wrapper.properties via GradleWrapperMain.
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$WRAPPER_JAR" ]; then
  echo "gradle-wrapper.jar missing from $WRAPPER_JAR" >&2
  exit 1
fi
exec java ${JAVA_OPTS:-} -Dorg.gradle.appname=gradlew \
  -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
