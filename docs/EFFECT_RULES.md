# Universal effect rules

GOD/Noxys, 22 Dec 2026: "every effect is realistic and lore accurate". An effect never chooses its own colour or look. It takes them from its element. Code: `eternia.power.Vfx.Theme` (the signatures) and `Vfx.resolve` (which element a power really shows). Barrier surfaces: `tools/generate_barriers.py`.

When canon is silent, default to what Dungeons & Dragons does (GOD, 22 Dec), because most systems had to adapt to it.

## Colours

| Element | Colour | Status | Look and barrier |
|---|---|---|---|
| Poison | dark purple | **canon** | mist and bubbles |
| Gravity | light purple | **canon** | wells that bend the surface into rings. A pushing and pulling force. |
| Space | deep navy, starlight edges | **canon** (confirmed 22 Dec) | stars over a faint nebula. **Canon:** Space is above Gravity. |
| Lightning | shifts with heat: purple (cold), blue, yellow, white (hottest) | **canon** | branching arc cage |
| Thunder | (shown as Sound) | **canon:** thunder is sound | sculk pulse rings |
| Sound | sculk teal like the Warden (or white) | **canon** | pulse rings |
| Acid | acid green | **canon** | corrosive film with drips |
| Psychic | pink | **canon** | interference rings |
| Healing | very light green | **canon** | soft rising motes |
| Physical | grey | **canon** | faint plain shell, no element |
| Light | white-gold | **canon** (confirmed 22 Dec) | woven lattice of light |
| Darkness | black smoke, pale grey edges | **canon** (confirmed 22 Dec) | drifting smoke and void. Never violet (violet means Poison or Gravity). |
| Fire | shifts with heat: orange, then blue, then white | **canon** (confirmed 22 Dec) | tongues licking upward |
| Air | pale silver-white | **canon** (confirmed 22 Dec) | wrapping streaks |
| Earth | brown, amber | **canon** (confirmed 22 Dec) | stone plates split by dark seams |
| Water | deep blue | **canon** (confirmed 22 Dec) | caustic light |
| Ice | pale cyan | **canon** (confirmed 22 Dec) | faceted crystal |

## Tao is an energy, not a colour

Tao is a superior energy that comes in many colours. A Tao effect is drawn in the caster's affinity (a Fire Tao user's Tao is fire, and so on). Tier chart (canon, highest first):

- Xth Energy (6th Dimensional Energy)
- Nth Energy (Absolute Light = positive, Absolute Darkness = negative)
- Abel's Commandments (Prismagika Blessings with Tao)
- Tao Energy (Primordial Light / Primordial Darkness)
- Tao (Garden)
- Tao (Sub Elements)
- Tao (Light/Darkness)
- Tao (5 elements)
- Quantum Energy (Binary)
- Divine Light / Demonic Darkness
- Creation/Destruction magic
- "Pure" Magic
- Light/Dark magic
- Elemental magic
- No magic

The energy tiers do not have their own visuals yet.

## How an effect's element is decided

1. Physical skills are grey.
2. Healing is always healing green, whatever its element label.
3. The power's own name and description refine a rough label:
   - poison, acid, psychic, gravity and space words pick those elements;
   - thunder, roar, boom and sonic are Sound.
4. The old "Nature" label becomes Earth.
5. Tao takes the caster's affinity.
6. **Heat shift** (GOD/Noxys, 22 Dec): fire and lightning change colour with how hot they burn. Fire goes orange, then blue, then white. Lightning goes purple when cold, then blue, yellow, and white at its hottest.
   - Heat comes from the power's rarity. A power's own words nudge it: "frost lightning" runs cold, "white flame" or "plasma" runs hot.
   - The colours step from stage to stage rather than blending.
   - Provisional stage thresholds:
     - Fire: Common–Epic orange, Legendary–Ultimate blue, Divine and up white.
     - Lightning: Common–Uncommon purple, Rare–Epic blue, Legendary–Ultimate yellow, Divine and up white.
     - Ordinary unranked lightning is blue.
7. Only The One's authored legendary scenes keep their hand-picked colours.

Words only refine a label. Only real healing is green: "absorption health" is a shield, and a blow that also feeds its owner keeps its element. Lightning with the word thunder stays lightning.

## The effect must fit the thing it comes from

GOD, 2 Jan 2027, about a present that stood in a pillar of lava: "this visual does not match the object at all, lets make sure all visuals make sense".

`SpellFx.spawn` always asks for an element (`Vfx.Theme`); there is no version without one. Choose what the thing is **made of**, not a theme that has the right colour. Colour only tints.

| Element | A pillar, beam or jet is | Use it for |
| --- | --- | --- |
| Fire | burning cords | flames, lava, a forge |
| Light, healing, mind, space, gravity, Tao | rays of light | lamps, eyes, gold, blessings |
| Water, acid, poison | running liquid with foam | springs, waves, spit |
| Wind, physical, sound | streaks of air | blows, shots, bells, music |
| Earth, dark | rolling dust or smoke | falling stone, collapses |
| Lightning | real bolts | sparks, storms, machines |
| Ice | a crystal when short, else rays | spikes, frost |

Falling lances of ice or steel are real spikes that stay in the ground.

Things that are **no magic** have kinds of their own:

- `ZONE`: a marked place, for a warned blow or the reach of an ability. Short ones fill up until the blow lands. Magic circles are for spells and great magical beasts only.
- `PATH`: a marked way with arrow heads, for charges and lines.
- `CORD`: silk, string, bandages, tongues. Lit by the world, no glow, no explosion at the end.
- `GIFT` and `PARTY`: presents, and confetti with ribbons (`Fun.confetti`) for anything worth a cheer.

## Enchantments

Enchantments follow the same rules: each has one element, and takes its colours from it. The list is `eternia/registry/enchantment_visuals.json`, and `eternia.vfx.EnchantVisuals` and `EnchantHeld` draw it. An effect plays only when the enchantment really does something (Smite only on undead, Fire Protection only in fire). Element choices are provisional.

## Dragon breath

Breath follows the same rules. `eternia.vfx.BreathStyle` lists five tones for each element (ink line, deep, mid, bright, hot) and what its stream is made of; `tools/generate_breath_fx.py` paints the pictures from the same tones, so change both together. `eternia.vfx.BreathDraw` draws it and `eternia.dragonkind.BreathView` follows the dragons and runs the screen effects. Dragons' lightning is yellow (hot) and their fire orange.

To film it, run the launch test with `-Deternia.smoke.breath=fire` (or `all`) in `JAVA_TOOL_OPTIONS`: see `eternia.dev.BreathShots`.

## Brightness, colour and the show

GOD, 31 Dec 2026: effects need more saturation and brightness, "huge flashy visuals", and settings to turn them down.

- `eternia.vfx.Glow` draws every glowing effect and makes its colour stronger (`Glow.vivid`). The table above stays the source of each element's colour: a stronger colour keeps its hue. Pictures for it are white, with the light in the alpha channel.
- `eternia.vfx.Flourish` adds the show: explosion, rays, shock rings, sparks, light on the ground. Only the plain effect in `SpellFxRenderer` tells how far a power reaches, so the show must never be the one thing that marks danger: with Effects on Low there is none.
- `eternia.vfx.VisualSettings` holds the player's choices (Options, Eternia Visuals): effects Low to OVERDRIVE, brightness, colour, screen flashes, camera shake, view distance, and easing off by itself below about 30 frames a second. New screen flashes and shakes must go through `ImpactClient`, which obeys them.
- Dragon breath and shooting stars have sheets of their own, in the same drawn style. The sky and the weather keep their own look.

## Painted pictures

GOD, 31 Dec 2026: the flames "look like a ps2 game", so effects need more detail. Then, of a version made from simulated fire: "too realistic ... like real life photos imposed into the mod". So effects are **detailed but drawn**: clear shapes, a few flat tones, a dark outline in the element's own colour. GOD on that: "yea thats better". Never photographic.

- `tools/generate_fx_art.py` paints everything in `textures/fx/art`: flames are curling tongues that nest inside each other, explosions and smoke are round billows, and everything is smoothed (`CALM`, `CRISP`) so its shapes stay large. Draw one again with its name, such as `python3 tools/generate_fx_art.py fire_0`.
- In these pictures **grey is heat and alpha is thickness**. `shaders/core/glow_art.fsh` turns heat into flat tones of the element with clean borders: grey smoke, deep tone, its own colour, a hotter one (orange turns yellow, blue turns cyan), nearly white; and it draws the outline (`CEL`). Magic circles, seals and cracks are fine lines of light and have no outline. Colour comes from the element, so never paint it into them.
- `eternia.vfx.FxArt` lays them into the world: `flames`, `smoke`, `bolt`, `ring`, `wall`, `slash`, `crystal`, `rock`, `crowd`. Use these for a new effect before adding a picture.
- **Most of these pictures are detailed pixel art** (`PIXEL` in `tools/generate_fx_art.py` and in `eternia.vfx.Glow`, drawn by `tools/pixel_art.py`): made at their true size, hard edges, eight tones of the element and eight of smoke, no outline all round (ice, wind and lightning never go black at the rim: `low` in `grid`). Not photos turned into pixels, not flat cartoons, no symbols (no planets, stars or wreaths). A pixel holds the number of its tone, not heat. They fade pixel by pixel and are never turned, so their pixels stay upright.
- Breath (`generate_breath_fx.py`), the screen edges in first person and shooting stars (`generate_starfall.py`) are pixel art too. Their sheets hold real colours, nine per element, half the size that the places in the code count in, unsmoothed.
- **Every element leaves a picture of its own in the air** (`FxArt.air`, painted by `air()` in the same script): only poison has the round puff, and only fire explodes in billows (`BOOM`). Never recolour one element's picture for another. `FxArt.smoke` picks the right one by itself.
- `Glow.solid` is for thick things. It keeps the game's clouds from showing through them.
- All of it is original. Other mods are looked at for ideas only; their pictures are never copied.

Pictures: launch test client with `-Deternia.smoke.fx=all` in `JAVA_TOOL_OPTIONS` (`menu` for the settings page, `bench` for frame rates): see `eternia.dev.FxShots`.
