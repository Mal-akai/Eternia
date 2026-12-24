# Dragonkind survival armory and wearable armor

![Offline armor front preview](art/dragon_armor_preview.png)

The preview uses actual texture coordinates on a flat mannequin, not a Minecraft screenshot. Six registered families: Inferno, Darkness, Glacial, Tempest, Earth, Light. Three armor weights, four pieces per set, original native humanoid/leggings textures. Light mantle and open face, standard scale armor, heavy plates. Original art, not copied third-party designs. Gear stats and behaviors remain unchanged. The art was redrawn on 24 Dec 2026; see `docs/art/DRAGON_GEAR.md`.

**150 recipes for real registered items:** 72 armor pieces (scales with leather for light, iron for standard, netherite for heavy); 54 weapons (species scales/claws and stick/heart as required); 6 shields, 6 talismans, 6 lenses, 6 brooches (native parts, vanilla components); 18 matching scale repair tags. Existing 12 wing recipes untouched. Recipe costs and visual design are provisional, not new canon. Rebuild with `python tools/generate_dragon_armor.py` (Pillow).

Playtest: spawn and wear all weights, especially Light and Darkness. Inspect helmet eye openings, arm/leg texture placement, leggings/boots seams, first/third person. Craft one of each armor weight and each equipment group in survival; verify recipe-book unlock, ingredients consumed, matching scale repairs and stats unchanged. Verify server and client launch. This update does not implement new abilities or claim full gameplay verification.
