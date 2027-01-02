# Roleplay: characters and families

"Roleplay" is GOD's name for this whole part of the mod (2 Jan 2027): the mirror, traits, genes, marriage and children. Players find it under Codex > **Roleplay** (`/roleplay`).

Who a player is to look at, and what they were born with. Code: `eternia.look` (rules), `eternia.family` (marriage, children, heirs), `eternia.folk.client` (`MirrorScreen`, `SelfClient`, `Wardrobe`). Everything marked PROVISIONAL is Claude's draft.

## The mirror

Opens in the White Room before the three wishes, and later with `/mirror` or Codex > Appearance. Nothing is saved until DONE. The server checks every choice (`Self.choose`).

| Tab | What | Can it change later? |
|---|---|---|
| Face | skin, hair, colour, eyes, beard, height (short -6%, tall +5%) | yes, free |
| Genes | hair, eyes and skin nobody can choose, rolled with a rarity | reroll: 2 free, then 2 God Coins; each can be hidden |
| Race | ribbons or a circlet for everybody, and what your own birth can look like (next section) | yes, free |
| Clothes | 22 outfits in 12 colours; uniforms and the colours of Great Houses are not among them | yes, free |
| Traits | two of 14 | **never** |
| Name | what people call the player. The tag over the head stays the account's name | yes, if nobody online has it |

"Use my own skin" keeps the player's Minecraft skin. Race parts (ears, scales, wings, tail, horns, marks, dead flesh) are drawn over the chosen look, so the two mix.

## Looks that fit the birth

GOD: "a dog beastman equipping rabbit ears or something makes no sense to me". So nobody picks parts; they pick how **their own** parts look. `race.Coat` is the list, and the server refuses anything that is not in the list of that birth. A new birth starts as it is born.

| Birth | Colour | Shape |
|---|---|---|
| Half-dragons and their kinds | 5 shades of their own scales | horns, fins, antlers, feelers or crown: normal, long, short (kobolds have none) |
| Werewolf, catfolk | 9 furs each | ears upright, large, folded |
| Foxfolk | 4 furs | ears upright, large, folded |
| Rabbitfolk | 6 furs | ears upright, hanging, one down |
| Bearfolk | 5 furs | ears round, large, small |
| Hawkfolk | 5 plumages | head feathers normal, long, short |
| Minotaur | 3 hides | horns normal, long, short |
| Merfolk | 6 scale colours | fins normal, long, short |
| Lycan | 9 furs for the night | |
| Demons | | horns none, curved, swept |

Children of Beastkind inherit the coat. A borrowed face borrows the coat too. Gribble's rabbit and fox bottles still work on everybody, but a body with animal, dragon or demon parts of its own **keeps only its own** (`Coat.keeps`); elves and vampires keep their ears. Coats use Minecraft's own animal textures and tints, no new art.

## Genes

`Gene` lists them: 11 for hair, 9 for eyes, 8 for skin. They are only to look at. Chance for each of the three parts: Common 15% (skin only), Rare 18%, Epic 8%, Unique 4%, Legendary 2%, Mythic 0.8%, Transcendent 0.2%. From Epic up most of them glow in the dark. One in four people of the cities rolled for genes too. `Gene.child` mixes two parents: each part comes from a parent who has one two times in three, or is rolled anew.

Pixels are painted by `Wardrobe`: grey layers from `textures/entity/citizen`, coloured, with the genes on top. A new gene goes at the **end of its part** in `Gene` and gets a case in `Wardrobe`.

## Traits

`Trait` lists them with their numbers. They are small on purpose: race and abilities give the power.

## Saved as

Attachment `eternia:self` (synced, kept through death), cleared when a soul starts again (`PlayerPoints.reincarnate`). Ornaments, coat and shape are in the journal key `appearance`, with the birth they were chosen for in `appearanceOf`.

# Families

Asked for by GOD, 2 Jan 2027: "players can have children that are actually compatible and has stats and can grow up and do its own things [...] or maybe you can even play as your kid if you perm die or something or rp die". Every number, name and line below is Claude's draft. All commands also have buttons: Codex > **Roleplay**, or `/family`.

## Getting married

- **Somebody of a city.** Only grown-ups without a family of their own, and nobody with a part in the story. From *friend* on they go for **a walk once a day**: a joke, a kind word, your adventures, or silence. Each temper loves one of them and dislikes another (`FamilyTalk.TASTE`). **Three good walks**, *dear friend*, and a ring (**1 gold ingot, 1 diamond**): "Will you marry me?" They leave the city and come with you; a new person takes their place.
- **Somebody of a village.** Every grown-up villager, in the same way: **sneak and right-click** to talk. They bring their race, scores, looks and genes with them, and **leave their trade**; their bed and work place are free for the next one.
- **Another player.** `/family propose <player>` within 24 blocks, with a ring. They answer with a button.
- `/family part` ends it. Children stay family of both.

## Children

Ask your spouse, or press *Have a child*. Two players both have to agree. A raven brings the child about **10 minutes** later. One at a time, and at most **6** who are not grown up. A **healer** of a city can also give a child without family a home; no spouse is needed.

What a child gets (`Kin.born`):

| | From |
|---|---|
| Race | one parent, with a half-dragon's element or a demon's kind. An elf and a halfling can also have a human |
| Face | each feature from one of the two |
| Genes | each part from a parent who has one two times in three, otherwise rolled |
| Traits | one from each parent, three times in four; otherwise a new one |
| Six scores | each from one of the two, up to 2 better or worse, 3 to 18 |
| Temper | one parent's, one time in three |

They grow only while a player of their family is online: baby, **toddler** after 1 Minecraft day, **child** 3, **teenager** 7, **grown up** 10 (3 hours 20 minutes). From child on you can **teach them once a day**: one score goes up by 1, to at most 20.

## What they do

Talk to them. Everybody can follow, wait, or live somewhere ("This is your home"). From teenager on:

- **Come with me**: fights beside you with what you put in their hand. Damage is 2 + the weapon + Strength modifier, 70% for teenagers; health 20 + 2 for each point of the Constitution modifier. Whoever falls gets up again after 2 minutes. **Nobody of a family dies**, and children cannot be hurt at all. They leave creepers alone.
- **Work around the house** (within 12 blocks of their home; they stop only when they are *miserable*):
  - **Chop wood**: fells whole trees and plants new ones. A tree has leaves that grew by themselves and touches nothing that was built, so houses are safe (`Chores.tree`). Never inside a city.
  - **Go fishing**: one catch every 40 seconds from still water, from Minecraft's own fishing table.
  - **Cook for us**: takes raw food from a chest or barrel within 3 blocks of a furnace, smoker or lit campfire, cooks one thing every 8 seconds without fuel, and puts it back.
- **Look after the fields**: cuts ripe crops within 12 blocks of home and sows again. Ask for the harvest.
- **Guard the house**: fights monsters within 14 blocks.
- **Go on a journey**: 10 minutes, then a **d20 plus a score**: gather (Wisdom), hunt (Dexterity), dig (Intelligence), adventure (Charisma). A 1 brings nothing and a limp, a 20 an uncommon satchel.
- **Live your own life** (grown-ups): they move out, write letters with a small present every one and a half days, may marry, and have up to three children. All of them can be called for a visit.

## Showing that you care, and moods

*Show that you care*: a **hug**, a **kiss** (only the one you married), a **flower** or **food** from your hand, and for small children a guessing game (*Which hand is it in?*). Each counts once a day.

Everybody has a **mood** from 0 to 100: miserable, sad, fine, happy, overjoyed. Every Minecraft day something small happens to them ("a goose looked at me") and the mood drifts back towards the middle (`Mood.day`). Hugs and the rest add 7 to 9, a lesson 4, a fight they lose takes 12. Children who are not talked to for more than 3 days miss you.

- On a journey the mood counts on the **d20**: miserable -2, sad -1, happy +1, overjoyed +2.
- Who is happy and **50% close** to you has a small present for you now and then.

## Twins and the family tree

One raven in 12 brings **twins**; one pair in three looks the same. Codex > Roleplay > **Family tree** shows everybody related to you, the dead and the in-laws included (up to 90). `family.Tree` decides who stands where, `codex.TreeView` draws it.

## Playing on as your child

**Ordinary deaths stay as they are.** Only when a character is gone for good does a child take over: the Final Draught, `/family end` (asks twice), an admin's `/family admin end <player>`, or any death while the server is set to `/family admin mortal on` (**off** by default). Without a child who is at least a *child*, a new soul starts from nothing, as before.

The heir is the one you chose (*Make heir*), or else the eldest child, then grandchildren. The years pass until the heir is grown up, for the whole family. **Kept:** everything carried, the ender chest, money, bodies that still wait somewhere, and the parent's gift if it can still be had. **New:** face, name, race, traits and genes of the child, and up to 4 trained ranks for each score's modifier (Strength: melee, Dexterity: speed, Constitution: guard, Intelligence: mining, Wisdom: perception, Charisma: stability). **Lost:** levels, skills, Tao, Guild rank and everything else a new soul loses. They wake up at their home.

## For developers

`Kin` is the saved list of everybody (`eternia:families`), players included; `Kin.me(p)` is a player's entry. `Bodies` keeps one `Citizen` for everybody who should be somewhere, and makes missing ones again; a citizen with a `kin()` number gets its orders there through `folk.Relatives`, the only door between the two packages. `Work` is farming, journeys and a life of their own; `Heirs` is the last death; `FamilyNet` and `codex.FamilyPanel` are the page. `Folks.dress` gives a place a new person once the old one has married (`Kin.left`).

Testing: playtest menu > Me > *Give me a family*, *My children are 1 day older*; `/family admin age <days>`, `/family admin twins`, `/family admin hurry` (raven and journeys come at once). `FAMILY_ONLY=1 ./gradlew runServer -Psmoke` ("characters OK", "families OK").
