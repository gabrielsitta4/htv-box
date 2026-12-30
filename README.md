# htv-box

[![Android](https://img.shields.io/badge/Android-9%2B-3ddc84?style=for-the-badge)](https://developer.android.com/)
[![Version](https://img.shields.io/github/v/release/gabrielsitta4/htv-box?label=version&color=54a3d8&style=for-the-badge)](https://github.com/gabrielsitta4/htv-box/releases)
[![License](https://img.shields.io/badge/license-MIT-green?style=for-the-badge)](LICENSE)

A simple home screen for HTV Android boxes (H7 and H8). It has one large card that opens the Brasil TV app already installed on the box, plus the app list and the settings. The interface is in English or Portuguese, following the box language.

![Home](screenshots/home.png)

![Top bar](screenshots/top-bar.png)

An HTTP service on port 8765 opens the app remotely (`http://BOX_IP:8765/open`), for example from [tv-home](https://github.com/gabrielsitta4/tv-home) on an LG TV.

This repository has only the launcher. Brasil TV is a third-party app and is not included. This project is not affiliated with HTV or Brasil TV.

## Security warning

The firmware of these boxes ships with a backdoor that cannot be removed without root. Keep the box on an isolated or guest network, and do not open port 8765 to the internet, because it has no password.

## Install

1. Turn on ADB in the box: install [Activity Launcher](https://github.com/ActivityLauncher/ActivityLauncher) from a USB drive, search `tv.settings` and open `com.android.tv.settings.system.development.DevelopmentActivity`. Turn on USB debugging and network ADB debugging.
2. On the PC, install adb and run `adb connect BOX_IP:5555`. Accept "Always allow" on the TV.
3. Download the APK from [Releases](https://github.com/gabrielsitta4/htv-box/releases) and put it in `dist/`.
4. Read `scripts/apply.sh`, run `scripts/apply.sh BOX_IP` and reboot the box.

`apply.sh` does more than install the launcher. It disables the factory launcher and other preinstalled apps, uninstalls a few (Speedtest, ES File Explorer, YouCine TV, Activity Launcher), and turns off animations, location and the screensaver. Edit the lists at the top if you use any of them.

To install or update only the launcher:

```sh
adb -s BOX_IP:5555 install -r dist/BrasilTVHome-vN.apk
```

## Build

Needs JDK 17 and the Android SDK with `build-tools/android-13` and `platforms/android-13` (default path `~/Android/Sdk`, or set `ANDROID_SDK`).

Create a signing key once:

```sh
mkdir -p ~/.config/htv-launcher && cd ~/.config/htv-launcher
openssl rand -hex 24 > storepass
keytool -genkeypair -keystore key.jks -storepass:file storepass -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=launcher
```

Then run `scripts/build.sh`. The signed APK goes to `dist/`. An APK signed with your key cannot update one signed with another key, so uninstall the old one first.

To use your own card art, put a 1120x630 PNG in `local-res/drawable-nodpi/card_art.png`. That folder stays out of git.

## Revert

`adb shell pm enable --user 0 PACKAGE` for each disabled app, then:

```sh
adb shell pm enable --user 0 com.supernet.hlauncher
adb shell pm set-home-activity com.supernet.hlauncher/com.supernet.hlauncher.MainActivity
```
