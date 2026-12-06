# Magic Boom — Known Issues

Small problems found in reviews and playtests that were deliberately left for later. Each line says
what happens and, where one was suggested, the fix. Remove a line when it is fixed.

---

## Open work

- **Forbidden wands and books (owner request, 2026-11-30), built as builder calls in M8:** one
  forbidden wand (`forbidden_wand`: `soul_drain`, `curse`, `oblivion`; netherite ingot + echo shard +
  wither rose + amethyst shard) and one Forbidden Tome (`forbidden_spell_book`: all twelve forbidden
  spells; netherite book + echo shard + wither rose). The tome is the only book allowed to list
  forbidden spells. Say if the owner wants other sets, more wands, or a different recipe.
- The other new school spells (about 40) are still verbal only; no book or wand lists them. Adding
  them changes every book's contents, so it waits for the owner's book layout.
- **NeoForge manual playtest of books and the ten book spells.** Both are covered by GameTests on
  NeoForge, and the owner played them on Fabric, but the book screen and the new spells have not
  been tried by hand on NeoForge yet.
- **NeoForge manual playtest of wands and the wand tables.** Covered by GameTests on both loaders;
  not yet tried by hand on NeoForge.
- **No remote, so CI has never run.** `.github/workflows/build.yml` builds both loaders and runs
  the unit tests once the repository is pushed to GitHub.
- **Both loaders build a jar with the same name** (`magicboom-0.1.0.jar`); add a loader suffix
  before publishing.

## Umbra (M8)

- The six Umbra spells (`silence`, `fear`, `sleep`, `blind`, `siphon`, `spectral_wolf`) and the
  twelve forbidden spells are verbal only; no book or wand lists them yet.
- Forbidden spells (builder calls, all numbers in the spell JSON): `raise_dead` and `demon` call
  wolf-bodied servants (`Familiar` with more health and damage, no own model); `dominate` points a
  mob at its nearest enemy once, it does not control it for the whole time; `curse` and `plague` are
  plain area status spells (the plague does not spread); `nightmare` is darkness, nausea and decay
  (not "while asleep"); `soul_steal` and `withering` change max health with a timed, unsaved
  modifier; `unmake` erases a 3x3x3 cube only where spells may break blocks and does nothing when
  `spell_block_damage` is off.
- The dark pact: the district is an island east of the Umbra school (5, 100, -95) from hub version
  10; its bridge is laid when a player masters Umbra and the master tells the coordinates. The
  altar lists spells as clickable chat lines that run `/pact <spell>` (no screen). Pact cost: 2
  hearts, 8 amethyst shards, an echo shard, the wither rose charge; the spell gives 1 point.
- `silence` and `sleep` hold a non-boss mob by switching its AI off, so the mob cannot move either;
  `silence` does not stop a player from casting. `fear` sends mobs 14 blocks away once; they may
  turn back when their goal ends. `siphon` only takes mana from players, not mage mobs;
  `spectral_wolf` calls the same wolf as `familiar` (one per caster) for 30 s.
- The Umbra tower is not hidden: the island, bridge and tower stand from the start, and only the
  master refuses to speak until the player knows a spell of every other school.
- The forbidden-spell artifact and uniform effects (−1 mana, −1 point at the daily check, power on
  Umbra spells) exist, but no forbidden spell does yet, so only the daily point and the power bonus
  show in play; the −1 mana is covered by GameTests with a spell marked forbidden.
- `arena_shadow` has no block item; creative players place it with `/setblock`. Textures are
  placeholders from `tools/umbra_assets.py`; Shade, Hollow Knight and Tenebris use the zombie model,
  the Grave Wisp the ghast model.

## Lumen (M8)

- The six Lumen spells (`reflect`, `night_eye`, `dispel`, `aegis`, `sanctuary`, `last_stand`) are
  verbal only; no book or wand lists them yet. `reflect` reuses the Arcanum mirror ward (4 s).
- `aegis` costs 8 mana and `last_stand` 10 (designed 10 and 12) so a caster at base max mana can
  cast them; `last_stand` stays armed for 60 s and ends with the first lethal blow.
- `sanctuary` pushes non-boss hostile mobs out every 0.25 s instead of blocking their path, so a
  fast mob can clip in for a moment.
- The Lumen uniform's out-of-combat regeneration counts from the last mob hit; a player who has just
  joined has none for their first ten seconds.
- Lumen healing bonuses (uniform 2% per piece, artifact 20%) apply to the `mend` heal only; Lumen
  spells that do not heal are unaffected by the artifact.
- `arena_flash` has no block item; creative players place it with `/setblock`. Textures are
  placeholders from `tools/lumen_assets.py`; the Dawn Sentinel, Light Warden and Solara use the
  zombie model, the Radiant Moth the ghast model.

## Aer (M8)

- The six Aer spells (`feather`, `frost`, `telekinesis`, `dash`, `water_walk`, `whirlwind`) are
  verbal only; no book or wand lists them yet.
- `whirlwind` hits once for 8 (design said two ticks of 5); `water_walk` is applied server-side, so
  the client may rubber-band slightly while walking on water.
- Zephyros walks the floor on a scaled zombie model instead of hovering; the Gale Wisp, Storm Falcon
  and Tempest Herald reuse the ghast, chicken and zombie models. Textures are placeholders from
  `tools/aer_assets.py`.
- `arena_gust` has no block item; creative players place it with `/setblock`.
- The full Aer uniform keeps slow falling on its wearer, so the wearer never takes fall damage.

## Terra (M8)

- The eight Terra spells (`venom`, `quake`, `barrier`, `thorns`, `lance`, `crush`, `petrify`,
  `familiar`) are verbal only; no book or wand lists them yet.
- The Terra creature, boss, quicksand, uniform, and item numbers (Terramach's abilities, the
  quicksand range, the Sentinel's slam, the Thorn Beast's thorn) are Java constants, not config or
  data.
- `arena_quicksand` and `force_wall` have no block item; creative players place them with
  `/setblock`.
- Terra textures, models, uniform armor layers, and creature skins are placeholders from
  `tools/terra_assets.py`; the Root Crawler and Thorn Beast reuse the spider and pig models, and
  Terramach the zombie model scaled up. The uniform cannot be dyed.
- `barrier` skips cells that hold an entity, so a wall raised around a creature has a gap there.

## Ignis (M8)

- The three new Ignis spells (`nova`, `chain`, `meteor`) are verbal only; no book or wand lists
  them yet.
- The Ignis creature, boss, vent, uniform, and item numbers (Pyraxis's abilities, lava vent
  schedule/damage/range, Flame Warden wave, Ember Imp bolt) are Java constants, not config or data.
- `arena_vent` has no block item; creative players place it with `/setblock`.
- Ignis textures, models, uniform armor layers, and creature skins are placeholders from
  `tools/ignis_assets.py`; the uniform cannot be dyed.

## Arcanum arena (M7c)

- The arena's numbers (wave sizes 3/4/5, 3 s pauses, 10 s to fail, 10 min rest), the Weaver's
  (bind every 8 s for 2 s, pull 3, reach 12, 5% island share), Aetheron's (bolt intervals, barrage
  5 × 3, swap burst 7 within 3, mirror 4 s), the rift wait (2 s), the first-clear +1 max mana, and
  the vault loot are Java constants, not config or data.
- The potions of the design are missing: the Weaver drops no `potio_minor` and the vault gives no
  potions or `potio_growth` until potions exist.
- Only one artifact exists, so "one artifact active at a time" is not enforced yet.
- The spell mirror sends back the damage of a spell, not the spell itself: a spell's fire or
  knockback is not mirrored.
- Aetheron killed outside an arena (a spawn egg) gives no credit; credit comes only from an arena
  clear. A boss removed by a command counts as killed for the clear.
- Arena creatures that fly or are knocked over the walls (the arena has no roof) are sent back to
  the floor each tick; one moved more than six blocks past the walls in a single tick would escape
  the count.
- `/kill` does nothing to Aetheron during his 2 s phase change (every damage is refused then).
- The spell book's cooldown display does not include the artifact's −10%; the real cooldown does.
- Thread bind aims at the Weaver's target, which is usually but not always the nearest player.
- The altar, rift pads, and vault have no block items; creative players place them with
  `/setblock`.
- A running fight is not saved; a server stop mid-fight loses it (the arena comes back idle).
- Thread bind does not skip creative players when called directly; in play it only aims at its
  target, and mobs never target creative players.

## Arcanum school (M7b)

- The `training_dummy` and the `banner_arcanum` block come later (the tower uses vanilla purple
  banners).
- The Master of Threads' "turned in" line is a draft (`docs/dialogue.md` §2) for the owner to
  approve.
- Survival players cannot break blocks on the school's site (the island up to the roof, and the
  bridge), which also means blocks they place there themselves cannot be broken again outside
  creative. Explosions and pistons are not stopped. Worlds that generated floating islands where the
  school now stands get the school's blocks placed over them (trees cut through, half islands left
  beside it).
- Nothing spawns on the 16 bridge blocks next to the hub, but a creature chasing a player can still
  follow them onto the plaza. The tower's wooden door keeps creatures out unless a player leaves it
  open.
- The hub's purple launch pad sits in the middle of the path to the bridge: a player who knows
  Pervenire and walks straight over it is thrown into a glide. Walking past it on either side of the
  3-wide path avoids it.
- The master is put back whenever a player is near the tower and none stands in it, so killing him
  with `/kill` brings a new one; there is never more than one in the tower.
- The spawner's numbers (cap 6, radius 32, distance 16–28, every 5s, 60/40 split), the creatures'
  stats, and the quest numbers (10 kills, 4 and 8 fragments, 25 casts) are Java constants, not
  config or data.
- The quest board lists only the school whose tower it stands in (Arcanum anywhere else).
- Uniform armor layers are flat purple placeholders; the uniform cannot be dyed.
- The Mirror Wisp's bolt is a spell projectile named `bolt`; it does not count for anyone's Trial of
  Knowledge (only player casts do) and Reddo does not copy it (only player spells).

## Arcanum spells (M7a)

- The new spells are verbal only: no book or wand lists them. Until the M7b quests teach them, they
  are learned with `/magicboom learn`.
- The homing turn rate (0.25 per tick), the homing cone (60°), the homing and ricochet search radius
  (8 blocks), the Vigil fire interval (1s) and health (10), the Porta travel wait (2s), and the
  Perturbo stumble range are Java constants, not spell JSON.
- A bouncing projectile forgets whom it has hit when its chunk reloads, so it may hit an earlier
  target again.
- A Capio item stored in a chest keeps its lent enchantment until a player picks it up again (the
  check runs on player inventories); it cannot be combined, ground, or enchanted meanwhile.
- `/magicboom reset` wipes the Sinus pocket along with the rest of the player's data.
- The Sinus pocket is saved with the world (overworld saved data) while the player's inventory is
  saved on logout; a crash between a logout and the next world save can lose or repeat the last
  moves between the two. Suggested: save the pocket file when the pocket closes.
- On NeoForge a death drop does not fire the toss event, so a Capio item dropped on death keeps its
  lent enchantment until a player picks it up (then it is stripped within a second).
- A Vigil shot that misses flies on a few blocks and can hit a villager behind its target, which
  costs the caster a forbidden point like any spell hit.
- Porta only links two spots in the same dimension, and a portal end closes when the other end's
  chunk is not loaded.
- The Vigil turret and the Pullus chicken have no spawn eggs; the turret's look is a placeholder
  (a floating amethyst cluster).
- Reddo turns the warded player toward the attacker for the copy and back in the same tick on the
  server; another mod reading the player's rotation in between sees the turned view.
- Perturbo reverses the keys on the confused player's own client; a client without the mod (not
  possible on a server that requires it) would ignore it.

## World (M6b)

- Gliding replaces a slow falling potion the player already had: the glide's endless slow falling
  takes its place and is removed on landing.
- The wand plants' logs and leaves are not registered as flammable, so fire does not spread to
  them; Echinacea has no flower pot, and there are no stripped logs, wood, stairs, or slabs.
- Launch pad speeds (4.8 up, 3.6 out), the glide's speed keeping (0.99), the void height (y 0),
  and the island numbers (spacing, sizes, plant counts) are Java or worldgen constants, not config.
- The Island Guardian's lines are a first draft (`docs/dialogue.md` §1b) for the owner to approve.
- The Island Guardian has no spawn egg, like the Keeper.
- Upgrading an M6a hub places the whole hub template again: anything a player built inside its
  volume at the template's block positions is replaced, and a container there is emptied.
- Islands come from their seed when a saved piece reloads; changing the plant list or the layout
  code later changes islands that are saved but not yet generated.
- Leaves on an island far from its log (a fancy Celtis) may decay like vanilla leaves would.
- Islands have no launch pads or bridges back: a player gets home from an island only through the
  void (half health) or by building, or by gliding from higher ground.

## World (M6a)

- The Regnum sky is the overworld sky in the biome's violet colors; the dark violet sky with
  drifting crystal lights needs client sky effects (one registration per loader).
- The shrine chest has no `potio_minor` yet (potions do not exist), and the lore book is a vanilla
  written book, not the `lore_book` item; its title ("Regnum Arcanum") and author ("Custos") are
  plain Latin strings, since a book cover cannot be translated.
- The Keeper has no spawn egg (registry lists one); `/summon magicboom:keeper` makes a Keeper
  without a shrine, who talks but cannot build or collapse anything.
- The GameTest server does not create datapack dimensions, so the trip into the Regnum (hub
  placement, arrival, `last_portal`) is only checked by hand.
- The hub and the shrine are not protected: players can break them, and a broken gate frame closes
  the return gate (Lux cannot reopen it, since only shrine frames open). Suggested: make the
  frames unbreakable or let the gate rebuild itself.
- Beds explode in the Regnum (`bed_works` false, as in the Nether); the docs do not say what beds
  should do there.
- A collapsed shrine leaves its record in the registry for good (marked collapsed); harmless, but
  the file grows by one entry per refused shrine.
- The portal materials (14/4/1), the dialogue distance (6), the portal wait (20 ticks), and the
  hub coordinates are Java constants, and the material counts are repeated in the dialogue lines.
  Suggested: move the materials to the server config and pass the counts to the lines.
- Opening the portal with Lux does not ask claim mods or spawn protection (only shrine frames
  open, so the impact is small).
- `tools/structures.py` writes the templates; once they are edited in-game with structure blocks
  the script and the edited files will disagree.

## Verbal casting and mana (M2)

- The world-save mana write lands one save behind: `SERVER_LEVEL_SAVE` fires after the level data is
  written. Mana regenerates, so a crash loses little. Fix: copy live mana in `PlayerDataFile.save()`.
- `blink` while riding: the caster is snapped back to the mount but mana and cooldown are paid. Fix:
  dismount first or fail when `isPassenger()`.
- `mend` at full health still costs mana. Fix: return false from `HealEffect` at full health.
- `ProjectileDamageEffect.DEFAULT_FLIGHT` repeats the `ProjectileSpec` codec defaults, and a spell
  projectile has no lifetime cap in ticks.
- Projectile gravity is not synced to the client (latent: `bolt` has gravity 0).
- When a ward ends it subtracts the whole ward amount, so after damage used up the ward's share it
  can take absorption from another source (a golden apple).

## Spell books (M3)

- The book screen shows the clicked spell before the server confirms it; if the server refuses
  (a reload in between), the screen shows the wrong spell. Fix: read the stack component every frame.
- The feedback name is empty when a book item's JSON is missing. Fix: fall back to the item name.
- The client swings the arm even for a cast the server will refuse.
- Changing the selection changes the held stack, so the item visibly re-equips behind the screen.
- `BookDataSyncPayload` stores `CastLevel` as a boolean and has no size cap; a huge datapack could
  exceed the custom payload limit.
- A player who joins right after a reload receives the book data twice (harmless).
- Upgrading a book through its recipe drops the selected spell.

## Progression (M5)

- The daily forbidden fight sends one `dread_enemy` (tier 1-4: 30/60/100/160 HP, 4/6/8/11 damage)
  14-20 blocks away; the escape rule (more than 64 blocks) changes nothing and the enemy never
  leaves by itself, so several can pile up for a player who keeps fleeing. One entity serves all
  four tiers instead of four entity ids, and uses the Shade's placeholder texture.
- Hitting a player with a forbidden spell counts double: effects report each target through
  `SpellContext.landed`, which adds the spell's points once more for a player target.
- The first-hit penalty mark is an entity tag per caster (`magicboom.harmed.<uuid>`); a creature
  hit by many players carries one tag each.
- `/magicboom learn` with a variant id now fails with a message (the M4 known issue is fixed).
- A backward time jump to a different day gives a fresh day of cast XP (operator action).
- On NeoForge, Architectury forwards the death event at high priority, so a mod that cancels a
  death at normal priority still lets the kill XP and point through.
- A new player's starting mana ignores a level-1 `max_mana_bonus` above 0 in a custom table.
- An M4 config file logs one error per missing progression key and is not rewritten with them; a
  tuned `mistype_damage` is dropped. Suggested: log missing keys at info and write them back.
- One invalid `wizard_levels` row makes the whole server config fall back to defaults.
- A stored level above a shortened table's cap shows on the HUD until the next XP grant.
- HUD: with `above_hotbar` the XP line touches the selected-slot frame; with `bottom_center` the
  level label can meet a long action-bar message. The level only shows while the mana bar does, and
  there is no command to read it.
- Kill XP has no cap, so a mob farm hit with area spells gives XP without limit.
- With `doDaylightCycle` off the day never changes: no dawn checks, and the cast XP cap never resets.

## Wands (M4)

- Feedback for a wand-only variant names it by its id (`bolt_fire`), since the feedback payload
  carries a plain name. Fix: send the lang key for spells without an incantation.
- The menu screens for NeoForge are listed twice (`MagicBoomClient.registerMenuScreens` for
  Fabric, `MagicBoomNeoForgeClient` for NeoForge); a new table must be added to both.
- Table screens are flat placeholder fills, with no GUI texture yet.
- A `magicboom:wand` component missing `durability` or `max_durability` fails to load. Fix:
  optional fields with defaults.
- A spell projectile's fire and status effects land even when the hit itself is blocked (shield,
  creative). Fix: apply them only when `hurt` returns true.
- The `disarm` pickup delay (40 ticks) is a Java constant.
- A wand from `/give` or the creative menu shows no durability line until its first failure.
- `wand_durability` only sets new wands; repair caps at the wand's own maximum, so lowering the
  config does not cap older wands.

## Book spells

- The cone half-angle (30°) and the knockback conversion are Java constants; a datapack cannot tune
  them. Suggested: an optional `cone_angle` spell field.
- `bind`, `levitate`, `reveal`, and `veil` store the duration both in `duration_ticks` and in
  `status_effects[].duration_ticks`; only the second is used.
- Spells can hit the caster's own mount. Fix: skip entities with the caster's root vehicle.
- A PvP-protected player standing in the line blocks `thunder`, `shatter`, and `bind` at a mob
  behind them. Fix: apply `Targets.mayAffect` inside the hit search.
- `unlock` on trapdoors and fence gates skips the vanilla open/close sound, the water tick of a
  waterlogged trapdoor, and the gate turning to face away from the caster.
- The visual-only lightning of `thunder` may still scrape copper or power a lightning rod under the
  target.
- The block permission check fires the loader's real "use block" event, so any mod listening to it
  sees a synthetic right-click, not only claim mods.
