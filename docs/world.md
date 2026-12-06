# Magic Boom — World and Story

The story, the schools of magic, the portal, the dimension, and the world content.

---

## 1. Story Flow

1. The player finds a **black shrine** in the overworld. It is very rare.
2. A single **NPC (the Keeper)** stands at the altar. He explains magic, the schools, and the
   portal.
3. He asks the player to **join him**.
   - **Refuse:** the shrine collapses and the Keeper disappears: every block of the shrine is
     removed without drops, and the chest's contents fall to the ground. No new shrine is generated; the
     player must find another shrine elsewhere in the world. If a portal already stands at the
     shrine (built for another player), the shrine does not collapse, but the Keeper never speaks
     to the refusing player again.
   - **Accept:** the Keeper **teaches the player the first spell**, `Lux`.
4. The Keeper asks the player to bring the **portal materials**: 14 polished blackstone, 4 crying
   obsidian, and 1 amethyst shard.
5. When the player hands the materials over, the Keeper **builds the portal** himself.
6. The player **activates the portal** by casting `Lux`, the spell the Keeper taught, into the
   frame.
7. Through the portal lies the **Regnum Arcanum**, the dimension where the schools of magic exist.
8. In the Regnum the player learns spells from school masters, clears mob areas, and explores
   structures.

The first spell is always `Lux` (`light`). A new player knows no spells at all; the Keeper teaches
`Lux` when the player accepts his offer, and it is the only spell the player knows before entering
the Regnum.

## 2. The Black Shrine

- **Generation:** overworld only, **very rare** (at most one per 2000×2000-block region; the
  `random_spread` placement has spacing 125 chunks and separation 50), on flat ground (corners,
  middle, and the portal spot within 2 blocks of each other, no water) at least 10 chunks from
  villages, in the overworld land biomes listed in `has_structure/black_shrine`. Each shrine is
  placed with a random rotation.
- **Palette:** polished blackstone, blackstone bricks, deepslate tiles, crying obsidian accents.
- **Size:** 9×9 footprint, 6 blocks tall.
- **Layout:**
  - a 9×9 blackstone brick base,
  - four corner pillars with crying obsidian caps,
  - an open roof with a central opening,
  - a **central altar** of polished blackstone with a lectern on top,
  - the Keeper stands two blocks in front of the altar.
- **Loot:** a chest behind the altar containing a coal spell book, 2–4 amethyst shards, one
  `potio_minor`, and a lore book describing the schools. Until the potions exist the chest has no
  potion, and the lore book is a vanilla written book with translated pages.
- **Activation:** right-clicking the Keeper or the altar's lectern starts the dialogue.
- **Finding one:** the Wandering Mage sells a shrine map (a vanilla explorer map that points to the
  nearest black shrine).

## 3. The Portal

- **Frame:** 5 wide × 6 tall outer frame, 3×4 interior, built from **polished blackstone** with
  **crying obsidian** at the four corners.
- **Materials:** the Keeper asks the player for **14 polished blackstone**, **4 crying obsidian**,
  and **1 amethyst shard**. The player hands them over through the dialogue.
- **Builder:** the Keeper builds the portal after receiving the materials, at once, three blocks in
  front of the shrine's open side, facing the altar. He clears whatever stands in the frame's 5×6
  area; if an unbreakable block, a block entity, or a creature is in the way he refuses and takes
  nothing.
- **Activation:** the player casts `Lux` into the empty frame. When the spell's light lands on a
  block inside a complete, empty frame, the interior fills with `regnum_portal` blocks (a dark
  violet portal surface).
- **Persistence:** once opened, the portal stays open permanently.
- **One per shrine:** each shrine has exactly one portal. `Lux` opens only a frame the Keeper built
  for his shrine; a frame a player builds, even on the shrine's portal spot, stays inert. Aiming
  through the frame's empty middle works as well as aiming at its inner faces.
- **Travel:** a player who joined the Keeper and stands in the portal for one second (at once in
  creative) travels; a player who has not joined is told so and pushed back out. Other entities do
  not pass.
- **Arrival:** every shrine portal leads to the same place: the Regnum hub.
- **Return:** the hub's return gate sends each player back to the shrine portal they last entered
  through (stored per player), onto the shrine's side of it; a player with no stored portal goes to
  the world spawn.

## 4. The Regnum Arcanum

> **Current layout (owner decision, 2026-12-06; supersedes every hub, path, bridge and launch-pad
> remark below, which is kept as history).** There is **no hub**. A shrine portal leads, Nether
> style, to a small floating **arrival platform** of its own (`RegnumArrivals`): a blackstone disc
> at y 100, at a random spot within 450 blocks of the origin and at least 150 blocks from every
> school; the same portal always leads to the same platform. On it stand a return portal, soul
> lanterns and the Island Guardian. The **first time a player arrives** a chest on the platform
> holds a compass (the "Compass of the First School") that points to the Arcanum school; the other
> five schools must be found. The six schools (each with its arena, Umbra with the forbidden
> district) stand 800+ blocks apart, 600-1200 blocks from the origin, in different directions:
> Arcanum (-900, 300), Ignis (400, -1000), Terra (1100, 200), Aer (700, 900), Lumen (-500, 1000),
> Umbra (-1100, -600). **No bridges** join the schools to anything; a school and its arena keep
> their own short bridge. A school is placed when a player comes within 400 blocks of it
> (`RegnumHub.placeNear`). The ascent pylon lifts a player to a small sky dais at the same x/z. The
> launch pad block is gone. Worlds saved before this change keep their old hub as scenery; their
> schools are placed again at the new spots.

- **Dimension ID:** `magicboom:regnum`.
- **Sky:** dark violet, no sun; light comes from floating crystal clusters.
- **Terrain:** floating islands connected by bridges, with a central hub island.
- **Hub:** a circular plaza with six paths leading to the six schools.
- **Hazards:** the space between islands is open air, and **the ground lies far below** (section
  4.3). A player who falls below y -48, through the ground, is not killed: the void throws
  them back in front of the shrine portal they last came through (or to the world spawn) with at
  most half their health and no fall damage. Creative and spectator players are left alone.
- **Mobs:** school-aligned creatures, plus hostile rogue mages that use wands.
- **Layout:** the hub and the six school islands are fixed structures at fixed coordinates; the
  space between them is void with smaller generated floating islands.
- **So far (M6a):** the Regnum is void with the hub island only. The hub is centered on
  0, 100, 0: a plaza of radius 12 on an upside-down blackstone cone, six 3-wide path stubs in the
  school colors, soul lanterns, and the return gate north of the arrival point (0, 101, 0). It is
  placed the first time anyone travels there. The time stays at dusk (13000), there is no weather,
  nothing spawns, and beds and respawn anchors do not work (as in the Nether).
- **So far (M6b):** small floating islands fill the space around the hub (section 4.1). The Island
  Guardian stands on the plaza three blocks east of the arrival point and teaches `Pervenire`, the
  glide spell (since the launch pads went, it is for leaping between islands and landing safely after a fall). A launch pad at the end of each path throws a player who knows `Pervenire` about 85
  blocks up and outward (4.8 blocks/tick up, 3.6 out; a glide from it reaches roughly 350 blocks), already gliding (the pad starts the glide
  without mana; owner decision, 2026-12-01), so the player glides to an island. There are no bridges. Hubs placed before M6b get the pads and the Guardian
  when the server next starts.

### 4.1 Floating Islands and the Wand Plants

- Islands are a generated structure (`magicboom:plant_island`), about one per 7×7 chunks, never
  within 48 blocks of the hub's center. Each is an upside-down cone of stone and dirt with a grass
  top, radius 6–11, its top at y 80–110.
- Each island grows **one species** of the eight wand plants: trees get 1–3, bushes 3–6, and
  Echinacea 8–14 flowers.

| Plant | Kind | Wand input | Look |
|---|---|---|---|
| Stevia | bush | size `mini` | a tiny sugar herb |
| Genista | bush | size `small` | a little yellowish broom bush |
| Atriplex | bush | size `medium` | a saltbush |
| Celtis | tree | size `large` | a big hackberry tree |
| Fraxinus | tree | texture `thin` | a slender ash-family tree |
| Photinia | bush | texture `branchy` | a reddish, branchy shrub |
| Echinacea | flower | texture `smooth` | a pink flower |
| Vitex | tree | texture `thick` (rough bark) | a purplish tree |

- Trees and bushes have a log, planks, leaves, and a sapling. Leaves drop a branch one time in ten
  (and a sapling now and then, like oak). Two logs stacked craft into 4 branches; one log into 4
  planks.
- Echinacea has no log or sapling: broken by hand it drops one branch, with shears or silk touch
  the flower itself; 4 branches craft into 2 planks; in the Regnum, bone meal on it drops another
  flower.
- Saplings can be planted anywhere, but they (and Echinacea's bone meal) work only in the Regnum.

### 4.2 Realms and Island Terrain

- The Regnum is no longer one flat biome: it is a void world (noise generator, all air) whose
  **six realms** are biomes picked by two slow noises (temperature, humidity), regions a few
  hundred blocks wide. Each has its own sky, fog, water, ambient particles and sounds.
  The hub and school islands are fixed structures and sit in whatever realm they land in.
- A plant island's terrain follows the realm at its center (`IslandTerrain`); plants root on every
  top. Worlds made before the realms keep the old `magicboom:regnum` biome, which counts as a meadow.

| Realm (biome) | Terrain | Top / core | Extras | Air |
|---|---|---|---|---|
| Ember Barrens | ember | coarse dirt / blackstone | blackstone speckles | ash |
| Verdant Hollows | verdant | moss / stone | rooted dirt, moss carpet | spores |
| Gale Heights | gale | grass / calcite | short grass | clouds |
| Radiant Meadows | radiant | grass / diorite | sea lantern speckles | end rods |
| Arcane Reaches | arcane | podzol / tuff | amethyst speckles | witch sparks |
| Umbral Fens | umbral | mycelium / deepslate | brown mushrooms | souls |

### 4.3 The Ground and the Paths (owner decisions, 2026-12-06)

- **No launch pads.** The hub template has none; the Regnum is crossed on foot. Each of the six
  hub paths now runs straight on into its school's bridge: the gap between a path's end and its
  bridge is filled (hub version 11 also swaps pads in older hubs for path blocks). The pad block
  and the Island Guardian's glide spell stay in the game.
- **The ground.** Below the islands the Regnum has real ground: soul sand on soul soil on
  deepslate, rolling between about y 5 and 40, with **mountains** (a slow noise lifts the ground
  by up to about 30 blocks) and bedrock at the bottom. The islands, bridges and hub float well
  above it (their undersides stay above y 60). The biome source tells the two apart by height:
  below about y 66 it is the **Dread Depths**, above it one of the six realms. The realms are
  several hundred blocks across.
- **The ground's biomes** (picked by a slow weirdness noise, regions about 100–200 blocks across):
  the **Dread Depths** (`magicboom:dread_depths`), and three forests: the **Black Forest**
  (blackwood), the **Blood Forest** (bloodwood) and the **Ghost Forest** (ghostwood). **Only the
  Regnum's own creatures spawn there** (no vanilla mobs), in any light, but rarely (one attempt
  in four goes through, and each creature keeps others away from it). Dread Depths: Shades,
  Cinder Hounds, Root Crawlers, Thorn Beasts, Rune Constructs, Grave Wisps, Ember Imps, Gale
  Wisps, Mirror Wisps. Black Forest: Shades, Grave Wisps, Hollow Knights, Root Crawlers. Blood
  Forest: Cinder Hounds, Ember Imps, Thorn Beasts. Ghost Forest: Mirror Wisps, Grave Wisps, Rune
  Constructs, Gale Wisps. Nothing hostile spawns on the islands, because only the ground has
  spawners.
- **Ground woods** (`ModDreadwood`): blackwood, bloodwood and ghostwood each have a log and
  leaves and grow only on soul sand (a forest biome packs them; the Dread Depths has a few). They
  are raw material for the forbidden items to come; they have no planks or saplings yet.
- **Wand materials under the soul sand:** redstone, lapis, gold and emerald ores, about twice
  vanilla's amounts and only below y 24 (`ore_*` features), obsidian pockets, **amethyst geodes
  only deep down** (y -58 to -16, never at the surface), and fossils whose bone blocks make
  bone meal (skeletons no longer drop bones here).
- **Mana pools:** purple lakes on the ground (`magicboom:mana_lake`, filled with the
  `magicboom:mana_pool` block, which has no collision). A player standing in one gains 0.5 mana a
  tick, up to 5 above the maximum as overcharge, which drains away again by itself.
- **Caves:** the vanilla cave carvers cut the ground, with lava pools near the bottom. **Cave
  ruins** (`magicboom:cave_ruin`, about one per 9 chunks, y -48 and up to 14 below the surface)
  are round chambers in three kinds: a **crypt** (coffins, skulls, cobwebs), a **mana grotto** (a
  pool, amethyst and glowstone) and a **shrine** (an obsidian altar, pillars, soul fire). Each
  has a chest (`chests/regnum_ruin`) of the wands' materials.
- **Wizard villages** (`magicboom:wizard_village`, about one per 32 chunks): levelled soul sand
  round a square, 3–5 wizards' houses, and **six kinds**, each with its own materials and
  centerpiece: Hat Hollow (dark oak, purple roofs, a cauldron), Bone Hamlet (bone and basalt, a
  heap of bones), Crimson Cloister (crimson wood, a soul campfire), Moss Coven (mossy stone, a
  mana basin), Black Spires (tall blackstone towers, an obsidian obelisk) and Amber Camp
  (terracotta, a lectern and campfire). Every village has a quest board, a wizard in each house
  and one in the square (`wizard_villager`, who says one of six lines). Nothing hostile spawns
  inside one.
- A fall to the ground hurts and leaves the player among the creatures; the void return now only
  catches a player who falls below y -48. There is no way up from the ground yet (a player can
  build, or die and respawn).
- **Hub version 12** lays each path on, as wide as its bridge, from the plaza to the bridge's hub
  end (version 11 left a block open on the white and black paths).
- **Ascent pylons.** A rare ground structure (spacing 26 chunks) with an Ascent Pad: standing on it
  for 3 seconds carries a player to the hub's arrival point. Building up with blocks also works.
- **Village life.** Wizards trade (`WizardRole`): the elder (village square) trades Dread Essence for
  diamonds, echo shards, wither roses, experience and netherite; houses take the alchemist
  (ores and shards), woodwright (dreadwood saplings and planks) and scribe in turn. A wandering
  wizard trades emeralds and essence.
- **Dread Essence.** Dropped (30%) by the mod's monsters killed on the ground; also needed (with
  ground logs) in the forbidden wand and tome recipes. Blackwood, bloodwood and ghostwood have
  planks and saplings (saplings root in soul sand or soul soil and grow only in the Regnum).
- **Ground events (`GroundEvents`, in memory only).** Every 20-40 minutes a 90-second dread tide
  brings extra creatures to players on the ground (boss bar); every 8-16 minutes a wandering wizard
  camps near a player on the ground for 5 minutes.
- **Forest creatures.** Blackwood Lurker (Black Forest, blinds), Bloodthorn Reaver (Blood Forest,
  heals on hit), Ghostwood Phantom (Ghost Forest, slows); each cave ruin holds a Ruin Warden at its
  chest (70 health, armored, knockback-resistant, weakens).
- **Testing the events.** `/magicboom world tide` and `/magicboom world wanderer` (op) start one at the next check for players on the ground.
- **Stalker model and voices.** The forest stalkers and the Ruin Warden use `StalkerModel` (hunched, horned, spined, long arms; zombie skin layout) and their own sound events (`ModSounds`, mapped to pitched vanilla sounds in `sounds.json`; no new audio files).
- **Skins.** Villager-model skins come from `tools/npc_art.py` (robe folds, trim, face, hat); every
  entity texture gets grain and lit tops from `world_assets.polish`.


## 5. The Schools of Magic

Six schools. Each school has a tower, a master NPC, its own spells, and a chest of rewards.

| School | Theme | Color | Spells | Master |
|---|---|---|---|---|
| **Ignis** | Fire, lightning, destruction | red | `fire_burst`, `thunder`, `nova`, `chain`, `meteor` | Master of Embers |
| **Terra** | Earth, nature, beasts | green | `shatter`, `venom`, `quake`, `barrier`, `thorns`, `lance`, `crush`, `petrify`, `familiar` | Master of Roots |
| **Aer** | Wind, weather, movement | yellow | `force_push`, `levitate`, `feather`, `frost`, `telekinesis`, `dash`, `water_walk`, `whirlwind` | Master of Currents |
| **Lumen** | Light, healing, protection | white | `ward`, `mend`, `cleanse`, `light`, `reveal`, `reflect`, `night_eye`, `dispel`, `aegis`, `sanctuary`, `last_stand` | Master of Dawn |
| **Arcanum** | Mind, teleportation, pure magic | purple | `bolt`, `disarm`, `unlock`, `blink`, `beam`, `seeker`, `repair`, `ricochet`, `swarm`, `mark`, `confuse`, `polymorph`, `swap`, `mirror_ward`, `recall`, `portal`, `pocket`, `enchant`, `sentry` | Master of Threads |
| **Umbra** | Shadow, curses, forbidden magic | black | `bind`, `veil`, `silence`, `fear`, `sleep`, `blind`, `siphon`, `spectral_wolf`, `soul_drain`, `raise_dead`, `curse`, `dominate`, `plague`, `blood_pact`, `oblivion`, `soul_steal`, `nightmare`, `demon`, `withering`, `unmake` | Master of Ash |

- Discovering a school (entering its tower for the first time) grants **+2 max mana** (once per
  school).
- `light` belongs to Lumen but is taught by the Keeper, so the Lumen master does not teach it.
- Each master teaches the school's spells in exchange for quests and materials.
- The Umbra tower is hidden and only appears after the player has learned at least one spell from
  every other school.

### 5.1 Tower Layout

Every school tower uses the same six-level template (basement, ground, three floors, and a roof),
decorated in the school's color and theme.

| Floor | Room | Contents |
|---|---|---|
| Basement | Vault | `school_vault`, opened with the school key |
| Ground | Entrance hall | School banner, two braziers, master's greeting |
| 1 | Study hall | Lecterns, bookshelves, a display of the school's spells |
| 2 | Training room | `training_dummy` blocks, target blocks, a small practice ring |
| 3 | Master's chamber | Master NPC, `quest_board` |
| Roof | Ritual circle | School-colored beacon beam, observation deck |

- Towers are 11×11 blocks with a spiral staircase along the walls.
- Each tower sits on its own floating island, connected to the hub by a bridge (owner decision,
  2026-12-01: the hub's launch pads stay as well).
- **So far (M7b):** the Arcanum island is centered on (−110, 100, 0), radius 14, with its tower in
  the middle; a 3-wide bridge with low walls and soul lanterns runs from the end of the hub's purple
  (west) path at x −17 to the island's rim at x −95, and a purple path leads on to the tower door
  (east side). The stairs spiral up the walls, one run per level, from the basement to the roof. The
  basement holds the `school_vault` (M7c), and the training room has target blocks but no
  `training_dummy` (later). Plant islands keep 24 blocks clear of the island and the bridge. A Regnum whose hub
  is older gets the school when the server next starts.
- **Umbra (M8):** the Umbra island is centered on (−55, 100, −95), radius 14, with a diagonal bridge
  from (−9, 100, −15) at the hub's black path to the south-east rim (−48, 100, −83) and a south
  tower door. Its arena sits west at (−120, 100, −95), joined by a 32-block bridge along x
  (−101..−70), with an east arch and black glass seal. Placed once by hub version 9. The master only
  speaks to a player who has learned a spell of every other school.
- **Lumen (M8):** the Lumen island is centered on (−55, 100, 95), radius 14, with a diagonal bridge
  from (−9, 100, 15) at the hub's white path to the north-east rim (−48, 100, 83) and a south tower
  door reached by a white path round the island's east side. Its arena sits west at (−120, 100, 95),
  joined by a 32-block bridge along x (−101..−70), with an east arch and white glass seal. Placed
  once by hub version 8.
- **Aer (M8):** the Aer island is centered on (55, 100, 95), radius 14, with a diagonal bridge from
  (9, 100, 15) at the hub's yellow path to the north-west rim (48, 100, 83) and a south tower door
  reached by a yellow path round the island's west side. Its arena sits east at (120, 100, 95),
  joined by a 32-block bridge along x (70..101), with a west arch and yellow glass seal. Placed once
  by hub version 7.
- **Terra (M8):** the Terra island is centered on (110, 100, 0), radius 14, due east of the hub, with
  a bridge from (17, 100, 0) at the hub's green path to the west rim (95, 100, 0) and a south tower
  door. Its arena sits further east at (160, 100, 0), joined by a 17-block bridge along x (125..141),
  with a west arch and green glass seal. Placed once by hub version 6.
- **Ignis (M8):** the Ignis island is centered on (55, 100, −95), radius 14, with a diagonal
  bridge from (9, 100, −15) at the hub's red path to the south-west rim (48, 100, −83) and a south
  tower door. Its arena sits east at (120, 100, −95), joined by a 32-block bridge along x (70..101),
  with a west arch and red glass seal. Placed once by hub version 5.

**Own rooms (2026-12-06):** Arcanum keeps the study hall (floor 1) and training room (floor 2).
The others replace them: Ignis a forge and an ember pit, Terra a greenhouse and animal stalls, Aer a
wind gallery and a roost, Lumen a chapel and an infirmary, Umbra a crypt and cells. The shell, the
stairs, the vault and the roof are shared (`_flavor` in `tools/structures.py`).

**Tower height (2026-12-06):** the number of levels above ground differs per school
(`SchoolSite.levels()`): Arcanum 4, Lumen 4, Ignis 3, Terra 5, Umbra 5, Aer 6. The master's chamber
is always the top floor (`masterLevel()`). Terra's extra floor is a canopy loft, Aer's are an
observatory and a bell loft, Umbra's an ossuary; Ignis has no ember pit (floor 2 is the master's).

**Outlines (2026-12-06):** the 11x11 shell is shared, but each tower's silhouette is its own
(`_exterior` in `tools/structures.py`): Arcanum a stepped plinth with amethyst pinnacles and
floating crystals; Ignis a sloped blackstone fort with four lava-red corner turrets and roof
chimneys; Terra a great tree (roots, bark pillars, a leafy canopy); Aer a needle with balconies on
every level, a lightning mast and glass rings; Lumen a cathedral with pillars, pinnacles, a halo
and a gabled nave on its north side; Umbra a thorned keep among obsidian spikes, crags and a soul
soil crater. The way from the rim to the door stays free in each.

### 5.2 School Uniforms

Each school has a four-piece uniform: **hood, robe, leggings, boots**. Each piece gives a small
bonus; wearing the full set unlocks the school's set bonus.

| School | Color | Per-piece bonus | Full set bonus |
|---|---|---|---|
| Ignis | crimson | +2% Ignis spell power | Fire resistance |
| Terra | green | +2% Terra spell power | Poison immunity |
| Aer | yellow | +2% movement speed | Slow falling |
| Lumen | white | +2% healing | Regeneration out of combat |
| Arcanum | purple | −2% Arcanum mana cost | +1 max mana |
| Umbra | black | +2% forbidden spell power | −1 forbidden point at the daily check |

- **Recipe (shapeless):** the matching leather armor piece + 2 wool of the school color + 1 amethyst
  shard. Wool colors: Ignis red, Terra green, Aer yellow, Lumen white, Arcanum purple, Umbra black.
- **Armor:** the same armor points and durability as leather armor.
- Pieces are also quest rewards (section 5.3); crafting replaces lost pieces.

### 5.3 Quest Chains

Each school has three quests, given by its master.

| Quest | Requirement | Reward |
|---|---|---|
| Trial of Entry | Kill normal mobs of the school and bring school materials (numbers differ per school, see below) | First group of the school's spells, hood |
| Trial of Knowledge | Cast the school's basic spell 25 times, bring 8 school materials | Second group of the school's spells, robe |
| Trial of Mastery | Defeat the school boss | Remaining spells, leggings, boots, school key |

**Numbers per school (2026-12-06; a mastered school's master also gives a compass to the next one:
Arcanum, Terra, Aer, Lumen, Ignis, then Umbra once unlocked):**

| School | Entry: kills / materials | Knowledge: casts / materials |
|---|---|---|
| Arcanum | 10 / 4 | 25 / 8 |
| Terra | 8 / 6 | 20 / 10 |
| Aer | 14 / 3 | 40 / 6 |
| Lumen | 6 / 8 | 30 / 12 |
| Ignis | 20 / 4 | 15 / 8 |
| Umbra | 12 / 10 | 35 / 14 |

**How casts count in the Trial of Knowledge (2026-12-06):** Arcanum counts every cast. The other
schools count only casts made in their own way: Ignis beside fire, lava or magma (3 blocks),
Terra standing on bare earth (dirt-type block underfoot), Aer while airborne, Lumen while
wounded, Umbra while sneaking. The master says so in his dialogue.

**Deeds in the Trial of Mastery (2026-12-06):** besides the boss, every school but Arcanum asks a
deed in its spirit, counted only during that trial: Terra fell 12 logs, Ignis burn 6 creatures to
death, Aer kill 5 creatures while airborne, Lumen banish 8 undead, Umbra kill 6 creatures in the
dark (light 7 or less). Any creature counts, not only the school's own.

- The groups are listed in `docs/books.md`, section 4.
- The basic spell is the one named in the master's dialogue (`docs/dialogue.md`). Casts from any
  source count.
- Completing all three quests marks the school as mastered.
- Progress counts only during its own trial: kills of the school's creatures (by any means, the
  player's spells, projectiles, and turrets included) during the Trial of Entry, and casts of the
  basic spell (wand variants included) during the Trial of Knowledge. Materials are taken from the
  inventory when the trial is turned in; rewards that do not fit drop at the player's feet. Spells
  already known are skipped.
- The quest board in the master's chamber shows the player's progress.
- Each quest also grants +50 wizard XP.

### School materials

| School | Material ID | Dropped by |
|---|---|---|
| Ignis | `ember` | Ignis mobs |
| Terra | `living_root` | Terra mobs |
| Aer | `storm_feather` | Aer mobs |
| Lumen | `light_shard` | Lumen mobs |
| Arcanum | `rune_fragment` | Arcanum mobs |
| Umbra | `umbral_ash` | Umbra mobs |

## 6. Forbidden Magic

- The twelve forbidden spells are learned in a **hidden district** of the Umbra school.
- The district is not visible until the Umbra master reveals it, after the Umbra Trial of Mastery.
- Each forbidden spell requires a **dark pact** at the district's only altar, the `dark_altar`.
- **Altar layout:** a 3×3 platform of polished blackstone with the `dark_altar` block in the center.

Built in M8: the district is an island at (5, 100, -95) east of the Umbra school, placed with hub
version 10; the bridge from the school is laid when the first player masters Umbra. The altar picks
the spell through clickable chat lines (`/pact <spell>`).

### Dark Pact Ritual

1. Place **4 soul torches** on the four corner blocks of the platform.
2. Place **1 wither rose** into the `dark_altar` (right-click with it).
3. Right-click the altar while holding **8 amethyst shards** and **1 echo shard**.
4. The altar drains **2 hearts** from the player and inscribes the spell.
5. The spell is learned and the player gains **1 forbidden point** immediately.

- The altar accepts only one spell per ritual. The player picks the forbidden spell to inscribe from
  a list in the altar's screen.
- If the player has 2 hearts (4 HP) or less, the drain would be lethal: the ritual fails and nothing
  is consumed.
- The drained health is not permanent; it regenerates normally.

## 7. NPCs

| NPC | Location | Role |
|---|---|---|
| The Keeper | Black shrine | Starts the story, builds the portal |
| The Island Guardian | Regnum hub | Teaches `Pervenire` (glide) to cross between islands and survive falls |
| Six school masters | Regnum towers | Teach spells, give quests |
| Wandering Mage | Overworld, rare | Trades spell knowledge and potions |
| Rogue Mage | Regnum, hostile | Uses wands, drops a random wand |

### Wandering Mage trades

Paid in emeralds.

| Offer | Price |
|---|---|
| `potio_minor` | 4 emeralds |
| `potio_maior` | 10 emeralds |
| Shrine map | 16 emeralds |
| Teaches `feather` or `night_eye` (one per visit) | 20 emeralds |
| Teaches a random unlearned, non-forbidden spell from a school the player has discovered | 32 emeralds |

## 8. Structures and Loot

| Structure | Where | Contents |
|---|---|---|
| Black shrine | Overworld, very rare | Coal book, amethyst, `potio_minor`, lore book |
| Ruined shrine | Overworld, uncommon | Broken altar, 1–3 amethyst, occasional iron book |
| Mage hut | Overworld, rare | Wandering Mage, brewing stand, potions |
| School tower vault | Regnum | Tier book, 2 potions, 4–8 amethyst, 10% `potio_growth` |
| Forbidden district | Regnum, hidden | `dark_altar`, soul torches, wither roses |
| School arena (special mob area) | Regnum | Waves, elite, boss; +1 max mana on first clear |

## 9. Advancements

Built (2026-12-06, `progression/ModAdvancements`): each is an "impossible" advancement awarded once a
second from the player's saved state, so none needs its own trigger.

| Advancement | Requirement |
|---|---|
| Magic Boom (root) | Hold a spell book |
| Beyond the Veil | Be in the Regnum |
| A New Apprentice | Accept the Keeper's offer |
| First Words | Learn your first spell |
| Learned / Adept / Archivist | Learn 10 / 25 / 50 spells |
| Scholar | Discover a school |
| Cartographer | Discover all six schools |
| Master of (school) x6 | Master that school |
| Grandmaster | Master all six schools |
| Giant Slayer | Defeat a school boss |
| Archmage | Reach wizard level 20 |
| Forbidden Fruit / Marked | Gain forbidden points / reach 8 |

The arrival chest also holds a written guide to the Regnum, and each placed school has its own
ambient particles (embers, spores, clouds, light motes, souls, runes) within 90 blocks.

## 10. PvP and Friendly Fire

- Spells affect other players **only when PvP is enabled** on the server.
- Area spells **never damage the caster**.
- Area spells damage other players only when PvP is enabled.
- `dominate` and `polymorph` have **no effect on players**.
- `oblivion` is **disabled against players** by default.
- `soul_steal`, `withering`, and `soul_drain` effects on players are **halved**.
- Hitting a player with a forbidden spell adds **double** forbidden points.
- Optional consent-based duels are planned for later.

## 11. Mobs

Every school has its own creatures. Each area has **normal**, **elite**, and **boss** mobs.

Base stats (elite and boss lowered by the owner after the M7c arena playtest, 2026-12-01):

| Type | Health | Damage | Abilities |
|---|---|---|---|
| Normal | 20 HP | 4 | One basic attack |
| Elite | 30 HP | 6 | One special ability |
| Boss | 200 HP | 7 | Three phases |

### School mobs

| School | Normal mobs | Elite | Boss |
|---|---|---|---|
| Ignis | Ember Imp, Cinder Hound | Flame Warden | **Pyraxis, the Ashen King** |
| Terra | Root Crawler, Thorn Beast | Stone Sentinel | **Terramach, the Buried Titan** |
| Aer | Gale Wisp, Storm Falcon | Tempest Herald | **Zephyros, the Screaming Gale** |
| Lumen | Radiant Moth, Dawn Sentinel | Light Warden | **Solara, the First Light** |
| Arcanum | Rune Construct, Mirror Wisp | Thread Weaver | **Aetheron, the Unwritten** |
| Umbra | Shade, Grave Wisp | Hollow Knight | **Tenebris, the Hollow Crown** |

### Boss abilities

Listed in phase order; timing is in `docs/combat.md`.

| Boss | Phase abilities |
|---|---|
| Pyraxis | Fire nova, flame trail, meteor rain |
| Terramach | Ground slam, rock armor, root prison |
| Zephyros | Tornado pull, lightning dash, wind wall |
| Solara | Light spears, healing pulse, blinding flash |
| Aetheron | Arcane barrage, teleport swap, spell mirror |
| Tenebris | Shadow step, fear aura, life drain |

### Special mob areas

- The special mob areas are the six school arenas in the Regnum, one per school.
- Each arena runs three waves of normal mobs, then one elite, then the school boss.
- Clearing an arena for the first time grants **+1 max mana**.
- **So far (M7c):** the Arcanum arena stands on its own island centered on (−160, 100, 0), radius 18,
  joined to the school island's west rim by a 17-block bridge (owner decision, 2026-12-01). A fight
  starts at the `arena_altar` just inside the east arch, which is sealed with purple glass while it
  runs. Waves of 3, 4, and 5 creatures (60% Rune Constructs), the Thread Weaver, then Aetheron, with
  3 s between stages; a fight with no living player inside for 10 s fails and its creatures vanish.
  The players inside when Aetheron dies get the credit (boss kill, cleared arena, artifact on their
  first kill). Details: `docs/superpowers/specs/2026-12-01-m7c-arcanum-arena-design.md`.
- **Umbra (M8):** the Umbra arena stands on its own island at (−120, 100, −95), radius 18, with an
  east arch (`arena_altar` inside, black stained glass seal), soul-soil floor, Shades (50%) and
  Grave Wisps (50%) in waves 3/4/5, the Hollow Knight, then Tenebris. Phase 2 opens four shadow
  pools (`arena_shadow`). Details: `docs/superpowers/specs/2026-12-06-m8-umbra-design.md`.
- **Lumen (M8):** the Lumen arena stands on its own island at (−120, 100, 95), radius 18, with an
  east arch (`arena_altar` inside, white stained glass seal), calcite floor, Radiant Moths (50%) and
  Dawn Sentinels (50%) in waves 3/4/5, the Light Warden, then Solara. Phase 2 lights four flash
  lamps (`arena_flash`). Details: `docs/superpowers/specs/2026-12-06-m8-lumen-design.md`.
- **Aer (M8):** the Aer arena stands on its own island at (120, 100, 95), radius 18, with a west arch
  (`arena_altar` inside, yellow stained glass seal), quartz floor, Gale Wisps (50%) and Storm
  Falcons (50%) in waves 3/4/5, the Tempest Herald, then Zephyros. Phase 2 opens four gust vents
  (`arena_gust`). Details: `docs/superpowers/specs/2026-12-06-m8-aer-design.md`.
- **Terra (M8):** the Terra arena stands on its own island at (160, 100, 0), radius 18, with a west
  arch (`arena_altar` inside, green stained glass seal), moss floor, Root Crawlers (60%) and Thorn
  Beasts (40%) in waves 3/4/5, the Stone Sentinel, then Terramach. Phase 2 opens four quicksand
  patches (`arena_quicksand`). Details: `docs/superpowers/specs/2026-12-06-m8-terra-design.md`.
- **Ignis (M8):** the Ignis arena stands on its own island at (120, 100, −95), radius 18, with a
  west arch (`arena_altar` inside, red stained glass seal), basalt floor, Cinder Hounds (60%) and
  Ember Imps (40%) in waves 3/4/5, the Flame Warden, then Pyraxis. Phase 2 opens four lava vents
  (`arena_vent`) that erupt every 8 s for 3 fire damage and 2 s fire within 2 blocks. Details:
  `docs/superpowers/specs/2026-12-02-m8-ignis-design.md`.
- Arenas can be replayed, but only the first clear grants the bonus.

### Overworld mobs

| Mob | Behavior | Drop |
|---|---|---|
| Wandering Mage | Neutral trader | Sells potions, spell knowledge, and shrine maps |

The Rogue Mage lives only in the Regnum (section 7).

### Drops

| Type | Drop |
|---|---|
| Normal | 0–1 school material (50%) |
| Elite | 1–2 school materials, 25% `potio_minor` |
| Boss | 4 school materials; the school artifact on the player's first kill |
| Rogue Mage | One random wand (full durability), 0–2 amethyst shards |

### Spawning

- Normal mobs spawn on their school's island and the paths leading to it, at any light level
  (the Regnum has no day cycle). So far (M7b) a spawner keeps up to 6 of them within 32 blocks of
  each player on the Arcanum island or bridge, placing each 16–28 blocks away (60% Rune Constructs,
  40% Mirror Wisps), never in the tower and never in peaceful.
- Arcanum normal creatures are tuned to the books (owner, 2026-12-01: a netherite book's bolt kills
  a flier in one shot and a walker in two): the Rune Construct has 18 HP and no armor, the Mirror
  Wisp 10 HP. Coal takes 5 and 3 bolts, iron 4 and 2, gold and diamond 3 and 2.
- The Rune Construct is a slow, heavy melee golem; the Mirror Wisp a small flying spirit that
  shoots 4-damage arcane bolts from up to 16 blocks, which hurt players whatever the PvP setting
  (owner decision, 2026-12-01).
- Elites appear in arenas and, rarely (5% of spawns), on school islands. So far (M7c) the
  Arcanum spawner makes a Thread Weaver one time in twenty while none is alive on the site.
- The Thread Weaver (30 HP, 6 damage) walks up and strikes; every 8 s it ties its target in place
  for 2 s and pulls them 3 blocks closer (Thread bind), within 12 blocks. Spells cannot swap,
  polymorph, or confuse it (tag `magicboom:elites`).
- Bosses appear only in arenas.
- **Umbra spawning (M8):** the same spawner runs on the Umbra island and bridge with Shades (18 HP,
  4 melee damage and 2 mana drained a hit, 60%), Grave Wisps (10 HP, 3-damage shadow bolt from 14
  blocks, flying, 40%), and Hollow Knights (30 HP, 6 damage, Hollow cry every 8 s for 4 damage and 3
  mana within 5 blocks, 5% while none is alive). All three drop 0–1 `umbral_ash` (50% for normals,
  1–2 always for the Knight).
- **Lumen spawning (M8):** the same spawner runs on the Lumen island and bridge with Radiant Moths
  (10 HP, 3-damage light beam from 14 blocks, flying, 60%), Dawn Sentinels (18 HP, 4 melee damage +
  2 s blindness, 40%), and Light Wardens (30 HP, 6 damage, Radiant pulse every 8 s for 4 damage and
  3 s blindness within 5 blocks, 5% while none is alive). All three drop 0–1 `light_shard` (50% for
  normals, 1–2 always for the Warden).
- **Aer spawning (M8):** the same spawner runs on the Aer island and bridge with Gale Wisps (10 HP,
  3-damage gust from 14 blocks, 60%), Storm Falcons (10 HP, 4 melee damage, fast, 40%), both flying
  at spawn height 3, and Tempest Heralds (30 HP, 6 damage, Gust ring every 8 s for 4 damage and a
  throw within 5 blocks, 5% while none is alive). All three drop 0–1 `storm_feather` (50% for
  normals, 1–2 always for the Herald).
- **Terra spawning (M8):** the same spawner runs on the Terra island and bridge with Root Crawlers
  (18 HP, 4 melee damage + 2 s slowness, 60%), Thorn Beasts (18 HP, 3-damage thorn with 2 s poison
  from 14 blocks, 40%), and Stone Sentinels (30 HP, 6 damage, Stone slam every 8 s for 4 damage +
  3 s slowness within 4 blocks, 5% while none is alive). All three drop 0–1 `living_root` (50% for
  normals, 1–2 always for the Sentinel).
- **Ignis spawning (M8):** the same spawner runs on the Ignis island and bridge with Cinder Hounds
  (18 HP, 4 melee damage, 60%), Ember Imps (10 HP, 4-damage fire bolt with 2 s fire, 40%), and
  Flame Wardens (30 HP, 6 damage, Flame wave every 8 s for 4 damage + 3 s fire within 4 blocks, 5%
  while none is alive). All three drop 0–1 `ember` (50% for normals, 1–2 always for the Warden).
- Rogue mages spawn anywhere in the Regnum outside towers and the hub.
- Nothing hostile spawns on the hub island.

## 12. Regnum Ambience

- **Time:** permanent dusk; there is no day or night cycle.
- **Weather:** none. No rain or snow.
- **Sky:** dark violet with drifting crystal lights.
- **Ambient sounds (vanilla):** `block.amethyst_block.chime`, `ambient.cave`, `entity.breeze.idle`,
  and `block.beacon.ambient` near towers.
- **Umbra district:** ash particles, `ambient.soul_sand_valley`, and dim lighting.
- **Music:** vanilla End music for now; custom music later.

## 13. Multiplayer and Shared Content

- **Shrines** are world content; the Keeper's dialogue stage is tracked **per player**.
- **The shrine bonus** (+1 max mana) is granted to each player who accepts the offer.
- **Portals:** any player who has joined the Keeper (at any shrine) can use any open portal.
  Players who have not joined see the portal but cannot pass through.
- **Arenas** are shared. Every player inside the arena when the boss dies gets credit for the clear,
  the first-clear bonus, and the quest progress.
- **Arena restart:** an arena resets 10 minutes after its last clear, or when it is empty.
- **Block damage:** spells that break blocks (`unmake`, `meteor`) follow `docs/balance.md`,
  section 6.

## 14. Open Questions

1. Custom sound and texture assets for structures, NPCs, mobs, and the dimension.

Resolved: disabled spells (`docs/tech.md`), drops and loot (section 11), arena layouts and phase
timing (`docs/combat.md`), quest numbers and materials (section 5.3), uniform recipes (section 5.2).
