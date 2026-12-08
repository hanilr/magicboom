# Magic Boom — Systems

Interface, crafting, world content, and technical rules that support the design.

---

## 1. Wand Crafting Table

A dedicated block with **three input slots** separated by `+` signs and an `=>` arrow leading to
the output slot. The player fills the slots and takes the finished wand from the output.

```
[ slot 1 ] + [ slot 2 ] + [ slot 3 ]  =>  [ output ]
```

| Slot | Meaning | Options |
|---|---|---|
| 1 | Size core | mini = Stevia branch, small = Genista branch, medium = Atriplex branch, large = Celtis branch |
| 2 | Texture material | thin = Fraxinus branch, thick = Vitex branch, branchy = Photinia branch, smooth = Echinacea branch |
| 3 | Color material | red = redstone, blue = lapis lazuli, green = emerald, yellow = gold ingot, white = bone meal, black = obsidian, purple = amethyst shard |

- The output is a wand with the size, texture, and color of the three inputs.
- The table does not consume extra fuel or experience.
- Recipes are defined in JSON so materials can change without code changes.
- The branches come from the eight wand plants that grow only in the Regnum
  (`docs/world.md`, section 4.1); vanilla wood makes no wands.

## 2. Wand Repair Table

A second dedicated block. The player places the **wand** and its **main material**: planks of
one of the eight wand plants (item tag `magicboom:wand_planks`).

- Each plank restores **1 durability point**.
- A wand holds **3 durability points** maximum.
- Repairing never changes the wand's size, texture, color, or spell set.
- A broken wand (0 durability) can still be repaired; it just cannot cast.

## 3. Mana HUD

- A simple **blue bar**, the same visual language as the vanilla experience bar.
- Hidden by default.
- Appears when mana is spent and fades out **3 seconds** after the last spend.
- Shows current mana as a filled portion of the bar.
- Position is configurable: `beside_hotbar` (default, a short bar right of the hotbar),
  `top_left`, `top_center`, `bottom_left`, `bottom_center`, `above_hotbar`.
- The bar is client-side only; the server owns the actual mana value.
- While the bar is visible it also shows the **wizard level** and XP progress, and the **forbidden
  points** when they are above 0.
- Overcharged mana (above maximum) is drawn as a lighter segment past the end of the bar.

### Cooldown display

- Books and wands use the vanilla item cooldown overlay for the selected spell.
- Verbal casting reports a cooldown through the feedback message, with the seconds remaining.

## 4. Sound Palette

Every spell uses a vanilla sound from this palette until custom sounds are added.

| Key | Vanilla sound |
|---|---|
| `arcane_cast` | `entity.evoker.cast_spell` |
| `fire_cast` | `item.firecharge.use` |
| `ice_cast` | `block.powder_snow.place` |
| `lightning_cast` | `entity.lightning_bolt.impact` |
| `dark_cast` | `entity.wither.shoot` |
| `heal_cast` | `block.beacon.activate` |
| `shield_cast` | `item.shield.block` |
| `teleport_cast` | `entity.enderman.teleport` |
| `summon_cast` | `entity.evoker.prepare_summon` |
| `light_cast` | `block.amethyst_block.chime` |
| `wind_cast` | `entity.breeze.shoot` |
| `earth_cast` | `block.deepslate.break` |
| `fail` | `block.note_block.bass` |
| `mistype` | `entity.player.hurt` |

## 5. Special Areas

Special areas raise the player's maximum mana permanently, once per area.

| Area | Effect |
|---|---|
| Black shrine | +1 max mana when the player accepts the Keeper's offer; starts the story |
| Schools of magic | +2 max mana per school, once discovered |
| Special mob areas (the six school arenas) | +1 max mana per arena, once cleared |

All bonuses are stored per player and persist across death.

## 6. The Black Shrine and the Story

- A **small black shrine** generates in the world, **very rare**.
- A single NPC, the **Keeper**, stands at the altar and explains magic, the schools, and the portal.
- He asks the player to join; refusing collapses the shrine (unless a portal already stands there),
  so the player must find another.
- Accepting means he teaches the player the first spell (`Lux`); he then asks for the portal
  materials and
  **builds the portal** once they are delivered.
- The player activates the portal by casting `Lux` into the frame.
- Full details are in `docs/world.md`.

## 7. The Schools of Magic

- The schools do **not** exist in the overworld; they live in the **Regnum Arcanum** dimension.
- The portal is built by the Keeper, not by the player.
- There are six schools: Ignis, Terra, Aer, Lumen, Arcanum, and Umbra.
- Discovering a school grants +2 max mana.
- Full details are in `docs/world.md`.

## 8. Config

Every value has exactly one source.

**Spell JSON (datapack):** per-spell numbers — mana cost, cooldown, damage, range, duration, radius,
and forbidden points. Tuned by overriding the spell file in a datapack.

**Server config:**

- Mana regeneration rate, potion restore ratios, and `max_mana_cap`.
- Wand durability and failed-cast threshold.
- Wizard level XP values, the daily cast XP cap, and the level cap.
- Daily fight tiers.
- Spells that can be disabled entirely.
- Block damage from spells (`spell_block_damage`, default true).
- PvP behaviour.

**Client config:** HUD position, particle density, sound volume. The cast keybind lives in the
vanilla controls menu.

See `docs/tech.md` for the full list.

## 9. Multiplayer Rules

- Every cast is validated on the server; the client only sends the spell name or item use.
- Mana, cooldowns, learned spells, wizard level, and forbidden points are per player and stored on
  the server.
- PvP spell rules and friendly fire are in `docs/world.md`, section 10.
- Shared world content (shrines, portals, arenas) follows the rules in `docs/world.md`, section 13.

## Runes, rituals and servants

- Rune table: one rune (power, reach, thrift, haste, chain) per learned spell, saved with the world (`rune/RuneStore`). A chain hit jumps on at half damage to the 2 nearest monsters within 5 blocks, never to players or peaceful creatures.
- Ritual stone: eight candles two blocks around it, a catalyst and mana; weather and time follow the game rules.
- Helper: picks up, reaps and fills a chest within 8 blocks of where its charm was used.
- Spell pylon: redstone-powered, with its own four effects; it does not cast the player spells.

## Regnum crafting (owner request, 2026-12-07; `tools/craft_assets.py`)

- A boss material and 4 amethyst shards make that school's crystal.
- Pool buckets: mana + 3 bottles = 3 Potio Minor; life + 4 seeds = 8 bone meal; blood + 4 rotten flesh = 4 leather; tide + 4 flint = 4 prismarine shards.
- Bricks of the four dread sands (2×2) and the rune lamp (rune fragment + glowstone).
- Talismans (2 boss materials + rune fragment + gold ingot), carried like artifacts: ember = fire resistance, root = slow regeneration, light = night vision.

## Forbidden armor

Each piece is crafted from the six school uniform pieces of its slot and a dread essence, and has
netherite's protection. Its ability is switched with V and costs mana per second
(`forbidden_armor` in the server config); only someone the Keeper has taught can wake it. With no
mana for a payment the ability rests at once, still switched on, until the mana is full again; a
flyer falls.

| Piece | Ability | Mana/s |
|---|---|---|
| Hood | night sight; creatures within 24 blocks glow (everyone sees the glow) | 0.2 |
| Robe | flight, paid while in the air; wings unfold | 0.85 |
| Leggings | high jump, no fall damage | 0.4 |
| Boots | faster sprint, paid while sprinting | 0.55 |

The V screen also sets sight range (12-128 blocks), flight speed (50-400%), climb speed (50-400%),
jump height (1.5-10 blocks) and run speed (1.5-10x). The costs above are for 24 blocks, 100%, 3 blocks
and 2x. Below that a cost moves in step with its setting; above it every setting rises logarithmically
(twice the setting doubles the cost, four times triples it). Flight averages its two settings.
Hovering still costs only 0.05 a second (`hover_mana`). Mana is taken four times a second.

Mana does not come back while it is being spent: regeneration starts 1 second after the last spend,
by spells or by the armor (`mana_regen_delay_seconds`).

Passive while worn, free and for anyone: hood Aqua Affinity, robe thorns (3 damage to a close
attacker), leggings +0.5 knockback resistance, boots no fall damage.

## Held books and advancement icons

Held spell and guide books are drawn with the enchanting table's book model (`client/BookInHand`).
Advancements use the hidden `advancement_icon` item, one custom model data each. All art is from
`tools/pixel_items.py`.

While an ability is awake the HUD shows the mana left, the net change per second and the seconds
until it runs out. Sight adds burning eyes and a ring of six gems over the hood, swiftness a shimmer
over the boots, and a jump in the leggings lets out a ring of energy. The held Forbidden Wand's gem is a living eye that glances around, blinks and flares.

## Accessory slots

A button above the survival inventory opens four slots of the mod's own for talismans and school
artifacts (item tag `magicboom:accessories`). They are saved in the player's file, drop on death
unless keepInventory is on, and work beside Trinkets and Curios.

## Chimera egg

It falls like the dragon egg and cannot be mined; touching it burns. Letting it fall onto a torch
turns it into an item.

## Logo

`icon.png` (mod list) and `logo.png` (NeoForge banner, README) are drawn by `tools/pixel_items.py`.

## Beds in the Regnum

Beds work there. Sleep takes 15 s (`Regnum.SLEEP_TICKS` in the balance file) and is spent dreaming:
the screen darkens and glyph writing drifts across it from every side. A night slept through brings
morning in the overworld.

## Training dummy and Arcanum banner

The `training_dummy` (hay block and sticks) is placed like a spawn egg, never dies of a hit and
tells the attacking player the damage; a sneaking blow picks it up. The towers have no training room,
so none is placed by worldgen. `banner_arcanum` (purple wool and a stick) hangs on a wall; new
Arcanum towers use it.

## Balance file

Most creature, arena, spell, item and quest numbers are read from `config/magicboom-balance.json`. The
file is written when a server stops. The portal material counts are also spelled out in the
dialogue lines, which do not follow the file. Still constants in the code: launch pad and glide
numbers, island numbers, the number and size of arena and village raid waves, the first clear's +1 max
mana, the knockback conversion, and the default flight of a projectile (which repeats the codec's).

## Creature models

The school creatures, bosses, dread enemy, Vigil turret and dummy are drawn from
`tools/creature_models.py`, which writes `client/CreatureDesigns.java` and the textures. Zephyros and
the other legless bodies are drawn hovering but still move along the ground.

## Accepted behaviour

Left as is on 2026-12-08, by choice or as small limits; ask to have any of them fixed.

**Spells**
- `silence` and `sleep` hold a non-boss mob by switching its AI off, so it cannot move either;
  `silence` does not stop a player casting. `fear` sends mobs away once; they may turn back.
- `siphon` takes mana from players only. `spectral_wolf` calls the same wolf as `familiar`.
- `sanctuary` pushes hostile mobs out every 0.25 s, so a fast one can clip in for a moment.
- `barrier` skips cells that hold an entity. `reflect` reuses the mirror ward, which sends back a
  spell's damage but not its fire or knockback.
- `whirlwind` hits once for 8. `aegis` costs 8 mana and `last_stand` 10 (owner kept these).
- `last_stand` stays armed for 60 s and ends with the first lethal blow.
- `nightmare` is darkness, nausea and decay, not tied to sleep. `soul_steal` and `withering` change max
  health with a timed modifier that is not saved.
- `water_walk` is applied by the server, so the client may rubber-band a little.
- `unmake` does nothing when `spell_block_damage` is off.
- Lumen healing bonuses apply to the `mend` heal only. The Lumen uniform's regeneration starts ten
  seconds after joining or the last mob hit.
- Porta links two spots in one dimension and closes when the other end's chunk is not loaded.
- Reddo turns the warded player toward the attacker for the copy and back in the same tick.
- A Mirror Wisp bolt counts for nobody's Trial of Knowledge and Reddo does not copy it.
- A Capio item in a chest keeps its lent enchantment until a player picks it up.
- `bind`, `levitate`, `reveal` and `veil` state their duration twice in the spell file; the one in
  `status_effects` is the one applied.
- A spell projectile has no lifetime in ticks, and its gravity is not sent to the client.

**Fights and the Regnum**
- A running arena fight is not saved. A boss removed by command counts as killed; Aetheron summoned
  outside an arena gives no credit. A creature thrown more than six blocks past the walls in one tick
  escapes the count. Thread bind aims at the Weaver's target and does not skip creative
  players when called directly.
- A broken gate frame still closes the gate. The shrine lore book is a vanilla written book with a
  Latin title and author. The mage hut of the design does not exist; the wandering wizard sells the
  potions.
- One `dread_enemy` serves all four tiers, and running from it changes nothing: it leaves at dawn.
- School sites, the shrine and the forbidden district cannot be broken in survival, including blocks
  a player placed there; pistons are not stopped. Worlds with islands where a school now stands get
  the school placed over them.
- Creatures can chase a player onto the hub plaza. The hub's launch pad sits on the bridge path.
- The master returns whenever a player is near an empty tower. The Umbra tower is visible from the
  start; only its master refuses to speak.
- Upgrading an old hub places the hub template again over anything built in its blocks.
- Changing the plant list or island layout changes islands saved but not yet generated. Far leaves
  may decay. Islands have no way home but the void, building or gliding.
- A collapsed shrine keeps its entry in the registry. A `/summon`ed Keeper talks but builds nothing.
- Opening the portal with Lux does not ask claim mods. The block permission check fires the real
  "use block" event, so other mods see it.

**Interface, progression and config**
- The client swings the arm even for a refused cast, and the held book re-equips behind its screen.
- The book data packet has no size cap and may be sent twice to a player joining after a reload.
- HUD: the XP line can touch the hotbar frame or a long action-bar message. A level above a shortened
  table's cap shows until the next XP grant.
- A forbidden spell counts double against a player. Each harmed creature carries one tag per caster.
- A backward time jump gives a fresh day of cast XP.
- One invalid `wizard_levels` row makes the server config fall back to its defaults.
- On NeoForge a mod cancelling a death at normal priority still lets the kill XP through.
- `wand_durability` applies to new wands only.
- The quest board lists the school whose tower it stands in.

**For developers**
- NeoForge lists the menu screens again (`MagicBoomNeoForgeClient`); add a new table to both.
- `tools/structures.py` writes the templates; edits made in game are lost if it runs again.
