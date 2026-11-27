# Magic Boom — Technical Design

Data formats, saved player data, code architecture, networking, and testing.

---

## 1. Data Formats

All game data is JSON, loaded from `data/magicboom/` in the mod jar and overridden by datapacks.

### 1.1 Spell

```json
{
  "id": "magicboom:bolt",
  "display_name": "Pessulus",
  "school": "arcanum",
  "tags": ["attack", "combat"],
  "forbidden": false,
  "forbidden_points": 0,
  "target": "projectile",
  "mana_cost": 2,
  "cooldown_ticks": 20,
  "damage": 4.0,
  "heal": 0.0,
  "range": 24.0,
  "duration_ticks": 0,
  "radius": 0.0,
  "sound": "arcane_cast",
  "particle": "magicboom:arcane",
  "projectile": {
    "speed": 1.2,
    "gravity": 0.0,
    "homing": false
  },
  "allowed_sources": ["verbal", "book", "wand"]
}
```

Field notes:

- `target` — `projectile`, `raycast`, `target`, `area`, `ground`, `self`, `summon`.
- `cooldown_ticks` — 20 ticks = 1 second.
- `duration_ticks` — 0 for instant spells.
- `radius` — only used by `area` and `ground` spells.
- `projectile` — only present for `projectile` spells.

### 1.2 Spell book

```json
{
  "id": "magicboom:iron_spell_book",
  "tier": 2,
  "power_range": [0.8, 1.0],
  "entries": [
    { "spell": "magicboom:bolt", "cast_level": "MAX" },
    { "spell": "magicboom:light", "cast_level": "LOWEST" },
    { "spell": "magicboom:force_push", "cast_level": "LOWEST" },
    { "spell": "magicboom:ward", "cast_level": "MAX" },
    { "spell": "magicboom:mend", "cast_level": "MAX" },
    { "spell": "magicboom:unlock", "cast_level": "LOWEST" }
  ]
}
```

`cast_level` is `MAX` or `LOWEST`.

### 1.3 Wand

Wands are generated from a definition plus their three attributes.

```json
{
  "size": "medium",
  "texture": "branchy",
  "color": "purple",
  "power": 1.1,
  "cooldown_multiplier": 1.2,
  "durability": 3,
  "spells": [
    "magicboom:fire_burst",
    "magicboom:levitate",
    "magicboom:bolt_arcane"
  ]
}
```

### 1.4 Mob

```json
{
  "id": "magicboom:pyraxis",
  "type": "boss",
  "school": "ignis",
  "health": 120.0,
  "damage": 10.0,
  "abilities": ["fire_nova", "flame_trail", "meteor_rain"],
  "arena": "arena_ignis"
}
```

## 2. Saved Player Data

Stored per player on the server, in the player's persistent data.

```json
{
  "wizard_level": 5,
  "wizard_xp": 120,
  "max_mana_bonus": 2,
  "current_mana": 7.5,
  "learned_spells": ["magicboom:bolt", "magicboom:lux"],
  "forbidden_points": 0,
  "discovered_schools": ["ignis"],
  "cleared_areas": ["arena_ignis"],
  "growth_potions_used": 1,
  "last_forbidden_check_day": 42,
  "joined_keeper": true,
  "portal_built": true
}
```

Rules:

- Data is written on change, not every tick.
- Data survives death and dimension changes.
- `last_forbidden_check_day` prevents double checks on the same day.

## 3. Architecture

```
com.magicboom
├── MagicBoom.java              constants, mod id
├── api/                        public extension points
├── platform/                   loader abstraction (services)
├── spell/
│   ├── Spell.java              data record
│   ├── SpellTarget.java
│   ├── SpellSchool.java
│   ├── SpellRegistry.java
│   ├── SpellCaster.java        validation + execution
│   └── effect/                 one class per spell behavior
├── mana/                       ManaPool, ManaRegen
├── book/                       SpellBookItem, BookTier, CastLevel
├── wand/                       WandItem, WandSize, WandTexture, WandColor
├── learning/                   LearnedSpells, LearningSource
├── progression/                WizardLevel, ForbiddenPoints
├── item/                       item registration
├── block/                      block registration
├── entity/                     mobs, NPCs, bosses
├── menu/                       book GUI, wand crafting, repair
├── network/                    payload definitions
├── data/                       JSON loading, codecs
├── config/                     server and client config
└── world/                      shrine, portal, dimension, structures
```

Principles:

- `spell/effect` classes are small and stateless.
- `SpellCaster` is the single entry point for every cast, regardless of source.
- Loader-specific code lives in `fabric/` and `neoforge/` and only wires entrypoints and
  registrations.

## 4. Networking

### Client → server

| Payload | Purpose |
|---|---|
| `CastSpellPayload(spellName)` | Verbal casting |
| `CastWandSpellPayload(slot, spellIndex)` | Wand cast |
| `SelectWandSpellPayload(spellIndex)` | Radial menu selection |
| `CastBookSpellPayload(slot)` | Book cast |
| `KeeperDialoguePayload(option)` | Dialogue choices |

### Server → client

| Payload | Purpose |
|---|---|
| `ManaSyncPayload(current, max)` | Mana bar |
| `SpellFeedbackPayload(result)` | Success, no mana, on cooldown, unknown spell |
| `WizardLevelSyncPayload(level, xp)` | Level display |
| `ForbiddenPointsSyncPayload(points)` | Forbidden counter |

Rules:

- The client never decides whether a cast succeeds.
- The server validates: known spell, learned, mana, cooldown, durability, and item in hand.
- Feedback is always sent, including failures.

## 5. Config

### Server

- Spell mana costs, cooldowns, damage, range, duration.
- Mana regeneration rate.
- Book power ranges.
- Wand durability and failed-cast threshold.
- Wizard level XP values and cap.
- Forbidden point values and fight tiers.
- Disabled spells list.
- PvP behaviour.

### Client

- HUD position.
- Keybinds.
- Particle density.
- Sound volume.

## 6. Testing

### Unit tests

- Spell name matching: case-insensitivity, Latin letters only, unknown names.
- Mana spend and regeneration.
- Cooldown handling.
- Book power multiplier and `LOWEST`/`MAX` resolution.
- Wand power and cooldown multipliers.

### GameTests

- Cast every spell and assert its effect.
- Open the book GUI and select a spell.
- Open the wand radial menu and switch spells.
- Lose durability on failed casts and repair at the repair table.
- Craft a wand for every size, texture, and color combination.
- Learn a spell and confirm it persists after a relog.
- Trigger the forbidden daily check at dawn.

### Manual checks

- Shrine → dialogue → portal → Regnum loop.
- Each school quest chain.
- Each boss fight.
- Multiplayer: two clients, PvP on and off.
