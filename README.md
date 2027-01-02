# Madi

## Энергетик PRO

Конвертер единиц и инженерные калькуляторы для электрика и энергетика. Работает без интернета.

Вкладки: «Спросить ИИ» (вопросы по электрике к Claude, нужен свой ключ API Anthropic и интернет), расчёт нагрузок линии (кабель и автоматы на всё оборудование), журнал замеров тока и температуры с графиком, конвертер единиц, мощность и ток, закон Ома, сечение кабеля (подбор по нагрузке и проверка кабеля), выбор автомата, выбор УЗО, токи КЗ в сети 0,4 кВ, компенсация реактивной мощности, расход и стоимость электроэнергии.

Расчёты справочные. Окончательный выбор кабеля и защиты выполняйте по ПУЭ.

### Где что лежит

- `app/src/main/assets/index.html` — всё приложение: интерфейс и расчёты (HTML + JavaScript). Его можно открыть и в обычном браузере.
- `app/src/main/java/ru/energetik/pro/MainActivity.java` — Android-оболочка (WebView), которая показывает `index.html`.
- `app/src/main/res/` — иконка и темы.
- `download/EnergetikPRO.html` — версия для компьютера: открыть двойным щелчком в браузере (Chrome, Edge, Firefox). Обновляется при сборке APK.
- `build-apk.sh` — сборка APK инструментами Android SDK без Gradle.
- `build.gradle`, `settings.gradle`, `app/build.gradle` — проект для обычной сборки через Gradle / Android Studio.

### Сборка APK

Без Gradle (нужны JDK и Android SDK: `platforms;android-35`, `build-tools;35.0.0`):

```bash
export ANDROID_HOME=/путь/к/android-sdk
export KEYSTORE=~/.android/energetik-pro.jks   # ключ подписи, в репозиторий не класть
export KEYSTORE_PASS='ваш пароль'
./build-apk.sh
```

Через Gradle или Android Studio: откройте папку проекта и соберите `assembleRelease`. Путь к SDK укажите в `local.properties` (`sdk.dir=...`), этот файл в репозиторий не попадает.

Обновление поверх установленного приложения возможно только с тем же ключом подписи и большим `VERSION_CODE`.
