# Magic Boom — Balance

Numbers for spells, progression, and resources. Every value is a v1 default stored in config or
JSON data, so it can be tuned without code changes.

Damage is measured in health points (HP). **2 HP = 1 heart.**

---

## 1. Spell Numbers

Target types:

- **Projectile** — travels, can miss, blocked by terrain.
- **Raycast** — instant line to the first block or entity.
- **Target** — instant, requires a valid target in range.
- **Area** — centered on the caster.
- **Ground** — placed at the aimed location.
- **Self** — affects only the caster.
- **Summon** — creates an entity.

Sound keys are resolved in `docs/systems.md` (vanilla sound palette).

| # | ID | Name | Target | Effect | Range | Duration | Sound |
|---|---|---|---|---|---|---|---|
| 1 | `bolt` | Pessulus | Projectile | 4 damage | 24 | instant | arcane_cast |
| 2 | `force_push` | Impelle | Area (cone) | 2 damage + 6 block knockback | 8 | instant | wind_cast |
| 3 | `disarm` | Dearmo | Target | Drops the held item | 16 | instant | arcane_cast |
| 4 | `bind` | Vincire | Target | Rooted in place | 16 | 2s | arcane_cast |
| 5 | `fire_burst` | Erumpere | Area (cone) | 6 damage + ignite | 6 | 3s burn | fire_cast |
| 6 | `thunder` | Tonitru | Target | 10 damage + lightning visual | 24 | instant | lightning_cast |
| 7 | `shatter` | Comminuere | Target | 8 damage, ignores 50% armor | 16 | instant | earth_cast |
| 8 | `ward` | Custodia | Self | Absorbs 10 damage | self | 4s | shield_cast |
| 9 | `mend` | Emenda | Self | Heals 4 HP | self | instant | heal_cast |
| 10 | `cleanse` | Purga | Self | Removes negative effects | self | instant | heal_cast |
| 11 | `light` | Lux | Ground | Places a `magic_light` block | 8 | 60s | light_cast |
| 12 | `unlock` | Resera | Target block | Opens doors and locks | 4 | instant | arcane_cast |
| 13 | `levitate` | Subvolo | Target | Lifts 3 blocks | 12 | 4s | wind_cast |
| 14 | `reveal` | Ostendo | Area | Glowing on mobs | 16 radius | 10s | light_cast |
| 15 | `veil` | Velum | Self | Invisibility | self | 5s | dark_cast |
| 16 | `blink` | Nictare | Self | Teleports 8 blocks (first cast marks the spot, second jumps) | 8 | instant | teleport_cast |
| 17 | `feather` | Penna | Self | Slow falling | self | 10s | wind_cast |
| 18 | `soul_drain` | Cloaca | Target | 6 damage, heals the caster by the damage dealt | 12 | instant | dark_cast |
| 19 | `raise_dead` | Tolle | Ground | Summons a zombie servant | 6 | 30s | summon_cast |
| 20 | `curse` | Maledictum | Area | 3 damage per second | 6 radius | 5s | dark_cast |
| 21 | `beam` | Trabs | Raycast | 9 damage, pierces entities | 24 | instant | arcane_cast |
| 22 | `nova` | Nova | Area | 7 damage + 5 block knockback | 6 radius | instant | fire_cast |
| 23 | `frost` | Pruina | Projectile | 4 damage + slow | 20 | 3s | ice_cast |
| 24 | `venom` | Pus | Projectile | 2 damage per second (12 total) | 20 | 6s | dark_cast |
| 25 | `seeker` | Cupitor | Projectile (homing) | 6 damage | 30 | instant | arcane_cast |
| 26 | `quake` | Tremo | Area (ground) | 6 damage + knockback | 8 radius | instant | earth_cast |
| 27 | `silence` | Quies | Target | Prevents casting | 16 | 5s | arcane_cast |
| 28 | `fear` | Timor | Area | Mobs flee | 10 radius | 5s | dark_cast |
| 29 | `sleep` | Sopor | Target | Sleeps until damaged | 12 | 10s | arcane_cast |
| 30 | `reflect` | Recole | Self | Reflects incoming spells | self | 4s | shield_cast |
| 31 | `barrier` | Obex | Ground | 3×3 wall of `force_wall` blocks | 8 | 5s | arcane_cast |
| 32 | `thorns` | Spinae | Self | 3 damage to attackers | self | 8s | shield_cast |
| 33 | `telekinesis` | Telekinesis | Area (cone) | Pulls entities and items | 10 | instant | wind_cast |
| 34 | `repair` | Refectio | Self (main hand, off hand, armour) | Restores 25% durability | self | instant | arcane_cast |
| 35 | `night_eye` | Oculus | Self | Night vision | self | 60s | light_cast |
| 36 | `dispel` | Abigo | Target | Removes effects | 12 | instant | arcane_cast |
| 37 | `dash` | Lineola | Self | 6 block forward burst | 6 | instant | wind_cast |
| 38 | `water_walk` | Ambula | Self | Walk on water | self | 10s | ice_cast |
| 39 | `dominate` | Subigo | Target | Controls a mob | 16 | 10s | dark_cast |
| 40 | `plague` | Pestis | Area | 2 damage per second, spreads to nearby mobs | 6 radius | 8s | dark_cast |
| 41 | `blood_pact` | Cruor | Self | −2 hearts, +5 mana, +30% power | self | 10s | dark_cast |
| 42 | `oblivion` | Lethe | Target | Kills targets below 20% health | 12 | instant | dark_cast |
| 43 | `lance` | Hasta | Raycast | 10 damage | 28 | instant | arcane_cast |
| 44 | `chain` | Catena | Target | 7 damage to up to 3 targets | 20 | instant | lightning_cast |
| 45 | `meteor` | Bothynus | Ground | 12 damage in an area | 30 | instant | fire_cast |
| 46 | `whirlwind` | Turbo | Area | 5 damage per tick for 2 ticks | 4 radius | 1s | wind_cast |
| 47 | `ricochet` | Resilire | Projectile | 5 damage, 3 bounces | 20 | instant | arcane_cast |
| 48 | `swarm` | Examen | Projectile volley | 3 damage × 5 projectiles | 16 | instant | arcane_cast |
| 49 | `crush` | Contere | Target | 6 damage + pinned | 16 | 3s | earth_cast |
| 50 | `siphon` | Spoliare | Target | Steals 3 mana | 16 | instant | arcane_cast |
| 51 | `mark` | Nota | Target | +30% damage taken | 24 | 10s | arcane_cast |
| 52 | `confuse` | Perturbo | Target | Reversed controls | 12 | 5s | arcane_cast |
| 53 | `blind` | Caecus | Target | Blindness | 16 | 6s | dark_cast |
| 54 | `petrify` | Lapis | Target | Turned to stone | 12 | 3s | earth_cast |
| 55 | `polymorph` | Pullus | Target | Chicken form | 12 | 8s | arcane_cast |
| 56 | `swap` | Res | Target | Swaps positions with the caster | 20 | instant | teleport_cast |
| 57 | `aegis` | Immunis | Self | Immunity to all damage | self | 2s | shield_cast |
| 58 | `sanctuary` | Templum | Area | Mobs cannot enter | 6 radius | 10s | light_cast |
| 59 | `mirror_ward` | Reddo | Self | Copies the next incoming spell | self | 10s | arcane_cast |
| 60 | `last_stand` | Asto | Self | Survives lethal damage at 1 HP | self | 5 min cooldown | shield_cast |
| 61 | `recall` | Revoca | Self | Teleports to the respawn point | self | instant | teleport_cast |
| 62 | `portal` | Porta | Ground | Two-way portal pair | 16 | 30s | teleport_cast |
| 63 | `pocket` | Sinus | Self | 9-slot storage | self | 30s | arcane_cast |
| 64 | `enchant` | Capio | Self (held item) | Random level 1 enchantment | self | 60s | arcane_cast |
| 65 | `familiar` | Suetus | Summon | Companion that follows the caster | 4 | 120s | summon_cast |
| 66 | `sentry` | Vigil | Ground | Turret, 3 damage per shot | 6 | 30s | summon_cast |
| 67 | `spectral_wolf` | Lupus | Summon | Spectral ally | 6 | 30s | summon_cast |
| 68 | `soul_steal` | Furari | Target | 8 damage, steals 2 max HP | 12 | 30s | dark_cast |
| 69 | `nightmare` | Malus | Target | 3 damage per second while asleep | 12 | 10s | dark_cast |
| 70 | `demon` | Daemon | Summon | Powerful evil servant | 6 | 60s | dark_cast |
| 71 | `withering` | Marcor | Target | 6 damage, −4 max HP | 12 | 30s | dark_cast |
| 72 | `unmake` | Dissolvere | Area | Removes a 3×3×3 volume of blocks | 10 | instant | dark_cast |
| 73 | `glide` | Pervenire | Self | Slow fall, keeps 99% of horizontal speed per tick, ends on landing, in water, flying, or riding | self | until landing | wind_cast |

### Balance pass (2026-12-07)

Numbers on paper, not yet felt in play.

| What | Old | New | Why |
|---|---|---|---|
| `chain` damage / cooldown | 6 / 10 s | 7 / 8 s | Least damage on one target per mana of the aimed attacks, though it hits three |
| `crush` cooldown | 12 s | 8 s | A single-target 6 damage on the longest attack cooldown |
| Wanderer buys 1 dread essence | 4 emeralds | 2 emeralds | Essence to diamond cost a quarter of the elder's price |
| Scribe buys 1 dread essence | 3 emeralds | 2 emeralds | Same |
| Wanderer sells a diamond | 4 emeralds | 6 emeralds | Same |
| Wanderer sells netherite scrap | 8 emeralds | 12 emeralds | Netherite should not be the cheap road |
| Wanderer sells an echo shard / wither rose | 6 / 2 emeralds | 12 / 6 emeralds | Match the elder's essence price for the pact items |

## 2. Wizard Level

Levels 1–20. XP is earned by playing, not by the vanilla experience bar.

### XP sources

| Activity | XP |
|---|---|
| Successful spell cast | +1 (max 100 per in-game day) |
| Kill a mob with a spell | +5 |
| Learn a new spell | +20 |
| Win a forbidden fight | +30 |
| Complete a quest | +50 |
| Discover a school of magic | +100 |

- A cast only counts as successful when it hits a target or produces its effect.
- A spell kill is a death dealt by spell damage (`magicboom:spell` or
  `magicboom:spell_armor_piercing`) with a player caster. Any mob counts, villagers and animals
  included; players do not. A burn or fall after a spell is not a spell kill.
- An operator's `/magicboom learn` gives no learn XP.
- The daily cap on cast XP stops idle farming with cheap spells such as `light`.
- Spell kill XP has its own daily cap (`daily_kill_xp_cap`, 250), so a mob farm is not endless XP.
- Total XP from level 1 to 20: **10,450**.

### Level table

XP to next level = 100 + 50 × (level − 1).

| Level | XP to next | Max mana | Mistype damage |
|---|---|---|---|
| 1 | 100 | 10 | 1.0 HP |
| 2 | 150 | 11 | 1.0 HP |
| 3 | 200 | 11 | 0.8 HP |
| 4 | 250 | 12 | 0.8 HP |
| 5 | 300 | 12 | 0.6 HP |
| 6 | 350 | 13 | 0.6 HP |
| 7 | 400 | 13 | 0.4 HP |
| 8 | 450 | 14 | 0.4 HP |
| 9 | 500 | 14 | 0.2 HP |
| 10 | 550 | 15 | 0.2 HP |
| 11 | 600 | 15 | 0.2 HP |
| 12 | 650 | 16 | 0.2 HP |
| 13 | 700 | 16 | 0.2 HP |
| 14 | 750 | 17 | 0.2 HP |
| 15 | 800 | 17 | 0.2 HP |
| 16 | 850 | 18 | 0.2 HP |
| 17 | 900 | 18 | 0.2 HP |
| 18 | 950 | 19 | 0.2 HP |
| 19 | 1000 | 19 | 0.2 HP |
| 20 | — | 20 | 0.2 HP |

## 3. Forbidden Points

Each forbidden spell adds points when cast. Points are checked **once per in-game day at dawn**.

- The day always follows **overworld time**, even when the player is in the Regnum (which has no
  day cycle). Sleeping through the night counts as a new day.
- The enemy spawns near the player in whatever dimension they are in.
- Hitting a player with a forbidden spell adds double points (`docs/world.md`).
- **Harming villager-type creatures** (entity type tag `magicboom:peaceful`: villager, wandering
  trader, iron golem, allay) with spells: the caster's first damaging spell hit on a creature adds
  1 point, later hits on it add none, and killing it with a spell adds 1 more.
- A player who is offline at dawn is checked once when they next join.

| Spell | Points |
|---|---|
| `soul_drain` | 1 |
| `blood_pact` | 1 |
| `raise_dead` | 2 |
| `curse` | 2 |
| `nightmare` | 2 |
| `dominate` | 3 |
| `plague` | 3 |
| `soul_steal` | 3 |
| `demon` | 4 |
| `withering` | 4 |
| `oblivion` | 5 |
| `unmake` | 5 |

### Daily fight

| Points | Enemy tier | Entity | Health | Damage |
|---|---|---|---|---|
| 0 | No fight | — | — | — |
| 1–2 | Tier 1 — weak | `dread_shade` | 30 HP | 4 |
| 3–4 | Tier 2 — medium | `dread_stalker` | 60 HP | 6 |
| 5–7 | Tier 3 — strong | `dread_revenant` | 100 HP | 8 |
| 8+ | Tier 4 — elite | `dread_lord` | 160 HP | 11 |

### Outcomes

- **Kill the enemy:** −1 point and +30 wizard XP.
- **Escape** (more than 64 blocks away, or the enemy loses track for 60s): no change in points, and
  the enemy is **not guaranteed** to disappear — it may stay in the world and hunt again.
- **Die:** +1 point. Death never clears points, so it is never better than fighting.

## 4. Mana Potions

Potions are **shapeless crafting table recipes**, not brewing recipes. "Bottle" means a water
bottle.

| Item | Recipe | Effect |
|---|---|---|
| `potio_minor` — Potio Minor | bottle + amethyst shard + glow berries | Restores 50% mana |
| `potio_maior` — Potio Maior | bottle + amethyst shard + glow berries + blaze powder | Restores 100% mana |
| `elixir` — Elixir | bottle + amethyst shard + dragon's breath | Restores 150% mana (overcharge) and doubles regeneration for 10s |
| `potio_growth` — Potio Growth | bottle + amethyst shard + `nether_star_fragment` | Permanently +1 max mana |

- `nether_star_fragment`: 1 nether star crafts into 4 fragments.
- `potio_growth` is also found in school vaults (10% chance, `docs/world.md`).
- `potio_growth` is limited to 5 uses per player so maximum mana stays bounded.
- Mana above maximum (overcharge) drains back at 1 mana every 5 seconds; see `docs/design.md`.

## 5. Spell Schools and Maximum Mana

- Each discovered **school of magic** grants **+2 max mana** (once per school).
- Each cleared **special mob area** grants **+1 max mana** (once per area).
- The **black shrine** grants **+1 max mana** the first time the player accepts the Keeper's offer.
- The full **Arcanum uniform** set grants **+1 max mana** while worn.
- All of these are tracked per player and persist across death.
- The ceiling is **45** (config `max_mana_cap`); see `docs/design.md`.

## 6. Spell Safety Rules

Rules that keep spells from losing items, breaking worlds, or being exploited.

### Blocks

- Ritual stone (8 candles): weather 6 mana, day/night 8, ripen crops 5, set respawn 4. Spell pylon (redstone):
  3 damage to a monster, resistance for players, crop growth, or a 30 s light every 2 s. Helper: 8-block work radius.
- Runes (rune table, one per learned spell): power ×1.25, reach (range and radius) ×1.35, mana ×0.7,
  cooldown ×0.7.
- School crystals: +5% power for that school's spells per level (3 per item, +50% in all), from held and
  worn items. Bosses drop 2, elites 1 at 35%.
- Area spells and the beams are cast even with nobody to hit. Blocks `meteor` breaks drop nothing.
- `unmake` and `meteor` break blocks only when the server config `spell_block_damage` is true
  (default true).
- They never break unbreakable blocks (bedrock, barriers, end portal frames), block entities that
  hold items (chests, barrels, furnaces), or blocks inside Regnum structures (hub, towers, arenas,
  the forbidden district).
- Block breaking goes through the loader's block-break permission check, so spawn protection and
  claim mods are respected.
- `barrier` places `force_wall` blocks, only into air, and they remove themselves after 5s. A
  `force_wall` found past its lifetime (for example after a crash) removes itself on its next tick.
- `light` places a `magic_light` block, only into air, that removes itself after 60s.

### Items

- `pocket` opens a **per-player 9-slot storage** that persists, like an ender chest. When the 30s
  window ends, the items stay stored for the next cast; nothing is ever dropped or deleted.
- `enchant` marks its enchantment as temporary. Anvils, grindstones, and enchanting tables reject
  items that carry a temporary enchantment, and it is removed after 60s, on drop, and on relog.
- `disarm` drops the item on the ground; it never deletes it.

### Mobs and mana

- Mobs have no mana, except mage mobs (Rogue Mage), which have a 10-mana pool.
- `siphon` works on players and mage mobs; on any other target it fails with no cost.
- `silence` on a mob stops its special abilities for 5s; bosses are immune.
- `soul_steal` and `withering` reduce max health for 30s, never permanently.

### Arcanum spells (M7a)

Owner decisions of 2026-12-01 are marked (owner).

- `mirror_ward` (owner): the next spell another player lands on the caster within 10s still lands,
  and the same spell is then cast back at that player for free at power 1, on the next tick. One copy
  per cast; two warded players trade one copy each and stop. Self, ground, and summon spells are
  never copied.
- `recall` (owner) works across dimensions: bed or respawn anchor (without using a charge), else
  the world spawn.
- `confuse` (owner): a player's forward/back and left/right swap for 5s; a mob drops its target and
  stumbles somewhere random every second.
- `polymorph` (owner): killing the chicken kills the original mob (its own loot, and a spell kill
  when a spell did it). Named, tamed, and leashed mobs, riders and mounts, players, and bosses are
  never changed.
- `mark` raises all damage the target takes by 30% (the spell's `amount`), from any source.
- `repair` restores 25% of the durability of the first damaged item in the main hand, off hand or armour; wands are repaired only at the repair table.
- `swap` and `portal` never move bosses, riders, or their mounts, and check for room so nobody
  ends inside a block. A portal end sends a creature to the other end, then waits 2s for it.
- `sentry` (10 HP) shoots 3 damage once a second at the nearest hostile mob, or mob hunting its
  caster, within 16 blocks; it never aims at players. Its kills are the caster's spell kills.
- Bosses are the entity type tag `magicboom:bosses`; spells cannot swap, polymorph, or confuse them.
