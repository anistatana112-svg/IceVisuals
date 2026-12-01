# ❄ IceVisuals

**IceVisuals** — визуальный клиентский мод в зимнем стиле для **Minecraft Java 1.21.11**, **Fabric** и **Java 21**.

![Логотип IceVisuals](src/main/resources/assets/icevisuals/icon.png)

## Возможности v1.0.0
- **Watermark:** ледяной логотип IceVisuals, часы, FPS и пинг — компактная полупрозрачная панель вверху экрана.
- **ClickGUI:** `Right Shift` или клиентская команда `/icevisuals`. Вкладки **Visuals** и **Update**.
- **Visuals:** переключение Watermark и уведомлений об обновлениях с сохранением в `config/icevisuals.json`.
- **Update:** проверка последнего *опубликованного стабильного* релиза из [GitHub Releases](https://github.com/anistatana112-svg/IceVisuals/releases) без скачивания JAR.
- Если версия на GitHub новее установленной — на экране появляется **«Вышло обновление! Пора обновиться.»**
- В разделе Update показываются **версия**, **«Что изменилось»** (из поля Description / body релиза) и кнопка **«Открыть GitHub Releases»** с переходом на точную страницу нового релиза.
- Когда релизов нет, вместо ложного обновления отображается **«Опубликованных релизов пока нет.»**
- Сетевой запрос асинхронный и имеет таймаут; отсутствие интернета не мешает играть.

## Как открыть
- `Right Shift` — открыть/закрыть меню.
- `/icevisuals` — открыть меню Visuals.
- `/icevisuals update` — сразу открыть Update.
- `/icevisuals check` — повторить проверку обновлений.

## Как работает Update

Мод делает GET-запрос к **`https://api.github.com/repos/anistatana112-svg/IceVisuals/releases/latest`**.
Проверяется `tag_name` (например, `v1.0.1`), изменения берутся из `body`, а ссылка — из `html_url`.
Если релиз новее версии мода — появляется уведомление и доступна кнопка перехода в GitHub.
Мод **не устанавливает обновления самостоятельно**.

### Как опубликовать обновление
1. Поменяйте `version` в `build.gradle`.
2. Откройте [Releases](https://github.com/anistatana112-svg/IceVisuals/releases) и создайте тег новой версии, например `v1.0.1`.
3. Напишите текст в **Describe this release** — он автоматически отобразится в блоке **«Что изменилось»**.
4. Опубликуйте релиз и прикрепите готовый JAR.

Пример того, что появится в IceVisuals:

> **Вышло обновление! Пора обновиться.**  
> **Что изменилось:** Новое зимнее небо, исправлена анимация HUD.  
> **Ссылка:** страница опубликованного релиза.

## Сборка
- Minecraft: `1.21.11`
- Java: `21`
- Gradle: `9.2.1`
- Loom: `1.14-SNAPSHOT`

Команда: `gradle --no-daemon build`.
Результат: `build/libs/IceVisuals-1.0.0.jar`.
GitHub Actions автоматически собирает JAR в артефакт запуска.

## Планы
CustomSky, снежные частицы, FakeName, музыкальный контроллер, TargetHUD, ArmorHUD, CooldownHUD, Trajectories и HUD Editor — **будущие функции, не включённые в v1.0.0**.
