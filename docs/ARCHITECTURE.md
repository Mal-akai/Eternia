# Building and Furniture — Veyr architectural collection
Design direction: warm Hellenic/Mediterranean architecture for the geothermal capital above Avalon. Terracotta tile roofs, cream limestone and plaster, shaded classical colonnades, carved bands, mosaic floors, warm cedar, colorful facades and vegetation. Original Minecraft-scale designs; the inspiration images are not shipped.

## 106 reusable pieces (61 existing + 45 Veyr civic additions)
- Limestone, ashlar, ivory/ochre/rose/sage plaster, geometric mosaic, carved Aegean frieze.
- Terracotta tiles, directional half-step roof slopes, directional roof ridge.
- Three stackable fluted column segments (base, shaft, capital), rotational limestone balustrade.
- Cedar table, directional bench, stool, clay amphora, limestone planter, striped awning, light-emitting bronze brazier.
- Cornice, paired arch shoulders, cedar trellis and pergola rafters, window shutters, ceramic flower box, limestone fountain basin.
- Cedar counter, ivory linen settee, display shelf, stacked books, woven rug, bronze pendant light.

All have item/block models, textures, creative-tab entries, crafting and drops, tool tags, and built-block protection. Custom model cuboids and collision shapes are generated from a shared set of geometry. Rotating pieces face the player on placement. Furniture in this first pass is decorative; benches do not yet enable seating, amphorae do not store liquid, and planters are not a dedicated gardening inventory. Brazier emits light but is not an energy/heat source. Awning geometry stays inside its block bounds.
The scripts generate 53 original 32×32 pixel textures with a coherent warm palette. No external texture packs are required.

## Veyr civic collection (V2)
The 45 additions preserve the 61 existing IDs, recipes and model definitions. The new domestic, kitchen, exchange and professional pieces are wooden furnishings, linen screens and curtains, cookware, paper and map displays, trays, tool racks, scales, public lectern and noticeboard, council chair, memorial plinth, chandelier and ceremonial case. The eight houses each have an individual cloth standard and a framed crest, with distinct glyphs. See [the actual model catalog](art/VEYR_PROPS.png); regenerate with `python tools/render_veyr_props.py` (Pillow and NumPy).
All additions are decorative, including display weapons, food preparation and cabinets; they do not create inventories, consumables, furniture interactions or new service mechanics. The chandelier emits light. Existing crown banners and throne retain their IDs. No capital terrain or room placement is modified by V2; assigning furnishings to rooms belongs to V3.

## Capital
Uses the new building palette for walls and paving, porticos, 49 two-storey homes with exterior stairs, accessible balconies, three contrasting colored plasters alongside ivory, market awnings, furniture, green vines, and mosaic hot spring edging. The central Tower and wall use limestone and friezes. Guild board, bank and vendors, forge and tutorial routing remain intact.
The 192×192 layout introduces graded terraces, villas, a contained waterfront with docks, amphitheatre, formal pergola gardens, furnished homes and shops, and a crystal archive and reservoir below the library. The harbor and grotto are independently designed fixed layouts, not exact reproductions of reference images. Decorative seating, display storage, and fountain water flow are not functional.

## Verification
Run `python tools/generate_architecture.py` to regenerate and validate all block assets, recipe uniqueness and matching state/model/texture references.
Run `java src/main/java/eternia/city/CityPlan.java` to test the full layout, all service lots and varied houses.
Minecraft smoke test also checks an actual generated limestone column base and the cedar table collision shape alongside the earlier city checks. Full Java 25 build and in-game visual validation are pending. The newest placement checks cover the waterfront and archive.
