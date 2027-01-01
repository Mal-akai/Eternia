package eternia.boss;

import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The bosses of water, beaches and ice. Each one is made here as a {@link BossSpec}; its fight is a class of its own. */
@EventBusSubscriber(modid = "eternia")
final class SeaBosses {
    private SeaBosses() {}
    static DeferredHolder<EntityType<?>, EntityType<JellyPad>> JELLY_PAD;
    static DeferredHolder<EntityType<?>, EntityType<Minion>> PENGUARD, SNOWBALL; static BossSpec.PropType LOGJAM, LURE, FALSE_LURE;
    static DeferredItem<Item> TUXEDO, HEADLAMP; static DeferredItem<BossItem.Weapon> BUCK_AXE, NEEDLE;
    static DeferredItem<BossItem> SCARF; static DeferredItem<BossItem.Weapon> ICE_BREAKER; static DeferredItem<Item> SKATES;

    /** Called before the registries close. */
    static void all() {
        JELLY_PAD = Bosses.ENTITIES.registerEntityType("jellypad", JellyPad::new, MobCategory.MISC, b -> b.sized(1.9f, .5f).fireImmune().noSave().clientTrackingRange(8));
        gulpepper(); voltaire(); southpaw(); brrtha(); finn();
        PENGUARD = Bosses.ENTITIES.registerEntityType("penguard", Minion::new, MobCategory.MISC, b -> b.sized(.8f, 1.3f).fireImmune().noSave().clientTrackingRange(8).updateInterval(1));
        SNOWBALL = Bosses.ENTITIES.registerEntityType("snowball", Minion::new, MobCategory.MISC, b -> b.sized(1.5f, 1.5f).fireImmune().noSave().clientTrackingRange(8).updateInterval(1));
        waddlesworth(); octavian(); chip(); meltdown(); nightcap();
    }

    private static void gulpepper() {
        var b = BossSpec.of("gulpepper", "Gulpepper", "The Bottomless").body(Gulpepper::new, 2.6f, 2.2f).color(0xffc040).swims()
            .arrives(Place.water(h -> h.is(Tags.Biomes.IS_RIVER), 2), "Something swallowed a boat", "A mouth with a fish around it lies in the river to the **{way}**.")
            .codex("A catfish that is mostly mouth, with an old fishing rod stuck in its back. It is not evil, only hungry.",
                "When it breathes in, **throw it something nasty**: rotten flesh, a pufferfish, a spider eye, gunpowder, or best of all **lit TNT**. It gets sick and lies there. If it swallows you, **hit it three times from the inside**.",
                "**Rivers**, in the water.", "**Spit Take**: breathe in like Gulpepper, **swallow every shot fired at you**, and blow it all back.", "rivers");
        b.special("spit_take", "Still a little damp. Do not ask.", List.of("Right click: breathe in for 1.5 seconds, pulling foes in and swallowing shots", "Then it all comes out: 9 damage, and 4 more for each shot (up to 4)", "Ready again after 20 seconds"), 400, SeaGear::spitTake);
        b.material("gulpepper_whisker", Rarity.UNCOMMON, "It still twitches when a fish swims by.");
        b.material("second_stomach", Rarity.UNCOMMON, "For dessert.");
        b.material("lucky_lure", Rarity.RARE, "Forty anglers want it back.");
        b.item("whisker_rod", SeaGear.WhiskerRod::new, () -> new Item.Properties().durability(320).enchantable(8).rarity(Rarity.UNCOMMON));
        b.item("hearty_gumbo", p -> new BossItem(p, null, "Nobody has ever asked what is in it twice.", List.of("Regeneration II for 8 seconds", "Resistance for 20 seconds"), 0, false, null),
            () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).usingConvertsTo(net.minecraft.world.item.Items.BOWL).food(new FoodProperties.Builder().nutrition(10).saturationModifier(1).alwaysEdible().build(),
                Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(List.of(new MobEffectInstance(MobEffects.REGENERATION, 160, 1), new MobEffectInstance(MobEffects.RESISTANCE, 400, 0)))).build()));
    }
    private static void voltaire() {
        var b = BossSpec.of("voltaire", "Voltaire", "The Shocking Truth").body(Voltaire::new, 3.2f, 4.6f).color(0x3cc8ff).swims()
            .arrives(Place.water(h -> h.is(Tags.Biomes.IS_OCEAN), 4), "The sea is humming", "Blue light drifts under the waves to the **{way}**.")
            .codex("A storm fell into the sea one day and liked it there. Now it drifts, hums, and lets go of its lightning when it gets bored.",
                "Before it lets go it sheds **pads of jelly**. Jump on one: **whoever touches neither water nor ground is safe**, and so is anyone in a **boat**. If it catches nobody, it **shorts itself out** and can be hit.",
                "**Oceans**, at the surface. Bring a boat.", "**Live Wire**: lightning that **jumps to four foes**.", "oceans");
        b.special("live_wire", "Do not lick.", List.of("Right click at a foe within 14 blocks: 11 damage", "It jumps to up to 3 more, 20% weaker each time", "Ready again after 8 seconds"), 160, SeaGear::liveWire);
        b.material("storm_jelly", Rarity.UNCOMMON, "It wobbles in time with the thunder.");
        b.material("stinging_thread", Rarity.UNCOMMON, "Hold it by the other end. No, the other one.");
        b.material("pocket_storm", Rarity.RARE, "It rains a little whenever you lie.");
        b.charge("jelly_pad", "A very small, very bouncy island.", List.of("Right click: sets a pad down on ground or water for 30 seconds", "Throws up whoever lands on it, unless they sneak", "No harm from falling onto it"), 10, SeaGear::jellyPad);
        b.charge("bottled_bolt", "Shake well. Actually, don't.", List.of("Right click: lightning where you look, up to 24 blocks away", "13 damage to foes within 2.6 blocks, half a second later"), 40, SeaGear::bottledBolt);
    }
    private static void southpaw() {
        var b = BossSpec.of("southpaw", "Southpaw", "Undefeated Since Breakfast").body(Southpaw::new, 2.4f, 3.4f).color(0xff4a5a)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_BEACH)), "A bell rings on the beach", "Somebody in boxing gloves is waiting for a challenger to the **{way}**.")
            .codex("A mantis shrimp who found a pair of boxing gloves and never looked back. Fights fair, hits like a cannon.",
                "**Watch the glove that swells**: that one comes next. Every punch you **guard, parry or dodge** wears down the yellow **Balance** bar. Empty it, or answer the **big swing** in time, and it sees stars. While it only stands there, its gloves stop **50%** of blows from the front.",
                "**Beaches**.", "**The Left Hook**: every **third** patient strike on the same foe **bangs a second time**.", "beaches");
        b.weapon("left_hook", SeaGear.HOOK, 1.8, 1400, Rarity.EPIC, BossSpec.mends("chitin"), "The right one is still undefeated.", List.of("Every third patient strike on the same foe bangs again for 60% more", "A rushed strike starts the count over"), SeaGear::leftHook);
        b.material("rainbow_chitin", Rarity.UNCOMMON, "It has colours only shrimps can see. You will have to trust them.");
        b.material("champions_tape", Rarity.UNCOMMON, "Holds together hands, egos and most furniture.");
        b.material("champions_belt", Rarity.RARE, "Undefeated until you.");
        b.weapon("chitin_knuckles", 7.5, 3, 700, Rarity.RARE, BossSpec.mends("chitin"), "Float like a shrimp, sting like a bigger shrimp.", List.of("Very fast", "Every patient strike gives back 2% of your Stamina"), SeaGear::knuckles);
        b.charge("smelling_salts", "On your feet! Nine... nine and a half...", List.of("Right click: gives back 35% of your Stamina", "Ends slowness, weakness, dizziness, blindness and darkness"), 300, SeaGear::smellingSalts);
    }
    private static void brrtha() {
        var b = BossSpec.of("brrtha", "Brrtha", "The Cold Shoulder").body(Brrtha::new, 3, 3.4f).color(0x58d0ff)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_SNOWY) && !h.is(Tags.Biomes.IS_ICY) && !h.is(Biomes.SNOWY_BEACH) && !h.is(Biomes.SNOWY_PLAINS)), "The snow is stamping its feet", "Something huge and shaggy snorts in the cold to the **{way}**.")
            .codex("An old ox with a red scarf and a coat of ice. She likes visitors best from a distance.",
                "Her **four plates of ice** stop **65%** of every blow. **Heavy strikes** crack one each, and so does a **wall, a rock or a tree** she runs into. Without plates she is stunned. Later she stands still to **freeze them back on**: a **heavy strike** stops that.",
                "**Snowy forests, slopes and groves**.", "**Cold Shoulder**: three plates of ice, and each stops **60%** of one blow.", "snowy forests and slopes");
        b.special("cold_shoulder", "For people who talk to you before breakfast.", List.of("Right click: three plates of ice for 60 seconds", "Each takes 60% off one blow and slows whoever struck it", "Ready again after 75 seconds"), 1500, SeaGear::coldShoulder);
        b.material("frost_wool", Rarity.UNCOMMON, "Warm on one side. Guess which side is out.");
        b.material("glacier_shard", Rarity.UNCOMMON, "It has not melted in ten thousand years and is not starting now.");
        b.material("frozen_horn", Rarity.RARE, "Blow into it and somewhere a window ices over.");
        SCARF = b.item("brrthas_scarf", p -> new BossItem(p, null, "Knitted by nobody knows whom. With hooves, maybe.", List.of("Carry it: the cold can't tire, freeze or hurt you"), 0, false, null), () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
        b.special("snow_globe", "There is a tiny Brrtha inside. She is waving.", List.of("Right click: a blizzard where you look, for 10 seconds", "Slows foes within 6 blocks and does 2 damage a second", "Ready again after 45 seconds"), 900, SeaGear::snowGlobe);
    }
    private static void finn() {
        var b = BossSpec.of("finn", "Finn", "Not a Dolphin").body(Finn::new, 2.4f, 1.7f).color(0xff6a5a)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_ICY) || h.is(Biomes.SNOWY_BEACH) || h.is(Biomes.SNOWY_PLAINS) || h.is(Biomes.FROZEN_RIVER)), "A fin cuts through the snow", "It is circling something to the **{way}**. There is no water there.")
            .codex("A shark that took a wrong turn a long time ago and simply kept swimming. **Solid ground is water to it.**",
                "While only its **fin** shows, **65%** of every blow is lost. Keep moving when it dives: a **circle** shows where it comes up. **Step out of it** and the shark lies there like any other fish. **Hit it then**.",
                "**Ice plains, ice spikes and frozen shores**.", "**Thin Ice**: slip **under the ground** where nothing can touch you, and burst out under a foe.", "ice plains and frozen shores");
        b.special("thin_ice", "You are on it.", List.of("Right click: 1.2 seconds under the ground, fast, and nothing touches you", "Then you burst out: 15 damage to foes within 3 blocks, and up they go", "Ready again after 25 seconds"), 500, SeaGear::thinIce);
        b.material("icebound_tooth", Rarity.UNCOMMON, "It grows back. His, not yours.");
        b.material("shark_hide", Rarity.UNCOMMON, "Smooth one way, rude the other.");
        b.material("finn_fin", Rarity.RARE, "Hold it over your head in the snow and watch people run.");
        ICE_BREAKER = b.weapon("ice_breaker", 20, 1.2, 1100, Rarity.RARE, BossSpec.mends("icebound"), "So, do you come here often?", List.of("A patient strike slows your foe for 3 seconds", "30% more damage to slowed foes"), SeaGear::iceBreaker);
        SKATES = b.item("ice_skates", Skates::new, () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.BOOTS).durability(480).repairable(BossSpec.mends("shark")).rarity(Rarity.RARE));
    }
    private static final class Skates extends Item {
        Skates(Properties p) { super(p); }
        @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag flag) {
            BossItem.tell(out, "Stopping is a second lesson.", List.of("Water freezes under your feet, unless you sneak", "Speed III on ice"));
        }
    }

    private static BossItem eaten(Item.Properties p, String joke, String... lines) { return new BossItem(p, null, joke, List.of(lines), 0, false, null); }
    private static Item.Properties food(int full, MobEffectInstance... does) {
        return new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).food(new FoodProperties.Builder().nutrition(full).saturationModifier(.9f).alwaysEdible().build(), Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(List.of(does))).build());
    }

    private static void waddlesworth() {
        var b = BossSpec.of("waddlesworth", "Waddlesworth", "Emperor of Everything Cold").body(Waddlesworth::new, 2.2f, 4.2f).color(0xffc848)
            .arrives(Place.land(h -> h.is(Biomes.FROZEN_OCEAN) || h.is(Biomes.DEEP_FROZEN_OCEAN) || h.is(Biomes.SNOWY_BEACH) || h.is(Biomes.FROZEN_RIVER)), "A fanfare, and a fish", "An emperor with a very small crown holds court to the **{way}**.")
            .codex("An emperor penguin who took the word **emperor** seriously. He has a crown, a robe, and people who slide for him.",
                "His thick down stops **40%** of every blow. But strike one of his **sliding guards** and it slides back: **two of them into the emperor** and he lies on his back. When he slides himself, stand in front of something **solid**.",
                "**Frozen seas, rivers and beaches**.", "**Royal Decree**: three penguins slide through everybody in front of you.", "frozen seas and beaches");
        b.special("royal_decree", "Signed with a flipper.", List.of("Right click: three penguins slide off in front of you", "9 damage to each foe in the way, and they are thrown back", "Ready again after 12 seconds"), 240, SeaToys::decree);
        b.material("royal_down", Rarity.UNCOMMON, "So soft that it refuses to be a weapon.");
        b.material("crown_sardine", Rarity.UNCOMMON, "By appointment to His Majesty.");
        b.material("tiny_crown", Rarity.RARE, "It never fit. Nobody said so.");
        TUXEDO = b.item("tuxedo", p -> new Worn(p, "Always dressed for the occasion. The occasion is fish.", "Swim much faster"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.CHESTPLATE).durability(560).repairable(BossSpec.mends("down")).rarity(Rarity.RARE));
        b.weapon("sardine_sceptre", 15, 1.7, 1000, Rarity.RARE, BossSpec.mends("sardine"), "Smells like authority.", List.of("A patient strike slaps your foe away"), SeaToys::sceptre);
        b.item("sardine_snack", p -> eaten(p, "Head first. Always head first.", "Speed II for 20 seconds", "Water breathing for 2 minutes"), () -> food(7, new MobEffectInstance(MobEffects.SPEED, 400, 1), new MobEffectInstance(MobEffects.WATER_BREATHING, 2400, 0)));
    }
    private static void octavian() {
        var b = BossSpec.of("octavian", "Octavian", "Eight Hands, No Patience").body(Octavian::new, 2.6f, 3.8f).color(0x84d4f0)
            .arrives(Place.land(h -> h.is(Biomes.STONY_SHORE) || h.is(Biomes.MUSHROOM_FIELDS) || h.is(Biomes.MANGROVE_SWAMP)), "Something is rattling its cutlery", "Somebody with a hat and far too many arms came ashore to the **{way}**.")
            .codex("An octopus who won his hat from a captain at cards. He holds **six things** and hits with all of them.",
                "Each attack belongs to a thing he holds. **Parry** it, or land a **heavy strike**, and that thing **flies out of his hand**. Every thing he holds also stops **10%** of a blow. Empty-handed, he is **stunned**, and then goes looking for new ones.",
                "**Stony shores, mangroves and mushroom islands**.", "**Extra Hands**: ghostly arms strike for you for 6 seconds.", "stony shores and mangroves");
        b.special("extra_hands", "Many hands make light work of people.", List.of("Right click: ghostly arms for 6 seconds", "Twice a second they strike the nearest foe within 4 blocks for 5 damage", "Ready again after 25 seconds"), 500, SeaToys::extraHands);
        b.material("grumpy_ink", Rarity.UNCOMMON, "It writes complaints by itself.");
        b.material("suction_cup", Rarity.UNCOMMON, "Plop.");
        b.material("captains_hat", Rarity.RARE, "Won fairly, with four aces in each of two hands.");
        b.weapon("pocket_anchor", 25, .9, 1400, Rarity.RARE, BossSpec.mends("iron"), "It is a very big pocket.", List.of("A patient strike holds your foe to the ground", "and slows them for 2.5 seconds"), SeaToys::anchor);
        b.charge("ink_bomb", "Do not read until thrown.", List.of("Right click: a cloud of ink where you look, for 5 seconds", "Foes in it are blind, slow and weak"), 60, SeaToys::inkBomb);
        b.charge("plunger", "For when stairs are too slow.", List.of("Right click: pulls you to whatever solid thing you look at, up to 24 blocks away", "Sneak to let go", "No harm from falling while it pulls"), 20, SeaToys::grapple);
    }
    private static void chip() {
        var b = BossSpec.of("chip", "Chip", "Licensed to Gnaw").body(Chip::new, 2.4f, 3.6f).color(0xffd23c).dull()
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_RIVER) && !h.is(Biomes.FROZEN_RIVER) || h.is(Tags.Biomes.IS_TAIGA) && !h.is(Tags.Biomes.IS_SNOWY)), "You hear gnawing. Loud gnawing", "A very large beaver in a hard hat is measuring the land to the **{way}**.")
            .codex("A beaver with a hard hat, a vest and a plan. Nobody knows what the plan is for.",
                "Every **wall of logs** that stands makes him **20%** tougher. **Smash them**: when the last one falls, so does he. Or stand **behind a wall** when he swings or throws: **his own logs break it** and he can't bear it. When he calls **TIMBER**, step aside.",
                "**Riverbanks and taiga**.", "**Timber!**: a tree falls the way you look.", "riverbanks and taiga");
        LOGJAM = b.prop("logjam", 2.2f, 1.9f, 4, () -> net.minecraft.world.level.block.Blocks.SPRUCE_LOG, false);
        b.special("timber", "The tree is a loan. It comes back.", List.of("Right click: a tree falls the way you look, 12 blocks long", "16 damage to foes under it, and they can hardly walk for 2.5 seconds", "Ready again after 16 seconds"), 320, SeaToys::timber);
        b.material("gnawed_timber", Rarity.UNCOMMON, "Cut to size. Nobody asked which size.");
        b.material("beaver_oil", Rarity.UNCOMMON, "Waterproof, windproof, date-proof.");
        b.material("hard_hat", Rarity.RARE, "Safety first. Gnawing second.");
        BUCK_AXE = b.weapon("buck_axe", 22, 1, 1100, Rarity.RARE, BossSpec.mends("gnawed"), "The teeth are real.", List.of("25% more damage to foes with at least half their health"), SeaToys::buckAxe);
        b.item("packed_lunch", p -> eaten(p, "Bark sandwich, no crust. The crust was the sandwich.", "Haste II for a minute", "Strength for 20 seconds"), () -> food(9, new MobEffectInstance(MobEffects.HASTE, 1200, 1), new MobEffectInstance(MobEffects.STRENGTH, 400, 0)));
    }
    private static void meltdown() {
        var b = BossSpec.of("meltdown", "Meltdown", "In Pieces, Thank You").body(Meltdown::new, 2.3f, 4.2f).color(0xff8a3c)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_SNOWY)).when((w, p, at) -> w.isRaining() || w.isDarkOutside()), "Somebody built a snowman. Nobody built a snowman", "It was not there a moment ago. It stands to the **{way}** and it is looking at you.")
            .codex("A snowman who comes apart and is fine with it. He is at his calmest in three pieces.",
                "**Fire** does **50%** more to him. When he falls apart, **three snowballs** roll about on their own and nobody can hurt him. **Smash them**: each one costs him health for good, and if all three are gone he comes back **stunned**. Each one left **heals** him.",
                "**Snowy lands, at night or while it snows**.", "**Pull Yourself Together**: gives back **35%** of the health you have lost.", "snowy lands at night");
        b.special("pull_yourself_together", "Good advice, for once.", List.of("Right click: over 1.5 seconds, gives back 35% of the health you have lost", "Puts out fire", "Ready again after 45 seconds"), 900, SeaToys::pullTogether);
        b.material("stubborn_snow", Rarity.UNCOMMON, "It has been told to melt. It declined.");
        b.material("coal_eye", Rarity.UNCOMMON, "It still follows you around the room.");
        b.material("carrot_nose", Rarity.RARE, "He will smell you coming anyway.");
        b.weapon("carrot_rapier", 11, 2.2, 800, Rarity.RARE, BossSpec.mends("carrot"), "En garde! Also, lunch.", List.of("Quick", "1 in 4 patient strikes feeds you a little"), SeaToys::rapier);
        b.charge("avalanche_ball", "Started small. They all do.", List.of("Right click: a huge snowball falls where you look, up to 24 blocks away", "11 damage to foes within 3 blocks, and slows them"), 40, SeaToys::avalanche);
        b.item("hot_cocoa", p -> eaten(p, "He drank it once. Only once.", "Regeneration for 15 seconds", "Fire resistance for 30 seconds"), () -> food(5, new MobEffectInstance(MobEffects.REGENERATION, 300, 0), new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0)));
    }
    private static void nightcap() {
        var b = BossSpec.of("nightcap", "Nightcap", "Last Light Before Bed").body(Nightcap::new, 2.8f, 3).color(0xffe080).swims()
            .arrives(Place.water(h -> h.is(Tags.Biomes.IS_DEEP_OCEAN), 8).when(Place.NIGHT), "A small warm light under the water", "It looks so friendly. It is to the **{way}**, and there are teeth around it.")
            .codex("An anglerfish who sells light by the minute. The price is you.",
                "When it **turns the lights out**, four small lights swim round you. Three are tricks that **burst**. Strike **the one that flickers** and the fish behind it is stunned. Strike none, and it bites. When it raises its lamp, **look away**.",
                "**Deep oceans, at night**.", "**Night Light**: a flash that blinds everybody who looks at you.", "deep oceans at night");
        LURE = b.prop("lure", .9f, .9f, 1, () -> net.minecraft.world.level.block.Blocks.OCHRE_FROGLIGHT, true); FALSE_LURE = b.prop("false_lure", .9f, .9f, 1, () -> net.minecraft.world.level.block.Blocks.OCHRE_FROGLIGHT, true);
        b.special("night_light", "Sleep tight. Mostly tight.", List.of("Right click: a flash for 11 blocks around", "Foes who look your way take 8 damage and are blind, weak and slow", "Ready again after 20 seconds"), 400, SeaToys::nightLight);
        b.material("lantern_gland", Rarity.UNCOMMON, "Battery not included. It is a gland.");
        b.material("needle_tooth", Rarity.UNCOMMON, "One of four hundred.");
        b.material("burnt_out_bulb", Rarity.RARE, "It has seen things. Briefly.");
        HEADLAMP = b.item("headlamp", p -> new Worn(p, "Fish follow you around now.", "See in the dark, under water too"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.HELMET).durability(420).repairable(BossSpec.mends("gland")).rarity(Rarity.RARE));
        NEEDLE = b.weapon("toothpick", 9.5, 2.6, 900, Rarity.RARE, BossSpec.mends("needle"), "For very big sandwiches.", List.of("Fast", "30% more damage while you stand in the dark"), null);
        b.charge("glow_jar", "The fireflies moved out. Something else moved in.", List.of("Right click: every foe within 28 blocks glows through walls for 15 seconds", "You see in the dark for a minute"), 100, SeaToys::glowJar);
    }
    /** Armour with a joke and a use. */
    private static final class Worn extends Item {
        private final String joke; private final List<String> lines;
        Worn(Properties p, String joke, String... lines) { super(p); this.joke = joke; this.lines = List.of(lines); }
        @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag flag) { BossItem.tell(out, joke, lines); }
    }

    @SubscribeEvent static void attributes(EntityAttributeCreationEvent e) { for (var type : List.of(JELLY_PAD.get(), PENGUARD.get(), SNOWBALL.get())) e.put(type, LivingEntity.createLivingAttributes().add(Attributes.FOLLOW_RANGE, 1).add(Attributes.MAX_HEALTH, 20).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.1).build()); }

    @EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
    static final class Looks {
        private Looks() {}
        @SubscribeEvent static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(JELLY_PAD.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .8f)); e.registerEntityRenderer(PENGUARD.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .4f)); e.registerEntityRenderer(SNOWBALL.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .7f)); }
    }
}
