#!/bin/sh
# Mesures indicatives sur émulateur (CI) avec la variante « benchmark » (R8, non débogable) :
# démarrage à froid de l'accueil (am start -W, 5 essais), mémoire (dumpsys meminfo) et
# activité de fond (alarmes, verrous de réveil, services, tâches planifiées : attendu 0).
# Les chiffres d'un émulateur x86_64 ne remplacent pas une mesure sur appareil réel.
set -u
PKG=com.fasosoft.fasolauncher.benchmark
ACT=$PKG/org.fasolauncher.app.feature.home.HomeActivity
APK=$(ls app/build/outputs/apk/benchmark/*.apk | head -1)
OUT=perf.txt
adb install -r "$APK" > /dev/null
SDK=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
if [ "$SDK" -ge 29 ]; then
  adb shell cmd role add-role-holder android.app.role.HOME $PKG > /dev/null 2>&1
else
  adb shell cmd package set-home-activity $ACT > /dev/null 2>&1
fi
{
  echo "API $SDK"
  echo "APK $(stat -c %s "$APK") octets"
} > $OUT
# Premier lancement : création de la disposition initiale (non compté).
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME -n $ACT > /dev/null
sleep 4
cold_starts() {
  for i in 1 2 3 4 5; do
    adb shell am force-stop $PKG
    sleep 2
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME -n $ACT | tr -d '\r' | grep -E "TotalTime" | sed "s/^/$1 $i : /" >> $OUT
  done
}
# Juste après l'installation : code interprété / compilé à la volée.
cold_starts "froid, non compilé"
# Après compilation guidée par profil (état atteint par un téléphone après l'optimisation
# en arrière-plan, ou dès l'installation via le Play Store).
adb shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE $PKG/androidx.profileinstaller.ProfileInstallReceiver > /dev/null 2>&1
sleep 2
adb shell cmd package compile -f -m speed-profile $PKG > /dev/null 2>&1
cold_starts "froid, compilé"
# Diagnostic d'un démarrage à froid : jalons du système (journal « events »), puis durée des
# phases des premières images (gfxinfo framestats, en ms), et écran Réglages de l'appli
# (Compose, sans fenêtre de fond d'écran) pour comparaison.
adb shell am force-stop $PKG
sleep 2
adb logcat -c
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME -n $ACT > /dev/null
sleep 3
{
  echo "--- jalons (logcat events + Displayed)"
  adb logcat -d -v time -b events | tr -d '\r' | grep -E "am_proc_start|am_proc_bound|am_restart_activity|am_on_resume_called|am_activity_launch_time|wm_on_create_called|wm_on_resume_called" | grep -E "$PKG|Home" | head -12
  adb logcat -d -v time | tr -d '\r' | grep -E "Displayed $PKG|Fully drawn" | head -3
  echo "--- premières images, ms : attente vsync | entrées+animations | mesure+disposition | enregistrement du dessin | synchro | rendu GPU | total"
  adb shell dumpsys gfxinfo $PKG framestats | tr -d '\r' | awk -F, '/---PROFILEDATA---/{p=!p; next} p && $2 ~ /^[0-9]+$/ {n++; if (n<=5) printf "image %d (drapeaux %s) : %.0f | %.0f | %.0f | %.0f | %.0f | %.0f | %.0f\n", n, $1, ($6-$2)/1e6, ($8-$6)/1e6, ($9-$8)/1e6, ($10-$9)/1e6, ($12-$11)/1e6, ($14-$12)/1e6, ($14-$2)/1e6}'
} >> $OUT
for i in 1 2 3; do
  adb shell am force-stop $PKG
  sleep 2
  adb shell am start -W -n $PKG/org.fasolauncher.app.feature.settings.SettingsActivity | tr -d '\r' | grep -E "TotalTime" | sed "s/^/froid Réglages Faso $i : /" >> $OUT
done
# Étalon : l'application Paramètres du système, sur le même émulateur, pour situer la vitesse
# de la machine (un émulateur à rendu logiciel peut être plusieurs fois plus lent qu'un téléphone).
for i in 1 2 3; do
  adb shell am force-stop com.android.settings
  sleep 2
  adb shell am start -W -n com.android.settings/.Settings | tr -d '\r' | grep -E "TotalTime" | sed "s/^/étalon Paramètres système $i : /" >> $OUT
done
# Étalon d'écran d'accueil : le launcher fourni avec l'image système, rendu écran d'accueil par
# défaut puis démarré à froid exactement comme Faso Launcher. Faso Launcher est ensuite rétabli.
OTHER=$(adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tr -d '\r ' | grep "/" | grep -v -e "^$PKG" -e "^com.fasosoft.fasolauncher" -e "^com.android.settings" | head -1)
if [ -n "$OTHER" ]; then
  OTHER_PKG=${OTHER%%/*}
  echo "étalon launcher système : $OTHER" >> $OUT
  set_home() {
    if [ "$SDK" -ge 29 ]; then adb shell cmd role add-role-holder android.app.role.HOME "${1%%/*}" > /dev/null 2>&1
    else adb shell cmd package set-home-activity "$1" > /dev/null 2>&1; fi
  }
  set_home "$OTHER"
  adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME -n "$OTHER" > /dev/null
  sleep 4
  for i in 1 2 3; do
    adb shell am force-stop "$OTHER_PKG"
    sleep 2
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME -n "$OTHER" | tr -d '\r' | grep -E "TotalTime" | sed "s/^/étalon launcher système $i : /" >> $OUT
  done
  set_home "$ACT"
  adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME -n $ACT > /dev/null
fi
adb shell input keyevent KEYCODE_HOME
sleep 5
adb shell dumpsys meminfo $PKG | tr -d '\r' | grep -E "TOTAL PSS|TOTAL RSS|^ +TOTAL " | head -3 >> $OUT
# Accueil au repos depuis 5 s : aucune activité de fond ne doit être enregistrée par le paquet.
{
  echo "alarmes : $(adb shell dumpsys alarm | grep -c "$PKG")"
  echo "verrous de réveil : $(adb shell dumpsys power | grep -i "wake" | grep -c "$PKG")"
  echo "tâches planifiées : $(adb shell dumpsys jobscheduler | grep -c "u0a.*$PKG")"
  echo "services en cours : $(adb shell dumpsys activity services "$PKG" | grep -c "ServiceRecord")"
} >> $OUT
cat $OUT
