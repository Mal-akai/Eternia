# Systemus item metadata — ascension foundation

Canon: GitHub #43. Systemus reads **all owned possessions** during half-ascension, reflects use and collection in the new theme, and synthesizes based on personal and item energy. Rarity contributes to potency; the exact energy formula is not established. This is a read-only authoring/inspection foundation, not an ascension or inventory removal implementation.

## Add metadata when adding an item

Minecraft data-pack item tags: `data/eternia/tags/item/essence/{family}/{value}.json`. Add registry IDs to the appropriate lists (replace=false). An item can carry multiple affinity tags and multiple roles. Use canonical `air` (combat WIND/dragon Tempest), `darkness` (Withered), `ice` (Glacial), `fire` (Inferno). Neutral is explicit and must not coexist with an elemental affinity.

- **affinity:** fire, darkness, ice, air, light, earth, water, lightning, thunder, acid, psychic, poison, sound, space, neutral. Empty means unclassified, not necessarily neutral.
- **kind:** equipment, weapon, armor, tool, accessory, material, dragon_part, crystal, relic, knowledge, consumable, storage, spawn_egg, admin_spawn, artifact, key. Multiple allowed.
- **rarity:** common, uncommon, rare, epic, legendary, mythic, transcendent. At most one authored tier; otherwise native Minecraft rarity fallback.
- **instance/crystal_tier:** Artisan uncut/gem share IDs across seven rarities. The server stack's actual tier overrides type-level tag/fallback. Only registered artisan crystal IDs use that instance schema. Missing/invalid data flags for review. Crystal potential, quality, and remaining energy need later authoritative valuation; never use a user-edited name or arbitrary NBT as a source of synthesis energy.
- **Unclassified:** every held stack can be inspected even if it has no tags. Missing affinity/category or conflicting classifications flags review. Future integrations can supply optional tag members without making worlds fail datapack loading.
- **Admin spawn eggs:** identified separately from any legitimate living eggs; tagged for future review, not awarded or consumed by this batch. No arbitrary sacrifice exclusions or energies are established.

Run `/eterniaessence` while holding an item. Reports canonical item ID/count, affinity/categories, rarity and metadata source. Classification is not a strength calculation.

## Following work
1. Add immutable item energy/provenance where required, with stack-level conservation (spent gems, relic ownership, dynamic quality) and explicit values for mundane matter. Do not double-count a container item and its nested contents or treat rarity as an energy mint.
2. Extend tags to all newly registered items and audit vanilla/third-party items, including variant data and ownership. Missing metadata is visible, not silently guessed. This batch covers existing Dragonkind equipment/parts/spawn eggs, Artisan crystal/workshop items, Glory god coin, dungeon keys and illustrative vanilla items; optional forging and Sacred Relic category references are included but not treated as verified installed content. Vanilla affinity assignments are provisional authoring, not lore approval.
3. Design per-world ownership/inventory ledger for all possessions including storage and nested containers, shared/borrowed items, equipped/accessory slots, dimensions, backups and crash recovery. Systemus consumes all eligible possessions, not just main inventory, but cannot consume someone else's merely because the player opens a chest. No destructive ascension attempt or final wish budget calculation yet.

Metadata is data-driven; adding items should not require another Java implementation. If adding a new affinity/category/tier beyond this taxonomy, expand ItemEssence's recognized lists and add a tag. 
