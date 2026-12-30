# Soulbinding

Asked for by GOD/Noxys on 30 December 2026: "soulbound should be a ritual type thing and people should have limited slots", "using an item for a long time and repairing it and stuff can give it a soul and then maybe that's how you get soulbinding by doing a ritual to fuse the souls". Code: `eternia.soulbind`. Numbers, names and voices are Claude's drafts.

## 1. Give it a soul

- **Any gear that wears out** can get a soul: weapons, tools, armour, shields, bows, elytra. It works by itself.
- **Use it:** 70% of the way. Any wear counts, **once every 20 seconds** at most, 120 times. That is about **40 minutes of real use**. Hitting faster does not help.
- **Repair it 3 times:** 10% each. One repair is a quarter of its durability (250 at most), by any means: anvil, Mending, another mod.
- Its tooltip shows how far it is.
- Then **it wakes up**, with one of 24 names and one of 6 moods (grumpy, brave, dramatic, sleepy, sweet, smug). It says something when it wakes, is bound, almost breaks or comes home.
- The progress belongs to the item. **An awake item that is not bound can be given away, sold or looted.**
- **Sacred Relics are awake from the start** (item tag `eternia:born_awake`).

## 2. The ritual

1. Put down a **soul campfire** and **4 lit candles**, at most 3 blocks from it.
2. **Right-click the fire** with the awake item.
3. It floats over the fire. Two lights circle it: gold is your soul, teal is the item's.
4. **Sneak at the moment they touch.** 5 times, each faster than the last. A chime sounds at every touch.
5. The two souls are one. It costs **10% of the Tao you hold**.

**3 misses**, being hit, walking off, putting the item away or a candle going out ends the ritual. **Nothing is lost**, try again.

## 3. What the bond does

- **It stays with you when you die,** in its own slot. It is never in your body.
- **Nobody else can have it.** Strangers can't pick it up, and out of their bags it flies home, even while you are not playing. **Hiding it in a bundle or a shulker box does not help them.**
- It can't burn. From the void, or after 5 minutes on the ground, it comes home.
- **It does not break for good.** It rests for 5 minutes and comes back with a quarter of its durability.
- It mends 1% of its durability every minute you carry it.

## Slots

- **3 things,** like attunement in D&D. **4 after ascending.**
- **`/soulbound`** lists them, with a button to let one go, wherever it is. Its soul stays awake; binding it again takes the ritual.
- The Raven Whistle and the Starter Satchel are always soulbound and take no slot (item tag `eternia:soulbound`).

## For whoever works on it

- Ask `Soulbound.is(stack)`. A bond is an id in the item's custom data (`eternia_soul`) and an entry in the world's saved data (`eternia:soul_bonds`). An item whose entry is gone is free.
- Things to hand over wait in the player's own data (`eternia_soulbound`), or in the world's while their owner is away.
- Operators: `/soulbound admin wake`, `bind` and `circle` (builds the fire and candles). They are on the playtest menu, page Me. Players in creative mode can hold other people's bound items.
- `DEATH_ONLY=1 ./gradlew runServer -Psmoke` runs this test and the one for bodies. The launch test wants "soulbinding OK".
- Pictures: client with `-Deternia.soulshots=true -Deternia.smoke.step=9999` on the smoke world.
