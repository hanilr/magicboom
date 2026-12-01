# Magic Boom — Game Design

Detailed design decisions for the Magic Boom mod. Every rule here is a decision made with the
project owner. Anything not decided is listed under "Open Questions".

Numbers marked as v1 defaults are starting values; they live in config and can be tuned later.

Related documents:

- `docs/balance.md` — spell numbers, targeting, sounds, wizard levels, forbidden points, potions.
- `docs/systems.md` — crafting tables, HUD, sound palette, special areas, shrine, portal, config.
- `docs/world.md` — story, shrine, portal, the Regnum dimension, schools, NPCs, loot, PvP.
- `docs/books.md` — book contents, cast levels, and the learning order per school.
- `docs/registry.md` — every item, block, entity, and dimension ID.
- `docs/combat.md` — boss arenas, phase timing, and the damage economy.
- `docs/dialogue.md` — dialogue script for the Keeper, masters, and wandering NPCs.
- `docs/tech.md` — JSON schemas, saved data, architecture, networking, testing.
- `docs/roadmap.md` — version scope, milestones, and the placeholder asset plan.

---

## 1. Mana

Mana is the shared resource for every casting path.

- **Base maximum mana:** 10.
- **New players** start with a full mana bar.
- **Regeneration:** 1 mana per second, so a full bar refills in about 10 seconds.
- **Sleep:** sleeping in a bed restores mana to full.
- **Potions:** restore mana by a ratio that depends on the potion and its effect strength —
  a small potion restores 50%, a strong potion restores 100%.
- **Increasing maximum mana:** only through `potio_growth`, wizard level, special areas (the black
  shrine, the schools, and the arenas), and the full Arcanum uniform set. Maximum mana never grows on
  its own.
- **Maximum mana ceiling:** base 10 + wizard level 10 + schools 12 + arenas 6 + shrine 1 +
  `potio_growth` 5 + Arcanum set 1 = **45**. The server config key `max_mana_cap` (default 45) caps
  the total.
- **Overcharge:** the `elixir` can raise current mana above maximum (up to 150%). Mana above maximum
  does not regenerate and drains back to maximum at 1 mana every 5 seconds. Overcharge is kept when
  the maximum changes; lowering the maximum never creates overcharge.
- **HUD:** the mana bar is hidden by default and appears only while mana is being spent. Its screen
  position is configurable in settings.
- **Costs:** the mana cost of each spell is defined per spell (see the spell roster).
- **Verbal casting also consumes mana**, the same as any other casting path.

## 2. Verbal Casting

Casting a spell by saying its name.

- **Requires no item** in hand and no equipment.
- **Cast key:** default `~`, rebindable in the vanilla controls menu.
- **Input:** pressing the key opens a text input where the player types the spell name.
- **The game does not pause** while the input is open.
- **Matching:** case-insensitive, **Latin letters A–Z only**. Other characters are rejected.
- **Success:** if the name matches a spell the player has learned, the spell is cast with its own
  sound and visual effects, and its mana cost is paid.
- **Unknown name (mistyped):** no mana is consumed, but **the player takes damage**. Damage starts
  at **half a heart at wizard level 1** and decreases as the wizard level rises.
- **Known name, not learned:** the cast fails with feedback; no mana and no damage.
- **Known name, disabled in config:** the cast fails with feedback; no mana and no damage.
- **Power:** verbal casting always casts at **1.0×** power.
- The seven elemental `bolt` variants are wand-only and have no incantation.
- **Balance intent:** the difficulty of verbal casting is remembering and typing the name; wands
  and books are one right-click away.

## 3. Spell Books

Tiered books that hold spells and scale their power.

- **Five tiers:** `coal`, `iron`, `gold`, `diamond`, `netherite`.
- **No durability.** Books are unbreakable and never take damage.
- **Power scaling:** spell power scales with the book tier.
- **Spell entries:** each book lists which spells it contains. Every entry also has a cast level
  setting:
  - `LOWEST` — the spell is cast at the lowest power level of that book's range.
  - `MAX` — the spell is cast at the highest power level of that book's range.
- This lets a spell from a low tier book appear in a higher tier book, cast either at its weakest
  or at the book's strongest setting.
- **Right-click:** casts the selected spell.
- **Sneak + right-click:** opens the spell selection GUI.
- **Learning:** a book can cast every spell written in it, **even if the player has not learned
  it**. The book does the speaking. Learning is what unlocks verbal and wand casting.
- **Held in the offhand while a wand is in the main hand:** the book becomes passive. It cannot be
  used to cast; it only provides its passive bonus: coal +0%, iron +5%, gold +10%, diamond +15%,
  netherite +20% power.
- **No wand in the main hand:** the book is usable again.

### Power stacking

Every modifier is a multiplier applied to the spell's base numbers:

```
final power    = base × source power × offhand book bonus × other modifiers
final cooldown = base cooldown × wand cooldown multiplier
```

- **Source power:** verbal 1.0×, book cast level multiplier (see `docs/books.md`), or wand size power.
- **Offhand book bonus:** only when casting with a wand.
- **Other modifiers:** uniform bonuses, `blood_pact`, `mark` on the target.

### Tier table

| Tier | Crafting | Power range | Spells |
|---|---|---|---|
| `coal` | book + coal | 0.6 – 1.0 | `bolt`, `light`, `force_push` |
| `iron` | coal book + iron | 1.0 – 1.25 | + `ward`, `mend`, `unlock` |
| `gold` | iron book + gold | 1.25 – 1.6 | + `bind`, `levitate`, `blink` |
| `diamond` | gold book + diamond | 1.6 – 2.0 | + `fire_burst`, `shatter`, `reveal` |
| `netherite` | diamond book + netherite | 2.0 – 2.5 | + `thunder`, `veil`, `cleanse` |

Higher tiers keep the spells of lower tiers. Forbidden spells never appear in a book.

## 4. Wands

Fast casting with a small, fixed spell set.

- **Four sizes:** `mini`, `small`, `medium`, `large`.
  - Large wands cast **strong spells but are slow**.
  - Small wands cast **fast but weak spells**.
- **Four textures:** `thin`, `thick`, `branchy`, `smooth`.
- **Colors:** seven colors, each tied to a material the color comes from.
- **Spell composition:** a wand has exactly **three spells**:
  - the **size** determines the first spell,
  - the **texture** determines the second spell,
  - the **color** determines the third spell.
- **Selection:** the player can only use **one of those three at a time**.
  - **Sneak + right-click** opens a **radial menu** to pick the active spell.
  - **Right-click** casts the active spell.
- **Durability:** every wand has **3 durability points**, regardless of material.
- **Failed casts damage the wand:** a failed cast is any wand cast the server rejects (spell not
  learned, not enough mana, on cooldown, no valid target, or silenced). Every 4–6 failed casts
  (randomized per wand) remove 1 durability point. Every rejected use counts, including repeats
  from a held right-click. Spells cannot be cast once durability reaches 0; a cast with a broken
  wand is refused but does not count. The wand shows its active spell's cooldown like a book, and
  vanilla does not use an item during its cooldown, so clicks then never reach the server.
- **Repair:** wands can be repaired.
- **Total variants:** 4 sizes × 4 textures × 7 colors = **112 wands**.

### Size → first spell, power, and speed

| Size | Spell | Power | Cooldown multiplier |
|---|---|---|---|
| `mini` | `bolt` — Pessulus | 0.6× | 0.6× |
| `small` | `force_push` — Impelle | 0.8× | 0.8× |
| `medium` | `fire_burst` — Erumpere | 1.1× | 1.2× |
| `large` | `thunder` — Tonitru | 1.4× | 1.8× |

### Texture → second spell

| Texture | Spell |
|---|---|
| `thin` | `light` — Lux |
| `thick` | `ward` — Custodia |
| `branchy` | `levitate` — Subvolo |
| `smooth` | `disarm` — Dearmo |

### Color → third spell

The color grants an elemental variant of `bolt` (Pessulus). The color comes from a material.

| Color | Material | Variant ID | Extra effect |
|---|---|---|---|
| red | redstone | `bolt_fire` | Ignites for 2s |
| blue | lapis lazuli | `bolt_frost` | Slowness I for 2s |
| green | emerald | `bolt_venom` | Poison I for 2s |
| yellow | gold ingot | `bolt_lightning` | +1 damage |
| white | bone meal | `bolt_light` | Glowing for 5s |
| black | obsidian | `bolt_shadow` | Blindness for 1s |
| purple | amethyst shard | `bolt_arcane` | Ignores 25% armor |

- Variants are **wand-only**: they have no incantation and never appear in a book.
- A variant counts as learned once the player has learned `bolt`, and shares `bolt`'s cooldown
  timer: casting any of them puts `bolt` and every variant on cooldown.
- Variants are not part of the 72-spell roster.

## 5. Spell Learning

- Spells must be **learned** before they can be cast verbally or with a wand. Books are the
  exception (see section 3).
- **First spell:** a new player knows no spells. The Keeper at the black shrine teaches `light`
  (Lux) when the player accepts his offer, and the player later opens the portal with it
  (`docs/world.md`, section 1).
- **Learning sources:** school masters through quests (`docs/books.md`), the Wandering Mage
  (`docs/world.md`), and the dark pact ritual for forbidden spells (`docs/world.md`).
- The learning system must be pluggable so new sources can be added without changing spell
  definitions: every source goes through `learning/Learning` with its own `LearningSource`.
- A wand can only cast a spell that is both in its fixed set and learned by the player.

## 6. Spell Tags and Classification

Spells are classified by **usage area** and by **situation**, plus a moral category.

- **Usage area** examples: attack, defense, utility, movement.
- **Situation** tags describe when a spell applies (combat, exploration, support, control,
  mobility, stealth, damage, protection, summon, area).
- **Moral categories:** good, neutral, dark, **forbidden**.

## 7. Spell Roster (v1: 73 spells)

The **display name** is the original Latin word the player types; the **ID** is the internal
identifier used in code and JSON data.

| ID | Display name | Function | Tags | Mana | Cooldown |
|---|---|---|---|---|---|
| `bolt` | Pessulus | Small magic projectile | attack / combat | 2 | 1s |
| `force_push` | Impelle | Knockback wave | attack / control | 3 | 3s |
| `disarm` | Dearmo | Drops the target's held item | attack / control | 4 | 6s |
| `bind` | Vincire | Target cannot move for 2s | attack / control | 4 | 8s |
| `fire_burst` | Erumpere | Short-range flame burst | attack / damage | 5 | 5s |
| `thunder` | Tonitru | Calls lightning down on the target | attack / damage | 7 | 10s |
| `shatter` | Comminuere | Armor-piercing strike | attack / damage | 5 | 6s |
| `ward` | Custodia | Damage-absorbing shield for 4s | defense / protection | 5 | 12s |
| `mend` | Emenda | Heals 2 hearts | defense / support | 5 | 10s |
| `cleanse` | Purga | Removes negative effects | defense / support | 3 | 15s |
| `light` | Lux | Creates a light source | utility / exploration | 1 | 2s |
| `unlock` | Resera | Opens doors and locks | utility / exploration | 2 | 5s |
| `levitate` | Subvolo | Lifts the target or the caster | utility / control | 4 | 8s |
| `reveal` | Ostendo | Makes nearby mobs glow for 10s | utility / exploration | 3 | 20s |
| `veil` | Velum | Invisibility for 5s | utility / stealth | 6 | 25s |
| `blink` | Nictare | Teleports 8 blocks | movement / mobility | 4 | 6s |
| `feather` | Penna | Slow falling | movement / mobility | 2 | 10s |
| `glide` | Pervenire | Glide until touching the ground (Island Guardian) | movement / mobility | 3 | 10s |
| `soul_drain` | Cloaca | Deals damage and heals the caster | **forbidden** / attack | 8 | 15s |
| `raise_dead` | Tolle | Summons an undead servant | **forbidden** / summon | 10 | 60s |
| `curse` | Maledictum | Decay effect in an area | **forbidden** / area | 8 | 20s |
| `beam` | Trabs | Piercing beam along a straight line | attack / damage | 6 | 8s |
| `nova` | Nova | 360° blast around the caster | attack / area | 7 | 12s |
| `frost` | Pruina | Freezes and slows the target for 3s | attack / control | 4 | 6s |
| `venom` | Pus | Poison damage over 6s | attack / damage | 4 | 8s |
| `seeker` | Cupitor | Homing projectile | attack / combat | 5 | 7s |
| `quake` | Tremo | Ground slam with area knockback | attack / area | 6 | 10s |
| `silence` | Quies | Target cannot cast for 5s | control / counter | 5 | 15s |
| `fear` | Timor | Mobs flee for 5s | control / combat | 4 | 12s |
| `sleep` | Sopor | Target sleeps until it takes damage | control / combat | 6 | 20s |
| `reflect` | Recole | Reflects incoming spells for 4s | defense / protection | 6 | 18s |
| `barrier` | Obex | Impassable force wall for 5s | defense / protection | 5 | 15s |
| `thorns` | Spinae | Attackers take damage for 8s | defense / protection | 4 | 15s |
| `telekinesis` | Telekinesis | Pulls items and mobs toward the caster | utility / control | 3 | 4s |
| `repair` | Refectio | Repairs the held item | utility / support | 5 | 30s |
| `night_eye` | Oculus | Night vision for 60s | utility / exploration | 2 | 10s |
| `dispel` | Abigo | Removes buffs from the target or debuffs from the caster | utility / counter | 4 | 12s |
| `dash` | Lineola | Forward burst of 6 blocks | movement / mobility | 2 | 3s |
| `water_walk` | Ambula | Walk on water for 10s | movement / mobility | 3 | 15s |
| `dominate` | Subigo | Controls a mob for 10s | **forbidden** / control | 10 | 45s |
| `plague` | Pestis | Spreading decay | **forbidden** / area | 9 | 30s |
| `blood_pact` | Cruor | Trades 2 hearts for mana and power | **forbidden** / support | 0 | 30s |
| `oblivion` | Lethe | Instantly kills targets below 20% health | **forbidden** / attack | 12 | 60s |
| `lance` | Hasta | Long piercing spear projectile | attack / damage | 6 | 9s |
| `chain` | Catena | Lightning that jumps between up to 3 targets | attack / damage | 7 | 12s |
| `meteor` | Bothynus | Calls down a falling explosive projectile | attack / area | 9 | 20s |
| `whirlwind` | Turbo | Spinning burst hitting everything around the caster | attack / area | 5 | 8s |
| `ricochet` | Resilire | Projectile that bounces between targets | attack / combat | 5 | 8s |
| `swarm` | Examen | Volley of small projectiles | attack / damage | 6 | 10s |
| `crush` | Contere | Gravity crush that damages and pins the target | attack / control | 6 | 12s |
| `siphon` | Spoliare | Steals mana from the target | attack / utility | 0 | 15s |
| `mark` | Nota | Marks a target for extra damage for 10s | attack / support | 2 | 6s |
| `confuse` | Perturbo | Reverses the target's movement for 5s | control / combat | 4 | 12s |
| `blind` | Caecus | Blinds the target for 6s | control / combat | 3 | 10s |
| `petrify` | Lapis | Turns the target to stone for 3s | control / combat | 7 | 20s |
| `polymorph` | Pullus | Turns a mob into a chicken for 8s | control / utility | 6 | 25s |
| `swap` | Res | Swaps positions with the target | movement / control | 4 | 10s |
| `aegis` | Immunis | Immunity to all damage for 2s | defense / protection | 8 | 30s |
| `sanctuary` | Templum | Mobs cannot enter a 5-block zone for 10s | defense / protection | 7 | 30s |
| `mirror_ward` | Reddo | Copies the next spell that hits the caster | defense / counter | 6 | 25s |
| `last_stand` | Asto | Survives a lethal hit at 1 heart | defense / support | 10 | 300s |
| `recall` | Revoca | Teleports to the respawn point | movement / utility | 8 | 60s |
| `portal` | Porta | Opens a temporary two-way portal | movement / utility | 9 | 45s |
| `pocket` | Sinus | Opens portable storage for 30s | utility / support | 4 | 30s |
| `enchant` | Capio | Temporarily enchants the held item | utility / support | 6 | 40s |
| `familiar` | Suetus | Summons a companion that follows the caster | summon / support | 7 | 120s |
| `sentry` | Vigil | Summons a stationary magic turret | summon / combat | 8 | 60s |
| `spectral_wolf` | Lupus | Summons a spectral ally for 30s | summon / combat | 6 | 45s |
| `soul_steal` | Furari | Steals max health from the target | **forbidden** / damage | 10 | 40s |
| `nightmare` | Malus | Damage over time while the target sleeps | **forbidden** / control | 8 | 30s |
| `demon` | Daemon | Summons a powerful evil servant | **forbidden** / summon | 12 | 120s |
| `withering` | Marcor | Reduces the target's max health for 30s | **forbidden** / damage | 11 | 60s |
| `unmake` | Dissolvere | Erases a small area of blocks | **forbidden** / area | 12 | 90s |

The seven elemental `bolt` variants (see the wand color table) share the `bolt` cost and cooldown.

## 8. Forbidden Spells

Casting forbidden magic has consequences.

- Casting a forbidden spell adds **forbidden points**.
- Points are evaluated **once per in-game day**, at the start of the day.
- **The higher the points, the stronger the evil mob** that appears.
- Harming villager-type creatures with magic also adds points (`docs/balance.md` section 3).
- **Win the fight:** the player loses 1 point.
- **Lose the fight (die):** the player **gains 1 point**. Dying is never a way out.
- Full numbers are in `docs/balance.md`.

## 9. Wizard Level

- Gained through quests, mob kills, spell usage, and similar activities.
- **Maximum mana** can be raised by leveling up.
- **Wrong-spelling damage** decreases as the wizard level rises.
- The level shows beside the mana bar with a thin line of XP toward the next level; a level-up is
  announced in chat with a sound.

## 10. Audio and Visuals

- Every spell has its own cast sound and visual effects.
- Start with **vanilla sounds**; custom sounds are added later.
- Assets start as placeholders; hand-made textures and models are added later.

## 11. Spell Names

- Spell names are **original Latin words**, chosen by the project owner.
- **No copyrighted names** from any existing franchise may be used, including names from Harry
  Potter.
- Matching is case-insensitive and accepts Latin letters only.

### Name list

| ID | Display name |
|---|---|
| `bolt` | Pessulus |
| `force_push` | Impelle |
| `disarm` | Dearmo |
| `bind` | Vincire |
| `fire_burst` | Erumpere |
| `thunder` | Tonitru |
| `shatter` | Comminuere |
| `ward` | Custodia |
| `mend` | Emenda |
| `cleanse` | Purga |
| `light` | Lux |
| `unlock` | Resera |
| `levitate` | Subvolo |
| `reveal` | Ostendo |
| `veil` | Velum |
| `blink` | Nictare |
| `feather` | Penna |
| `soul_drain` | Cloaca |
| `raise_dead` | Tolle |
| `curse` | Maledictum |
| `beam` | Trabs |
| `nova` | Nova |
| `frost` | Pruina |
| `venom` | Pus |
| `seeker` | Cupitor |
| `quake` | Tremo |
| `silence` | Quies |
| `fear` | Timor |
| `sleep` | Sopor |
| `reflect` | Recole |
| `barrier` | Obex |
| `thorns` | Spinae |
| `telekinesis` | Telekinesis |
| `repair` | Refectio |
| `night_eye` | Oculus |
| `dispel` | Abigo |
| `dash` | Lineola |
| `water_walk` | Ambula |
| `dominate` | Subigo |
| `plague` | Pestis |
| `blood_pact` | Cruor |
| `oblivion` | Lethe |
| `lance` | Hasta |
| `chain` | Catena |
| `meteor` | Bothynus |
| `whirlwind` | Turbo |
| `ricochet` | Resilire |
| `swarm` | Examen |
| `crush` | Contere |
| `siphon` | Spoliare |
| `mark` | Nota |
| `confuse` | Perturbo |
| `blind` | Caecus |
| `petrify` | Lapis |
| `polymorph` | Pullus |
| `swap` | Res |
| `aegis` | Immunis |
| `sanctuary` | Templum |
| `mirror_ward` | Reddo |
| `last_stand` | Asto |
| `recall` | Revoca |
| `portal` | Porta |
| `pocket` | Sinus |
| `enchant` | Capio |
| `familiar` | Suetus |
| `sentry` | Vigil |
| `spectral_wolf` | Lupus |
| `soul_steal` | Furari |
| `nightmare` | Malus |
| `demon` | Daemon |
| `withering` | Marcor |
| `unmake` | Dissolvere |

---

## Open Questions

1. Custom sound and texture assets.

Resolved:

- The mod is licensed under the **Mozilla Public License 2.0** (`LICENSE`); the license field in the
  loader metadata is `MPL-2.0`.
- Any spell can be disabled through the server config's disabled spells list (`docs/tech.md`).
- World content details are settled in `docs/world.md` and `docs/combat.md`.
