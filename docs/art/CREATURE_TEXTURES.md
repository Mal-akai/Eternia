# Creature texture overhaul — visual review

**Aristotle · 30 Dec 2026 · Texture overhaul requested by GOD/Noxys.**

A consistent original medieval-fantasy pixel-art treatment of the registered custom creature appearances.

- 71 Bestiary creatures (70 shared rig-painted creatures, plus the Ghoul). The 70 shared-rig textures are painted at **32 pixels per block**, twice the previous logical model-texel density. Mesh uses the model's logical atlas dimensions to normalize the UVs; no geometry or animation is rewritten.
- 48 dragon build/affinity skins (4 builds × 12 elements), with distinct material relief and the existing transparent flight membranes.
- Lockjaw, Crackpot, Earworm, Aurelith, Ohmen, Gold Deposit, Rentfree, Vacancy, Goldie, Present, Reaper, and Guild Raven.
- Xenari and Rune Golem: original 32px material tiles; the golem's three item-part model texture references are isolated from shared Minecraft block textures. The item inventory model is unchanged.
- 200 living entity texture/emissive PNGs regenerated and 12 science mob material tiles; unchanged outputs are naturally excluded from the Git diff.
- Existing IDs, stats, loot, spawn eggs, animations, hitboxes, and model topology are untouched. Rig-test and graybox diagnostics, vanilla creatures and shared player/equipment sheets are deliberately excluded. Mimic disguise block surfaces still follow the installed resource pack.

![Same geometry, before and after](creature_texture_comparison.png)

![Bestiary texture examples](creature_texture_review.png)

![Dragon and special creature texture examples](dragon_texture_review.png)

## Generation and validation

Original procedural art (no imported third-party art). The material brushes paint meaningful scales, fur locks, feathers, cracked stone, bark, skin, metal and cloth; the original special creature painters retain their own alpha cutouts and emissive logic. Run from the repository root:

```bash
python tools/repaint_creatures.py
python tools/science_creature_materials.py
python tools/preview_creature_skins.py --output review.png
```

The texture-only regeneration validates each mesh's dimensions and cube UV mappings against the live geometry file before writing. All 131 model appearance mappings validated locally, 200 entity PNGs opened, 69 emissive layers checked for matching atlas dimensions and no emission outside the base skin, and 12 32×32 science tiles validated. Python scripts compile. Review images are offline projections of the actual Minecraft geometry and painted atlas, not in-game captures; they do not reproduce animations, emissive compositing or game lighting. CI and an in-game day/night check are still required before merge, particularly the normalized 2× textures, mimic disguise seams, dragons' cutouts and Ohmen's four heat states.

The existing shared-rig animal silhouettes are still basic; painting does not fix missing anatomy or simplistic models. A mesh overhaul must be a separate explicitly approved art/rig task.
