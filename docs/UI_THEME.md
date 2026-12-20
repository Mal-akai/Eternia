# Eternia interface direction — Obsidian & Brass (proposed original identity)

A single vocabulary across the character, progression, energy, journals and crafting systems: charcoal mineral surfaces, antique brass/gold bevels, parchment-ivory text, limited teal/blue/amber resource accents. Restrained pixel-crafted borders and geometric motifs, not a copy of any other game's UI, texture pack or book. Original artwork only. Minecraft pixel font remains legible. Colour is not the sole indicator of an actionable state.

| Token | Hex | Use |
|---|---|---|
| Ink | #101416 | backdrop/shadow |
| Slate | #1C2427 | active panel |
| Well | #11191C | inset surface |
| Brass | #B18A51 | frame |
| Gold | #E7C68B | acquired / selected |
| Ivory | #EEE6CE | readable text |
| Tao | #74C9BB | Tao/Soul |
| Mana | #94B6F4 | Magika |
| Stamina | #DCB16B | Force |
| Body | #D28B75 | physical discipline |
| Ready | #98C8A0 | actionable |
| Locked | #596467 | muted/inactive |

## Phase 1 implemented
* K shows a selected discipline (Body, Force, Magika, Soul), with clear full names, category medallions, dependencies, and an always-present cost/requirements/details inspector. Four directional buttons pan over a large tree. Click a ready node to purchase, a learned ability to equip on selected key. Existing packet and point rules remain unchanged.
* J keeps its original anatomy and tab interaction geometry while sharing the palette and pixel frames.
* Tao/Mana/Stamina are grouped at upper-left as three labelled resource bars (actual authoritative sync values; no extra wallet). Zero/unavailable mana is not granted; amounts compact when necessary. Ability slots use matching medallions and numerical cooldowns. Small windows move ability slots above the hotbar.
* Preserve real input constants and server purchase checks. Existing 427×240 smoke click remains within Vigor II (x 52, y 96 on 24×24 target centered at x52,y102). Static navigation check: all 100 coordinates (10×10 test grid) reachable at 320×180, 427×240, 480×270, 640×360 and 960×540. Real client smoke required.

## Follow-up, not claimed implemented
* About 100 authored, meaningful options **per** discipline (400 total target); only engine-backed abilities/modifiers in playable registries; separate eligibility/pools by canon. Current data untouched.
* Consistent textured journal/field notebook, original small pixel key icons with clear metal/material and rank differences, Artisan minigame panels, white-room onboarding (same visual grammar, pale/astral inversion rather than identical dark background). Coordinate with Claude's input and combat fixes.
* Dragon anatomical hit zones, animation overhaul through shared combat system, breath feedback/cooking, remaining creature affinities and wearable accessories belong to gameplay track and are not solved by this PR.
