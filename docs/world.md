# Magic Boom — World and Story

The story, the schools of magic, the portal, the dimension, and the world content.

---

## 1. Story Flow

1. The player finds a **black shrine** in the overworld. It is very rare.
2. A single **NPC (the Keeper)** stands at the altar. He explains magic, the schools, and the
   portal.
3. He asks the player to **join him**.
   - **Refuse:** the shrine collapses, the Keeper disappears, and the player must find another
     shrine elsewhere in the world.
   - **Accept:** the player **teaches him the first spell**.
4. The Keeper asks the player to bring the **portal materials**: 14 polished blackstone, 4 crying
   obsidian, and 1 amethyst shard.
5. When the player hands the materials over, the Keeper **builds the portal** himself.
6. The player **activates the portal** by casting the first spell (`Lux`) into the frame.
7. Through the portal lies the **Regnum Arcanum**, the dimension where the schools of magic exist.
8. In the Regnum the player learns spells from school masters, clears mob areas, and explores
   structures.

The first spell is always `Lux`. It is the only spell the player knows before joining.

## 2. The Black Shrine

- **Generation:** overworld only, **very rare** (roughly one per 2000×2000 blocks), on flat ground
  away from villages.
- **Palette:** polished blackstone, blackstone bricks, deepslate tiles, crying obsidian accents.
- **Size:** 9×9 footprint, 6 blocks tall.
- **Layout:**
  - a 9×9 blackstone brick base,
  - four corner pillars with crying obsidian caps,
  - an open roof with a central opening,
  - a **central altar** of polished blackstone with a lectern on top,
  - the Keeper stands two blocks in front of the altar.
- **Loot:** a chest behind the altar containing a coal spell book, 2–4 amethyst shards, one
  `potio_minor`, and a lore book describing the schools.
- **Activation:** interacting with the lectern starts the dialogue.

## 3. The Portal

- **Frame:** 5 wide × 6 tall outer frame, 3×4 interior, built from **polished blackstone** with
  **crying obsidian** at the four corners.
- **Materials:** the Keeper asks the player for **14 polished blackstone**, **4 crying obsidian**,
  and **1 amethyst shard**. The player hands them over through the dialogue.
- **Builder:** the Keeper builds the portal after receiving the materials.
- **Activation:** the player casts `Lux` into the empty frame. The interior fills with a dark
  violet portal surface.
- **Persistence:** once opened, the portal stays open permanently.
- **One per shrine:** each shrine has exactly one portal.
- **Return:** the same portal returns the player to the shrine.

## 4. The Regnum Arcanum

- **Dimension ID:** `magicboom:regnum`.
- **Sky:** dark violet, no sun; light comes from floating crystal clusters.
- **Terrain:** floating islands connected by bridges, with a central hub island.
- **Hub:** a circular plaza with six paths leading to the six schools.
- **Hazards:** void between islands; falling means death unless the player uses `Penna` or
  `Nictare`.
- **Mobs:** school-aligned creatures, plus hostile rogue mages that use wands.

## 5. The Schools of Magic

Six schools. Each school has a tower, a master NPC, its own spells, and a chest of rewards.

| School | Theme | Color | Spells | Master |
|---|---|---|---|---|
| **Ignis** | Fire, lightning, destruction | red | `fire_burst`, `thunder`, `nova`, `chain`, `meteor` | Master of Embers |
| **Terra** | Earth, nature, beasts | green | `shatter`, `venom`, `quake`, `barrier`, `thorns`, `lance`, `crush`, `petrify`, `familiar` | Master of Roots |
| **Ventus** | Wind, weather, movement | yellow | `force_push`, `levitate`, `feather`, `frost`, `telekinesis`, `dash`, `water_walk`, `whirlwind` | Master of Currents |
| **Lumen** | Light, healing, protection | white | `ward`, `mend`, `cleanse`, `light`, `reveal`, `reflect`, `night_eye`, `dispel`, `aegis`, `sanctuary`, `last_stand` | Master of Dawn |
| **Arcanum** | Mind, teleportation, pure magic | purple | `bolt`, `disarm`, `unlock`, `blink`, `beam`, `seeker`, `repair`, `ricochet`, `swarm`, `mark`, `confuse`, `polymorph`, `swap`, `mirror_ward`, `recall`, `portal`, `pocket`, `enchant`, `sentry` | Master of Threads |
| **Umbra** | Shadow, curses, forbidden magic | black | `bind`, `veil`, `silence`, `fear`, `sleep`, `blind`, `siphon`, `spectral_wolf`, `soul_drain`, `raise_dead`, `curse`, `dominate`, `plague`, `blood_pact`, `oblivion`, `soul_steal`, `nightmare`, `demon`, `withering`, `unmake` | Master of Ash |

- Discovering a school grants **+2 max mana** (once per school).
- Each master teaches the school's spells in exchange for quests and materials.
- The Umbra tower is hidden and only appears after the player has learned at least one spell from
  every other school.

### 5.1 Tower Layout

Every school tower uses the same five-floor template, decorated in the school's color and theme.

| Floor | Room | Contents |
|---|---|---|
| Ground | Entrance hall | School banner, two braziers, master's greeting |
| 1 | Study hall | Lecterns, bookshelves, a display of the school's spells |
| 2 | Training room | Training dummies, target blocks, a small arena |
| 3 | Master's chamber | Master NPC, quest board, school chest |
| Roof | Ritual circle | School-colored beacon beam, observation deck |
| Basement | Vault | Locked chest with the school's tier book and rewards |

- Towers are 7×7 blocks with a spiral staircase in the center.
- Each tower sits on its own floating island, connected to the hub by a bridge.

### 5.2 School Uniforms

Each school has a four-piece uniform: **hood, robe, leggings, boots**. Each piece gives a small
bonus; wearing the full set unlocks the school's set bonus.

| School | Color | Per-piece bonus | Full set bonus |
|---|---|---|---|
| Ignis | crimson | +2% Ignis spell power | Fire resistance |
| Terra | green | +2% Terra spell power | Poison immunity |
| Ventus | yellow | +2% movement speed | Slow falling |
| Lumen | white | +2% healing | Regeneration out of combat |
| Arcanum | purple | −2% Arcanum mana cost | +1 max mana |
| Umbra | black | +2% forbidden spell power | −1 forbidden point at the daily check |

- Crafted from dyed wool, leather, and amethyst shards.
- Uniforms are cosmetic in shape but carry the bonuses above.

### 5.3 Quest Chains

Each school has three quests, given by its master.

| Quest | Requirement | Reward |
|---|---|---|
| Trial of Entry | Kill 10 normal mobs of the school, bring 4 school materials | First third of the school's spells, hood |
| Trial of Knowledge | Cast the school's basic spell 25 times, bring 1 school item | Second third of the school's spells, robe |
| Trial of Mastery | Defeat the school boss | Remaining spells, leggings, boots, school chest key |

- Spells are taught in the order shown in the school table.
- Completing all three quests marks the school as mastered.

## 6. Forbidden Magic

- The twelve forbidden spells are learned in a **hidden district** of the Umbra school.
- The district is not visible until the Umbra master reveals it.
- Each forbidden spell requires a **dark pact** at the district's only altar.

### Dark Pact Ritual

1. Place **4 soul torches** on the four corners of the altar.
2. Place **1 wither rose** in the center.
3. Right-click the altar while holding **8 amethyst shards** and **1 echo shard**.
4. The altar drains **2 hearts** from the player and inscribes the spell.
5. The spell is learned and the player gains **1 forbidden point** immediately.

- The altar accepts only one spell per ritual.
- If the player has less than 2 hearts, the ritual fails and nothing is consumed.
- The drained health is not permanent; it regenerates normally.

## 7. NPCs

| NPC | Location | Role |
|---|---|---|
| The Keeper | Black shrine | Starts the story, builds the portal |
| Six school masters | Regnum towers | Teach spells, give quests |
| Wandering Mage | Overworld, rare | Trades spell knowledge and potions |
| Rogue Mage | Regnum, hostile | Uses wands, drops a random wand |

## 8. Structures and Loot

| Structure | Where | Contents |
|---|---|---|
| Black shrine | Overworld, very rare | Coal book, amethyst, `potio_minor`, lore book |
| Ruined shrine | Overworld, uncommon | Broken altar, 1–3 amethyst, occasional iron book |
| Mage hut | Overworld, rare | Wandering Mage, brewing stand, potions |
| School tower | Regnum | Master, tier book, 2 potions, 4–8 amethyst |
| Forbidden district | Regnum, hidden | Forbidden altar, dark materials |
| Special mob area | Regnum | Elite mobs, +1 max mana on first clear |

## 9. Advancements

| Advancement | Requirement |
|---|---|
| Root | Obtain a spell book |
| The Black Shrine | Find a black shrine |
| A New Apprentice | Accept the Keeper's offer |
| First Words | Cast your first spell |
| Beyond the Veil | Enter the Regnum |
| Scholar | Discover a school |
| Learned | Learn 10 spells |
| Adept | Learn 25 spells |
| Archivist | Learn 50 spells |
| Forbidden Fruit | Cast a forbidden spell |
| Marked | Reach 8 forbidden points |
| Survivor | Win a forbidden fight |
| Archmage | Reach wizard level 20 |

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

Base stats:

| Type | Health | Damage | Abilities |
|---|---|---|---|
| Normal | 20 HP | 4 | One basic attack |
| Elite | 40 HP | 7 | One special ability |
| Boss | 120 HP | 10 | Three phases |

### School mobs

| School | Normal mobs | Elite | Boss |
|---|---|---|---|
| Ignis | Ember Imp, Cinder Hound | Flame Warden | **Pyraxis, the Ashen King** |
| Terra | Root Crawler, Thorn Beast | Stone Sentinel | **Terramach, the Buried Titan** |
| Ventus | Gale Wisp, Storm Falcon | Tempest Herald | **Zephyros, the Screaming Gale** |
| Lumen | Radiant Moth, Dawn Sentinel | Light Warden | **Solara, the First Light** |
| Arcanum | Rune Construct, Mirror Wisp | Thread Weaver | **Aetheron, the Unwritten** |
| Umbra | Shade, Grave Wisp | Hollow Knight | **Nox, the Hollow Crown** |

### Boss abilities

| Boss | Phase abilities |
|---|---|
| Pyraxis | Fire nova, flame trail, meteor rain |
| Terramach | Ground slam, rock armor, root prison |
| Zephyros | Tornado pull, lightning dash, wind wall |
| Solara | Blinding flash, healing pulse, light spears |
| Aetheron | Spell mirror, teleport swap, arcane barrage |
| Nox | Shadow step, fear aura, life drain |

### Special mob areas

- Six arenas in the Regnum, one per school.
- Each arena runs three waves of normal mobs, then one elite, then the school boss.
- Clearing an arena for the first time grants **+1 max mana**.
- Arenas can be replayed, but only the first clear grants the bonus.

### Overworld mobs

| Mob | Behavior | Drop |
|---|---|---|
| Rogue Mage | Hostile, casts random spells | Random wand |
| Wandering Mage | Neutral trader | Sells potions and spell knowledge |

## 12. Regnum Ambience

- **Time:** permanent dusk; there is no day or night cycle.
- **Weather:** none. No rain or snow.
- **Sky:** dark violet with drifting crystal lights.
- **Ambient sounds (vanilla):** `block.amethyst_block.chime`, `ambient.cave`, `entity.breeze.idle`,
  and `block.beacon.ambient` near towers.
- **Umbra district:** ash particles, `ambient.soul_sand_valley`, and dim lighting.
- **Music:** vanilla End music for now; custom music later.

## 13. Open Questions

1. Custom sound and texture assets for structures, NPCs, mobs, and the dimension.
2. Which spells can be disabled through config for balance safety.
3. Mob drop tables and loot values.
4. Boss arena layouts and phase timing.
5. Quest reward numbers and material requirements.
6. Uniform crafting recipes.
