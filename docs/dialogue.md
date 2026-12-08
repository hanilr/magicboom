# Magic Boom — Dialogue

Dialogue script for the Keeper, the six school masters, and the wandering NPCs.

All lines are English and live in language files. `{player}` is replaced with the player's name.

---

## 1. The Keeper

### Stage `first_meeting`

> "You found the shrine. Few ever do."

### Stage `explanation`

> "Magic is not gone, {player}. It is only locked away."
>
> "Long ago the schools were sealed behind a door. The door still stands, in a realm that no longer
> touches this world."

### Stage `join_offer`

> "I can open that door again. But I cannot do it alone."
>
> "Join me."

Options: **Join** / **Refuse**

### Stage `refuse`

> "Then this shrine is not for you."

The shrine collapses and the Keeper fades. No new shrine is generated; the player must find another
one. If a portal already stands here, the shrine stays, but the Keeper never speaks to this player
again (`docs/world.md`, section 1).

### Stage `accept`

> "Good. Every journey begins with a single word."
>
> "Here is the first word of power: `Lux`. Speak it, and the dark gives way."

The Keeper teaches the player `Lux`.

### Stage `taught`

> "Keep that word close. It is the key to the door."
>
> "The frame needs stone that holds no light, and a shard that holds too much."
>
> "Bring me 14 polished blackstone, 4 crying obsidian, and 1 amethyst shard."

### Stage `materials_partial`

> "Not yet. I need 14 polished blackstone, 4 crying obsidian, and 1 amethyst shard."

### Stage `materials_delivered`

> "Stand back."

The Keeper builds the portal.

### Stage `portal_built`

> "The frame is ready. Speak `Lux` into it."

### Stage `portal_activated`

> "The Regnum is open. The six schools still stand."
>
> "Learn from the masters. Return stronger."

### Stage `return`

> "You came back. The schools are listening."

---

## 1b. The Island Guardian

He stands on the Regnum hub. A player who does not know `Pervenire` gets `greeting` → `offer`
(Learn / Leave) → `taught`; a player who knows it gets `return`.

### Stage `greeting`

> "Another one through the gate. Welcome to the Regnum, {player}."
>
> "Between the islands there is only the fall. I guard the way across."

### Stage `offer`

> "Learn the word of the wind, Pervenire, and the air will carry you."
>
> "Step on a stone at the end of a path and it will throw you high, and the wind will hold you."

### Stage `taught`

> "Pervenire. It holds you until your feet touch ground."
>
> "And if you fall, the void will not keep you. It throws you back through the gate you came by,
> though it takes its toll."

### Stage `return`

> "The wind remembers you. Mind the edge."

---

## 2. School Masters

Each master has five lines with school-specific wording: a greeting, one line per quest, and a line
for a mastered school. The material named in each Trial of Entry line is the school material from
`docs/world.md`, section 5.3. The Trial of Knowledge also asks for 8 materials; the master adds the
shared line below.

- Shared Trial of Knowledge line: "And bring me eight more of what this place leaves behind."

### `master_ignis`

- Greeting: "Fire does not ask permission. Neither should you."
- Trial of Entry: "Burn twenty of my creatures and bring me four embers of this place."
- Trial of Knowledge: "Cast `Erumpere` fifteen times. Let the flame answer you."
- Trial of Mastery: "Pyraxis guards the last lesson. Take it from him."
- Mastered: "You burn cleanly now. The Ashen King has no more to teach."
- Turned in (approved 2026-12-08, M8): "Good. The flame holds. Take what you have earned."

### `master_terra`

- Greeting: "Everything grows. Even the things you bury."
- Trial of Entry: "Clear eight of my creatures and bring me six roots."
- Trial of Knowledge: "Cast `Comminuere` twenty times. Break what refuses to bend."
- Trial of Mastery: "Terramach sleeps beneath the arena. Wake him."
- Mastered: "The ground knows your name now."

- Turned in (approved 2026-12-08, M8): "Good. The roots hold. Take what you have earned."
### `master_aer`

- Greeting: "Stand still and you will be blown away."
- Trial of Entry: "Outrun fourteen of my creatures and bring me three feathers."
- Trial of Knowledge: "Cast `Impelle` forty times. Push the world aside."
- Trial of Mastery: "Zephyros screams at the edge of the sky. Answer him."
- Mastered: "You move like weather now."

- Turned in (approved 2026-12-08, M8): "Good. The wind carries you. Take what you have earned."

### `master_lumen`

- Greeting: "Light is not gentle. It simply does not stop."
- Trial of Entry: "End six of my creatures and bring me eight shards of light."
- Trial of Knowledge: "Cast `Custodia` thirty times. Learn to hold the line."
- Trial of Mastery: "Solara was the first light. She does not fade easily."
- Mastered: "You carry dawn with you."

(Turned in, approved 2026-12-08, M8, Lumen: "Good. The dawn is on your side. Take what you have earned.")

(Turned in, approved 2026-12-08, M8, Umbra: "Good. The dark has noted you. Take what you have earned.")

### `master_arcanum`

- Greeting: "Every spell is a sentence. Learn the grammar."
- Trial of Entry: "Unmake ten of my constructs and bring me four runes."
- Trial of Knowledge: "Cast `Pessulus` twenty-five times. Speak clearly."
- Trial of Mastery: "Aetheron wrote himself. Erase him."
- Mastered: "The threads answer to you."
- Turned in (approved 2026-12-08, M7b): "Good. The threads hold. Take what you have earned."

In game (M7b) the greeting is shown once, on the first meeting, with the player's name ("Every
spell is a sentence, %1$s."); then the current trial's line, with "Turn in" once it is ready, and
the turned-in line after each turn-in. The Trial of Knowledge line ends with the shared line.

### `master_umbra`

- Greeting: "You found the door behind the door."
- Trial of Entry: "Silence ten of my shades and bring me four ashes."
- Trial of Knowledge: "Cast `Vincire` twenty-five times. Hold what struggles."
- Trial of Mastery: "Tenebris wears a crown of nothing. Take it."
- Mastered: "The dark knows you now. Be careful what you ask of it."

---

## 3. Wandering Mage

### `trade_greeting`

> "Potions, knowledge, or a map to the old shrines. Pick one."

### `trade_no_payment`

> "Come back when your pockets are heavier."

### `trade_success`

> "Pleasure doing business. Try not to explode."

---

## 4. Rogue Mage

### `aggro`

> "You learned the words. Now learn the price."

### `low_health`

> "This isn't over!"

### `defeat`

> "The masters will hear of this..."

---

## 5. Language Keys

| Key | Meaning |
|---|---|
| `dialogue.magicboom.keeper.first_meeting` | Keeper first line |
| `dialogue.magicboom.keeper.join_offer` | Join offer |
| `dialogue.magicboom.master_ignis.greeting` | Ignis greeting |
| `dialogue.magicboom.rogue_mage.aggro` | Rogue Mage taunt |
| `dialogue.magicboom.master.knowledge_materials` | Shared Trial of Knowledge line |

Pattern: `dialogue.magicboom.<npc>.<stage>`

## The Keeper's lesson (all six schools mastered)

- `dark_call`: "Six masters call you theirs, {player}. Then you have seen what they taught, and what they would not. Did you think a Keeper only guards a door?"
- `dark_price`: "There are twelve words no school will say aloud. I will teach you how they are spoken. Bring me eight Dread Essence: knowledge like this is paid for in something that once hurt."
- `dark_lesson`: "Listen. Go to the district east of the Umbra school. Stand its altar on polished blackstone with a soul torch on each corner, feed it a wither rose, and give it blood and amethyst for one word at a time. Every forbidden word you cast leaves a mark. At dawn the marks are counted, and something comes to collect."
