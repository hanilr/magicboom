# M8 Ignis — Design

Status: draft for the owner's approval (2026-12-02).

## Intent

M8 adds the second school, Ignis, to the Regnum: its three spells, its island and tower, the Master
of Embers with the three Ignis trials, the three Ignis creatures, the crimson uniform, and the arena
with the Flame Warden and Pyraxis. The Arcanum pieces (`SchoolSite`, `SchoolQuest`, `MasterService`,
`ArenaSite`, `ArenaFight`, `BossPhases`, `SchoolSites`) are reused; whatever still names Arcanum
directly is made generic so the remaining four schools only need their data and their content.

Owner decision, 2026-12-02: Ignis is the next school, and forbidden wands and forbidden spell books
stay out of M8 (`docs/known-issues.md`).

## Goals

- **M8a, the Ignis spells:** `nova`, `chain`, and `meteor` (`docs/balance.md` §1), including the
  block damage `meteor` may do (`docs/balance.md` §6).
- **M8b, the Ignis school:** the island, tower, and bridge; `master_ignis` and the three trials
  (`docs/books.md` §4); `fire_burst` and `thunder` taught at Entry; the Ember Imp, the Cinder Hound,
  the Flame Warden, and `ember`; discovering the school; the crimson uniform.
- **M8c, the Ignis arena:** the arena island east of the school, the lava-vent hazard, the Flame
  Warden as the elite, Pyraxis with his three abilities, `artifact_ignis`, `school_key_ignis`, and
  the tower vault.
- The generic parts of the M7 code are separated from the Arcanum content, so Terra, Aer, Lumen,
  and Umbra are content work later.

## Non-goals

- The other four schools, their arenas, and their spells.
- Forbidden wands and books, the Umbra district, and forbidden content.
- Potions in drops and vaults; the vault keeps the gold book and amethyst it has for Arcanum.
- `training_dummy`, `banner_ignis`, advancements, and hand-made art.
- Book and wand entries for the three new spells: like the M7a spells, they are verbal only for now.

## Anti-goals

- A second school must not change how the Arcanum one behaves; every Arcanum number stays, and every
  Arcanum test still passes (a test that calls a refactored helper is adapted, never dropped).
- No arena fight in the Ignis arena repeats the Arcanum pads: the Ignis hazard is lava vents, and
  the two must not interfere with each other's state.
- Nobody farms the Ignis first clear or the artifact: both are once per player.
- The Ignis site is never placed inside the hub, a plant island, or another school.

## The Ignis corner of the Regnum

- **The hub's paths** are six 3-wide lines at 30° steps (`tools/structures.py`, `PATHS`); the red
  one is Ignis and runs north-east.
- **The school island** is centered on (55, 100, −95), radius 14, 110 blocks from the hub like the
  Arcanum island. The island template, the tower, and the door are described below.
- **The bridge** follows the red path's line: 3 wide, blackstone and red concrete, low walls, a soul
  lantern every eight blocks, from the path's end at (9, 100, −15) to the island's south-west rim at
  (48, 100, −83). It is 79 blocks long, like the Arcanum bridge.
- Because a 30° line cannot be a rotated NBT template, the diagonal Ignis bridge is **laid block by
  block** along its segment by the school's bridge builder; the axis-aligned Arcanum bridge and the
  Ignis arena bridge stay templates.
- A school site's bridge is therefore a **segment** (its deck center line's two ends) rather than a
  run along x; an axis-aligned segment places the site's bridge template, a diagonal one is laid
  along the segment with the same deck materials.
- **The tower door faces south**, where the bridge's short red path meets the island; the arena is
  east of the island.
- **The arena island** is centered on (120, 100, −95), radius 18, joined to the school island's east
  rim by a 32-block bridge along x (from (70, 100, −95) to (101, 100, −95), one block short of the
  arena's west rim at x 102). Its single arch faces **west**, toward the bridge; Pyraxis appears on
  the east side.
- **Placed once with the hub:** a new hub version 5 places the Ignis school, its bridge, the arena,
  and its bridge on the next server start of an older Regnum. Plant islands keep 24 blocks clear of
  the island, the bridges, and the arena.

## The school

- **Tower:** the same six-level 11×11 tower as Arcanum (`docs/world.md` §5.1), themed in crimson:
  red concrete, terracotta, and deepslate, magma-block accents, vanilla red banners, soul lanterns,
  a red beacon beam on the roof, the vault in the basement, target blocks in the training room, and
  the master with the `quest_board` in his chamber.
- **The master:** `master_ignis`, the Master of Embers, on the villager model with a red robe
  texture. His five lines are already written in `docs/dialogue.md` §2; the turned-in line is a new
  draft for the owner.
- **Discovery:** the first time a player stands in the tower, +2 max mana, the discovery XP, and a
  message, exactly as for Arcanum.
- **Quests** (`docs/books.md` §4; each also gives +50 XP):

  | Trial | Asks for | Teaches | Gives |
  |---|---|---|---|
  | Entry | 10 Ignis creatures, 4 `ember` | `fire_burst`, `thunder` | hood |
  | Knowledge | 25 casts of `Erumpere` (`fire_burst`), 8 `ember` | `nova` | robe |
  | Mastery | defeat Pyraxis | `chain`, `meteor` | leggings, boots, `school_key_ignis` |

  `fire_burst` and `thunder` already exist as book spells; a player who knows them simply keeps
  them, and the rest of the group is still taught.
- **Creatures** (`docs/world.md` §11), tuned like the Arcanum ones so a netherite book's `bolt` kills
  a flier in one shot and a walker in two:

  | Creature | Health | Behavior | Drop |
  |---|---|---|---|
  | Ember Imp | 10 | flying, fire bolt (4 damage, ignites 2 s) from 16 blocks | 0–1 `ember` (50%) |
  | Cinder Hound | 18 | fast melee, 4 damage | 0–1 `ember` (50%) |
  | Flame Warden (elite) | 30 | melee, 6 damage; Flame wave every 8 s: 4 damage and 3 s fire within 4 blocks | 1–2 `ember` |

- **Spawning:** the school spawner keeps up to 6 Ignis creatures within 32 blocks of a player on the
  island or bridge, 16–28 blocks away, 60% Cinder Hounds and 40% Ember Imps, and one Flame Warden in
  twenty while none is alive on the site. The creature mix becomes a per-school table instead of the
  Arcanum enum.
- **Uniform** (`docs/world.md` §5.2): crimson hood, robe, leggings, and boots, leather armor stats,
  the usual shapeless recipe (leather piece + 2 red wool + 1 amethyst shard). Each piece gives +2%
  Ignis spell power; the full set gives fire resistance while worn. The power share is a new server
  config key; the set's effect is fixed by the design.
- **School material:** `ember`.

## The arena

- **Floor:** basalt and deepslate with red accents, 25 blocks across (radius 12), 3-block walls, 6
  pillars, and the spectator ledge, as in the Arcanum arena (`docs/combat.md` §1).
- **Seal:** the west arch fills with red stained glass while a fight runs and opens when it ends.
- **Altar:** the existing `arena_altar` just inside the arch starts the fight; peaceful, busy, and
  resting answers are the same as Arcanum's.
- **Hazard, lava vents:** when Pyraxis reaches his second phase, four `arena_vent` blocks appear on
  the floor around the center. Each erupts every 8 s after a 1 s warning (smoke and sound): 3 damage
  and 2 s fire to players within 2 blocks, at most once per eruption per player. The vents are
  removed when the fight ends either way.
- **Waves:** 3, 4, and 5 creatures, 60% Cinder Hounds and 40% Ember Imps, 3 s between stages; then
  one Flame Warden; then Pyraxis. A fight with no living player inside for 10 s fails and cleans up;
  a clear rests the altar for 10 minutes or until the arena is empty.
- **Pyraxis, the Ashen King:** 200 HP, 7 damage, fire immune, knockback-immune, and in the
  `magicboom:bosses` tag, which the control spells that exist today (swap, polymorph, confuse)
  already respect through `Targets.isFixed`; the tag also covers the boss immunities listed in
  `docs/combat.md` §2 when those spells arrive. He walks the arena floor (a blaze model) and keeps
  his distance from his target, with no melee fallback.
  - **Basic attack:** a fire bolt (7 damage, ignites 2 s) at his target every 2 s, every 1.5 s in
    phase 3.
  - **Phase 1, Fire nova** every 8 s: 1 s of warning, then 6 damage and 3 s fire to players within
    5 blocks.
  - **Phase 2, Flame trail** joins the rotation: with `BossPhases`' existing schedule he alternates
    Fire nova and Flame trail every 8 s, and for 4 s after a Flame trail burning spots stay where he
    walks; a player takes 2 damage and 1 s fire within 1.5 blocks of a spot, at most once every
    10 ticks.
  - **Phase 3, Meteor rain** completes the rotation: he uses all three abilities, one every 5 s, and
    Meteor rain marks four spots (one per player, the rest random within 12 blocks of him); after
    1 s each takes 6 damage and 2 s fire in a 2-block radius.
  - A phase change takes 2 s in which he cannot be hurt, with a sound and a chat line to the players
    inside. He is put back at his spawn point if he ever leaves the arena, and shows his boss bar to
    everyone within 32 blocks.
- **Rewards:** 4 `ember` when he dies; every player inside at that moment gets the boss kill,
  `arena_ignis` in their cleared areas (+1 max mana the first time), and `artifact_ignis` on their
  first Pyraxis kill (to the inventory, dropped at their feet if full).
- **`artifact_ignis`:** while it is in the offhand or the hotbar, a spell that sets a target on fire
  sets it on fire 2 s longer. It does not touch damage or cooldowns.
- **Vault:** `school_vault` in the Ignis basement; `school_key_ignis` opens it once per player and is
  kept; the loot is the same shape as Arcanum's (a gold spell book and 4–8 amethyst shards).

## The spells

All three are Ignis, verbal only for now, and use the existing spell JSON schema.

| Id | Name | Target | Numbers | Behavior |
|---|---|---|---|---|
| `nova` | Nova | Area | 7 damage, 6 radius, 5 blocks knockback, 7 mana, 6 s cooldown | A ring of fire around the caster; every living thing the caster may affect is hit and pushed away. The caster is never hit. A cast with nobody in range costs nothing. |
| `chain` | Catena | Target | 6 damage per target, up to 3, 20 range, 7 mana, 10 s cooldown | Lightning strikes the first target, then jumps to the nearest creature within 8 blocks that was not hit yet, twice more. Needs a first target in range. |
| `meteor` | Bothynus | Ground | 12 damage, 3 radius, ignites 3 s, 30 range, 9 mana, 12 s cooldown | A meteor falls on the first block the caster aims at; everything in the radius takes the damage and burns. |

- `meteor` breaks blocks only when the server config `spell_block_damage` is true, never inside a
  Regnum structure (school site, bridge, arena), never unbreakable blocks, and never block entities
  that hold items; it goes through the loader's block-break permission check, so spawn protection and
  claim mods are respected (`docs/balance.md` §6). The broken volume is a shallow dome two blocks
  below the impact, radius 3.
- The three spells need three effect classes: `area_burst` (`nova`), `chain` (`chain`), and `meteor`
  (impact + block damage). `magicboom:cone_fire`'s ignite and the projectile's `ignite_ticks` both
  grow by the artifact's 2 s through one helper.

## Items and blocks

- New items: `ember`, `artifact_ignis`, `school_key_ignis`, the four `uniform_ignis_*` pieces, the
  spawn eggs of the three creatures and the master.
- New block: `arena_vent` (no block item, like `arena_rift`).
- New entity types: `ember_imp`, `cinder_hound`, `flame_warden`, `pyraxis`, `master_ignis`.
- New tag: `magicboom:school_mobs/ignis`; `flame_warden` also joins `magicboom:elites`, and
  `pyraxis` joins `magicboom:bosses`.

## Making the M7 pieces generic

1. **SchoolSite:** the bridge becomes a start/end segment (its deck center line) and the door side
   becomes part of the site; `onBridge`, `area`, `protects`, and `clearOf` work on the segment. An
   axis-aligned segment places the site's bridge template; a diagonal one is laid along the segment.
   Arcanum's numbers reproduce the current axis-aligned bridge; `of` returns Arcanum and Ignis.
2. **SchoolSites:** a per-school creature table (normal types with weights, spawn heights, elite type
   and its share) replaces the hardcoded construct/wisp/weaver pick; the hub gap is measured along
   the bridge segment from its hub end. The master's east-facing chamber stays as it is, since both
   towers share the layout.
3. **ArenaSite:** the bridge becomes a segment and the arch has a facing; altar, arch, boss spawn,
   wave spawns, and hazard spots are derived from it. Arcanum (arch east) is unchanged; Ignis has its
   arch west.
4. **ArenaTheme:** per school: normal wave types and weights (and each one's spawn height), the
   elite, the boss entity and id, the artifact item, the seal glass, and the hazard (Arcanum: rift
   pads; Ignis: lava vents). ArenaService spawns, seals, credits, and cleans up from the theme.
5. **SchoolBoss:** the boss plumbing Aetheron has (boss bar, phase tracking and the 2 s change,
   damage refusal, leash and spawn return, save/load, allies, effect filter) moves to one base class
   that Aetheron and Pyraxis extend. `BossPhases` keeps the phase and interval math; each boss names
   its own abilities.
6. **QuestBoardBlock and SchoolVaultBlock:** the board already finds the school whose tower holds
   it, so only its out-of-tower fallback still says Arcanum (left as is). The vault finds the site
   whose `vaultPos` matches and accepts only that school's key, recording that school.
7. **SchoolUniform:** a per-school uniform table (pieces, armor material, per-piece bonus, set bonus);
   Arcanum keeps its mana discount and +1 max mana; Ignis gets the power bonus and fire resistance.
8. **SchoolQuest, ModEntities, MasterService:** the Ignis chain, the new entity types, and
   `master_ignis`.

## Player data

No new version. School quests, discovered schools, boss kills, cleared areas, and opened vaults are
already keyed by school or area id, so an Ignis save is the same version 7 as an Arcanum one.

## Testing

- Unit tests: the chain's jump order and its stop after three targets, the meteor's impact volume,
  Pyraxis' ability schedule per phase, the Ignis quest chain (groups, material, boss), and the site
  geometry (segment distances, arch facing, altar and boss spawn).
- GameTests: `nova`, `chain`, and `meteor` (damage, knockback, target limit, block damage behind the
  config, protected structures untouched); the Ignis uniform's power; the artifact's extra fire; the
  Ignis master from greeting to Mastery turn-in; the spawner's Ignis mix; placement, discovery, and
  protection on a stand-in Ignis site; the arena fight (altar, waves, elite, vents from phase 2,
  Pyraxis' phases and abilities, clear credit, artifact once, vault once with the Ignis key, the
  quest board showing Ignis).
- Both `:fabric:runGametest` and `:neoforge:runGametest` pass, plus `:common:test`.
- Template numbers checked against `tools/structures.py` as in M7b and M7c.
- Manual playtest by the owner on Fabric.

## Calls made by the builder (for the owner to check)

1. Ignis sits at the end of the hub's red (north-east) path with a diagonal bridge laid block by block
   (30° cannot be a rotated template); its arena is east of the island; hub version 5 places them.
2. The three spells' numbers above (mana 7/7/9, cooldowns 6/10/12 s) and keeping them verbal only.
3. Ignis creatures at 10/18/30 HP to match the tuned Arcanum ones; the Flame Warden's Flame wave.
4. Pyraxis attacks with a fire bolt and uses Fire nova, Flame trail, and Meteor rain in his three
   phases; the lava vents are his hazard.
5. The Ignis uniform's +2% power per piece (config key `uniform_piece_power_bonus`) and the full-set
   fire resistance.
6. The Ignis vault gives a gold spell book and 4–8 amethyst shards, like the Arcanum one.
7. The shared `SchoolBoss` base and the other generic refactors above; Arcanum behavior and
   GameTests stay unchanged.
8. Pyraxis walks the floor on a blaze model and keeps his distance; his basic attack has no melee
   fallback.
