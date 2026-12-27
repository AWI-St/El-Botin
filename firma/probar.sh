#!/bin/bash
# Se ejecuta en el emulador de GitHub (probar.yml)
P=es.casa.botin; R=/tmp/r
foto() { adb exec-out screencap -p > $R/$1.png; }
abre() { adb shell am start -W -n $P/.MainActivity; }
{
echo "== APK definitivo"; adb install el-botin.apk; adb logcat -c; abre; sleep 12; foto 1-abre
adb shell input tap 540 700; sleep 3; foto 2-bodega
adb shell input keyevent BACK; sleep 1; adb shell input keyevent BACK; sleep 2; foto 3-atras
echo "Vivo: $(adb shell pidof $P)"
adb shell am force-stop $P; abre; sleep 6; foto 4-reabre
adb logcat -d | grep -E "FATAL|AndroidRuntime|chromium.*(ERROR|Uncaught)" | head -20
adb uninstall $P
echo "== Actualizador"; adb install /tmp/vieja.apk; adb logcat -c; abre; sleep 20
echo "Tras la primera apertura:"; adb shell run-as $P ls -l files
adb shell am force-stop $P; abre; sleep 8; foto 5-actualizada
echo "Tras reabrir:"; adb shell run-as $P ls -l files; adb shell run-as $P cat shared_prefs/act.xml
adb logcat -d | grep -E "FATAL|AndroidRuntime|chromium.*Uncaught" | head -20
} 2>&1 | tee $R/registro.txt
