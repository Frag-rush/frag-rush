# Frag Rush

Мобильная 2D-головоломка с тремя уровнями. Потяни оранжевый шар в сторону, противоположную броску, и отпусти. Пунктир показывает начало траектории.

На каждом уровне есть три броска. После промаха, если остались броски, шар возвращается на старт. После попадания в ретранслятор следующий уровень открывается автоматически. **Restart** или клавиша **R** на Mac начинают текущий уровень заново. Если броски закончились, нажми **Retry**. После третьего попадания **Play again** возвращает на первый уровень.

## Запуск на Mac

Открой папку проекта в IntelliJ IDEA или Android Studio и выбери JDK 17 для Gradle. Для запуска из терминала выполни в корне проекта:

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :lwjgl3:run
```

Для сборки Android нужны SDK Platform 36 и Build Tools 36.0.0. Индивидуальный путь к SDK можно указать в `local.properties`.

## Запуск на Android

Запусти эмулятор **FragRush** в Device Manager или подключи телефон с включённой отладкой по USB. Эмулятор также можно открыть в отдельном терминале:

```sh
"$HOME/Library/Android/sdk/emulator/emulator" -avd FragRush
```

В Android Studio выбери модуль `android` и нажми **Run**. Сборка и установка из терминала:

```sh
./gradlew :android:assembleDebug
"$ANDROID_HOME/platform-tools/adb" install -r android/build/outputs/apk/debug/android-debug.apk
"$ANDROID_HOME/platform-tools/adb" shell am start -n com.fragrush/com.fragrush.android.AndroidLauncher
```

APK поддерживает Android API 23 и выше.

## Код и тесты

- `core` — уровни, правила прохождения, управление, отрисовка и симуляция Box2D с фиксированным шагом.
- `lwjgl3` — запуск на настольном компьютере.
- `android` — запуск на Android и упаковка нативных библиотек.

`./gradlew :core:test` проверяет физику бросков, проходимость всех уровней, лимит попыток и переходы с реальным Box2D.

## Изменения и CI

Создавай рабочую ветку от `main` и открывай pull request в `main`. Перед слиянием дождись зелёной проверки **Build and test**.

GitHub Actions запускает тесты Box2D, собирает desktop-дистрибутив и Android APK для каждого pull request в `main` и после обновления `main`. Debug APK доступен в артефактах успешного запуска под именем `frag-rush-debug-apk`.
