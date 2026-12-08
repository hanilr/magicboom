![Magic Boom](common/src/main/resources/assets/magicboom/logo.png)

# Magic Boom

A Minecraft mod that adds magic and spellcasting: type an incantation to cast a spell, read from
tiered spell books, or carry a wand. Mana is the shared resource for every casting path. Spells
have original Latin names and are defined as JSON data, so datapacks can tune or add them.

- **Minecraft:** 1.21.1
- **Loaders:** Fabric and NeoForge (requires [Architectury API](https://modrinth.com/mod/architectury-api);
  Fabric also requires Fabric API)
- **Java:** 21
- **Version:** 1.0.0

| | |
|---|---|
| ![The Regnum](docs/media/regnum.jpg) | ![School bosses](docs/media/school-bosses.jpg) |
| ![Lair bosses](docs/media/lair-bosses.jpg) | ![Forbidden armor](docs/media/forbidden-armor.jpg) |

## Playing

Press `~` and type an incantation, or craft a spell book (right-click casts, sneak + right-click chooses) or a
wand. Find the black shrine and its Keeper to open the way to the Regnum, where the six schools, the villages and
the boss lairs are. The guide book lists every spell with its numbers. See [`CHANGELOG.md`](CHANGELOG.md).

## Building

```sh
./gradlew build
```

The mod jars are written to `fabric/build/libs/` and `neoforge/build/libs/`.

Run the unit tests only:

```sh
./gradlew :common:test
```

Run the GameTests (in-game behavior, on a headless server) for each loader:

```sh
./gradlew :fabric:runGametest
./gradlew :neoforge:runGametest
```

Start a development client or server:

```sh
./gradlew :fabric:runClient
./gradlew :neoforge:runServer
```

## Project layout

| Directory | Contents |
|---|---|
| `common/` | Loader-independent code and data: spells, mana, saved data, config |
| `fabric/` | Fabric entry point and metadata |
| `neoforge/` | NeoForge entry point and metadata |
| `docs/` | Game design, balance, world, and technical documents |

## Configuration

- **Server config:** `config/magicboom-server.json`, written with defaults on first start. It holds
  global values such as mana regeneration and the maximum mana cap.
- **Spells:** `data/<namespace>/spells/<name>.json`. A datapack can override a bundled spell by
  using the same path, or add new ones. The format is described in
  [`docs/tech.md`](docs/tech.md), section 1.1.

## Documentation

| Document | Topic |
|---|---|
| [`docs/design.md`](docs/design.md) | Casting systems, mana, books, wands, spells, progression |
| [`docs/balance.md`](docs/balance.md) | Spell numbers, wizard levels, forbidden points, potions |
| [`docs/systems.md`](docs/systems.md) | Crafting tables, HUD, sound palette, config |
| [`docs/world.md`](docs/world.md) | Story, shrine, portal, the Regnum dimension, schools |
| [`docs/books.md`](docs/books.md) | Book contents and learning order |
| [`docs/registry.md`](docs/registry.md) | Item, block, entity, and dimension IDs |
| [`docs/combat.md`](docs/combat.md) | Boss arenas and the damage economy |
| [`docs/dialogue.md`](docs/dialogue.md) | NPC dialogue script |
| [`docs/tech.md`](docs/tech.md) | Data formats, saved data, architecture, networking, testing |
| [`docs/roadmap.md`](docs/roadmap.md) | Versions, milestones, placeholder assets |
| [`docs/modpacks.md`](docs/modpacks.md) | Config and datapack guide for modpack authors |

## License

Magic Boom is licensed under the [Mozilla Public License 2.0](LICENSE).
Copyright © Hakkı Anıl Ragıboğlu; see [`NOTICE`](NOTICE).

## Sounds

The sounds are generated with Stable Audio 3 (`tools/ai_sounds.py`). Powered by Stability AI.
