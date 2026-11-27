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

The shrine collapses, the Keeper fades, and a new shrine generates elsewhere.

### Stage `accept`

> "Good. Every journey begins with a single word."
>
> "Show me the first word of power. Cast `Lux` here, at the altar."

### Stage `taught`

> "So that is how it feels. Thank you."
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

## 2. School Masters

Each master follows the same four stages with school-specific wording.

### `master_ignis`

- Greeting: "Fire does not ask permission. Neither should you."
- Trial of Entry: "Burn ten of my creatures and bring me four embers of this place."
- Trial of Knowledge: "Cast `Erumpere` twenty-five times. Let the flame answer you."
- Trial of Mastery: "Pyraxis guards the last lesson. Take it from him."
- Mastered: "You burn cleanly now. The Ashen King has no more to teach."

### `master_terra`

- Greeting: "Everything grows. Even the things you bury."
- Trial of Entry: "Clear ten of my creatures and bring me four roots."
- Trial of Knowledge: "Cast `Comminuere` twenty-five times. Break what refuses to bend."
- Trial of Mastery: "Terramach sleeps beneath the arena. Wake him."
- Mastered: "The ground knows your name now."

### `master_ventus`

- Greeting: "Stand still and you will be blown away."
- Trial of Entry: "Outrun ten of my creatures and bring me four feathers."
- Trial of Knowledge: "Cast `Impelle` twenty-five times. Push the world aside."
- Trial of Mastery: "Zephyros screams at the edge of the sky. Answer him."
- Mastered: "You move like weather now."

### `master_lumen`

- Greeting: "Light is not gentle. It simply does not stop."
- Trial of Entry: "End ten of my creatures and bring me four shards of light."
- Trial of Knowledge: "Cast `Custodia` twenty-five times. Learn to hold the line."
- Trial of Mastery: "Solara was the first light. She does not fade easily."
- Mastered: "You carry dawn with you."

### `master_arcanum`

- Greeting: "Every spell is a sentence. Learn the grammar."
- Trial of Entry: "Unmake ten of my constructs and bring me four runes."
- Trial of Knowledge: "Cast `Pessulus` twenty-five times. Speak clearly."
- Trial of Mastery: "Aetheron wrote himself. Erase him."
- Mastered: "The threads answer to you."

### `master_umbra`

- Greeting: "You found the door behind the door."
- Trial of Entry: "Silence ten of my shades and bring me four ashes."
- Trial of Knowledge: "Cast `Vincire` twenty-five times. Hold what struggles."
- Trial of Mastery: "Nox wears a crown of nothing. Take it."
- Mastered: "The dark knows you now. Be careful what you ask of it."

---

## 3. Wandering Mage

### `trade_greeting`

> "Potions, knowledge, or a fair trade. Pick one."

### `trade_no_gold`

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

Pattern: `dialogue.magicboom.<npc>.<stage>`
