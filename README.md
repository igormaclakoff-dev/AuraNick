# AuraNick

<p align="center">
  <img src="docs/avatar.png" width="160" alt="AuraNick">
</p>

Плагин для **Paper 1.21.x** (Java 21): градиентные никнеймы, каталог из **84 готовых градиентов**, свой градиент, стили по правам и группам LuckPerms, админ-меню и расширение PlaceholderAPI `auranick`.

![AuraNick в чате](docs/chat.png)

## Возможности

- Каталог из 84 готовых градиентов в 6 категориях: Неон, Природа, Закат, Космос, Океан, Классика.
- Случайный градиент одним кликом.
- Свой градиент: 2–3 цвета, HEX-ввод, жирный/курсив.
- Стили по правам `auranick.style.*` и группам LuckPerms.
- `/auranickadmin` — стили, привязка групп, редактирование, reload.

## Установка

1. Положите `AuraNick-1.1.0.jar` в `plugins/`.
2. Перезапустите сервер.
3. Нужен **PlaceholderAPI**. **LuckPerms** и **Vault** опциональны.
4. Если раньше стоял `Expansion-AuraNick-1.0.0.jar` — плагин сам отключит и удалит его.

## Команды

| Команда | Описание |
|---|---|
| `/auranick` | Меню профиля |
| `/auranick gradients` (или `styles`) | Каталог градиентов |
| `/auranick set <#RRGGBB> <#RRGGBB> [#RRGGBB]` | Задать свой градиент |
| `/auranick reset` | Сбросить свой градиент |
| `/auranickadmin` | Админ-меню |
| `/auranickadmin reload` | Перечитать конфиг |

Права: `auranick.use` — меню, `auranick.custom` — свой градиент, `auranick.admin` — админка.

## TAB

В `plugins/TAB/groups.yml` укажите формат ника AuraNick в `customtabname`:

```yaml
_DEFAULT_:
  customtabname: "%auranick_format%"
```

Если у группы задан свой `customtabname` — добавьте туда же. В `plugins/TAB/config.yml` должно быть включено:

```yaml
tablist-name-formatting:
  enabled: true
```

После изменений выполните `/tab reload` или перезапустите сервер.

> **Важно:** если установлен FlectonePulse, отключите его переопределение таб-листа, иначе он заменит ник TAB:
>
> ```yaml
> # plugins/FlectonePulse/message.yml
> tab:
>   playerlistname:
>     enable: false
> ```
>
> ```yaml
> # plugins/FlectonePulse/integration.yml
> tab:
>   enable: true
>   disable-flectonepulse-playerlistname: true
> ```
>
> Затем `/flectonepulse reload`.

## Чат

### FlectonePulse

В `plugins/FlectonePulse/localizations/ru_ru.yml` и `en_us.yml` в секции `message.chat.types` замените `<display_name>` на `%auranick_format%`:

```yaml
# ru_ru.yml
global: "%auranick_format% <world_prefix>»<fcolor:4> <style><message>"
local: "%auranick_format%<fcolor:3> » <style><message>"
```

```yaml
# en_us.yml
global: "%auranick_format% <world_prefix>»<fcolor:4> <style><message> <translate>"
local: "%auranick_format%<fcolor:3>: <style><message> <translate>"
```

После изменений выполните `/flectonepulse reload` или перезапустите сервер.

### Другие чат-плагины

Используйте `%auranick_format%` вместо ника игрока в MiniMessage-формате. Если плагин понимает только legacy-цвета:

- `%auranick_format_legacy%` — формат `§x§R§R§G§G§B§B`;
- `%auranick_format_amp%` — формат `&#RRGGBB`.

## Плейсхолдеры

| Плейсхолдер | Описание |
|---|---|
| `%auranick_format%` | Ник в MiniMessage (для TAB/чата) |
| `%auranick_format_legacy%` | Ник в legacy-формате `§` |
| `%auranick_format_amp%` | Ник в формате `&` |
| `%auranick_format_clean%` | Ник без цветов |
| `%auranick_style%` | ID активного стиля |
| `%auranick_style_label%` | Название активного стиля |
| `%auranick_groups%` | Группы LuckPerms стиля |
| `%auranick_custom%` | Включён ли свой градиент (`true`/`false`) |

Полный список плейсхолдеров — в исходном README/коде `AuraNickExpansion`.

## Сборка

```bash
gradle clean build
```

Готовый файл: `build/libs/AuraNick-1.1.0.jar`.
