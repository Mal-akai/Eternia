# First native content slice
This is a playable-import candidate, not the complete prior mods. All numbers are prototype balance; nothing here declares new lore or final weapon abilities.

## Forging
See [Smithing](SMITHING.md) for the interactive table and meteorites.
Open the Eternia or Eternia Forging creative tabs. Make the items at a crafting table, or test all eight with normal creative item search. Nth Metal ingots are found in loot, not craftable. Both blades have real vanilla-style melee properties; they are not unique authority relics. Crystal dust makes the existing crystal mining/cutting cycle useful in forging.

Each recipe unlocks in the recipe book upon acquiring one of its Eternia materials. In an operator playtest, /recipe give @s eternia:forging/adamantite_blade will reveal the recipe. Recipes are data-driven and all result IDs reference native registered items.

| Item | Ingredients |
|---|---|
| Mythril | iron and common crystal dust |
| Pure Mythril | Mythril, gold and uncommon dust |
| Stardust | mine a fallen star with an iron pick or better |
| Star Metal | 2 Stardust and 1 Mythril |
| Adamantite | Pure Mythril, Star Metal and netherite |
| Aetherium ×2 | 1 Nth Metal and 3 Star Metal |
| Nth Metal | Mythic satchel loot (no crafting recipe); evolving and dismantling equipment is future work |
| Relic Hilt | Pure Mythril, stick and leather |
| Adamantite Blade | two Adamantite and Relic Hilt |
| Nth Metal Blade | Nth Metal, Adamantite and Relic Hilt |

## Multiplayer Dap
Two nearby survival players: crouch + right-click with an empty main hand on the other (or /dap <player>, then the other player reciprocates). The offer expires in 5 seconds. On acceptance, both players get a chime, particles, and restore some stamina; uncommon resonance provides a larger stamina restore and short Speed effect. Each player has a 60-second persisted cooldown (tuning provisional). The profile count is /dap profile, /dap cancel declines your outgoing offer. Changing partners or reconnecting cannot immediately reset the cooldown. Neither Tao capacity nor permanent points are granted. No harmful attack or auto-forced Dap.

## Next ports
Original legacy Sacred Relics require new assets (the old pack used models belonging to third-party mods), native engraving operations, and verified soul binding. Dap custom animations, group interactions, aura profiles and NPC support remain separate. Claude continues actual Dragonkind entities and movement/combat integration. This stack makes a first extra piece of the old content playable, not a fake full migration.
