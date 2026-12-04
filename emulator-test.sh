#!/bin/bash
mkdir -p out
APK=app/build/outputs/apk/debug/app-debug.apk
adb install -r $APK > out/install.txt 2>&1
adb shell pm grant com.mahmoud.mawaeedi android.permission.POST_NOTIFICATIONS >> out/install.txt 2>&1
adb logcat -c
adb shell am start -W -n com.mahmoud.mawaeedi/.MainActivity > out/start.txt 2>&1
sleep 6
adb exec-out screencap -p > out/1-main.png
adb logcat -d > out/logcat-launch.txt
adb shell pidof com.mahmoud.mawaeedi > out/pid-after-launch.txt 2>&1
adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml out/u1.xml >/dev/null 2>&1
# dismiss intro dialog if any, then tap test button
python3 - <<'P' > out/tap.txt
import re,subprocess
x=open('out/u1.xml',encoding='utf8').read() if __import__('os').path.exists('out/u1.xml') else ''
def center(txt):
    for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
        if txt in m.group(1):
            a=list(map(int,m.groups()[1:])); return (a[0]+a[2])//2,(a[1]+a[3])//2
for t in ['لاحقاً']:
    c=center(t)
    if c: subprocess.call(['adb','shell','input','tap',str(c[0]),str(c[1])]); print('dismissed',c)
P
sleep 2
adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml out/u2.xml >/dev/null 2>&1
python3 - <<'P' >> out/tap.txt
import re,subprocess
x=open('out/u2.xml',encoding='utf8').read()
for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
    if 'تجربة' in m.group(1):
        a=list(map(int,m.groups()[1:])); c=((a[0]+a[2])//2,(a[1]+a[3])//2)
        subprocess.call(['adb','shell','input','tap',str(c[0]),str(c[1])]); print('tapped test',c); break
P
sleep 3
adb shell dumpsys alarm | grep -i -B1 -A4 mawaeedi > out/alarm-scheduled.txt
sleep 14
adb exec-out screencap -p > out/2-ring.png
adb shell dumpsys activity services com.mahmoud.mawaeedi > out/services.txt 2>&1
adb shell dumpsys audio | grep -i -A3 "mawaeedi" > out/audio.txt 2>&1
adb shell dumpsys notification | grep -i -A8 "pkg=com.mahmoud.mawaeedi" > out/notif.txt 2>&1
adb logcat -d > out/logcat-ring.txt
adb shell pidof com.mahmoud.mawaeedi > out/pid-after-ring.txt 2>&1
# add real appointment 3 min ahead via prefs is hard; test reboot persistence with a test alarm created 5 min ahead
adb shell am force-stop com.mahmoud.mawaeedi
adb shell am start -n com.mahmoud.mawaeedi/.MainActivity
sleep 3
adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml out/u3.xml >/dev/null 2>&1
adb exec-out screencap -p > out/3-main-again.png
adb logcat -d | grep -E "AndroidRuntime|FATAL|mawaeedi" > out/logcat-final.txt
