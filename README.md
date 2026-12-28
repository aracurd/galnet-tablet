# GalNet Tablet

Shows the GalNet News page from your PC full screen on an Android tablet. X4 and GalNet News run on the PC.

Needs Android 6 or later with Android System WebView 105 or later.

## Install

Open the [releases](https://github.com/aracurd/galnet-tablet/releases) on the tablet, download the APK and open it. Allow
your browser to install apps when Android asks. Newer releases install over older ones.

A debug build has a different signature, so uninstall it once before you install a release. You only lose the saved
address.

## Build

Build with JDK 17 or 21 (set `JAVA_HOME`). Gradle 8.11 does not run on Java 25.

    ./gradlew assembleDebug
    adb install -r app/build/outputs/apk/debug/app-debug.apk

## Connect

Wi-Fi: in X4, turn on Phone and tablet access for GalNet News under Settings > Extensions and restart X4. Enter the
address GalNet shows below its map. Anyone on the network can read the page, so use this at home only.

USB: run `adb reverse tcp:8474 tcp:8474` and enter `localhost`. Run it again after the tablet reconnects or adb restarts.

Press Back on the front page to change the address or close the app.

## Tests

    ./gradlew testDebugUnitTest lintDebug

## Publish a release

In the Actions tab choose Release, then Run workflow on `main`. Enter a version such as `1.0.1`, higher than every earlier
release, and tick Pre-release if it should not become the latest release. The workflow tests the app, builds the signed
APK and publishes it as `v1.0.1`.

The version code comes from the version: `1.2.3` becomes `1002003`.

The icon comes from GalNet News, see GALNET-LICENSE.txt.
