# Smithing playtest

Sneak and use a smithing table with an empty main hand. Ordinary use still opens vanilla smithing. Bring five metal ingots, one oak plank, leather or Heartwood, and one coal in the main inventory. Creative skips the cost.

1. **Design.** Select a sword, pickaxe, axe, helmet, chestplate, leggings, boots, dagger or warhammer. Left/right clicks cycle forward/back. Each of the first four ingots is 25% of the blade or head. Use up to three different metals there. The fifth makes the guard or binding. Starting consumes materials once. Escape pauses the project. Return to any smithing table to resume.
2. **Crucible.** Heat or vent until the marker sits in the green band. Skimming removes a piece of slag and cools the crucible. Pour while hot.
3. **Anvil.** The metal **cools while you think**. A marker swings along the bar: strike a column while it is in the green. A left strike removes one unit; a heavy right strike removes two, but its green is smaller. A mistimed blow costs quality. Reheat before the metal is too cold. Stop at the white mark on each column: going past it leaves a flaw.
4. **Quench.** Press Temper while the colour is in the green, once per dip.
5. **Grindstone.** Press Grind while the edge is in the green, four times. Then collect the tool with a spare inventory slot.

Quality weights are 20/40/20/20. **Harder metals cool faster, swing faster and have a smaller green.** Each smith rank widens the green. Five standard or better survival projects give a rank, up to five. At the 192-action safety limit, unfinished stages score zero. A project cannot be refunded. The screen shows damage, speed and durability at 60% quality and lists what you still need.

Computer-played results, with the timing error of a new player (90 ms) and a practised one (35 ms), at the lowest rank: Iron 84% and 99%, Mythril 72% and 97%, Star Metal and Adamantite 54% and 86%, Aetherium 49% and 84%, Nth Metal 40% and 63% (85% at the highest rank). Pressing at random gives 22 to 36%. Real players have not been measured yet.

The client reports how long it waited before each press, so lag does not spoil a blow. The server checks that against its own clock and replays every press itself.

Projects that were half done before this update go back to the anvil with their materials kept.

Half Pure Mythril gives +1 to eligible ink inscriptions. A solid Pure Mythril head, guard or binding gives +2. Bonuses never stack above +2. Single-level enchantments, spell pages, blade seals and ink unlock requirements are unchanged. Anvil books do not add this bonus. Try a full inventory, two smiths using one table, a broken table, death, logout and restarting the server mid-project.

The pictures of every step are painted by `tools/forge_screens.py` into `textures/gui/forge`; a resource pack can replace them. Fire, sparks, steam and the turning wheel are drawn by `SmithScreen`.

## The metals

Sword damage is for a solid blade with an iron guard at 60% quality. Quality, mixes and the guard change it. Vanilla diamond is 7 and netherite 8.

| Metal | How to get it | Sword damage | What it does |
|---|---|---|---|
| Iron | ingot | 7.5 | cheap and easy to work |
| Copper | ingot | 6.5 | light and quick |
| Gold | ingot | 5.5 | heavy and soft |
| Mythril | iron and common crystal dust | 13.5 | magic, Mana; light, so it swings fast |
| Pure Mythril | Mythril, gold and uncommon dust | 11.5 | the same, and stronger runes |
| Star Metal | 2 Stardust and 1 Mythril | 18.5 | mends itself under open sky |
| Adamantite | Pure Mythril, Star Metal and netherite | 24.5 | heavy, tough and strong |
| Aetherium | 1 Nth Metal and 3 Star Metal make 2 | 28.5 | magic and Tao |
| Nth Metal | mythic satchels, or salvage from an Ascendant item | 36.5 | never breaks, steps through walls |

A Perfect blade does +50% of its written damage. Axes hit 35% harder than swords and slower. Daggers have 60% of the edge damage but swing at 2.4 base speed; warhammers have 155% of the edge and swing at 0.7. Evolution adds +10% of the original damage per stage, separately from quality.

Every quarter of a piece counts for a quarter of its gift, and all worn pieces add up. A piece only counts where it belongs, so a helmet in the hand does nothing.

- **Mythril and Pure Mythril:** +4% magic damage and 1% of full Mana every five seconds per piece. With two full pieces, Wither is cleared.
- **Star Metal:** +5% magic damage per piece, doubled at night under open sky. It mends itself and feeds Mana under open sky when it does not rain (the Sun is a star too).
- **Aetherium:** +8% magic damage and Tao back every five seconds.
- **Nth Metal:** each piece absorbs 8% of incoming damage (40% total, 20% in PvP) into current Tao, never maximum Tao; the void and /kill still work. A solid piece **never breaks**. A tool or blade that is at least half Nth Metal lets you **sneak and right-click to step through a wall** up to 6 blocks thick, with a 12 second cooldown. Bedrock and the like stop it.

**Aetherium and Nth Metal need an enchanted forge:** an Engraving Table within 5 blocks of the smithing table.

Half Star Metal and half Mythril is named **Starsilver**. Half Nth Metal and half Star Metal is named Aetherium.

## Fallen stars

During clear dark Overworld weather, every 30 seconds there is a 1 in 8 chance to attempt a flight near a player. Open natural ground 24–48 blocks away is required: soil, grass, sand, gravel, stone, snow or badlands, never within three blocks of anything built. A four-second flight places a single rock in air, without a destructive explosion. Every player within 96 blocks can see it fall and is told the direction from where they stand, then the coordinates. Mine with an iron pick or better for 4–9 **Stardust**. Two Stardust and one Mythril ingot make one Star Metal ingot. Twelve radiation pulses over about 34 seconds fill available Mana and deal magic damage for excess within eight blocks. Leave the radius or wait for cooling. Time spent unloaded does not count toward cooling. Flight visuals currently use particles and the landing message works with particles disabled.

## Workshop and armour

Craft stations using the recipe book after acquiring iron. The station route and the single smithing table share a project. Right-click each station in order. The Alloy Crucible selects and melts, the Smith’s Anvil shapes, the Quench Basin tempers, the Finishing Wheel grinds, and the Assembly Table delivers. The Smith’s Forge repairs 25% of durability with the matching support metal in your offhand. The Engraving Table opens the ink and rune system.

Armour uses four plate portions, one reinforcement ingot and a lining. Hardness and craftsmanship determine protection, reinforcement sets toughness, and weight and lining affect movement. It is drawn as plate in the alloy's colour, with vanilla's iron armour pictures, so resource packs restyle it. The base item is still leather, so it can be dyed. Each armour slot has separate modifiers. Pure Mythril also applies to armour.

## Discover and share alloys

In survival, hand forge a new mixture at 60% or better. Predefined blends and pure metals already have names. Hold the first successful project and run `/alloy name Dawnsteel`. The first discoverer names that ratio permanently across the save. Changing ingredient order, support metal, lining or tool does not produce a new alloy. Names are unique ignoring case. New products and the held item take the name. Other existing items can be inspected with `/alloy`.

Use the Casting Table with a forged item in hand and plain paper in your offhand to copy a recipe. Right-click it holding the pattern to load that design for your next project. Patterns can be traded.

## Automatic production

Place a dropper directly above and a barrel directly below the Smeltery or Power Hammer. Use the machine to toggle it: it glows while switched on, and says what is missing if it cannot work yet. Supply the dropper with ingredients, by hopper if desired. Keep the output barrel clear. No input is consumed when a batch cannot fit. Turn the machine off before moving the containers.

- The Smeltery converts up to eight raw iron, copper or gold per coal every five seconds.
- The Power Hammer requires rank 3 to activate in survival. Put a reusable pattern in the first dropper slot, then add the five ingots, grip or lining and coal. It repeats every ten seconds. Iron, copper, gold and ordinary Mythril are eligible. Machine work is fixed at 60% and awards no smith experience or discoveries.

## Evolution and salvage

Survival melee hits on mobs train weapons. Ore drops train pickaxes. Log drops train axes. An ore block picked up whole with Silk Touch does not count. Damage taken from mobs trains worn armour. Each item can gain once per second: 1 to 6 growth, more for harder blows. At 100, 500 and 2,000 growth, each stage adds 50 durability and a permanent bonus: 10% damage, mining efficiency or armour toughness. Growth is stored on the equipment, so it travels with the item.

Use the Dismantling Table holding the item in survival to inspect the return. Sneak and use again within six seconds to destroy it and all its runes permanently. Earlier stages yield one support ingot. Ascendant items yield one Nth Metal instead. Each serial can pay out once across the world. Pre-update equipment without a serial cannot be dismantled.

## Durability

Rarer metal lasts longer: durability rises with the rank of each of the four portions (20% per rank for tools, 4% for armour). At 60% quality a solid Mythril sword lasts about 1,270 uses, Star Metal 1,790 and Adamantite 2,560. A plain diamond sword lasts 1,561. Weapons and armour forged before this update take the new damage and protection the first time they are held or worn for five seconds, and keep their quality and growth.

## Scope

Provisional tuning. Three original shared tool models use separate head, fitting and grip tints. Equipment uses vanilla iron or diamond bases and their repair rules. Check models in hand, on the ground and in inventory. The armour silhouette uses the vanilla iron model. Appearance, machine cadence, quality and growth rates need multiplayer playtesting. Materials retain old registry IDs. Do not install alongside a second Eternia jar.

## Round 4: weapon balance and material inlays

The legacy Nth Metal Blade was still a netherite template showing 9 damage. The original item ID now gives 36.5, is unbreakable, absorbs energy and can phase. Ready-made Adamantite, Mythril and Star Metal weapons now show 24.5, 13.5 and 18.5 respectively. Legacy gear does not acquire a forged serial or become salvageable. The ready-made Nth blade now takes four Nth ingots rather than one. Existing forged designs keep their seven-character format; dagger (7) and warhammer (8) are appended. A plain hit from any metal weapon against a player is capped at 45% maximum health after protection. It remains full strength against monsters.

**Inlays:** sneak-right-click the Assembly Table with a Standard or better forged item in the main hand and a catalyst in the offhand. Every piece has three independent sockets. A successful fit consumes exactly one catalyst; filled sockets cannot be replaced or double-applied. Runes, evolution, enchantments and alloy are retained.

- Rare or higher cut Mana Crystal: at least 50% quality and 100 energy. Adds 4–8% magic damage (20% total across equipped pieces), and +1 eligible ink level, never beyond +2.
- Dragon claw (weapon) adds +8% strike damage; dragon scale (armour) adds +5% written plate protection.
- **Boss trophy (weapon):** adds 5 to 14% strike damage by the level of the boss, and the weapon does what that boss's own weapon does when it strikes. **Boss material (armour):** adds 0.5 to 2 toughness. They use the trophy and hide sockets, and this is the one socket that can be changed: a piece from a stronger boss takes the place of a weaker one, which is lost.
- Other apex creature trophy (weapon) adds +5% strike damage; monster hide (armour) adds 0.5 toughness.

The two strike percentages add together and with other base-attribute bonuses. Nothing is generated by the sockets when a chunk reloads; socket state belongs to the item. Smithing is not a new source of Nth Metal.
