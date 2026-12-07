# IceVisuals Launcher 1.0.0
Windows 10/11 x64 • Minecraft Java 1.21.11 • Fabric.

Запустите IceVisuals-Launcher.exe. Если официальный Minecraft Launcher ещё не настроен, установите его с minecraft.net, войдите в свой аккаунт и закройте окно. Выберите память и нажмите «Установить и играть». IceVisuals Launcher создаёт отдельный профиль, ставит совместимые Fabric Loader/Fabric API и актуальный стабильный мод из GitHub. В официальном лаунчере выберите профиль IceVisuals • 1.21.11 и нажмите «Играть». Официальный клиент скачивает Minecraft и Java.

Это первый релиз лаунчера, не независимая реализация Microsoft OAuth. Пароли и токены не читаются и не отправляются. Игровые данные находятся в %APPDATA%\IceVisualsLauncher\game. Профили резервируются перед изменением; существующие миры, моды и установки не удаляются. Для обновления запустите лаунчер повторно. Проверка обновлений требует сети. IceVisuals Plus привязывается через меню мода/личный кабинет, как и раньше.

Исходники Go 1.23+ без внешних зависимостей. Интерфейс — Windows WPF, встроенный в EXE. Сборка: `GOOS=windows GOARCH=amd64 CGO_ENABLED=0 go build -ldflags="-s -w -H windowsgui" -o IceVisuals-Launcher.exe .`. Проверка: `go test ./...`. EXE не подписан Authenticode.
