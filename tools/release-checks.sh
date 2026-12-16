#!/usr/bin/env bash
# Проверки перед выпуском/релиз-кандидатом: подпись APK совпадает с последним выпуском (иначе не встанет поверх),
# версия Room не ниже, чем в последнем выпуске (иначе установленная ZENI не откроет базу).
set -euo pipefail
APK="$1"
AS=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)apksigner
NEW=$("$AS" verify --print-certs "$APK" | grep -m1 "SHA-256 digest" | awk '{print $NF}')
echo "Сертификат сборки: $NEW"
DB=$(grep -oP '^\s*version\s*=\s*\K\d+' moneta/src/main/java/com/kurmashev/moneta/data/AppDb.kt | head -1)
if gh release download --pattern 'moneta.apk' -D /tmp/prev 2>/dev/null; then
  OLD=$("$AS" verify --print-certs /tmp/prev/moneta.apk | grep -m1 "SHA-256 digest" | awk '{print $NF}')
  [ "$NEW" = "$OLD" ] || { echo "Подпись не совпадает с последним выпуском"; exit 1; }
  echo "Подпись совпадает с последним выпуском"
  PREV=$(gh release view --json body -q .body | grep -oP '^db: v\K\d+' | sort -n | tail -1 || true); PREV=${PREV:-10}   # до 13.12.2026 — Room v10; строк «db:» может быть несколько (в описании и от выпуска) — берём наибольшую
  echo "Room: выпуск v$PREV → сборка v$DB"
  [ "$DB" -ge "$PREV" ] || { echo "Версия БД ниже выпущенной — установленная ZENI не откроет базу"; exit 1; }
else
  echo "Выпусков нет — сравнивать не с чем"
fi
