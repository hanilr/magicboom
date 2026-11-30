# Magic Boom

A Minecraft mod that adds magic and spellcasting: type an incantation to cast a spell, read from
tiered spell books, or carry a wand. Mana is the shared resource for every casting path. Spells
have original Latin names and are defined as JSON data, so datapacks can tune or add them.

- **Minecraft:** 1.21.1
- **Loaders:** Fabric and NeoForge (requires [Architectury API](https://modrinth.com/mod/architectury-api);
  Fabric also requires Fabric API)
- **Java:** 21
- **Version:** 0.1.0 (in development)

## Status

Verbal casting works: press `~`, type an incantation, and the server casts it. The five v0.1
spells (`bolt`, `light`, `mend`, `ward`, `blink`) and the ten more the books need are in, with mana, cooldowns, a mana bar, and
`/magicboom` operator commands. Until the learning system lands, teach spells with
`/magicboom learn <players> <spell|all>`. The five spell books are in too, with all 15 spells they list: craft a book with coal,
right-click to cast, sneak + right-click to choose the spell. Wands are next; see
[`docs/roadmap.md`](docs/roadmap.md) for the full plan.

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

## License

Magic Boom is licensed under the [Mozilla Public License 2.0](LICENSE).
Copyright © Hakkı Anıl Ragıboğlu; see [`NOTICE`](NOTICE).
