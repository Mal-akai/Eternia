# The Glory shop

`/glory shop`. Asked for by GOD/Noxys on 26 December 2026. The upgrade idea comes from their description of a mod called Upgrader; the code and art here are our own. **All numbers are provisional.**

## Adding a page

1. Add a page to `ShopScreen.sections` (`com.eternia.glory.shop`). It draws itself and makes its own buttons.
2. Add a handler to `GloryShop.ACTIONS`. The server checks everything there.
3. Take payment with `Purse.spend`. It uses bank coins first, then carried ones, and takes all of the price or nothing.

## The upgrade wheel

- **Chance = luck x (your item's value / the target's value).** The value part is never more than 1.
- **Luck** is 10% with the least coins, +5% for each further set of coins, and at most 75%.
- **The least coins** are 1 for every 16 items, rounded up. A stack of 64 needs 4.
- The chance can never beat what the item is worth, so nobody profits in the long run.
- Worn tools are worth less, by the durability left. Enchantments add nothing and are lost.
- Boxes and bundles with things inside are refused.

| One item | 1 coin | 5 coins | 10 coins | 14 coins (most) |
|---|---|---|---|---|
| Iron to gold | 6.7% | 20% | 37% | 50% |
| Iron to diamond | 0.63% | 1.9% | 3.4% | 4.7% |
| Diamond to netherite ingot | 0.96% | 2.9% | 5.3% | 7.2% |
| A leaf to a netherite ingot | under 0.01% | under 0.01% | under 0.01% | under 0.01% |

## Prices

`glory_values.json` lists raw materials in cobblestones. Everything else costs the cheapest way to make it from its real recipes, modded recipes included. **An item with neither can't be gambled or won,** which keeps out ores, relics, spawn eggs, potions and God Coins. Dragon scales and monster parts have no price yet, so gear made from them is out until they are added to the list.
