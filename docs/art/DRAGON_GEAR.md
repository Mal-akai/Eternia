# Original Dragonkind gear art — 19 Dec 2026

Stacked on Claude's #22. Preserve existing registered IDs, GUI item-model payloads, flight code, stats and recipes. The incoming GUI models are vanilla stand-ins; no inventory icons are overwritten.

- 73 registered held/dropped/fixed item models: 13 wing items (12 affinities plus legacy alias), six greatswords with distinct shoulder profiles, six sets of eight weapon forms, six scale shields. Shared parent geometry and twelve original 64x64 pixel material atlases. Held folded wings have a rib cage and segmented membrane. Greatswords are faceted and raised, tools have distinct silhouettes.
- 12 original 128x64 equipment-layer wing textures, one for each registered affinity. The only Java change binds the current chest-slot Equippable to its own equipment asset, keeping GLIDER, flight attribute, durability, rarity and all behavior. This is an interim vanilla-shaped worn glider visual, NOT the final sprawling articulated Dragonkind wings. Uses a separate equipment asset so ordinary Minecraft elytra do not change.
- 12 original 64x64 full WingRig UV atlases at `assets/eternia_dragonkind/textures/entity/dragon_gear/{affinity}_rig.png`. The existing player-space procedural rig's 4 fan areas and bone strips are mapped. Claude: use these for the restored WingLayer submit path (coordinates u/64,v/64), retain existing WingRig.Motion and slot/flight logic. Disable the interim vanilla wings layer for that wearer when custom rendering is available to prevent duplicates. Full worn wing animation, trails, brake/wrap pose, mixins still need the 26.3 integration; no claim these are complete.
- Art is entirely generated from original geometry and pixel tiles. No legacy third-party assets copied. GUI models stay exactly as captured in `dragon_gear_gui_models.json`.
- Generate: `python tools/generate_dragon_gear.py docs/art/dragon_gear_gui_models.json` (Pillow). The weapon `*_held.json` models and some GUI icons were redrawn later by other tools: after a run, keep only the files you meant to change.
- Offline validation: 73/73 old GUI model objects equal; all model parent/texture references resolve to generated files, geometry bounds validated, 12 distinct equipped textures and 12 rig atlases. No local Java 25 or Minecraft runtime; Actions must compile and launch. Human: equip light/dark/fire wing chest items, examine third-person/glide plus original visual, swap/remove/relobby, check ordinary elytra unaffected; test actual held grips, drops, shields and GUI. Full player-model pose restoration remains Claude's integration task.
- The six greatsword palettes and shield looks are visual proposals, not new lore or permissions.

- Creative inventory filter now also exposes registered armory and talismans. First compile found missing Equippable import; corrected to net.minecraft.world.item.equipment.Equippable. Latest CI must pass before review.

## Layered style (all six elements)

- `tools/dragon_themes.py` has the colours of each element. `dragon_weapons.py`, `dragon_armor_art.py`, `dragon_light_armor_art.py` and `dragon_heavy_armor_art.py` draw every element listed there.
- To add an element: add its colours, add it to `BoneSpikes.ELEMENTS` and to the `two_handed` item tags, then run the four scripts.
- Give it its own shapes too: patterns in the per-element tables of the three armour scripts (`CHESTS`, `PIECES`, `CAPES` and so on; `dragon_shapes.py` paints the loose pieces), and shoulders, skirt and helmet in `BoneSpikes` and `PlatedArmor`.
- `BoneSpikes` and `PlatedArmor` hold the worn shapes. The light and heavy sheets are 64x64, so an element drawn this way must be in `ELEMENTS`.
- `generate_dragon_gear.py` and `generate_dragon_armor.py` still draw the old look for all elements. After running them, run the four scripts above again.
- `dragon_shields.py`, `dragon_trinkets.py` and `dragon_eggs.py` draw the shields, the brooches, talismans and lenses, and the eggs. Eggs take their colours from `generate_dragon_builds.py`: run `dragon_eggs.py` again after changing a dragon's colours. Run all three after `generate_dragon_gear.py`, which still writes the old shields, and delete the `form_shield` models it leaves.
- `dragon_parts.py` draws the scales, claws, eyes, hearts and blood with the same colours and markings as the eggs. Run it after `dragon_eggs.py` when a dragon's colours change.
