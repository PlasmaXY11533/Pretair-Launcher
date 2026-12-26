# Pretair Launcher

**Pretair Launcher** — быстрый и красивый 2D-лаунчер для **Meta Quest (Horizon OS)** в широкоформатном окне **16:9**.

Соберите все любимые VR-игры, 2D-приложения и **Unknown Sources** в одном месте, разложите их по папкам и настройте внешний вид лаунчера под себя.

---

## Возможности

- **Все приложения в одном окне** — находит не только обычные приложения, но и VR-игры и сторонние APK из *Unknown Sources*.
- **Папки и порядок** — группируйте игры по папкам с превью 2×2, переименовывайте ярлыки, фильтруйте по `Все / VR / 2D` и мгновенно ищите нужное через быстрый поиск.
- **Два стиля интерфейса:**
  - **Material 3** — контрастная тёмная тема, мягко подстраивающаяся под выбранный акцентный цвет.
  - **Liquid Glass** — эффект полупрозрачного стекла с живым размытием фона и световыми бликами при наведении контроллера.
- **Персонализация** — ставьте любые **обои и анимированные GIF**, настраивайте их затемнение, масштаб плиток, прозрачность, силу размытия и один из 8 акцентных цветов.
- **Удобство в VR** — часы и заряд батареи шлема прямо в шапке лаунчера, крупные кнопки под луч контроллера и плавные анимации.
- **Автозапуск и быстрый вызов** — лаунчер может открываться сам после включения или пробуждения шлема, а также по нажатию на выбранный системный ярлык.
- **Автообновления** — при выходе новой версии в лаунчере появится уведомление: достаточно нажать **«Обновить»**, и приложение само скачает и запустит установку.

---

## Установка на Meta Quest

1. Скачайте последний файл `Pretair-Launcher-*.apk` со страницы **[Releases](https://github.com/PlasmaXY11533/Pretair-Launcher/releases)**.
2. Подключите шлем к ПК по USB (режим разработчика должен быть включён).
3. **Наденьте шлем и подтвердите запрос «Разрешить отладку по USB»** (отметьте *«Всегда разрешать с этого компьютера»*).
4. Установите APK через **SideQuest** (перетащите файл в окно SideQuest) или через **ADB** в PowerShell:

```powershell
adb install -r Pretair-Launcher-v1.1.0.apk
```

---

## Включение автозапуска (по желанию)

Чтобы лаунчер мог автоматически открываться после включения/сна шлема и перехватывать выбранный ярлык, выдайте ему права одним из двух способов:

### Способ 1: Через SideQuest (проще всего, без установки ADB)
1. Подключите шлем к ПК и откройте **SideQuest**.
2. В правом верхнем углу нажмите иконку терминала (**Run ADB commands** → **Custom Command**).
3. Выполните по очереди три команды:

```text
adb shell appops set com.pretair.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set com.pretair.launcher ACCESS_RESTRICTED_SETTINGS allow
adb shell pm grant com.pretair.launcher android.permission.WRITE_SECURE_SETTINGS
adb shell settings put secure enabled_accessibility_services com.pretair.launcher/.system.LauncherAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

### Способ 2: Через PowerShell (Windows)
Выполните в PowerShell:

```powershell
adb shell appops set com.pretair.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set com.pretair.launcher ACCESS_RESTRICTED_SETTINGS allow
adb shell pm grant com.pretair.launcher android.permission.WRITE_SECURE_SETTINGS
adb shell settings put secure enabled_accessibility_services com.pretair.launcher/.system.LauncherAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

> **Примечание:** выдать права нужно **только один раз** — при дальнейших автообновлениях Pretair они сохраняются. Команда `WRITE_SECURE_SETTINGS` дополнительно позволяет лаунчеру самому восстанавливать отслеживание пробуждения, если Horizon OS сбросит его после обновления системы.

> **Если PowerShell пишет `Имя "adb" не распознано`:**
> 1. Скачайте официальный [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) и распакуйте архив (например, в `C:\platform-tools`).
> 2. Откройте PowerShell прямо в этой папке и запускайте команды через `.\adb.exe` вместо `adb`, либо добавьте папку `platform-tools` в переменную среды Windows `PATH` (после чего перезапустите PowerShell).
>
> **Если ADB пишет `device unauthorized`:**
> Наденьте шлем и нажмите **«Разрешить»** в системном окне *«Разрешить отладку по USB»*.

Проверить статус прав можно в любой момент внутри лаунчера в разделе **Настройки → Статус разрешений**.

---

## Как пользоваться

1. Нажмите **«+ Добавить»** и отметьте нужные игры и приложения (можно фильтровать по *Unknown Sources* и *VR*).
2. Нажмите **«+ Папка»**, чтобы создать категорию (например, *VR Игры* или *Медиа*).
3. Удерживайте карточку или нажмите **⋮**, чтобы переместить приложение в папку, переименовать или убрать с главного экрана.
4. Откройте **Настройки** (иконка шестерёнки), чтобы выбрать стиль **Material 3 / Liquid Glass**, поставить свои обои или GIF, настроить автозапуск или включить вкладку **«Системные процессы»** в разделе *Специальные расширения*.
