# Eternia art style: match the Excalibur look

GOD/Noxys's modpack plays with these resource packs, so Eternia's own textures, icons, models, GUI and effects should feel like they belong beside them:

- **Excalibur** (by Maffhew), with its add-on packs (Sophisticated, Waystones, Curios & Accessories, Friends & Foes, Illager Invasion, Tom's Simple Storage, Shulker Boxes, Additions & Decorations, Wither/Golem animation)
- **Fresh Animations** (FA, FA Player, FA All Extensions, EFA): animated vanilla mob models

## Licence rule (important)

Excalibur is **CC BY-NC-ND 3.0: no derivatives**. We may **study** it; we may **not** copy, trace, recolour, edit or ship any of its textures, or build ours on top of them. Fresh Animations' models and animations are likewise not ours. Eternia art is always drawn from scratch; matching a *style* is fine, reusing *pixels* is not. The packs stay out of the repository.

## Food and loot: the chosen look (GOD, 2 Jan 2027)

GOD asked for icons that "feel like they belong in minecraft", liked "the realistic design of the food", and then asked for sharper contrast "so make the sprite seem as tho it has shading".

- **Size:** 16×16.
- **Light from the top left:** a warm bright side, a dark side that leans to plum, and a dark edge in the item's own colour.
- **Made by** `tools/open_art.py`, from pixel art whose licence allows it. A new icon is one line in `ITEMS`. Run it again after `tools/generate_hunts.py` or `tools/generate_round4_flora.py`, which still write the old pictures.
- **Only art with a clear open licence** (CC0 or CC BY) may be used as a source, and it must be credited in [CREDITS.md](CREDITS.md). Art from a picture somebody sent is a guide for the look, never a source.

## 64×64 swords: the chosen look (GOD, 2 Jan 2027)

These swords become special weapons once normal swords have their new look. GOD: "i really like this design i want to use these swords as the basis for swords" and "go with 64x64 textures".

- **Size:** 64×64, drawn straight on the grid. Never drawn large and shrunk, no random grain.
- **Shape:** slim blade, straight guard, black grip, wheel pommel, the same on both sides of its axis. No wide blades.
- **Made by** `tools/metal_swords.py`. A new sword is a blade function and a set of colours.
- **Metals:** Mythril is light blue with a bright line down the middle. Adamantite has silver edges and a teal vein. Star Metal is iron with a rainbow shine rolling over it (animated). Nth Metal is black like tree bark, with gold light running through it (animated).
- **In the hand, on the ground and in item frames: a 3D sword made of the drawing's own pixels**, in layers of different thickness, with stronger contrast, made by `tools/sword_models.py`. Smooth slanted sides and plain stripes of colour were refused: "it looks like roblox not minecraft". Only the inventory shows the flat drawing. A slim sword without a 3D model uses the parent `eternia:item/slim_sword`, `handheld` with a thinner side.
- **Three parts:** blade, hilt and grip are separate models in `models/item/sword`. A forged sword picks each part by its metal. Most metals are **grey art the game colours**; a solid blade of Mythril, Adamantite, Star Metal or Nth Metal, or a guard of Star or Nth Metal, has its own look.

## What the style is (measured from the packs, 20 Dec 2026)

**Resolution and detail**
- 16×16 for nearly all blocks and items (372 of ~380 sampled blocks; 390 of ~400 items). Don't go higher-res for normal items; 32×32 only for rare special cases.
- About **9–10 colours per texture**: small hand-picked ramps, no gradients, no noise filters.

**Colour**
- **Earthy and desaturated**: average saturation ~0.38, average brightness ~0.45 (mid-dark). Bright colour is saved for the thing that matters (an emerald, an amethyst, a glowing rune) and set against muted surroundings.
- Stone, wood and metal are warm greys and browns, never pure grey.
- Magic colours (amethyst purple, ender teal) are rich but still shaded into dark tones; avoid neon.

**Shape and shading**
- **Items:** a dark, slightly coloured outline around the silhouette; light from the top left; 2–3 shade steps per material; a single bright highlight pixel or two on metal and gems.
- **Blocks:** worn, hand-built feel: visible stones, planks and seams with darker mortar and chipped edges; framed patterns (e.g. iron block has a border and inset).
- Medieval-adventure mood: leather, wood, iron, parchment, old stone.

**GUI**
- Panels are **dark warm brown** (like stained wood or leather), brightness ~0.24, with **tan/brass bevelled borders** (light top-left edge, dark bottom-right).
- Slots are recessed dark brown squares with a faint inner bevel.
- Buttons: a dark brown wooden bar with a light tan frame.
- Text is cream or warm white, not pure white; accents in gold/brass.
- Eternia's current "Obsidian & Brass" theme fits the brass trim; its navy panels should drift toward Excalibur's warm dark brown so screens don't clash with the inventory.

**Mobs and models**
- Fresh Animations keeps vanilla proportions but adds smooth, characterful motion (breathing, head turns, blinking, weight shifts). Eternia creatures should animate with the same care: idle breathing and secondary motion at minimum, no stiff T-poses.

## Exceptions

Spell effects, the White Room and The One are allowed to be brighter, cleaner and more "anime" (GOD's direction): they are meant to stand out from the rustic world. Their *UI* (icons, menus) still follows the rules above.
