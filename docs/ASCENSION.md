# Ascension: outgrowing Systemus

Asked for by GOD/Noxys, 29 Dec 2026: "once players get past that they lose access to it they will be reset and so we need to make sure that our soul system allows them to scale super high as well." GOD left the way to earn it open and handed over the wheel on 30 Dec 2026, so **the design and every number here are Claude's draft**. The curves are in `eternia.power.Scaling`, the rules in `eternia.progress.Ascension`.

## How a player earns it

Codex > **Soul** > **Ascension** shows both, with progress. Both are needed.

1. **60 trained ranks**, out of 120 (80 body, 40 circuits). Spent or not, both count.
2. **Any 3 of 10 great deeds:** beat a Rare dungeon (or a harder one), beat the Labyrinth, slay the Wither, the Ender Dragon, a dragon of Eternia, a mythical beast or a Sovereign monster, evolve your ability, save a village from a raid, learn 12 technologies.

- **No deed is required**, so bosses that are too hard today never block anyone, and somebody who never fights can still count technology and evolution.
- Everyone within 64 blocks of a fallen giant shares the deed. Creative players and spectators earn none.
- Old characters keep what the game still knows: dungeon wins, bosses slain, raids won.

## What happens

The player presses **Let go of Systemus** twice. There is **no way back**.

| Lost | Kept | Gained |
|---|---|---|
| Every body and circuit rank, every Physical and Magika Point | Ability and its level, skills, race, items, Mana skills and spells | **100 Tao + 20 for every rank** (1,300 to 2,500), the Soul Tree with its points, the name of their Word |

A player with **every** rank comes out about as strong as they went in (launch test: health 60 to 55). Walking speed, armour, Mana and Stamina drop at first and pass the old maximum later.

## Growing afterwards

- **Points no longer exist.** What used to earn them now feeds the soul: a point is worth 10 energy, and 20 energy make 1 maximum Tao. Strong foes still count double.
- Slaying and absorbing work as before. A soul grows by **1 Tao every 5 seconds at most**, so 2,500 to 10,000 takes at least 10 hours of play.
- At 10,000 Tao: +200% damage, +400% health, every stat like a full set of ranks, 5,060 Mana and Stamina from the soul (it was 1,060, less than the points gave).

## How it fits canon (docs/archive 19 and 20)

- Kept: never for raw Tao or a single boss kill, but for capability **and** influence on the world; the training wheels come off; the Word is known by then; the Monarch no longer eats the soul. It stays attached, so Mana still works.
- **Different on purpose:** canon says Systemus *forces* it. Here the player chooses the moment, because the reset cannot be undone.
- **Not built:** being sent to the Ascended Realm, the High Realm with its wish, and turning the ability into a fixed Soul Ability.

## Change or test it

- Numbers: `ASCEND_RANKS`, `ASCEND_DEEDS`, `ascended(ranks)` and `POINT_ENERGY` in `Scaling`. Deeds: the `Deed` list in `Ascension`.
- Playtest menu > Me: **Ready to ascend**, **Ascend now**. Commands: `/eternia admin ascend ready|now <player>`. **Reset my powers** puts Systemus back.
- `/eternia admin unseal` still only lifts the seal and leaves the points.
- Launch test: "ascension OK". `-Deternia.smoke.step=6 -Deternia.ascend=true` on the client walks through the page.
