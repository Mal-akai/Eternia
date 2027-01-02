package eternia.guide;

import java.util.List;

/**
 * One step of the beginner guide (GOD/Noxys, 27 Dec 2026: "pretend its 8 year olds and make like a full videogame step by
 * step what to do"). Short words, one action per line. A line may use the Emphasis marks and {@code %key.name%} for a
 * key the player can change. {@code grid} is a crafting recipe to draw: nine item ids ("" is empty), then what it makes.
 */
public record Quest(String level, String id, String icon, String title, List<String> steps, String tip, List<String> grid) {
    private static Quest q(String level, String id, String icon, String title, String tip, String... steps) {
        return new Quest(level, id, icon, title, List.of(steps), tip, List.of());
    }
    /** The same step with a recipe: nine words for the squares ("-" is empty), then the result. */
    private Quest grid(String nine, String makes) {
        var cells = new java.util.ArrayList<String>();
        for (String c : nine.split(" ")) cells.add(c.equals("-") ? "" : id(c));
        cells.add(id(makes));
        return new Quest(level, id, icon, title, steps, tip, List.copyOf(cells));
    }
    private static String id(String s) { return s.contains(":") ? s : "minecraft:" + s; }

    private static final String WAKE = "Level 1: Wake up", LIVE = "Level 2: Stay alive", GROW = "Level 3: Get strong", DUNGEON = "Level 4: Your first dungeon",
        MAGIC = "Level 5: Magic gear", HERO = "Level 6: Hero", LEGEND = "Level 7: Legend";
    /** How many monsters the "Beat 10 monsters" step wants, and how much health makes a monster big. */
    static final int KILLS = 10, BIG = 60;

    public static final List<Quest> ALL = List.of(
        q(WAKE, "born", "nether_star", "Meet The One", "You can change your **power** and **background** until you press **Enter Eternia**. {-The wheel spins only once.}",
            "**Walk** to the giant made of stars.",
            "Pick a **body** and press **Confirm**. {+New player? Pick Humankind.} Their skills level up twice as fast.",
            "A **wheel** spins. Where it stops is **your race**!",
            "Pick a **power**. This is your super power!",
            "Pick a **background**. It gives you your first items. {+New player? Pick Warrior.}",
            "Press **Enter Eternia**."),
        q(WAKE, "satchel", "eternia:starter_satchel", "Open your Starter Satchel", "You get **1 free satchel every day** you play. Day 7 is the best one!",
            "Find the **Starter Satchel** in your items.",
            "**Hold it** and **right-click**.",
            "Loot! Open the **small satchels** inside too."),
        q(WAKE, "armour", "iron_chestplate", "Put on your armour", "Lost your way? Press **%key.eternia.character%** and click **Library**, then **Guide**. The **gold** step is always the next one.",
            "Press **%key.inventory%** to open your bag.",
            "Hold **Shift** and **click** your helmet and your chestplate.",
            "Put your **sword** in the bottom row."),
        q(WAKE, "power", "blaze_powder", "Use your power", "Nothing happened? **Wait a little.** The box must fill up again, and you need enough **Stamina** or **Mana**.",
            "Look at the **boxes** near your items. Each one shows a **key** and a skill.",
            "Press **%key.eternia.ability_1%**. That is your **power**!",
            "Press **%key.eternia.ability_2%**. That is your **body move**."),
        q(WAKE, "scroll", "eternia:skill_book", "Read your scroll", "Every scroll teaches **1 new skill**. You can craft more scrolls later.",
            "You have **1 scroll**. Hold it and **right-click**. You learn its skill!",
            "New skills jump into your **empty boxes** by themselves."),
        q(WAKE, "key", "name_tag", "Try your new skills", "Is a skill **not in a box**? Press **%key.eternia.character%** and click **Skills**. Click the **skill**, then click a **box** at the bottom.",
            "Press the keys of **every skill** in your boxes.",
            "Try all of them **one time**. {+You win another scroll!}"),

        q(LIVE, "tools", "wooden_pickaxe", "Make a pickaxe", "Click the **green book** in your bag. It shows you every recipe you can make.",
            "In the city? **Walk out of it** first. {-You can't break blocks in the city.}",
            "**Hold left-click** on a tree to get **logs**.",
            "Press **%key.inventory%**. Turn logs into **planks**, and planks into **sticks**.",
            "Put **4 planks** in the small square. That makes a **crafting table**.",
            "Put the table down and **right-click** it. Make the **pickaxe**.")
            .grid("oak_planks oak_planks oak_planks - stick - - stick -", "wooden_pickaxe"),
        q(LIVE, "eat", "cooked_beef", "Eat some food", "Food fills your **Tao** too. That is the energy of your soul.",
            "Hurt? Hungry? **Hold food** and **hold right-click**.",
            "Need more food? Cows, pigs and chickens drop **meat**. **Cook it** in a furnace."),
        q(LIVE, "sleep", "red_bed", "Sleep in a bed", "**Did you die?** You wake up at your **bed**. {+Your things are safe.} Press **%key.eternia.body%** to get them back.",
            "Get **3 wool** from sheep. All 3 must be the **same colour**.",
            "Make a **bed** and put it down **inside a house**.",
            "When it gets dark, **right-click the bed**. {-Monsters come out at night!}")
            .grid("- - - white_wool white_wool white_wool oak_planks oak_planks oak_planks", "white_bed"),
        q(LIVE, "iron", "iron_ingot", "Get some iron", "{-Never dig straight down.} You could fall into lava.",
            "Mine **8 cobblestone** and make a **furnace**.",
            "Make a **stone pickaxe**. Find a cave and mine **iron ore**. It has orange dots.",
            "Put the **raw iron** at the top of the furnace, and **coal** at the bottom.")
            .grid("cobblestone cobblestone cobblestone cobblestone - cobblestone cobblestone cobblestone cobblestone", "furnace"),

        q(GROW, "hunt", "iron_sword", "Beat 10 monsters", "See a glowing **Fate Cache**? **Break it!** There is a prize inside.",
            "Hit monsters with your **sword** and your **power**.",
            "Low on hearts? **Run away and eat.** That is smart, not scared.",
            "Monsters sometimes drop **satchels**. Pick them up and open them!"),
        q(GROW, "block", "shield", "Block a hit", "Block at the **very last moment** for a **parry**! The monster stumbles, and your next hit is **stronger**.",
            "Make a **shield**. Hold it and press **%key.swapOffhand%** to put it in your **other hand**.",
            "A monster comes close? **Hold right-click.** The shield {+stops the hit}!",
            "**Only a sword?** Holding it up stops **arrows**, {-not hits}. Press right-click **just before** the hit.")
            .grid("oak_planks iron_ingot oak_planks oak_planks oak_planks oak_planks - oak_planks -", "shield"),
        q(GROW, "rank", "golden_apple", "Make your body stronger", "**50 points** make **1 rank**. Every body rank gives you {+more health} too. Fighting something **big** gives **double** points.",
            "**Fight and mine** until you read **Body rank ready!**",
            "Press **%key.eternia.character%**, then click **Character**.",
            "Click a **body part**. Click **+**. Click **Apply**.",
            "{-You can't undo it}, so read what it gives you first."),
        q(GROW, "job", "eternia:bounty_board", "Take a quest", "The board has **4 daily quests** and **1 tale**. You get **new quests every 20 minutes**.",
            "Make a **Bounty Board**. Put it down and **right-click** it. The **Guild** in the city has one too.",
            "Click the **top quest**, then press **Accept**. {+It is the easiest one.}")
            .grid("oak_planks oak_planks oak_planks oak_planks paper oak_planks stick - stick", "eternia:bounty_board"),
        q(GROW, "paid", "eternia:common_satchel", "Finish the quest", "**Harder quests pay better satchels.** **Guild points** raise your rank, and a higher rank pays **more coins**.",
            "**Do** what the quest says.",
            "Go back to the board and press **Claim**. {+You get a satchel!}"),
        q(GROW, "raven", "eternia:raven_whistle", "Call your raven", "It rests out of sight if you **sneak** and **right-click** the whistle. **Lost the whistle?** Open a bounty board and you get a new one.",
            "After your first quest the Guild sends you a **raven**. {+It is yours!}",
            "**Right-click** the **Raven Whistle**. Take a new quest **from anywhere**.",
            "Finish it. Your raven **flies off with the proof** and **comes back with your reward**.",
            "Did the quest ask for **items**? Use the whistle again and press **Send the raven**."),

        q(DUNGEON, "ready", "shield", "Get ready", "**If you die in there**, your things wait **outside**, where you walked in. {+Nothing is lost.} **Friends** can use the same portal.",
            "Wear **4 pieces of armour**: helmet, chestplate, leggings and boots.",
            "Bring a **sword**, a **shield**, **10 food** and some **torches**.",
            "**Sleep in your bed** first. If you die, you wake up there."),
        q(DUNGEON, "enter", "eternia_dungeons:dungeon_key_common", "Open a dungeon", "Your **Starter Satchel** had a key in it. No key? Make one like this.",
            "Hold the **Common key**. **Hold right-click** for 2 seconds.",
            "**Right-click** again. Wait for the **portal**.",
            "**Walk into** the portal!")
            .grid("- iron_ingot - iron_ingot amethyst_shard iron_ingot - iron_ingot -", "eternia_dungeons:dungeon_key_common"),
        q(DUNGEON, "clear", "wither_skeleton_skull", "Beat the guardian", "Too hard? Some dungeons have a **sanctuary** room. Its swirl takes you home **safe**.",
            "Find the **stairs** and go down. You have **30 minutes**.",
            "The boss is called the **guardian**. **Hold up your shield** or step back when it swings. Then hit it.",
            "You won? {-The dungeon falls down in 5 minutes!} **Open the chests**, then **run into the portal**."),

        q(MAGIC, "crystal", "eternia_artisans:uncut", "Dig up a magic crystal", "Go **deep**, where the stone is **dark**. Press **F3** to see your height: **Y must be below -5**.",
            "Look for **glowing crystals** in the dark stone. Bring an **iron pickaxe**.",
            "**Right-click** the crystals with your pickaxe.",
            "**Watch the lights**, then click the same spots **in the same order**.",
            "{-5 misses and the crystals break.}"),
        q(MAGIC, "dust", "eternia_artisans:common_mana_crystal_dust", "Turn it into dust", "A **bad** cut gives **more dust**. So you can't really lose here!",
            "Make a **grindstone** and put it down.",
            "Hold the **crystal** and **right-click** the grindstone.",
            "**Click** when the needle is on **gold**. Do it until the crystal is done.")
            .grid("stick stone_slab stick oak_planks - oak_planks - - -", "grindstone"),
        q(MAGIC, "ink", "eternia_artisans:magic_ink", "Make magic ink", "Want **better ink**? Mix this ink with **better crystal dust**.",
            "Beat a **squid** in the water. It drops an **ink sac**.",
            "Melt **sand** in a furnace to get glass. **3 glass** make **3 bottles**.",
            "Mix **1 ink sac** and **1 bottle**.")
            .grid("ink_sac glass_bottle - - - - - - -", "eternia_artisans:magic_ink"),
        q(MAGIC, "enchant", "enchanting_table", "Put magic on your sword", "It costs **1 ink** and **20 Mana**. If you miss the line, you lose **nothing**. Try again!",
            "Make an **enchanting table** and **right-click** it.",
            "Put your **sword** in the first box and your **ink** in the second box.",
            "Click a line in the **list**. **Sharpness** is a good one.",
            "**Hold left-click** and draw over the shape, from **gold** to **blue**.")
            .grid("- book - eternia_artisans:common_mana_crystal_dust amethyst_shard eternia_artisans:common_mana_crystal_dust smooth_stone smooth_stone smooth_stone", "enchanting_table"),
        q(MAGIC, "spell", "eternia:skill_book", "Learn a magic spell", "**Halflings** have almost no Mana, so they can't learn this one. Press **I did this** to skip it.",
            "Mix **paper**, a **feather** and **sugar**. That makes the **Wayfarer's Pulse** scroll.",
            "**Right-click** the scroll to learn it.",
            "Press **%key.eternia.character%**, click **Spells**, and put it on a key. {+Now you can run fast!}")
            .grid("paper feather sugar - - - - - -", "eternia:skill_book"),
        q(MAGIC, "circuit", "amethyst_cluster", "Make your magic stronger", "More magic points also give you **more Mana**.",
            "**Use spells** and other **Mana** skills until you read **Magika rank ready!**",
            "Press **%key.eternia.character%**, click **Character**, then **Circuits**.",
            "Click a **body part**. Click **+**. Click **Apply**."),
        q(MAGIC, "forge", "smithing_table", "Make your own sword", "Press **Esc** any time. Your work is **saved**.",
            "Make a **smithing table**. Bring **5 iron ingots**, **1 oak plank** and **1 coal**.",
            "**Empty your hand.** Hold **%key.sneak%** and **right-click** the table. Press **Spend materials & begin**.",
            "**Fire:** press **Heat** until the white mark is in the **green**. Press **Skim** until no slag is left, then **Pour**.",
            "**Hammer:** a white mark swings on the bar below. When it is in the **green**, click a tall bar. Stop at its **white line**. Too cold? Press **Reheat**.",
            "**Water and wheel:** wait until the mark is in the **green**. Then press **Temper** or **Grind**. {+Be quick!}",
            "Press **Collect equipment**. {+You made that!}")
            .grid("iron_ingot iron_ingot - oak_planks oak_planks - oak_planks oak_planks -", "smithing_table"),

        q(HERO, "science", "eternia:research_desk", "Learn some science", "You can study **48 things**: cars, robots, even a **spaceship**! See them all: press **%key.eternia.character%**, click **Library**, then **Science**.",
            "Make a **Research Desk**. Put it down and **right-click** it.",
            "Click **Machine Parts**, then **Study**. It takes **4 iron** and **4 copper ingots**.",
            "Now go and play. {+In 3 minutes you know it!} Did you forge something already? Then it is **faster and cheaper**.",
            "Go back to the desk. Click **Machine Parts**, then **Build**.")
            .grid("glass book copper_ingot oak_planks oak_planks oak_planks oak_planks - oak_planks", "eternia:research_desk"),
        q(HERO, "ten", "experience_bottle", "Get your power to level 10", "New skills open at level **10, 25, 50** and **75**.",
            "**Use your power** a lot. Every time you use it, it grows.",
            "See its level in **%key.eternia.character%**, then **Skills**.",
            "{+At level 10 you get a new skill!} Put it on a key."),
        q(HERO, "big", "eternia:barkmaul_hide", "Beat a big monster", "**Look at a monster from close by** and its page opens in your Codex. {+Read how to beat it!}",
            "Press **%key.eternia.character%**, click **Library**, then **Discovery**. {-Black shapes} are creatures you have not met.",
            "Click one. It tells you **where it lives**. Find one with **60 health** or more.",
            "Go and **beat it**. Big monsters drop **special parts** for better gear."),
        q(HERO, "mythril", "eternia:magisteel_ingot", "Make Mythril", "You can use **Mythril** at the smithing table for **stronger gear**.",
            "Beat **mephits** or **elementals** to get **motes**. Any 2 motes work.",
            "Mix them with **iron** and **common crystal dust**.")
            .grid("- iron_ingot - eternia:fire_mote eternia_artisans:common_mana_crystal_dust eternia:fire_mote - iron_ingot -", "eternia:magisteel_ingot"),
        q(HERO, "harder", "eternia_dungeons:dungeon_key_uncommon", "Beat a harder dungeon", "Does your key open no portal? It is a **sealed key**. It points to a **treasure vault** in the world.",
            "Make an **Uncommon key** from a **Common key** and **4 gold ingots**.",
            "Wear your **best armour**. This guardian has **2 times** the health!",
            "**Beat it** and get out.")
            .grid("- gold_ingot - gold_ingot eternia_dungeons:dungeon_key_common gold_ingot - gold_ingot -", "eternia_dungeons:dungeon_key_uncommon"),
        q(HERO, "boss", "eternia:mobile_home", "Beat your first boss", "Its prize is the **Mobile Home**. Hold it and **right-click** to hide in a house!",
            "Wear **iron armour** and go to a **beach**. A message tells you when **Rentfree** is near. It is a **giant crab** that lives in a house.",
            "It does not come? Make a **Strongly Worded Letter** from **paper, a feather, an ink sac and a diamond**. Write **Rentfree** on it at an **anvil**, then **right-click** outside.",
            "**Smash its 2 empty houses** first. Then it can't hide in them.",
            "**Break the house** on its back. {+Now hit the soft crab!}",
            "See a **circle** on the ground? {-Run out of it!}"),
        q(HERO, "nether", "netherrack", "Visit the Nether", "{-Never sleep in a bed there. It explodes!} Wear **1 piece of gold armour** so piglins leave you alone.",
            "Mine **10 obsidian** with a **diamond pickaxe**.",
            "Build a **door shape**: 4 wide and 5 high. You can leave out the corners.",
            "**Light it** with flint and steel, and walk in."),
        q(HERO, "soul", "soul_campfire", "Bind an item to your soul", "{+You keep it when you die, and nobody can take it.} You can bind **3 things**. **Sacred Relics** are awake from the start.",
            "**Use** your best tool or weapon a lot. **Repair it 3 times** on an **anvil**. One day {+it wakes up} and gets a name!",
            "Make a **soul campfire**. You find **soul sand** in the **Nether**. Put **4 lit candles** around the fire.",
            "**Right-click** the fire with your item. **2 lights** fly in circles.",
            "Press **%key.sneak%** when the lights **touch**. Do it **5 times**.")
            .grid("- stick - stick soul_sand stick oak_log oak_log oak_log", "soul_campfire"),

        q(HERO, "camp", "eternia:city_banner", "Start your own town", "{+They gather wood, stone and food by themselves.} You only pick **what** and **where**.",
            "Make a **City Banner**. Any colour of wool works.",
            "Find a big, **flat, open** place **far from the cities**. Put the banner down.",
            "**4 settlers** walk in and build a camp. **Right-click the banner** to see your page.",
            "**Right-click** your **Builder's Wand**, pick a building and **place** it. {+They build it for you!}")
            .grid("gold_ingot white_wool gold_ingot white_wool book white_wool - oak_log -", "eternia:city_banner"),
        q(HERO, "village", "red_bed", "Grow your camp into a village", "Not enough wood? Build a **Trade Post** and **order it from Veyr** for coins.",
            "Build a **Cottage** (beds bring people), a **Woodcutters' Lodge**, a **Quarry** and a **Farm**.",
            "Want it fast? Put **3 stacks of logs** and **4 stacks of cobblestone** in the **City Store**.",
            "Click the banner, then **Become a Village**. {+New buildings unlock!}",
            "{-No food, or broken houses nobody mends? People leave.} Keep the **City Store** filled."),

        q(LEGEND, "evolve", "dragon_egg", "Evolve your power", "Your level starts again at **1**, but you **keep all your skills**.",
            "Get your power to **level 100**.",
            "Press **%key.eternia.character%**, click **Skills**, click **Evolve now**, then click **Evolve**."),
        q(LEGEND, "end", "end_stone", "Visit The End", "Look **down** when you see an **Enderman**. They get angry if you look at them.",
            "Make **Eyes of Ender** from **ender pearls** and **blaze powder**.",
            "**Throw one** and follow it. It shows you the way to a **stronghold**.",
            "Fill the **portal** with eyes and **jump in**."),
        q(LEGEND, "dragon", "dragon_head", "Beat a dragon", "Hear a **roar**? A dragon just landed near you. Dragons never live **close to where the world starts**.",
            "Even a baby dragon has {-800 health}. **Bring friends!**",
            "**Look at it** from far away. Then read its page in the **Library**, under **Discovery**: what it breathes and what hurts it.",
            "Fight it **away from its den**. {-The den fights too!}",
            "{-Die near the den and there is no Soul Run.} A **friend** can revive you: **hold right-click** on your body."),
        q(LEGEND, "labyrinth", "eternia_dungeons:dungeon_key_legendary", "Beat the Labyrinth", "This is the **hardest dungeon** in the game: **10 floors**. {-No Soul Run in there!} Only a **friend** can revive you.",
            "Find **3 key pieces**: one in a **labyrinth ruin**, one in a **crypt**, one in a **sealed vault**.",
            "Carry all 3. Use one on an **enchanting table** to make the **Legendary key**.",
            "Open it with your friends and **beat the guardian**."),
        q(LEGEND, "ascend", "end_crystal", "Let your soul take over", "{-You can't undo it.} All your ranks turn into **Tao**. The more ranks, the more Tao!",
            "Train **" + eternia.power.Scaling.ASCEND_RANKS + " ranks**. Body ranks and circuit ranks both count.",
            "Do **" + eternia.power.Scaling.ASCEND_DEEDS + " great deeds**. Press **%key.eternia.character%**, click **Soul**, then **Ascension** to see the list.",
            "Press **Let go of Systemus**. {+Now your soul makes you stronger, with no points!}"));

    public static Quest of(String id) { return ALL.stream().filter(q -> q.id().equals(id)).findFirst().orElse(null); }
}
