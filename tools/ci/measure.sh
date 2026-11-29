#!/bin/sh
# Mesures indicatives sur émulateur (CI) avec la variante « benchmark » (R8, non débogable) :
# démarrage à froid de l'accueil (am start -W, 5 essais), mémoire (dumpsys meminfo) et
# activité de fond (alarmes, verrous de réveil, services, tâches planifiées : attendu 0).
# Les chiffres d'un émulateur x86_64 ne remplacent pas une mesure sur appareil réel.
set -u
PKG=org.fasolauncher.app.benchmark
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
# Étalon : l'application Paramètres du système, sur le même émulateur, pour situer la vitesse
# de la machine (un émulateur à rendu logiciel peut être plusieurs fois plus lent qu'un téléphone).
for i in 1 2 3; do
  adb shell am force-stop com.android.settings
  sleep 2
  adb shell am start -W -n com.android.settings/.Settings | tr -d '\r' | grep -E "TotalTime" | sed "s/^/étalon Paramètres système $i : /" >> $OUT
done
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
