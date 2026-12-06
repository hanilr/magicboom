# Magic Boom — Roadmap

Scope, milestones, and the placeholder asset plan.

---

## 1. Version Scope

### v0.1 — Foundation

- Gradle multi-loader setup (`common`, `fabric`, `neoforge`).
- Mana system with HUD.
- Verbal casting: keybind, text input, server validation.
- Five spells: `bolt`, `light`, `mend`, `ward`, `blink`.
- JSON spell loading.
- `/magicboom` admin commands; until the learning system exists, spells are taught with
  `/magicboom learn` (in the full game the Keeper teaches `light`).
- No books, wands, or dimension.

### v0.2 — Books and Wands

- Five spell books with `LOWEST`/`MAX` entries and the book GUI.
- Wand crafting table, repair table, and all 112 wands.
- Wand radial menu and durability.
- Learning system and wizard levels.

### v0.3 — Story and Dimension

- Black shrine, Keeper dialogue, portal.
- Regnum dimension and the hub.
- One complete school (Arcanum) with tower, quests, mobs, and boss.

### v0.4 — All Schools

- The remaining five schools.
- Forbidden district, dark pact ritual, and the daily forbidden fight (done in M8).
- The remaining school arenas (special mob areas).
- Uniforms, artifacts, and advancements.

### v1.0 — Release

- Full 72-spell roster.
- Balance pass and config polish.
- Custom assets replacing placeholders.
- Documentation for modpack authors.

## 2. Milestones

| # | Milestone | Deliverable |
|---|---|---|
| M0 | Repository setup | Gradle builds, mod loads in both loaders |
| M1 | Core data | Spell registry, JSON loading, mana, config |
| M2 | Verbal casting | Keybind, input screen, networking, feedback (done) |
| M3 | Books | Five tiers, GUI, cast levels (done) |
| M4 | Wands | Crafting, repair, 112 variants, radial menu (done) |
| M5 | Progression | Learning, wizard level, forbidden points (done) |
| M6 | World | M6a: shrine, Keeper, portal, dimension, hub (done); M6b: floating islands, wand plants, Island Guardian (done) |
| M7 | First school | M7a: the fifteen Arcanum spells (done); M7b: island, tower, master, quests, mobs, uniform (done); M7c: arena, elite, boss, artifact, key, vault (done) |
| M8 | Remaining schools | Ignis (done), Terra (done), Aer (done), Lumen (done), Umbra (done) |
| M9 | Polish | Assets, sounds, balance, docs |

## 3. Placeholder Assets

Real art comes later from the project owner. Until then, every asset is a simple placeholder.

### Rules

- All textures are **16×16 PNG**.
- Flat fill color, 1px darker border, one simple glyph or stripe.
- No anti-aliasing; hard pixels only.
- Names follow the registry IDs exactly.

### Palettes

| Use | Color |
|---|---|
| Ignis | `#C0392B` |
| Terra | `#2E7D32` |
| Aer | `#F2C300` |
| Lumen | `#F5F5F5` |
| Arcanum | `#7B3FA0` |
| Umbra | `#1C1C1C` |
| Neutral | `#8A8A8A` |

### Placeholder shapes

| Asset | Placeholder |
|---|---|
| Spell book | Colored cover, lighter page edge |
| Wand | Diagonal stick, colored tip for the color attribute |
| Potion | Bottle outline, colored liquid |
| Uniform | Simple robe, hood, leggings, boot silhouettes in the school color |
| Blocks | 16×16 tile with a border and a center rune |
| Mobs | Vanilla model (zombie, villager, vex) with a flat colored texture |
| Bosses | Vanilla model scaled up, with a distinct colored texture |

### File locations

```
assets/magicboom/textures/item/<id>.png
assets/magicboom/textures/block/<id>.png
assets/magicboom/textures/entity/<id>.png
assets/magicboom/models/item/<id>.json
assets/magicboom/models/block/<id>.json
assets/magicboom/lang/en_us.json
data/magicboom/structure/<id>.nbt
```

### Sound placeholders

Vanilla sounds from the palette in `docs/systems.md`. No custom `.ogg` files until later.

## 4. Definition of Done

A milestone is done when:

- It builds on both loaders.
- GameTests pass for its features.
- It works in singleplayer and on a dedicated server.
- No hardcoded player-facing text.
- Comments are preserved and the change is committed.
