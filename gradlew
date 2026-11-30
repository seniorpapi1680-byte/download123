#!/usr/bin/env sh
# Gradle start up script for UN*X

APP_HOME=$(
  cd -P -- "$(dirname -- "$0")" && pwd -P
) || exit

APP_BASE_NAME=${0##*/}
MAX_FD=maximum

warn () {
    echo "$*"
} >&2

die () {
    echo
    echo "$*"
    echo
    exit 1
} >&2

case "$(uname)" in
  CYGWIN* )
    cygwin=true
    ;;
  MINGW* )
    mingw=true
    ;;
  Darwin* )
    darwin=true
    ;;
  msys* )
    msys=true
    ;;
  MINGW64* )
    mingw64=true
    ;;
  MINGW32* )
    mingw32=true
    ;;
esac

if [ -n "$JAVA_HOME" ] ; then
    case "$(uname)" in
      Darwin* )
        [ -x "$JAVA_HOME/Contents/Home/bin/java" ] && JAVA_HOME="$JAVA_HOME/Contents/Home"
        ;;
    esac
    if [ ! -x "$JAVA_HOME/bin/java" ] ; then
        die "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME"
    fi
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD="java"
    if ! command -v java >/dev/null 2>&1 ; then
        die "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH."
    fi
fi

exec "$JAVACMD" "-Xmx2048m" "-Dfile.encoding=UTF-8" -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
