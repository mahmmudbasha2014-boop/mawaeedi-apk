#!/bin/bash
mkdir -p out
P=com.mahmoud.mawaeedi
APK=app/build/outputs/apk/debug/app-debug.apk
shot() { adb exec-out screencap -p > out/$1.png; }
dumpui() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml out/u.xml >/dev/null 2>&1; }
tapt() {
  dumpui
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
diag() { adb shell "run-as $P sh -c 'cat shared_prefs/*.xml'" > out/prefs-$1 2>&1; grep -o 'name="diag">[^<]*' out/prefs-$1 | sed 's/&#10;/\n/g' > out/$1; }
adb shell cmd locale set-app-locales $P --locales ar-EG >/dev/null 2>&1
adb install -r $APK > out/install.txt 2>&1
adb shell pm revoke $P android.permission.POST_NOTIFICATIONS >/dev/null 2>&1
adb shell cmd locale set-app-locales $P --locales ar-EG > out/locale.txt 2>&1
adb logcat -c
# ---- A: first launch without notification permission
adb shell am start -W -n $P/.MainActivity > out/start.txt 2>&1
sleep 5
shot A1-first-launch
shot A1b
adb shell input keyevent 4; sleep 1
shot A2-perm-page-no-notif
adb shell input keyevent 4; sleep 1
shot A3-main-banner
# ---- B: permission granted, 10-second test button, app in foreground
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity > out/start2.txt 2>&1
sleep 3
shot B1-main
tapt 'تجربة' >> out/tap.txt
sleep 15
shot B2-ring-foreground
diag diag-B.txt
adb shell dumpsys audio | grep -iE "mawaeedi|AudioPlaybackConfiguration|player" | head -10 > out/audio-B.txt 2>&1
adb shell dumpsys notification --noredact | grep -A10 "pkg=$P" | head -30 > out/notif-B.txt 2>&1
tapt 'إيقاف' >> out/tap.txt; sleep 2
# ---- C: app in background (home) + screen off
adb shell am force-stop $P; adb shell am start -W -n $P/.MainActivity > /dev/null 2>&1; sleep 3
shot C0-before
tapt 'تجربة التنبيه بعد' >> out/tap.txt
sleep 1
adb shell input keyevent 3
adb shell input keyevent 26
sleep 14
shot C1-ring-screen-off-background
diag diag-C.txt
adb shell dumpsys audio | grep -iE "mawaeedi|AudioPlaybackConfiguration|player" | head -10 > out/audio-C.txt 2>&1
adb shell dumpsys power | grep -E "mWakefulness=|Display Power" > out/power-C.txt 2>&1
adb logcat -d | grep -E "FATAL EXCEPTION|Caused by|at com.mahmoud|SecurityException" | head -40 > out/crash.txt
# ---- D: reboot receiver
adb shell am force-stop $P
adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p $P > out/boot-bc.txt 2>&1
sleep 2; adb shell dumpsys alarm | grep -c "$P" > out/alarms-after-boot.txt
adb shell dumpsys activity services $P | grep -E 'GuardService|RingService' | head > out/services-end.txt
# ---- E: swipe app away from recents, alarm must still ring
adb shell am start -W -n $P/.MainActivity >/dev/null 2>&1; sleep 3
tapt 'تجربة التنبيه بعد' >> out/tap.txt
sleep 1
adb shell input keyevent 3; sleep 1
adb shell am kill $P
sleep 14
shot E1-after-kill
adb shell dumpsys audio | grep -c 'state:started' > out/audio-E.txt
adb shell dumpsys notification --noredact | grep -E 'pkg=com.mahmoud' | head -3 > out/notif-E.txt
# ---- F: v1.8 features: early heads-up + snooze choice (seeded appointment)
adb shell am force-stop $P
NOW=$(adb shell date +%s | tr -d '\r')
python3 - "$NOW" <<'P'
import sys,json
now=int(sys.argv[1])*1000
a=[{"id":424242,"title":"اختبار مبكر","notes":"ن","time":now+100000,"sound":"","soundName":"","repeat":3,"enabled":True,"backup":False,"early":1,"snoozeAt":0}]
x='<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n<string name="list">'+json.dumps(a)+'</string>\n</map>\n'
open('out/appts.xml','w').write(x)
P
adb push out/appts.xml /data/local/tmp/appts.xml >/dev/null 2>&1
adb shell "run-as $P sh -c 'mkdir -p /data/user_de/0/$P/shared_prefs; true'"
adb shell "run-as $P sh -c 'cp /data/local/tmp/appts.xml /data/user_de/0/$P/shared_prefs/appts.xml'" > out/seed.txt 2>&1
adb shell am start -W -n $P/.MainActivity >/dev/null 2>&1
sleep 2
shot F0-seeded
sleep 45
adb shell dumpsys notification --noredact | grep -E "pkg=$P" | grep -o "channel=[a-z_]*" | sort | uniq > out/F-channels-at-early.txt
shot F1-early
adb shell cmd statusbar expand-notifications; sleep 1; shot F1b-shade; adb shell cmd statusbar collapse
sleep 60
shot F2-ring
tapt '5 د' >> out/tap.txt
sleep 2
shot F3-after-snooze
adb shell "run-as $P sh -c 'cat /data/user_de/0/$P/shared_prefs/appts.xml'" > out/F-prefs.txt 2>&1
# ---- G: v1.9 categories + filter
adb shell am force-stop $P
NOW=$(adb shell date +%s | tr -d '\r')
python3 - "$NOW" <<'P'
import sys,json
now=int(sys.argv[1])*1000
H=3600000
a=[{"id":1001,"title":"اجتماع الشغل","notes":"","time":now+2*H,"sound":"","soundName":"","repeat":0,"enabled":True,"backup":False,"early":0,"snoozeAt":0,"cat":1},
{"id":1002,"title":"دكتور الأسنان","notes":"","time":now+5*H,"sound":"","soundName":"","repeat":3,"enabled":True,"backup":False,"early":10,"snoozeAt":0,"cat":3},
{"id":1003,"title":"عيد ميلاد","notes":"","time":now+30*H,"sound":"","soundName":"","repeat":0,"enabled":True,"backup":False,"early":0,"snoozeAt":0,"cat":2}]
open('out/appts.xml','w').write('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n<string name="list">'+json.dumps(a)+'</string>\n</map>\n')
P
adb push out/appts.xml /data/local/tmp/appts.xml >/dev/null 2>&1
adb shell "run-as $P sh -c 'cp /data/local/tmp/appts.xml /data/user_de/0/$P/shared_prefs/appts.xml'"
adb shell am start -W -n $P/.MainActivity >/dev/null 2>&1; sleep 3
adb shell input keyevent 4; sleep 1
adb shell am start -W -n $P/.MainActivity >/dev/null 2>&1; sleep 2
shot G1-categories
tapt 'شغل' > out/tapG.txt; sleep 1
shot G2-filter-work
tapt 'نسخ احتياطي' >> out/tapG.txt; sleep 1
shot G3-backup-menu
adb shell input keyevent 4; sleep 1
adb shell am start -W -n $P/.EditActivity --el id 1001 >/dev/null 2>&1; sleep 2
shot G4-edit
adb logcat -d | grep -E "FATAL EXCEPTION" | head -5 > out/crashG.txt
