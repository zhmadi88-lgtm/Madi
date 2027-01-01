#!/usr/bin/env bash
# Сборка APK напрямую инструментами Android SDK, без Gradle и без скачивания зависимостей.
# Нужно: JDK и Android SDK с platforms;android-35 и build-tools;35.0.0.
# Ключ подписи: переменные KEYSTORE (путь к .jks), KEYSTORE_PASS (пароль), KEY_ALIAS (по умолчанию energetik).
# Если файла ключа нет, он будет создан. Ключ не кладите в репозиторий: без него нельзя обновить приложение поверх старого.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BT="$SDK/build-tools/35.0.0"
AJ="$SDK/platforms/android-35/android.jar"
: "${KEYSTORE_PASS:?Задайте пароль ключа в переменной KEYSTORE_PASS}"
KEYSTORE="${KEYSTORE:-$HOME/.android/energetik-pro.jks}"
KEY_ALIAS="${KEY_ALIAS:-energetik}"
VERSION_CODE="${VERSION_CODE:-1}"
VERSION_NAME="${VERSION_NAME:-1.0}"
OUT=build-manual
# Версия для компьютера: тот же файл, открывается в любом браузере
cp app/src/main/assets/index.html download/EnergetikPRO.html
rm -rf "./$OUT"
mkdir -p "$OUT/res" "$OUT/classes" "$OUT/dex" "$OUT/gen"

"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJ" --manifest app/src/main/AndroidManifest.xml \
  -A app/src/main/assets --java "$OUT/gen" --min-sdk-version 24 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" "$OUT/res/res.zip"
javac -source 8 -target 8 -nowarn -Xlint:-options -bootclasspath "$AJ" -d "$OUT/classes" \
  $(find app/src/main/java "$OUT/gen" -name '*.java')
"$BT/d8" --release --min-api 24 --lib "$AJ" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -j ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KEYSTORE_PASS" -keypass "$KEYSTORE_PASS" \
    -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Energetik PRO"
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASS --key-pass env:KEYSTORE_PASS \
  --ks-key-alias "$KEY_ALIAS" --out EnergetikPRO.apk "$OUT/aligned.apk"
"$BT/apksigner" verify EnergetikPRO.apk && echo "Готово: EnergetikPRO.apk"
