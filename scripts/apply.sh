#!/bin/sh
set -e
IP="$1"
[ -z "$IP" ] && { echo "usage: $0 BOX_IP"; exit 1; }
cd "$(dirname "$0")/.."
SDK_ADB=$HOME/Android/Sdk/platform-tools/adb
[ -x "$SDK_ADB" ] || SDK_ADB=adb
ADB=${ADB:-$SDK_ADB}
APK=$(ls -v dist/BrasilTVHome-v*.apk | tail -n 1)
"$ADB" connect "$IP:5555"
sleep 2
"$ADB" -s "$IP:5555" get-state >/dev/null 2>&1 || { echo "box $IP not reachable"; exit 1; }
PKGS="com.google.android.configupdater com.tv.hcontrol com.swl.classichtvmarket com.swl.cacheclean com.swl.bleupdate com.swl.app.kill.service com.droidlogic.updater com.droidlogic.mediacenter com.droidlogic.mboxsettings com.droidlogic.videoplayer com.android.test com.world.youcinetv com.android.documentsui com.assistant.voice com.android.music com.supernet.hlauncher com.google.android.tts com.android.vending com.google.android.syncadapters.calendar com.google.android.syncadapters.contacts com.android.providers.calendar com.google.android.feedback com.google.android.partnersetup com.android.deskclock com.android.camera2 com.android.gallery3d com.android.printspooler com.android.dreams.basic com.android.wallpaperpicker com.droidlogic.FileBrower com.droidlogic.miracast com.android.htmlviewer org.chromium.webview_shell com.android.hotspot2.osulogin com.android.bluetoothmidiservice com.android.dynsystem com.google.android.onetimeinitializer com.android.companiondevicemanager com.android.musicfx com.android.statementservice com.google.android.backuptransport com.android.backupconfirm com.android.sharedstoragebackup com.android.wallpaperbackup com.android.mtp"
for p in org.zwanoo.android.speedtest com.estrongs.android.pop com.world.youcinetv com.google.android.safetycore com.google.android.contactkeys com.google.android.verifier de.szalkowski.activitylauncher; do "$ADB" -s "$IP:5555" shell "pm uninstall $p" >/dev/null 2>&1 || true; done
"$ADB" -s "$IP:5555" install -r "$APK"
"$ADB" -s "$IP:5555" shell "appops set com.autostart.brasiliptv SYSTEM_ALERT_WINDOW allow && settings put global hdmi_control_one_touch_play_enabled 0"
"$ADB" -s "$IP:5555" shell "settings put global dropbox:SYSTEM_TOMBSTONE disabled; settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0; settings put secure location_mode 0; settings put secure screensaver_enabled 0; settings put global wifi_wakeup_enabled 0; settings put global wifi_networks_available_notification_on 0; settings put global activity_starts_logging_enabled 0; settings put global bluetooth_on 0"
"$ADB" -s "$IP:5555" shell "input keyevent KEYCODE_ENTER"
sleep 1
"$ADB" -s "$IP:5555" shell "pm set-home-activity com.autostart.brasiliptv/.HomeActivity"
for p in $PKGS; do printf '%s ' "$p"; "$ADB" -s "$IP:5555" shell "pm disable-user --user 0 $p" | tr -d '\r'; done
"$ADB" -s "$IP:5555" get-state >/dev/null 2>&1 || { echo "box $IP dropped during the run, run again"; exit 1; }
echo "done, reboot the box to see the launcher on boot"
