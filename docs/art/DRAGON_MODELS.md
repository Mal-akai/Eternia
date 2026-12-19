# Dragonkind: original native creature art, first production pass

**Owner:** Aristotle (art). **Technical review:** Claude. All silhouettes and colors are provisional art decisions, not new canon, balance changes or lore. These models replace the shared gray placeholder for built-in species. Existing inventory icons, gear, recipes, damage, progression, AI, and species spawning rules are unchanged.

![Offline texture-mapped model preview](dragon_models_preview.png)

These are actual game resource models and textures, not a concept image. The preview is an offline orthographic rest-pose render, **not** a Minecraft screenshot.

| Family | Built-in species | Original model details |
| --- | --- | --- |
| Plated | Inferno, Withered, Earth | Heavy rib and shoulder plates, stepped horns, reinforced tail club, darker dorsal scutes |
| Crested | Light, Glacial, Lightning, Thunder | Taller forked horns, high neck crest, broader wings, vertical tail vane |
| Streamlined | Tempest, Water, Acid, Psychic, Poison | Swept horns, cheek fins, low dorsal ridge, lighter wing structure |

All 12 original pixel textures use species-specific scales, underside plates, membrane shading, eyes, horns and accent colors. The art is created entirely from original procedural block geometry and pixel palettes. No third-party models or textures are included.

## Integration
- The existing synced ART field selects a native mesh and texture. Unknown/custom art keys use the original graybox (safe fallback).
- Every mesh keeps the identical 28 bone names, parent order and pivots; animation clips are copied byte-for-byte under each model name. This preserves the current combat sockets and native animation timing, including after a synced art key changes.
- Existing age/size scaling in InfernoDragon remains. Rare/female variations and bespoke age-stage geometry are **not** implemented in this pass; they can be added as separate original art without changing the skeleton.
- Textures use 512x512 pixel atlases and explicit per-face UVs. Wing membranes use cutout alpha on both faces. Geometry has ~780-792 quads per adult body family; client performance and angles need a real playtest.
- The standalone graybox debug creature remains, as do the existing smoke tests.

## Rebuild and validate
`python tools/generate_dragon_models.py` (Pillow)
`python tools/validate_dragon_models.py` (Pillow)
`python tools/preview_dragon_models.py` (Pillow + numpy)

Claude: please integrate after Dragonkind and its armory, then spawn each built-in species in a client. Check the eyes, wing surface from below, folds/flaps, feeding/breath jaw alignment, flying hitboxes, age scale, and frame time in a small group. Capture live screenshots for Noxys. This art does not change gameplay or balance; no new approval is needed for provisional palette choices before review, but Noxys retains merge approval.
