# The Glory shop

`/glory shop`. Asked for by GOD/Noxys on 26 December 2026. The upgrade idea comes from their description of a mod called Upgrader; the code and art here are our own. GOD/Noxys approved the starting odds; the prices are provisional.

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

`glory_values.json` lists raw materials in cobblestones. Everything else costs the cheapest way to make it from its real recipes, modded recipes included. **An item with neither can't be gambled or won,** which keeps out ores, relics, spawn eggs, potions and God Coins. All 12 dragon scales and the 25 monster parts/motes now have base prices; recipe-derived gear follows automatically. Dragon hearts, blood, eyes and claws are deliberately still excluded.

## Balancing it as an admin

For operators. Changes apply at once, also for players with the shop open, and are saved with the world.

| Command | What it does |
|---|---|
| `/glory odds` | Shows the current odds |
| `/glory odds start 10` | Chance of a fair swap with the least coins, in percent |
| `/glory odds percoin 5` | What each extra coin adds, in percent |
| `/glory odds max 75` | The most coins can raise it to, in percent |
| `/glory odds itemspercoin 16` | How many items one coin covers, 1 to 64 |
| `/glory odds reset` | Back to the numbers above |
| `/glory price <item>` | Shows an item's price |
| `/glory price <item> set 500` | Sets its price, which also **adds an item to the wheel** |
| `/glory price <item> ban` | Takes it off the wheel |
| `/glory price <item> reset` | Back to its normal price |
| `/glory price list` | Everything admins changed |

For scale: cobblestone 1, iron 64, diamond 1024. **Items made from a priced item get priced too:** pricing a dragon scale also adds its armour. God Coins can never go on the wheel.

## Guild provisions

The Materials page sells a few common and uncommon crafting packs at fixed God Coin prices: four rakefox pelts, cave glaze or heartwood for 2 coins; two gloam thread, living stone or fire motes for 3. No dragon scales, rare parts or Epic trophies are sold directly; their upgrade-wheel prices are provisional. Server validates the exact pack and payment and refuses admin-banned materials. No fractional purchases or direct buyback.

| Material | Value in cobblestones |
|---|---:|
| Common monster part | 128 |
| Uncommon monster part or mote | 384 |
| Rare | 1536 |
| Epic trophy | 6144 |
| Dragon scale | 8192 |
