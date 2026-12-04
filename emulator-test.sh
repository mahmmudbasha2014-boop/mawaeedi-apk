#!/bin/bash
mkdir -p out
P=com.mahmoud.mawaeedi
# ---- v1.0 (what the user installed): does it launch?
adb install -r v10.apk > out/v10-install.txt 2>&1
adb shell pm grant $P android.permission.POST_NOTIFICATIONS >/dev/null 2>&1
adb shell cmd locale set-app-locales $P --locales ar-EG > out/v10-locale.txt 2>&1
adb logcat -c
adb shell am start -W -n $P/.MainActivity > out/v10-start.txt 2>&1
sleep 6
adb exec-out screencap -p > out/v10-main.png
adb logcat -d | grep -E "FATAL EXCEPTION|Caused by|SecurityException.*mawaeedi|at com.mahmoud" | head -30 > out/v10-crash.txt
adb shell pidof $P > out/v10-pid.txt 2>&1
adb uninstall $P >/dev/null 2>&1
# ---- current build
APK=app/build/outputs/apk/debug/app-debug.apk
adb install -r $APK > out/install.txt 2>&1
adb shell pm grant $P android.permission.POST_NOTIFICATIONS >> out/install.txt 2>&1
adb shell cmd locale set-app-locales $P --locales ar-EG > out/locale.txt 2>&1
adb logcat -c
adb shell am start -W -n $P/.MainActivity > out/start.txt 2>&1
sleep 6
adb exec-out screencap -p > out/1-main.png
adb shell pidof $P > out/pid-launch.txt 2>&1
tapt() { # tap element containing text $1 using fresh dump
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml out/u.xml >/dev/null 2>&1
  python3 - "$1" <<'P'
import re,subprocess,sys
x=open('out/u.xml',encoding='utf8').read()
for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
    if sys.argv[1] in m.group(1):
        a=list(map(int,m.groups()[1:])); c=((a[0]+a[2])//2,(a[1]+a[3])//2)
        subprocess.call(['adb','shell','input','tap',str(c[0]),str(c[1])]); print('tapped',sys.argv[1],c); break
else: print('NOT FOUND',sys.argv[1])
P
}
tapt 'لاحقاً' > out/tap.txt; sleep 1
# add a real appointment through the edit screen
tapt 'موعد جديد' >> out/tap.txt; sleep 2
adb exec-out screencap -p > out/2-edit.png
tapt 'حفظ' >> out/tap.txt; sleep 2
adb exec-out screencap -p > out/3-after-save.png
adb shell pidof $P > out/pid-after-save.txt 2>&1
adb shell dumpsys alarm | grep -B2 -A6 "$P" | head -40 > out/alarm-after-save.txt
# test button
tapt 'تجربة' >> out/tap.txt
sleep 16
adb exec-out screencap -p > out/4-ring.png
adb shell pidof $P > out/pid-after-ring.txt 2>&1
adb shell dumpsys activity services $P > out/services.txt 2>&1
adb shell dumpsys audio | grep -iE "mawaeedi|AudioPlaybackConfiguration" | head -10 > out/audio.txt 2>&1
adb shell dumpsys notification --noredact | grep -A12 "pkg=$P" | head -30 > out/notif.txt 2>&1
adb logcat -d | grep -E "FATAL EXCEPTION|Caused by|at com.mahmoud|SecurityException" | head -40 > out/crash.txt
# simulate reboot broadcast: alarms cleared then BOOT_COMPLETED must restore
adb shell am force-stop $P
adb shell dumpsys alarm | grep -c "$P" > out/alarms-after-forcestop.txt
adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p $P > out/boot-bc.txt 2>&1
sleep 3
adb shell dumpsys alarm | grep -B2 -A6 "$P" | head -30 > out/alarm-after-boot.txt
adb shell dumpsys alarm | grep -c "$P" > out/alarms-after-boot.txt
adb logcat -d | grep -E "FATAL EXCEPTION" | head > out/crash2.txt
