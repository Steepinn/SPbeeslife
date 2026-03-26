# SPbeeslife — вики (русский)

Английская версия: [WIKI.md](WIKI.md) · HTML: [WIKI.html](WIKI.html) / [WIKI.ru.html](WIKI.ru.html)

## Язык

- По умолчанию в плагине **английский** (`general.language: en`). Для русского укажите **`general.language: ru`** в `config.yml`.
- Тексты GUI, лор предметов, команды, названия сортов мёда и подписи событий (если не заданы в конфиге) берутся из:
  - `plugins/SPbeeslife/lang/messages_en.yml`
  - `plugins/SPbeeslife/lang/messages_ru.yml`  
  Файлы появляются при первом запуске из jar; правьте их и выполняйте `/spbeeslife reload`.
- Свой текст сорта: в `harvest.tiers` можно задать `name: "…"` — тогда строка из lang не используется.
- Своя подпись события: в `harvest.events.types.<id>` поле `display: "…"` перекрывает lang.

## Механика

1. **GUI-сбор** (`harvest.gather-gui.enabled`): ПКМ по полному улью бутылкой или ножницами — окно на **54 слота**. Капли переносятся **Shift + ЛКМ** в инвентарь.
2. **Смола** — закрывает окно и сбрасывает прогресс; **липкая капля** — замедление; **пустая сота** — штраф к прогрессу.
3. Успех — мёд/соты с тегами плагина, улей обнуляется. **Сорт** зависит от цветов и зрелых культур вокруг.
4. **Погода / время** и **случайные события улья** меняют число капель, смолы и множитель награды.
5. **Питьё** помеченного мёда даёт доп. эффекты по `config.yml`.

## Команды и права

| Команда | Описание |
|---------|----------|
| `/spbeeslife reload` | Перезагрузка `config.yml` и языковых файлов |
| `/spbees reload` | Алиас |

| Право | По умолчанию |
|-------|----------------|
| `spbeeslife.admin.reload` | op |

## Секции `config.yml`

См. английскую [WIKI.md](WIKI.md) — те же ключи: `general`, `harvest.gather-gui`, `dynamic-conditions`, `events`, `hazards`, `tiers`, `scan`, `crop-bonus`.

## Устранение неполадок

- Не открывается GUI → `harvest.enabled` и `harvest.gather-gui.enabled`.
- Капли не берутся → только **Shift + ЛКМ**.
- Не тот язык → `general.language` и файлы `lang/messages_*.yml`, затем reload.
- Кракозябры в названиях → сохранять YAML/lang в **UTF-8** или задать `name` у сорта вручную.

## Версия

В линии **1.2.0+** добавлены `general.language` и `lang/messages_*.yml`.
