# Dragonkind art

Redrawn 24 Dec 2026 after GOD's playtest verdict that the old textures matched neither Excalibur nor Minecraft. The new look follows `docs/ART_STYLE.md`: small muted ramps, no black outlines, light from the top left, bone and leather and iron around the scales. Everything is drawn from scratch; no resource pack or other mod's pixels are used.

| What | Tool |
| --- | --- |
| Palettes, sprite grids, egg stages, worn armour, wings | `tools/dragonkind_style.py` (shared, not run directly) |
| 367 item icons, 36 worn armour sheets, 12 worn wing sheets, 12 glider sheets, shield model | `python tools/generate_dragonkind_art.py` |
| The 12 dragons (three bodies, twelve skins) | `python tools/generate_dragon_models.py` |
| Armour recipes, repair tags, preview | `python tools/generate_dragon_armor.py` |
| Weapon icons (54, still the old art) | `tools/eternia_art.cjs` |

- **Armour weights** now look different: light is leather with scale patches, standard is scale with swept horns, heavy adds iron bands and a closed visor.
- **Eggs** grow with the stage: ancients gain a crown of bone, primordials glow. Males have horn buds, females a pale band.
- **Worn wings** (`textures/entity/dragon_gear/{affinity}_rig.png`, 64x64): four 16-wide membrane panels at y 0-21, the inner web below, bone strips from y 32. WingRig cuts each panel into pieces, so only lengthwise detail survives.
- **Shields** are a real model built from the inventory sprite, so the two always match.
- **Weapons** are waiting for GOD's pick of a new design; their models and icons are unchanged.
