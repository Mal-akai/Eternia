# Characters

Who a player is to look at, and what they were born with. Code: `eternia.look` (rules), `eternia.folk.client` (`MirrorScreen`, `SelfClient`, `Wardrobe`). Everything marked PROVISIONAL is Claude's draft.

## The mirror

Opens in the White Room before the three wishes, and later with `/mirror` or Codex > Appearance. Nothing is saved until DONE. The server checks every choice (`Self.choose`).

| Tab | What | Can it change later? |
|---|---|---|
| Face | skin, hair, colour, eyes, beard, height (short -6%, tall +5%) | yes, free |
| Genes | hair, eyes and skin nobody can choose, rolled with a rarity | reroll: 2 free, then 2 God Coins; each can be hidden |
| Race | ribbons or a circlet for everybody, horns for demons; what the race shows | yes, free |
| Clothes | 22 outfits in 12 colours; uniforms and the colours of Great Houses are not among them | yes, free |
| Traits | two of 14 | **never** |
| Name | what people call the player. The tag over the head stays the account's name | yes, if nobody online has it |

"Use my own skin" keeps the player's Minecraft skin. Race parts (ears, scales, wings, tail, horns, marks, dead flesh) are drawn over the chosen look, so the two mix.

## Genes

`Gene` lists them: 11 for hair, 9 for eyes, 8 for skin. They are only to look at. Chance for each of the three parts: Common 15% (skin only), Rare 18%, Epic 8%, Unique 4%, Legendary 2%, Mythic 0.8%, Transcendent 0.2%. From Epic up most of them glow in the dark. One in four people of the cities rolled for genes too. `Gene.child` mixes two parents: each part comes from a parent who has one two times in three, or is rolled anew.

Pixels are painted by `Wardrobe`: grey layers from `textures/entity/citizen`, coloured, with the genes on top. A new gene goes at the **end of its part** in `Gene` and gets a case in `Wardrobe`.

## Traits

`Trait` lists them with their numbers. They are small on purpose: race and abilities give the power.

## Saved as

Attachment `eternia:self` (synced, kept through death), cleared when a soul starts again (`PlayerPoints.reincarnate`). Ornaments and horns stay in the journal key `appearance`.

Test: `FAMILY_ONLY=1 ./gradlew runServer -Psmoke` ("characters OK").
