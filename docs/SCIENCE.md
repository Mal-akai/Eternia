# Science and technology

GOD put Claude in charge of this on 29 December 2026: "i want it to be as accurate as you can make it ... i want it to feel like real science mechanics and enginerring so if something i wrote counter or conflict with things you can correct it". GOD's own notes come first; every place where real physics changed them is listed under Corrections.

**The idea:** Mana is a force of nature with laws of its own, not a way round the others. Science in Eternia is real science that has one more force to account for.

## What Mana is

Mana behaves like **magnetic charge**. Our physics has a place for such a thing (the magnetic monopole), but nobody has ever found one. Maxwell's equations become symmetrical when it is added:

| | Electricity | Mana |
|---|---|---|
| Pulled by | electric fields | magnetic fields |
| At rest it makes | an electric field | a magnetic field |
| Flowing it makes | magnetism around the wire | **voltage around the wire** |
| Its current is called | electricity | **arcana** |

Everything on the tree follows from this table. A moving magnet pushes current through a wire, and in the mirror a stream of arcana makes a voltage in any coil around it. That is how an Arcana Generator turns one into the other.

- **Poles.** Mana is drawn to a south pole (−) and pushed away by a north pole (+). Every magnet has both.
- **Ferromagnetic metals** (iron, steel, nickel, cobalt) store Mana and leak it slowly, like a stone that glows after sunlight.
- **All other metals** store none and carry it, as well as they carry electricity: silver 106% of copper, copper 100%, gold 69%.
- **Arcana** takes its element from its outlet. People shape it without thinking, machines by calculation, with circles and runes.
- **Mana is conserved.** It is moved, never made. The land's own Mana is where it comes from and where it goes.

## Corrections to the notes

1. **"Negative and positive magnetic fields" are the south and north poles.** The owner's two directions are kept. No magnet has only one of them, so every machine has to do something with its other end.
2. **It is ferromagnetism that stores Mana, not iron content.** Some stainless steel is mostly iron and is not magnetic; nickel has no iron and is. Neither is in the mod, so for players "iron stores it" is right.
3. **Magnets on every side do not trap Mana.** Identical poles facing inward cancel in the middle (Gauss's law), and no steady field can hold a free charge still (Earnshaw's theorem). So a battery holds Mana *in iron* with a south pole behind it, and the Soul Jar, Oversaturation Field and others that hold free Mana must pulse, as real ion traps do. That costs power.
4. **A magnet alone is not a pump.** It fills iron until the pull is balanced, then stops. Moving Mana for good needs moving magnets or switched coils, and work.
5. **Hot iron forgets.** Above 770 °C (the Curie point) iron is no longer magnetic, so it lets go of all its Mana at once. This also makes a reactor meltdown worse.
6. **Railgun became Coilgun.** Magnets switched on in a row are a coilgun. A railgun works by sending a huge current through the slug.
7. **The Neutrino Bomb is not quite cold.** Breaking every bond takes energy, and the pieces give heat back as they join up again, so the dust glows. The neutrinos come from the bomb: fission gives about 9 of its 203 MeV to them. In our world that part is always lost.
8. **Star Metal and starlight.** The Sun is a star, so daylight counts too.
9. **Nth Metal turns any energy into Tao, but not all of it.** Some always ends up as heat (the second law of thermodynamics). Otherwise two of them would be an endless power source.

## In the game now

**Research Desk** (glass, book, copper ingot over 5 planks). Study one technology at a time: pay the samples, then the time runs while you play. A **shortcut quest** takes 40% off both. When you know it, build it at the desk. The tree is on the **Science** page of the Codex (J). Each player learns for themselves. Nothing needs Mana, Tao or an ability.

| Technology | Samples | Time | Shortcut | Builds |
|---|---|---|---|---|
| Machine Parts | 4 iron, 4 copper | 3 min | forge an item at 60% | 2 Machine Parts |
| Lodestones | 4 iron, 1 lodestone | 4 min | use a compass on a lodestone | 2 Bar Magnets |
| Lenses | 8 glass, 2 amethyst | 4 min | look through a spyglass | Scholar's Lens |
| Mana Gauge | 1 compass, 8 iron | 6 min | fill iron with a magnet | Mana Gauge |

The other 44 are on the tree and marked as not in the game yet.

**Iron** holds 2 Mana per ingot in it (a block of iron 18, an anvil 62, a cauldron 14, a hopper 10, a trapdoor 8, a door 4 in each half). Copper and gold blocks, and lightning rods, carry it.

- **Leak:** half in 10 minutes. Against a north pole 16 times as fast. With a copper line that goes nowhere, 8 times.
- **Bar Magnet:** the south pole (white) touches the block you place it against; sneak to turn it round. Pull is 1 against the pole, and fades with the cube of distance (1/8 at two blocks, 1/27 at three). Iron in between shields. A magnet touching lava or fire stops working. In reality it would be ruined for good.
- **Filling** comes out of the land's Mana (160 in 4 by 4 chunks, 1 back every 10 seconds), the same Mana that spells draw on. Drain it and mages there have less.
- **Lines** move Mana from the higher level to the lower. The level is how full the iron is, minus the pull on it, so a magnet can draw through copper too. A longer line is slower and loses more. The loss goes back to the land.
- **Lava or fire** next to charged iron: it all comes out at once. Players nearby soak up what they can hold and are hurt by the rest.
- **Sneak and use charged iron with an empty hand** to draw up to 10 Mana from it.

Test values, chosen for play and not measured in any lab: 2 Mana per ingot, the 10 minute half-life, how fast lines work.

## For developers

Data: `eternia/registry/technologies.json` (a technology with `minutes` can be studied; the others are only shown). Code: `eternia.science`. Blocks and pictures: `tools/generate_science.py`. Launch test: `ScienceTest`.

Sources: symmetrical Maxwell equations and the force on a magnetic charge, arXiv physics/0508099. Fission energy and the neutrinos' share, arXiv 1212.6625. Curie temperatures, supermagnete.de.
