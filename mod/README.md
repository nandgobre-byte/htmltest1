# CRT Death Screen

Клиентский Fabric-мод для Minecraft **1.21.1**. Заменяет стандартный экран смерти на финальную CRT-анимацию из `death.html`: ночной лес, полоса «СМЕРТЬ», терминал, выбор и экран «Возвращение». Анимация и музыка встроены в мод; внешний web-host не нужен.

## Требования

- Java 21;
- Fabric Loader **0.19.3 или новее**;
- Fabric API для Minecraft 1.21.1;
- **WebGUI 1.8.0+mc1.21.1** (или совместимая более новая версия) — без него мод не запустится.

WebGUI и Fabric API кладутся в `.minecraft/mods/` вместе с этим модом. Настраивать `config/webgui/server.json` и устанавливать что-либо на сервер не нужно. При первом запуске WebGUI может загрузить browser engine.

## Сборка

Нужен JDK 21. Wrapper использует Gradle 9.5.1 и Loom 1.16.3.

```bash
cd mod
./gradlew build
```

Windows:

```bat
gradlew.bat build
```

Готовый мод появится в `mod/build/libs/crt-death-screen-1.0.0.jar`.

## Установка

1. Установи Fabric Loader и Fabric API для Minecraft 1.21.1.
2. Скачай WebGUI 1.8.0 для Minecraft 1.21.1 Fabric с Modrinth или GitHub.
3. Скопируй JAR WebGUI, Fabric API и `crt-death-screen-1.0.0.jar` в `.minecraft/mods/`.
4. Запусти игру через Fabric-профиль.

Мод загружается только на клиенте. Серверу он не нужен.

## Управление

- Анимация запускается автоматически при открытии экрана смерти;
- **Y / Возродиться** — проиграть «Возвращение» и возродиться;
- **N / Главное меню** — выйти в ванильное главное меню;
- `Esc` на экране смерти не закрывает его.

Исходная HTML находится в корневом `death_screen_main.html`; для сборки мода её копия добавлена в `mod/src/main/resources/assets/crtdeath/web/death.html`. Gradle вшивает её в мод как `assets/crtdeath/web/death.html`. При открытии экрана страница отдаётся локальным loopback-сервером на `127.0.0.1` со случайным портом и токеном; посторонние файлы сервер не отдаёт.
