# Forged blade art — first batch
> **Replaced on 2 Jan 2027:** both blades now use the art of `tools/metal_swords.py` in the bag and in the hand ([ART_STYLE.md](../ART_STYLE.md)). The 3D models and their generator are gone. Only the dragon handoff below still applies.


Noxys asked to focus art efforts on actual models and textures rather than redesigning existing icons. See #19. These are original dimensional Minecraft-style asset prototypes for the two registered V0.10.2 blades.

![Offline preview of the two held blade models](forged_blades_preview.png)

- Adamantite: violet-grey alloy, cool polished edge, dark center spine, restrained gilded guard and gemstone.
- Nth Metal: broader sun-gold blade, warm amber core, gold guard. Colours match the existing inventory sprite.
- Both retain their existing 32x32 GUI item model and icon texture byte for byte; only display context routing selects the new geometry in first-person, third-person, dropped and fixed contexts.
- No special engraved ability, lore, recipe or damage changes. These are regular forged blades, not completed Sacred Relics.

## Integration checklist

1. Review the two original model JSONs and corresponding texture atlases. `tools/generate_forged_blades.py` regenerates deterministic output (Pillow).
2. Verify both blade sprites unchanged in inventory, creative tab, hotbar and recipe book.
3. Equip both in the main and off hand. Check grip meets the palm, full blade visibility during attack and normal pose, correct handedness.
4. Check third-person, item frames and dropped-item scale; tune display transforms if needed.
5. Confirm resource reload has no unbaked/missing-model errors. Compile and run CI. Use screenshots of actual equipment, not only this offline visualization.

## Dragon handoff contract (requested from Claude)

Before replacing a production dragon's art, agree exact entity ID/resource path, geometry file revision, bone tree/pivots and coordinate convention, animation names/strike sockets, target texture size and UV format, hitbox alignment expectations and age/sex variation method. Preserve gameplay and animation contract; do not overwrite the developer-only graybox rig. Start with the Light/Dark ancestral line after the technical contract is confirmed.
