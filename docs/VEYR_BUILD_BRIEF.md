# Veyr — City completion and implementation handoff

**Owner direction:** GOD/Noxys wants to finish Veyr before building the other cities, and has asked Aristotle to perform the heavy lore work in collaboration with Claude. The source of truth for the civilization being built is [the Veyr lore bible](lore/VEYR.md). Read it before changing named citizens, houses, signage or royal areas. This handoff translates it into a small, reviewable series of implementation packages. It does not change the live game itself.

## 0. Collaboration boundaries

- **Aristotle (ChatGPT):** owns the lore baseline, house heraldry direction, authored cast, story hooks, gameplay design for the future civic/kingdom layer, and visual review. Future asset production can be divided by mutually exclusive asset paths.
- **Claude:** technical partner for improving Veyr's generation, population and decoration. The packages below are ready for Claude's technical review/implementation; Claude can adapt placement to fit actual geometry, preserving lore, and split PRs for tests.
- **Owner:** final creative authority, can revise any draft. Do not assume approval of unimplemented rule changes merely because this brief describes them.
- Work from up-to-date main. Before touching Capital, CityPlan, Quarters, Citizens, Folks, folk.json, architecture generators or common assets, check current PRs and avoid concurrent edits to the same files. Record the exact files being owned in each package. Do not merge unrelated experiments during this pass.
- Lore PR is documentation-only. Implement the city completion as separately testable changes. No global political simulation, elections, inherited talents, wars, realm resets, currency redesign or ability implementation in the décor pass.
- Keep the existing protected city and version-aware generation behavior. Never rebuild a played city without explicit confirmation. Existing worlds can receive additive safe changes only if verified non-destructive, or leave them for a controlled migration. No automatic overwrite.

## 1. Scope of the initial milestone

The current city has 36 architectural pieces, its 256-block-wide walled layout with eight manors, 172 representative citizens, shops, Guild, bank, modular forge, library, harbour, warm fields, public archive and grotto. It is a good starting point. The tech docs were written at different versions; use actual current code as the layout authority.

The milestone is complete when:
1. The palace contains King Ilyan and the named service/court staff, plus a visible Charter and history gallery; there are no generic hereditary royal or noble names.
2. All eight courts are recognizable as working public institutions, not interchangeable aristocratic villas.
3. Streets, homes, shops and services are furnished in context; Veyr's warm limestone/terracotta aesthetic is consistent.
4. Visitors can navigate to useful services and discover concise lore through citizens and props. Existing functional services are not replaced with inert look-alikes.
5. Major named people use stable IDs and deterministic names/locations on new saves; replacement logic does not spawn copies of people who have two jobs.
6. House/court identifiers, cultural definitions and citizen metadata are reusable and do not imply completed politics.

## 2. Reusable art and block collection

**Do this before heavy interiors.** Reuse all compatible assets in docs/ARCHITECTURE.md. Do not add variants just to meet a numerical target. Use original Minecraft-scale designs, a 32-pixel fantasy texture direction corresponding to the current Eternia architecture palette, restrained warm metal and worn surfaces. Detail must read at block distance; no huge photographic overlay, overly ornate furniture, or identical wet/glossy finish on every material. Preserve vanilla-friendly silhouettes and collisions. Aim for a coherent collection in the following groups (select sensible shapes rather than duplicating existing pieces):

| Group | Candidate additions | Must work |
|---|---|---|
| Domestic | Wardrobe, drawer chest, writing desk and quill, wash basin, bed canopy, curtain, wall mirror, drying rack, chopping board, folded linen, patterned crockery, utensils | Storage only on items explicitly designed/implemented as storage; décor-only items must have obvious visual purpose. |
| Kitchen / market | Copper pan/pot, hanging utensils, bread basket, herb bundles, ingredient jars, crate, produce basket, cheese or fruit displays, butcher/fish display, merchant sign bracket | Keep shop stock server-authoritative; decorative food cannot provide free repeatable items. |
| Public realm | Street lantern, directional wayfinding sign, house crest mount, bronze or limestone pedestal, public noticeboard, drinking trough, fountain edge, cart and bollard, awning extensions | Signs readable, light sensible, nonblocking roads; continue using existing fountain and brazier pieces. |
| Professional | Tool rack, weapon display, shelf variant, blueprints, map table, specimen jar, medicine tray, coin display, weighing scales, secure-looking archive cabinet, simple lectern | Visible profession-specific props; functional variants may be deferred. Existing forge, Guild and Bank service objects stay accessible. |
| Civic / royal | Restrained carved throne, council seats, portrait plaques, house banners, display plinths, decorated doors or light fixtures, royal chart/charter stand | Seat/standing positions have real clearance; throne is not invulnerability or a political admin shortcut. |
| Greenery | Trellis foliage, herb box, mixed flowers, potted citrus-inspired tree, ornamental shrub, climbing plant, courtyard planter | Use existing flora taxonomy where possible; no exotic gameplay reagents invented just from a decorative plant. |

**Function-first prioritization:** seating and ordinary storage/display are helpful later, but do not block a visually complete city on implementing every interaction. Use clear names for decoration-only props. Any new inventory/block entity must be tested for save/load and grief/duplication; the palace and shop displays remain protected and yield no free loot. Avoid dense ticking block entities in decorative builds. Render directional models, collision shapes, block-state and item registrations, recipes, drops, and creative tab entries consistently where item/placeable art is provided. Stable IDs and model/texture naming must avoid conflict with existing subsystems.

### House heraldry and royal markings

Create distinct original heraldic icons and banners at actual gameplay scale. Keep emblems as foreground glyphs in standalone resources where practical. Eight motifs: Hearth wheat/copper bowl (amber/cream); Arch ivory arch/foundation (teal/stone); Measure scales in square (ochre/dark teal); Lantern open book and silver lantern (indigo/parchment); Mercy hand and olive sprig/droplet (rose/sage); Bastion open gate on tower shield (slate/silver); Anvil hammer, anvil, spark (burnt orange/iron); Horizon compass/road (turquoise/green). Text and specific hex colors may be chosen in implementation, but silhouettes must be recognizable without color.

City banners retain existing Tower-under-star icon and warm ivory/teal/gold palette. Do not replace the overall Eternia logo or creator insignias. A royal circlet and mantle imply office, not a celestial crown or inherited magic. Use compact pixel-friendly motifs, not generic stars as substitutes for every house.

## 3. Layout, architecture and room-by-room treatment

Keep the current north/south/east/west district layout and existing spawn path. Use the canonical civic district names in signs, directions and dialogue where appropriate. Derive exact house-lot anchors from CityPlan.manor() and the actual set of eight unique manors. Assign stable house IDs by an explicit mapping, not generated iteration order. Proposed assignment is four houses per side, read each side north to south. If the exact current manor geometry differs, adapt and record the resulting map; never repurpose a private HOME lot by accident.

| Northwest to southwest (west side) | Northeast to southeast (east side) |
|---|---|
| Bastion (close to Crown) | Measure (close to Crown) |
| Lantern | Arch |
| Mercy | Anvil |
| Hearth (closer to common services) | Horizon (towards routes/harbour) |

All courts require a visible sign and distinctive crest, public reception, working table/boards, house-specific props, meeting and private work zones, indoor lighting, garden/path and accessible entrances. Not all rooms need grand décor. Replace procedural family furniture/personnel with appropriate public institutions; no identical bedroom collections or children living in the courtyard simply as members of a noble bloodline.

- **Bastion:** training corner, non-loot equipment racks, city map with wall/gates, watch duty board, memorial wall, ward maintenance equipment.
- **Lantern:** open library, desk clusters, research area and safe test-model displays, shelves, lamps, lecture nook.
- **Mercy:** bed bay, consultation curtain, clean linen, racks, wash station, herb garden, quiet common room.
- **Hearth:** common table seating, kitchen, bread/produce props, pantry, supply board, seed racks and garden.
- **Measure:** open service counter, ledger desk, display scales, meeting room, protected paper/coin displays, archive cabinet.
- **Arch:** drafting counter, scale column/roof/building model, stone tiles, survey instruments, material samples, repair schedule.
- **Anvil:** small demonstration workshop, component mounts, materials and tool walls, well-lit work area; do not replace modular public forge with décor.
- **Horizon:** route/map room, travel gear, dispatch board, visiting guest seating, models/markers of roads and other cities.

### Palace of the Free Crown

Preserve actual palace footprint and accessible floors. Make the public reception immediately legible. People need to understand this is a civic building with an elected ruler.

| Area | Concrete layout |
|---|---|
| Entrance / reception | Sign, Crown emblem, Charter plaque, waiting seating, Oswin Vale's reception/desk close enough to be reachable; ordinary citizens can petition. |
| Throne hall | Restrained actual throne with clearance for Ilyan, city banners, dignified lighting, carved floor, allocated guards; audience route does not collide with furniture. |
| Council chamber | Two clearly distinct functions if space permits: council table for Eight Houses and Assembly/civic meeting space; if one room, distinguish via signage and scheduled use. Eight equal house seats around table, crown seat/interpreter area, papers and maps. No permanent physical political monopoly by house seats. |
| Public gallery | Four historical ruler plaque displays: Evara's sewing basket and founding charter; Dessa's map; Belis's scales; Marek's relief ledger. Fifth exhibit reserved for Ilyan, marked “History is still being written.” |
| Banquet hall / kitchen | Public ceremonies and working hospitality; modest functional serving prep visible, not an empty giant room. |
| Court offices | Magistrate/civic hearing, Treasury/Auditor, Speaker/records, court mage; can combine compact offices with adjacent corridors if layout dictates. |
| Royal chamber | Private simple bed, desk, plans, wash basin, wardrobe, restricted for roleplay where supported; public service routes should never require unauthorized entry. |
| Formal garden | Fountain, plant beds, accessible benches, shade; respectable but not gold-plated everywhere. |

The Tower's base uses an original memory plaque and simple lamps; preserve the Beacon. Never put royal vanity construction above/in the Tower that visually replaces it. A separate public gathering area around it supports festivals without requiring any scripted event.

### Other districts

- **Hearthward homes:** vary occupation-specific furnishings, single-room and family homes, different economic circumstances; usable beds, path to front door, chairs around actual tables, visible kitchens, courtyards, repaired plaster, small gardens. Don't assume all households have a wealthy interior.
- **The Exchange:** themed shop displays and readable signs with recognized store names; proportionate restocking props, visible counter, no blocked vendor work spot. Keep Gribble distinctive, strange and humorous; no other institution is named after a random house family.
- **Guild / bank / forge / library:** compact decoration around original service functionality; keep all UI entry positions, workstations and entrances. House recruitment is not the Adventurers' Guild. Library leads to the protected Underarchive; label diagrams and fragile artefacts without free loot.
- **East Basin:** coiled ropes, hoist arms, tied bundles, cargo tags, cargo shelter, docks; check path collision and protected water; the physical basin is still enclosed on non-coastal seeds.
- **Warmfields and baths:** farm tools, seed sacks, tool shelter, small irrigation details, trellises and windmill; baths get towels, bench seating, basin rim, warning plaques and modest privacy.
- **Theatre and public greens:** curtains/stage props, seats and playbill sign; shaded benches, flowerboxes, wells, children's craft props. Public benches should never block navigation.
- **Walls/gates:** identity banners only where legible, route signage, watch rosters, supplies and clearance on stairs, guard posts and gate entrances. Maintain the protection footprint and ward mechanics.

## 4. NPCs and stable civilization metadata

Current Citizens.java uses house-prefixed family slots with procedural house names, two nobles and sometimes a child. Replace the manor-specific interpretation in a controlled migration; keep actual families in homes. A civic house is an affiliation distinct from family.

Named roster in the lore bible §5–6 is authoritative for primary NPCs. Add Ilyan, Rhen and eight named heads (Rhen is ONE person). Deputies may occupy existing manor slots; Sera remains the existing healer and Garran remains trainer, with Mercy/Bastion roles respectively. Oswin stays Seneschal, not placeholder monarch; Gribble's current behaviour is preserved. Do not implement all named staff as extra active entities if space/performance would suffer: map named people onto existing generic service slots first, prioritize heads and core court members, add later cast with stable IDs as their rooms become available. Former ruler Marek is a retired public figure, not another king. Foreign envoys may be visitors at reception or the inn; their cities are not physically generated by this patch.

If data-driven registry work is necessary for the city milestone, define stable identifiers as data, not user-facing names:
- city: veyr; house: hearth, arch, measure, lantern, mercy, bastion, anvil, horizon (prefer namespaced IDs if registry convention uses them)
- government: elective_crown; current officeholder: ilyan; role IDs remain separate from person IDs (monarch, seneschal, keeper, smith etc.)
- name, visible label, role(s), house affiliation, appearance/outfit, home/work/visit anchor, dialogue pool, introduction/favour reference
- personal surname never derives from house membership. No dynamic political state or ability authority is set implicitly from an NPC's role.
- eventually CityDefinition / CivilRecord / PersonRecord / OfficeRecord / HouseRecord / MembershipRecord should be separable and persistent, but do not implement the entire future schema now.

Wire only concise existing-system-compatible story dialogue or low-risk introductory favours first. Keep prior heal/rest/train/bank/bounty/Gribble behaviour, daily rewards and balance. No ability grants for named officeholders just because lore lists a gift. No free royal rewards or auto-nobility. Use dialogue to show debate, not predetermined right/wrong. Plan quests around the opening stories in the bible §12; contested policies are future dynamic state, not hard-coded unavoidable betrayal.

## 5. Work packages / recommended PR split

| Package | Deliverable | Main ownership / protected areas |
|---|---|---|
| V1 Lore | This brief and lore baseline | Aristotle; documentation only, no code edits. |
| V2 Props and heraldry | Reusable décor, banners and emblems; original artifacts and recipes as appropriate | Dedicated asset/generator branch; coordinate shared block registration and recipes before editing. |
| V3 Interiors and streets | Eight distinct house interiors, Crown Terrace palace, reusable props in services/homes, streetscape | Claude city generation / Quarters/Capital/CityPlan branch; depend on merged V2 IDs or agreed staged interfaces. |
| V4 People and story | Stable principal cast, house membership as descriptive metadata, new dialogue, signals and service routes | Claude Citizens/Folks/folk registry branch or explicitly designated agent; preserve existing NPC services and stable IDs. |
| V5 Final review and refinement | Screenshots, pathing/accessibility, rest/reload tests, furnishings and signage corrections | Joint, separated fixes; do not open politics yet. |
| Later | Citizenship, real house joining and contributions, noble distinction, elections, city relationships, map and settlement generation; finally military/kingdom/expansion systems | Separate design, persistence and balance review. |

Priority after Veyr: Ordel (demography and economic rival), Thessa (intercity trade), Keldran (metallurgy), Harth (frontier trade/expansion), Serevan (defence). Distinct styles and geography to be authored in sequence. The reusable décor library and data definitions should support those cities without cloning Veyr or forcibly sharing its institutions.

## 6. Acceptance checks for the actual implementation

- Run current architecture asset generation/validation (tools/generate_architecture.py if still applicable), Java CityPlan validation and the normal project build. Verify all custom asset references, recipes, drops, collision variants and ID uniqueness. Use Java/toolchain configured by main rather than a stale version.
- Run targeted existing people and capital smoke checks (PEOPLE_ONLY=1 ./gradlew runServer -Psmoke if unchanged), plus targeted named cast identity tests: exactly one Ilyan, one Rhen, one Sera, one Garran, one Oswin and one per each existing principal service; eight different stable house affiliations.
- Generate a fresh world, check all eight actual manors against assignments; visit every room/functional station, verify doors, stairs, bed/seat clearance, accessible workstation/front desk routes, NPC navigation and visibility at normal play distance. Take screenshots of the palace, each house, market, residential interior, service shop and harbour.
- Verify safe zone, Tower spawn, ward and intentional hazard exceptions are unchanged. Validate forge, bank, guild, healing, rest/inn, trainer, Gribble and crop growth. No infinite items from décor, no public displays exposing valuables.
- Test restart/reload: no duplicate principal actors, stable house names, normal resident replacement and persistence, no new chunk-load/tick cliff. Check late-loaded or legacy capital fallback does not unexpectedly destroy or overwrite a played city.
- Do an actual client visual pass before marking city complete. Automated geometry/registry tests are not visual quality or navigation proof. If tests cannot run, report exactly what was and was not verified.
- Use a clear PR summary and document which pieces are décor-only, which interaction hooks actually work and which game systems are still future work.

## 7. Do not confuse lore with shipped features

King Ilyan being visible does not mean players can become king yet. The Charter may be readable while elections are not implemented. House affiliations and boards may exist before joining and reputation progression become functional. The six cities exist in lore, not world generation at this milestone. NPC abilities described by the bible are not granted by becoming officeholder and do not automatically add new skills. Separately implement and validate those mechanics after the city looks, reads, and plays like an inhabited capital.

When a room is ready, tell its story through the furniture and the people in it. Do not plaster every surface with exposition, redundant labels or decorative numbers. Veyr should feel like its ordinary residents have been living and working here for decades.
