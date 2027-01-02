# A better race wheel — 2 Jan 2027

Author: Claude. Requested by GOD/Noxys: "making sure that wheel spin thing looks good". The look is Claude's, not confirmed.

- **The wheel looks like a real one:** a wooden rim with brass studs that light up, a gem in the middle, and a pointer that **clicks past every stud**.
- **While it spins**, the race under the pointer shows in **large letters**.
- **When it stops**, your race lights up, the others go dark, and **your new race pops up big**. A race with a 1 or 2% chance gets its own sound.
- **Skip:** a button for anyone who does not want to wait.
- **Room for more races:** the list stays readable with up to 16 on one wheel. The odds are still the real odds.

For developers: `creation/RaceWheel.java` draws it; the parts come from `Lineage.wheel`.

# Villagers are people — 2 Jan 2027

Author: Claude. Requested by GOD/Noxys: villagers should count as a race, with their own stats, Mana and Tao, and replace all other villagers that spawn. Numbers are Claude's, not confirmed. Details: [PEOPLE.md](PEOPLE.md).

- **No more Minecraft villagers:** everybody in every village **looks like a person**, dressed for their trade or their land. Travelling traders and **zombie villagers** too. Trading, jobs, raids and cures work as before.
- **Every villager has a race:** mostly human, some elves, halflings and beastkind. **Children take after their parents.**
- **Every villager has six scores, Mana, Stamina and Tao.** Ask **Tell me about yourself**, or use Soul Sight.
- **They use it:** clerics and clever villagers **heal the wounded with their Mana**, you included if you have a good name there.
- **You can marry somebody from a village.** They leave their trade and move in with you.

# Roleplay: moods, hugs, chores, twins and a family tree — 2 Jan 2027

Author: Claude. GOD/Noxys asked whether Roleplay has everything Minecraft Comes Alive has; these are the next parts of it. Names and numbers are Claude's, not confirmed. Details: [ROLEPLAY.md](ROLEPLAY.md).

- **Your family has moods.** Ask **How are you?** to hear why. Happy people roll better on journeys and sometimes have a present for you.
- **Show that you care:** hugs, kisses for your spouse, flowers, food, and a guessing game with small children.
- **New work for teenagers and grown-ups:** **chop wood** (they plant new trees and never touch a house), **go fishing**, and **cook** the raw food in a chest next to a fire.
- **Twins:** about one raven in twelve brings two.
- **Family tree:** in **Codex > Roleplay**, with parents, grandparents, grandchildren and everybody who married in.

# 3D swords, and a new look for forged swords — 2 Jan 2027

Author: Claude. Requested by GOD/Noxys: "Love the swords. Will it be compatible with our modular item system for forging? And we still need to make its 3d model".

- **The metal swords are 3D** in your hand, on the ground and in item frames: built out of **the same pixels as the drawing**, thin at the edge and thicker at the ridge, guard and grip, with **stronger contrast**. The inventory keeps the flat drawing.
- **Swords you forge have the new look too.** Blade, guard and grip are **separate parts**, so every metal goes with every guard and grip.
- **A solid blade** of Mythril, Adamantite, Star Metal or Nth Metal looks like the ready-made one, rainbow and gold light included. Guards of Star Metal and Nth Metal as well.
- Forged daggers, axes, pickaxes and warhammers still have the older look.

For developers: `tools/sword_models.py` makes the models, textures and item files. See [ART_STYLE.md](ART_STYLE.md).

# A rare server crash — 2 Jan 2027

Author: Claude. Seen once in the launch tests, details in [SERVER_SETUP.md](SERVER_SETUP.md).

- **A rare crash while land is being let go** can no longer stop a server or a world of your own. If something causes it again, the game goes on and the log says what it was.

# Even fights between the races — 2 Jan 2027

Author: Claude. The target and all numbers are Claude's, not confirmed by GOD. Details: [DRAGONKIND.md](DRAGONKIND.md) and [BEASTKIND.md](BEASTKIND.md), "How strong each birth is".

- **Dragonkind and Beastkind births now stay within about 25% of a human** in test fights with iron gear; only the rare 1% births may be stronger. The halfling (133%) stays as it is, because GOD called it perfect.
- **Softer:** drake (+1 heart instead of +4), half-dragon (12 hearts instead of 13, thinner scales), sea serpent, bearfolk (3 more hearts), minotaur, lizardfolk and basilisk.
- **What makes each one special stays:** the drake has the toughest hide of all, the bear the most hearts of Beastkind.

# Races that feel alive — 2 Jan 2027

Author: Claude. Requested by GOD/Noxys: "keep working on fleshing out the races", "get creative we can always change or remove it later". Ideas and numbers are Claude's, not confirmed. Details: [HUMANKIND.md](HUMANKIND.md), [BEASTKIND.md](BEASTKIND.md), [DRAGONKIND.md](DRAGONKIND.md), [PEOPLE.md](PEOPLE.md).

- **Every birth has a small thing only it can do:** a faerie dragon **rides on a friend's head**, a kobold **smells ore**, an elf **makes crops grow**, a werewolf **tames wolves with a touch**, a minotaur **always finds the way out**. Yours is in **Codex > Racial**.
- **People in the cities notice your race** and talk about it. One of them has **a small present for your kind, once a day**: ask "Anything for my kind?".
- **Charges, leaps and traps hit players far too hard.** They took **three times** the damage they should. Fixed.
- **Healing Light heals your friends** and no longer hurts them. Anyone who has just fought you is not a friend.
- **Borrowed Face, Stone Gaze and the like now catch someone standing right in front of you.**
- **Fairer races:** drake and bearfolk a little softer, seer 1 heart tougher, a werewolf turns people half as often, and a rabbitfolk's kick no longer throws players across the map.

# Roleplay, and looks that fit your race — 2 Jan 2027

Author: Claude. Requested by GOD/Noxys: the characters and families part is now called **Roleplay**, and "a dog beastman equipping rabbit ears or something makes no sense to me". The lists are Claude's, not confirmed. Details: [ROLEPLAY.md](ROLEPLAY.md).

- **Roleplay** has its own page: **Codex > Roleplay**, or **/roleplay**. Your looks, spouse and children are there.
- **Dragons and Beastkind can change how they look:** **/mirror > Race**. Dragons pick a shade for their scales and the length of their horns. Beastkind pick their fur, feathers or scales and the shape of their ears, horns or fins.
- **Only parts of your own kind.** A wolf can't wear rabbit ears. Gribble's rabbit and fox bottles no longer add a second pair of ears or a second tail; their bonus stays.
- **Children inherit** the fur of their Beastkind parent.

# Reply All: three bosses in a row — 2 Jan 2027

Author: Claude. Part of GOD's wish for lots of tough bosses with big rewards. This challenge is Claude's idea, not confirmed by GOD. How it works: [BOSSES.md](BOSSES.md), "Reply All".

- **Write `Everybody` on three Strongly Worded Letters:** three bosses come, **one after another**, each **stronger than the last**. They come angry, and there are only **10 seconds** between them.
- **Beat all three for a big prize:** points, God Coins and a better satchel, on top of what each boss pays. In full **once for every 20 levels**.
- **Choose how hard:** `Everybody 60` asks for a last boss near level 60.
- **If nobody is left to fight, it is over.** The next letter waits **an hour**.

# Bitten by the moon: lycans — 2 Jan 2027

Author: Claude. Claude's own idea while fleshing out the races for GOD, not confirmed. Details: [HUMANKIND.md](HUMANKIND.md), "Bitten: the lycan".

- **Angry wolves at night and werewolves in beast form can turn a human into a lycan.** Human by day, and **every night the beast comes out**: much stronger and faster, but gold hurts twice as much.
- **Cure:** a golden apple while you have Weakness.

# Beastkind, and nine ways to be human — 2 Jan 2027

Author: Claude. Requested by GOD: "anything animal should be beastkind", "humans need to still be human", "every race should have a passive and active ability". The lists and numbers are Claude's, not confirmed. Details: [BEASTKIND.md](BEASTKIND.md), [HUMANKIND.md](HUMANKIND.md).

- **Beastkind is a fourth body to pick:** werewolf, merfolk, catfolk, bearfolk, hawkfolk, foxfolk, rabbitfolk, minotaur. Each has its own look, strength, weakness and two skills.
- **Six new births for Humankind that look human:** dhampir, seer, aasimar, berserker, polymorph, nullborn.
- **Every race has something it always does and a skill of its own from the first minute**, on a key already. That includes elves, halflings, plain humans, demons, hydras, vampires, ghouls and skeletons.
- **Dragons grow by swallowing treasure:** sneak and use gems, gold or netherite in the air. **Five ranks**, each with more health, damage, armor and hotter breath.
- **Every other race has a higher form to reach:** hero, **dark elf**, nightblade, oracle, **saint**, warlord, doppelganger, magebane, **vampire lord**, alpha. The bar is in **Codex > Racial**.
- **Humanity's Wish is really random now:** every new human gets a different bonus skill, and can use it at once.

# New swords for four metals — 2 Jan 2027

Author: Claude. Requested by GOD, who picked the sword all of these are built on: "i want to use these swords as the basis for swords". Rules: [ART_STYLE.md](ART_STYLE.md).

- **The Mythril, Star Metal, Adamantite and Nth Metal swords have new art:** slim blades in **64×64**, the same in the bag and in the hand.
- **Star Metal** is iron with a **rainbow shine** that rolls along the blade.
- **Nth Metal** is black like tree bark, with **gold light** running from the handle to the tip.
- Swords you forge yourself at the anvil keep their old look for now.

# Bosses no longer fall out of the fight — 2 Jan 2027

Author: Claude. Found by a launch test that failed now and then.

- A boss that charges **over an edge with no ground below** (a deep ravine, or the End) **comes back** to where it last stood. Before, it fell until the fight was lost, and in the End it fell into the void.
- GitHub's launch check now goes red when a test of any boss fails.

# Nine ways to be born Dragonkind — 2 Jan 2027

Author: Claude. Requested by GOD: "i want to add more humankind races and dragon kind races". The list and numbers are Claude's, not confirmed. Details: [DRAGONKIND.md](DRAGONKIND.md).

- **Eight new births** beside the half-dragon: **drake, wyvern, sea serpent, kobold, faerie dragon**, and three that are **one in a hundred: hydra, lung, basilisk**. Each has its own body, strengths, weakness and look.
- **Seven new racial skills:** charge, venom tail, undertow, snare, vanish, storm and a stone gaze.
- **Switch off any race:** `/races off wyvern` takes it off the wheel, `/races on wyvern` brings it back.

# A race wheel, and wood on every creation page — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys.

- **Every White Room page** has the wood and parchment look of the gift page. On small windows a background and what it is good at share one line.
- **Race wheel:** picking a body asks "Are you sure?". **Confirm** spins a wheel with the real odds (unchanged), and what it lands on is your race. The server keeps it (journal key `chosenBody`): no other body can be picked after, also not by reconnecting. Dragonkind has one race, so it shows the result without a spin.
- **The free ability rerolls no longer roll the race again.** The paid race reroll does, and spins the wheel, in the White Room and in `/gifts`.
- **The First Lesson page is gone,** with its one scroll. New characters start with their background's scroll. Trying their three starting skills still earns another scroll.
- Launch test: "race wheel OK".

# Every visual fits the thing it comes from — 2 Jan 2027

Author: Claude. Requested by GOD, about a present standing in a pillar of lava: "this visual does not match the object at all, lets make sure all visuals make sense". Rules: [EFFECT_RULES.md](EFFECT_RULES.md).

- **Presents** float down in a **small warm glow** with sparkles and paper scraps. **No more pillar into the sky.** Opening one throws real **confetti and ribbons**, and so do other rewards and parties.
- **Beams and pillars are made of their element:** rays of light, running water, rushing air, dust, lightning. Only **fire** looks like fire.
- **Boss warnings are clear:** a **ring that fills up** where a blow lands, and **arrows** along a charge. No more magic circles and explosions for a warning.
- **String, silk, bandages and the frog's tongue** look like cords, not lasers.
- **About 540 effects** of bosses, items, machines and unique abilities got the right element.
- **Skills:** shields that give "absorption health" are no longer green like healing, and thunder skills are lightning again.

# Plants stand in their planters — 2 Jan 2027

Author: Claude. Reported by GOD: "our planters arnt right the plants are floating".

- **Plants in limestone planters and ceramic flower boxes now stand on the earth** instead of floating above it. Plants that were already placed are right too.

# The people of the city move calmly — 2 Jan 2027

Author: Claude. Requested by GOD: "they wave there arms around when they talk for now reason".

- **People stand still when they talk.** Now and then one hand comes up a little, with a nod.
- **Only friends wave goodbye**, with a smaller wave. Strangers just say it.
- **No more swinging books, bread and fishing rods at the air.** Only smiths, farmers, gardeners, sweepers and butchers use their tools.

# Get married, have children, and play on as them — 2 Jan 2027

Author: Claude. Requested by GOD: "getting married and having kids", children who "has stats and can grow up and do its own things", and "play as your kid if you perm die". Names, lines and numbers are Claude's, not confirmed by GOD. Details: [ROLEPLAY.md](ROLEPLAY.md).

- **Marry somebody of a city or another player.** Friends first, then walks, then a ring: **1 gold ingot and 1 diamond**. Players: **/family propose**.
- **Children are really yours:** race, face, genes, traits and six D&D scores come from **both parents**. A raven brings them. No spouse? Ask a **healer** about adopting.
- **They grow up while you play:** baby, toddler, child, teenager, grown up in **10 Minecraft days**. Teach them one thing a day.
- **They do their own things:** farm, guard the house, **fight beside you**, go on journeys decided by a **d20**, or move out, write letters, marry and give you **grandchildren**.
- **Gone for good? Play on as your child,** with your things, your money and your gift. Ordinary deaths stay ordinary. Admins can make every death the last one: **/family admin mortal on**.
- New page in the Codex: **Family**.

# The bosses have staff now: eight henchmen — 2 Jan 2027

Author: Claude. Requested by GOD: lots of content around the bosses. The henchmen are Claude's idea, not confirmed by GOD. How they work: [BOSSES.md](BOSSES.md), "Henchmen".

- **Eight small guards** roam where bosses live: a Bouncer, a Paparazzo, a Roadie, a Lifeguard, an Ice Breaker, an Understudy, a Pit Boss and a Stage Hand. **Their name tag says whom they work for.**
- **Each has one trick,** and each trick teaches something: get behind it, look away, jump, keep moving.
- They leave **1 or 2 things their boss is made of**, and sometimes a **letter that calls that boss**.
- They are as strong as their boss asks for, and only those **near your level** turn up. They have a part of their own in the Codex.

# Make your own character, and be born with something rare — 2 Jan 2027

Author: Claude. Requested by GOD: "creating a character choosing what they look like and there clothes plus traits", mixed with the cosmetics races already had. Rolled genes with rarity were asked for by Ketsu and approved by GOD. Names, numbers and odds are Claude's, not confirmed by GOD. Details: [ROLEPLAY.md](ROLEPLAY.md).

- **The mirror** opens in the White Room before your wishes. Later: **/mirror** or Codex > **Appearance**. Face, hair, beard, height, 22 outfits in 12 colours, and a **name** that people call you. Your own Minecraft skin works too.
- **Two traits for life** out of 14, such as Swift, Lucky or Green thumb. Small bonuses, and your children will inherit them.
- **Genes nobody can choose:** two-coloured eyes, albinism, ember hair, eclipse eyes, skin like the night sky. **28 of them, Common to Transcendent**, and the rare ones **glow in the dark**. Two free rerolls, then 2 God Coins. People of the cities have them too.
- **Ribbons, circlet and horns** moved from their old page into the mirror. Ears, scales, wings and marks of your race grow on the look you choose.

# Read old messages, and a banner for Systemus — 2 Jan 2027

Author: Claude. Requested by GOD/Noxys. [MESSAGES.md](MESSAGES.md).

- **Press M to read old messages.** The last 300 are kept, newest first, also after you close the game. Click a sender on the left to see only theirs.
- **Systemus speaks in a banner** at the top of the screen, no longer in a small box with everything else. It stands below boss bars.

# A letter that calls a boss — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses that are worth fighting. The letter is Claude's idea, not confirmed by GOD. How it works: [BOSSES.md](BOSSES.md), "Calling a boss".

- **Strongly Worded Letter:** paper, feather, ink sac and a **diamond**. Right-click outside and **a boss near your level that you never beat** comes to you.
- **Choose your boss:** write its name on the letter at an **anvil**. It comes at any hour and in any weather.
- **One letter a day** for you and everyone near you. Beating the same boss again still pays **a third of the points and no coins**.
- Any **boss material** instead of the diamond makes **two** letters. Every boss page in the Codex and the guide's first boss quest tell about it.

# Dodging while swimming, and letters from the water — 2 Jan 2027

Author: Claude. GOD left the choices to Claude. Three scripted players fought bosses of the sea, the Nether and the End to the end: [BOSSES.md](BOSSES.md), "The ladder".

- **You can dodge in water.** **Left Alt** pushes a swimmer about three blocks, with **jump** up and with **sneak** down. Before, it did nothing there, though the sea bosses are made to be dodged and the death screen told you to.
- **A letter can be sent while swimming.** It asked for open sky with nothing but water overhead.
- **In a group the bar says who is meant.** The snail's slime, the shark's loan and the bride's chain told everybody "you". Now the bar names them, and whoever gets slimed or chained reads it on their own screen.
- **How long a boss takes is measured now,** not guessed: about two and a half minutes for three players in gear from bosses a few levels below.

# The top of the ladder: a pyramid in a pinstripe suit and the king of every storm, levels 96 and 100 — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each stronger than the last, with a special item and loot from each. Names, numbers and looks are Claude's, not confirmed by GOD. Everything about them: [BOSSES.md](BOSSES.md).

- **Pyramid Schemer** (level 96, near ruins by day). He recruits, and his recruits grow. **Knock them over, biggest first.**
- **Rain Supreme** (level 100, on land in a thunderstorm). **The strongest boss in the game.** He gives you a thundercloud of your own. **Lead its lightning to his copper rods.**
- **12 new items** and **two more sets of armour**, 8 pieces.

# Every creature is worth hunting — 2 Jan 2027

Author: Claude. Part of GOD's wish for lots of items and materials. Details: [HUNTING_AND_BOUNTIES.md](HUNTING_AND_BOUNTIES.md), "Field tools".

- **20 new materials.** Every creature of Eternia now drops **something of its own**, and so do the three mimics.
- **20 new things to craft,** one from each. A **Moss Bandage** heals you, **Grave Salt** makes the undead ignore you, a **Skipping Stone** lets you hop, a **Burr Magnet** pulls in what lies around, a **Supper Bell** calls your animals, and a **Grabby Tongue** does what you think.
- **Cheap, quick, and weaker than boss loot.** They don't work on bosses.
- **The tooltip tells you** who drops a material and what it makes.
- **Five new Guild deliveries** ask for them.

# A candle giant, a marble judge and a balloon that thinks it is a jester, levels 84 to 92 — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each stronger than the last, with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md).

- **Wax Lyrical** (level 84, near ruins at night). Four candles, and he blows them out. **Get all four lit at once.**
- **Statue of Limitations** (level 88, outside cities by day). He writes your blows down. **Stamp the file before time is up.**
- **Hot Air Buffoon** (level 92, open country on clear days). He floats out of reach. **Nail down his anchor.**
- **18 new items** and **three more sets of armour**, 12 pieces.

# A book dragon, a governess on strings and the prince of the moon, levels 72 to 80 — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each stronger than the last, with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md).

- **Paige Turner** (level 72, near ruins and dungeons). Pages as high as a house sweep over the field. **Run through the hole.**
- **Mary O'Nette** (level 76, outside cities). She shows you a dance. **Remember the steps and repeat them.**
- **Hare Apparent** (level 80, high country on clear nights). You are as light as on the moon. **Jump up and hit it.**
- **18 new items** and **three more sets of armour**, 12 pieces. Bookshelves, fishing rods and golden carrots can be made from what they drop.

# The four strongest bosses of sea and ice — 1 Jan 2027

Author: Claude. Requested by GOD: bosses that are tough and worth it. Everything about them: [BOSSES.md](BOSSES.md).

- **Crocodial, Never Late** (level 86). He ate a clock and can turn back time. **Stop at eleven, strike at twelve**.
- **The Mothership, Drawn to the Light** (level 90). A moth of ice. **Smash a lantern and run**.
- **The Unsinkable III, Third Time Lucky** (level 94). A shipwreck that walks. **Hit her cannonballs back at her**.
- **Proteus, All of the Above** (level 98). A crab, a shark and an eel. **Strike him as he changes back**.
- **28 new items and four sets of armour** (16 pieces).

# Bosses fought by three players at once — 2 Jan 2027

Author: Claude. GOD left the choices to Claude. Tried with three real players between level 1 and level 97.

- **Dying in a boss fight no longer costs you the prize.** When your friends win, you get your points, coins and satchel as you respawn.
- **When a friend is gone for 30 seconds, the boss gets weaker again,** so the others can still win.
- **A boss goes for those who fight it,** not for whoever walks past.
- **One boss for a group.** Before, every friend brought the next one as soon as the last was gone. There is now about one boss every 24 minutes, and an unbeaten one leaves after a day.
- **No more hiccups when a boss looks for its place.** That could stop the whole server for up to 1.7 seconds.
- **Messages wait while a boss fights you.** News of a city used to cover its life bar.
- **Everybody hears who beat a boss first,** not of every win. Statues are for first wins from level 35 on.
- "It has grown stronger" no longer shows when a boss kills you: bosses don't grow.

# A kobold, a door, a magnet, a candle and a lawyer — 2 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each stronger than the last. These five fill the gaps in the ladder of the caves, the Nether and the End. Everything about them: [BOSSES.md](BOSSES.md).

- **Minor Inconvenience, level 3** (caves). It can't stand light. **Place a torch beside it.**
- **Knock Knock, level 11** (caves). A door with very long arms. When it opens, **right-click to slam it**.
- **Magnetic Personality, level 23** (deep caves). You are **plus or minus**, and so is he. Hit a **switch** to change yours.
- **Lord Byrn, level 35** (the Nether). Before his big verse, **step into the wax** on the floor.
- **Loophole, level 55** (the End). Get the **blue hole** between you and his beam: it hits him instead.
- **30 new items** and **five more sets of armour**, 20 pieces.

# The last five bosses of the land, and the hardest — 1 Jan 2027

Author: Claude. Requested by GOD: bosses must be tough, each one stronger than the last, and worth it. Everything about them: [BOSSES.md](BOSSES.md).

- **Gnorman, the Lawn Ornament** (level 81, plains). He fishes for you. **On his hook, run the other way and pull him over.**
- **Hydrangea, the Cutting Garden** (level 85, flower forests). Cut a head and two grow back. **Burn the stump.**
- **Cat o' Nine Tales, the Sphinx** (level 89, deserts). She asks a riddle. **Hit the stone with the right answer.**
- **Headless Horace, the Night Rider** (level 93, forests by night). He throws his head. **Smash it.**
- **Terry Rasque, the Final Exam** (level 97, high badlands). Four plates, and **each breaks to another combat move**.
- **30 new items** and **five more sets of armour**, 20 pieces.

# What boss loot is good for (0.44) — 1 Jan 2027

Author: Claude. Requested by GOD: every boss drops loot of its own, and lots of it. Now that loot is worth something everywhere. Details: [BOSSES.md](BOSSES.md), "What the loot is good for".

- **Better ink.** 2 materials from bosses and Common ink make **Uncommon to Mythic Magic Ink**. The stronger the boss, the better the ink.
- **Forged weapons take a trophy:** up to **14% more damage**, and they **learn the trick of that boss's weapon**. Forged armor takes a material for **toughness**.
- **Burn it for a spell.** Hold a boss material in your **other hand**: your next scroll spell is **free** and up to **79% stronger**.
- **Wanted!** The Guild always has **a boss near your level** on its list, for **double pay**. It finds you faster while you hunt it.
- **Two new deliveries:** evidence of a boss, and a trophy for the museum.
- **The Trophy Hall,** a new building for your own settlement. **Hang up a trophy of every boss you beat.** Your people are happier, pay you for it, and **raiders stay away**.
- **Every boss item says what it is good for.**

# Ten more bosses of the land, the last five for the strong — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md).

- **Rollo, the Ball Boy** (badlands). A beetle who serves balls of clay. **Hit them back.**
- **Helia, Her Radiance** (sunflower plains). When she shines, **hide behind a hedge**.
- **Queen Beatrix, Her Buzzesty** (flower forests, meadows). Her swarm hunts you. **Lead it into her.**
- **Tollbert, the Bridge Troll** (birch and oak forests). He heals all the time, until you **burn him**. Emeralds help too.
- **Escargoliath, the Slow Doom** (swamps, old forests). He never stops. **Jump and hit his eyes.**
- **Basil, the Stone Stare** (stony peaks). **Don't look at him**, or look with your guard up.
- **Hill Billy, the Hill Giant** (windswept hills). He lifts a foot: **hit the other leg**.
- **Miss Placed, the Lost Cat** (dark forests by night). She isn't where you see her. **Follow her shadow.**
- **Barkimedes, the Old Wood** (old forests). A ring of thorns closes in. **Cut it** before you hit him.
- **Three's a Crowd, the Chimera** (savannas). Three heads, three breaths. **Hit the one that breathes in.**
- **60 new items** and **ten more sets of armour**, 40 pieces, each set with a trick for wearing all four.

# Five bosses for players well past diamond — 1 Jan 2027

Author: Claude. Requested by GOD: bosses must be tough and worth it. Everything about them: [BOSSES.md](BOSSES.md).

- **Old Beamer, the Lighthouse That Left**. His light burns. **Throw it back** with a shield or a sword.
- **Aurora & Boris, the Northern Lights**. Two foxes, one life. **Hit the one who shines**.
- **Woolworth, the Last Ice Age**. When the blizzard comes, **get behind a pillar of ice**.
- **Jormungarry, the World Serpent (Small World)**. He swims a ring round you. **Get out, or hit him from the inside**.
- **Kraig the Kraken**. Six arms. **Cut them off first**.
- **All five change at half their health**: new tricks and shorter warnings.
- **35 new items and five sets of armour** (20 pieces).

# A gold pig, a ghost train and four more — 2 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, tough ones, each with loot of its own. Everything about them: [BOSSES.md](BOSSES.md#bosses-of-the-deep).

- **Web Developer, level 75** (the deepest caves). A blind spider who feels your steps. **Sneak**, and your hits do more than double.
- **Head Count, level 83** (beside lava in the Nether). Count its heads and **hit it exactly that many times**. Wrong, and one more wakes up.
- **Simon Glares, level 91** (the End). He plays **Simon says**. Do what he says, but **only when Simon says so**.
- **Lost Train of Thought, level 47** (caves). A ghost train that runs you over three times. **Hit the signal** beside the track to stop it.
- **Piggy Bankrupt, level 59** (the Nether). A boar of solid gold. **Pick up 5 coins**, then hit it to crack it open.
- **White Dwarf, level 95** (the End). He turns **gravity off**. Hit him **6 times** before it comes back.
- **36 new items and six sets of armour** (24 pieces).

# Armour from the bosses of water and ice — 1 Jan 2027

Author: Claude. Requested by GOD: loot related to each boss. Every set: [BOSSES.md](BOSSES.md#armour-from-the-bosses-of-water-and-ice).

- **Fifteen armour sets, 60 pieces**, made from what the sea and ice bosses drop: a palm tree hat, a shark's jaw, a tutu, boxing gloves, a lobster chef's whites and ten more.
- **Wear all four pieces** of one set for its trick. Meltdown's brings you back from **one deadly blow every 5 minutes**. Thermidor's makes you **fireproof**. Finn's makes your **first hit 40% stronger**.

# Five more bosses of the land — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md).

- **Dandelion, the Mane Event** (savannas). A lion whose mane is a dandelion clock. He blows it off and it grows back, unless you **stomp his flowers**.
- **Hootenanny, the Night Owlbear** (taigas). When her eyes glow, **don't move**.
- **Bumbershoot, the Lonely Parasol** (cherry groves, meadows). Nothing gets through his front. **Get behind him**.
- **Madame Snapdragon, the Hungry Garden** (jungles). She swallows you. **Hit her from the inside**.
- **Maestro Morel, the Fungus Symphony** (dark forests, mushroom fields). **Hit on the beat**, and five in a row stun him.
- **30 new items**: a special one per boss, materials, trophies, five weapons with tricks of their own and five things to drink, throw or use.
- **Ten sets of armour**, one from each boss of the land: 40 pieces with hats, collars and shoulders you can see. **All four pieces** of a set give you its trick: straw that takes a hit for you, a frog's jump, spines that prick back, a hood that sees in the dark, and more.
- **Hayfever hits a little harder now, and Hogwash charges less often** when you keep your distance.

# Creature discovery and a Codex in two halves — 1 Jan 2027

Author: Claude. Requested by GOD: every mob and boss listed, "blacked out until the player discovers it", and a Codex that is "not just a list of things". How it works: [DISCOVERY.md](DISCOVERY.md).

- **Discovery** takes the place of the Bestiary. Every creature is a card with a **black shape** until you have met it: 225 of them.
- **Look at a creature from close by**, or beat it, and its page opens: a moving picture, health, damage, home, mood, how to beat it, and how many you have beaten.
- **Click a black shape** to read where to look for it.
- **Minecraft's own creatures have pages too**, 82 new ones, and so do the people of the cities, the Xenari, rune golems, Goldie and the Reaper.
- **The Codex has two tabs.** **Player**: Character, Racial, Skills, Spells, Soul Tree, Soul. **Library**: Guide, Discovery, World, Science.
- **New characters start with an empty Discovery page**, and a death keeps it.

# Bosses have levels, 1 to 100 — 1 Jan 2027

Author: Claude. Requested by GOD: bosses must be tough, each new one stronger, and worth it. Everything about it: [BOSSES.md](BOSSES.md#the-ladder).

- **Every boss has its own level.** Health goes from 320 to 12,000 and attack from 7 to 36. Higher ones also rest less.
- **Being far below a boss makes your hits weaker,** so diamond gear alone no longer beats most of them.
- **Winning pays points:** 23 to 320 Physical **and** Magika Points for a first win, 1 to 6 God Coins and a satchel up to Mythic. Later wins pay a third of the points.
- **You see the level over a calm boss,** in the message when it turns up and in the Codex, with how it compares to you.
- **Weapons and armour from a boss** are as good as its level. Some from low bosses were far too strong and do less now.
- **New command:** `/boss ladder`.

# Fourteen bosses of the deep — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md#bosses-of-the-deep).

- **Motherlode, the Walking Vein** (caves). A giant mole that wears ore. **Bring a pickaxe** and mine it.
- **Peekaboo, the Statue That Was Over There** (the deepest caves). It only moves **while you don't look**.
- **Hothead, the Boiling Toad** (volcanoes, and beside lava in caves). Hotter means weaker, but at 100% he **blows up**. Know when to stop.
- **Loan Shark** (the Nether). He borrows your health. **Hit him within 10 seconds** to get it back.
- **Déjà Vu, the Cat That Walked Past Twice** (the End). Everything it does **happens twice**.
- **Second Opinion** (crimson and warped forests). One ettin, **two heads that disagree**. Hurt **both halves evenly**.
- **Soul Mate** (soul sand valleys). She **chains you to her**, and your hits hurt you too. **Run** until the chain snaps.
- **Florence Nightshade** (lush caves). Her flowers ring one by one. **Hit them in the same order.**
- **Snailed It** (the End). A snail that **slimes your weapon**. Hit it with **something else** until yours is clean.
- **Hangover** (dripstone caves). A bat that hides **under the ceiling**. **Throw something** at it.
- **Smelvin** (beside lava, deep down). A smith who **makes a new weapon in the middle of the fight**. Hit him while he works.
- **Hot Potato** (basalt deltas). A **bomb that changes hands** with every hit. Don't be the one who has it.
- **Deadline** (Nether wastes). **Every hit costs time.** When the sand is out, **be 10 blocks away**.
- **Checkmate** (the End). She plays **chess**, and you stand on the board.
- **14 special items**, never used up: see ores through rock, hide from monsters, throw back the damage you took, borrow 6 hearts, go back 5 seconds, a head that watches your back, share your pain, heal your friends, send things to your Ender Chest, leap over houses, heat your weapon, pass on a bomb, put off damage, trade places with a foe.
- **70 more items**: materials, trophies, a pickaxe that digs up whole veins, 13 weapons, and 15 things to use or eat.
- **14 sets of armour**, one from each: 56 pieces with two tails, a shell full of swords, a top hat with a fin and more. Each set has **a trick for wearing all four pieces**.

# Five bosses of the land — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md). More are on the way.

- **Hayfever, the Scarecrow King** (plains). He hides among **straw men**. Find the one that moves.
- **Hogwash, the Truffle Baron** (forests). He eats and **grows**. Dodge his charge and he loses it all.
- **Kermudgeon, the Grump of the Bog** (swamps). Everything makes him grumpier. **Parry his tongue** and it ends in a knot.
- **Prickly Pete, the Desert Gunslinger** (deserts). Wait until his **flowers open**. In a duel, dodge when he says **DRAW**.
- **Old Wobbly, the Tower of Stones** (mountains). **Heavy strikes** knock stones out of him.
- **Each leaves a special item** that is never used up, for every player who fought: vanish, charge, a frog's tongue, a long shot, a stamp that throws foes into the air.
- **30 new items**: materials, trophies, five weapons and five things to eat or use, with recipes.
- They come by themselves, near you, from the second day on. A message tells you where. **Calm until you hit them.**

# Another five bosses of shores and ice — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md#bosses-of-water-and-ice).

- **Buster, the pufferfish** (warm oceans). Every blow pumps him up until he **bursts**. Be somewhere else.
- **Atoll, the island turtle** (beaches, jungles). **Right-click to climb on her back** and strike from there. **Sneak** to hold on.
- **Sir Tuskwell, the walrus knight** (snow, by day). **Sprint at him** when he charges and strike: he is the one who falls.
- **Thermidor, the lobster chef** (beaches, at night). He cooks while he fights. **Knock his pot over** and eat his dinner.
- **Plié, the swan** (cherry groves, meadows). Only blows **from her circle of light** count in full.
- **Each leaves a special item**: swell up and burst, island time, a charge, dinner for your side, a spotlight.
- **35 new items**, with recipes: a turtle shell for your back, a plumed helm, dancing slippers, five weapons, five things to throw or wave, and two meals.

# Five more bosses of water and ice — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md#bosses-of-water-and-ice).

- **Waddlesworth, the penguin emperor** (frozen seas). His guards slide at you. **Strike them back into him.**
- **Octavian, the octopus captain** (stony shores). He holds six things. **Parry** or strike **heavily** to disarm him.
- **Chip, the beaver** (rivers, taiga). He **builds walls** and fells them onto you. **Smash them**, or let him break them himself.
- **Meltdown, the snowman** (snow, at night). He comes apart into **three snowballs**. Smash all three.
- **Nightcap, the anglerfish** (deep oceans, at night). It turns the lights out. Strike **the light that flickers**.
- **Each leaves a special item**: sliding penguins, extra arms, a falling tree, your health back, a blinding flash.
- **34 new items**, with recipes: a tuxedo to swim in, a headlamp, a plunger that pulls you up walls, five weapons, ink, snow and light to throw, and three things to eat.

# Five bosses of water and ice — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md#bosses-of-water-and-ice).

- **Gulpepper, the Bottomless** (rivers). It **swallows you whole**. Hit it from the inside, or feed it something **nasty**.
- **Voltaire, the Shocking Truth** (oceans). It electrifies the **whole sea**. Jump on its **jelly pads** or stay in your **boat**.
- **Southpaw** (beaches). A shrimp who **boxes**. Watch the **glove that swells**.
- **Brrtha, the Cold Shoulder** (snowy forests). **Heavy strikes** crack her ice, and so does a wall.
- **Finn, Not a Dolphin** (ice plains). A shark that swims **through the ground**. **Step out of the circle** and it lies there.
- **Each leaves a special item** for every player who fought: a giant gulp, jumping lightning, a glove that hits twice, plates of ice, a dive under the ground.
- **30 new items**: materials, trophies, a fishing rod, skates, a scarf against the cold, a blizzard in a globe and more, with recipes.

# Five bosses of dungeons, cities and storms — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md).

- **The Pallbearer** (crypts). He buries the health you take and digs it up again. **Smash the graves.**
- **Copycat** (labyrinths). A statue that learns your last three moves. **Mix them** and it trips.
- **Deadbolt** (sealed vaults). A safe with legs. **Heavy strikes** open its four locks.
- **Coo d'État, the Pigeon King** (outside cities, by day). His pigeons take the blows. **Bring bread.**
- **Kettledrum** (thunderstorms). It drums first, then the ground shakes in the same beat. **Jump or dodge on the beat.**
- **30 new items**: five special ones that are never used up, five weapons, five things to use, and materials with recipes.
- The first three wait in **new** crypts, labyrinths and vaults, next to the treasure. The Crypt Keeper, the warden of the labyrinth and the two guards of the vault are gone.

# Three more: a rooster, a moth and a ram — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md).

- **Weathercock** (on top of ruined watchtowers). Lightning goes where his **arrow** points. **Run behind its feathers.**
- **Curfew** (outside cities, at night). A giant moth who eats lamplight. **Tap the lanterns** to keep them burning, and **look away** from her wings.
- **Cumulonimbaa** (high hills and mountains). A ram who wears a thundercloud. Her fallen wool is your **shelter**: don't smash it.
- **18 new items**: a gale you aim, a story that puts foes to sleep, a cloud that soaks up blows, three weapons, three things to use, and materials with recipes.
- The Weathercock waits on **new** watchtowers only.

# Three more: a bandit, a cow and a postman — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, each with a special item and loot of its own. Everything about them: [BOSSES.md](BOSSES.md).

- **The Raccoonteur** (bandit camps). He hides in one of **three barrels** and shuffles them. **Smash the right one.**
- **Moomentum** (dawn and dusk). A cow in a hurry: every spot you stand on **blows up 2 seconds later**. Keep moving, and never turn back.
- **Bill** (outside cities, in the rain). A pelican whose parcels explode. **Hit them back at him.**
- **18 new items**: trade places with a foe, leave exploding footsteps, send arrows home, three weapons, three things to use, and materials with recipes.
- The Raccoonteur takes the place of the vindicator in **new** bandit camps.

# Knightmare, a boss for players who have grown — 1 Jan 2027

Author: Claude. Requested by GOD: bosses must be tough, and each stronger than the last. **Level 48 of 100.** Everything about him: [BOSSES.md](BOSSES.md).

- **Knightmare** (hills and mountains, at night). A stone chess knight. The ground becomes a **chessboard**, and five times **one colour blows up**. **Stand on a square without a circle.**
- **6 new items**: a knight's jump over everything, a sword that hits harder while you are losing, and materials with recipes.
- **The first armour set from this group of bosses**: full hits do 12% more to foes with more health than you.

# Two more for strong players: a bat and a tornado — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, tough, and each stronger than the last. Everything about them: [BOSSES.md](BOSSES.md).

- **Ding Bat, level 52** (forests, at night). A blind bat who wears his church bell. He dives at whoever is **loudest**. **Ring a bell and get away from it**: he crashes into it.
- **Gustav, level 56** (open country, in the rain). A tornado with a monocle and a hen. When he takes a deep breath, **run into his eye and walk along inside it**.
- **12 new items**: a bell that calls monsters together and goes off, a storm that turns round you, a chair to hit people with, and more.
- **Two armour sets**: one lets you **see foes through walls while you sneak**, one makes **items and experience fly to you**.

# Three for veterans: a mummy, a painter and a bear made of stars — 1 Jan 2027

Author: Claude. Requested by GOD: a ton of bosses, tough, and each stronger than the last. Everything about them: [BOSSES.md](BOSSES.md).

- **Wrap Star, level 60** (deserts, at night). A mummy who is a rock star. He ties you to himself. **Run once all the way round him** and he is wrapped up in his own bandage.
- **Vincent van Gecko, level 64** (outside cities, by day). He is red, blue or yellow. **Step into the same paint as him**, or your blows do 65% less.
- **Ursa Minor Inconvenience, level 68** (open country, on clear nights). She lets stars fall. **Stand in the gold circle** when one lands. Catch four of five.
- **18 new items**: bandages that tie up your foes, a stripe of fire, frost or light, seven falling stars, three weapons, three things to use up, and materials that also make jukeboxes, paintings and end rods.
- **Three armour sets**: one makes **half of every blow come later**, one gives you **a tail to lose instead**, one lets **stars fall on your foes**.

# Eleven more armour sets: dungeons, cities and storms — 1 Jan 2027

Author: Claude. Requested by GOD: lots of items made from what bosses drop. All tricks: [BOSSES.md](BOSSES.md#armour-from-the-bosses-of-dungeons-cities-and-storms).

- **44 new pieces.** Every boss of this group now has a set, made from what it drops: a vault door, a cloud with horns, a pigeon's crown and cloak, a bandit's coat, a postman's cap and more.
- **All four pieces together do something of their own.** The vault door lets **no blow take more than 30%** of your health. The bandit's coat makes **monsters lose track of you**. The cow's horns make you **40% faster** once you have sprinted for 3 seconds.

# One way to fight, against anything — 1 Jan 2027

Author: Claude. Requested by GOD: no breath on top of Stamina and Mana, and no separate system for fights between players. Rules and numbers: [COMBAT_MECHANICS.md](COMBAT_MECHANICS.md#one-way-to-fight-whoever-the-foe-is).

- **Breath is gone.** Dodges, heavy strikes, blocks and rushed hits use the **Stamina** you already have. Skills cost only their own Stamina or Mana again.
- **Monsters, bosses and players: the same rules.** What you learn on a zombie works in a duel.
- **A hit that waits for your weapon is free.** Hammering the button empties your Stamina in about 20 clicks, whoever you hit.
- **Stamina comes back twice as fast,** 5% a second, once you stop rushing for a moment. A new player and a veteran can dodge equally often.
- **Hold the attack button for a heavy strike on monsters too,** without a quick hit going off first.
- **No monster takes more than about half your hearts at once,** unless it is far too strong for you. Nothing can hold you still for more than 1.5 seconds, and a dodge breaks you free.
- **The death screen tells you what beat you,** also when it was a monster, and what would have helped.
- The bar under the crosshair is gone. A small strip shows there only while you block or wind up a heavy strike.

# Statues of heroes — 1 Jan 2027

Author: Claude. Claude's own idea, not confirmed by GOD. Everything about it: [STATUES.md](STATUES.md).

- **Do something great and a city puts up a statue of you.** It wears **your own skin**, turned to stone. Defeat a dragon or a mythical beast, calm a volcano, grow a City, or be first to understand a late technology.
- **Every city has its own stone:** marble in Veyr, green bronze in Ordel, sandstone in Thessa, iron in Keldran, oak in Harth, slate in Serevan.
- **It waits under a sheet until the next morning.** Then the city unveils it. Later deeds are added to the plate.
- **Your own people carve you too** and hand you the statue, to place anywhere.
- **Lay a flower** at a hero's feet for a little luck. The hero hears of it.
- **/statues** shows where they stand. Operators can honour anybody, or turn all of it off with **/statues off**.

# Smaller messages — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys.

- **Messages take much less of your screen**, and only **two** show at once.
- Want them bigger? **Options > Eternia Visuals > Message Size**: Small, Medium or Large.

# The newest version, played by three new players — 1 Jan 2027

Author: Claude. GOD left the choices to Claude. Found by playing a new world with three players at once.

- **Garran has time for everybody.** While one player had a practice fight with him, nobody else could start or finish the first story.
- **The first story teaches the dodge,** and Garran offers practice at the end.
- **Fall in a quest's fight and your part still counts:** when the others win, you get the prize too.
- **No surprise bosses in quests.** The creatures of a story or quest are as strong as they were meant to be.
- **"You beat ..." only when you did.** If a monster kills your friend, you didn't win, and you can't loot them.
- **Hitting a friend by accident in a city** no longer takes your breath.
- **Races tell you your place:** 1st, 2nd or 3rd.
- **If you left a fight and lost,** the game no longer says your things are safe.
- New players who come in at the same second **stand side by side**, also in a brand-new world.

# Practise fighting: "Fight me!" — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys (the sparring partner is Claude's idea). Rules: [COMBAT_MECHANICS.md](COMBAT_MECHANICS.md#practising-alone-a-sparring-partner).

- **Talk to a trainer or a watch captain and say "Fight me!"** Garran's training yard in Veyr is the place to start.
- **First to 5 touches**, with the rules of real fights: breath, parry, dodge, heavy strikes. **Nobody gets hurt.**
- **You can see every move coming:** sword to the side is a quick hit, over the head a heavy strike, across the chest a guard.
- **Three levels.** The hardest fakes, dodges and strikes back. **Your first win of each gives a prize.**
- Lose, and they tell you **the one thing to do better**.

# Fair fights: no standing helpless — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys. Rules: [COMBAT_MECHANICS.md](COMBAT_MECHANICS.md#nobody-stands-helpless).

- **Paralysis from a player lasts 1.5 seconds at most**, and a **dodge breaks it**. Slowness stops at level 3.
- **A dodge in time slips curses too**, not only blows.
- **Relics, spell scrolls and dragon swords cost breath** in a fight, like any skill.
- **Skill explosions can't take you out in one burst** any more. Bombs still can.
- **Fights with several players work:** when one falls, the fight goes on with the rest.

# Ready-made treasure hunts and special items — 1 Jan 2027

Author: Claude, for GOD to use or change. Guide: [STORY_TOOLS.md](STORY_TOOLS.md).

- **8 treasure hunts and quests, ready to use:** press **I**, open **Stories** and click **Something ready-made**. 4 go wherever you stand, 4 belong to **Veyr**.
- **14 special items** with names, stories and powers, such as the **Feather of a Very Fast Goose**.
- **Nothing starts by itself.** Each one waits until you switch it on or invite players.

# Fights that need skill — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys. Rules and numbers: [COMBAT_MECHANICS.md](COMBAT_MECHANICS.md#fights-between-players).

- **Hammering the buttons loses fights.** Every hit, skill and dodge against a player costs breath. Run out, and you can't guard, dodge or use skills for 2 seconds.
- **Dodge (Left Alt):** for a moment nothing can hit you. Right on time, and your next hit is **half as strong again**.
- **Heavy strike (hold attack):** breaks any guard and knocks shields down. A quick hit stops it.
- **Fake it:** start a heavy strike, then guard instead.
- **No more one-burst kills:** nobody loses much more than half their health in 2 seconds.
- **The death screen tells you what beat you** and how to do better next time.
- **Messages wait until the fight is over**, so nothing covers your opponent.
- **Leaving in the middle of a fight counts as losing it.** A lost connection does not.
- **No more waiting at somebody's bed:** 10 safe seconds after a player killed you.

# Ready for a server — 1 Jan 2027

Author: Claude. GOD left the choices to Claude. Found with 30 test players on a real server. Guide: [SERVER_SETUP.md](SERVER_SETUP.md).

- **A new setup guide** for people who never ran a server.
- **The six cities of a new world are ready in 2 to 5 minutes**, without freezing the server. The window of the server says when players can join.
- **Nobody is kicked for flying** any more, whatever the server's settings say.
- **Doors, chests and beds near the middle of Veyr** work for every player, not only for the admin.
- **Freezes of up to one second** when someone reached new land are gone.
- **A busy server helps itself:** when it falls behind, fewer wild creatures appear until it runs well again.

# A first story for new players: A Light to Carry — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys. [STORY.md](STORY.md).

- **New players start with a short story** that shows them around Veyr, about 10 minutes. Nobody leaves the city without a light, so you make your own lantern. Each of the **10 steps teaches one thing**: armour, your power, healing, what happens when you die, the smith, Guild quests.
- **Homelight, the reward:** hold it up for 5 seconds and it **brings you home to Veyr**, once a day. You never lose it when you die, and it keeps the cold away. Not in a dead zone, and not while something bites you.
- At the end Garran asks what you want to do first, gives you a tip for it, and **leaves you to it**.
- It **replaces A Cold Morning** and the Ember Rose. The Empty Box in Ordel stays.
- **What to do next in a story** no longer waits behind other messages: it comes first, and only the newest one shows.

# Stories, hunts and messages with several players — 1 Jan 2027

Author: Claude. GOD left the choices to Claude. Found by playing them with three players at once.

- **Two treasure hunts at once** can both be dug up. Before, nobody could finish either one.
- **Only the first one wins** now really means one winner, also when two people fight side by side.
- **Invitations to a hunt or an event** show right away. They could come minutes late, after the hunt was over.
- **Messages no longer cover** the key tips or the big words in the middle of a small screen.
- When the staff take out a character you had to talk to, your quest **says so**, and no longer sends you to "?".
- New players arrive in Veyr **side by side**, not inside each other.

# Effects drawn like a cartoon — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- **Every spell effect is redrawn** in a hand-drawn style: clear shapes, a few flat colours and a **dark outline**. Flames curl, explosions are round billows, water has solid drops, lightning is sharp. They no longer look like photos.
- **Dragon breath of all 12 elements** has the same shape as before, but far finer art: strands in the fire, cracks in the ice, stones, bubbles, foam. Your own breath as a half-dragon too.
- **Shooting stars** have a brighter tail with drawn flames, and land with a blast, a shock wave and glowing cracks.
- Dragon breath now follows your **Eternia Visuals** settings: fewer loose flames on Low, and less light when you turn brightness down.

# Make your own stories and treasure hunts — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys. Guide: [STORY_TOOLS.md](STORY_TOOLS.md).

- **A new Stories page in the admin panel** (key I). No coding: buttons, and a box to write in.
- **Your own characters:** place them anywhere, dress them, write what they say and what players can ask them.
- **Your own quests:** talk, bring, fight, go and **find something hidden**, in any order, with coins, Guild points and items as a reward.
- **Treasure hunts:** stand on a spot, write a riddle, invite everyone. Players hear **warmer** and **colder**, and **the first one to dig it up wins**.
- **Special items:** give anything a name, a story, a shine and **powers**, and let a quest hand it out.
- Players: **/quest** lights the way, and the **Story** page in the Codex shows what you are doing.

# Spell effects in detailed pixel art — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys.

- **Spell effects are now pixel art**, drawn pixel by pixel with many shades instead of flat cartoon shapes.
- **Gravity** opens a black hole, **space** tears the sky open, **acid** pools and eats itself away, **darkness** burns as black fire, **light** bursts into fine rays, **sound** jumps like a loud note, **healing** climbs in ribbons and leaves, **poison** boils and bubbles.
- **Fire, water and earth** have new flames, splashes, dust and stone. Punches throw hard slivers of light and grit.
- **Ice, lightning and wind** keep their designs, now in the same pixels.
- **Dragon breath**, all 12 elements, and what you see when **you** breathe it. Eyes, moons and triangles are gone from the stream; torn scraps of the element fly in it instead.
- **Shooting stars**: pixel fire, finer flashes and real billows of smoke where they land.

# Messages that feel real — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys. Rules and how to add one: [MESSAGES.md](MESSAGES.md).

- **Messages are no longer lines in the chat.** They slide in at the side of the screen, each from somebody: a **sealed letter** from the Guild, a **herald** of the city, a **page of your story**, a voice **within you**, a person **with their face**.
- **11 senders**, each with their own frame, sound and way of talking. About **240 messages are rewritten**.
- **Great events** (a volcano wakes, winter falls) stand over the sky, without a frame.
- **Answer with a key:** **X** for the first button, **Shift + X** for the second. No need to open the chat.
- **Missed one?** Open the chat, every message is kept there.

# A side story in Ordel: The Empty Box — 1 Jan 2027

Author: Claude, before GOD has chosen it. [STORY.md](STORY.md).

- **Side stories** wait in other cities, apart from the main story. The first is in **Ordel**: a box that has been empty for thirty years starts to **rattle**. 7 steps, 1 fight, 1 choice.
- Look for the gold **!** over Rysa Fenn in the grain store, on the High Steps.
- **Barrow's Loaf:** one bite a day fills you right up, and it is never used up.
- The **Story** page shows side stories too, and its button picks which one the lights follow.

# A story to follow: A Cold Morning — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys. Rules and how to add to it: [STORY.md](STORY.md).

- **Chapter 1 of the main story.** Veyr never freezes. This morning, it did. It starts by itself in the city: **10 steps, 2 fights, 2 choices**, and a door that knocks back.
- **You always know where to go:** a gold **!** over the person, **/story** lights the way, and a new **Story** page in the Codex Guide keeps what happened.
- **Ember Rose:** frozen outside, burning inside. Hold it and the cold can't hurt you.
- **Play it together:** a beaten creature counts for everyone on the same step nearby.
- **People remember** what you did and what you chose.
- For admins: **/story admin next** and **/story admin reset**, for yourself or any player.

# Tools for running a server — 1 Jan 2027

Author: Claude. Requested by GOD/Noxys. The guide: [ADMIN.md](ADMIN.md).

- **Press I or type `/admin`** (operators only): one panel with players, reports, undo, events, settings and how the server is doing.
- **Undo griefing in one click:** the server remembers for 7 days who broke, burned or placed what, and who took things from which chest.
- **Give back lost things:** copies of every player make themselves, also just before they die.
- **Events:** call everyone together, five monster waves, a boss, a mythical beast, double points, presents. Everyone is brought back home afterwards.
- **Settings without files:** PvP, monsters, TNT, disasters, invited players only and more.
- Watch someone unseen, look in their bag, free them when stuck, freeze, mute, kick, ban.
- **For players:** `/report` and what is wrong. The staff sees it at once, or when they next join.

# Every element leaves something of its own — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- The round cloud that came with every spell in another colour is gone. **Only poison keeps its bubbles.**
- **Ice** leaves snowflakes, **water** curling waves, **lightning** jumping sparks, **earth** banks of dust, **wind** curls, **light** flares, **darkness** shadow flames, **sound** broken rings, **acid** dripping splats, **psychic** spirals, **gravity** ringed planets, **space** shards of sky, **healing** leaves, **punches** a hard white star, and **fire** its own dark smoke with embers.
- Dragon breath and shooting stars follow the same rule.

# Machines that smelt and craft for you — 1 Jan 2027

Author: Claude. The second part, before GOD has chosen it: [AUTOMATION.md](AUTOMATION.md).

- **Arc Furnace** (technology Computers): smelts anything a furnace does, **without fuel**. Up to **10 things a second** at 1 MW.
- **Assembler** (Computers): **use an item on its side and it keeps making that item**. Show it again for another recipe.
- Put a dropper on top and a barrel underneath. A **Blower brings each machine only what it needs**.
- Together with the Drill Rig, ore in the ground turns into finished things while you do something else.
- "Give me the mining machines" in the playtest menu now gives these too.

# Change the land, and the world remembers — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- **Land Shaper** (technology Garden Core): turns land into **meadow, forest, desert, marsh or snowfield**, raises **hills**, digs **lakes**, levels ground and **heals** what bombs and volcanoes left, fallout and Mana voids too. Up to 96 blocks wide. It uses up to **800 kW**, so the great power plants finally have work.
- **Weather Machine** (Fusion Reactor): warmer, colder, wetter or drier within **128 blocks**. It keeps drought and hard winters away from your city's farms. 300 kW.
- **Volcano Tap** (Atomic Reactor): up to **1.5 MW** out of a volcano, and it **stays asleep** while the tap runs.
- **Rite Stone:** the same with magic. It asks for **Mana, a gift and 3 spells you know**, and can lull a volcano. Friends can give Mana too.
- **The world remembers.** Every land you make gets a **name** that visitors see. Great deeds go into the **Chronicle** (type **/chronicle**): cities founded, raiders beaten, dragons and mythical beasts defeated, bombs, volcanoes calmed, late technologies learned first. **People talk about them** and recognise you.
- Builds, cities, lakes and dungeons are never changed. In someone's settlement only its own people can shape the land.
- For testing: buttons under World in the playtest menu (key U), such as "Forest here".

# An easier first camp and first raid — 31 Dec 2026

Author: Claude. GOD left the choices to Claude.

- **A new camp starts with 400 wood and 20 metal** instead of 220 and 10. That is all the metal its first four buildings need.
- **A Village is raided by 5 Pillagers** instead of 7 raiders with Vindicators. They break things half as fast, and at most 35 blocks instead of 70.
- Raids on Towns and Cities are as hard as before.

# Machines that mine and carry for you — 31 Dec 2026

Author: Claude. A first part, before GOD has chosen it. Everything about it and what may come next: [AUTOMATION.md](AUTOMATION.md).

- **Drill Rig** (technology Mana Batteries): brings up **every ore in 3 by 3 chunks** by itself and **leaves no holes**. Put a chest beside it and give it power: **more power, more ore**, up to 2 MW.
- When the ore is gone it goes on **below the bedrock, for ever**, for 10 times the power.
- **Blower and Air Tubes** (Arcane Refining): carry items between chests and machines and **sort them by themselves**. An **item frame** on a chest says what goes in it. They fill your **City Store** too.
- Your builds are safe, and nobody can drill in someone else's city. A **redstone signal** switches them off.
- For testing: "Give me the mining machines" under World in the playtest menu (key U).

# Dangers for your city, and what stops them — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- **Raiders, earthquakes and storms** come for a Village, Town or City. You get **3 minutes of warning**, and they only come while you or a friend are there. A drought or a hard winter now costs your farms too.
- **Every danger has an answer from science and one from magic:** Arc Tower or Ward Stone, Steadying Engine or Stone Circle, Glasshouse or Hearth Shrine. An engineer or a mage has to work there. Build both for the best protection.
- **Science needs research, magic needs spells you know.**
- New **Safety** page at the banner: what threatens you, what protects you, what is missing.
- **The city's book** remembers the great days, and people talk about them, even in Veyr.
- Broken blocks are mended by your builders. **Beating raiders pays coins** and makes everyone proud.
- For testing: raiders, earthquake and storm buttons under World in the playtest menu (key U).

# A new player's first day — 31 Dec 2026

Author: Claude. GOD left the choices to Claude.

- Played a new world from the White Room to a Village and its first raids, and fixed what got in the way.
- **Veyr no longer gives new players heatstroke.** The city keeps the cold out but never makes a warm place hotter.
- Heat and cold say what to do: "Too hot! Get into the shade or water, or take off your metal chestplate."
- A new skill tells you **its key**.
- **Place** puts the **Builder's Wand in your hand** and says what to do next. A lost wand comes back.
- **Builders that wait tell you what is missing**, and the city tells you when it can grow to the next stage.
- **Falling in a raid no longer counts as beating it.** The raiders went to sleep with the land, and you were paid for it. They now get away with a tenth of the store.
- No Awakened, Ascendant or Sovereign raiders come for a **Village**. One with five times the health could end a first raid in seconds.

# Fairer cities with more than one player — 31 Dec 2026

Author: Claude. GOD left the choices to Claude.

- Played with two real players: two founders, a friend, a stranger, raids and a claimed ruin.
- **Goods no longer multiply.** The Builder's Wand and copied plans took 1 wood for a log that gave 4 back, and 1 wood for a hay bale worth 9 food. The wand, copies and repairs now pay what a block is worth.
- **Strangers can't carry your city off.** What they break of a building drops nothing.
- **A friend can be removed while they are away** with `/settlement friend`.
- Giving up a city in the middle of a raid ends the raid. Its bar and its raiders used to stay.
- A bomb can't take the **City Banner** or the **City Store** away for good.

# Real artwork for spells — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys ("better artwork", "those flame textures look like a ps2 game").

- **Fire and explosions are animated now, picture by picture:** flames that lick and curl, fireballs that crack, cool down and turn to smoke.
- **Every element hits in its own way:** water splashes up, lightning forks, ice grows real crystals and throws shards, earth splits the ground and hurls rock, Darkness bursts in black smoke.
- **New magic circles**, finely drawn, with **the sign of the element** in the middle.
- New sword slashes, shock waves, beams, whirlpools and poison clouds. Effects no longer show their pixels up close, and clouds in the sky no longer show through an explosion.
- Damage and reach are the same as before. The settings under Options, Eternia Visuals still turn it all down.

# Pictures for 619 more skills — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- **619 skills have their own picture** instead of a star or a letter: the skills of 70 Words, the evolved forms, the element powers, the wishes, the named legends and the last spells. No two look alike.
- Words that had no icon show the picture of their first skill.
- They are shaded sculptures: `tools/skill_icons/icons.txt` says what each one is made of, `python3 tools/generate_skill_icons.py` draws them. Only Mythic and Transcendent abilities that are still remixes have no art yet.

# Serevan, the city in the mountain pass — 31 Dec 2026

Author: Claude, from Aristotle's Serevan lore. Requested by GOD/Noxys.

- **The sixth and last city.** An old wall closes a pass between two peaks, and behind it the city steps down the mountain in terraces. **Two dark towers and a lit window** over the gate: you can see it from far away.
- **Ride there:** the **wagoner** in Veyr or Ordel. **The first ride is free**, later ones cost 1 silver. **Every ride out of Serevan is free.** `/serevan` says where it is.
- **Walk on the wall:** the steps are behind the gate, left and right. The **High Walk** leads up to the beacon.
- **153 people live there**, 25 of them with a name and a story, with **28 new favours**. Find four missing blankets, settle the Winter Safeguard, or bring Kett some blue for the sky.
- **Need a bed?** The Open Refuge costs nothing.
- **74 new blocks to build with:** dark pass stone in three ages, slates with and without snow, painted beams, glowing windows, quilts, sleds, cairns, lamps and more.
- **Nobody rules Serevan**, and no player can. It is only built on land nobody has ever been to.

# Harth, the crossroads in the forest — 31 Dec 2026

Author: Claude, from Aristotle's Harth lore. Requested by GOD/Noxys.

- **A fifth city.** Three roads meet in the woods round a great **round hall with no doors**. Steep shingled roofs, winding lanes, a brook, a tree nursery, a sawmill and an orchard with beehives.
- **Ride there:** the **wagoner** in Ordel or Keldran, or the **broker** in Thessa's Foreign Row. **The first ride is free**, later ones cost 1 silver. **Every ride out of Harth is free.** `/harth` says where the city is.
- **148 people live there**, 23 of them with a name and a story, with **27 new favours**. Help settle the row about the Road Compact, find out about the missing wheel, or water a tree called Gerald.
- **New shops:** saddler, joiner, sawyer, forester, courier, beekeeper, charcoal burner and preserver. Travel coats and Waykeeper uniforms are new too.
- **58 new blocks to build with:** ash-framed plaster, wooden shingles, carved ash, road stones, wagon wheels, way lanterns, signs and more.
- **Nobody rules Harth**, and no player can. It is only built on land nobody has ever been to.

# Keldran, the forge city — 31 Dec 2026
- **A fourth city.** Keldran lies in a bowl in the hills: three terraces round a square with the Common Anvil, smoking chimneys, a mine at the top and snow on the ridge.
- **Ride there:** talk to the **wagoner** at Veyr's stables, by the south gate, who now goes to **Ordel and Keldran**. **The first ride is free**, later ones cost 1 silver. The way back is always free. `/keldran` says where the city is.
- **198 people live there**, 19 of them with a name and a story, with 29 new favours. Ask a miner for a story, bring Tilda something for Gerald, or carry a message for Tavren Underhill in Veyr.
- **New shops:** rivets and chain, boots, a sharpener, a foundry that buys raw ore, charcoal, copper, a carpenter, and Bramble's, where nothing is scrap until it has been checked twice.
- **72 new blocks to build with:** basalt, shale and clay tiles, framed plaster, shutters, miner's lamps, ore carts, forges and more. The mason and the carpenter sell them, or you craft them.
- Keldran is only built on land nobody has ever been to. A world with no fitting hills goes without.

# Brighter, flashier magic — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys ("huge flashy visuals").

- **Every spell and ability effect is much brighter and more colourful.** They were drawn with a dark, dirty rim since the move to Minecraft 26.3; now they are made of light.
- **Hits are big moments:** explosions, rays, shock rings, sparks and light on the ground, each in the colour of its element. Real flames, tall ice, lightning with branches, black smoke for Darkness.
- **Bolts fly almost twice as fast**, so the hit shows closer to when it does its damage. Damage and reach are the same as before.
- **New page: Options, Eternia Visuals.** Effects from Low to OVERDRIVE, brightness, colour, screen flashes, camera shake and view distance. **On a slow PC, press Slow PC.** Effects also ease off by themselves while the game runs slowly.
- Not changed: dragon breath, shooting stars, weather, blocks and items.

# Your own city: the settlers' camp — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- **Craft a City Banner** (2 gold ingots, 3 wool, a book, a log) and plant it on open, flat ground. **Four settlers** walk in, put up a City Store and two tents, and start gathering.
- **They do the work.** They bring wood, stone, food and metal to the City Store and build block by block. You pick what and where with the **Builder's Wand**. It also fills walls and floors from the store, and copies something you built yourself.
- **Camp, Village, Town, City:** 16 buildings, drawn in the wood and stone of six kinds of land, with trodden paths between them. Up to 36 people, each with a bed, a job and things to say.
- **Trade Post:** order wood, stone, food and metal **from Veyr for coins**, and sell what you have too much of. It arrives at once.
- **Mood:** food, beds, an inn, a garden. **Damage is mended by your builders.** With no food or no repairs people leave, and an empty city becomes a **ruin** that anyone can claim.
- **Time only counts while you or a friend are playing.** `/settlement` opens the page; `/settlement name` and `/settlement friend` do what they say.
- Two new steps in the guide. For testing: six buttons under World in the playtest menu (key U).

# Veyr stays an NPC city — 31 Dec 2026

Author: Claude. Decided by GOD/Noxys: running a city or a house would be boring admin work.

- **No player can rule Veyr any more.** Elections, `/crown`, the gold crown, petitions and feasts are gone. **King Ilyan rules.**
- **You keep everything else:** citizen, house ranks up to **Steward**, **Noble of Veyr**, Merit and rewards. No player can be Head of a house.
- The bonus from a ruler's two promises is gone too. Your own house's bonus stays.
- In worlds where a player ruled, Ilyan is back on the throne by himself.

# Thessa, the harbour city — 31 Dec 2026

Author: Claude, from Aristotle's Thessa lore. Requested by GOD/Noxys.

- **A third city stands by the sea**, 640 to 4,000 blocks from Veyr: tall painted houses on terraces, a long quay, ships at the piers, a shipyard, a glassworks and a striped lighthouse on the headland. **It always faces the water.**
- **Sail there:** talk to the harbour master at Ordel's quay. **The first crossing is free**, later ones cost 1 silver. The way back is always free. `/thessa` says where the city is.
- **163 people** live there, 23 of them with a story, and they have **24 favours** of their own. Sailors and signal keepers have new clothes.
- **57 new blocks:** chalk and painted brick, sailcloth, harbour lamps, cargo, ropes, nets, glass and more.
- Thessa is only built on land nobody has ever been to. A world with no fitting coast goes without.

# Pindrop, the giant of sculk and bone — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys, from their own reference pictures (used as an idea only).

- **A seventh Mythical Beast.** Pindrop comes at **night** to swamps, mangrove swamps and pale gardens. It has no eyes: **it strikes where it last heard you**. Sneak, or throw a snowball somewhere else.
- **The Hush:** when it has heard too much, all sound is gone for 8 seconds. **Do not make a noise**, or ring enough bells to deafen it.
- New items: **Inside Voice** (monsters do not notice you) and its heart, **Quiet, Please**.
- Fixed: the launch test of Moltilda's Floor Plan failed on some world seeds, because it burned a golem that had already died.

# Ordel, the second city — 31 Dec 2026

Author: Claude, from Aristotle's Ordel lore. Requested by GOD/Noxys.

- **A second city stands on a river**, 640 to 4,000 blocks from Veyr: red brick, slate roofs, painted timber, a bridge, a water mill, a market, a clinic and a college. It has no walls and no king.
- **Take the wagon** from Veyr's stables by the south gate. **The first ride is free**, later ones cost 1 silver. The ride back is always free. `/ordel` says where the city is.
- **177 people** live there, 22 of them with a story, and they have **25 favours** of their own.
- **46 new blocks:** river brick, slate roofs, half-timber, awnings, lanterns, crates and more.
- **Worlds that already exist get it too**, but only on land nobody has ever been to. Nothing players built or saw is changed. A world with no fitting land goes without.
- Townspeople, also in Veyr, no longer stand on counters and tables.

# Two players in the Den, the houses and the dungeons — 31 Dec 2026

Author: Claude. GOD left the choices to Claude.

- **Played with two real players:** Goldie's Den, coin-flip wagers, the Great Houses, the dungeon rune puzzle and the last 36 Mythic and Transcendent abilities.
- **Coins are safe:** dying, leaving, a server restart and a server crash in the middle of a heist neither lose nor double a coin. The bank is now saved whenever a player leaves, so a crash can't give back what was already taken out.
- **Pressing "Leave" twice** in the Dragon Heist no longer places a new bet.
- **Nobody can work out the next roll:** the Den, the upgrade wheel and coin flips roll with a random source that clients never see.
- **Dungeons open again** in worlds whose dungeon files name monsters that left the mod. A theme that names a missing monster uses the theme's own one, and problems are written to the server log.

# Elections: become ruler of Veyr — 31 Dec 2026

Author: Claude, from Aristotle's Veyr lore. Requested by GOD/Noxys.

- **Become ruler of Veyr, by vote.** With 300 Merit, talk to Vera Fairweather in the palace, promise two things and win more than half.
- **The whole city votes:** 158 people and every player who is a citizen, one vote each. Ask people for their vote and listen to what worries them, or win them over in a debate.
- **King Ilyan and Rhen Ashdown stand against you.** If Ilyan loses, he goes back to House Lantern. Being strong doesn't help.
- **A ruler's two promises help every citizen**, such as more crops or better forging. Nothing helps in a fight.
- **Ruling:** a petition to decide every day, feasts, your own title, and a gold crown on your head.
- `/crown` shows who rules and is the ballot box. It works alone (an election takes an hour of play) and on a server (24 hours).
- Rules, numbers and data: `docs/ELECTIONS.md`.

# Goldie's Den, the Gamble page of the shop — 31 Dec 2026

Author: Claude. GOD/Noxys planned gambling when asking for the shop: "players love gambling and gachas".

- **Three games in `/glory shop` > Gamble** (or `/glory gamble`): Critter Derby, Dragon Heist and Lucky Reels, for God Coins or ordinary coins earned in the game. Real creatures act in them.
- **Every chance is shown and is the one that is rolled.** 95 of every 100 coins come back in the long run, never more than 100.
- Admins set each game, the largest bets, or close the Den: `/glory gamble`. See `docs/GLORY_SHOP.md`.
- New test: `gambleTest`, part of `check`.

# Plain words for thirty top abilities — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys (important info in bold, easy to skim).

- **Thirty Mythic and Transcendent abilities say what they do in plain words**, the important part in bold, the numbers taken from the code. Before: "Duration: 10s before power scaling".
- When somebody opens one of these rings, everyone in it now reads **the rule they are standing in**, not only its name.
- Only texts changed: ids, numbers and rules are the same.

# Five sovereign city lore bibles — 31 Dec 2026

Author: Aristotle. Requested by GOD/Noxys, Round 6 writing-only milestone.

- Ordel, Thessa, Keldran, Harth and Serevan now have distinct full lore bibles in `docs/lore/`: civic institutions, present leaders, history, people, economies, food, culture, architecture, and opening conflicts with choices rather than scripted outcomes.
- `docs/lore/REGIONAL_CITIES.md` links them to Veyr's existing 72 AF chronology, eight trade links, populations, visitor identities and future build order; no new road or allegiances were assumed.
- These are reviewable authored consequences of the original regional simulation, not a second numeric simulation or an authorization to build cities or implement politics.
- Validation: local cross-document links, six-city population total, document structure, chronology/route continuity and `git diff --check`. No gameplay files changed.

# The last 24 mixed abilities have skills of their own — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- **All 100 Mythic and Transcendent abilities now have five skills of their own, with icons.** The last 24: Rhythm Thief, Total Interference, Voiceless Dominion, Deafening Silence, Truth Bearer, Veil of Lies Broken, Scales of Judgment, Equilibrium, One Mind, Single Point, Silent Advance, Wind of Relief, Inviolable Threshold, Hallowed Ground, Unbroken Legion, Eternal Bastion, Wandering Haven, Mountain Sanctuary, Impact Sanctuary, Weightless World, Wellspring, Return to Grace, Breath of Peace and Bountiful Harvest.
- They reach into ores, mimics, traps, forging, crops, food, exhaustion and skills themselves. Table: docs/LAST_LAWS.md.
- **Playing together:** a player you aren't fighting counts as a friend for the rings of these 36, on a team or not. A duel or a blow in the last 30 seconds makes you rivals; group healing of all top abilities then skips them.
- Whoever had one of them keeps the ability, gets the new skills on their keys and is told once. Numbers provisional; not hand-played, not tried with two real players.

# Twelve more top abilities with skills of their own — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- Twelve Mythic and Transcendent abilities that were mixes of older skills have five skills of their own, with 72 icons: Fun Size, Event Horizon, Rise and Shine, Supernova, Rust in Peace, Sea of Acid, Fault Line, Tag You're It, Inevitable Hunt, Meteor Step, Unstoppable Force and Living Forge. 24 mixes are left.
- They reach into other systems: gear repair and gear souls, smelting, mining, monster parts, spawning, the sun. Table: docs/LAST_LAWS.md.
- Whoever had one of them keeps the ability, gets the new skills on their keys and is told once. Numbers provisional; not hand-played.

# The rooms and streets of Veyr — 31 Dec 2026

Author: Claude, from Aristotle's palace and House Bastion samples. Requested by GOD/Noxys.

- **Every room in Veyr is furnished**, both floors: the palace, the eight Great Houses, every shop, every home, the inn and all public buildings. 70 rooms are drawn as small text floor plans.
- **Each Great House is its own place**: its own wall colours, floor, roof line, garden and hall. Its crest hangs on both sides of the front door, outside and inside.
- **The palace** has a throne hall with a woven Tower behind the thrones, a banquet hall, a council room, royal rooms and a gallery with labelled pieces.
- **Streets**: kerbs, banners on lamp posts, crates and pots, four signposts at the plaza, name boards on shops and public buildings.
- Noticeboards no longer hang in the air or over windows.
- **Cities that already stand keep their rooms.** A new world has the new ones, or an operator uses `/capital rebuild confirm`.

# New land no longer freezes the server, and fixes from two players — 31 Dec 2026

Author: Claude. GOD left the choices to Claude.

- **Travelling into new land no longer freezes everybody.** Seasons, weather and presents looked at land that was not made yet, and the server stood still until it was, for several seconds after a long teleport (8 in the worst case, on a busy test machine). They now skip it (`eternia.world.Loaded`).
- **Several players can talk to the same citizen.** Each has a page and a friendship of their own. A shop serves **one customer at a time**; the next one is asked to wait.
- **Healing and shields "for everyone near" leave out the player you are fighting:** your opponent in a duel, or someone you wounded who wounded you, both within 10 seconds.
- **The forged warhammer has its look back.** It was a purple block. It also fits the hand and the slot now.
- **Rune puzzle in dungeons:** only stepping onto a rune counts, so a friend who waits on one no longer resets the order.
- A demon can't wear a citizen of Veyr. The talk page shows a seated king whole and without the tool someone holds in front of their face.
- Tried with two real players: joining a Great House at the same moment, worlds from six older versions, rebuilding an old city, 46 Mythic and Transcendent abilities, a jackal pack, 65 creatures and forged armour. The full city takes about 20 of the 50 ms a tick may take.

# Moltilda, the lava salamander — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys, from their own reference pictures (used as an idea only).

- **A sixth Mythical Beast.** Moltilda lives in deserts and badlands and **swims through solid ground**. No block is changed.
- **Fire feeds her, cold stops her.** Ice, water, rain and even snowballs cool her until she sets solid and cannot move.
- **The Floor Is Lava:** when she is hot enough, it is. Stand on a block.
- New items: **Hot Take** and her heart, the **Floor Plan**.
- New effect for skills to use: lava that flows over the real ground and down its steps (`SpellFx.MOLTEN`).

# Encore, the phoenix — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys, from their own reference pictures (used as an idea only).

- **A fifth Mythical Beast.** Encore comes by itself, only at sunrise, over savannas, meadows and other sunny land. Same strength as the other four.
- **It dies four times.** Put its coals out in time and it wakes helpless. Fail, and it is reborn used to whatever hurt it most. The colour of its fire tells you what.
- **Showstopper:** the whole stage burns except in the spotlights. Get into one.
- New items: **Stage Plume** and its heart, **The Last Word**, which refuses death once.
- Beasts can now have an hour of their own (`Arrival.When`), and Ascension counts new beasts by itself.

# Citizens and Great Houses — 31 Dec 2026

Author: Claude, from Aristotle's Veyr lore. Requested by GOD/Noxys.

- **Become a citizen of Veyr:** do 3 favours in the city or reach Guild rank D, then swear the oath with Oswin Vale in the palace.
- **Join one of the eight Great Houses:** talk to its Head and do a first task. Three pieces of house work a day, plus everyday deeds that count by themselves.
- **Rise from Member to Fellow to Steward.** Each house helps with its own craft: more crops, ore, coins or monster parts, saved ink, faster plants, better forging, less heat and cold. Nothing helps in a fight.
- **Noble of Veyr** is an honour for great service, with friends to speak for you. It is not inherited and not a house rank.
- `/veyr`, or a click on a house crest, opens the house book.
- Joining is a choice. You can stay independent, leave a house and join another the next day.
- Voting and becoming king are not in the game yet. Rules, numbers and data: `docs/HOUSES.md`.

# Faster checks on GitHub — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys: "i want things to be added to the mod faster".

- The launch tests close the game when their tests are over, instead of waiting for a fixed time limit (`SMOKE_STOP`, set by `.github/smoke.sh`). A client that does not reach the end of its tour now fails; before, its last steps were sometimes cut off unnoticed.
- The client's tour runs in two halves at the same time, `smoke (client-1)` and `smoke (client-2)`. **A new check in `.github/smoke.sh` goes with the half that has its step** (the second half begins at step 94, which is `case 89` in `SmokeClient`). `smoke.sh client` still runs the whole tour.
- The launch tests start together with the build. A newer push to a branch cancels that branch's older run; runs on `main` are never cancelled.

# Every ability icon on a dark plate — 30 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- All 1,010 ability, skill and spell icons stand on the dark eight-sided plate of the evolved Lordship skills, with a rim in the icon's own colour. Skills without art get an empty plate in the colour of their fuel. Bare 16px glyphs are kept in tools/icon_glyphs; `python3 tools/icon_plates.py` makes the 20px game textures. The icon generators now write glyphs there. Skill list rows are 21px high.

# King Ilyan, the Great Houses and the court — 31 Dec 2026

Author: Claude, from Aristotle's Veyr lore. Requested by GOD/Noxys.

- **King Ilyan sits on the throne.** Walk up and talk to him: how he was elected, what his gift can do, what Rhen thinks of him.
- **Eight Great Houses** moved into the manors, each with its Head, its badge and its opinions. They are halls people join, not noble families.
- **41 named people** with their own look and lines: Rhen Ashdown, the court, envoys from the five other cities, old King Marek, and names for everyone behind an important counter. Sera, Garran, Oswin and all services stay as they were.
- **Ask them things**, and do **26 new favours** about the opening story. Guards show the way to every house and to whoever your message is for.
- Lines, city news and three new stories fit the new date: **72 years** after Avalon fell.
- Cities that already stand get their new people by themselves. Nothing is rebuilt.

# The people of Veyr — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys: "flesh out the npcs way way more".

- **172 people live in Veyr**, with human bodies, names, tempers, families, homes and jobs. They work, shop, sit in the inn, watch the theatre and go to bed. They talk to each other and notice who walks by.
- **A talk page** with a portrait and a friendship bar: chats, news, presents, favours that pay coins, and stories. Friends give discounts and satchels.
- **Useful services:** meals and beds, healing, mending, free daily lessons, guards who light the way, and the Crown's thanks for every Guild rank from D.
- **Twelve kinds of shops and the market stalls are staffed**, each with their own goods.
- **Every villager in the world** has a name and can be talked to: sneak and right-click.
- Rules, numbers and how to add people: `docs/PEOPLE.md`.

# Veyr rebuilt: walls, quarters, palace — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys: "the city needs walls and a better layout".

- **The city has real walls:** 10 blocks high with a walkway you can patrol, 34 towers with ladders, and three gates.
- **Every part has its own place:** shops and stalls in the **centre** round the tower, homes in the **west**, the harbour in the **east**, farms, windmill and stables in the **south**.
- **New royal quarter in the north:** a palace with a throne hall, banquet hall, council room and royal chambers behind a garden with a fountain. **Eight noble manors** stand beside it.
- **25 new building blocks,** craftable: royal marble, azure roofs, standards, market crates, coloured awnings, street lamps, hedges, knight statues, a throne and more.
- **Old worlds keep their old city.** An operator can replace it with **/capital rebuild**. **Back up first.**
- Fixed: hollow ground under the streets where trees had stood.

# Four more Guild raven tales — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Four new four-letter Guild tales with Legendary finales, appended after all 93 old entries. Updated bounties registry and hunting guide. Validated JSON, unchanged prefix and unique IDs; rewards and ranks provisional, in-game pacing pending.

# Abilities shape the world — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- Six remixed Transcendents (Heat, Split, Cool, Disperse, Temper, Nourish) have five skills of their own, with icons: volcano, earthquake, winter, storm, called swords and falling stars, spring. Limits and the operator switch `/disaster powers`: docs/CATACLYSMS.md.
- Every ability gives something beyond the fight by its Word: smith ranks, saved ink, more ore, monster parts or crops, faster plants, less exposure, faster gear souls: docs/ABILITY_BUFFS.md. Words need a `craft` line in ability_buffs.json. Numbers provisional; not hand-played.

# Dragons fixed: slimmer, alive, smoother — 30 Dec 2026

Author: Claude. Reported by GOD/Noxys: "chubby laggy messes with no visuals".

- **Fixed: a big dragon vanished when you stood close.** The game only looked at its middle, so a Titan's neck or wings over your head were never drawn. This held for every creature with an Eternia model.
- **Less lag:** four dragons fighting a player they could not reach took **14.7 ms** of every server tick, now **5.7 ms**. The path search judged the same blocks hundreds of times (`Pathfinding`). Dragons are also cheaper to draw: **about 45% more frames** with four on screen in a test without a graphics card.
- **Dragons move like living things again.** Lost in the move to 26.3 and now back: the head and neck **follow you**, the body **leans into turns**, feet find uneven ground, eyes blink, and sleeping dragons lower their heads. The tail sways.
- **Tanks and Powerhouses are slimmer,** with longer necks. New dragons are Tanks **20%** of the time (was 30%).
- **Fixed: a dragon that changed its model while in view** kept the joints of the old one and was pulled out of shape.

# Shooting stars that light up the sky — 31 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- `StarfallFx` draws the falling star and its landing as pixel art instead of particles: a white-hot head, a banded tail from cyan to violet, wound ribbons, rings, then a column of fire, a crown of light, shock rings, smoke and splinters. It comes in flatter and from any direction; landing shakes the view within 72 blocks. A thin shaft of light marks the stone while it is hot. Smoke and small stars follow the Particles setting and the frame rate. Damage, drops and how often stars fall are unchanged.
- The fallen star block is a new 3D model: cracked crust over a shimmering core, with crystals, in three heats, and it now gives light. Art: `tools/generate_starfall.py`. Pictures: `-Deternia.smoke.star=true`.

# Neutrino Bomb: a smaller circle and a bigger show — 31 Dec 2026

Author: Claude. Asked for by GOD/Noxys: 5,000 blocks was too much. Numbers: [SCIENCE.md](SCIENCE.md#neutrino-bomb).

- **It reaches 128 blocks now, not 5,000.** Inside the circle almost nothing survives. Outside it **you are safe**, and the warning tells you which side you are on.
- **The land outside the 64-block hole stays green.** Nothing is scorched any more.
- **The Mana void fills the same circle** and closes in 7 Minecraft days. Voids from the last version shrink to this size by themselves. Land they already scorched stays as it is.
- **New look:** the sky goes dark, light rushes in, then a dome, a pillar into the sky with halos, lightning, and a ring of light that runs to the edge.

# Dust jackals steal, laugh and howl — 30 Dec 2026

Author: Claude. Requested by GOD/Noxys.

- Dust Jackal has a class of its own: warning howl, dust cloak, theft from the bag, false jackals, mirage step, sand whirlwind, laughing at robbed and dead players. Health 19 to 40, packs of 2 or 3. Stolen items always come back. New howl sound, howl and laugh moves. `Animated` creatures can now be veiled (only the glow shows) and carry an item at the jaw. Launch test "dust jackals OK". See DUST_JACKALS.md.

# Thirteen new scroll spells — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Added ten Demonic hexes/blessings and one spell in each other tradition. Existing spell IDs preserved; the already playable colonoscopies remain general Magik. New recipes, recipe advancements, shared seals and advanced scroll loot. No new contract; all steps use the existing spell engine. Static checks of new entries, costs, unique recipes and operations passed; original server/client launches passed; refreshed launch exercises all thirteen cast handlers; all numbers provisional.

# Dungeon room variety — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- DungeonSession: ordinary chamber layouts, trap bands, two trap effects, three-tile shared rune seals. SitePiece: crypt burial variants, labyrinth cache rotation and hazards, vault lever alcoves. Existing key locks, titles, IDs and guardian rewards retained. Static source review; original full server/client launch passed; actual traversal/redstone playtest pending. See docs/DUNGEON_ROOM_VARIETY.md.

# Glory materials and provisions — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Price 25 monster parts/motes and all 12 dragon scales by rarity, keeping other dragon anatomy out. Added fixed-price Guild provisions section and checked server-side offer and payment. Registry IDs and uniqueness checked; added default pricing smoke assertions. UI and balance pending playtest.

# Eight evolved Legendary Lordship skills — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Replace 8 generic damage skill definitions with native territory, death, weather and probability rules. Original evolved IDs and costs/cooldowns retained. Added original independent 8-icon atlas. Data prefix/ID comparison passed, original server/client launch passed; added eight cast assertions to the refreshed head. See LORDSHIP_SKILLS.md.

# Cindervow, the Forest's Witness — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- New naturally arriving mythical black forest stag: original layered geometry, orange runes, vines, animations and reward sprites; same 40,000 HP/60 attack as Aurelith and Ohmen. Memory records bounded footprints, with telegraphed root eruptions and breakable crown. No ritual or summon item. Added duplicate-arrival guard and server launch assertions; balance provisional. See docs/MYTHICAL_BEASTS.md.

# Painted Glory shop and gift choices — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Added forge-relief parchment, dark walnut, brass, embossed selection cards and socket states to the Glory shop and Systemus's gift/paid reroll pages. Nine-slice rendering preserves corner weight and existing input geometry, economy, offers, rarity descriptions and confirmation. Existing full client smoke includes these pages. No gameplay changes.

# Twenty more Mythic and Transcendent abilities with skills of their own — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Twenty existing paths now have five native personal rules or symmetric fields apiece; all original ability IDs stay intact. Every new skill is rated and has original pixel art. Launch coverage casts all 100 and exercises each path. Numbers are provisional.

# Woodland surprises and Gobbler collection expansion — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Added two one-time new-chunk surprise cache landmarks, five original Minikin sprites and a second collection reward, and more Gobbler prizes. Kept the original set reward, IDs, tier odds and pity. Added launch assertions for both caches including repeated generation after loot removal and both collection rewards. Balance provisional. See docs/INSTANT_FUN.md.

# Solid Mythril armour v2: real geometry — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys after v1 rejection.

- 126 independently textured cuboids, animated by the vanilla humanoid pose. Layered mail, plates, trim and gems; four matching shaded icons rendered from the model. Replaced only the solid Mythril model hook and art. Preserved item IDs, original plans and stats. Generated and inspected exact geometry previews; original full server/client launch passed; worn animation inspection pending. See docs/art/MYTHRIL_ARMOUR.md.

# Original creatures and Mana formulae — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Replace the 44 SRD-derived creatures with entirely new Eternia species, with new registry IDs, models, animations, textures, eggs, notes, depictions, drops and biome placement.
- Convert the 15 adapted structured spells into original Mana formulae and remove six remaining overlapping legacy spell titles. Replace associated scroll recipes and references.
- Reconnect monster parts, armour, minikins, bounties, science research, world sites and dungeon themes to the new content. This is intentionally save-breaking at Noxys's request; no legacy aliases.
- Replace explicit SRD-derived combat/weather rules: regenerating Tao Wards, counterpressure surges, physical storm currents, gradual thermal load, ghoul Grave Chill and Lockjaw spring-shell recoil. Historical license credit is retained.

- Fixed the stale Duskweaver loot item ID exposed by the initial launch test; refreshed against current main.

# Living World flora and Nature Control — 29 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Added six climate-sensitive native flora, growth stages, foraging and dyes, persistent regional moisture and an operator-only Nature Control screen for seasons, climate, local influences, disasters and flora testing. Bounded the season sampler across players.
- See docs/LIVING_WORLD.md for controls, test scope and provisional rates.

# Every ability always gives buffs — 30 Dec 2026

Author: Claude. Asked for by GOD/Noxys. Numbers are first drafts. Everything about it: [ABILITY_BUFFS.md](ABILITY_BUFFS.md).

- **Every ability now gives a buff all the time,** with no key and no cost, and a **second one at level 25**. They fit the ability (fire: burns hurt less, healing: heals are stronger) and **grow with rarity and level**.
- **At level 100,** an ability that can't evolve gains a special passive, such as "Falling never hurts you". Before, level 100 gave those abilities nothing.
- See yours under **Codex > Skills > Always on**. The ability cards show them before you choose. Existing characters get theirs at once.

# New abilities, buffs and the big bomb with two real players: fixes — 30 Dec 2026

Author: Claude. GOD left the choices to Claude. Numbers are first drafts.

- **Held Aloft now really holds you up,** and Wingless Flight drifts down softly. Before, you sank to the ground in 2 seconds. If either runs out in the air, you **fall slowly for 10 seconds**.
- **Fixed: servers kicked players for flying** when a weightless skill or effect of more than 4 seconds ended.
- **Shared laws tell everyone their rule**, such as "one hit a second", instead of only a name.
- **Dead bodies no longer count as foes.** They blocked aimed skills and could be used as a living shield.
- **Duels between equals are fairer:** "Standing on the ground, you take less damage" is now **5%** (was 20%). With other buffs it made fights up to 62% longer.
- **After a duel there is a 10-second truce,** so a last swing can't really kill the loser.
- The Neutrino Bomb has its own death message.

# Soul Run: the distance gauge goes away — 30 Dec 2026

Author: Claude. Reported by GOD.

- **Fixed: the distance gauge stayed on the screen after the Reaper caught you.** It now goes away however the run ends.
- **Fixed with it:** while the gauge was stuck, the **number keys and the mouse wheel** could not change your hotbar slot.

# A far bigger Neutrino Bomb — 30 Dec 2026

Author: Claude. Asked for by GOD/Noxys after the playtest. Numbers and formulas: [SCIENCE.md](SCIENCE.md#neutrino-bomb).

- **It reaches 5,000 blocks now, not 64.** A wall of light rolls outward at **100 blocks a second**. Forests die, the soil turns to dust, and the hole in the middle is **64 blocks** deep instead of 18.
- **Everyone within 5,000 blocks is warned** 30 seconds before, with their distance. **Anyone can still stop it by hand.** Land drained of Mana, another world and the capital are safe.
- **It leaves a Mana void.** In it **nobody can use Mana or Tao, yours runs out in 10 seconds, and nothing comes back.** Fists, Stamina, guns and machines still work.
- The void closes from its edge, 100 blocks each Minecraft day. **Admins:** `/science void clear`.
- Builds stay standing. An armed bomb of any kind now goes off even if everybody runs far away; before, its clock stopped.

# Danger zones tried in the real places: fixes — 30 Dec 2026

Author: Claude. Found by dying in a real Epic dungeon, at a wild dragon's den and in the Xenari world.

- **Fixed: you could not see the DEAD ZONE warning** when you came into a dungeon or another world. It now waits for the loading screen and the dungeon's own title.
- **Fixed: the entrance of a dragon's den was on the border of its dead zone.** The zone now reaches **60 blocks** round the den.
- **Fixed: caught in a collapsing dungeon,** the game said a friend could revive you. Your body now lies **outside the door** at once.
- The body screen says **"Go back into the dungeon"** instead of coordinates that mean nothing there.
- Dying with nothing on you now says **"You lost nothing"**.

# Soulbinding and dead zones with two real players: fixes — 30 Dec 2026

Author: Claude. GOD left the choices to Claude. Found with two players on one server: the ritual, thieves, a Legendary dungeon and living Mythical Beasts.

- **Fixed: a soulbound item inside a bundle or a shulker box could be looted.** It now stays with its owner, and it flies home out of a thief's boxes too.
- **Fixed: your body stayed locked in a dead zone after the danger was over.** When the Mythical Beast dies or the dungeon falls, you can use the **Soul Run, dogs and the bell** again.
- **Fixed: a Mythical Beast's name covered the DEAD ZONE warning.** The warning comes back once the name is gone.
- **Fixed: without a bed you could wake up on the roof of the bell tower** in Veyr, with no way down.
- **Fixed: a life-stealing bite on somebody with thorns** could kill you and leave you stuck on the death screen.
- The ritual no longer shows stray signs before the first hit, and a line of the body screen fits again.

# The guide teaches bosses, dead zones and soulbinding — 30 Dec 2026

Author: Claude. GOD left the choice of work to Claude. Codex > Guide is 39 steps now.

- **Two new steps:** beat your first boss (Rentfree), and bind an item to your soul.
- **Dragons and the Labyrinth:** the steps warn that there is **no Soul Run** there, and that a friend can revive you.
- **Corrected on the Help page:** a player who kills you **can take your things**, and `/duel` is the safe way to fight a friend.
- `GuideTest` checks the prices of the Guild dog and the numbers of the ritual.

# Soulbinding — 30 Dec 2026

Author: Claude. Asked for by GOD/Noxys: a ritual, limited slots, and items that get a soul from long use and repairs. Numbers, names and voices are first drafts. Everything about it: [SOULBINDING.md](SOULBINDING.md).

- **Your gear can get a soul.** Use it for a long time and **repair it 3 times**, and it **wakes up** with a name and a mood of its own. It talks, too.
- **Bind it in a ritual:** right-click a **soul campfire** with **4 lit candles** around it, and **sneak when the two lights touch**, 5 times.
- **Soulbound things stay with you when you die.** Nobody can loot, steal or pick them up: they fly home. When they break, they rest for 5 minutes and come back.
- **You have 3 soul slots,** 4 once you have ascended. **/soulbound** shows them and lets one go.
- **Changed: Sacred Relics are not soulbound by themselves any more.** Their soul is awake already, so you can bind them right away, but each one takes a slot. **Unbound relics can be looted.**

# Danger zones, looting and guild dogs — 30 Dec 2026

Author: Claude. The zones, looting and dogs were asked for by GOD/Noxys; borders, prices and names are first drafts. Everything about it: [DEATH.md](DEATH.md).

- **Safe zones:** in the capital **you lose nothing when you die**, and players can't hurt each other.
- **The wild:** your body stays where you fell, like before.
- **Dead zones:** Epic dungeons and up, dragon dens, Mythical Beasts and the Xenari world. **No shortcuts there.** Walk back, or **a friend holds right-click on your body to revive you**.
- **A big warning** shows when you cross into another zone.
- **Kill a player and you can loot their body.** **Soulbound things stay theirs:** Sacred Relics, the Raven Whistle and the Starter Satchel.
- **Guild dogs fetch your body:** 5 silver, or a bribe of 8 bones or 4 meat. This takes the place of the God Coin payment.
- **New item, the Boomerang Bell:** ring it and your body comes home at once.

# Bosses and dragons with friends: fixes — 30 Dec 2026

Author: Claude. Found by playing with two real players on one server. GOD left the choices to Claude.

- **Rentfree gives a Mobile Home to everyone who fought,** up to 4. Before, a group got only one.
- **Fixed: a friend who joined the fight late did not make Rentfree tougher.** Now it counts who hits it, and players who only watch don't count.
- **Fixed: boss health bars covered the Tao, Mana and Stamina panel.** They sit side by side now.
- **Fixed: a dragon's name was hidden inside its head.** Now it floats above, so you can see who it is.
- **Fixed: a Mobile Home vanished inside a dragon.** The house now grows to fit its owner.

# The first boss: Rentfree, the House Hunter — 30 Dec 2026

Author: Claude. Name, look and numbers are first drafts. Everything about it: [BOSSES.md](BOSSES.md).

- **A giant hermit crab that wears buildings.** It lives on **beaches** and comes by itself, from the second day on. **A message tells you when one is near.** It leaves you alone until you hit it.
- **Break its house, then hit the soft crab.** It runs for one of its **two spare houses**. **Smash those first** and it has nowhere to go.
- **Each house fights in its own way:** the cottage throws embers, the bell sends rings along the floor, the teapot pours boiling tea.
- **Made for one player in iron armor**, long before dragons. Every friend who helps makes it tougher.
- **Prize: the Mobile Home.** Hide in a house for 3 seconds and take **80% less damage**.
- It has a page in the Codex and buttons in the playtest menu.

# Half-dragons can turn into a dragon — 30 Dec 2026

Author: Claude. An idea from the lore, built with first draft numbers. Details: [DRAGONS.md](lore/DRAGONS.md#dragonification).

- **Dragonification: be a real dragon for 30 seconds,** in your own element. Other players see the dragon too.
- **Free flight, +30% health, +20% melee damage,** and longer Dragon Breath and Tail Sweep.
- **The price:** you need open space, you don't fit through doors, and you are **worn out for 10 seconds** afterwards.
- **Unlock it last** in Codex > Racial: it takes **True Flight** and **40 trained ranks** (or a free soul).
- **Your training shows:** guard makes you a bulky Tank, speed a lean Blitzer, strength a Reaver. A free soul is a Powerhouse.
- Playtest menu > Races has a button for it.
- Fixed: now and then, blows on a Mythical Beast landed on the wrong body part.
- Fixed: a Diablo can now end Beast Form early by casting it again, as its text always said.

# Demons have marks on their skin — 30 Dec 2026

Author: Claude. The design and names are first drafts. Details: [DEMONKIND.md](DEMONKIND.md#marks).

- **You can see how strong a demon is.** Tier 1 has marks on **one forearm**. Every tier spreads them: arms, chest and back, legs and face, and at tier 5 the brow.
- **They glow at night,** more with every tier.
- **Seven patterns, in the colour of the demon's birth:** cracks, rings (Virtues), thorns (Sins), smoke (Djinn), vines (Fae), small print (Devils) and stripes (Diablo).
- **You see them on your own hand** too. **Armor covers them.**
- Fixed: in first person, a vampire's or ghoul's own arm no longer vanishes behind its dead skin.

# The guide knows the new game — 30 Dec 2026

Author: Claude. GOD left the choice of work to Claude ("always making progress"). Codex > Guide is 37 steps now.

- **Two new steps:** block a hit (with a shield, or a sword at the right moment), and learn some science at a Research Desk.
- **Corrected:** your things are **safe when you die**, in a dungeon too. **You can't break blocks in the city.** Holding up a sword stops arrows, not hits.
- **New answers on the Help page:** how to win the Soul Run, presents and the golden pig, the Gobbler, and where the city is. The answer about money is short now.
- **O** is on the Keys page. The Soul Tree, the Word and the Tao seal now point to the last step, Ascension.
- `GuideTest` also checks the numbers the guide names for science and for getting your body back.

# Fixes from play-testing 0.19 with two players — 30 Dec 2026

Author: Claude. GOD left the choices to Claude. Two saved worlds from V0.11.566 and V0.11.651 also opened with nothing lost.

- **Dying no longer sends you to the city.** After the first visit you wake up in **your own bed** again.
- **A friend can now see and click your body** when you are far away. Before, only its owner made it show.
- **Bombs set off by redstone dig their crater.** The redstone counted as a build, and builds protect the land round them. Now whatever is wired to the bomb goes with it. **Real builds and the city still stay standing.**
- **Lots of charged iron no longer freezes the server.** 1,681 charged blocks on a copper floor: worst tick **955 ms before, 17 ms now**.
- **Star Metal Blocks draw Mana as soon as you place them.**
- **Guns no longer fire the moment they are loaded.** Let go, then click to fire.
- **The Decaying Field drains weak players at the same pace as strong ones:** 100 seconds to half. It took 18 seconds from someone with 36 Mana.
- **Long messages above the hotbar wrap** instead of running off both sides of the screen, and **extra hearts no longer cover the skill keys**.
- New death messages: **was shot by**, **was run over by**.

# Science Age 8: the Xenari — 30 Dec 2026

Author: Claude. The last six technologies: **the tree is complete, 48 of 48**. Numbers and formulas: [SCIENCE.md](SCIENCE.md).

- **The Xenari:** aliens with no magic. From Age 5 on they come down on some nights to look at you. **They are friendly. Say hello with an empty hand** for a Xenari Part, which makes studying 10 minutes shorter. **Hit one and they fight back.**
- **Starship:** seats 6, burns Heavy Hydrogen. **Climb above height 420** to reach **Xenar**, their world: **no Mana, half the weight**.
- **Star Engine:** launch up to 40 Sun Mirrors for **2 MW**, day and night.
- **Hard Light Emitter:** a bridge or wall of solid light. **Light Blade:** a sword that runs on a Mana Battery.
- **Anti-Energy Field:** within 12 blocks **machines, batteries and energy weapons stop. Magic still works.**
- **Second Self:** fill it with power, and **the next time you die you wake up beside it with all your things**.
- **Singularity Bomb:** pulls in everything within 32 blocks. 30 seconds that **anyone can stop by hand**. Builds stay standing.

# Aurelith and Ohmen can be beaten — 30 Dec 2026

Author: Claude. Numbers: [MYTHICAL_BEASTS.md](MYTHICAL_BEASTS.md).

- **Both have 40,000 health and 60 attack** (was 250,000 and 400). They are **equals**, one step above a Titan dragon, and meant for **about six players with full souls**.
- **Main Breaker** does 25 damage instead of 120. It grows with your soul, and players take 65% less.
- A black hole no longer kills a Mythical Beast outright.

# Dragons you can beat — 30 Dec 2026

Author: Claude. Numbers and how they were measured: [SCALING.md](SCALING.md).

- **Every dragon age is now meant for a stage of growth.** Wyrmling 800 health (was 10,000), Youngling 1,800, Prime 3,500, Elder 6,000, **Titan 15,000 (was 250,000)**. They hit softer too, so a grown player survives a breath.
- **Dragon weapons no longer kill players in one blow:** 6 to 15 damage instead of up to 135. Armour, brooches and wings are fitted the same way, and casts cost **400 Mana** instead of 5,000.
- **One gunshot, cannonball or car takes at most 45% of a player's health.**
- Old worlds get the new dragon numbers unless somebody changed the dragon files.

# Science Age 7: the Garden — 30 Dec 2026

Author: Claude. Six more technologies, 42 of 48 now. Numbers and formulas: [SCIENCE.md](SCIENCE.md).

- **Phase Suit:** a chest plate for the Exo-Suit. **Sneak and right-click a wall to walk through it.** Every 10 seconds **one blow goes straight through you**.
- **Nullifying Field:** within 12 blocks **magic is off**: no Mana, no Tao, no good effects, no trained strength. **Fists and guns still work.**
- **Decaying Field:** kills max Mana **for good, down to half**. **A Gene Lab with an Echo Shard heals it.**
- **Nth Reader:** reads anyone's **Word**. They always feel it and can step off.
- **Garden Core:** turns electricity or Mana into **Tao** for everyone within 8 blocks. It never raises your maximum.
- **Nth Forge:** beside a burning Fusion Reactor, **3 Aetherium instead of 2**.

# Science Age 6: fusion, neutrinos and teleporting — 30 Dec 2026

Author: Claude. Six more technologies, 36 of 48 now. Numbers and formulas: [SCIENCE.md](SCIENCE.md).

- **Neutrino Bomb** (GOD's idea): takes everything apart where there is Mana. **No wall helps. Land drained of Mana is safe.** Anyone can stop its 30 seconds by hand.
- **Teleport Pads:** link two, stand on one for **3 seconds**. Takes people, animals and cargo up to **5,800 blocks**.
- **Fusion Reactor:** **475 kW** and it can never melt. Held by Electromagnets, lit by an Atomic Reactor.
- **Particle Smasher:** build a ring of Beam Pipe. **Mana Crystal Dust becomes motes** of any element, more with a bigger ring.
- **Oversaturation Field:** within 12 blocks **nobody can use Mana or Tao**. Fists and guns still work.
- **Soul Jar:** carry a dead friend's soul and let them **stand up beside you with all their things**.

# Science Age 5: the atom, the soul and the gene — 30 Dec 2026

Author: Claude. Six more technologies, 30 of 48 now. Numbers and formulas: [SCIENCE.md](SCIENCE.md).

- **Uranium Ore**, deep down, **only in new land**.
- **Atomic Reactor:** about **130 kW** for 4 hours on one rod. Build its shell from graphite and water. **Without water it melts.**
- **Radiation and the Geiger Counter:** walls and a roof keep out 99%. **4 sieverts can kill you.**
- **Atom Bomb:** 30 seconds that **anyone can stop by hand**, then a flash, a crater, a shock wave, a mushroom cloud and fallout. **Get something solid between you and it.** Builds stay standing.
- **Pacifying Field:** blows and magic do **half damage** within 12 blocks. **Guns and machines don't notice.**
- **Soul Reader:** writes a **Soul Record** of anyone who stands in front of it, possession included. The Word stays blank.
- **Gene Lab:** cures **radiation and ghouls**, borrows a gene from an animal, makes you an **elf or halfling**, or adds max Mana.
- **Star Metal Foundry:** Star Metal for **half the Stardust**.

# Science Age 4: batteries, golems and the Exo-Suit — 30 Dec 2026

Author: Claude. Six more technologies, 24 of 48 now. Numbers and formulas: [SCIENCE.md](SCIENCE.md).

- **Mana Battery:** charge it on a cable, **mine it and carry it**. It runs everything below. **Power Drill:** faster than Netherite.
- **Exo-Suit:** **40% stronger, 30% faster**, high jumps, and a **jet: jump again in the air**. Made for players without powers. Heavy when the battery is empty.
- **Coilgun:** hold to charge, let go to fire. Up to **24 damage through 3 enemies**.
- **Spell Breaker:** keep the beam on someone and **they can't cast with Mana**.
- **Rune Golem and Order Tablet:** farms, guards, carries, or **copies a building** from a chest of materials.
- **Rune Computer:** give it a **spell scroll**, charged iron and power, and **it casts the spell at your enemies**.
- Shots that hit a wall can be **picked up again**.

# V0.14.0: the Guild and its ravens — 30 Dec 2026

Author: Claude. Requested by GOD/Noxys: "a raven pet from the guild or something that delivers quests sends the proof of completion and then comes back with the reward". Names and numbers are Claude's drafts. All rules: [HUNTING_AND_BOUNTIES.md](HUNTING_AND_BOUNTIES.md).

- **Your first finished quest earns you a raven.** It sits on your shoulder, brings new quests, flies off with the proof and comes back a minute later with your reward. The **Raven Whistle** opens your quests anywhere.
- **66 more quests, 93 in all.** New kinds: explore, fish, mine, trade, raise animals, beat dungeons.
- **4 tales** told letter by letter, from a missing wagon to the storm on the peaks.
- **Guild ranks F to S:** satchels, more coins and a faster raven.
- The **Adventurer's Guild in Veyr** has the same board, and its Registrar tells you about the raven.
- **New quest page** with a letter for every quest. The beginner guide has a raven step.

# Science Age 3: electricity, engines and arc weapons — 30 Dec 2026

Author: Claude. Six more technologies, 18 of 48 now. Numbers and formulas: [SCIENCE.md](SCIENCE.md).

- **Arcana Generator and Copper Cable:** turning shafts or flowing Mana make electricity. Cable carries it **round corners to any machine**.
- **Electromagnet:** up to **8 times a Bar Magnet**. **Redstone swaps its poles.** It pulls in loose iron, golems and people in iron armour.
- **Arcane Refinery:** 2 raw ore make 3 ingots, **or 4 with charged iron beside it**. Makes Pure Mythril without gold or crystal dust.
- **Mind Scanner:** shows what a creature feels and fears. **Hold it and it warns you who wants to hurt you, and where they are.**
- **Arc Gauntlet:** lightning that jumps, fire or ice, for players with no powers. **Fill it on charged iron.**
- **Arc Coil:** strikes whatever is nearest, **you too**. Redstone switches it on.
- **Car, Motorbike and Motorboat:** put in coal, press W. **Roads are faster than grass, ice is slippery, and walls hurt.**

# V0.12.0, and new version numbers — 30 Dec 2026

Author: Claude. Requested by GOD/Noxys. Rules: [VERSIONS.md](VERSIONS.md).

- **V0.12.0** holds the three entries below: the death system, percentages and gentler dungeons, and The One made visible.
- **The middle number goes up for each new section**, the last one for fixes. A pull request with a new section changes `version.txt`.
- **Test builds use no number** and share one "Test builds" page. The newest finished version is marked **Latest**.

# The One is visible again — 29 Dec 2026

Author: Claude. Reported by GOD/Noxys from the player test.

- **The One no longer vanishes in the White Room.** His new body does not hide what is behind it from later drawing, so when the white sky reached a player's game after him, it painted over him. The sky is now always drawn first.
- **He can be seen from far away.** Walking about 20 blocks back used to put him outside the sky dome.
- The launch test raises the sky after him and checks that he is still there.

# Get your body back: the Soul Run — 29 Dec 2026

Author: Claude. Requested by GOD/Noxys: "a way for players to be able to get their bodies back in a fun but balanced way rather than having to travel 5000 blocks away and dying 6 times on the way". Names and numbers are Claude's drafts. All rules: [DEATH.md](DEATH.md).

- **Your items stay safe in your body** when you die. It never despawns and nobody can loot it. **20% of your Tao** waits there too.
- **Soul Run (free):** become a ghost 140 blocks from your body, however far away it is, and **race the Reaper** to it. Grab the soul lights to knock him back.
- **Or** pay **1 God Coin**, walk there, or let **a friend** touch the body and send it home.
- Caught? You lose a bit of that Tao. After **3** tries the body comes home by itself. Dying again and again makes the Reaper faster.
- **O** or `/body` opens the choice.

# Percentages, fairer duels and gentler dungeons — 30 Dec 2026

Author: Claude. Requested by GOD/Noxys. Numbers are Claude's drafts. Everything about it: [SCALING.md](SCALING.md).

- **Damage grows in percentages that add up:** rarity up to **+25%**, practice +60%, strength or Magika about +50%, a free soul up to +200%.
- **Players take 65% less from skills**, so no single skill decides a duel.
- **Health grows too:** +2.5% for every body rank, and up to +400% from a free soul.
- **Key dungeon monsters hit much less hard:** a Common one deals **5 instead of 15**, its guardian **8 instead of 32**. Higher keys drop even more.
- **Awakened, Ascendant and Sovereign monsters** have less health and damage.
- **Very high health shows as one row of hearts and a number.**
- **Fixed:** Shatterpoint goes through armour, shields from skills hold, and the Soul Tree's Mana and Stamina perks fill your real pools.

# Ascension: outgrow Systemus — 30 Dec 2026

Author: Claude. Requested by GOD/Noxys. The way to earn it and its numbers are Claude's drafts. Everything about it: [ASCENSION.md](ASCENSION.md).

- **New page: Codex > Soul > Ascension.** Train **60 ranks** and do **any 3 of 10 great deeds**, then let go of Systemus.
- **You lose every rank and point, for good.** Each rank becomes **20 maximum Tao**, and the **Soul Tree** and your **Word** open. Before this only an operator could lift the seal.
- **Afterwards everything grows with your Tao.** Fighting, mining and casting feed your soul instead of earning points.
- **A free soul holds much more Mana and Stamina:** 5,060 at 10,000 Tao instead of 1,060.
- A last step in the guide, and two buttons in the playtest menu.

# Science: Ages 1 and 2 are complete — 29 Dec 2026

Author: Claude. All 12 technologies of the first two ages can be learned now. Numbers and formulas: [SCIENCE.md](SCIENCE.md).

- **Repeating Crossbow:** crank in 8 bolts, then shoot 4 a second.
- **Rifle and Cannon:** slow, loud and strong. The Rifle hits for **20**, needs gunpowder and shot, and **monsters hear it**. Redstone fires the Cannon, and it never breaks blocks.
- **Hoist:** a lift on iron chains that runs on turning power. **Sneak to go down.**
- **Fast Rails:** minecarts go 20 blocks a second on straight track instead of 8.
- **Airship:** 4 seats and a hold. **Put coal in, hold jump to rise, sprint to sink.**

# Retire Time, Space and Reality — 29 Dec 2026

Author: Aristotle. Requested by GOD/Noxys following playtesting.

- Déjà Vu, Personal Space and BULLSHIT and every child skill are temporarily disabled, including creation and exchange rolls, live casting and operator grants. Other abilities and ordinary spells retain their rules.
- Existing holders retain their archived mastery journal. Their retired bindings clear on login. A lost birth gift can be replaced free through /gifts (high-rarity choices where compatible; otherwise normal compatible choices). Existing pocket storage can be recovered through /eternia_mythic recover in survival or adventure, with overflow retained.
- Launch test checks the retired registry, cast/grant rejection and saved-character migration. The previous full Mythic mechanics test remains available for when the powers return.

# Instant fun: presents, a golden pig, bouncing mushrooms and a prize machine — 29 Dec 2026

Author: Claude. Requested by GOD/Noxys: "surface level content for the kiddos", things that need no knowledge and no trigger, and "players love gambling and gachas". Names and numbers are Claude's drafts. Everything about it: docs/INSTANT_FUN.md.

- **Balloon presents** float down to you. Touch one and it bursts into prizes. The first comes after a minute.
- **Goldie the golden pig** runs from you and spills treasure at every hit. **The 8th hit is the jackpot.**
- **Boing shrooms:** giant mushrooms in new land that bounce you up to a chest.
- **The Gobbler:** one Lucky Token, one prize. Five rarities, odds on the screen, **an Epic or better within 20 pulls**, and 12 Minikins to collect for a Mythic Satchel.
- **Kill streaks** are cheered: DOUBLE, TRIPLE, RAMPAGE and up. **A rank that is ready to spend** is cheered too.
- **The coach** shows which key to press when it helps: block, parry, dig in, slide down walls, use your power and more. `/fun tips off` turns it off.

# Playtest menu — 29 Dec 2026

Author: Claude. Requested by GOD: a temporary system that lets people test things easier, with resets.

- **Off until an operator types /playtest on**, and for **operators only**. Nobody else can see the command, every press is checked again and logged. /playtest undo <player> puts a tester back.
- **Press U or type /playtest** for a menu of every race, ability, item, creature, disaster and site, with search.
- **Your character is saved before your first test.** Put me back returns items, race, powers, health and place. Other resets: heal, powers, new character, inventory, creatures, weather and disasters, dungeons.
- Land broken by a disaster is not repaired. Adding buttons and taking the menu out: docs/PLAYTEST_MENU.md.

# Science: Mana follows magnets and metals, and a technology tree — 29 Dec 2026

Author: Claude. GOD put Claude in charge of the science and asked for it to be as accurate as possible. Rules, numbers and what real physics changed: [SCIENCE.md](SCIENCE.md).

- **Mana is a force of nature.** Blocks of iron store it and leak it slowly. Copper and gold carry it. A magnet's south pole pulls it in, its north pole pushes it away. All of it comes from the land and goes back there.
- **Hot iron lets go.** Put charged iron next to lava or fire and all its Mana comes out at once.
- **Research Desk:** study one technology at a time. A shortcut quest makes each one 40% cheaper. Players with no powers can learn everything.
- **Science page in the Codex:** 48 technologies in 8 ages. The first **eight** can be learned now: Machine Parts, Water and Wind Wheels, Lodestones, Lenses, Precision Tools, Steam Boiler, Iron Wards and the Mana Gauge.
- **Turning power in watts:** a Wind Wheel, a Water Wheel or a Steam Boiler drives machines through Drive Shafts and Gearboxes. Use one with an empty hand to see how it is doing.
- **Steam Boiler:** coal in a barrel underneath, water from a bucket. **Shut its safety valve or pour water on it when it is dry and hot, and it blows up.** That hurts people, not builds.
- **Mana Pump** pushes Mana into iron past what a magnet can hold. **Lathe** makes Machine Parts by itself.
- **Iron Wards** between you and a caster soak up 9 damage each, then they are full until you empty them.
- **For admins:** `/science grant` and `/science clear` teach and forget technologies.
- The launch test checks leaking, both poles, the cube law, shielding, copper lines, 770 °C, that no Mana is made or lost, shaft power, wheels, steam, the pump, the lathe, wards and research.

# Sword fights between players: breaking guards, ripostes, plunges and duels

Author: Claude. Asked for by GOD/Noxys (29 Dec 2026). Full rules: `docs/COMBAT_MECHANICS.md`.

- **Blocking a blow takes timing.** A sword held up stops shots only. Raise it within 0.75 seconds before a blow to block, within 0.3 seconds to parry. Up to 300 ms of a player's delay is made up for, and everything is counted in server ticks.
- **Guards break.** The guard is a small bar that blocked blows wear down; axes and falling blows do it twice as fast.
- **A parry opens a riposte.** The attacker reels for a moment and your next blow is half as strong again. Haste II stays. Hammering right-click no longer parries.
- **Parried shots fly back** at whoever fired them.
- **Plunge:** hold C while falling onto a foe. It goes through a guard.
- **`/duel NAME`:** a friendly fight. Nobody dies or loses items.
- **Everyone sees it:** new poses for reeling and plunging, with sparks, sounds and a short message.
- **Tested** with two real clients on a dedicated server, with 0, 150, 300 and 500 ms of added delay and with a server at half speed, and in the launch test with two stand-in players.
- **PROVISIONAL:** every number, and that monsters follow the same rules as players.

# Forging screens with real scenes — 29 Dec 2026

Author: Claude. GOD/Noxys found the smithing menu "a little cheap and flat".

- **Every step has its own painted scene:** a workbench with a drawing of your item, a brick hearth with a crucible over the coals, an anvil, a water trough and a turning grindstone, all in an oak and iron frame.
- **It moves:** flames grow with the heat, metal glows in its real heat colour, hammer blows throw sparks, the bath bubbles and steams, and the grindstone sprays sparks while your timing is right.
- **The design page shows real ingots and a large picture of what you will make.**
- The rules, timing and buttons are the same.

# Harder forging, stronger weapons, metals with powers — 29 Dec 2026

Author: Claude. Requested by GOD/Noxys: forging "feels really easy" and "the strength of the weapons is quite weak". The metals follow GOD/Noxys's notes. The numbers are Claude's and provisional.

- **Forging is a game of timing.** The metal cools while you think, and hammer blows, quench dips and grinding only count in full while the marker is in the green. **Harder metals cool faster and have a smaller green**; smith rank widens it. Random clicking gave a perfect item before and gives about 25 to 35% now.
- **Forged weapons hit much harder.** A standard blade: Iron 7.5, Mythril 13.5, Star Metal 18.5, Adamantite 24.5, Aetherium 28.5, Nth Metal 36.5 (diamond is 7). **A Perfect blade does half as much again**, and each growth stage adds 10%. Older forged gear catches up when it is held or worn.
- **New metals:** Aetherium and Nth Metal can be forged, but only with an **Engraving Table within 5 blocks**.
- **Mythril** strengthens magic and Mana. **Star Metal** mends under open sky and is strongest at night. **Aetherium** brings Tao back. **Nth Metal** never breaks, turns magic that hits you into Tao, and lets you **step through walls** (sneak and right-click).
- **Fallen stars drop Stardust.** Two Stardust and one Mythril make Star Metal. Aetherium is now made from Nth Metal and Star Metal. The old half Star Metal, half Mythril blend is called **Starsilver**.
- Growth depends on how hard the blow is, 1 to 6 per second, so weak-mob farms make Ascendant gear more slowly.

# Ohmen, the second Mythical Beast — 29 Dec 2026

Author: Claude. GOD chose the tiers to build ("you only need to make godly pets and below"); the beast and its numbers are Claude's first draft.

- **Ohmen, the Short Circuit:** a black bull with a lightning tail that makes electricity by running. **At 100% Current it becomes a bolt.** Make it charge past a **lightning rod** to ground it.
- **Mythical Beasts now come by themselves, very rarely.** The summoning ritual is gone (GOD: "i want mythical beats to be a very rare natural spawn"). Aurelith comes to mountains and badlands, Ohmen to plains, savannas and windswept hills in a **thunderstorm**. Players nearby are told which way.
- **A wild one is calm** until you come within 20 blocks or hurt it.
- The Down Payment can no longer be made. **Using an old one gives back what it cost.**
- **Its heart is the Main Breaker:** become lightning and cross 24 blocks. It also drops Loose Wire, for speed.
- Mythical Beasts no longer attack each other or the strongest creatures, by the hierarchy of beasts.
- `/mythical` commands work on every beast; `/mythical break` opens it up. The launch test fights both.

# Tried with two real players — 29 Dec 2026

Author: Claude. GOD left the choices to Claude ("feel free to make decisions").

Two game clients on one dedicated server went through possession, soul deals and the eight new Mythic and Transcendent abilities. They work between players; these four things did not:

- **Possession:** the demon's weapon floated above the head of the player it was inside, and after milk the whole demon stood in front of the host's eyes. **Nothing of it shows now.**
- **Possession:** when the host left the game, the demon was hurt as if its body had died. **Now it just steps out.**
- **Soul deals:** a demon who was offline when the signer died got nothing, while the signer still lost their Tao. **The essence now waits** for the demon's next login.
- **All in This Together** (Even Stevens): killing a weak foe with one huge blow shared half of that blow, so it could kill everyone in the chain. **It shares half of what the foe could lose** now, which is at most half its full health.
- The launch test checks the last three. The worlds of V0.11.566 and V0.11.651 were opened again on V0.11.697 with nothing lost.

# Old worlds, and bugs found on the way — 29 Dec 2026

Author: Claude. GOD left the choices to Claude ("feel free to make decisions").

- **Old worlds open safely.** Worlds saved with V0.11.566 and V0.11.651 were opened on this version with every item, block and creature of their day, and characters of nine races: no item, block or saved value was lost. Old enchantments keep their level and show Minecraft's names. Old half-demons become Cambions.
- **Health is kept when you leave and come back.** Every login cut health above 20 down to 20, because the game loads health before the bonuses that raise it. `KeptHealth` saves it once a second and gives it back. **After death you come back with full health.**
- **A sealed ghoul can be cured by its kills.** The seal holds a soul to 10 Tao, so the 1,000 Tao cure was out of reach. A kill now counts for its full worth, 35% of the creature's Tao, less for killing one kind over and over.
- **Old crypts and vaults repair themselves** when a player comes within 4 chunks: stairs built backwards are turned, and plain zombie, skeleton and spider spawners of the site become ghouls, gargoyles, phase spiders and ettercaps. **No boss is added** to a site that was made without one. Ordinary dungeons are not touched.
- **Body doubles look like you.** Group Project bodies and shadow decoys now copy your race, wings, tail, horns and size.
- **Casting poses show with Fresh Animations**, which used to draw over them.
- The launch test checks health after coming back, the ghoul's kills, and an old site's repair.

# Smithing checked and polished — 29 Dec 2026

Author: Claude. GOD/Noxys asked for a second look at Aristotle's metallurgy and forging (PRs #119, #120, #121).

- **Fixed:** falling stars could not be seen, because particles are only sent 32 blocks and stars fall further away than that. Everyone within 512 blocks now sees them.
- **Fixed:** the direction of a falling star was given from one player's position and told to everybody.
- **Fixed:** stars almost never landed on grass with plants, thin snow or in the badlands. They also keep three blocks away from buildings now.
- **Fixed:** hand-forged tools of rare metal wore out sooner than the ones from a crafting table (Mythril 488 against 750, Star Metal 427 against 1,800). Durability now rises with the metal's rank.
- **Fixed:** a missing ingot threw away the design you had just picked.
- **Fixed:** the held weapon dipped out of view every time it gained growth. Growth has its own component; older items are carried over.
- **Fixed:** one ore block could be placed and mined with Silk Touch again and again to train a pickaxe.
- **Smithing screen:** damage, speed, everything you still need, your world's own alloy names, and plain advice when the metal is too cold or too hot.
- **Forged armour** is drawn as metal plate in the alloy's colour instead of tinted leather.
- **Workshop:** running machines glow and say what they are waiting for. Messages have their key facts in bold.
- **Guide:** no longer mentions Mythic powers, which are retired for now.

# Eight Mythic and Transcendent abilities of their own — 29 Dec 2026

Author: Claude. GOD chose "Merge, improve top tiers later" for the 300 paths on 27 Dec; this is the first set of that later work.

- New Mythics: Don't Mind If I Do, Encore, Simon Says, Snip Snip. New Transcendents: Absolutely Not, Even Stevens, The Floor Is Water, Red Light, Green Light. Five skills each, 40 in all, in `eternia.unique` (`Laws` holds what they share). Rules and prices: docs/lore/ABILITIES.md.
- They take the place of Bottomless Reservoir, Resounding Chamber, Beacon of Command, Escape Artist, Last Citadel, Undying Spring, Ocean Heart and Unmoving World, and keep those ids (`path_WORD_tier`). A character who already had one gets the new skills on their keys at the next login. Roll odds and themes are unchanged.
- `gift_paths.json` can now write a path's skills out (`native` or `do`) instead of naming catalog skills.
- Exchanging an ability now ends whatever the old one still held.
- `LawTest` runs in the launch test. `-Deternia.smoke.laws=1` films the big ones on a platform.
- Provisional: every number, and the borrowed icons. Not tried with two real players.

# First body rank costs 50 points — 29 Dec 2026

Author: Claude. GOD left the choice to Claude after hearing that the first rank cost 150 points.

- The two free ranks from a background and a body were counted as paid for, so the first earned rank took 150 points and the bar stood still for the first 100. They are free now, as `grantRank` always said, and every rank costs 50.
- Existing characters get this too: points they already earned toward that hidden 100 turn into **up to 2 ranks to spend**. No rank, point or maximum Stamina is lost.
- `Training.test` checks the price in the launch test.

# Beginner guide — 29 Dec 2026

Author: Claude. Requested by GOD: a guide for "8 year olds", "like a full videogame step by step", "simple and easy to understand".

- `eternia.guide.Quest` holds the whole game as 33 short steps in 7 levels, from The One to the Labyrinth, with recipes drawn as a crafting grid.
- `eternia.guide.Guide` ticks a step off when the player really does it, saves it with the player (kept after death) and names the next step in chat. "I did this" ticks one by hand. Existing players get credit for what the game can still see.
- Codex > Guide is new: Quests, Keys (the player's own key settings) and Help. `/eternia guide` opens it. The paper Guidebook's first ten pages are rewritten in easy words and point to it.
- `GuideTest` runs in the launch test: every step is watched, every recipe shown really crafts, and the numbers the guide names match the game. **Change a recipe or a number a step names, and update `Quest` too.**
- No balance changes.

# Complete workshop loop — 28 Dec 2026

Author: Aristotle. Extends PR #120 for GOD/Noxys.

- Forging and Artisans: four modular armour slots, 11 craftable stations, transferable patterns, automatic smelting and forging, world-specific alloy naming, equipment growth and confirmed salvage. Added recipes, drops, models, station generator and instructions in docs/SMITHING.md.
- SmithTest: 2,450 local projects passed. JSON and station references verified. Added launch checks for all workshop recipes, equipment output, full containers, payment and double redemption in WorkshopTest, Smoke and the smoke script.
- Provisional balance: 60% automated quality, 10 projects for press access and 2,000 growth for Nth Metal. Armour uses material-tinted leather geometry.

# Smithing, Mythril and fallen stars — 27 Dec 2026

Author: Aristotle. First playable pass for GOD/Noxys. See docs/SMITHING.md for controls, provisional balance, limitations and multiplayer checks.

- Forging package and models: four-stage smithing at the existing table, saved work, mixed metals, component effects, quality, smith rank and maker signature. Enchanting includes Pure Mythril when previewing and writing eligible inscriptions.
- Starfall, resource data and generators: rename Mythril and Star Metal with stable IDs, remove both Star Metal recipes and the Epic satchel source, introduce mineable meteorites with Mana exposure.
- HuntTest expects the 17 remaining hunting recipes and rejects the two former Star Metal recipes. SmokeClient previews the design and anvil screens. Enchanting tests a forged blade with Transcendent ink.
- Build adds SmithTest. Locally tested 1,050 projects including invalid actions, replay, quality and bounded input. Full mod and visual checks need CI and an in-game playtest.

# Nth Metal correction — 27 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- Rename the existing metal and blade to Nth Metal in player-facing English names and update the forging guide. Keep the registered legacy IDs so enchanted weapons, saved items, recipes using the metal, and loot continue to work.
- Remove the ingot crafting recipe and its recipe unlock advancement. Existing mythic satchel loot is unchanged. Ordinary materials cannot be crafted into fragments of the Garden.
- Item evolution and dismantling are not yet implemented by this change and remain a separate task.
- Static checks: all resource JSON parses; no remaining recipe outputs the ingot; existing blade recipe and loot still reference the same ID. Full client/server build requires CI.

# Dragons grow to their full health

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026): maxed out dragons should be insanely difficult to kill.

- **The planned health now counts:** 10,000 as a Wyrmling, then 25,000, 50,000, 100,000 and 250,000 as a Titan. Minecraft had been stopping every dragon at 1,024, so age made no difference.
- **How:** Eternia raises Minecraft's ceiling on health (`eternia.power.Limits`). Nothing else gains health from it.
- **Older worlds:** a dragon keeps its share of health, so an unhurt one wakes up at full health.
- **Wounds scale too:** breaking a wing or staggering a dragon takes a share of its health, so both now take far more damage.
- **Hiding dragons heal ten times slower:** a badly hurt dragon still flees and returns at 65% health, but now takes about two minutes instead of twelve seconds. With 250,000 health, the old pace undid hours of fighting.
- **Test:** the server launch test checks every age, a strong cast at each age, and a dragon saved under the old limit.

# Runes and enchanting are one system

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026). Numbers are drafts. Details: `docs/ENCHANTING.md`.

- **The enchanting table has its own screen:** item slot, **ink slot instead of lapis**, a list of everything the item can take, and the pattern to trace. No lottery and no bookshelves.
- **All of Minecraft's enchantments except curses,** where the old table had ten. Each says in a few words what it does.
- **Seven qualities of ink,** Common to Transcendent. Better ink writes **higher levels** and opens **rarer enchantments**, such as Mending with Legendary. Mythic goes **1 level past** Minecraft's maximum, Transcendent **2**.
- **Ink is crafted:** ink sac + glass bottle, then Mana Crystal Dust for better ink. The 20 Mana moved from making ink to enchanting.
- **Minecraft's names are back:** Sharpness, not Rune of Edge.
- **Halflings can enchant.** They could not hold the Mana for ink before.
- **Craft ranks** now give a 25% or 50% chance to keep the ink, instead of limiting levels.
- **Fixed:** the table swallowed the right-click that joins three Legendary key fragments.
- **Older worlds:** enchanted items, grimoires and scrolls keep working. Old ink is Common ink.
- **Test:** the launch test writes with each quality of ink, and enchants a sword by tracing with the mouse.

# A Bestiary by species, and a finished World page

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026).

- **Codex > Bestiary, by species:** the one long list is now 12 species sections, from Mythical Beasts and Dragons to Undead and Mimics. Click one to open it; the strongest creature comes first.
- **Bestiary, by health:** the second tab ranks all 93 creatures from the most health to the least.
- **Ranks:** S from 1,000 health, A from 200, B from 60, C from 30, D from 12, E below. The limits are drafts.
- **Each creature shows** its health, damage, armor, home and mood (such as "Attacks on sight") before its description. The numbers come from the creatures themselves, so they follow balance changes. They leave out growth, builds and Awakened bonuses.
- **New pages:** Aurelith, and the zombie, husk, drowned, skeleton, parched and bogged. Dragon advice and wing instructions moved to two sections at the end.
- **Codex > Racial** now sits above Skills.
- **Codex > World** has five tabs: **Today** (dangers first, then season, weather and ground), **Realms** (marks the one you are in), **Places**, **Dungeons** (keys step by step) and **Disasters** (what to do in each).
- **For contributors:** a new creature needs a section in `SPECIES` in `tools/generate_creatures.py`. World page texts are in `world_notes.txt`.
- **Test:** the client launch test opens both Bestiary lists and every World tab, and fails if a creature has no page.

# Disasters that change the landscape

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026): disasters at least 10x bigger, quakes up to 10, ground that splits or smashes into a mountain, volcanoes that can start from that and have dormant and active periods. All numbers are drafts.

- **Earthquakes go from 1 to 10** and are felt up to 3,600 blocks away (it was 360). From 3 up the land itself changes:
  - **Split:** a rift with side cracks. At 10 it is about 770 blocks long, up to 40 wide and 50 deep, with magma and lava at the bottom. The old one was 76 long and 1 wide. Rivers and lakes pour in.
  - **Smash:** the ground rises into a mountain range. At 10 it is about 400 blocks long and 100 high, with folded rock layers, and snow on the peaks. Whoever stands on it is lifted.
  - Colliding plates smash, spreading and sliding plates split.
- **Volcanoes stay in the world.** They sleep for 10 to 40 in-game days, wake for 1 to 3 and erupt several times while awake. `/disaster` tells how far the nearest one is and whether it is dormant or active.
  - One in three smashes of magnitude 5 or more becomes a volcano. A strong quake can wake a sleeping one nearby. Mountains on colliding plates still can too.
- **Eruptions:** the summit is blown open, boulders fly up to 300 blocks and leave craters, an ash column rises with lightning in it, rivers of lava run down the slopes, and blasts are heard over a kilometre away. The rivers harden afterwards.
- **Builds stay safe.** Ground within 8 blocks of anything built does not move, boulders are never aimed there, and lava stops 24 blocks away. Operators can change that with `/disaster builds true`.
- **Land changes for good.** There is no undo, so back up a world before trying a 10 in it.
- **Lag:** the land moves a bit every tick inside a time limit, and slower when the server is busy. A magnitude 10 mountain (about 5 million blocks) took 35 to 40 seconds with the server at 10 to 20 ms a tick. The ash is about a hundred large blocks, not thousands of particles.
- **Operator commands:** `/disaster quake <1-10> [shake|split|smash|volcano]`, `/disaster volcano`, `/disaster builds <true|false>`. `/disaster stop` stops it all.
- **Test:** the server launch test raises a mountain, opens a rift beside a house and runs a whole eruption. Pictures: `-Deternia.smoke.disaster=split`, `smash` or `volcano`.

# Demonkind rises: five tiers, Virtues and Sins

Author: Claude. Designed by GOD/Noxys (27 Dec 2026); details and numbers in `docs/DEMONKIND.md`.

- **Five tiers:** Cambion, Servitor, Constable, Adjudicator, Baron or Baroness. **Kill to rise**: the Tao you devour becomes essence. **Codex > Racial** shows what each tier needs and opens.
- **Servitor:** energy theft and spirit damage are **halved**, but **iron, gold and copper weapons hurt 50% more**.
- **Constable:** ghosts **walk through walls**. Bedrock, silver and lead stop them. Sneak to sink, jump to rise.
- **Adjudicator:** **Exorcism**, and **Possession**: wear a creature's body, or ask a player to let you in.
- **Baron:** command lesser demons, step into the **spirit world**, make **soul deals**, send souls to **heaven or hell**.
- **Births:** 1 demon in 100 is one of the **7 Virtues** (a halo, healing +25%, a **Death Ward** that lets nothing die) or **7 Sins** (a broken halo and aura, **forced possession**). Each has a power of its own. **Djinn, Fae, Devils and Diablo** are 12% each.
- **Race reroll:** demons can use it now. **Your tier stays.**
- **Fixed:** a demon's double Mana, fast refill and ghost drain worked on a hidden pool. They now use the **Mana bar you see**.

# Straightforward backgrounds that pick your starting items

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026): the backgrounds seemed random.

- **Eight plain jobs** replace the old six: **Adventurer, Warrior, Guard, Hunter, Rogue, Scholar, Blacksmith and Farmer**.
- **Each one chooses your starting items,** one small stat bonus and one skill scroll. Three of the old ones had no scroll.
- **The White Room shows what each is good at** under its name, with gear in bold.
- **No dead scrolls:** a Scholar with too little mana for Magic Sense (a halfling, for example) gets Meditate instead.
- **Existing characters keep** their items and bonuses. Kits and bonuses are first drafts.
- **Test:** the client launch test checks that every item and scroll exists and can be used.

# Earning Physical and Magika Points

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026): "how do players actually gain more physical and magika points". All numbers are drafts.

- **Fixed: Magika Points could not be earned.** They only came from Tao above 50, and Systemus seals every soul at 10.
- **What you use is what grows.** Fighting, mining and now **Stamina skills** give Physical Points. **Mana skills, spells and runes** give Magika Points. Each counts once every 5 seconds, 1 to 3 points by aptitude. Halflings get 5 Physical, elves 5 Magika.
- **A strong foe doubles both:** anything with 50 hearts or more, for 10 seconds after the last blow.
- **Building circuits no longer lowers your maximum Mana.** Spent points keep holding Mana, as spent Physical Points already did for Stamina.
- **Character page:** ranks ready to spend, a bar to the next rank and what to do for more. Points are called Magika Points, not W.
- **While playing:** a message the first time you earn each kind, a note halfway to a rank, and a chime when a rank is ready. The Codex Guide has a "Getting stronger" part.
- **Unchanged:** 50 points per rank, the rate for fighting and mining, and sprinting, which still trains only once the Tao seal lifts.
- **Test:** the launch test trains both kinds, against a strong foe too.

# Rolls with a theme, clearer abilities and a race reroll

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026).

- **The three abilities in a roll now share a theme,** such as Fire and forge, Shields and walls or The hunt. There are 14, and the theme is named above the choices. The odds of each rarity did not change.
- **Every ability that can be rolled has a new description** (367 of them): what it is in a few bold words, then how it plays.
- **Before choosing you now see** strengths in green, weaknesses in red, and what every later skill does with the level that opens it. The Codex shows the description too.
- **Skills say what they really do:** most descriptions are now written from the skill's own numbers, so "Restore a little health" became "You: heal 4 health".
- **Race reroll, 4 God Coins** (price is a draft), beside the ability rerolls: 12% elf, 12% halfling, 76% human. In the White Room it changes what you would be born as. Afterwards it replaces your race at once and keeps ability, levels, background and dragon blood. Humankind only, because the other races have one subrace each for now.
- **Test:** the launch test deals 300 rolls and pays for 60 race rerolls.

# A readable Soul Tree, and your race in the Codex

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026): fix the soul categories, show the race, show subraces with each species.

- **Codex > Soul Tree:** every rank used to be its own small square, over 800 of them in columns up to 40 tall. Now each branch has a **tab**, and each perk is **one card** with its effect, its rank (such as 2 / 40) and the price of the next rank. Click a card to raise it. Perks, prices and requirements are unchanged.
- **Your species and subrace** are always shown at the foot of the Codex sidebar. **Codex > Racial** opens with a card of them, what you were born as if you have changed since, and what your race gives.
- **White Room:** each species lists its subraces. Humankind also shows the birth chances and the forms a human can turn into later. Demonkind and Dragonkind have one subrace each for now.
- **Test:** the client launch test checks that every perk is on a card, in the order it can be learned.

# Dungeon stairs you can walk, and monsters that hit back

Author: Claude. Asked for by GOD/Noxys (27 Dec 2026): the steps were inverted and the dungeons too simple.

- **Stairs fixed:** the steps into **crypts** and **sealed vaults** were back to front. Ones already generated in a world keep the old steps; new ones are right.
- **Key dungeons:** corners of the stairways no longer have a step in the way, and no lamp or rubble stands on them.
- **No more plain zombies and skeletons:** spawners in crypts, labyrinths and watchtowers now make **Ghouls** (their claws paralyse), **Gargoyles**, **Death Dogs**, **Ettercaps** and **Phase Spiders**, with 32 to 40 health and 8 to 9 damage. Two at a time, and **light still stops them**.
- **The Crypt Keeper:** a ghoul with **160 health and 14 damage** guards every new crypt's treasure.
- **Tougher guardians:** the labyrinth's Basalt Warden has **220 health, 16 damage**; the vault's Basilisk and Manticore **120 health, 13 damage** each.
- **Key dungeon monsters:** Ghouls and Gelatinous Cubes, Gargoyles and Death Dogs, Ettercaps and Phase Spiders, or Shambling Mounds and Thornrunners. Health and damage by key rarity are unchanged. Worlds with unedited theme files switch over by themselves.
- **Balance is provisional.**

# Racial progression, the spellbook and The One's new body

Author: Aristotle (PRs #106, #107, #108). Checked and corrected by Claude, 27 Dec 2026.

- **Codex > Racial:** unlock the skills of your race here, and see what each evolution needs. New characters no longer get them by themselves; skills already learned stay.
- **Half-dragon wings are trained now,** existing characters included. They glide first. **Powered Glide** needs 90 seconds of gliding, **Wing Block** 180 seconds, **True Flight** 600 seconds and 100 boosts.
- **Tail Sweep:** 8 damage and knockback all around, after Dragon Claw.
- **Codex > Spells:** spells have their own page, sorted by kind of magic. Skills are split into **Ability, Tao and Physical**.
- **The One** has a new sculpted body with a gold star on a dark mask.
- **Corrected while merging:** Racial and Spells both used the same Codex slot; the Racial buttons, the skill tabs and the Evolve button ignored left clicks; the launch test tried to unlock skills as a spectator.

# Playtest fixes, six armour sets, local heat and stronger starts

Author: Aristotle (PRs #102, #103, #104). Checked and corrected by Claude, 27 Dec 2026.

- **Abilities:** casts deal and heal 15% more, fading to no bonus as a battery pays for the cast.
- **Races:** humankind starts with +3 accuracy and +3% critical chance, Demonkind with +7.5% speed and +2 dodge, Dragonkind with +6 armour. Existing characters get it too.
- **Sprinting** still costs stamina, but trains the body only once the Tao seal lifts, 1 point per 5 minutes.
- **God Coins** now come only from Legendary satchels.
- **Swords block melee from the front.** Blocking just as the guard goes up is a **parry**: Haste II for 2 seconds.
- **Passing Step** protects your next landing.
- **New Dragonkind armour:** Psychic, Lightning, Thunder, Water, Poison and Acid, each in standard, light and heavy.
- **Codex:** search on the skills page, and an **Appearance** menu with ribbons, a circlet and Demonkind horns.
- **Bigger quakes and eruptions,** on natural ground only.
- **Local heat:** gliders rise over lava and fire and sink over ice, heated copper paths and underwater magma melt snow and ice, livestock look for shade in extreme heat, and stone beside lava feels hot when mined.
- **Corrected while merging:** local heat did not compile and would have stopped gliders dead; the Appearance menu ignored left clicks; quakes and volcanic bombs skipped grass; the parry window was over before an ordinary shield was up.

# The Glory shop and the upgrade wheel

Author: Claude. Asked for by GOD/Noxys (26 Dec 2026). How to add a page, and all numbers: `docs/GLORY_SHOP.md`.

- **`/glory shop`** opens a menu with three pages: **Bank**, **Abilities** and **Upgrade**.
- **Every purchase spends bank coins first,** then the ones you carry. Ability rolls do too.
- **The upgrade wheel:** risk items and God Coins to turn them into something better. A miss loses both.
- **As many come out as went in:** 5 iron can become 5 diamonds, never 100.
- **Odds are low and coins raise them.** One coin covers up to 16 items.
- **Test:** `upgradeTest` checks the odds; the client launch test checks prices, a loss, a win and refused spins, and spins the wheel on screen.
- **Admins can balance it live:** `/glory odds` and `/glory price`, saved with the world. Pricing an item adds it to the wheel.
- **Provisional:** the prices.

# Magik, High Magik, Draconic and Demonic Magic

Author: Claude. Asked for by GOD/Noxys (26 Dec 2026). Rules, numbers and how to add a spell: `docs/SPELLS.md`.

- **Four kinds of magic,** one for each people. Each has its own heading on the skills page and its own colour on scrolls.
- **Lesser Colonoscopy** (Magik): one target yelps and hops away. You see its health and armour, and may find something it swallowed.
- **Greater Colonoscopy** (Magik): the same for a whole group, and it flushes out their good effects.
- **Key facts stand out** in every skill's description, on scrolls and on the skills page.
- **Test:** the client launch test casts both spells and checks every spell's scroll and price.
- **Provisional:** all numbers, and that anyone can learn any spell while your own people's magic costs 25% less.

# Villagers are the common people

Author: Claude. Asked for by GOD/Noxys (26 Dec 2026). Numbers: `docs/CREATURE_LIVES.md`.

- **Commoners:** nearly every villager has the body of an untrained player and half a new player's Tao, for life.
- **Some are born for more:** 1 in 40 is gifted and 1 in 400 a hero. They grow, and they fight for their village.
- **They talk:** hurt one and the rest run and know your name. They avoid you, and won't trade after a murder. Emeralds or a rescue mend it.
- **Test:** `TaoTest` checks the odds; the server launch test checks stats, warnings, running, grudges, amends, rescues and a gifted villager winning a fight.
- **Provisional:** every number and the names Commoner and Peasant.

# Elves can become vampires

Author: Claude. Chosen by GOD/Noxys (26 Dec 2026). Rules and numbers: `docs/EVOLUTIONS.md`.

- **An elf who drinks humankind's blood 20 times becomes a vampire.** Sneak and use an empty hand on a villager or illager who is asleep or nearly dead, or on such a player where fighting is allowed.
- **Feeding is deliberate:** it takes a second and a half of standing still. Moving or being hit breaks it off, and nobody can feed in the middle of a fight.
- **Vampires** regenerate after every feed. They keep an elf's mana and are stronger, faster and tougher. They see in the dark and can bite villagers and illagers who are awake.
- **The price:** sunlight burns them without a helmet, light hurts more, and only blood feeds them.
- **Test:** the client launch test turns an elf drink by drink. `/evolve <players> vampire` skips the drinking.
- **Provisional:** the look and every number but the idea.

# Dragon hearts turn humans into dragons

Author: Claude. Chosen by GOD/Noxys (26 Dec 2026). Rules and numbers: `docs/EVOLUTIONS.md`.

- **Dragon hearts can be eaten.** Eight turn a human, elf or halfling into a half-dragon; an Elder's heart is enough by itself. A heart now shows which rank of dragon it came from.
- **It happens slowly,** over up to three Minecraft days of play: a surge of mana that keeps growing, then scales, then a lizardfolk's body, then horns and wings.
- **It gives dragon magic:** Dragon Eye and Dragon Claw with the scales, Dragon Breath as lizardfolk, wings at the end. The kind of heart eaten most decides the element.
- **Test:** the client launch test eats its way through every stage. `/evolve <players> lizardfolk` or `dragon` skips the hearts.
- **Provisional:** the look and every number.

# Important facts stand out

Author: Claude. Asked for by GOD/Noxys (26 Dec 2026): "bold and highlight important info", because many players only skim.

- **The White Room** lists what each body gives in bold: gains in green, losses in red, names and amounts in gold. The stories come last.
- **Race messages** in chat (undead, dragon hearts, waking up in Eternia) do the same.
- **For new texts:** `eternia.text.Emphasis` colors `**key facts**`, `{+gains}` and `{-losses}`, and picks out amounts by itself.

# Elves and halflings are born

Author: Claude. Chosen by GOD/Noxys (26 Dec 2026). Rules and numbers: `docs/EVOLUTIONS.md`.

- **Some humans are born elves or halflings,** 12 in 100 each. Nobody picks it: the White Room shows it under Humankind, and a reroll rolls it again.
- **Elves** have four times a human's mana and it refills fast, but half the stamina and a weaker body. Their long ears take the colour of the player's skin.
- **Halflings** have almost no mana, but double stamina, more health, a stronger arm and quicker feet, at 70% height.
- **Both can catch the infection** and are cured back into what they were born as.
- **Test:** the client launch test checks the odds and every stat. `/evolve <players> elf` or `halfling` for trying them.
- **Provisional:** every number but the odds.

# Players can turn undead

Author: Claude. Chosen by GOD/Noxys (26 Dec 2026). Rules and numbers: `docs/EVOLUTIONS.md`.

- **A human killed by a zombie or ghoul can rise as a ghoul,** with a villager's odds: never on Easy, half the time on Normal, always on Hard.
- **Ghoul players** have paralysing claws and are left alone by the undead, but only meat and kills feed them. An hour without either and they rot to a skeleton.
- **Skeleton players** never hunger and shoot harder, but are frail and burn in sunlight. Regeneration brings the flesh back.
- **Human again:** Weakness and a golden apple, or take 1,000 Tao from kills and sleep.
- **Test:** the client launch test takes a real player through every step. `/evolve <players> ghoul` skips the dying.
- **Provisional:** the look and every number.

# Piglins and hoglins with instincts

Author: Claude. Asked for by GOD/Noxys (26 Dec 2026). Rules: `docs/CREATURE_LIVES.md`.

- **Piglins hunt when hungry,** about once a day, and the tribe shares the kill. Pork fills them too.
- **Hoglins guard their young:** hurt one and the grown ones nearby attack.
- **Both fear death** and run once when badly hurt.
- **Both remember** a player they ran from for two days: wary when alone, out for revenge with friends, even against gold armour. Gold (piglins) or crimson fungus (hoglins) ends the grudge.
- **Test:** the server launch test checks hunting, sharing, pork, running, grudges and the herd.
- **Provisional:** every number.

# Ghouls: zombies that fed

Author: Claude. Chosen by GOD/Noxys (26 Dec 2026). Rules and numbers: `docs/EVOLUTIONS.md`.

- **A zombie that eats three times becomes a ghoul** instead of rotting. Ghouls never spawn by themselves.
- **Its claws paralyse** for 1.5 seconds, at most once every 10 seconds per victim. It hunts people and animals, and sunlight doesn't burn it.
- **A ghoul that starves** rots to a skeleton, and still remembers who it was in life.
- **Test:** the server launch test feeds a zombie villager into a ghoul, checks its claw, starves it and brings it back.
- **Provisional:** the look and every number.

# The dead rise, rot and come back

Author: Claude. Chosen by GOD/Noxys (26 Dec 2026). Rules and numbers: `docs/EVOLUTIONS.md`.

- **Villagers and illagers who die rise as zombies** half a minute later, unless you bury them (put a block where they fell) or they burnt or were blown up.
- **Undead that don't eat rot to bone** after 3 Minecraft days: zombies to skeletons, husks to parched, drowned to bogged.
- **Regeneration puts flesh back on a skeleton.** If it used to be a person, Weakness and a golden apple then bring back the same villager, with the same job and trades.
- **The soul goes with them** through every change, with its age and growth. This now also holds for Minecraft's own changes, such as a zombie that drowns.
- **The 16 monsters that never vanish have to earn it.** When every place is taken they hunt each other, and newcomers hunt them. The winner eats the loser and takes the place.
- **Awakened creatures** keep their rank when they change form, and no longer use up one of the 16 places.
- **Soul Sight** tells you who an undead used to be, and whether it is starving.
- **Command:** `/evolve <creatures>` skips the wait, for testing.
- **Test:** the server launch test plays a villager through death, rotting, regrowing and the cure, and a newcomer through winning a place.
- **Provisional:** every number, and which creature becomes which.
- **Not yet:** wraiths, and players changing race.

# Dragonkind shields, trinkets and eggs redrawn

Author: Claude. Asked for by GOD/Noxys (26 Dec 2026) and approved the same day.

- **Six shields, six shapes:** a horned scale shield with a flame, a golden sun, a cut crystal, a mossy slice of trunk, layered feathers, and a skull over ribs. They are now shown facing outwards in the right hand too.
- **Brooches, talismans and lenses** have their own design for each element.
- **Eggs of all twelve elements** match the dragons that hatch from them. A placed nest egg is now a 3D egg in a nest of its home, instead of the black vanilla dragon egg, and the marks on ten of them shine at night.
- **Unchanged:** stats, recipes, hatching and the size you bump into.

# Dragon parts redrawn

Author: Claude. Finishes the redraw asked for by GOD/Noxys (26 Dec 2026), who picked the plucked eyeballs.

- **Scales, claws, eyes, hearts and blood of all twelve elements** carry the colours and markings of their dragon: cracked rock for fire, mossy bark for earth, and so on. Only the icons change.

# Creatures that live, grow and think

Author: Claude. Chosen by GOD/Noxys (26 Dec 2026). Rules and numbers: `docs/CREATURE_LIVES.md`.

- **Every creature grows by itself,** from living and from the Tao of what it kills, even while its area is unloaded. Stronger souls mean tougher, slightly bigger creatures and a better prize.
- **Limits:** animals stop at 3 times their birth Tao and monsters at 5. Dragons have no limit.
- **A monster that kills you grows from it** and stays in the world. At most 16 seasoned monsters per dimension are kept.
- **Instincts:** predators hunt only when hungry, herds scatter together, hurt animals remember you, and badly hurt monsters with a mind run once and call for help.
- **Soul Sight** can tell the old, the well-fed and the killers of players apart.
- **Test:** `TaoTest` checks the growth rules; the server launch test checks growth, meals, saving, hunting, herds, fear and the limit on kept monsters.
- **Provisional:** every number and which creatures count as predators, prey or mindless.

# Wild dragons in every home, and dens that fight back

Author: Claude. Chosen by GOD/Noxys (25 Dec 2026). Details, homes and all 24 lair actions: `docs/WILD_DRAGONS.md`.

- **All twelve elements live in the wild,** each only in its own home: water dragons over the open sea, ice dragons in the snow, fire dragons in badlands, deserts and the Nether, and so on. Lightning and Thunder only come in rain. Before, only six elements appeared, anywhere on the surface.
- **They are rare.** About one per 45 minutes of play instead of one every 6, never within 500 blocks of world spawn or 400 blocks of another dragon.
- **Older dragons live further out.** Younglings near the start, Titans only beyond 4,000 blocks. One in four Prime or older dragons brings a mate.
- **You hear them arrive,** and from which way.
- **Every wild dragon makes a lair** near where it lands: a dug den, a nest where it can't dig, or a reef it raises from the sea.
- **Lair actions:** fight a Prime or older dragon in its den and the den attacks too, every 6 seconds. Two actions per element, each with a warning that says how to dodge.
- **At home it is more legendary:** one more Legendary Resistance and Legendary Action.
- **Fire dragons no longer burn, and water dragons no longer drown.**
- **Commands:** `/dragonkind wild [species]` and `/dragonkind lair <dragon>`.
- **Test:** the server launch test runs all 24 lair actions against a foe who stands still and one who dodges.
- **Provisional:** every number, the homes and the names.

# Dragon breath that looks like anime

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026): "i want to feel like im in an anime or cartoon and the dragons breath is coming right at me".

- **The breath is drawn again.** The stream had been missing since the move to 26.3; only a few particles showed where it was.
- **Cartoon style:** hard bands of colour inside an ink line, white-hot in the middle, with hand-drawn pieces tearing off it.
- **Four beats:** the dragon pulls streaks of its element into a ball at its jaws, the ball shrinks to a bright glint (your cue to dodge), the stream bursts out with shock rings, and it splashes where it lands.
- **Seen from inside:** a flash, a black frame with speed lines, then a tunnel of the element rushing past, tongues licking in from the edges of the screen, a shaking camera and a slight zoom. The vanilla "Distortion Effects" option turns all of the screen effects down or off.
- **Twelve different breaths,** in the colours of `docs/EFFECT_RULES.md`: flames, crystals and snowflakes, a beam with halos, a black stream with a pale rim, wind blades, boulders, a spiralling torrent, forked bolts, rings of sound, bubbling acid, rings and eyes, and skulls in purple smoke.
- **Half-dragon players** breathe the same way, in the colours of their exact affinity.
- **Only looks change:** damage, reach, timing and what it does to blocks are the same.
- **Test:** the launch test has a dragon breathe on a husk, checks that it hurts only at the right moment and only inside the cone, and that the stream was drawn.
- **Not looked at yet:** a real fight with a moving dragon, the sweeping breath, the largest and smallest dragons, several dragons breathing at once, and shader packs.

# Tornadoes and magical skies

More hidden sights for skills shot steeply into open sky. Nothing in the game explains them; players find them.

- **Tornado:** a wind skill into a thunderstorm, or after a fire skill into damp air. Five layers of torn pixel wind, each turning against the one inside it, hang from a turning cloud over rolling dust, with real blocks flying round them. The picture is drawn by `tools/generate_tornado.py`. For about 25 seconds it wanders off the way you looked and tears a scar about 11 blocks wide and up to 3 deep: trees, plants, dirt, sand and gravel go, without drops; stone stays. It spins monsters 14 blocks up, flings them, and deals 4 damage a second.
  - **What is safe:** anything within three blocks of something built, trunks without grown leaves (log cabins), placed leaves, ground beside water, places you may not dig in, and everything when the `mob_griefing` rule is off. You, your allies, animals, villagers and anything under a roof are left alone. Other players are only taken where you may fight them. One tornado per player and three per server.
  - **Weak computers:** Particles on Decreased or a low frame rate draws two or three layers and fewer flying blocks. A busy server tears more slowly.
- **Dust devil:** a wind skill after a fire skill into dry air. Harmless.
- **Blowing rain away:** a wind skill into plain rain opens a hole in the clouds.
- **Rainbow:** appears by itself opposite a low sun, when sunlight meets falling water (a drizzle you made, or a storm you burned a hole in).
- **Northern lights:** a light or lightning skill into a clear, cold night.
- **Shooting stars:** a darkness, space or gravity skill into a clear night.

The sights in the sky are a few flat shapes with no particles, and the Particles setting on Minimal hides them. The tornado always shows, because it can hurt. `/skillweather clear` ends all of them and `/skillweather off` keeps them away.

# Hidden science in the sky

Author: Claude, from GOD/Noxys's idea (26 Dec): "shooting water into the sky should make it snow  shooting fire in the sky should clear the clouds or make it rain ... these little things that show science is still a thing in this world makes the elements feel more real".

Water, fire and ice skills aimed steeply up into open sky, with a reach of 6 blocks or more, now do what they would really do. The game never explains it, so players can find out for themselves (**spoilers below**).

- **Water:** where it is cold it freezes on the way down and falls as snow, like a snow cannon. In mild air it is a drizzle that waters fields and puts out fires. In desert heat it dries up before it lands.
- **Fire in the rain** burns a hole in the clouds: the rain stops and the sky turns blue for anyone standing under it, for 90 seconds.
- **Fire into damp air** lifts it until it rains a few seconds later, like the clouds over a great wildfire. Damp means a humid biome, a river, the sea, or water someone just shot up there. Into dry air: nothing.
- **Ice** seeds the clouds: falling rain turns to snow, and damp air gives up a shower. The snow only settles where it is cold.
- **They combine:** cool the ground with an ice skill first and water falls as snow even in spring. Water and then fire makes a shower in places that are usually too dry.
- **Same limits as the weather skills below:** one sky area per player, about 24 drops or flakes for everything together, the Particles setting and frame rate obeyed, `/skillweather clear` and `off` work on it. The server's real weather never changes.
- **CI checks** every answer the sky can give, that drizzle waters and puts out fires, that warm rain leaves no snow, and both combinations. Pictures: `-Deternia.smoke.weather=sky`.
- **PROVISIONAL:** every size, time and limit.

# Skills that change the weather

Author: Claude, for GOD/Noxys (26 Dec): "i really want this to be done correctly if visually are too much players will resent the weather. Or if its too laggy they will ask me to clear it."

- **Ice area skills** (Blizzard, Frost Nova, Frostfall, and Freeze Solid at its stronger stage) lay one layer of snow on natural ground and freeze still water around them.
- **Fire area skills** (Flame Wall, Meteor, Conflagration, Heatwave and the like) melt snow and ice. They never set the land on fire or dry up water.
- **It is small and short.** An area reaches 4 blocks past the skill (8 to 16 blocks) and lasts about 1.5 to 2 minutes. Then the snow and ice the skill made are taken away again. Casting again renews or moves your one ice area and one fire area. Ice against fire: the newer skill wins the ground.
- **Easy on the eyes:** about 24 snowflakes at most, or fewer embers, however many skills are cast, none within 3 blocks of your face. No new rain, fog, sound or screen effect. If it is already raining, the rain turns to snow over an ice area and stops over a fire area.
- **Easy on the computer:**
  - The Particles video setting is obeyed: Decreased halves the flakes, Minimal shows none. Under 40 frames a second they are halved, under 25 there are none.
  - Blocks change in one batch a second, at most 16 columns an area and 64 for the whole server. A server slower than 45 ms a tick skips its turn.
- **Safe:** nothing changes within 3 blocks of a build, in caves, under a roof or outside the overworld. A skill's cold or heat never causes Exhaustion, but a fire skill can shelter you from extreme cold and an ice skill from extreme heat.
- **For operators:** `/skillweather clear` ends all of it and puts the land back at once. `/skillweather off` and `on` switch it for the whole server.
- **CI checks** that ice covers and freezes, builds stay clean, fire melts, the land is put back exactly, casting again adds nothing and the off switch works. For pictures: `-Deternia.smoke.weather=true` (`eternia.dev.WeatherShots`).
- **Not done:** The One's authored legendary scenes, dragon breath and Mythic abilities leave no weather yet. If the server stops mid-skill, leftover snow melts at the season's own slower pace.
- **PROVISIONAL:** every size, time and limit.

# Every Dragonkind element has its own armour shapes

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026): "a little diversity in the armours". Approved the same day.

- **Normal armour:** light has a sun on the chest and small wings on the shoulders, ice cut crystal and shards, earth vines on bark and leaves, air folded feathers, darkness ribs and hooked claws.
- **Light armour:** a clean cloak with a sun, a frozen hem and fur, a cloak of leaves, two swallow tails with feathers, and rags with bone spikes.
- **Heavy armour:** gold wings and a tabard, icicles, stacked slabs, long folded feathers, and horned skulls over a torn skirt.
- **Unchanged:** fire keeps its look, and every helmet stays as it was. Stats and recipes are the same.

# Wing item icons match the suits

Author: Claude. From GOD/Noxys's V0.44 list, following "i want the wings to match the dragon redesigns" (25 Dec 2026).

- **Twelve new inventory icons.** Each shows its suit from behind: the dragon's kind of wing (feathers, torn skin, moss, false eyes...), its colours, its glowing edge and its own tail tip. The old icons were one shape in twelve colours.
- **They stay in step with the suits.** `tools/generate_wing_icons.py` takes its colours from `tools/generate_wing_suits.py`.
- **Not changed:** the folded wings seen in the hand or lying on the ground still have the older look.
- **Waiting for GOD/Noxys's look.**

# Wing powers you can see and hear again

Author: Claude. From GOD/Noxys's V0.44 list: psychic wing effects and light wing healing (25 Dec 2026).

- **Fixed: no wing power was ever drawn.** Since the move to Minecraft 26.3 the powers of all 12 wing sets and the Ascensions worked, but nothing showed them and their sounds were missing. They are drawn and heard again (`ImpactView`, `sounds.json`, using Minecraft's own sounds). Dragon breath, steps and wingbeats have sounds again too.
- **Psychic wings:** rippling rings run out to the power's real reach, a dome of rings and shards turns around the wearer, and rings close on every foe that is gripped. Arrows sent back are marked and heard.
- **Light wings:** a golden wave runs out to the real reach, with light shafts and a sunburst. Everyone healed gets a halo.
- **Light never heals enemies:** not monsters, not creatures hunting a player, not other teams, and not whoever the wearer is fighting. It only goes off when someone nearby is hurt.
- **Easy to tune:** the light and psychic numbers are together in `WingBalance`. None of them changed.
- **Test:** the launch test checks who light heals and leaves alone, and that psychic pushes and slows a foe, spares a cow and sends an arrow back.
- **Not tested:** how it looks to a second player.

# Mimics

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026). Details: `docs/MIMICS.md`.

- **Three mimics:** the Lockjaw (chest) steals a snack from your pack, the Crackpot (pot) stings and runs, and the Earworm (jukebox) gets a tune stuck in your head.
- **They hide as the real block,** so they match any resource pack. One unopened loot chest or pot in 20 is a mimic, and wild ones settle near players now and then.
- **They creep closer when nobody is looking,** and hide again if you get away.
- **You can catch them out:** lids lift, pots wobble, and sneaking while you stare rolls a d20 Perception check.
- **Commands:** `/mimic hide <kind>`, `/mimic wild <kind>`, `/mimic find`.
- **Test:** the server launch test checks hiding, waking, saving, loot, creeping and the Perception roll.
- **Provisional:** all names, numbers and chances.
- **Not looked at yet:** the lid, wobble and tune tells on screen, creeping with a real player, and two players together.

# Ice, earth, air and darkness Dragonkind sets redrawn

Author: Claude. Approved by GOD/Noxys (25 Dec 2026).

- **All nine weapons and three armour weights of each element** in the new style, so every Dragonkind set now has it.
- **Each element has its own helmets:** ice a crown and a ridge of ice, earth antlers and ram's horns, air swept feathers, darkness four horns and a broken crown of bone.
- **Colours follow the redesigned dragons:** mossy bark for earth, teal and pearl for air, violet, black and old bone for darkness.
- **Two-handed holds** for every scythe, greatsword and spear.

# Mythical beasts: Aurelith, the Living Hoard

Author: Claude. Asked for by GOD/Noxys (26 Dec 2026). Details: `docs/MYTHICAL_BEASTS.md`.

- **The first mythical beast:** a one-of-a-kind dark dragon, 22 blocks long, with gold veins and gold and amethyst growing out of its back. The veins and crystals glow brighter the more energy it holds.
- **A fight about its savings:** it plants crystals that earn it energy, calls them home, and bursts at 100%. Break its crystals to leave it Bankrupt and open to triple damage.
- **Called by a ritual:** lodestone, four gold blocks, four amethyst blocks and a Down Payment. One per world, and it rests seven days after a defeat.
- **New items:** Down Payment, Spare Change and the Trust Fund, its heart.
- **Commands:** `/mythical summon aurelith` and others in the details.
- **Test:** the server launch test runs the rite, the Overdraft with and without cover, and Bankrupt.
- **Not tested:** several players together, shader packs, and rough terrain.
- **Provisional:** the name, all numbers, the seven days, and that it never appears by itself.

# Dragon bodies: four builds, and a home for every element

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026). Details: `docs/art/DRAGON_MODELS.md`.

- **Every dragon has a build.** Tanks are bulky and hard to kill, Blitzers thin and fast, Reavers hit hardest, and Powerhouses are huge and strong at everything. One dragon in ten is a Powerhouse. The build shows in the dragon's name.
- **Every element adapted to its home.** Water dragons are finned and webbed, ice dragons furred, earth dragons grow moss and antlers, and so on: 48 looks with glowing marks at night.
- **Eggs usually take after a parent.** Powerhouses are always born by luck.
- **Older worlds:** dragons already there get a build the first time they load.
- **Commands:** `/dragonkind summon <species> <stage> [build]`.
- **Replaced:** the three old body shapes, their twelve skins and their tools. The `build_dragon` sample is gone.
- **Test:** the server launch test checks all 48 looks, the strengths, saving, old saves and what eggs inherit.
- **Known limit:** grown dragons are written with 10,000 health or more, but Minecraft stops them at 1,024. That was already so and is unchanged here.
- **Provisional:** all strengths, odds and homes, and the name Reaver.

# Fire and light Dragonkind sets redrawn, and big weapons held in both hands

Author: Claude. Designs approved by GOD/Noxys (25 Dec 2026).

- **New fire and light sets:** all nine weapons and the light, normal and heavy armour of both elements, as icons, held models and worn armour. The other four elements keep their old look for now.
- **Armour with a shape:** normal armour has bone spikes and horns (light: a sun halo). Light armour is a hood, scarf, cape and one scaled shoulder. Heavy armour is layered plates with hanging shoulder guards, a skirt and a crest (light: a plume and sun rays).
- **Weapons:** long, thin blades. The short sword is now a jian, and the scythe has a bent handle with a second grip.
- **Scythe, greatsword and spear in both hands:** each has its own rest pose and swing (a sweep, an overhead cut and a thrust), with or without Fresh Animations. The off hand must be empty, otherwise the weapon is held in one hand as before. First person is unchanged.
- **Only looks change:** damage, speed, reach and recipes are the same.
- **Not looked at yet:** armour stands and mobs wearing the sets, sitting, crouching or flying in them, a player cape under the light set's cape, left-handed players, and two players together.

# Reward fix: dying no longer reopens satchel claims

Author: Claude.

- Dying used to erase the record of claimed rewards, so a player could claim the daily satchel again the same day, lost their daily streak, and could be given a second Starter Satchel.
- Claims and streaks now survive death. Those saved by older builds are carried over.
- CI claims, dies and tries again on a real server, and fails if a second satchel is given.

# Swordplay: turning arrows aside, ground stabs and wall slides

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026). Full rules: `docs/COMBAT_MECHANICS.md`.

- **Turn arrows aside:** hold right-click with any sword. Projectiles from the front do nothing; blows, magic and explosions still hurt.
- **Stab the ground:** hold C to drive the blade in and slow knockback.
- **Slide down a wall:** hold C while falling beside a wall. The slower you end up, the less the fall hurts.
- **The Codex guide page scrolls.** Its last entries were cut off below the edge.
- **Everyone sees it:** the sword points into the ground or wall, in first and third person, with debris from the block.
- **Hands on the sword:** each move poses the whole body. The guard holds the blade across the chest with the free palm behind it, the ground stab is a low lunge with both hands on the hilt, and the wall slide hangs from the blade with the feet and free hand braced on the wall. Left-handed players get the mirror image.
- **Works with Fresh Animations:** that pack repaints the player's pose every frame, which had left the arms hanging while the sword turned. The sword poses are now laid over it. The mod that runs it (Entity Model Features) stays optional.
- **Test:** the launch test takes real hits on raised swords, checks that shields, torches and food keep right-click, and checks the stabs beside real blocks.
- **Provisional:** the key and all numbers.

# Four Legendary abilities, and what Group Project and Terms and Conditions grow into

Author: Claude. The four approved as Legendary by GOD/Noxys (25 Dec 2026), who asked for a company and a court and left the names to Claude.

- **Creation can now roll four Legendaries,** the first in the game. A Unique changes a fight; a Legendary changes the whole place for everyone in it, you included.
- **House Rules** (WARD): claim the land within 24 blocks of one real door.
  - *Welcome Home*, *House Rules* (ban fire, flying, healing, shooting or digging), *Shoes Off* (all gear counts as plain iron), *Get Out* and *Because I Said So*.
  - Every rule binds you too. If the front door breaks, the home is gone and you are stunned. Away from home you can do very little.
- **Not Today** (ENDURE): delay a death, pass it on or hurry it along.
  - *Not Today*, *Somebody Has To*, *Five More Minutes*, *Last Call* and *Everybody Lives*.
  - A delayed death still lands after 15 seconds unless someone almost dead takes it, and each one costs a heart until you sleep.
- **Local Forecast** (THUNDER): trade the weather overhead with the weather somewhere else.
  - *Change of Plans*, *Direct Hit*, *Eye of the Storm*, *Snow Day* and *Act of God*.
  - It only uses weather that is already there, it hits friends too, and a roof stops it. Act of God uses up the storm and doesn't break blocks.
- **What Are the Odds** (BALANCE): move luck around.
  - *Lucky Me*, *Jinx*, *Beginner's Luck*, *Double or Nothing* and *What Are the Odds?*
  - The luck you take is followed by as much bad luck. Luck can't be saved.
- **Group Project evolves into Me, Incorporated.** *Now Hiring* makes five bodies. *Hostile Takeover* buys out a beaten foe, which fights for you for wages in health. Being split slows your skills half as much.
- **Terms and Conditions evolves into See You in Court.** *Court Is in Session* stops every blow nearby for 10 seconds. *Verdict* makes a foe pay back the wounds it gave you.
- **The four Legendaries evolve to Mythic** as Territory, Death, Weather and Probability Lordship. Their two evolved skills each are simple attacks for now.
- **Trying one:** `/eternia_ability power_house_rules 100` (or `power_not_today`, `power_local_forecast`, `power_what_are_the_odds`), then `/eternia_ability evolve` for the next form. Operators only; it replaces your current ability.
- **CI checks:** the client launch test runs 41 more checks, then plays five scenes live for screenshots.
- **Not tested yet:** two real players using Beginner's Luck, someone else's home or a contract together.
- **PROVISIONAL:** every name and number, and the icons, which borrow existing glyphs.

# Enchantments you can see

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026): use the ability visuals so enchantments feel real.

- **Held items show their enchantments**, in first and third person, on players, creatures and armour stands. Small glowing pixels grow from the item's own outline, so any sword, bow, tool or modded weapon works without new art. An item shows its two most striking enchantments.
- **Hits show what the enchantment did:** flames for Fire Aspect, a pillar of light for Smite (undead only), rings of air for Knockback, a gravity well for a Density smash, and so on.
- **Arrows, tridents and fishing hooks leave a trail** for enchantments such as Flame, Punch, Infinity and Channeling.
- **Armour answers only when it works:** Fire Protection flares in fire, Blast Protection against explosions, Thorns raises spikes when it strikes back, Feather Falling pushes out air on a hard landing.
- **Also shown:** Looting, Fortune, Silk Touch, Mending, Lunge, Sweeping Edge, Riptide, Frost Walker, Depth Strider, Soul Speed, Swift Sneak, Respiration, Aqua Affinity and Luck of the Sea.
- **Colours come from the elements** in `docs/EFFECT_RULES.md`. Looks are data: `eternia/registry/enchantment_visuals.json`. Enchantments from other mods get a look from their name.
- **Visual only:** no damage, drop or balance changes.
- **Turning it down:** the Particles video setting halves the held effects on Decreased and hides them on Minimal.
- **Fixed for abilities too:** rendered effects now fade out as transparency. Since Minecraft 26.3 they turned black as they faded.
- **PROVISIONAL:** which element and motion each enchantment has is Claude's choice.

# Four Unique abilities with rules of their own: Heavyweight, Lights Out, Group Project, Terms and Conditions

Author: Claude. Asked for and rated Unique by GOD/Noxys (24 Dec 2026).

- **Creation can now roll PULL, HIDE, SPLIT and BIND.** Each has one ability of five skills. An older character with one of these Words gets the new ability and keeps every old skill they had opened.
- **Heavyweight** (PULL) moves weight; it never makes or saves it.
  - *Take a Load Off* floats a creature while you carry its weight. *Put That Down* drops the heaviest nearby thing's weight on a target. *Not Moving* borrows weight from the ground. *Wrong Way Down* makes a wall or ceiling your floor. *Everybody Down* pins up to four foes, and you.
  - Press the same key again to let go. Hold too long and it drops on you.
- **Lights Out** (HIDE) uses darkness that is already there.
  - *Lights Out* covers lamps without changing the blocks. *Where Was I?* makes a creature forget you. *Nobody Saw That* hides an ally, chest or door until light reaches it. *Tag Along* rides unseen in a creature's shadow. *Not My Shadow* leaves a decoy.
  - Stronger in real darkness only. Bright light dazzles you after your patch lifts, and light attacks end hiding.
- **Group Project** (SPLIT) is one person in two bodies, or three from level 50.
  - *Split Up*, *Tag, You're It*, *Take One for the Team*, *Pile On* and *Pull Yourself Together*.
  - Health and strength are divided, never added. A body that dies takes its share of your health until you sleep. If the body you are in dies, you go on in another. Gear on the other bodies is a picture and never drops.
- **Terms and Conditions** (BIND) makes deals that bind both sides. Attacking you is a signature.
  - *Shake On It* (truce), *Fine Print* (ban running, shooting or healing), *Partners*, *Just You and Me* (duel) and *Breach of Contract*. Sneak and press to change the ban or the punishment.
  - Breaking your own deal costs double and silences your contracts for 30 seconds.
- **A skill that can't work says why and costs nothing.**
- **Trying one:** operators can use `/eternia_ability power_heavyweight 100` (or `power_lights_out`, `power_group_project`, `power_terms_and_conditions`; any ability id works). It replaces your current ability.
- **CI checks:** the client launch test runs 37 checks on the four, then plays them live for screenshots. The data check makes sure every skill marked as code has code.
- **Not in yet:** the camera stays upright on walls, only creatures (not players) can carry you in their shadow, and Group Project and Terms and Conditions have no evolved form until GOD/Noxys names them.
- **PROVISIONAL:** every number, the evolved skills of the other two, and the icons, which borrow existing glyphs.

# Real abilities: 59 of them, with batteries and weaknesses

Author: Claude. Rules, terms and the ability list approved by GOD/Noxys (24 Dec 2026).

- **Creation rolls abilities, not skills.** The 184 small packages of 61 Words (Ignition, Fire Projection, Thermal Protection...) became the skills of 61 abilities (Fire Generation...). A soul is born with one skill.
- **Abilities have levels, 1 to 100,** gained by using their skills. New skills open at levels 10, 25, 50 and 75, which take the same 25, 100, 250 and 500 casts as before; level 100 takes 1,000.
- **Evolving at level 100:** an Evolve button on the Skills page. Emission becomes Generation and Control becomes Manipulation; Generation becomes **Embodiment**, Manipulation **Lordship** and a living battery **Vessel** (names chosen by GOD/Noxys).
  - You keep every skill, each skill is a quarter stronger, and the level starts again at 1. Each form opens two new skills, at levels 10 and 50 (160 new skills in all).
  - Embodiment, Lordship and Vessel add one passive from the Word, without naming it: fire stops burning you, falls stop hurting, and so on.
- **16 powers are skills, not abilities** (GOD/Noxys): Healing, Predator Instinct, Danger Detection, Weakness Inducement and the other healing, sense, body, mind and curse powers. Creation no longer rolls them and they never evolve. A character born with one keeps it. Their skills are now taught by abilities they fit, at levels 10 to 75: Water Manipulation can learn Mending Touch, Sound Control can learn echolocation. One skill may come from several abilities.
- **Two new abilities suggested by GOD/Noxys:** Flesh Control (Epic) and Bio-Organic Manipulation (Unique), with healing among their skills.
- **12 more abilities with new skills**, so ten Words offer two or three: Fire, Ice, Light, Water, Earth, Heat and Force-Field Manipulation, Heat and Electricity Generation, Electric Capacitor, Flower Control and Echolocation.
- **The terms are ranks:** Emission and Control are the lesser forms (Rare and Epic), living batteries sit in the middle (Epic and Unique), and Generation and Manipulation start at Unique.
- **The power rule:** nobody makes and stores the same thing. A battery never fills from its own skills.
- **Batteries** hold up to 100 energy, shown in a meter on the right.
  - They fill from matching hits (which then hurt a quarter less) and, for some, from the world: sun, heat, lightning.
  - One skill spends 25 at most, for up to double power. An empty battery hits at 60%.
  - Energy leaks away in about five minutes, a long sleep empties it, and changing ability loses it.
  - A teammate who emits or generates a matching energy can add 15 by looking at you while casting in a fight. Fire can't fill an ice battery.
- **Energy Absorption differs from soul to soul:** three compatible energies, taken from hits and from the surroundings. They sit either in three tanks of 50, which keep their element, or in one mixed tank of 100, which has none.
- **Weaknesses are real:** each ability is weaker in some place or against some target (60% power, and a place also doubles the recharge), or has a small price. Some are stronger near a source (150%). The creation screen and Skills page list them from the rules themselves (`eternia.progress.Builds`).
- **Characters made before this** keep every skill they had unlocked, and their mastery, and now have the whole ability.
- **CI checks:** the client launch test runs 38 battery, weakness and evolution checks; `tools/validate_word_abilities.py` checks the list.
- **PROVISIONAL:** all these numbers, the rarities, the order skills open in, the descriptions and all new skills and passives.

# Mythic ability engine: Déjà Vu, Personal Space and BULLSHIT

Author: Claude. Asked for by GOD/Noxys (24 Dec 2026).

- **Mythic tier only.** Every other rarity keeps its own costs. A Mythic ability uses no Mana, Tao or Stamina.
- **Charges and strain:**
  - Four charges. A night's sleep refills them and clears strain. A minute of sitting still eases strain by 1d4.
  - Each use adds strain (0 to 10), then rolls a d20 against it: 5% backlash at 0-2, 15% at 3-4, 25% at 5-6, 40% at 7-8, 60% at 9, 100% at 10. Backlash takes 3 strain off.
  - **Overclocking:** each missing charge costs 1d6 health and 2 more strain, and always malfunctions.
  - The meter sits on the right of the screen and survives death and logging out.
- **Malfunctions:** a table of 20 each for Time, Space and Reality, from the D&D sheets. 19 gives a charge back with a catch; 20 gives two charges back and clears the strain.
- **Ranks I to V** come from use (10, 25, 60 and 120 uses). Advanced skills unlock at Rank III and IV; the Skills page shows them locked until then.
- **D&D reactions** (Déjà Vu, Personal Space, Wrong Neighbourhood, Calling Bullshit, Plot Armour) are *readied*: press the key and they wait up to 10 seconds. They cost charges only if they trigger.
- **Déjà Vu** (Time): Déjà Vu, Do That Again, Give Me a Second, Undo (Rank III). You notice when a creature starts hunting you.
- **Personal Space** (Space): Personal Space, Physics Is Optional, Get Over Here, My Own Little World (a saved pocket dimension), Quick Getaway, Wrong Neighbourhood (Rank III). You see exact distances and sense hollow walls.
- **BULLSHIT** (Reality): Calling Bullshit, Trust Me Bro, Plot Armour, Actually... (Rank III), Manifestation (Rank IV). Invisible creatures nearby can't fool you.
- **Rolling one:** character creation now rolls the rarity first, with GOD/Noxys's odds, then an ability of that rarity. The hidden Word follows the ability.
  - Common 1%, Rare 10%, Epic 25%, Unique 35%, Legendary 15%, Mythic 5%, Transcendent 1%. These add up to 92, so Unique takes the other 8 for now.
  - No Common, Legendary or Transcendent ability exists to roll yet. Those rolls give Unique instead, so today it is Unique 60%, Epic 25%, Rare 10%, Mythic 5%.
  - The 128 catalog packages that had no rarity are now draft **Unique**.
  - The offer shows the whole rarity ladder with the rolled one marked, without percentages.
  - A Mythic roll replaces the usual ability package. The roll is saved, so logging out never rolls again.
- **Granting one:** operators can use `/eternia_mythic grant deja_vu|personal_space|bullshit [player]`. A granted Mythic sits beside the birth ability. `/eternia_mythic` also has `status`, `charges`, `strain`, `rank`, `malfunction` and `revoke` for testing.
- **CI checks:** `mythicTest` checks the charge, strain and rank arithmetic. The client launch test plays every skill and all 60 malfunctions with fixed dice, and fails the build if one goes wrong.
- **PROVISIONAL BALANCE:** distances, durations, damage, rank thresholds and the whole of Manifestation (the sheets have no numbers for it).
- **Needs art:** the skill icons borrow existing glyphs, and malfunctions that change how you look (chicken, 2D body, a wandering nose or mouth) use size, sounds and particles for now.

# Skill mastery: skills level up to 100 with use; humans level them twice as fast

Author: Claude. Direction from GOD/Noxys (23 and 24 Dec 2026). Modelled on the idea of Tensura's skill proficiency; no Tensura code or assets.

- **Every skill you cast from a key levels up**, from 1 to 100, for every race. Slow skills gain more per use, and a use in a real fight counts half again.
- **Every level:** +0.25% damage, healing and effect duration, and 0.15% faster recharge.
- **Milestones bring big buffs:**
  - Level 1: 5% stronger
  - Level 10: 5% faster recharge
  - Level 25: 5% stronger, 10% cheaper
  - Level 50: 10% stronger, 5% faster recharge
  - Level 75: 5% faster recharge, 10% cheaper
  - Level 100: 15% stronger, and the skill is mastered
- **At level 100, in total:** 60% stronger, 30% faster recharge, 20% cheaper.
- **Skills almost never evolve;** abilities do. The first that does is **Fire Bolt**: at level 100 it becomes **Fireball**, then **Great Ball of Fire**, then **Incineration Beam** (the last two names are drafts). Each takes over the old skill's key, starts again from level 0, and hits harder from its first use than the mastered skill before it. It waits until your maximum Mana can pay for it. No scroll teaches the evolved ones. More chains are data: `eternia/registry/evolved_skills.json`.
- New data target `line`: everything along the line of sight.
- **Humans** level skills twice as fast, and unlock the skills of their ability package twice as fast.
- **Where to see it:** Codex > Skills shows a bar on every practised skill, and its level, current buff, next milestone and current cost.
- Mastery is saved in the soul journal, so it survives death and restarts. An administrator progression reset clears it.
- **Not included:** casting time (every skill is instant, so there is none to shorten); Word powers used with the Word key, which grow by comprehension; operator playtest profiles.
- Testing in game (operators): `/skilltree mastery <skill> <0-100>`.
- PROVISIONAL BALANCE: every number, and which few skills evolve, is a first playtest value.

# Every wing suit takes after its own dragon

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026): "i want the wings to match the dragon redesigns especially the wings if a dragon has special wing designs i want it for that variant of wing suit". Looks only: powers and numbers are the same.

- **The wings are the dragon's own.** Light and Air have real, separate feathers. Darkness has torn wings on bare bone, Psychic a false eye on each wing, Earth veined leaves with a mossy hem, Water a ray's pale spots, Lightning bolts, Ice frost creeping in from the edge, Acid dripping slime, Poison warning spots, Thunder rolling rings and Fire molten edges.
- **What grows on the dragon grows on the arms:** molten spikes, ice shards, moss, bone spurs, storm puffs, slime sacs, floating crystals or thorns.
- **Tails end like the dragon's:** drum rings for Thunder, a slime sac for Acid, floating shards for Psychic, a scorpion's sting for Poison, and a fluke, feathers, a leaf, streamers, a shard or a bolt for others.
- **Chest and shoulder plates** wear the dragon's hide, belly and glowing sign. The marks shine in the dark.
- `tools/generate_wing_suits.py` draws wings, tails and plates together and replaces the two older tools.

# Dragonkind wing sets are body suits

Author: Claude. Asked for and approved by GOD/Noxys (25 Dec 2026).

- **All twelve craftable wing sets now cover the chest and shoulders too:** scaled breastplates, bone belly plates, a belt that meets the tail, and three overlapping plates with a bone spike on each shoulder.
- **Each set has its element's colours,** in the plain, muted style of the fire scale armour. A half-dragon's own scales and horns still show around it.
- Looks only: no change to armour points, stats, recipes or abilities.
- Original textures (`tools/generate_wing_plates.py`).

# Dragonkind wing sets have tails

Author: Claude. Asked for by GOD/Noxys (24 Dec 2026).

- **All twelve craftable wing sets now come with a tail,** fixed to the wings' spine by a bone plate, so a set reads as a dragon's body rather than a pair of wings.
- **Coloured from each set's own wings,** with six shapes of tail tip shared between the twelve.
- **It moves with you:** it hangs and sways while you stand, streams out behind in flight, bends into turns, drops when you brake in the air and curls around you when the wings wrap.
- **Half-dragons in a set** show the set's wings and tail instead of their own. Their horns and scales stay.
- Looks only: no change to stats, recipes or abilities.
- Original textures (`tools/generate_wing_tails.py`). Run it again after repainting the wings and the tails follow.

# Half-dragon looks: horns, wings, tail and scales

Author: Claude. Asked for by GOD/Noxys (24 Dec 2026).

- **Dragon players now look like it.** They have horns that sweep back from the brow, wings, a tail with spines and a blade, and patches of scales on the cheekbones, shoulders, spine, forearms and shins. The scales also show on the first-person hand.
- **Wings:** folded down the back like a cloak until Dragon Wings unfolds them. They beat in flight and trail at the tips. A worn elytra replaces the wings. A worn Dragonkind wing item replaces the wings and the tail.
- **Twelve colourings,** one for each Tao affinity, chosen by the player's Word. Fire is the default.
- Capes are hidden on half-dragons, because they would hang through the wings.
- Original model and textures (`tools/generate_half_dragon.py`), drawn to `docs/ART_STYLE.md`.
- PROVISIONAL: how much shows all the time.

# Shields that block

Author: Claude. Asked for by GOD/Noxys (24 Dec 2026).

- **The six dragon shields can be raised again.** Since the move to Minecraft 26.3 right-clicking them did nothing, because the game now needs a blocking component that they lacked. They block like the ordinary shield, and their "On block" effects fire again.
- **The Aegis blocks through the game's own system:** at once, with magic included, and an axe can't knock it aside.
- **A raised dragon shield looks raised**, in first and third person.
- **Test:** the launch test raises every shield in each hand and takes real hits. Front blows and arrows must do nothing, and hits from behind or with the shield lowered must hurt.

# New Sacred Relics: twelve from real-world myth, all-new art

Author: Claude. Direction from GOD/Noxys (24 Dec 2026): a fresh start based on real-world myth, with the old relics destroyed in the lore, and new textures because the old ones looked terrible.

- **Twelve new relics:** Mjölnir, Gungnir, Kusanagi-no-Tsurugi, Ruyi Jingu Bang, Tyrfing, Carnwennan, Yi's Sun-Slaying Bow, Aegis, Rod of Asclepius, Xiuhcoatl, Shamshir-e Zomorrodnegar and Sharur. Each has a passive and one power (sneak + right-click). Details and the lore proposal are in `docs/lore/SACRED_RELICS.md`.
- **D&D rules:** powers use the relic's own charges, which all return at dawn, and enemies roll a d20 saving throw.
- **All-new art:** original 32×32 sprites for every relic, the Engraving Core and the Relic Guard, used both in the inventory and in the hand. `tools/generate_sacred_relics.py` draws them.
- **The six old relics are shattered.** They keep their ids, so none disappear from existing worlds, but they are no longer weapons. Craft one alone to salvage an Engraving Core.
- **Where to find them:** Mythic and Legendary satchels and the Fate Cache at unchanged odds, or a themed recipe for each.
- **Test:** the launch test uses every power on a dummy and checks charges, dawn, passives and the shield, and takes screenshots of the relics in hand.
- **Provisional:** the choice of relics, their powers and all numbers.

# Hunting: monster parts, motes, adventurer gear and the bounty board

Author: Claude. Phase 2 of the progression plan. Full tables: `docs/HUNTING_AND_BOUNTIES.md`.

- **Monster parts and motes:** 17 parts (Owlbear Hide, Bulette Plate, Troll Blood and others) and 8 elemental motes drop from Eternia creatures killed by a player. Tooltips say which creatures carry each one.
- **Adventurer gear:** Hunter's armour, Landshark armour, a Magisteel Sword, an Orichalcum Sword, a Troll's-Blood Draught and a Stoneward Tonic.
- **Metal chain:** Magisteel, Pure Magisteel, Orichalcum and Adamantite each gain a second recipe that uses hunting spoils.
- **Bounty board:** four goals per player per Minecraft day, each paying a satchel. Craft one, or find one in a ruined watchtower.
- **Fix, creature drops:** creature loot tables used a key that Minecraft 26.3 ignores, so every drop was always exactly 1. They now give the amounts they were written with.
- CI checks every part drop, crafts every new recipe, and plays a hunt and a delivery from accepting to payment.
- PROVISIONAL NAMES for Aristotle, and PROVISIONAL BALANCE throughout.

# Half-blood physiology: Dragon and Demon Physiology, Humanity's Wish; dragon lore

Author: Claude. Lore and direction from GOD/Noxys (24 Dec 2026).

- **Player dragons and demons are half-bloods:** they have the race's powers while looking mostly human. The new `docs/lore/DRAGONS.md` holds the canon:
  - **The Mother**, High Queen, the source of all dragons;
  - **Ragnar**, Dragon King of Destruction, the strongest dragon alive;
  - the half-blood rule.
  
  It also proposes the culture that grew up after the Dragon Wars: the Accord of Ash, Ragnar's Throne of Cinders, The Mother's Cradle, aeries and hoards, the Rite of Ascension, deed-names, the Emberkin and Draconic. All of this is marked as a proposal for GOD/Noxys and Aristotle to change.
- **Dragon Physiology** (modelled on Tensura's dragon intrinsics):
  - **Passive:**
    - *Dragon Scales:* +4 armour, +2 toughness;
    - *Dragon Body:* +6 max health, +1 attack damage, 12% bigger.
  - **New skills:**
    - **Dragon Eye:** toggle night vision; nearby living things glow when you open it.
    - **Dragon Claw:** bare-handed blows deal +6 damage, plus Strength, for 12s.
    - **Dragon Wings:** toggle real flight (double-jump to fly). Flapping costs stamina, and you get slow falling when you fold them.
    - **Dragon Breath:** a 9-block cone of your Word's element, defaulting to fire.
    - **Dragon's Presence:** weaker creatures falter, slow down and back off.
- **Demon Physiology:**
  - **Energy Body:** double max mana, which refills 3% a second.
  - **Mana Is Life:** at 0 mana you lose health very fast, then die.
  - **Dematerialize:** toggle a ghost form, in which physical damage passes through you, **magic hits twice as hard**, you can't strike, and mana drains.
  - **Mana Sense:** reveals living things within 28 blocks.
- **Humanity's Wish:** every human gets one random bonus skill from a pool of 26. The pool is mostly helpful, sometimes goofy:
  - Rare: Quick Getaway, Mighty Sneeze, Dad Joke and others;
  - Epic: Stink Cloud, Glow Up, Power Nap and others;
  - Unique: Battle Cry, Group Hug, Fire Fingers and others;
  - Legendary: Bulk Up and Sprint Burst.
  
  The roll is fixed per soul.
- **Who gets the skills:** new characters get their race's skills in the White Room, and existing characters get them on their next login. Racial and Wish skills never appear as scrolls or book drops.
- **Not in this update:** visible dragon wings, tail and scales, and demon marks, which need new player-model art. Also still to come: human mastery, and Dragonification.
- CI checks:
  - a dragon's armour, size and wing flight;
  - a demon's doubled mana, and that ghost form blocks physical damage;
  - the Wish pool's odds.
- PROVISIONAL BALANCE: every number is a first playtest value.

# Loot fix: written amounts, enchantments and scroll skills now apply

Author: Claude.

- Minecraft 26.3 renamed two loot table keys and silently ignores the old ones, so satchels, site chests, Fate Caches and gem-cutting rewards always gave 1 of everything, with nothing enchanted.
- Now fixed:
  - satchels and Fate Caches give their written amounts and enchanted gear (the Starter Satchel holds 24 arrows, not 1);
  - site chests give their written amounts;
  - skill scrolls found in loot teach their skill instead of being blank;
  - Legendary Key fragments found in site chests are numbered I, II and III.
- No loot table was rebalanced. Loot is richer than in recent builds because it now follows its own numbers.
- CI rolls these tables on a real server and fails if any table uses the old keys again.

# Fate Cache 2.0: high risk, high reward, found in the wild; bundle-style satchels; eggs in creative

Author: Claude. Asked for by GOD/Noxys.

- **The Fate Cache is now truly high risk, high reward:** about 41% jackpot, 35% doom and 24% pranks. Every result flashes JACKPOT, DOOM or PRANKED on screen.
  - **Jackpots:**
    - a Mythic Satchel (announced to the server);
    - a Legendary Satchel, or two Epic Satchels;
    - a full set of level-30 enchanted diamond armour and a weapon;
    - a five-wave treasure geyser;
    - a flood of XP;
    - a Sacred Relic (announced);
    - near-immortality: a totem, two enchanted golden apples, Resistance III and Strength II for a minute.
  - **Doom:**
    - **launched to the moon**, where half the time fate hands you a water bucket on the way up and half the time it forgot your parachute;
    - an Eternia beast rises to hunt you (owlbear, manticore, troll, basilisk, chimera and others);
    - **a Warden wakes** in the darkness;
    - a creeper ring, an anvil storm, a raiding party with a ravager;
    - four hissing blasts that hurt but never break blocks;
    - a curse of wither, blindness, slowness and hunger.
  - **Pranks:**
    - shrunk to a quarter size, or grown huge, for a minute;
    - swapped places with a random mob;
    - a fake **"You died!"** screen, then "...just kidding" and a cake;
    - a shuffled inventory;
    - teleported up to 400 blocks away, always onto safe ground;
    - raining chickens, angry bees, a field of pink sheep.
- **It looks natural now:** an ancient, cracked, mossy stone with faint gold veins, instead of a crafted-looking cube.
- **It spawns naturally:** sitting on natural ground across the overworld (about 1 in 36 new chunks), set into cave floors (about 1 in 5 new chunks), and sometimes inside dens and watchtowers. Placement depends only on the world seed and the chunk, so it never changes.
- **Satchels were redrawn on Minecraft's bundle shape:** a leather sack with a rolled rim, cloth and ribbon dyed by rarity, and a gold clasp.
- **Eggs are easy to find:**
  - the 70 creature spawn eggs have a new **Eternia • Creatures** creative tab (before, they could only be reached with /give);
  - the Dragonkind tab now shows its dragon eggs without the "Operator Items" setting.

# Character creation: one ability per roll, rarity shown; canon rarity ladder

Author: Claude. Decided by GOD/Noxys.

- The White Room now offers **one ability per roll**, with up to two rerolls, so a soul sees three abilities in all. Before this it offered three choices on every roll, nine in total. Each offer shows its **rarity** next to the name.
- The rarity ladder now matches canon: **Common** (universal skills only) < **Rare** < **Epic** < **Unique** < **Legendary** < **Mythic** < **Transcendent**. Every existing draft rating moved up to the new names:
  - Uncommon became Rare;
  - Rare became Epic;
  - Epic became Unique;
  - Ultimate and Divine became Mythic.
- New `docs/lore/ABILITIES.md` records the ability canon: skills vs packages, intrinsic physiologies, soul vs Systemus abilities, the human bonus skill, Aristotle's ability standard, and the Mythic strain-and-malfunction model with Zero's, Aion's and Na'Var's abilities.

# Rewards: loot satchels, Fate Caches, starter satchel, daily streak, monster drops, 50 reward relics

Author: Claude. Asked for by Noxys: something fun to do almost immediately after joining.

- **Loot Satchels** come in six tiers: Common, Uncommon, Rare, Epic, Legendary and Mythic. Right-click one to open it, with a sound and sparkles. Epic and above flash the result on screen.
  - **Gamble:** instead of opening, a satchel can **upgrade** to the next tier. The chances are 12%, 9%, 6%, 4% and 2% going up the tiers.
  - **Announcements:** Legendary and Mythic pulls are announced to the whole server.
  - **Contents** scale with the tier:
    - enchanted iron, diamond and then netherite gear;
    - Eternia metals (magisteel up to hihiirokane) and mana crystal dust;
    - God Coins;
    - dungeon keys and skill scrolls;
    - Adamantite and Hihiirokane blades and Sacred Relic weapons in the top tiers;
    - a Mythic satchel always holds a Sacred Relic weapon.
- **Fate Cache** (Eternia's lucky block). Break it and fate decides between 18 outcomes; about 63% of the weighted outcomes are good.
  - Good: a satchel, a treasure burst, an XP fountain, a piece of gear, diamond and emerald rain, a feast, a tamed wolf or cat, a dungeon key, or two more Fate Caches.
  - Silly: chicken rain, a cake-and-fireworks party, a saddled pig.
  - Traps: a ring of zombies or skeletons, a hissing blast that hurts but **never breaks blocks**, an anvil from the sky, a web trap with cave spiders, a lightning strike, or a levitation launch with slow falling to land safely.
  - No outcome destroys terrain.
- **Monsters drop rewards.** Hostile monsters killed by a player sometimes drop satchels or a Fate Cache; Eternia's tougher creatures drop more. Mobs from spawners drop none, so mob farms don't flood the server. Per 1000 ordinary kills that comes to about:
  - 38 Common, 12 Uncommon, 3.4 Rare and 0.6 Epic satchels;
  - 16 Fate Caches.
- **Starter Satchel** on first leaving the White Room. It holds:
  - the Adventurer's Blade (an enchanted iron sword), a shield, an iron helmet and chestplate, and a bow with 24 arrows;
  - 16 bread and 32 torches;
  - 2 Fate Caches, 2 Common satchels, an Uncommon satchel and a Common dungeon key;
  - 5 God Coins.
- **Daily login streak.** Day 1 is a Common satchel, rising to an Epic satchel on day 7, and the streak then repeats. Missing a day resets the streak.
- **50 Reward Relics** (ten finishes × crown, medal, chalice, heart, sigil, from Gilded Crown to Sunforged Sigil). They are glowing, one-of-a-kind items that **cannot be crafted or found**. They come only from creative mode or an operator's `/give` (for example `/give @p eternia:reward_gilded_crown`), for prizes, trades and events. All are in the new **Eternia • Rewards** creative tab, with the satchels and the Fate Cache.
- All art is original pixel art from `tools/generate_rewards.py`. PROVISIONAL BALANCE: drop rates, upgrade odds and contents are first playtest values.

# Dungeon keys overhaul: found keys, identifying, omens, shaping, sealed vaults, fragments

Author: Claude. Approved by Noxys (all five ideas).

- **Keys are found, not only crafted.** They turn up in the chests of dens, towers, camps, crypts, labyrinths and vaults. Legendary creatures drop them too:
  - tier 4 creatures drop a Rare key 60% of the time;
  - tier 5 creatures and adult dragons always drop an Epic key, with a 35% chance of a Legendary key fragment as well.
  Crafting keys still works as before.
- **Identifying a key (D&D Identify).** A new key is *unidentified*. Hold right-click for 2 seconds to study it, which reveals its theme, size, twist and foes.
- **Shaping a key.** Hold an identified key in your main hand and a reagent in your off hand, then sneak and right-click. This uses up one reagent.
  - **Omens** make the dungeon harder. Each one adds 25% more treasure chests, and a key can bear up to 3:
    - fermented spider eye, *Bloodthirst*: 3 more foes per room, each with 25% more health;
    - sugar, *Swiftness*: foes are faster;
    - iron ingot, *Iron Hide*: foes resist damage;
    - gunpowder, *Collapse*: the dungeon collapses 25% sooner.
  - **Choose the twist** instead of leaving it to chance:
    - redstone gives Abundant Ores;
    - lapis gives Treasure Hunter;
    - emerald gives Cursed Enemies;
    - an echo shard gives Unstable.
  - **Reshape** with an uncut crystal. This re-rolls the key's whole dungeon at the same rarity and clears its omens.
- **Sealed vaults.** About 1 in 4 identified Uncommon, Rare and Epic keys opens no portal. Instead, right-clicking points you toward the nearest **sealed vault**: a shrine over stairs leading down to a door of unbreakable reinforced deepslate. Use the key on the lodestone lock in front of the door to break the seal. Inside are four treasure chests guarded by a basilisk and a manticore. Vaults are a new site, spaced 40 chunks apart.
- **Legendary key fragments.** The Legendary Labyrinth Key now comes in three fragments, found in different places:
  - Fragment I in labyrinth hearts;
  - Fragment II in crypt vaults;
  - Fragment III in sealed vaults;
  - any of the three from the mightiest legendary creatures.
  Hold all three and use one on an **enchanting table** (the altar) to join them.
- Key tooltips show omens, a chosen twist and sealed status.
- CI checks this end to end:
  - studying a key identifies it, and three omens apply while a fourth is refused;
  - Treasure Hunter can be chosen, and 3 omens turn 8 chests into 14;
  - reshaping makes a new dungeon and clears the omens;
  - about 25% of found Uncommon keys are sealed, and the fragment parts are read correctly;
  - a vault's lock breaks all 9 seal blocks, and breaks none the second time.

# Places to explore: monster dens, crypts, labyrinths, ruined watchtowers, bandit camps

Author: Claude.

- **Five kinds of explorable site** now generate across the overworld's land biomes. All of them are built in code from their own seed, so Eternia owns every block. Nothing is copied from anyone else's builds.
  - **Monster dens:** a hollow mound with a tunnel entrance, littered with bones and webs, with a loot chest at the back. The residents fit the land:
    - forests: owlbear, ettercap and phase spider;
    - snow: a winter wolf and worgs;
    - deserts: a bulette and ankhegs;
    - mountains: a troll and harpies;
    - jungles and swamps: a shambling mound and stirges.
  - **Crypts:** a small mausoleum with stairs down to a buried corridor. Four burial chambers hold sarcophagus chests, two of them with spawners. At the end is a cobwebbed vault with two treasure chests and two guard spawners.
  - **Labyrinths:** an 11×11-cell maze buried 18 blocks down, reached by a ladder under a ruined arch. It has loops, so it isn't a simple tree. Dead ends hold monster spawners or lost chests, and pressure-plate dart traps fire from the walls. At the heart is a lit vault with two treasure chests, guarded by a basalt warden (a legendary creature).
  - **Ruined watchtowers:** three broken floors, a ladder, a skeleton spawner and two chests.
  - **Bandit camps:** three tents round a campfire, stolen goods in chests, pillagers, a vindicator and their worg.
- **Each site has its own loot table**, with coins, uncut crystals and gear. Crypts and labyrinths can hold skill scrolls, and **dungeon keys can be found in the world** for the first time. Vaults are the best places to find rare and epic keys.
- Spacing (in chunks): dens 26, towers 30, crypts 34, camps 36, labyrinths 52, so the bigger the site, the rarer it is. PROVISIONAL BALANCE.
- To find one, use `/locate structure eternia:den` (or `crypt`, `labyrinth`, `tower`, `camp`). To build one where you stand, use `/place structure eternia:labyrinth`.
- CI builds one of each, counts its chests, spawners, traps and creatures, and photographs the den, the camp and the tower.

# Strong wind in storms (D&D weather rule)

Author: Claude.

- In thunderstorms, and in the rain of a Deluge, arrows, tridents, snowballs and other projectiles fired under open sky are blown off course and slowed. This is the Minecraft version of the D&D rule that strong wind gives disadvantage on ranged attacks (SRD 5.2.1).
- The wind blows from one direction that turns slowly during the storm, so you can learn to aim into it. Under a roof or underground, projectiles fly normally.
- CI measures how far off line an arrow is pushed on average and how much of its speed it keeps.

# Legendary creatures (D&D Legendary Resistance and Legendary Actions)

Author: Claude.

- **Legendary creatures** are the greatest beasts (tier 4 and 5) and adult dragons. Tier 4 and 5 covers the basalt warden, hollow ray, radiant stag, eclipse behemoth, thundercrest, dawn colossus, chimera, hydra, treant, behir, purple worm and roc. They follow the D&D 5e rules (SRD 5.2.1).
- **Legendary Resistance (3/Day).** A legendary creature shrugs off the first three harmful effects each day that would last 2 seconds or more, such as slowness, poison or weakness. Each use shows a gold flash. Uses come back at dawn. Wear it down before your best debuff lands.
- **Legendary Actions (3 per 6-second round, at most one every 2 seconds).** When players hurt it, the creature answers between its own attacks:
  - *Detect* (1 action) reveals invisible or sneaking players within 16 blocks, who glow for 5 seconds;
  - *Shake Off* (1 action) shoves back anyone in arm's reach;
  - *Buffet* (2 actions), used when it is surrounded, knocks everyone nearby back, does 4 damage and slows them.
- CI checks this with a hydra: it resists three slowness effects and the fourth lands, helpful effects still work, and one round's actions run out. It also checks that ordinary animals are not legendary.

# Animals follow the seasons; extreme cold, extreme heat and Exhaustion (D&D rules)

Author: Claude.

- **Wildlife follows the seasons.** Only natural spawns change; farms, spawners, eggs and commands work as before.
  - **Spring** is birthing season: about a third of the animals that appear are young.
  - **Winter** thins the herds. Where the ground freezes in a land that is normally mild, grazing animals are scarce (about 40% as many). Frogs, turtles, bees, axolotls, armadillos and sniffers hibernate until the thaw. Snow animals such as foxes, wolves, goats, rabbits, polar bears and llamas are unaffected.
  - **Unusual heat** keeps cold-adapted animals away.
- **Extreme cold and extreme heat**, following the D&D 5e rules (SRD 5.2.1).
  - Deep cold (well below freezing, as in winter in snowy lands) calls for a DC 10 Constitution save about every 2.5 minutes. You succeed automatically if you have shelter (no open sky above you), a fire, campfire or lava within 4 blocks, at least 3 pieces of leather armour, or strong cold resistance.
  - Extreme heat (deserts and badlands in summer, in daylight) starts at DC 5, and the DC rises by 1 for each check in a row. Metal body armour gives disadvantage. Shade, standing in water, fire resistance, or strong fire resistance protect you. Drinking a potion of water resets the count.
  - Your resistance tier is added to the save.
- **Exhaustion** (SRD 2024) has levels 1 to 6. Each level makes you 6% slower and 4% weaker. Level 6 kills you. Sleeping through a night removes one level, and dying clears it.
  - `/exhaustion` shows your level, and operators can use `/exhaustion set <0-5>`.
  - The Codex World page warns you when the weather where you stand is extreme and whether it is reaching you, and shows your Exhaustion.
- The anti-farm Tao rule (repeat kills of one species give less Tao, recovering over about 30 minutes) was already in place and is unchanged.
- CI checks that speed drops with Exhaustion and comes back, that the save odds are right (DC 10 is about 55%, and about 30% with disadvantage), and that a blizzard influence counts as extreme cold. It also checks the winter spawn rules.

# Dragons and powers shape the climate (Living World phase 2, roadmap item 4)

Author: Claude.

- **One shared system for local climate.** An influence covers a circle and makes it warmer or colder and wetter or drier. It lasts until its source stops renewing it. Overlapping influences add up within limits, so no one source simply overrides another, and removing one never disturbs the others or the season. Influences are saved with the world.
- **Grown dragons shape the land they live in:**
  - frost dragons hold winter around them, so snow builds and water freezes even in summer;
  - fire dragons parch the land, with water drying up and grass fires;
  - water and storm dragons bring rain and swell the rivers;
  - wind dragons dry and chill the air.

  The territory follows where the dragon lingers, sized by its growth (24 + 8 per stage blocks). It fades within two real hours after it leaves, and right away if it is killed.
- **The seasonal rules respond locally.** A wet influence counts as rain, and a long one as flooding rain. A dry one counts as drought.
- **The Codex World page tells you** when a dragon's territory or another influence is affecting where you stand.
- **Operator testing:** `/disaster influence <cold|heat|wet|dry> <radius> <minutes>`, and `/disaster influence clear 4 1` to remove them all.
- CI checks that a frost influence chills only its own area and that removing it restores the exact temperature.

# Codex World page (roadmap item 3)

Author: Claude.

- **The Codex World page now reads the Living World:**
  - the season and which real day of it you are on;
  - how cold or hot it is where you stand;
  - any climate event, with how long it has left;
  - active earthquakes and eruptions;
  - when the next season begins and what it may bring;
  - the ground under you, including what kind of plate boundary it is and how far the nearest fault is.
- The server now sends each player their own fault line along with the season.

# Seasons you can see: winter snowfall, autumn leaves, scorched droughts (#22 follow-up)

Author: Claude, for GOD/Noxys ("implement everything that is backlogged").

- **Vanilla follows the seasons.** One small hook shifts overworld biome temperatures by the season (or the climate event). So in winter rain falls as snow, vanilla snow and ice form too, and spring thaws them. The Nether and the End never change.
- **Leaves and grass change colour:** autumn leaves go amber and red, winter dulls the grass to straw, spring is fresh, and heatwaves and droughts scorch the land yellow-brown. Each look builds over the first third of a season and hands over at the end. Terrain colours repaint only a few times a season, not constantly.
- **Ice thaws properly:** ice that winter formed in places that are normally unfrozen thaws in the warm seasons, including ice that vanilla froze. Ice near builds is left alone.
- The server sends the season to players when they join and every 5 seconds.

# Natural disasters: climate events, earthquakes on tectonic plates, volcanoes (branch claude/disasters)

Author: Claude, from GOD/Noxys (23 Dec): "natural disasters like heatwave and droughts or a year of just winter... earthquakes and other things could be very cool too". The mods he named (Extreme Natural Disasters, Burnt) were used only as a reference for what feels good. The code and effects are Eternia's own.

- **Climate events.** One may begin when a new season starts:
  - **Heatwave** (summer): hotter, no rain, water evaporates, crops wilt, being out in the sun tires you, and grass fires start.
  - **Drought** (summer and autumn): rain stops and ponds and rivers shrink. Only their shallow natural edges dry out, and they refill when it ends. It brings wildfires too.
  - **Long Winter** (winter): winter's cold holds through the next season, so spring never comes.
  - **Year Without Summer** (rare, at winter): every season is wintry for a full 28-day year.
  - **Cold Snap** (spring and autumn): 2 days of out-of-season frost and snow.
  - **Deluge** (spring and autumn): endless rain, so rivers and lakes rise.

  Every player gets a warning when an event starts and a message when it ends. The existing snow, ice and water rules respond to the new temperatures on their own.
- **Tectonic plates.** The overworld sits on seeded plates about 768 blocks across. Their boundaries are colliding, spreading or sliding. `/disaster` tells you what ground you're standing on.
- **Earthquakes:**
  - They happen far more often near plate boundaries, at magnitude 1–5.
  - Magnitude 3 and up comes with a warning first ("The ground hums...").
  - The camera shakes (scaled by your Screen Effects setting), the ground rumbles, ash and dust rise, and loose ground and cliff edges slide.
  - Magnitude 3+ makes footing unsteady. Magnitude 4–5 tears a fissure along the fault, and at magnitude 5 there is magma at the bottom.
- **Volcanoes.** Mountains on colliding boundaries can wake:
  - About 1 minute of smoke and tremors first, with a warning that says which direction the mountain is in.
  - Then about 1 minute of eruption: a lava crater at the summit, lava fountains, ash, and volcanic bombs that arc out, burn whatever they hit and leave blackstone and magma.
  - Afterward the crater crusts into obsidian and magma, and the flows cool to basalt.
- **Your builds are safe:** nothing digs, burns, dries, floods or drops within 3 blocks of built blocks, and bombs only land on natural ground.
- **Commands:** `/disaster` shows your status (anyone).
- **Operator commands:**
  - `/disaster quake <1-5>`, `/disaster volcano` and `/disaster climate <event>` start one.
  - `/disaster stop` ends what's happening.
  - `/disaster natural <true|false>` turns natural disasters on or off.
- All chances, sizes and durations are provisional. CI checks the plates, the climate event temperatures and a full quake.

# Living World, first slice: seasons, snow build-up, freezing, rising water, forest regrowth (#22)

Author: Claude, from GOD/Noxys (23 Dec): "snow build up and seasons and water level rises... i want to feel like the world is alive and moving and breathing". Follows Aristotle's #22 design (phase 1, plus a safe part of phase 3).

- **Seasons:** spring, summer, autumn and winter, each lasting **7 real-life days** on the real clock (GOD/Noxys: "i want winter to last 7 real life days on the server"). A year is 28 real days. The calendar keeps running while the server is off, and a new world starts in spring. Every place has an effective temperature, worked out from its biome, height and the season. It blends toward the next season at the end of each one.
- **Snow:**
  - In cold weather, snow piles up layer by layer: up to 2 layers, 3 in hard cold, 5 in bitter cold. Temperate plains get snow in winter; deserts never do.
  - In warmth it melts back one layer at a time, faster in rain.
- **Ice:** still surface water freezes in the cold. Ice that the cold made thaws again; natural ice is never touched.
- **Water:** after a long rain, ponds and rivers swell into the natural dips beside them. In dry weather they recede, and only the water that rain added is removed.
- **Crops** rest in winter and in freezing places, and grow faster in spring.
- **Forests regrow:** forest edges slowly seed saplings onto open grass near existing trees. It happens most in spring, never in winter, and never right next to a trunk.
- **Your builds are safe:** nothing happens within 3 blocks of built blocks (tag `eternia:built`: planks, bricks, glass, beds, rails, farmland, paths...).
- **Cheap to run:** only a few random columns near each player are checked each tick. Nothing loads chunks or scans the world.
- **Commands:**
  - `/season` shows the season, the day and how cold it feels where you stand.
  - `/season set <season>` changes the season (operators only).
- CI checks that each season comes in order, that winter is clearly colder than summer at the same spot, that snow melts in summer, and that built ground is protected.
- **Not yet:** seasonal leaf colours, snow (instead of rain) falling in winter, weather-changing powers and dragon territories (#22 phases 2 and 4).

# Bestiary: 44 monsters adapted from the D&D SRD 5.2.1 (branch claude/srd-bestiary)

Author: Claude, from GOD/Noxys (23 Dec): "flesh out the monsters and mobs? we use the monsterbook from dungeons and dragons 5.5e".

- **44 new creatures,** 70 in all. Each has a model, animations, texture, spawns, loot, a spawn egg and a Codex note, all generated by `tools/generate_creatures.py`.
  - Tier 1: Stirge, Gray Ooze, Violet Fungus, Awakened Shrub, Axe Beak, Rust Monster, Darkmantle, the four Mephits, Magmin, Cockatrice, Worg.
  - Tier 2: Ankheg, Gelatinous Cube, Ochre Jelly, Ettercap, Death Dog, Harpy, Hippogriff, Griffon, Gargoyle, Awakened Tree.
  - Tier 3: Owlbear, Basilisk, Manticore, Winter Wolf, Bulette, Phase Spider, Shambling Mound, the four Elementals, Xorn, Otyugh, Troll.
  - Tier 4: Chimera, Hydra, Treant.
  - Tier 5: Behir, Purple Worm, Roc.
- **Kept out of the set:**
  - Kept out because they would clash with Eternia canon: fiends (Demonkind is canon), celestials, undead, giants (Titan lineage is canon), sapient peoples, and the SRD dragons (Dragonkind is Eternia's own).
  - Not in the SRD at all: monsters like beholders and mind flayers.
- **Mechanics are Eternia's own,** built from the existing attack blocks. Tier comes from CR: up to 1/2 is tier 1, 1–2 tier 2, 3–5 tier 3, 6–10 tier 4, 11+ tier 5. Large ones use body-part damage. Numbers are provisional.
- **Attribution:** names come from the SRD 5.2.1 under CC-BY-4.0, credited in the README. Every Codex note is marked [SRD 5.2.1]. The notes are newly written, not SRD text.
- CI spawns all 70 and takes five new lineup screenshots (31–35). The client smoke time limit went up to 660 seconds.

# Soul Tree refusals sound different from success (#24)

Author: Claude. A refused Soul Tree purchase (sealed soul, missing connected perks, not enough Tao or soul points) now plays a short dull knock, and its reason shows in a muted red. Only a confirmed purchase chimes.

# First Breath: three playable bodies, skill scrolls and a new armory (Aristotle's batch, #15)

Author: Aristotle (design, art, data); integrated by Claude. Requested by GOD/Noxys: a full White Room overhaul, playable Humankind, Demonkind and Dragonkind, scrolls instead of enchanted books, and a new 3D weapon pass.

- **White Room steps:**
  1. Choose a body (Humankind, Demonkind or a young Dragonkind).
  2. Inspect your hidden-Word gift.
  3. Remember a trade.
  4. Resolve a situation unique to your body.
  5. Review and seal.
- **What each body gives:** one natural rank, always on (Perception, Speed or Armor), and its own active technique: Make Do, Borrowed Shadow or First Downbeat. A young dragon can only glide briefly; that is not adult flight.
- **First lesson (optional):** cast your birth technique, your gift and a chosen scroll technique once each, in any order, for one reward scroll.
- **Scrolls replace skill books:** 12 seal designs, 82 mapped skills, 41 recipes, two loot tables and 12 new techniques. The old skill_book id and stored data are kept, so existing books still work.
- **Armory:** new held models for six Sacred Relics, 54 Dragonkind weapons and tools and two forged blades. Inventory icons are unchanged.
- All numbers are playtest proposals. Applied from Aristotle's verified archive (SHA-256 checked); no third-party pixels or code.

# Large Bestiary creatures take damage by body part (#18 follow-up)

Author: Claude. Every creature of tier 3 and up uses the dragons' shared hit zones, read from its own model:
- head 1.5x, neck 1.1x, torso 0.6x, wings 1.0x, tail 0.8x, legs 0.85x (provisional numbers);
- enough head damage briefly stuns it;
- no wing breaks, because these creatures fly by nature.

CI compares a head shot and a body shot on a Basalt Warden.

# /eternia admin maxout (playtest)

Author: Claude, for GOD/Noxys (22 Dec): "how can i test all the abilities max out".

- `/eternia admin maxout` (operator, yourself only) does all of this in one command:
  - unseals your soul and fills Tao to the cap;
  - puts every physical stat at rank 10;
  - fills every circuit (when you have a Monarch);
  - gives you the whole Soul Tree;
  - learns every ability, which you can then put on keys in the Codex.
- No command undoes it, so use a test world.

# In-world foraging (foundation for Eternia's own plants)

Author: Claude, from GOD/Noxys (22 Dec): "i really love the interactiveness of this... as for foraging there are plans for eternia specific plants later on so this sets the foundation".

- **No screen.** Right-click a ripe plant with an empty hand and its pickable parts glow on the plant itself. Aim at one and right-click to pick it.
- **Clean picks.** Each part slowly breathes brighter and dimmer. Picking it at its brightest is a clean pick, with a chance of a bonus item.
- **Fumbles.** Grabbing at empty air disturbs the plant. After three fumbles the rest falls off unpicked, and berry bushes prick you.
- **Rewards.** Picked items pop out toward you. The plant then takes its after-state: berry bushes regrow, flowers and mushrooms are taken.
- **Data-driven:** `eternia/registry/forage.json`. Vanilla plants (sweet and glow berries, mushrooms, small flowers, grass and ferns, dead bushes) are there now. Eternia's own plants are new entries in that file, with no code.
- The server judges every pick from your own eye line. CI places a ripe berry bush, picks a glowing part and grabs at air.
- Character screen: the physical stat rows are spaced out so their descriptions no longer overlap the next row.

# Natural skin anatomy for the character screen (Aristotle's handoff, #21)

Author: Aristotle (art, hit map, screen tweaks); integrated by Claude. Requested by GOD/Noxys: natural human proportions with skin and no exposed organs.

- **Physical view:** a clean skin portrait.
- **Circuits view:** blue branching Magika veins that run into the hands and feet.
- **Clicking:** click a vein to see that circuit's upgrades, or click skin away from the veins for physical upgrades. A generated hit map (`AnatomyMap`) matches both texture sheets.
- **Character screen:** stat descriptions now sit clear of the buttons, and rank notches show on the bar.
- No allocation or server rules changed. Imported from Aristotle's verified file objects (every hash checked). CI takes screenshots of both views.

# Fire and lightning shift colour with heat (branch claude/effect-rules)

Author: Claude, from GOD/Noxys (22 Dec): "the colder lightning is the more purple and the hotter it is it becomes white... fire is like that to orange then blue then white". He also confirmed the remaining element colours (Light, Darkness, Fire, Air, Earth, Water, Ice, Space), so they are now canon.

- **Lightning:** purple when cold, then blue (ordinary), yellow, and white at its hottest.
- **Fire:** orange, then blue, then white.
- **Heat comes from the power's rarity,** nudged by its own words ("frost" runs cold, "white", "plasma" or "searing" runs hot). The colours step between stages instead of blending into mud.
- **Divine yellow lightning is no longer its own type.** Yellow is now just one stage of the heat scale.
- The barrier is tinted in the effect's actual (heat-shifted) colour. CI checks the cold, ordinary and hottest colours.

# Universal effect rules: every effect takes its element's colour and look (branch claude/effect-rules)

Author: Claude, from GOD/Noxys (22 Dec): "build like universal rules so that every effect is realistic and lore accurate... all of our barriers are the same hex pattern... an ice beam that was purple".

- **One rulebook** (`docs/EFFECT_RULES.md`). Every element has a colour, an edge colour, particles, a sound and a barrier surface. An effect can't choose its own colour any more.
- **Canon from GOD:**
  - Poison is dark purple and Gravity is light purple. Space is above Gravity.
  - Lightning is blue; yellow is the stronger, divine form (used at Legendary rarity and above).
  - Thunder is Sound, which is sculk teal like the Warden.
  - Acid is acid green and Psychic is pink.
  - Healing is very light green and physical skills are grey.
  - Tao is an energy, not a colour, so a Tao effect is drawn in the caster's affinity.
- **New elements in the effects system:** Acid, Psychic, Poison, Space, Gravity, Healing and divine Lightning.
- **Fixes from the old system:**
  - Gravity skills no longer show as Darkness, and poison no longer shows as green "Nature".
  - Darkness is now black smoke, never violet.
  - Lightning is no longer purple. That purple was the "purple ice" look.
- **No more hex barriers.** Each element has its own barrier surface and motion:
  - fire licks upward;
  - ice is faceted with crystals at the base;
  - earth is stone plates;
  - air streaks around;
  - water shows caustic light;
  - lightning is a cage of arcs;
  - sound pulses in rings;
  - acid and poison drip;
  - psychic shimmers;
  - space is a starfield;
  - gravity bends into wells;
  - healing rises in motes.

  Energy spheres and meteors use the same surfaces.
- **Colours not yet confirmed** by GOD are marked provisional in the rules doc: Light, Darkness, Fire, Air, Earth, Water, Ice and Space.
- **CI** checks that known powers resolve to the right element and that every element's colour is distinct. It also takes a screenshot of all barriers side by side (30-element-barriers).

# Dragons take damage by body part (issue #18, branch claude/creatures)

Author: Claude, from GOD/Noxys's decision (19 Dec) and Aristotle's provisional tuning (20 Dec).

- **Hit zones are the dragon's own model bones:** head (jaw, horns), neck, torso, left wing, right wing, tail and legs, placed where the dragon is drawn (its rest pose, body turn and size). Each hit lands on exactly one zone: arrows and other projectiles by their flight path, melee by where the attacker is looking, other attacks by the line from the attacker. Damage with no attacker (fire, falling) has no zone.
- **Multipliers, applied once before the dragon's usual armour and defences:** Light dragons head 1.75, neck 1.20, torso 0.48, wings 1.00, tail 0.80, legs 0.85. Darkness dragons 1.65 / 1.15 / 0.38 / 0.90 / 0.75 / 0.80. Every other species uses the Light numbers for now (provisional, until Aristotle tunes them).
- **Wings break:** each wing keeps its own wound meter (real HP lost to that wing, after defences). At 12% of max HP (Darkness 15%) that wing is broken and the dragon can't fly, hover or launch. A dragon hurt in the air glides down instead of falling to its death. The wing knits after 12 seconds without being hit, only while grounded and out of combat (Light 0.25% of max HP a second, Darkness 0.20%), and flight returns below 7% (Darkness 8%). Knitting never heals HP or makes Tao.
- **Head stagger:** 8% of max HP taken to the head staggers the dragon for 1 second (its attack is cancelled). It can't happen again for 8 seconds.
- Wounds are saved with the dragon. The system is shared (`eternia.combat.Anatomy`) so large creatures can use it next.
- CI tests: an arrow to the head against one to the chest, breaking one wing while the other stays whole, the ground check, save and reload, and how long a wing takes to knit.

# Mana crystals are mined in the world (issue #23, branch claude/creatures)

Author: Claude, from GOD/Noxys (22 Dec 2026): "lets keep at it and work on the content dumping / implimentation stages".

- **No more mining menu.** Right-click a crystal deposit with a pickaxe and the face you clicked becomes the work surface. The deposit's saved fracture path shows on the stone itself: the live weak point pulses in the deposit's rarity colour inside a turning ring (the strike window), and the rest of the current batch glows faintly along the crack so you can read ahead.
- **Strike with the real pickaxe and crosshair** (left click). The server traces your own eye ray onto that face and judges the hit; the client only draws. A strike that lands beside the deposit doesn't count as a miss. One strike per swing.
- **Same rules as before:** the server's deposit ledger, the 5-miss limit and regrowth, mineral pockets, lost bonus crystals, centre-hit refining and pickaxe requirements are unchanged. Because a crosshair on a one-block face is coarser than a mouse on the old board, the strike window is scaled 2.2× to the face (no new balance numbers). Progress shows on the action bar; chips fly on a hit, smoke on a miss, and a burst on extraction.
- Cutting and meditation are untouched. CI now places a deposit, strikes the weak point and beside it, and takes a screenshot (29-world-mining).

# Main menu left alone; safer network packets (branch claude/creatures)

- **Skill books no longer drop from every block and mob:** Minecraft 26.3 reads a loot rule's limits from `condition` (one entry with a `type`), not the old `conditions` list. The old list was silently ignored, so both skill-manual rules (chests only, 20% and 35%) applied to every loot drop in the game, two books each time. Both are rewritten in the 26.3 form, and the obsidian grindstone's explosion rule too.

- **Reverted the wait for the Dreams Menu arrival cutscene** (it made things worse for GOD: the player stayed in the overworld and hit Dreams Menu's end-of-cutscene screen). A new soul is again taken to the White Room, now at the moment of login (before the cutscene starts) instead of up to a second later.

- **Join disconnect fixed (the real cause):** the Lapidary reforging recipe made a new copy of itself when loaded, but its network codec only accepts the one copy it was built with, so sending recipes to the player failed and dropped the connection on join (`Failed to encode packet ... neoforge:recipe_content`). It now uses one shared copy.

Author: Claude, from GOD/Noxys (21 Dec 2026): a "Failed to encode packet clientbound custom_payload" disconnect in his modpack test; "maybe we should scrap the menu changes altogether".

- **Eternia no longer changes the main menu at all** (the old title-screen restyle is removed). Dreams Menu, a resource pack or vanilla owns it. The in-game Codex is unchanged.
- **Packets can't drop the connection over a missing value:** Eternia's progress and White Room packets now send an empty text instead of failing on a missing Word, pack or loadout slot, and allow long descriptions.

# Menus animate; Dreams Menu compatibility (branch claude/creatures)

Author: Claude, from GOD/Noxys (21 Dec 2026): he plays with Dreams Menu, Fresh Animations and Better Combat and likes how Dreams Menu animates its intro and outro.

- **Codex intro and outro:** the Codex (J, K) now grows in with a soft settle and the backdrop fades in; closing sinks and fades it out; switching sections slides the new page in. Original code (`eternia/client/Transition`).
- **Dreams Menu compatibility (detection only; no part of Dreams Menu is in Eternia, per its license):**
  - When Dreams Menu is installed, Eternia no longer restyles the title screen, so its animated 3D menu shows untouched.
  - On first join, the White Room wishes wait until the arrival cutscene is over (no screen, camera back on the player, HUD shown, for a second; at most 40 seconds), instead of cutting it off.
  - Eternia's Tao/Mana/Stamina HUD hides while a cutscene holds the camera.
  - Checked: Eternia's player cast-pose hooks only act on entities in a world, so the menu's own player model is untouched.

# Living-world creatures: Aristotle's first 26 species (branch claude/creatures)

Author: Claude, from GOD/Noxys's "content dump all the Eternia-themed mobs" (#16) and Aristotle's roster.

- **One data-driven creature system:** `eternia/registry/creatures.json` defines each species; one entity class (`creature/Beast`) reads it. Walkers, flyers (real flight) and swimmers (steer through water, dry out on land).
- **26 species**, from Brambleback and Mossgrazer to the Eclipse Behemoth and Dawn Colossus. Each has its own model built from five rigs (quadruped, biped, serpent, flyer, blob) with species features (tusks, antlers, crystal horns, ridges, wings, hoods, halos), idle/walk/attack animations, and an original texture.
- **Temperaments:** passive (flee), neutral (fight back), hostile (hunt on sight in the dark), pack (alerts its pack), ambusher (waits, strikes close), guardian (defends its home ground).
- **Attacks from shared blocks:** melee, push, dash (pounce, charge, swoop, lunge), ranged elemental hit (fire, ice, wind, earth, water, lightning, light, darkness; tagged with the element so resistances apply), telegraphed area pulse (a closing ring, then the blast), and carried effects (slow, poison, weakness, blindness, burn).
- **Natural spawning** by biome and realm (surface, Underworld, Ascended), rare elites single and uncommon; hunters only in the dark on the surface; none in Peaceful.
- Spawn eggs (in the Everything tab), loot tables, soul priors (typical Tao by tier), names, and a Codex Bestiary field note per species.
- Generator: `tools/generate_creatures.py`. Numbers are provisional balance.

# Character progress: Tao absorption, general Magika buffs, new body art (branch claude/progression)

Author: Claude, from GOD/Noxys (21 Dec 2026): "physical points should have Tao absorption, and magika circuits shouldn't give set affinity bonuses ... we need general buffs that work for any ability"; "the body looks a little off".

- **Systemus never touches Tao** (Noxys): all Tao buffs live in the Soul Tree.
  - **Physical:** the head's stat is now **Perception** (+1 accuracy and +1% critical chance per point) instead of Tao sensitivity. The right arm's step text is fixed (attack speed, not knockback).
  - **Soul Tree:** new column **Open Pores I-X** in Spirit: +1 ambient Tao absorbed per second each.
- **Magika circuits are general now** (no element bonuses; any character, affinity or ability):
  - Head, **Focus**: +8% duration of magical effects (skills, spells, runes) per rank.
  - Torso, **Reservoir**: +8 max Mana per rank. (No Tao: circuits are Systemus, and Tao buffs live only in the Soul Tree.)
  - Right arm, **Power**: +6% magical damage dealt per rank.
  - Left arm, **Support**: +10% magical healing and shields per rank.
  - Right leg, **Flow**: -5% cooldown of Mana skills per rank (down to half).
  - Left leg, **Ward**: -6% magical damage taken per rank (down to 40%).
- **Body art redrawn** (`tools/generate_anatomy_atlas.py`): human proportions (a smaller head on a neck), rounded muscles lit from the top left with soft grooves for the pectorals, abdominals, deltoids, biceps, quads and knees, a warm rim of light so it stands out on the dark panel, and highlight outlines that match the drawn parts exactly.

# Quantum Rain as an ultimate + playtest moves on keys (branch claude/progression)

Author: Claude, from GOD/Noxys (21 Dec 2026): "quantum rain does not look good enough ... it should be something Mahō can put on his action bar"; the charge-up needs "brighter vibrant lighting and colours"; the rain "only had 1 magic circle and it didn't destroy any blocks". References: an anime sky of big four-point stars; a spear of light falling through stacked halo rings.

- **Charge-up:** the sky above the target fills with big, vivid four-point stars (magenta, gold, teal, violet, cyan, orange, white) that twinkle and face you, more and bigger as release nears; a pulsing magic circle on the ground.
- **Release:** five stacked magic circles open overhead (one per element of the spectrum) plus one on the ground, with a burst of light.
- **Each of the five waves** drops 6 + charges spears of light from 26 blocks up, each falling through two halo rings; where they land: a flash, a ring, sparks, an explosion puff and a **small crater** (up to 14 blocks per spear, 260 per cast; no drops; bedrock, obsidian-hard blocks and anything with contents such as chests survive). The Singularity adds a dense extra volley at the centre.
- **"Eternia • Everything" creative tab:** every item from every Eternia module (core, Dragonkind, Dungeons, Relics, Glory, Artisans, Forging) plus every skill book, found automatically, so newly added items always show up.
- **Playtest moves on keys:** entering a profile (`/eternia_profile enter maho` etc.) fills **loadout 3** with that profile's moves, ultimates first, on R G V H N; they also appear on the Skills page to rebind. They cost nothing; their own rules (Quantum Rain's charges) still apply.

# No target needed + casting animations (branch claude/progression)

Author: Claude, from GOD/Noxys (21 Dec 2026): "I don't like abilities that require to look at a target ... sometimes I just want to show off my move ... and just hit a tree"; "abilities need some animation for the player like moving arms".

- **Every move goes off without a target.** It still locks onto a creature you look at; with none, it fires at the spot you look at (the block you look at, or 24 blocks out): beams, flashes and area effects land there, and areas hit whatever stands around that spot. The cost and cooldown are spent as usual; package mastery only grows on real hits. Ketsu's punch lunges where you look and its air cannon cracks the block it reaches (a tree, a wall), without destroying it.
- **Casting animations.** Players now move when they cast (seen by everyone, and by you in third person): a punch (wind back, fist thrown) for physical strikes; both palms pushed forward for spells; both arms raised for buffs on yourself; arms raised then slammed down for area moves; arms spread wide for moves on allies and Quantum Rain.

# Ketsu's punch + legendary powers in the tests (branch claude/progression)

Author: Claude, from GOD/Noxys (21 Dec 2026): "I want to test multiple abilities today, specifically Mahō's Quantum Rain and Ketsu's punch".

- **Ketsu's Break Strike is now an anime punch** (`eternia.dev.KetsuPunch`, native `ketsu_punch`): Ketsu blinks in front of the aimed target (up to 10 blocks), the fist lands and the moment freezes for a quarter second (impact frame, white flash, shockwave rings, cracked ground), then the BREAK goes through: 14 + attack damage, Corroded III and Exposed II for 10 s, and the target is blasted away down a 14-block air cannon that hits everything behind it for 7 and knocks it back. A second, smaller impact frame on release.
- **Tested automatically:** the server launch test punches a dummy and casts Quantum Rain with nine charges; the client test films Quantum Rain (cast, charge, waves) and Ketsu's punch in the world.

# Aristotle's texture overhaul + warm UI (branch claude/progression)

Author: Claude, 21 Dec 2026.

- **Merged Aristotle's #32 texture overhaul:** original Excalibur-style medieval sprites: 421 Dragonkind inventory sprites and 12 species skins; Dungeons key bows, materials, ore, crystals and animated portals; Artisans gems, stones, dust, books, ink, scrolls and stonework. (Applied with the no-reply author address.)
- **Menus match Excalibur:** the Codex, Skills, Soul Tree and Character screens move from navy to Excalibur's dark warm brown, keeping the brass trim (`docs/ART_STYLE.md`).
- **White Room text** now describes The One as a giant made of stars (it still said shadow).

# Public repo, White Room fixes, art style guide (branch claude/progression)

Author: Claude, 20 Dec 2026.

- **Eternia is public** (new repository, history cleaned of personal information; the old one is a private archive). Build numbers continue above build-237 (now run number + 300).
- **White Room:** rendered effects now draw from up to 256 blocks (they were skipped beyond ~13 blocks, which hid The One); one sky and one One only; the sky dome follows the viewer so low render distances don't fog it; The One is slender, brighter, with a violet edge light and star eyes. The client test now screenshots the room.
- **Build fix:** the ability icon table (about 1,000 entries in one `Map.ofEntries`) made javac take minutes and the launch tests time out; it is now a parsed text table. Keep big data tables out of single Java expressions.
- **CI:** Gradle cache writable on every branch; longer cold server start.
- **Art style guide** (`docs/ART_STYLE.md`): match GOD's Excalibur + Fresh Animations packs (study only; Excalibur is no-derivatives).
- Merged Aristotle's original sound bank, complete package icon atlas and public README/contributing docs.

# Merged Aristotle's ability overhaul + impact frames (branch claude/progression)

Author: Claude, from GOD/Noxys (20 Dec 2026): "include it all"; "anime effects ... jjk or naruto or one piece or roblox fighting games with impact frames".

- **Merged Aristotle's PRs #57, #58 and #60:** the ability atlas grows from 70 to 318 icons; 128 new ability paths with 384 skills; The One legendary playtest profile (`/theone`, `/theone off`) with 14 character profiles, 34 ability families and 105 skills; Mahō's Event Horizon and Quantum Rain; his visual studio (`PowerVisuals`, 467 geometry-aware effect recipes, spell-only magic circles, neutral colours for physical skills, `/eternia_profile vfx <id>` preview) and the rarity ladder.
- **Impact frames:** attacks now hit like a fighting game: a tinted white flash, then (for medium and big attacks) a black frame with white speed lines bursting from the centre, then a fade, while the camera shakes. Bigger costs hit harder; players nearby feel big hits too. Buffs on yourself don't trigger it. Turned down or off by Minecraft's own "Screen Effect Scale" (Accessibility) setting.

# The White Room v3: flicker fix and a 3D One (branch claude/progression)

Author: Claude, from GOD/Noxys (20 Dec 2026): the sky was "seizure inducing"; "a 3d model for the one where the galaxy texture of him moves when you move".

- **Flicker fixed:** see-through effects (the White Room sky, its ripples) drew every surface twice, front and back on the same spot, and the two fought every frame in a flashing checker pattern. They now draw once.
- **Fixes:** the Skills page crashed on a locked package skill (no colour for it); removed the old NeoForge loot list file (26.3 loads loot modifiers directly and logged it as broken).
- **Skills page shows your Ability package:** its name and mastery at the top, the skills you have, and the locked ones with how many uses unlock them.
- **The One in 3D:** a tall, slender figure with broad shoulders and a short mantle, built from smooth shapes (original design). His body is a window into deep space: the galaxy texture is taken from the direction you look, so it stays still while his outline moves over it as you walk. His edges glow violet, two stars burn for eyes, he breathes slowly, and his reflection stands in the lake.

# The White Room v2: the lake (branch claude/progression)

Author: Claude, from GOD/Noxys (20 Dec 2026): "more for the scene from thor love and thunder, with the one being a galaxy". PROVISIONAL look.

- **Sky and lake:** the room no longer relies on the dimension sky (which rendered black at its fixed time). A full sky dome now surrounds it: a pale overcast sky of soft clouds with bright mist at the horizon, and below the horizon the same sky mirrored as a still lake, slightly darker and cooler, smeared like calm water. The ripples are unchanged.
- **The One is a galaxy:** an original design, not a copy of the film's figure: a vast hooded giant in a long robe with wide sleeves and a thin halo ring, whose body is deep space (purple, blue and orange nebulae, dense stars, a bright heart and one star for an eye). He stands in the lake with his reflection beneath him and always faces you. The smoke-particle figure is gone.

# The White Room, remade (branch claude/progression)

Author: Claude, from GOD/Noxys (20 Dec 2026): "id like it to resemble aquilar alot more like a white version". PROVISIONAL look.

- **No more checkered floor:** the White Room's ground is invisible now. You walk on a white mirror of still water that reflects a pale sky: a soft band of blue, lilac and gold wisps with a thin arc and faint stars, mirrored below the horizon with a gentle wobble like thin water.
- **Real ripples:** every step sends a thin rendered ring across the water, and landing from a jump sends a wide double ring. Particle ripples are gone.
- Old rooms are converted automatically: the white floor, water carpet and block planets are cleared.

# Rendered spell effects (branch claude/progression)

Author: Claude, from GOD/Noxys (20 Dec 2026): "i want ability to feel like im in an anime with super awesome visuals". PROVISIONAL look.

- **Soul Sanctum look (Noxys's Aquilar clip):** the floor is now an invisible surface drawn as a black mirror: a slow vortex of reflected light with still ripple rings, inside a galaxy sky (teal and blue band, stars) that wraps the whole Sanctum, so looking down reads as its reflection. Anything moving on the floor sends out ripples. Sky and mirror textures are generated originals.
- **New effect engine (`eternia.vfx`):** casts now draw solid glowing geometry, not only particles: a rotating two-layer magic circle under the caster, an energy beam to the target, an expanding energy sphere, a star flash, a shockwave ring, a second circle and a pillar of light at the impact. Self casts get a circle, a pillar, a ring and an energy dome. Every element has its own colour. The textures are Eternia originals generated by `tools/generate_fx_textures.py`.

# Content dump (branch claude/progression)

Author: Claude, from GOD/Noxys (20 Dec 2026): "dump as much content as you can onto the mod". All balance PROVISIONAL.

- **Merged Aristotle's finished work:** 12 original dragon species on 3 animated rigs, 73 gear models, 12 wings, 18 armor sets, ~150 survival recipes, ancestral Light/Darkness dragons, Sacred Relic weapons, the rebuilt field atlas, and main.
- **Merged Aristotle's batch (#51-#54, #56):** his Soul Tree (FMI and Tao technique lines), skill manual recipes and dungeon loot, 20 Universal Skills, 15 Word kits and 68 ability packages. His data files win over mine; my generated content now lives in `word_kits_claude.json` / `universal_skills_claude.json` and only fills gaps. Soul Tree: 799 stars.
- **Ability packages (#55):** an Ability is now a package of skills. The White Room offers three packages (the hidden Word's own first; the Word is never named). You start with its first skill; the others unlock as you use the package (mastery 25 / 100 / 250 / 500 uses) and go straight onto a key.
- **Data powers** (`eternia.word.SpecPowers`): abilities written as step lists in JSON, no Java needed. `tools/generate_powers.py` writes them.
- **Every Word now has powers:** 76 new Word kits (228 abilities): the 66 Words that had none, plus 10 new verbs (SURGE, ROAR, PIERCE, FREEZE, THUNDER, QUAKE, BLOOM, GLIDE, HUNT, RADIATE). Ordinary verbs are now rollable (55 total); legendary Words (LIMITLESS, ERASE, CHRONATE...) stay unrollable. Each also gives a Systemus gift.
- **41 new Universal Skill books:** 16 martial arts (Stamina) and 25 spells (Mana), with Mana/Stamina requirements.
- **Awakened creatures:** 6% of hostile spawns are Awakened (1.5× health), 1.5% Ascendant (4×), 0.3% Sovereign (10×), each with an element aura and a name. They drop skill books (25% / 60% / 100%) and extra experience.
- **Soul Tree: 567 stars** (was 277): 17 new lines (health, Stamina, Mana, breath, safe fall, fire, jump, reach, knockback, sweep, accuracy, mining, swim, luck, more Tao).

# Soul Sanctum is a pocket dimension (branch claude/progression)

Author: Claude, from GOD/Noxys (20 Dec 2026): "the White Room is The One's Soul Sanctum". PROVISIONAL.

- **Soul Sanctum opens your own pocket dimension** (`eternia:sanctum`): you and up to four foes near you are pulled into a round arena themed by your soul's affinity (fire basalt and magma, ice, still water for light and water, blackstone for darkness, and so on). Inside you strike half again as hard; the edge holds everyone in. After 20 seconds, or once every foe is dead, everyone alive returns exactly where they were. A player who logs out inside is returned when they come back. The Magika Mana Zone will reuse this framework.

# Soul Tree back to a grid, flashy cast effects, a bigger White Room, anatomy views (branch claude/progression)

Author: Claude, from GOD/Noxys's playtest (20 Dec 2026). PROVISIONAL.

- **Soul Tree back to the grid layout** Noxys preferred (the star chart was a mess): the same 277 small buffs, each line a column grouped by branch (Vessel, Spirit, Flow, Techniques, Crown). Drag to move sideways and down, scroll to move down. Assigning keys moved to the Skills page.
- **Flashy cast effects** (`eternia.power.Vfx`) for every skill, gift and Word power, themed by element: a flare at the caster, a beam to the target, a burst, a widening shockwave and a rising pillar; Lightning calls down a harmless bolt; Fire and Earth explode. Word powers are the biggest.
- **White Room, bigger and stranger** (Noxys's reference: Eternity's realm): you stand on a paper-thin layer of still pale water (new block, original animated texture) instead of knee-deep water; a vast figure of drifting shadow, 18 blocks tall, replaces the obsidian statue; pale planets hang in the white sky; ripples are widening crests of light with trailing spray. Walk to his feet to make your wishes.
- **Anatomy views (Noxys):** the Physical view shows no circuit lines at all; the Circuits view fades the body almost away.
- 5 skill keys and 3 loadout presets (previous entry).

# Five skill keys and three loadout presets (branch claude/progression)

- **5 skill keys** (R, G, V, H, N by default) and **3 loadout presets**: switch with Y, or the 1/2/3 tabs on the Skills page. Each preset keeps its own 5 skills. Existing slots stay in preset 1. On narrow screens the skill bar moves above the hotbar.

# Abilities work for new characters, Mana vs Stamina, and a celestial Soul Tree (branch claude/progression)

Author: Claude, from GOD/Noxys's playtest (20 Dec 2026). PROVISIONAL balance.

- **Fixed: abilities seemed not to work.** A new character had 0 Mana (Mana only came from Monarch workers, which need over 50 Tao, while Systemus caps Tao at 10) and only 40 Stamina, which sprinting empties. Systemus now also supplies an assisted pool while it seals a soul: +60 Stamina and 60 Mana that refills by itself. Casting now says why nothing happened (no target, recharging, not enough Stamina or Mana).
- **Physical vs magical:** Systemus gifts from strength/body Words (SEVER, ENDURE, TEMPER, HASTEN, RELEASE, SPLIT, FORTIFY) use Stamina; every other gift (elemental and supernatural, e.g. Ignite) uses Mana. The Skills page groups skills into Physical (Stamina), Magical (Mana), Soul (Tao) and Word, with a coloured marker and where each skill came from.
- **The Soul Tree is a celestial chart of 277 small stars** (generated by `tools/generate_soul_tree.py`): long rays of tiny buffs (40 x +2 health, 40 x +0.5 damage, crit, dodge, speed, attack speed, armor, toughness, max Tao, Tao recovery) leaving the soul at the centre; deeper stars need more maximum Tao. Drag to move, scroll to zoom, click a bright star. Learned stars bloom and chime. Soul points: 5 per 100 max Tao up to 1,000, then 5 per 250.

# A walkable White Room, a Skills loadout page, and Aristotle's anatomy page (branch claude/progression)

Author: Claude (Aristotle: anatomy redesign, #47). PROVISIONAL.

- **The White Room is a place you walk in** (new dimension `eternia:white_room`): white sky and fog, a shallow water floor over white stone. Every step sends a ripple across the water; landing from a jump sends a bigger one. A man made of shadow (black stone) stands opposite; walking up to him opens the three wishes (Esc to walk away, come back to continue). When creation is done you return to where you arrived. Nothing can be built or broken there; you cannot be hurt.
- **Fixed: the wishes opened twice.** The server re-sent the White Room every 10 seconds as a safety net; one arrived just after confirming. It now opens once per approach (and after a reroll), and the client ignores a stray open after confirming.
- **Skills page** (Codex, after Character): every skill you have, grouped by source (Systemus gift, Universal Skills, Soul, Word), its details, and your loadout. Select a skill, click a key slot to put it there, right-click a slot to clear it.
- **Anatomy page redesign (Aristotle, #47):** original muscle and vein art; click muscle for Physical Points, click the cyan Magika veins for circuits.

# Character creation in the White Room; Systemus on by default (branch claude/progression, #34)

Author: Claude, from GOD/Noxys's choices (20 Dec 2026). PROVISIONAL kits and numbers.

- **Systemus is on by default in new worlds.** `/eternia systemus dormant` turns it off for primordial tests (`return` turns it back on).
- **The White Room:** a new soul (Systemus active) is held still and safe in an original white-water scene with a shadowed figure until it makes three wishes:
  - **What you are:** Human (the only race for the first alpha).
  - **A gift of power:** one of the three abilities of your hidden Word, as a weaker Systemus gift paid with Stamina. The Word is not named. **Two rerolls** (three rolls in all); each reroll gives a different hidden Word, still unique in the world.
  - **Who you were:** Warrior, Explorer, Crafter or Scholar: starting gear, one trained rank in a matching body stat, and a skill book where it fits.
- Choices are decided and saved once on the server (no second creation, no client-forged choices). Logging out before finishing reopens the room; death does not.
- Launch test: reroll, creation, refused second creation, and screenshots of all five White Room steps.

# Tao techniques, Tao elements, a hidden Character page before Systemus (branch claude/progression)

Author: Claude, from GOD/Noxys's Tao, Nth, Magika and element rules (saved in `docs/lore/Tao_Nth_Magika_Elements.md`). PROVISIONAL balance.

- **Character page hidden until Systemus returns** (no Physical Points or Magikas exist before then). J opens the Soul page instead.
- **Soul Tree grows to 40 nodes** with a **Techniques** branch: Tao Enhancement and Tao Armor (500 Tao), Tao Imbuement and Tao Emission (750), Tao Pressure and Tao Suppression (1,200), Soul Sanctum (10,000), following Noxys's Tao Count Rewards. Each technique grows with the soul's maximum Tao. Nodes can now need a minimum maximum Tao (`minTao`). More Vessel, Spirit (Tao Spring, Boundless Soul, Circulation Mastery, Ocean Soul) and Flow (Blade Dance, Ghost Step, Perfect Flow) perks. Open the Nth now needs 1,000 Tao and the deeper perks.
- **Tao elemental cycles in combat:** every elemental hit is judged against the target's Tao affinity (a player's Word affinity, a dragon's species): x2 if it hinders, x0.5 if hindered, nothing if immune. Uses Aristotle's `TaoAffinity` rules.
- Soul Sight reaches further as the soul grows; Tao Suppression hides your soul from it.
- Launch test now allocates a Physical Point on the right arm through the real Character UI and checks the server saves it.

# One Soul Tree, the Systemus seal, Universal Skills and separate limbs (branch claude/progression, #45)

Author: Claude, from GOD/Noxys's design (20 Dec 2026). All numbers are **provisional balance**.

- **Systemus seal:** once Systemus has returned (`/eternia systemus return`), a player's soul is sealed at **10 Tao** and cannot grow. Non-destructive: the old maximum is kept (`preSealTao`). Stand-in for the unseal (ascension is not designed yet): `/eternia admin unseal <player>` (and `seal` to restore it).
- **The Soul Tree replaces the Arts tree** (K, Codex "Soul Tree"): one perk tree, 23 nodes in Vessel (health, armor), Spirit (max Tao, Tao recovery, Tao Pulse, Second Wind), Flow (damage, attack speed, speed, critical hits, dodge) and the crown, **Open the Nth**. Paid with **soul points**, earned once per maximum-Tao milestone after the seal lifts (2 per 100 up to 1,000, then 2 per 250), recorded by peak so they are never re-earned. Physical Points spent in the old Arts tree are refunded once.
- **Soul Sight** (Tao) is granted at 100 maximum Tao; **Magic Sense** (Mana) is a Universal Skill. Both light up creatures and charged items (using the #44 item essence tags) and read the aura you look at as a comparison with your own.
- **Your Word:** revealed (you are told it) at 100 maximum Tao after the seal lifts; its abilities only answer once **Open the Nth** is learned. Stage 2 (Attuned) still needs 1,500 Tao.
- **Universal Skills from skill books** (new creative tab "Eternia • Skills"): Magic Sense and every Force technique. Learned skills go on R/G/V from the Skills row of the Soul Tree. Magika spells are no longer learnable from a tree; their code stays for the circuit system.
- **Every limb trains different stats:** right arm melee strength and attack speed, left arm guard (armor), right leg movement speed and evasion, left leg jump and safe landing, torso stability and mining, head Tao sensitivity. The Character page's inner skill tree tab is retired.
- **Dodge and critical hits work** (#28): dodge minus the attacker's accuracy, crits for player attackers; all default to 0.

# Words grow into kits, 41 verbs, and 13 more Arts abilities (branch claude/progression)

Author: Claude, for Noxys. All costs, cooldowns and strengths are **provisional balance**.

- **Each Word now gives three abilities** instead of one power: its first two at True Soul and a capstone at Enlightened. Enlightenment also strengthens the first two. The Word key (Z) uses the selected ability; **Next Word ability (B)** switches between them. Each ability has its own Tao cost and recharge. The Codex Soul page lists all three with lock state, cost and recharge.
- **41 rollable verbs (was 19).** 22 of Aristotle's candidate verbs are promoted to the roll pool: WEAKEN, GUIDE, RELEASE, SEAL, SENSE, ECHO, HEAT, COOL, SHAPE, SHRINK, ABSORB, EMIT, DISPERSE, CORRODE, SPLIT, MARK, DISRUPT, SILENCE, WARD, TEMPER, FORTIFY, RESTORE. Their affinities are provisional and awaiting Aristotle's canon check.
- **New shared status effects:** Exposed (takes more damage), Shrunk, Corroded (armour loss), Last Stand (cannot drop below 1 health), Foresight (dodges hits), Absorbing (damage turned into Stamina), Echoing (harder blows), Steadfast (no knockback), Doomed (delayed damage), Sanctuary (keeps hostile creatures out).
- **13 Arts abilities from Aristotle's #26 batch**, each with a node: Driving Blow, Shoulder Drive, Sweeping Step, Falling Form, Measured Feint (Force, deeper in the Force branch), and Flowbind, Shard Rise, Wind Shear, Rime Pin, Arc Needle, Bitter Dart, Shadow Press, Dawn Mend (Magika). The two dragon-only abilities wait for the creature caster. Magika nodes still share the one point ledger for now.
- Launch test casts every Word ability in both forms and every Arts ability.
- Word stages renamed Hidden / Awakened / Attuned (canon #43: True Soul and Enlightenment are late-game milestones, not 350 or 1,500 Tao). These Word kits are the provisional pre-ascension (Systemus) layer of #42.
- Merged Aristotle's #41: 9 more learned Arts (Backstep, Edge Alignment, Low Sweep, Current Step, Stone Brace, Soft Landing, Antidote Veil, Quench, Lumen Mark), original pixel icons for the HUD and tree, cast effects, and a scrolling tree (45 nodes).

# Dragonkind field atlas — original brass-bound journal (aristotle/dragon-field-atlas)
- Replaced missing-image layout with responsive two-page field/brood index, original pixel seals, complete paginated text, visible close/navigation controls and SDL left-click/key constants. Preserves book item recognition and existing guide entry IDs.
- Corrected inaccurate Curios instructions, clarified physical age vs soul capacity and current spawn-pool restrictions; no claim that the future realm ecology is live. Tested 28 entry IDs and pagination geometry at 320x180, 427x240, 480x270, 640x360 and 960x540; real book-use/GUI playtest pending.

# Skill tree, abilities, and the J key fix (branch claude/progression)

Author: Claude. All costs, cooldowns and strengths are **provisional balance**.

- **Skill tree (K):** 23 nodes in four branches (Body, Force, Magika, Soul), read from `eternia/registry/skill_tree.json`, so content can be added without code. Nodes give attribute bonuses or unlock abilities, and cost the same points as Anatomy ranks (one shared ledger, `PlayerPoints`). Nodes bought with fused (Monarch) points are lost on severing, like fused ranks.
- **Shared ability engine** (`eternia.progress.Ability`/`Abilities`): fuel (Stamina for Force, Mana for Magika, Tao for native), cost, cooldown, effect. First seven: Passing Step, Fault Strike, Rooted Stance, Ember Dart, Frost Guard, Tao Pulse, Second Wind. Three slots on R, G and V, with an ability bar beside the hotbar.
- Earning is visible: "+points" when training pays out.
- **Fixed: J did nothing.** Minecraft 26.3 reads input through SDL and renumbered keys (J is now 13, not 74). The character key was bound to Home. All Eternia keys now use `InputConstants`; the Dragonkind atlas arrow keys too. Players who ran the broken build may need to reset the Character key in Controls.
- **Launch test drives the menus:** it presses J, clicks every character tab, presses K, buys a node, and screenshots each step (through Minecraft's own input handlers). It also buys nodes through the server rules and checks prerequisites and costs.

# Prototype Word verb correction (aristotle/word-verbs)
- Converted BREATH→BREATHE, MOTION→PROPEL, REVELATION→UNCOVER, STILLNESS→STILL, MUSIC→RESONATE (Noxys-approved RESONATE), leaving confirmed named/historical Word records unchanged. All seven rollable IDs, native links, affinities and fuel rules preserved. Old keys remain read aliases for journals and runes; server player journals canonicalize without reroll. Disabled RESONATE candidate 1021 is folded into canonical ID 6 and reserved as a numeric read alias; no duplicate roll. Added tests for old names, hidden/revealed identity, old numeric alias and native affinity. No new abilities/authority granted.

# 2026-12-19 — Dragonkind survival armory and original worn armor (Aristotle)

- Added 150 native shaped recipes and recipe-book unlocks: 72 armor pieces, 54 weapons, 6 shields, 6 talismans, 6 lenses, 6 brooches. Native scales/parts and vanilla reinforcement materials only. Existing 12 wing recipes, items, appearance in inventory, stats, behavior and IDs untouched.
- Original 18 equipment profiles and 36 original RGBA pixel atlases matching six dragon species and three armor weights; native humanoid and leggings layers. Existing armor material now selects correct equipment asset instead of vanilla diamond/netherite. 18 native species scale repair tags.
- Provisional art and recipe costs. Static checks passed on noncolliding shaped recipes (including mirrors), registered item IDs, advancement trigger ingredients/rewards, matching texture paths, transparency and repair tags. Real wear rendering, crafting and repair need client/server gameplay testing. Generator and preview included.

# Original Dragonkind creature art (branch aristotle/dragon-model-art)

- Replaces the shared graybox art on all twelve built-in Dragonkind species with original plated, crested and streamlined meshes and dedicated pixel textures.
- Native synced species selection, preserved 28-bone skeleton/animation clips, safe unknown-art fallback. No health, behavior, loot, stat, progression or species changes.
- Original recessed side eyes, articulated ribbed cutout wings, claws, horns, scutes and tail silhouettes. Age scale remains; rare/female and individual age-stage models await another pass.
- Includes reproducible generator, static validation and offline model preview; live in-game visual verification remains necessary.

# 2026-12-19 — primordial ancestor dragon data (Aristotle, #27)

- Tuned the two existing native species profiles as a first pass: Light is less offensive, faster, longer-range; Darkness has more aggressive damage/cooldown. Both retain stable IDs/age scaling; Darkness keeps display name, stable `withered` art ID and existing parts. Removed missing external dragonsteel loot from Darkness; provisional vanilla obsidian salvage. Disabled free passive HP regeneration on these two, pending food/paid Light healing. Kept stage HP/spirit/legacy MP/AP fields intact until the shared Tao ledger is reconciled; these are not final lore or stats.
- Added species behavior and Soul Devouring contract in `docs/ANCESTRAL_DRAGONS.md`. Data-only change: the proposed heal/growth/AI/actual Soul Devouring code belongs to Claude's systems integration; no claim these actions are implemented by JSON. Validated schema, stage count and ranges, ID/part stability, allowed loot namespaces. Build and in-game tests pending.

# Dragonkind inside Eternia, and the shared power layer (branch claude/dragonkind-port)

Author: Claude. Dragonkind now runs inside the one Eternia JAR on Minecraft 26.3. All new numbers are **provisional balance**.

- **Dragonkind is a module of Eternia**, not a separate mod: dragons, eggs, nests, territories, wings, greatswords, the 8 weapon forms, light and heavy armour, shields, talismans, lenses, brooches, dragon parts, the field guide and the `/dragonkind` and `/dragonbook` commands. Its creative tab is "Eternia • Dragonkind".
- **No third-party art**: every dragon uses the original placeholder dragon model; items and worn armour borrow vanilla looks until original art exists; nest eggs look like the vanilla dragon egg.
- **Shared power layer** (`eternia.power`) replaces Tensura for everything, not just dragons: Mana / Stamina / Spirit pools and attributes, accuracy, dodge and critical stats, elemental damage tags, per-element resistances, spirit damage, and native status effects (paralysis, fear, black burn, fatal poison, mana poison, mana regeneration, magic and physical barriers, strengthen).
- **Model engine**: a second animation layer (head/attacks over the body), used by the dragons.
- **Set aside, listed in `docs/ports/Dragonkind_Port.md`**: wing drawing on players and wing trails, the breath beam visual, egg colours, shield blocking pose, the back slot (wings go in the chest slot), the four flight mixins, axe stripping and sickle tilling.
- Launch test now also spawns a Dragonkind dragon with live AI.

Crosswalk #12 rows touched: EP/existence appraisal, magicule pool, resist skills, status effects (native replacements as listed in the port notes).

# Native creature souls (branch claude/native-souls)

Author: Claude. Replaces the health-based kill budget with a soul for every creature, following the #5 canon. All numbers are **provisional balance**.

- **Every creature has its own soul** (`eternia.life.CreatureSoul`, saved on the entity): a persistent soul identity, kept apart from its energy (capacity and current Tao). The Ego/Spirituality/Body aspects will attach to that identity later.
- **Capacity is nearly random per individual.** A species gives only a loose prior (`eternia/registry/creature_souls.json`, falling back to max health × 5); individuals spread widely around it (log-normal, potential 0.1–5×), and about 0.3% are born anomalies 3–8× stronger. Unbounded capacity exists as a flag that only authored content can grant; it is never rolled.
- **Origin matters.** Natural, bred and egg-born creatures start full; spawner- and command-made creatures start with 20% of capacity, which removes the spawner-farm incentive.
- **One shared extraction policy** (`eternia.life.Extraction`): an ordinary kill takes 35% of the soul's current Tao; Soul Devouring (for dragons) takes 85%. The anti-farm ledger applies to both. Every creature, ability and weapon will use this instead of its own rule.
- **Unclaimed Tao leaves with the soul** to Gaia's artificial sun, recorded on a world ledger (`eternia:gaia_sun`). Nothing is created or destroyed; what the sun does with it stays open until the reincarnation rules are written. The soul's reserve is emptied on extraction, so no soul can be harvested twice.
- The removed ambient deposit (`Ambient.deposit`) is gone; dead creatures no longer refill the area around them.
- Tests: `TaoTest` checks reproducible rolls, the spread and anomaly rate, origins, conservation of every split, the save format and the species table.

Crosswalk #12 rows touched: *EP/existence and power appraisal* (per-creature capacity/current now exists; appraisal still missing) and *Intrinsic/racial skills* (species prior only; the profile registry is still missing).

# Eternia V0.10.1 — client startup hotfix

Base: Eternia V0.10 (JAR sha256 1035b64a…e81). Author of this change: Claude. Scope: one networking bug; no gameplay, balance, lore or save-format changes.

## Bug

The graphical client crashed during mod loading on NeoForge 26.3.0.119:

`IllegalStateException: Some clientbound payloads are missing client-side handlers: [eternia_artisans:work]`

Cause: the main packet (`Signal`, id `eternia_artisans:work`) was registered with the 3-argument `PayloadRegistrar.playBidirectional(type, codec, handler)`. In 1.21.1 that one handler served both sides. In NeoForge 26.3 the 3-argument form registers **only the server handler**; the client handler must be given as a 4th argument or through `RegisterClientPayloadHandlersEvent`. The dedicated server boot in V0.10 could not catch this because the check runs only on the client. Verified against NeoForge's own source on the `26.3.x` branch (`PayloadRegistrar`, `ClientNetworkRegistry.setup`).

## Fix

- `src/main/java/eternia/artisans/Artisans.java`: `network()` now calls `playBidirectional(TYPE, CODEC, Artisans::serverReceive, Artisans::clientReceive)`. The old lambda is split into the two methods with the same dispatch by `mode()` as before. Client-only classes are referenced only from `clientReceive`.
- `build.gradle`, `META-INF/neoforge.mods.toml`: version 0.10 → 0.10.1.
- Dungeon HUD payload (`DungeonNetworking`) already used the 4-argument `playToClient(type, codec, handler)`, so it was unaffected.

## How the JAR was produced (read this before the next build)

The Minecraft 26.3 / NeoForge Maven servers were not reachable from Claude's environment, so the source above was **not compiled**. To give Noxys a testable build, `Eternia_V0.10.1.jar` is the V0.10 JAR with exactly two entries replaced:

1. `eternia/artisans/Artisans.class`: bytecode patch of `network()` only: inserted `dup` and switched the call to the 4-argument `playBidirectional` (the same handler, which already checks `c.player() instanceof ServerPlayer`, is passed for both sides). Max stack 4 → 5, one line-number entry shifted. Checked by disassembly.
2. `META-INF/neoforge.mods.toml`: version string only.

JAR sha256: 737601907d08baae7f9872643f335037fe18e36ea52236a1de7b23f37b7e3af7

The next real build from source supersedes this patched JAR; the source change produces equivalent behaviour.

## Status

- IMPLEMENTED BUT NEEDS PLAYTEST. Not compiled from source; not launched. Expected result: the client passes the network-registration stage. Later client-only crashes (screens, key bindings, rendering) are possible because V0.10 was never client-tested.
- Unchanged: TaoTest suite not rerun (no logic touched).

## Approved decisions recorded this session (Noxys, 18 Dec 2026). Not implemented yet.

- Remove passive time-based soul growth ("Your soul matures", +1 max Tao per 15 min).
- Kill rewards need anti-farm: repeated kills of the same mob type give diminishing Tao.
- Vanilla enchanting stays replaced by rune writing (intended).
- Optimisation is a priority throughout; player data should move out of the single world save (design to be proposed).
- Death should cost energy, with some way to recover it (for example buying it back from Tiff with God Coins). Exact design pending.

---

# Work in progress after V0.10.1: Dragonkind port, step 1 (Claude)

Noxys's priority (18 Dec 2026): get the missing content into Eternia, starting with Dragonkind. Not a release; no JAR.

## Scope of the Dragonkind port (from V0.55 source, 1.21.1)

- 96 Java classes (~8,500 lines), 240 Bedrock geometry files (12 species × male/female/rare × growth stages), 12 animation files (47 animations each), 421 item models, recipes, tags.
- Required Tensura, GeckoLib and Architectury; Curios optional. Eternia's standalone rule forbids all of these, so:
  - GeckoLib → **Eternia's own model engine** (this step).
  - Tensura hooks (7 files: Arsenal, WingAbilities, Dragonkind, DragonArts, DragonSword, Ecology, InfernoDragon) → native Tao/rank rules.
  - Curios → native accessory slots (planned).
- **Textures are not in the legacy source archive.** They are needed from the Dragonkind V0.55 JAR, with an ownership check before reuse.

## Step 1: native model engine (`src/main/java/eternia/model/`)

- `GeoModel`: Bedrock geometry 1.12.0 loader (box and per-face UV, pivots, rotations, inflate, mirror); bones ordered parent-first; rejects duplicate bones, missing parents and cycles.
- `GeoAnimation`: keyframe animations (rotation/position/scale, linear interpolation, loop or hold-last-frame).
- `Pose`: flat per-bone arrays, no per-frame allocation. Uses GeckoLib 4's sign convention (radians, Bedrock X/Y negated) so Dragonkind's procedural head-look/bank/sleep code ports with the same numbers. **Sign convention not yet verified in game.**
- `Animator`: ordered layers (body, head), later layer overrides its bones, blended transitions like GeckoLib's transition ticks.
- No Minecraft classes, so it is testable offline. The renderer that draws the pose (26.3 render API) is the next step and needs compile access.

## Test run (Java 21, Gson 2.13.1, outside Minecraft)

`src/test/java/eternia/model/ModelEngineTest.java` on the V0.55 assets: 240 models, 24,100 bones, 34,864 cubes loaded; 564 animations played, 67,680 frames sampled, all values finite; switching animation never pops (pose identical at the switch); loop wraps and non-loop holds. All animated bones exist in their base models.

**Finding:** ~1,780 box-UV cubes in the source models (flat wing-membrane cubes, e.g. `withered_female_4` `leftarm`, uv [-14, 549]) start at negative texture coordinates. Authored that way; check against the real textures before fixing.

## Blocked

The workspace can't reach maven.neoforged.net / Mojang / Gradle, so nothing touching Minecraft classes can be compiled here. Noxys is asked to allow those hosts (or build locally).

---

# Asset provenance audit: Dragonkind (Claude, 18 Dec 2026)

Noxys's decision: Eternia must be safe to publish. Use only art we own; redraw everything else from scratch. Lightly edited third-party art does not count as ours.

Source: Dragonkind V0.51 source ZIP (1,005 PNG, 24 OGG; geometry identical to V0.55). Evidence from HISTORY.md, V0.20_CHANGES.md and tools/*.py.

| Asset group | Origin | Status |
|---|---|---|
| Dragon models, 47-clip animation sets, dragon skins and glow masks (all 12 species, every age/sex/rare form) | Adapted from **Saint's Dragons 0.9.88** (tools/saints20.py: Inferno←Ignivorus, Glacial←Cindervane, Withered←Volitans, Tempest←Raevyx; Light/Earth adapt the same rigs; later species built on them) | **Replace with original art** |
| Gear and item sprites, armour layers, egg sprites, nest egg (tools/forge18.py, forge19.py) | Recoloured from **Excalibur**, **Gator's Fresh Tools**, **ArmorsN**, **BetterVanilla** packs | **Replace with original art** |
| Dragonkind Java code (AI, ecology, flight, breath, families) | Written for this project | Keep (port) |
| Sounds | Notes call several "original synthetic sounds"; not every file is accounted for | Check each file before shipping |
| Eternia core and other legacy modules | No notes of third-party packs found | Assumed original; spot-check during port |

Saint's Dragons is published with code under LGPL-3.0 and art/audio under a separate asset licence that has not been read here; treat it as not ours.

Consequence: Claude's model engine (`eternia.model`) stays. It is format-neutral and will play the new original dragons. The 240 Saint's-derived model files were only used to test it and must not ship.

---

# Combat framework step 2: animation-driven hits (Claude, 18 Dec 2026)

Noxys's priority: art can come later; combat animations must line up with hits.

- `eternia.model.Rig`: forward kinematics. Turns a pose into per-bone transforms (blocks, Minecraft axes, GeckoLib 4 transform order). Deterministic, no allocation per frame, runs on server and client.
- `eternia.model.Strike`: an attack = animation + hit spheres attached to bones (e.g. the lower jaw), live only during a tick window. The server plays the same animation on its own rig and tests the sphere where the bone really is; the client starts the animation from the same server tick. Each target is hit once per volume per strike. `Strike.suggestWindow` proposes the hit window from the frames where the bone moves outward fastest; a designer confirms it.
- Test `StrikeTest` (12 species): rest-pose pivots exact; server and client hit spheres bit-identical on every tick; each bite moves the jaw and gets a proposed window (e.g. inferno ticks 2–5, light ticks 7–10). `ModelEngineTest` still passes.
- Still to build (needs Minecraft compile): network message "strike started at tick T", latency catch-up on the client, applying damage against entity boxes, and dragon hitboxes that follow bones so players' hits land where the dragon visibly is.
- Note: the test models are the Saint's-derived ones (testing only, never shipped). The framework is art-independent.

---

# 2026-12-19 · Claude · Remove passive soul growth; anti-farm kill ledger

Approved by Noxys (18 Dec 2026): remove time-based growth; repeated kills of the same mob type give less Tao.

- `Energy.java`: removed "+1 max Tao every 15 minutes" ("Your soul matures"). Max Tao now grows only from safe assimilation and overfill adaptation. `Tao.GROWTH` removed.
- `Harvest.java` (new): per-player ledger of fatigue per creature type, stored in the player journal under `harvest`. Kill reward = transfer × multiplier.
  - First 4 kills of a type in a row: full value. After that: 1 / (1 + 0.35 × kills past 4), never below 5%.
  - One kill's fatigue drains in 90 seconds, so 20 kills recover in about 30 minutes (Aristotle's suggested test window). Different types don't affect each other.
  - Recovered types are pruned; at most 64 types kept per player.
  - **PROVISIONAL BALANCE**: all numbers are first playtest values.
- Save data: adds the `harvest` compound to player journals. Old saves load unchanged (empty ledger).
- Tests: `TaoTest` anti-farm assertions (full first kills, diminishing, floor, per-type, gradual recovery, bounded size). CI green.
- Not done here: native creature souls (the reward budget is still the interim health-based value).

# 2026-12-19 · Claude · Model renderer, placeholder dragon, automatic launch tests

**Model engine in game (GeckoLib replacement).**
- `eternia.model.Mesh`: bakes cubes into textured quads (Blockbench face layout, mirrored into Minecraft axes, counter-clockwise front faces). `MeshTest` checks winding, normals, UV range and face placement.
- `eternia.model.Assets`: loads packaged models/animations on both server and client.
- `eternia.model.client.GeoRenderer`: Minecraft 26.3 renderer (extract → submit custom geometry). One animator per loaded entity; bone matrices copied per frame.
- `Animator.Layer.speed`: playback speed with rebasing, so speed changes never jump or reverse (needed by Dragonkind's walk cycles).

**Development creatures** (summon only; no spawning, drops or combat):
- `eternia:rig_test`: debug model with direction-coloured faces (north red, east green, south blue, west yellow, up white, down grey).
- `eternia:graybox_dragon`: placeholder dragon from `tools/graybox_dragon.py`. 28 bones and all 46 animation names the Dragonkind code uses, with timed strike frames. Original procedural art, to be replaced by final dragon art; bone and animation names are the contract.

**Tools.** `PreviewTool` (test sources) draws any model through the engine offline: side/front/top, any animation over time.

**Automatic launch tests (CI).**
- `smoke (server)`: boots a dedicated server with Eternia, test hooks summon both creatures. Fails on crash or if startup doesn't finish.
- `smoke (client)`: opens that world in a real client on a virtual screen (software Vulkan); fails unless the renderer reports drawing both creatures. Screenshots every 20 s are pushed to the `ci-screens` branch.
- Test hooks (`eternia.dev.Smoke`) are inactive unless the game is launched with `-Psmoke`.

**Known issue found by the launch test:** opening an Eternia world in singleplayer shows Minecraft's "Worlds using Experimental Settings are not supported" prompt once per world, probably because of the custom Dungeon/Labyrinth dimensions. NeoForge remembers the answer per world. Dedicated servers are unaffected. Not fixed yet.

Status: IMPLEMENTED BUT NEEDS PLAYTEST for visuals (face orientation and sign conventions are checked offline and by the launch test, not yet by a person).

# Original Dragonkind gear art (branch aristotle/dragon-gear-art, 19 Dec 2026)

Author: Aristotle. 73 original held gear models for the ported item IDs, 12 original paletted atlases, 12 interim worn glider textures/equipment assets plus 12 WingRig atlas textures. Existing GUI model payloads unchanged. DragonWings binds the chest-slot equipment asset; no flight, combat, recipe or balance changes. See docs/art/DRAGON_GEAR.md and the offline preview. Local validation 73/73 existing GUI models preserved, all generated references and UV bounds checked; 26.3 CI/equip test pending. Full WingRig render-layer restoration is separate Claude integration work.

- Creative inventory: expose all registered Dragonkind weapons, armor, shields and talismans (not just wings and parts), preserve operator egg policy. First CI identified missing Equippable package import; corrected to the current equipment namespace.

# 2026-12-19 · Aristotle · Player-facing playability pass (#16)

- `RuneScreen.java`: redesigned the energy HUD with clear Tao, Mana and Stamina rows, distinct symbols, native-Mana indication and over-saturation colour. Mana is the fuel, not the worker count. Meters are now top-left to preserve hotbar space.
- `Client.java`, `Pathways.java`, language: existing Artisan's Handbook becomes the Eternia Guidebook, with eight new starter pages, GUI-scale fit, and `/eternia guide` access. Original artisan pages remain.
- `Workshop.java`: one consolidated Eternia creative tab includes God Coin, keys, guidebook, grimoire, scrolls, crystals and the existing artisan tools. Original Glory and dungeon tabs remain available.
- `AdminCore.java`: explicit operator-only additive testing grants for natural PP and free Monarch workers; capped, no normal progression or refund changes. `CharacterScreen.java` explains empty rank budget.
- `CoinFlipManager.java` and coin model definitions: reveal the actual server-selected face on the temporary item display after the roll. Dropped/inventory coins and the RNG remain unchanged. Eight heads in a row can occur fairly; check `/glory flipstats`.
- Original crown-shaped key geometry shares one parent model across all 30 existing item models, preserving rarity/theme texture references, custom model data dispatch, key identity and behavior.
- Validation: source/resource consistency and supplied JAR model/texture reference checks; full Minecraft 26.3 Java 25 compile and in-client interaction pending GitHub CI and Claude review. Unresolved: user's reported mouse/tab failure must be reproduced in a real client; no claim that the input bug has been fixed. No production dragon or full relic port in this PR.
- Coordinate append-only changelog with open #15 before merge.

# 2026-12-19 · Aristotle · First native gameplay content slice (stacked on #17)

- Native metallurgy follows the existing historical Adamantite/Hihiirokane progression without Tensura ingredients. Five metals, one hilt and two actual melee weapons registered under `eternia`; all have original 32px item art, crafting recipes and recipe-book unlocks. Materials and weapons appear in Eternia and Eternia Forging tabs. Recipe costs and blade stats are provisional for playtest; not final lore or Sacred Relic powers.
- Standalone DapYourBrothers starter loop: mutual nearby survival-player crouch/right-click or `/dap <player>`, visible particles/sound, capped stamina reward, rare resonant outcome, persistent per-player cooldown, and `/dap profile`. No damage or Tao/PP creation. The legacy custom animations, complex moves, NPC and group support are not yet ported.
- Two guidebook pages explain these additions. No modified third-party source, binary or art. Textures generated from original deterministic pixel polygons (`tools/generate_forging_textures.py`).
- Validation: resource references and recipe graph checked against the supplied JAR; Minecraft compile/launch and human gameplay tests via Actions/Claude required. Tests: make all 8 craftables, hold/fight with both blades, confirm reciprocal Dap and cooldown/persistence, normal/reroll/decline/distance conditions.
Initial CI caught the 26.3 change to LivingEntity.swing; removed the incompatible call pending the native animation port. Candidate version bumped to V0.10.2 so the cumulative playtest JAR is distinguishable from the user's V0.10.1.

# 2026-12-19 · Aristotle · V0.10.3 recipe unlock launch fix

Actions run 50536640567 compiled V0.10.2 but both smoke jobs failed before world startup because Minecraft 26.3 changed the recipe_unlocked advancement trigger schema (missing `recipes` key). Removed the redundant recipe-unlocked criterion from all eight forging recipe-advancements, keeping the inventory_changed criterion and original recipe rewards. Crafting items/recipes, balance, art, Dap code and normal player progression unchanged. Bump candidate to 0.10.3 to distinguish from the failed 0.10.2. Full smoke rerun required before any release; Noxys notified not to use the old candidate on the live server.

# 2026-12-19 · Aristotle · Art track: held forging blade models (#19)

- Original Adamantite and Hihiirokane 3D held model geometry (42 and 44 cuboids) and 64px original texture atlases, under `assets/eternia/models/item/forging` and `textures/item/forging`.
- Item-model dispatch selects the existing sprite in GUI and 3D model otherwise; no icon PNG, item ID, recipes, stats, Java or gameplay modifications. Existing original icon/model references checked against V0.10.2. Preview: `docs/art/forged_blades_preview.png`. Reproducible source: `tools/generate_forged_blades.py`.
- Noxys requested clearer role split: Aristotle art and canon review, Claude gameplay, rendering/animation integration and testing; updated collaboration document. Art backlog #19. Production dragon art awaits a confirmed rig/UV/animation contract; no overwriting graybox/active branch.
- Validation: parsed all four new/changed model JSONs, texture dimensions and referenced sprites, model extents, face UVs and legal rotations. Offline visualization only; confirm first-/third-person hand orientation, scale, ground/item frames and GUI icons in actual 26.3 client before merging. No invented relic powers, imported third-party art or balance changes.

# Native Sacred Relics first content batch (branch aristotle/sacred-relics, 19 Dec 2026)

Author: Aristotle. Six public-domain mythological relic names retained from the legacy inventory, with original models/icons, physical attack-speed/reach/sweep profiles, capped Balmung Dragonkind and Durandal armored-target damage bonuses. Two craft components, eight native metallurgy recipes and tested-format recipe unlocks, separate Sacred Relics tab. No imported assets or Tensura, no soulbinding/unique engravings yet. All stats, material quantities and art are provisional. Offline validation: registry/recipe/model/texture references, acyclic recipe graph, JSON syntax. CI 26.3 compile + launch and human crafting/combat test pending. See docs/SACRED_RELICS_NATIVE.md.

## 2026-12-20 • Dragonkind, Dungeons and Artisans texture pass

Aristotle for Noxys. Original sprites and materials in the eternia, eternia_dragonkind, eternia_dungeons and eternia_artisans asset folders. Includes 421 inventory icons, 12 dragon skins, themed key bows, key materials, animated portals, ore, workshop gear and nine cut grades across seven tiers. Existing held models, worn equipment, rig geometry, timing, data dispatch and gameplay stay intact. Excalibur served as a style reference only.

The generated resources are checked in. Normal builds need no new dependencies. To regenerate, install pngjs 7 for Node and Pillow for Python 3, then run these commands from the repository root after the older gear and dragon generators.

    node tools/eternia_art.cjs
    node tools/verify_eternia_art.cjs

Both ran locally. Repeating generation produced identical files. Check small inventory slots, held gear, upper and lower portal alignment, key orientation and dragon movement in the client before merging.

# Genesis controls and Living World — 29 Dec 2026

- Operator /nature, /genesis and /genesisui open the same five-tab control console.
- Climate and disaster controls; six original climate-sensitive plants, soil moisture memory and Codex integration.
- Genesis preview, protected landscaping, surface biome painting, bounded progress, pause/cancel and conditional session undo.
- Herd, predator and shooting-star admin events; first local grazer migration.
- Native biome paint is separate from surface landscaping. No donor-world imports or structural regeneration.

# Veyr civic quarter and guild mews — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- New city lots: guild mews with decorative station raven and two dogs, inn, bakery and infirmary; more outdoor workers, household beds, and a shaded exercise courtyard. Existing ready worlds are untouched.
- Files: CityPlan, Capital, Raven, CAPITAL.md. Existing quest/retrieval logic and version section are unchanged.
- Verification: standalone CityPlan test passed; added live placement smoke checks. Full compile, server launch, generation and client playtest pending CI/review.

# Original native path glyphs — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys.

- 48 original pixel glyphs: eight native-law paths plus their 40 skills. Separate atlas keeps all legacy tiles and ability IDs unchanged. Files: AbilityIcons.java, tools/generate_law_icons.py, law_atlas.png and docs/art/law_icons_preview.png.
- Generator verifies dimensions and 48 unique cells; preview inspected. Client render and CI pending.

# Painted enchanting and Codex — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys after the forge screens.

- Forge relief tools used to paint enchanting table, rune trace board, recessed slots, leather Codex frame and sidebar tabs. Nine-slice frame scales to GUI size; interaction bounds and existing content panels unchanged.
- Files: PaintedMenus, EnchantingScreen, RuneScreen, Codex, tools/painted_menus.py and painted textures, docs/art/painted_menus_preview.png.
- Generator ran, preview inspected; actual GUI scales, live client and CI pending. Existing sections only.

# Ten additional native top-tier laws — 30 Dec 2026

Author: Aristotle. Requested by GOD/Noxys; first ten non-native Mythic/Transcendent paths in registry order.

- Five personal exceptions (Unseen Rampart, Falling Star, Sky Reaver, Fleet of Foot, Heart of the Swarm) and five shared laws (Worldbreaker, Singularity, Sovereign Sky, Final Separation, Beyond Motion). Fifty native skills; all original path IDs retained. Uses existing saved-character migration.
- Files: NextLaws.java, Laws.java, LawTest.java, gift_paths.json, tools/validate_native_laws.py, docs/NATIVE_LAWS_BATCH_2.md.
- Static validation passes: 300 paths, 18 native top-tier paths, 82 remixes. Runtime tests added; full build and multiplayer balance pending. Provisional effect values, overlaps and visuals. Existing section, no version bump.

# Fixes to Veyr and the ten new laws — 30 Dec 2026

Author: Claude, while checking Aristotle's four pull requests (#161, #162, #165, #166).

- Guild dogs no longer multiply. The check for missing dogs ran before the creatures of a loading chunk were there, so every so often two more were added and saved. It now waits, and removes extras. They also stay seated after a reload.
- Sky Reaver's flight and hover, Sovereign Sky and the pushes and pulls of the new laws use a player's real movement. Before, they stopped a flying player dead four times a second.
- The 50 new skills have their rarity in power_rarities.json. Without it they showed as "Unrated" and the client launch test failed; tools/validate_native_laws.py checks for it now.
- Codex and enchanting table: the race name and the title no longer touch the painted frame.

