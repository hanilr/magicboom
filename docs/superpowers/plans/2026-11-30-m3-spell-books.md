# M3 Spell Books Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Five tiered spell books (`coal` → `netherite`) that cast the spells written in them at the
book's power, with a selection screen, crafting recipes, and the vanilla cooldown overlay, on both
loaders.

**Architecture:** Book contents are datapack JSON (`data/<ns>/spell_books/`), loaded like spells.
The five book items only know their book id; the selected spell is an item data component set by
the server. Book casts go through `SpellCaster` with `SpellSource.BOOK`, no learned check, and the
entry's power. The client gets book contents and learned spells through sync payloads, because the
selection screen runs client side.

**Tech Stack:** as M2 (Minecraft 1.21.1, Java 21, Architectury 13, JUnit 5, GameTest).

**Spec:** `docs/design.md` §3 and §5, `docs/books.md` §1–3, `docs/tech.md` §1.2, §3.2, §4, §5,
§7, `docs/registry.md` §1 (spell books), `docs/systems.md` §3 (cooldown display),
`docs/roadmap.md` §3 (placeholder book textures).

## Global Constraints

Everything in the M2 plan's Global Constraints still holds (comments kept, English, lang files only,
no balance numbers in Java, logic in `common/`, server authoritative, commit trailer). Plus:

- Power ranges: coal 0.5–0.8, iron 0.8–1.0, gold 1.0–1.3, diamond 1.3–1.6, netherite 1.6–2.0;
  `LOWEST` = range minimum, `MAX` = range maximum (`docs/books.md` §1).
- A book casts every spell in it whether or not the player learned it.
- Forbidden spells never appear in a book; books have no durability; stack size 1.
- Entries whose spell is not loaded are hidden and cannot be selected or cast (owner decision B).

## Decisions (owner approved approach B; the rest are implementer calls)

1. Book contents and power ranges live only in book JSON; the server config keeps the offhand
   bonus (M4). `docs/tech.md` §5 is corrected.
2. The selected spell is the item component `magicboom:selected_spell`. With none (or a hidden
   one) the first visible entry is used.
3. `SelectBookSpellPayload(hand, spellId)` replaces the doc's `(slot, spellIndex)`: the screen is
   opened from a hand, and an id survives a datapack reload that reorders entries.
4. Book casts share the spell's cooldown with verbal casting. The vanilla item cooldown on the book
   always shows the selected spell's remaining cooldown (cleared when a ready spell is selected),
   and sneak + right-click opens the screen from the raw click, so a cooling spell never locks the
   book (changed after the final review).
5. Sync: `BookDataSyncPayload` (visible entries with display name, mana cost, cooldown, cast level,
   multiplier) on join and after every datapack reload (detected by a reload counter checked each
   server tick, so no loader-specific reload event is needed); `LearnedSpellsSyncPayload` on join and
   whenever learned spells change.
6. A forbidden spell in a book rejects the whole book at load time; a spell that only lacks the
   book casting path is hidden with a warning (changed after the final review).
7. New `CastResult.UNAVAILABLE` for a selected spell that is no longer loaded.

## Review Focus

1. A datapack reload that removes the selected spell — the book falls back to its first visible
   entry, no crash. Test in Task 4.
2. Selecting a spell that is not in the held book (modified client) — refused, component
   unchanged. Test in Task 3.
3. Swapping the book out of the hand between opening the screen and clicking — the payload is
   checked against the item in that hand now. Test in Task 3.
4. An unlearned spell cast from a book still counts its cooldown for verbal casting. Test in Task 4.
5. Sneak + right-click on the server does nothing (no accidental cast). Test in Task 4.

---

### Task 1: Book data model and loading

**Files:** create `book/CastLevel.java`, `book/BookEntry.java`, `book/SpellBook.java`,
`book/SpellBookLoader.java`, `book/SpellBookRegistry.java`, five
`data/magicboom/spell_books/<tier>.json`; modify `MagicBoom.java`; test `book/SpellBookTest.java`.

**Interfaces (produces):**
- `enum CastLevel { LOWEST, MAX }` (serialized `"LOWEST"`/`"MAX"` exactly as in tech.md §1.2).
- `record BookEntry(ResourceLocation spell, CastLevel castLevel)`.
- `record SpellBook(ResourceLocation id, int tier, double minPower, double maxPower, List<BookEntry> entries)`;
  JSON `power_range: [min, max]`; `double power(CastLevel)`; `List<BookEntry> visibleEntries(SpellRegistry)`
  (spell loaded and `castableFrom(BOOK)`); `Optional<BookEntry> entry(ResourceLocation spell)`.
  Validation: tier 1–5, `0 < min <= max`, no duplicate spells, at least one entry.
- `SpellBookRegistry.INSTANCE`: `get(id)`, `all()`, `replaceAll`, `int version()` (bumped on each replace).
- Loader rejects entries naming a loaded spell that is forbidden or not castable from books.

- [ ] Write failing tests: codec round trip of the iron example from tech.md §1.2; `power(LOWEST)`
  = 0.8 and `power(MAX)` = 1.0 for iron; min > max rejected; duplicate entry rejected; tier 6
  rejected; `visibleEntries` hides `force_push` when only the five v0.1 spells are loaded; every
  bundled book file parses and matches the books.md table (coal: bolt MAX, light LOWEST,
  force_push MAX; netherite has 15 entries).
- [ ] Run, see compile failure. Implement. Run `./gradlew :common:test`, PASS. Commit
  `Add the spell book data model`.

### Task 2: Book cast checks

**Files:** modify `spell/cast/CastResult.java` (+`UNAVAILABLE`), `spell/cast/CastCheck.java`; test
`CastCheckTest`.

**Interfaces:** `CastCheck.Outcome CastCheck.book(Optional<Spell> spell, PlayerData data, ManaPool mana, ServerConfig config, long now)`:
empty → `UNAVAILABLE`; disabled → `DISABLED`; not `castableFrom(BOOK)` → `UNAVAILABLE`; cooldown →
`ON_COOLDOWN`; mana → `NO_MANA`; else `SUCCESS`. No learned check.

- [ ] Failing tests: unlearned spell succeeds; disabled; cooldown seconds; no mana; missing spell →
  UNAVAILABLE; verbal-only spell → UNAVAILABLE. Implement; tests PASS; commit
  `Add the book cast checks`.

### Task 3: Book items, selected spell, and selection payload

**Files:** create `item/ModItems.java`, `item/SpellBookItem.java`, `item/ModDataComponents.java`,
`network/SelectBookSpellPayload.java`; modify `MagicBoomNetwork.java`, `MagicBoom.java`, GameTests.

**Interfaces:**
- `ModDataComponents.SELECTED_SPELL : RegistrySupplier<DataComponentType<ResourceLocation>>`
  (persistent + network synced).
- `ModItems.<TIER>_SPELL_BOOK`, ids from registry.md; `SpellBookItem(Properties, ResourceLocation bookId)`;
  `stacksTo(1)`.
- `static Optional<BookEntry> SpellBookItem.selectedEntry(ItemStack, SpellBook, SpellRegistry)`:
  the component's entry if visible, else first visible entry.
- `static boolean SpellBookItem.select(ServerPlayer, InteractionHand, ResourceLocation spell)`:
  refuses when the hand does not hold a spell book or the spell is not a visible entry.
- `SelectBookSpellPayload(InteractionHand hand, ResourceLocation spell)` C2S → `select`.

- [ ] Failing GameTests: `selectSetsTheComponent`, `selectRefusesSpellNotInBook` (coal book, `mend`),
  `selectChecksTheCurrentHand` (book swapped for a stick → refused), `defaultSelectionIsFirstVisibleEntry`.
  Implement; both loaders' GameTests PASS; commit `Add the spell book items and spell selection`.

### Task 4: Casting from a book

**Files:** modify `spell/SpellCaster.java` (`CastResult castBook(ServerPlayer, InteractionHand)`),
`item/SpellBookItem.java` (`use`), lang, GameTests.

**Interfaces:** `use` on the server: sneaking → pass (client opens the screen); otherwise
`castBook`. `castBook` resolves the book, the selected entry, runs `CastCheck.book`, applies the
effect with `book.power(entry.castLevel())`, pays mana + spell cooldown, adds the vanilla item
cooldown `cooldownTicks` to the book item, sends feedback with the incantation (or the spell id
path when it has none).

- [ ] Failing GameTests: `coalBoltDealsEightTenths` (villager loses 3.2), `ironMendHealsUnlearned`
  (+4 HP, spell not learned), `bookCooldownBlocksVerbal` (book `mend` then verbal `Emenda` →
  ON_COOLDOWN), `bookSetsItemCooldown`, `sneakUseDoesNotCast` (mana unchanged),
  `removedSelectionFallsBack` (component names a missing spell → first visible entry is cast).
  Implement; GameTests PASS both loaders; commit `Cast spells from spell books`.

### Task 5: Book data and learned spells sync

**Files:** create `network/BookDataSyncPayload.java`, `network/LearnedSpellsSyncPayload.java`,
`book/BookSync.java`, `client/ClientBookData.java`; modify `MagicBoomNetwork`, `ClientNetwork`,
`ManaService` or a join hook, `MagicBoomCommand` (learn/forget/reset), unit tests.

**Interfaces:** `BookDataSyncPayload(List<Book>)` with `Book(id, tier, minPower, maxPower, List<Entry>)`
and `Entry(spell, castLevel, displayName, manaCost, cooldownTicks)`; `LearnedSpellsSyncPayload(List<ResourceLocation>)`.
`BookSync.init()`: send both on join; each server tick, if `SpellBookRegistry.version()` or the
spell registry version changed, send books to everyone. `BookSync.learnedChanged(ServerPlayer)`.

- [ ] Failing unit tests: codec round trips for both payloads (a book with two entries). Implement;
  tests PASS; dedicated server + client join on Fabric stays connected; commit
  `Sync book contents and learned spells to clients`.

### Task 6: Book selection screen

**Files:** create `client/BookScreen.java`, `client/ClientHooks` wiring so `SpellBookItem.use` on the
client opens it when sneaking; modify lang.

**Interfaces:** left: one row per visible entry (incantation, learned mark); right: description
(`spell.magicboom.<id>.desc`), mana cost, cooldown in seconds, cast level with multiplier
(`MAX ×1.0`). Clicking a row sends `SelectBookSpellPayload`; the screen does not pause.

- [ ] Pure unit test for the row text/multiplier formatting helper; build; manual check by the
  owner on both loaders; commit `Add the spell book selection screen`.

### Task 7: Recipes, textures, models, creative tab

**Files:** five shapeless recipes in `data/magicboom/recipe/`, five item models, five 16×16
placeholder textures (cover colours: coal `#3A3A3A`, iron `#C8C8C8`, gold `#F2C300`,
diamond `#4FD6D0`, netherite `#4A3F45`; lighter page edge), lang names, items added to the vanilla
Tools & Utilities tab.

- [ ] Failing GameTest `everyBookHasARecipe` (recipe manager finds a recipe whose result is each
  book). Implement; PASS both loaders; commit `Add spell book recipes and placeholder art`.

### Task 8: Docs and milestone close

- [ ] Update `docs/tech.md` (§1.2 location, §3.2 `book/`, `item/`, §4 payload change, §5 power
  ranges in book JSON), `docs/roadmap.md` (M3 done), `README.md` status, local `AGENTS.md`.
  Full build, unit tests, both GameTest runs; owner manual check; commit `Close milestone M3`.
