# Eternia abilities: canon rules

Source: GOD/Noxys (23 Dec 2026), with Aristotle's ability standard. This is the reference for rebuilding the ability packages.

## Terms
- **Skill:** any move, technique or thing someone can do.
- **Ability (package):** a bundle of skills that Systemus implants: a framework that teaches someone how to use a power. It is not a hard limit. A person who works out something new within their ability can gain it as a new skill under that ability.
- **Intrinsic (racial) skills** come from race or a special body:
  - *Dragon Physiology:* dragon eye, dragon claw, dragon wings, dragon breath, and more.
  - *Demon Physiology:* demons are made of energy. They can materialize and dematerialize like ghosts, and they have a lot of mana and fine control over it. Mana is also their life: at 0 mana they lose health very fast and then die. Humans and dragons only become exhausted.
- **Soul abilities** come from a person's Word. Systemus hides the true soul ability and gives her own version of it instead, so the person can practise without killing themselves or others.
- **Universal (common) skills** can be learned by anyone who is taught or works them out, such as climbing trees fast, tightrope walking or squeezing through gaps. Some people are limited by their bodies: a big person can learn to squeeze through gaps but still can't fit.
- **Gaining another ability package** is very rare. It must come from an outside source, such as an item, a companion, or Systemus herself for a special reason. Normally a person has their intrinsic or racial skills plus one ability.
- **This verse's humans** made a wish for powers that help everyday life, so every human gets one extra random skill or ability, of random rarity and category, which must benefit them. Dark's wish for a fun, goofy world allows silly ones, like Quick Getaway.

## Rarity ladder (low to high)
Common (universal skills only) < Rare < Epic < Unique < Legendary < Mythic < Transcendent.
Rarity sets how many skills an ability includes and how potent they are.

## The standard for every ability (Aristotle)
Each ability has these parts:
- name;
- **Authority** (what aspect of existence it touches);
- **Classification**;
- **Sub-skills** (what the player actively does);
- **Mechanics** (the unique rules it runs on);
- **Passive effects**;
- **Downsides**;
- **Limitations** (what it fundamentally cannot do);
- **Evolution** (how its Authority can develop).

Every ability should feel like a whole supernatural power with its own rules. For example:
- a fire ability might build up body heat;
- a regeneration ability might use up nutrients;
- a duplication ability might divide consciousness.

Abilities use Eternia's resources (Tao, Mana, Stamina, Systemus) together with their own mechanic.

## Mythic tier: strain and malfunctions
Mythic abilities are powerful, and their drawbacks match. GOD/Noxys's three examples from the D&D campaign are Zero's Déjà Vu (Time), Aion's Personal Space (Space) and Na'Var's BULLSHIT (Reality). Each runs on four parts:
- **Charges:** limited uses, refilled by a long rest.
- **A strain meter from 0 to 10:** Temporal Instability, Spatial Displacement or Reality Rejection. Each use adds to it, and then a d20 is rolled against the meter. Backlash odds are 5% at 0–2, 15% at 3–4, 25% at 5–6, 40% at 7–8, 60% at 9 and 100% at 10. When backlash happens, roll on a 20-entry **malfunction table**:
  - results 1–18 are comedic or harmful effects in the Authority's theme;
  - 19 recovers a charge with a catch;
  - 20 is the jackpot that recovers charges and resets the meter.
- **Overclocking:** you can keep using the ability with no charges left. Each missing charge costs health and adds +2 strain, and the malfunction is guaranteed.
- **Ranks:** starting skills are open from the beginning, and advanced skills unlock at higher ranks.

The D&D versions are balanced around 5.5e class features. In the mod we control the scaling directly.

*In the mod: `eternia.mythic` runs all three (see the changelog entry "Mythic ability engine"). Distances, durations and rank thresholds there are provisional.*

### Zero: Déjà Vu (Time, Existence, Systemus)
- **Sub-skills:**
  - *Déjà Vu:* anticipate an attack and change its outcome.
  - *Do That Again:* force a target to repeat its last action.
  - *Give Me a Second:* speed up your own time.
  - *Undo:* reverse a recent event or injury.
- **Passives:** faster reactions, awareness of danger, resistance to surprise, occasional foresight.
- **Downsides:** sudden ageing or de-ageing, freezing or buffering, experiencing events out of order, echoes, and harm from overuse.

### Aion: Personal Space (Space, Existence, Systemus; previous ability Escape)
- **Sub-skills:**
  - *Quick Getaway:* a burst of speed that leaves a smoke double behind.
  - *Personal Space:* push away anything that comes close.
  - *Physics Is Optional:* short teleport.
  - *Get Over Here:* pull a creature or object to you.
  - *Pocket Dimension:* small extra-dimensional storage.
- **Mechanics:** spatial compression and expansion, and storage limited by volume and weight.
- **Passives:** precise sense of distance, and detecting spatial oddities and hidden rooms.
- **Downsides:** disorientation, misjudged distances, malfunctions, and less precision as displacement builds.

### Na'Var: BULLSHIT (Reality, Existence, Systemus)
- **Sub-skills:**
  - *Calling Bullshit:* reject an outcome and force a reroll.
  - *Trust Me Bro:* make a small false claim about an object true for a while.
  - *Plot Armour:* shrug off damage with an absurd explanation.
  - *Manifestation:* make imagined things temporarily real.
- **Mechanics:** literal interpretation of wording. Manifestations depend on their creator, they vanish when the creator dies, and their consequences remain.
- **Passives:** seeing through lies and illusions.
- **Limitations:** cannot create genuine souls, and cannot rewrite history.
- **Downsides:** malfunctions, unintended interpretations, and mental strain from overuse.

## Builds (GOD/Noxys, 24 Dec 2026)
An ability's last word says what it does and how high it stands. Which build is best depends on playstyle.

| Rank | Making | Controlling | Storing |
| --- | --- | --- | --- |
| Lower (Rare, Epic) | **Emission** | **Control** | |
| Middle (Epic, Unique) | | | **Living battery** |
| Higher (Unique) | **Generation** | **Manipulation** | |
| Evolved (Legendary) | **Embodiment** | **Lordship** | **Vessel** |

*The exact rarities in brackets are provisional.* Examples: Jinrui generated light, Julius manipulated time, and Ketsu was a physical battery.

**Nobody makes and stores the same thing.** That would be endless power, saved up in downtime for one attack. A generator may fill a teammate's battery only if the energies are compatible: fire can't fill an ice battery.

**Levels and evolving.** Abilities go from level 1 to 100 and open new skills at milestones. At 100 an ability can evolve one rank up, closer to its Word. It stays the same ability: its skills remain, its level starts again, and an Embodiment, Lordship or Vessel gains one passive from the Word. Every ability also gives small buffs from the start ([ABILITY_BUFFS.md](../ABILITY_BUFFS.md)). Making and storing stay apart at every rank.

**Energy Absorption** takes in the ambient energies a soul is compatible with. Some souls keep different energies apart; others have one tank where they mix. The same ability can behave differently in two people.

Healing, senses, body powers and curses are skills, not abilities: nobody is born with one from the creation roll, and they stop at level 100. Only abilities evolve; a rare skill may be an exception, but none is yet. The same skill can come from several abilities: healing, for example, from Flesh Control or Bio-Organic Manipulation. Some Words offer several abilities and others only one. The list is `word_abilities.json`.

### Unique abilities with rules of their own
Rated Unique by GOD/Noxys (24 Dec 2026). The code is `eternia.unique`; the numbers are provisional.

| Ability | Word | Its one rule | Its price |
| --- | --- | --- | --- |
| **Heavyweight** | PULL | Weight can only be moved, never made or saved. | You feel every weight you hold, and it drops on you if you never let go. |
| **Lights Out** | HIDE | Strength follows the real darkness around you; darkness you spread doesn't count. | Bright light dazzles and hurts you afterwards. |
| **Group Project** | SPLIT | Bodies share one person's health and strength. | Slower recharge, and a dead body's share is gone until you sleep. |
| **Terms and Conditions** | BIND | Nothing works on anyone who hasn't agreed, and every term binds you too. | Breaking your own deal costs double and silences you. |

They evolve to Legendary as Weight Lordship, Darkness Lordship, **Me, Incorporated** and **See You in Court**. GOD/Noxys asked for a company and a court; the names are Claude's.

### Legendary abilities
Approved by GOD/Noxys (25 Dec 2026). The numbers are provisional.

| Ability | Word | Its one rule | Its price |
| --- | --- | --- | --- |
| **House Rules** | WARD | One claimed place obeys you, and its rules bind you too. | Weak away from home, and a broken front door ends the claim and stuns you. |
| **Not Today** | ENDURE | Death can be delayed, passed on or hurried, never removed. | Each delayed death costs a heart until you sleep, and it still lands if nobody takes it. |
| **Local Forecast** | THUNDER | Weather is moved from somewhere else, never made. | Useless under a roof or a clear sky, and it hits friends too. |
| **What Are the Odds** | BALANCE | Luck is taken from one and given to another; the total never changes. | Good luck is followed by as much bad luck. |

They evolve to Mythic as Territory, Death, Weather and Probability Lordship.

### Mythic and Transcendent abilities with rules of their own
Drafts by Claude (29 Dec 2026): names, rules and every number wait for GOD/Noxys. They replace eight of the hundred remixed paths at these two tiers. Weaknesses follow Superpower Wiki where it has the power (Power Absorption, Command Inducement, Severing, Negation, Ocean Manipulation, Stillness Manipulation).

A Unique changes a fight and a Legendary changes a place. A **Mythic breaks one rule of the fight for its holder**. A **Transcendent makes a rule that everyone nearby lives by, its holder too**.

| Ability | Tier | Word | Its one rule | Its price |
| --- | --- | --- | --- | --- |
| **Don't Mind If I Do** | Mythic | ABSORB | Strength, armour and life are borrowed from others. | Everything goes back, and what the dead lent is gone. |
| **Encore** | Mythic | ECHO | Any blow you landed can land again. | Nothing here hits on its own, and an echo is never echoed. |
| **Simon Says** | Mythic | GUIDE | A foe obeys your order. | One order at a time, never the same twice in a row. |
| **Snip Snip** | Mythic | SEVER | Ties can be cut: anger, help, trouble. | They grow back, and your own blow makes a foe remember you. |
| **Absolutely Not** | Transcendent | GUARD | What you refuse doesn't happen. | Nothing heals you for 5 seconds after each no. |
| **Even Stevens** | Transcendent | MEND | Health is shared out, never made. | Someone always pays, sometimes you, and it can't kill. |
| **The Floor Is Water** | Transcendent | BREATHE | Everyone here is under water. | Nothing to drown in water breathers and most undead; foes don't burn or fall there either. |
| **Red Light, Green Light** | Transcendent | STILL | Nobody moves without permission. | It counts for you too, and standing still is safe. |

More of them, with the same rule for the tiers: docs/NATIVE_LAWS_BATCH_2.md, docs/THIRD_LAWS.md, docs/FOURTH_NATIVE_LAWS.md, docs/CATACLYSMS.md and docs/LAST_LAWS.md.

They use Mana, not charges and strain: the Mythic engine is switched off together with Time, Space and Reality until those are redesigned.

## Character creation
A soul sees **three abilities in total**: one offer, then up to two rerolls, each showing one new ability. Each offer shows the ability's name and rarity.

The rarity is rolled first (GOD/Noxys, 24 Dec 2026): Common 1%, Rare 10%, Epic 25%, Unique 35%, Legendary 15%, Mythic 5%, Transcendent ("divine") 1%. Low rarities stay on the list so a roll looks better by comparison; Unique is really the most common. *These add up to 92; the mod gives the other 8 to Unique until told otherwise.*
