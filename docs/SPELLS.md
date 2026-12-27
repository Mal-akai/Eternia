# Spells

Chosen by GOD/Noxys (26 Dec 2026): each people has its own magic.

| Magic | People | `magic` value | Spells so far |
|---|---|---|---|
| **Magik** | Humans (and halflings) | `MAGIK` | Lesser Colonoscopy, Greater Colonoscopy |
| **High Magik** | Elves | `HIGH_MAGIK` | none yet |
| **Draconic Magic** | Dragonkind | `DRACONIC` | none yet |
| **Demonic Magic** | Demonkind | `DEMONIC` | none yet; waits for the demonkind redo |

**Provisional (asked, not answered yet):** anyone can learn any spell from its scroll, and your own people's magic costs 25% less mana (`Magic.KIN`).

## The spells

| Spell | Mana | Recharge | What it does |
|---|---|---|---|
| **Lesser Colonoscopy** | 20 | 10 s | One target within 8 blocks: 4 damage and it hops away yelping. Shows its health and armour. Rolls a d20: 11 or more finds something it swallowed (once a day per patient); a 1 costs you your appetite. |
| **Greater Colonoscopy** | 60 | 40 s | Everything within 5 blocks of where you aim: 8 damage, thrown high, slowed for 6 seconds, and every temporary good effect is flushed out. Rolls the same d20 for each patient. |

Lesser needs 20 maximum mana to learn, Greater 100. Awakened creatures can drop the scrolls, and both can be crafted from paper, a spyglass and slime (Greater takes a slime block and a goat horn). All numbers are provisional.

## Adding a spell

1. Add an entry to `src/main/resources/eternia/registry/spells.json`: an id starting with `spell_`, the `magic` value from the table, and steps under `do`. `SpecPowers` lists every step. The scroll, the creative tab, the drops and the skills page pick it up by themselves.
2. In `desc`, mark what matters: `**key fact**`, `{+good news}`, `{-bad news}`. Numbers stand out by themselves.
3. Optional: a 16x16 icon at `assets/eternia/textures/gui/spell/<id>.png`, a scroll seal in `ScrollArt`, and a recipe in `data/eternia/recipe/skill_manual/`.
