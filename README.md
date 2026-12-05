# HellyCore 1.3.0

All-in-one core plugin for Paper 1.21.11 / Java 21. This repository is the source project; every push runs a GitHub Actions build and publishes the JAR as an artifact.

## Included systems

- Economy: `/bal`, `/pay`, `/eco`
- Spawn, homes and warps: `/setspawn`, `/spawn`, `/sethome`, `/home`, `/setwarp`, `/warp`
- Private regions: `/pos1`, `/pos2`, `/wand`, `/expand`, `/rg claim`, `/rg flag`, members and ownership management
- Selection tools: `/set` and `/walls` with a configured block limit
- Menus: `/menu`, `/shop`, `/don`, `/kit`, `/homes`, `/warps`
- Shop with configurable buy/sell prices
- Staff utilities and private messages

## Rank progression

| Rank | Claims | Max region volume | Homes | Own warps | Salary / 10 min |
|---|---:|---:|---:|---:|---:|
| Игрок | 1 | 100,000 | 1 | 0 | 1,000 $ |
| Плебей | 2 | 125,000 | 2 | 0 | 2,000 $ |
| Легионер | 5 | 150,000 | 5 | 0 | 3,000 $ |
| Центурион | 10 | 175,000 | 10 | 0 | 4,000 $ |
| Трибун | 15 | 200,000 | 15 | 0 | 5,000 $ |
| Претор | 20 | 225,000 | 20 | 0 | 6,000 $ |
| Сенатор | 25 | 250,000 | 25 | 0 | 7,000 $ |
| Консул | 30 | 275,000 | 30 | 3 | 8,000 $ |
| Диктатор | 35 | 300,000 | 35 | 4 | 9,000 $ |
| Цезарь | 40 | 325,000 | 40 | 7 | 10,000 $ |
| Император | 45 | 350,000 | 45 | 10 | 11,000 $ |

Internal rank IDs are retained for compatibility with the current source/config. The visible Russian rank names follow the list above.

## Resource-pack integration

The menu titles and rank labels use custom Unicode glyphs from the supplied OlympMine resource pack. Install the matching pack on the server and keep its font providers intact. The plugin does not bundle or redistribute the pack.

## Kits status

The kit menu is present, but kit delivery is deliberately disabled until the exact kit contents are confirmed from the kit file. The example entries in `config.yml` are not currently granted by `/kit`.

## Build locally

Requires JDK 21 and Gradle. The Java source is stored as a compressed text bundle in `source/`; unpack it before building:

```bash
bash scripts/prepare-source.sh
gradle clean build
```

The JAR is created in `build/libs/HellyCore-1.3.0.jar`.

## Install

Copy the built JAR into the Paper server's `plugins/` directory and restart the server. Test claims and block-editing commands on a backup/test world before using them on the live server.
