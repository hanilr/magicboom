# Magic Boom — Books and Learning

Spell book contents and the order in which spells are learned.

---

## 1. Book Contents

Higher tier books keep every spell of the lower tiers. Each entry has a cast level:

- **MAX** — cast at the top of the book's power range.
- **LOWEST** — cast at the bottom of the book's power range.

Rules:

- A spell **new** to a book is always **MAX**.
- A spell **inherited** from a lower tier is **LOWEST**, except the staples below.
- `bolt`, `ward`, and `mend` are **always MAX** in every book that contains them.

Power ranges: coal 0.5–0.8 · iron 0.8–1.0 · gold 1.0–1.3 · diamond 1.3–1.6 · netherite 1.6–2.0.

| Spell | coal | iron | gold | diamond | netherite |
|---|---|---|---|---|---|
| `bolt` | MAX | MAX | MAX | MAX | MAX |
| `light` | LOWEST | LOWEST | LOWEST | LOWEST | LOWEST |
| `force_push` | MAX | LOWEST | LOWEST | LOWEST | LOWEST |
| `ward` | — | MAX | MAX | MAX | MAX |
| `mend` | — | MAX | MAX | MAX | MAX |
| `unlock` | — | LOWEST | LOWEST | LOWEST | LOWEST |
| `bind` | — | — | MAX | LOWEST | LOWEST |
| `levitate` | — | — | MAX | LOWEST | LOWEST |
| `blink` | — | — | MAX | LOWEST | LOWEST |
| `fire_burst` | — | — | — | MAX | LOWEST |
| `shatter` | — | — | — | MAX | LOWEST |
| `reveal` | — | — | — | MAX | LOWEST |
| `thunder` | — | — | — | — | MAX |
| `veil` | — | — | — | — | MAX |
| `cleanse` | — | — | — | — | MAX |

### Example values

| Book | Spell | Cast level | Multiplier |
|---|---|---|---|
| coal | `bolt` | MAX | 0.8× |
| coal | `light` | LOWEST | 0.5× |
| gold | `bind` | MAX | 1.3× |
| diamond | `fire_burst` | MAX | 1.6× |
| netherite | `fire_burst` | LOWEST | 1.6× |
| netherite | `thunder` | MAX | 2.0× |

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

### Ventus

| Quest | Spells |
|---|---|
| Trial of Entry | `force_push`, `levitate`, `feather` |
| Trial of Knowledge | `frost`, `telekinesis`, `dash` |
| Trial of Mastery | `water_walk`, `whirlwind` |

### Lumen

| Quest | Spells |
|---|---|
| Trial of Entry | `ward`, `mend`, `cleanse`, `light` |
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

### Forbidden spells

Learned only through the dark pact ritual:

`soul_drain`, `raise_dead`, `curse`, `dominate`, `plague`, `blood_pact`, `oblivion`, `soul_steal`,
`nightmare`, `demon`, `withering`, `unmake`.
