# Enchanting

One system for gear, books and spells. Asked for by GOD/Noxys (27 Dec 2026). Levels, costs and unlocks are drafts.

1. Right-click an **enchanting table**. Put your **item** in the first slot and **magic ink** in the second.
2. Pick a line from the list. Grey lines say what they need.
3. **Trace the pattern** from gold to blue in one stroke. A miss costs nothing.

Each line costs **1 ink and 20 Mana** (or all the Mana you can hold, if that is less than 20). There is no lottery, and bookshelves are not needed.

| Ink | Made from | Writes | Opens |
|---|---|---|---|
| Common | ink sac + glass bottle | level I | everyday enchantments |
| Uncommon | Common ink + Uncommon Mana Crystal Dust | up to II | Fortune, Looting, Fire Aspect, Flame, Thorns, Depth Strider, Multishot, Riptide, Breach, Lunge |
| Rare | Common ink + Rare dust | up to III | Silk Touch, Infinity, Channeling, Frost Walker, Soul Speed |
| Epic | Common ink + Epic dust | up to IV | Swift Sneak, Wind Burst |
| Legendary | Common ink + Legendary dust | up to V | Mending |
| Mythic | Common ink + Mythic dust | **1 past** the maximum | |
| Transcendent | Common ink + Transcendent dust | **2 past** the maximum | |

- **Materials of bosses make ink too:** Common ink and 2 materials from bosses of one tier, the same boss or not. Below level 15 they make Uncommon, below 35 Rare, below 60 Epic, below 85 Legendary, and from 85 Mythic.
- One-level enchantments never go past I, and Depth Strider stays at III, where it already does all it can.
- **Books** become enchanted books or grimoires, **paper** becomes a one-use spell scroll, and blades can take a **Flame or Frost Charge** (4 hits). Spells and charges need a Monarch and any quality of ink.
- **Craft** ranks no longer limit levels. They give a 25% or 50% chance to keep the ink.
- Curses are not offered. Enchantments from other mods appear by themselves.
- The anvil keeps levels above the maximum.

Which ink each enchantment needs, its pattern and its description are in `eternia/registry/enchanting.json`; the rules are in `eternia.artisans.Enchanting`.

**Older worlds:** enchanted items, grimoires, scrolls and charged blades keep working. Old Magic Ink is now Common Magic Ink.

## Field materials and magic ink

Alternative recipes preserve all original ink and scroll IDs, levels and unlocks. In addition to the original recipe, Common ink can now be made from cave glaze and coloured plants, or heartwood and restorative herbs. Uncommon, Rare and Epic batches each yield two inks from two bottles, one matching-grade mana dust, one matching cut gem and the listed hunting materials and herbs. Legendary and higher ink recipes are unchanged.

| Batch | Hunting ingredients | Herb family |
| --- | --- | --- |
| Common pigment | Cave glaze | Pigments |
| Common resin | Heartwood | Spring |
| Uncommon | Air mote | Swift |
| Rare | Warden resin | Mist |
| Epic | Light dragon scale, lattice shard | Cold |

Plant families accept the original herbs and the ten expanded flora species when installed. The recipes and guild deliveries use optional tag entries, so the integration can be loaded on a world that has not yet received the flora expansion.

Ten existing spell scrolls have alternate field-component recipes, with exactly the same spell IDs, traditions, mana requirements and effects. The guild offers six new material orders for plants, cut gems, dragon scales and a monster lens. Existing Guild quests and progress are unchanged. Recipe source: `tools/generate_material_connections.py`.
