# Pretair Launcher

Легковесный 2D-лаунчер для **Meta Quest (Horizon OS)** на Jetpack Compose (Material 3 + Liquid Glass), работающий в широкоформатном плавающем окне **16:9**.

## Возможности

- **Широкоформатный старт 16:9** (`1280×720dp`) с поддержкой свободного изменения размера окна в Horizon OS.
- **Поддержка всех приложений Quest**, включая **Unknown Sources** (`CATEGORY_LAUNCHER`, `com.oculus.intent.category.VR`, `CATEGORY_INFO`).
- **Папки с 2×2 превью иконок**, переименование, перемещение между папками, быстрый поиск и фильтры `Все / VR / 2D`.
- **Два стиля интерфейса:**
  - **Material 3** — контрастные тональные поверхности с динамической подстройкой под акцентный цвет.
  - **Liquid Glass** — живой backdrop blur поверх обоев/GIF с градиентными бликами и подсветкой при наведении луча контроллера.
- **Свои обои (PNG / JPG / WebP / анимированные GIF)** с настраиваемым затемнением, масштабом интерфейса, прозрачностью и 8 акцентными цветами.
- **Часы и заряд батареи шлема** прямо в верхней панели.
- **Автозапуск** после включения (`BootReceiver`) и пробуждения шлема (`LauncherAccessibilityService` с защитой от зацикливания) + перехват выбранного системного ярлыка.
- **Автообновления из GitHub Releases:** при запуске проверяет свежий релиз, скачивает APK прямо в приложении с прогресс-баром и сразу открывает системный установщик Android.

## Установка на Meta Quest (PowerShell / ADB)

Скачайте последний `Pretair-Launcher-*.apk` из раздела [Releases](https://github.com/PlasmaXY11533/Pretair-Launcher/releases) и выполните:

```powershell
adb install -r Pretair-Launcher-v1.0.0.apk
adb shell appops set com.pretair.launcher SYSTEM_ALERT_WINDOW allow
adb shell settings put secure enabled_accessibility_services com.pretair.launcher/.system.LauncherAccessibilityService
```

## Как выпускать обновления

1. Увеличьте `versionCode` и `versionName` в `app/build.gradle.kts` (например, `1.1.0`).
2. Соберите подписанный релизный APK:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
3. Создайте новый GitHub Release с тегом `v1.1.0` и прикрепите `app/build/outputs/apk/release/app-release.apk`.
4. При следующем запуске Pretair Launcher на шлеме автоматически покажет плашку обновления и установит новую версию в один клик.

## Стек

- Kotlin, Jetpack Compose (Material 3)
- `kotlinx.serialization`, Kotlin Coroutines & `StateFlow`
- `Coil` (`coil-compose`, `coil-gif`) для фото и GIF-обоев
- `Haze` для аппаратного Liquid Glass размытия
- `minSdk = 29`, `targetSdk = 34`
