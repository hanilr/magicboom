# Magic Boom — Books and Learning

Spell book contents and the order in which spells are learned.

---

## 1. Book Contents

Higher tier books keep every spell of the lower tiers. Each entry has a cast level:

- **MAX** — cast at the top of the book's power range.
- **LOWEST** — cast at the bottom of the book's power range.

Rules:

- A spell **new** to a book is **MAX**, except the utility spells below.
- A spell **inherited** from a lower tier is **LOWEST**, except the staples below.
- `bolt`, `ward`, and `mend` are **always MAX** in every book that contains them (staples).
- `light` and `unlock` are **always LOWEST** in every book that contains them (utility spells; their
  effect does not scale with power).
- A book casts every spell it contains, whether or not the player has learned it
  (`docs/design.md`, section 3).

Power ranges: coal 0.6–1.0 · iron 1.0–1.25 · gold 1.25–1.6 · diamond 1.6–2.0 · netherite 2.0–2.5
(raised about 25% by the owner after the M7c arena playtest, 2026-12-01).

| Spell | coal | iron | gold | diamond | netherite |
|---|---|---|---|---|---|
| `bolt` | MAX | MAX | MAX | MAX | MAX |
| `light` | LOWEST | LOWEST | LOWEST | LOWEST | LOWEST |
| `force_push` | MAX | LOWEST | LOWEST | LOWEST | LOWEST |
| `ward` | — | MAX | MAX | MAX | MAX |
| `mend` | — | MAX | MAX | MAX | MAX |
| `unlock` | — | LOWEST | LOWEST | LOWEST | LOWEST |
| `mark` | — | MAX | LOWEST | LOWEST | LOWEST |
| `repair` | — | LOWEST | LOWEST | LOWEST | LOWEST |
| `disarm` | — | MAX | LOWEST | LOWEST | LOWEST |
| `bind` | — | — | MAX | LOWEST | LOWEST |
| `levitate` | — | — | MAX | LOWEST | LOWEST |
| `blink` | — | — | MAX | LOWEST | LOWEST |
| `seeker` | — | — | MAX | LOWEST | LOWEST |
| `swap` | — | — | MAX | LOWEST | LOWEST |
| `dash` | — | — | MAX | LOWEST | LOWEST |
| `feather` | — | — | MAX | LOWEST | LOWEST |
| `glide` | — | — | MAX | LOWEST | LOWEST |
| `frost` | — | — | MAX | LOWEST | LOWEST |
| `venom` | — | — | MAX | LOWEST | LOWEST |
| `night_eye` | — | — | MAX | LOWEST | LOWEST |
| `dispel` | — | — | MAX | LOWEST | LOWEST |
| `blind` | — | — | MAX | LOWEST | LOWEST |
| `fire_burst` | — | — | — | MAX | LOWEST |
| `shatter` | — | — | — | MAX | LOWEST |
| `reveal` | — | — | — | MAX | LOWEST |
| `ricochet` | — | — | — | MAX | LOWEST |
| `beam` | — | — | — | MAX | LOWEST |
| `swarm` | — | — | — | MAX | LOWEST |
| `confuse` | — | — | — | MAX | LOWEST |
| `polymorph` | — | — | — | MAX | LOWEST |
| `enchant` | — | — | — | MAX | LOWEST |
| `pocket` | — | — | — | LOWEST | LOWEST |
| `chain` | — | — | — | MAX | LOWEST |
| `nova` | — | — | — | LOWEST | LOWEST |
| `quake` | — | — | — | LOWEST | LOWEST |
| `lance` | — | — | — | MAX | LOWEST |
| `thorns` | — | — | — | MAX | LOWEST |
| `barrier` | — | — | — | MAX | LOWEST |
| `whirlwind` | — | — | — | LOWEST | LOWEST |
| `telekinesis` | — | — | — | MAX | LOWEST |
| `water_walk` | — | — | — | MAX | LOWEST |
| `reflect` | — | — | — | MAX | LOWEST |
| `aegis` | — | — | — | MAX | LOWEST |
| `silence` | — | — | — | MAX | LOWEST |
| `fear` | — | — | — | LOWEST | LOWEST |
| `sleep` | — | — | — | MAX | LOWEST |
| `siphon` | — | — | — | MAX | LOWEST |
| `thunder` | — | — | — | — | MAX |
| `veil` | — | — | — | — | MAX |
| `cleanse` | — | — | — | — | MAX |
| `mirror_ward` | — | — | — | — | MAX |
| `portal` | — | — | — | — | MAX |
| `recall` | — | — | — | — | MAX |
| `sentry` | — | — | — | — | LOWEST |
| `meteor` | — | — | — | — | LOWEST |
| `crush` | — | — | — | — | MAX |
| `petrify` | — | — | — | — | MAX |
| `familiar` | — | — | — | — | MAX |
| `sanctuary` | — | — | — | — | LOWEST |
| `last_stand` | — | — | — | — | MAX |
| `spectral_wolf` | — | — | — | — | MAX |

Every spell that is not forbidden is in a book (owner decision, 2026-12-07). School spells start at the gold
book; a book casts without learning, so a gold book or better is a way around the schools. `repair`, `pocket` and the wide
spells (`nova`, `quake`, `meteor`, `whirlwind`, `sanctuary`, `fear`, `sentry`) are always LOWEST.
LOWEST is still 1.6x in a diamond and 2.0x in a netherite book, and power stretches damage, radius
and range: a netherite `meteor` does 24 damage in a 6-block radius.

### Example values

| Book | Spell | Cast level | Multiplier |
|---|---|---|---|
| coal | `bolt` | MAX | 1.0× |
| coal | `light` | LOWEST | 0.6× |
| gold | `bind` | MAX | 1.6× |
| diamond | `fire_burst` | MAX | 2.0× |
| netherite | `fire_burst` | LOWEST | 2.0× |
| netherite | `thunder` | MAX | 2.5× |

## 2. Book Crafting

| Tier | Recipe |
|---|---|
| coal | book + coal |
| iron | coal spell book + iron ingot |
| gold | iron spell book + gold ingot |
| diamond | gold spell book + diamond |
| netherite | diamond spell book + netherite ingot |

## 3. Book GUI

- Opened with **sneak + right-click**.
- Left side: the book's spell list, one row per spell.
- Right side: the selected spell's description, mana cost, cooldown, and cast level.
- Cast level is shown as **MAX** or **LOWEST** with its multiplier.
- Spells the player has also learned are marked, since only those can be cast verbally or with a
  wand.
- Clicking a spell selects it; closing the GUI keeps the selection.

## 4. Learning Order per School

Each school's spells are taught in three groups, one per quest.

### Ignis

| Quest | Spells |
|---|---|
| Trial of Entry | `fire_burst`, `thunder` |
| Trial of Knowledge | `nova` |
| Trial of Mastery | `chain`, `meteor` |

### Terra

| Quest | Spells |
|---|---|
| Trial of Entry | `shatter`, `venom`, `quake` |
| Trial of Knowledge | `barrier`, `thorns`, `lance` |
| Trial of Mastery | `crush`, `petrify`, `familiar` |

### Aer

| Quest | Spells |
|---|---|
| Trial of Entry | `force_push`, `levitate`, `feather` |
| Trial of Knowledge | `frost`, `telekinesis`, `dash` |
| Trial of Mastery | `water_walk`, `whirlwind` |

### Lumen

| Quest | Spells |
|---|---|
| Trial of Entry | `ward`, `mend`, `cleanse` |
| Trial of Knowledge | `reveal`, `reflect`, `night_eye`, `dispel` |
| Trial of Mastery | `aegis`, `sanctuary`, `last_stand` |

### Arcanum

| Quest | Spells |
|---|---|
| Trial of Entry | `bolt`, `disarm`, `unlock`, `blink`, `beam`, `seeker` |
| Trial of Knowledge | `repair`, `ricochet`, `swarm`, `mark`, `confuse`, `polymorph` |
| Trial of Mastery | `swap`, `mirror_ward`, `recall`, `portal`, `pocket`, `enchant`, `sentry` |

### Umbra

Only the non-forbidden spells are taught by quests.

| Quest | Spells |
|---|---|
| Trial of Entry | `bind`, `veil` |
| Trial of Knowledge | `silence`, `fear`, `sleep` |
| Trial of Mastery | `blind`, `siphon`, `spectral_wolf` |

`light` is taught by the Keeper (`docs/world.md`, section 1), so the Lumen master does not teach
it.

### Forbidden spells

Learned only through the dark pact ritual:

`soul_drain`, `raise_dead`, `curse`, `dominate`, `plague`, `blood_pact`, `oblivion`, `soul_steal`,
`nightmare`, `demon`, `withering`, `unmake`.

## Tuning (gold and up)

In a gold, diamond, netherite or forbidden book the screen has a slider for each setting the spell
has: power, range and duration. The book's own numbers are the most; power goes down to the coal
book's lowest (0.6), range and duration to 50%. Mana falls with the average of the settings, the
cooldown does not change. The settings are saved on the book, per spell.
