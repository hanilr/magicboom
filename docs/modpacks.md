# Magic Boom for modpack authors

Everything below is plain data or config; no code is needed. `docs/tech.md` has the full formats.

## Requirements

Minecraft 1.21.1, Java 21, [Architectury API](https://modrinth.com/mod/architectury-api), and Fabric API on
Fabric. JEI, EMI, Mod Menu, Trinkets (Fabric) and Curios (NeoForge) are optional. Install on the server and on
every client.

## Server config: `config/magicboom-server.json`

Written with defaults on first start; an invalid value is logged and replaced by the default.
`/magicboom reload` reads it again.

| Key | Meaning |
|---|---|
| `base_max_mana`, `max_mana_cap` | Starting mana pool and the hard upper limit |
| `mana_regen_per_second`, `overcharge_drain_per_second` | Refill, and drain of mana above the maximum |
| `disabled_spells` | Spell ids that nobody can cast, for example `["magicboom:unmake"]` |
| `spell_block_damage` | `false` stops spells from breaking blocks |
| `wand_durability`, `wand_failed_casts_min`, `wand_failed_casts_max` | Wand wear |
| `offhand_book_bonus` | Map of book id to the power bonus it gives a wand |

The wizard level table and XP values are in the same file.

## Datapacks

| Path | Holds |
|---|---|
| `data/magicboom/spells/<name>.json` | A spell: mana, cooldown, damage, range, school, allowed sources |
| `data/magicboom/spell_books/<book>.json` | The spells of each book and their cast level |
| `data/magicboom/wand_parts/<part>.json` | What a wand size or color gives |
| `data/magicboom/loot_table/` | Chest and boss loot, including `chests/boss_lair` and `chests/mega_lair` |
| `data/magicboom/recipe/` | All recipes |
| `data/magicboom/worldgen/structure_set/` | How often structures appear (`boss_lairs`, `wizard_villages`, ...) |

Override a file by using the same path. Spells, books and wand parts reload with `/reload`; structure
placement applies only to newly generated chunks.

Only the Forbidden Tome may list forbidden spells, and its reader must have had the Keeper's lesson.

## Operator commands

`/magicboom learn|forget|mana|reset|reload|quest` (permission level 2).
