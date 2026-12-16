# SMART FLASH TV — Ultimate Edition

A native Android TV launcher (Kotlin + Jetpack Compose) with a **Google TV-style** and a **Fire TV-style** interface.
It runs on Android TV, Google TV and Fire TV devices, as well as Android phones and tablets (Android 7.0+).

## Features

| Area | What it does |
| --- | --- |
| Setup wizard | Welcome screen, TV brand selection (10 brands with OS notes), live USB/HDMI check, TV system selection |
| USB & HDMI check | Reads Android's real USB state (cable, charge-only vs. data mode, MTP/PTP/ADB), USB host devices, external displays (HDMI / USB-C DisplayPort) and USB debugging. Shows *Not connected / Checking / Connected / Unsupported* based on what Android reports, never on a guess |
| Google TV mode | Home (featured carousel, customizable rows), For You, Movies, TV Shows, Apps, Games, Library, Kids Mode, Search, Settings, Bluetooth |
| Fire TV mode | Home, Apps, Movies, Series, Search, Settings |
| Apps | Opens installed YouTube, Netflix, Disney+, Prime Video, Spotify, Twitch, a web browser and Android Settings. If an app isn't installed, it opens that service's official website instead and tells you. Add, remove and reorder shortcuts; every installed app is listed with favorites |
| Movies & series | Demo catalogue with genres, recommendations, watchlist, favorites and continue watching (real catalogues live inside each streaming app) |
| Games | Detects installed games, tracks recently played, favorite/shortcut games |
| Kids Mode | Separate colorful interface, only kids' titles and parent-approved apps, exit protected by a 4-digit parental PIN (Back is blocked too) |
| Bluetooth | Real Android Bluetooth: turn on, permissions, scan, live discovery results with signal strength, pair, forget (unpair), audio connect/disconnect where Android allows it, live connection status from system broadcasts |
| Virtual remote | System volume up/down/mute, play/pause, rewind, fast-forward, previous/next and stop for the app that is playing, Home, voice search (opens YouTube results), quick launch |
| Settings | TV system switch, brand, connection check, Bluetooth, remote, home-row toggles, animations, large text, parental controls, Android system settings shortcuts, reset |

All preferences are saved permanently on the device.

### Honest limits

- The app does **not** replace or flash a TV's operating system. Samsung (Tizen), LG (webOS), VIDAA and Roku TVs cannot run Android apps; plug in a Google TV / Fire TV streaming device over HDMI.
- Android does not let ordinary apps press arrow keys inside *other* apps, so the virtual remote controls volume and media playback (which do work across apps), not navigation inside other apps. On a TV, use the physical remote or a paired Bluetooth remote.
- On Android 9 and newer, some phones block apps from directly connecting or disconnecting Bluetooth audio. The app tells you when that happens and opens Android Bluetooth settings.

## Download the APK

1. Open the **Actions** tab of this repository.
2. Click the latest successful **Build Android APK** run (green check).
3. Scroll to **Artifacts** and download **SmartFlashTV-APK** (you must be signed in to GitHub).
4. Unzip it. It contains `SmartFlashTV.apk` (use this one) and `SmartFlashTV-debug.apk`.

To build again, open **Actions → Build Android APK → Run workflow**.

## Install

### Android phone or tablet
1. Copy `SmartFlashTV.apk` to the phone and open it.
2. When asked, allow **Install unknown apps** for your browser or file manager.
3. Tap **Install**, then **Open**.

### Google TV / Android TV
1. On the TV: **Settings → System → About → Android TV OS build**, then click it 7 times to turn on Developer options.
2. **Settings → Apps → Security & restrictions → Unknown sources** and allow your file manager (for example *File Commander* or *Downloader*).
3. Put `SmartFlashTV.apk` on a USB stick (or download it with *Downloader*), open it in the file manager and install.
4. SMART FLASH TV appears in your apps row.

### Fire TV
1. **Settings → My Fire TV → About**, then click the device name 7 times to turn on Developer options.
2. **Settings → My Fire TV → Developer options → Install unknown apps** and allow **Downloader**.
3. In Downloader, enter the APK's download link (or sideload with `adb install SmartFlashTV.apk`).

### With a computer (ADB)
```
adb connect <tv-ip-address>   # or USB cable with USB debugging on
adb install -r SmartFlashTV.apk
```

## Build locally

Requires JDK 17, Android SDK 34 and Gradle 8.9 (or Android Studio Koala+).

```
gradle assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

The release build is signed with the standard debug key so it installs directly. For Google Play, add your own signing config.

## Project layout

```
app/src/main/java/tv/smartflash/
  MainActivity.kt          navigation and app container
  data/                    saved preferences, app & demo catalogue
  system/                  Bluetooth, USB/HDMI checker, app launcher, remote control
  ui/                      theme, logo and shared components
  ui/screens/              setup, Google TV, Fire TV, apps, games, Bluetooth, remote, settings, kids
.github/workflows/build-apk.yml   builds the APK on every push
```
