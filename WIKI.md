# SPbeeslife Wiki (English)

Russian version: [WIKI.ru.md](WIKI.ru.md) · HTML: [WIKI.html](WIKI.html) / [WIKI.ru.html](WIKI.ru.html)

## Language

- Default player-facing language is **English** (`general.language: en` in `config.yml`).
- Set **`general.language: ru`** for Russian.
- All GUI messages, item lore, commands, tier names, and event labels (when not overridden in config) come from:
  - `plugins/SPbeeslife/lang/messages_en.yml`
  - `plugins/SPbeeslife/lang/messages_ru.yml`  
  Files are created from the jar on first run; edit them safely and run `/spbeeslife reload`.
- Optional per-tier override: in `harvest.tiers`, set `name: "Custom name"` to ignore the lang file for that tier.
- Optional event label: under `harvest.events.types.<id>`, set `display: "..."` to override the lang file.

## Core mechanics

1. **Gather GUI** (when `harvest.gather-gui.enabled`): right-click a full hive/nest with a bottle or shears to open a **54-slot** mini-game. Move honey drops with **Shift + left-click** into your inventory.
2. **Tar (decoy)** closes the GUI and resets progress; **sticky drop** slows you; **empty comb** removes gathered progress.
3. On success you get tagged honey/combs; the hive empties. Tier depends on **flower variety** and **mature crops** around the hive.
4. **Weather / time** and **random hive events** adjust token counts, decoys, and reward multipliers.
5. **Drinking** tagged honey applies extra effects per tier (see `config.yml`).

## Commands & permissions

| Command | Description |
|---------|-------------|
| `/spbeeslife reload` | Reload `config.yml` and language files |
| `/spbees reload` | Alias |

| Permission | Default |
|------------|---------|
| `spbeeslife.admin.reload` | op |

## Main `config.yml` sections

### `general`
- `language` — `en` or `ru`
- `debug`

### `harvest.gather-gui`
- `enabled`, `bottle-tokens`, `honeycomb-tokens`, `honeycomb-reward-amount`, `decoy-count`, `shuffle-token-slots`, `boss-bar-progress`

### `harvest.dynamic-conditions`
- `night` / `rain` / `storm`: `token-delta`, `decoy-delta`, `reward-multiplier`

### `harvest.events`
- `enabled`, `trigger-chance`, `types.*` (`weight`, `token-delta`, `decoy-delta`, `reward-multiplier`, optional `display`)

### `harvest.hazards`
- `sticky-count`, `empty-comb-count`, `empty-comb-token-penalty`

### `harvest.tiers`
- `id`, flower ranges, `name-color`, drink effect fields; optional `name` override

### `harvest.scan`, `harvest.crop-bonus`
- Scan radius / height; crop quality bonus caps

## Troubleshooting

- GUI does not open → check `harvest.enabled` and `harvest.gather-gui.enabled`.
- Drops do not move → use **Shift + left-click** on tokens.
- Wrong language → set `general.language` and reload; check `plugins/SPbeeslife/lang/messages_*.yml`.
- Garbled tier names → fix encoding (UTF-8) in lang files or use explicit `name` in `tiers`.

## Version

Plugin line **1.2.0+**: i18n via `general.language` and `lang/messages_*.yml`.
