#!/bin/sh
# Crée la clé d'importation (upload key) de Faso Launcher.
# À exécuter UNIQUEMENT sur votre propre ordinateur, jamais sur un serveur partagé ni dans le dépôt.
# Prérequis : keytool (fourni avec Java 17 ou plus récent).
#
# keytool demande lui-même les mots de passe et le nom du titulaire : rien n'est écrit dans
# l'historique du terminal. Avec Play App Signing, Google conserve la clé finale de l'application ;
# cette clé-ci ne sert qu'à envoyer les versions. Perdue, elle peut être réinitialisée auprès de
# Google, mais gardez-en deux copies hors ligne (clé USB, coffre de mots de passe).
set -eu
OUT=${1:-faso-launcher-upload.jks}
ALIAS=faso-launcher-upload
if [ -e "$OUT" ]; then
  echo "Le fichier $OUT existe déjà : abandon pour ne pas l'écraser." >&2
  exit 1
fi
keytool -genkeypair -v -keystore "$OUT" -storetype PKCS12 -alias "$ALIAS" \
  -keyalg RSA -keysize 4096 -validity 10000
echo
echo "Clé créée : $OUT (alias : $ALIAS)."
echo "Pour le secret GitHub FASO_UPLOAD_KEYSTORE_BASE64, copiez la sortie de :"
echo "  base64 -w0 $OUT        (Linux)"
echo "  base64 -i $OUT         (macOS)"
echo "Secrets à créer dans Settings > Environments > release :"
echo "  FASO_UPLOAD_KEYSTORE_BASE64, FASO_UPLOAD_STORE_PASSWORD,"
echo "  FASO_UPLOAD_KEY_ALIAS ($ALIAS), FASO_UPLOAD_KEY_PASSWORD"
echo "(format PKCS12 : le mot de passe de la clé est le même que celui du magasin)"
echo "Ne versionnez jamais ce fichier. Voir docs/PUBLICATION.md."
