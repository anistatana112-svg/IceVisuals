<div align="center">

# ❄️ IceVisuals

**Твой мир. Твой визуал.**

Клиентский визуальный мод для Minecraft Java в стиле Neon Ice.

![Version](https://img.shields.io/badge/Release-v1.1.0-54d8ed?style=flat-square)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-54d8ed?style=flat-square)
![Fabric](https://img.shields.io/badge/Loader-Fabric-54d8ed?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-54d8ed?style=flat-square)

[**Скачать IceVisuals**](https://github.com/anistatana112-svg/IceVisuals/releases/latest) · [Официальный сайт](https://icevisualss.pages.dev) · [Личный кабинет](https://icevisualss.pages.dev/account) · [Telegram](https://t.me/IceVisualsIV)

</div>

---

## О проекте

IceVisuals объединяет визуальные эффекты, настраиваемый HUD, персонализацию интерфейса и дополнительные клиентские функции в одном меню. Free и Plus распространяются одним JAR: доступные возможности определяются аккаунтом.

## Возможности

| Категория | Модули |
| --- | --- |
| HUD | Watermark, Armor HUD, Target HUD, Cooldown HUD, Music HUD, Keybinds HUD |
| Визуал | Custom Sky, Custom Weather, Snow, Autumn Mode, Full Gamma, Crosshair Editor |
| Эффекты | Damage Numbers, Hit Particles, Critical Effect, Kill Effect, Totem Effect, Trails / Echo, Motion Blur |
| Интерфейс | HUD Editor, FakeName, Small Offhand, No Fire, Hand Animations |
| Игровые помощники | Trajectories, Block Overlay, Hitbox Helpers, PvP-сейв, Damager Helper, Mace Helper |
| Производительность | Optimization, Memory Manager, Chunk Optimizer, автоанализ ПК |
| Интеграции | Discord RPC, IceVisuals Community, Keybind Manager, Configs, проверка обновлений |

Компактное меню с категориями слева показывает голову Minecraft-скина, ник и статус Free или Plus внизу. Motion Blur смешивает последовательные кадры мира; интенсивность регулируется от 0 до 100% в настройках модуля. HUD можно перемещать и масштабировать. Для модулей доступны настройки и назначение клавиш. Профили позволяют сохранять выбранные параметры.

## Free и Plus

| Возможность | Free | Plus |
| --- | :---: | :---: |
| Основные визуальные модули | ✓ | ✓ |
| HUD Editor и настройка клавиш | ✓ | ✓ |
| Обновления | ✓ | ✓ |
| Новые слоты конфигураций | 3 | 20 |
| Собственная косметика | — | ✓ |
| Дополнительные темы интерфейса | — | ✓ |
| Выбор иконки в TAB | — | ✓ |
| Стоимость | Бесплатно | 150 ₽ / 30 дней |

### Гардероб Plus

Головные уборы: Crystal Crown, Neon Halo, Ice Horns.

Крылья: Crystal Wings, Dragon Wings, Cyber Wings, Phoenix Wings, Angel Wings.

Выбор и локальный предпросмотр доступны в меню косметики. Межклиентская синхронизация Plus в режиме браузерного входа пока ограничена. Подпиской управляет личный кабинет; продление подтверждается администратором.

## Что нового в v1.1.0

- Новый тёмный интерфейс Neon Ice: категории модулей, плавные переключатели, навигация.
- Обновлены HUD, гардероб, конфиги, аккаунт, вход и менеджер клавиш.
- Общий атлас скруглений, повторное использование геометрии косметики и кэш её предпросмотра, оптимизация колец и расчёта траекторий.

- Браузерная авторизация с подписанным подтверждением на срок до 24 часов.
- Отдельное хранение идентификатора установки с сохранением существующей привязки аккаунта.
- Усиленная обфускация релизного JAR и удаление отладочной информации.
- Отдельный ресурс адресов сервисов.
- Обновление документации и единый актуальный релиз.

## Установка

1. Установите Minecraft Java **1.21.11**, Java **21** и Fabric Loader **0.18.4 или новее**.
2. Установите совместимый Fabric API.
3. [Скачайте последнюю версию IceVisuals](https://github.com/anistatana112-svg/IceVisuals/releases/latest).
4. Поместите JAR в папку `mods`, удалив предыдущую версию IceVisuals.
5. Запустите Minecraft и нажмите **Right Shift**.

## Авторизация

1. В меню IceVisuals выберите «Войти через браузер».
2. Войдите в личный кабинет, подтвердите собственный запрос и скопируйте код.
3. В Minecraft нажмите «Вставить код», затем «Войти».

Пароль вводится только на официальном сайте. Подтверждение действует до 24 часов в текущем запуске Minecraft; после перезапуска необходимо войти снова. Возможности Plus ограничены сроком подписки. До авторизации визуальные модули и конфигурации заблокированы; Community и Discord RPC сохраняют свои настройки.

Не передавайте код подтверждения другим пользователям.

## Управление

| Действие | Клавиша / команда |
| --- | --- |
| Главное меню | Right Shift / `/icevisuals` |
| Переключение модуля | ЛКМ |
| Настройки модуля | ПКМ |
| Перемещение HUD | HUD Editor |
| Масштабирование HUD | Колесо мыши над панелью |
| Обновления | `/icevisuals update` |
| Проверка версии | `/icevisuals check` |

## Совместимость и ограничения

- Music HUD и Discord RPC зависят от совместимости настольных приложений Windows.
- Часть эффектов, перемещение чата и Scoreboard, локальный FakeName и отдельные визуальные функции остаются экспериментальными.
- Trajectories показывает приблизительную дальность, а Block Overlay и Hitbox Helpers используют экранные отметки.
- Memory Manager отображает расход памяти; гарантированный прирост FPS не заявляется.
- В автономной браузерной сессии изменения прав аккаунта учитываются при следующем подтверждении; онлайн-учёт игрового времени и синхронизация Plus ограничены.
- Релизные JAR публикуются после успешной сборки GitHub Actions. Производительность и полная совместимость нового интерфейса в игре требуют тестирования.
- Обфускация затрудняет анализ байт-кода, но не исключает декомпиляцию.

## Поддержка

При ошибке укажите версию Minecraft, Fabric Loader и IceVisuals, приложите описание и необходимые фрагменты лога. Не публикуйте пароли, коды входа и идентификатор установки.

[Telegram](https://t.me/IceVisualsIV) · [Сайт](https://icevisualss.pages.dev) · [Правила пользования](https://icevisualss.pages.dev/terms.html) · [Политика конфиденциальности](https://icevisualss.pages.dev/privacy.html)

---

<div align="center">

**IceVisuals · Neon Ice**

</div>
