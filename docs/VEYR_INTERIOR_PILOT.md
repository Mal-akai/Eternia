# Veyr V3 interior pilot — Free Crown and Bastion

Round 6 scope: first generate the palace and one House court, review actual screenshots, then finish the seven remaining courts, services, homes and streets. This is intentionally a pilot, not the full V3 pull request.

The palace keeps its existing footprint, roof, approach, dais and throne. Its reception is a public petition area, including a writing desk beside Oswin's existing station, a Charter lectern and a marked entrance. The council chamber has eight equal House seats and a Crown chair; civic hearing/records desks sit beside the existing court staff's stations. Upper east is a public history gallery with Evara's sewing basket, Dessa's map, Belis's scales and Marek's ledger; Ilyan's plinth is intentionally empty. The west kitchens have copper pots, pans, dishes, food baskets, a cutting board and hanging utensils. The royal bedroom has a wardrobe, washstand, mirror, privacy screen and desk. All are existing stable V2 or earlier decorative blocks.

Bastion is the inner northwest court selected by `CityPlan.court` (anchor -80,-112). Slate/ivory, a watch duty board, city map, memorial, decorative weapon and tool racks, a target and planning room express its function; two upstairs cots are for resting volunteers rather than hereditary noble families. The hall keeps the portico, central entry, upper floor and stair. The three existing named resident stations at local (15,9), (13,12), (18,13) are unobstructed. No other court furnishings were changed in this pilot.

No automatic changes to previously generated city blocks or existing worlds. No re-generation of saves, no changes to citizens/folk registry, abilities, offices, services or elections. Claude's existing cast and `CityPlan.court` map remain authoritative.

## Test and image gate

The ordinary build workflow must pass, including server and client smoke launches. The new opt-in `Veyr layout playtest` workflow starts a separately named, normal new world, checks placed furniture and every expected resident slot including Gribble, stops, restarts and checks that the complete resident-to-UUID mapping is unchanged. Then it opens a copy of that newly generated and restarted world in an actual graphical client, uses the normal movement key to walk along the city approach, and takes seven in-game screenshots. Nothing calls /capital rebuild. Review palace and Bastion images before beginning other courts; do not interpret a successful compile or synthetic model rendering as a fresh-city visit.
