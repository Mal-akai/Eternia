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
    static DeferredHolder<EntityType<?>, EntityType<Minion>> PENGUARD, SNOWBALL, KRAKARM, SERPENT, BORIS, BOMBSHELL; static BossSpec.PropType LOGJAM, LURE, FALSE_LURE, STEWPOT, ICE_PILLAR, MOTHLIGHT;
    static DeferredItem<Item> TUXEDO, HEADLAMP, SHELLBACK, PLUMED_HELM, SLIPPERS, LIFE_RING, WOOLLY_HAT, TWO_SCARF, KEEPERS_CAP, PUNCTUAL_BOOTS, SILK_CLOAK, ADMIRALS_COAT, CROWN_OF_TIDES; static DeferredItem<BossItem> SECOND_THOUGHTS; static DeferredItem<BossItem.Weapon> BUCK_AXE, NEEDLE;
    static DeferredItem<BossItem> SCARF; static DeferredItem<BossItem.Weapon> ICE_BREAKER; static DeferredItem<Item> SKATES;

    /** Called before the registries close. */
    static void all() {
        JELLY_PAD = Bosses.ENTITIES.registerEntityType("jellypad", JellyPad::new, MobCategory.MISC, b -> b.sized(1.9f, .5f).fireImmune().noSave().clientTrackingRange(8));
        gulpepper(); voltaire(); southpaw(); brrtha(); finn();
        PENGUARD = Bosses.ENTITIES.registerEntityType("penguard", Minion::new, MobCategory.MISC, b -> b.sized(.8f, 1.3f).fireImmune().noSave().clientTrackingRange(8).updateInterval(1));
        SNOWBALL = Bosses.ENTITIES.registerEntityType("snowball", Minion::new, MobCategory.MISC, b -> b.sized(1.5f, 1.5f).fireImmune().noSave().clientTrackingRange(8).updateInterval(1));
        waddlesworth(); octavian(); chip(); meltdown(); nightcap(); buster(); atoll(); tuskwell(); thermidor(); plie();
        KRAKARM = helper("krakarm", 1.1f, 4.2f); SERPENT = helper("serpent_coil", 1.9f, 1.9f); BORIS = helper("boris", 1.5f, 2.8f);
        beamer(); aurora(); woolworth(); jormungarry(); kraig(); BOMBSHELL = helper("bombshell", .95f, 1); crocodial(); mothership(); unsinkable(); proteus(); SeaArmour.all();
    }

    private static DeferredHolder<EntityType<?>, EntityType<Minion>> helper(String id, float width, float height) { return Bosses.ENTITIES.registerEntityType(id, Minion::new, MobCategory.MISC, b -> b.sized(width, height).fireImmune().noSave().clientTrackingRange(8).updateInterval(1)); }

    private static void gulpepper() {
        var b = BossSpec.of("gulpepper", "Gulpepper", "The Bottomless").level(10).body(Gulpepper::new, 2.6f, 2.2f).color(0xffc040).swims()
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
        var b = BossSpec.of("voltaire", "Voltaire", "The Shocking Truth").level(38).body(Voltaire::new, 3.2f, 4.6f).color(0x3cc8ff).swims()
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
        var b = BossSpec.of("southpaw", "Southpaw", "Undefeated Since Breakfast").level(18).body(Southpaw::new, 2.4f, 3.4f).color(0xff4a5a)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_BEACH)), "A bell rings on the beach", "Somebody in boxing gloves is waiting for a challenger to the **{way}**.")
            .codex("A mantis shrimp who found a pair of boxing gloves and never looked back. Fights fair, hits like a cannon.",
                "**Watch the glove that swells**: that one comes next. Every punch you **guard, parry or dodge** wears down the yellow **Balance** bar. Empty it, or answer the **big swing** in time, and it sees stars. While it only stands there, its gloves stop **50%** of blows from the front.",
                "**Beaches**.", "**The Left Hook**: every **third** patient strike on the same foe **bangs a second time**.", "beaches");
        b.weapon("left_hook", 1.8, 1400, Rarity.EPIC, BossSpec.mends("chitin"), "The right one is still undefeated.", List.of("Every third patient strike on the same foe bangs again for 60% more", "A rushed strike starts the count over"), SeaGear::leftHook);
        b.material("rainbow_chitin", Rarity.UNCOMMON, "It has colours only shrimps can see. You will have to trust them.");
        b.material("champions_tape", Rarity.UNCOMMON, "Holds together hands, egos and most furniture.");
        b.material("champions_belt", Rarity.RARE, "Undefeated until you.");
        b.weapon("chitin_knuckles", 3, 700, Rarity.RARE, BossSpec.mends("chitin"), "Float like a shrimp, sting like a bigger shrimp.", List.of("Very fast", "Every patient strike gives back 2% of your Stamina"), SeaGear::knuckles);
        b.charge("smelling_salts", "On your feet! Nine... nine and a half...", List.of("Right click: gives back 35% of your Stamina", "Ends slowness, weakness, dizziness, blindness and darkness"), 300, SeaGear::smellingSalts);
    }
    private static void brrtha() {
        var b = BossSpec.of("brrtha", "Brrtha", "The Cold Shoulder").level(26).body(Brrtha::new, 3, 3.4f).color(0x58d0ff)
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
        var b = BossSpec.of("finn", "Finn", "Not a Dolphin").level(30).body(Finn::new, 2.4f, 1.7f).color(0xff6a5a)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_ICY) || h.is(Biomes.SNOWY_BEACH) || h.is(Biomes.SNOWY_PLAINS) || h.is(Biomes.FROZEN_RIVER)), "A fin cuts through the snow", "It is circling something to the **{way}**. There is no water there.")
            .codex("A shark that took a wrong turn a long time ago and simply kept swimming. **Solid ground is water to it.**",
                "While only its **fin** shows, **65%** of every blow is lost. Keep moving when it dives: a **circle** shows where it comes up. **Step out of it** and the shark lies there like any other fish. **Hit it then**.",
                "**Ice plains, ice spikes and frozen shores**.", "**Thin Ice**: slip **under the ground** where nothing can touch you, and burst out under a foe.", "ice plains and frozen shores");
        b.special("thin_ice", "You are on it.", List.of("Right click: 1.2 seconds under the ground, fast, and nothing touches you", "Then you burst out: 15 damage to foes within 3 blocks, and up they go", "Ready again after 25 seconds"), 500, SeaGear::thinIce);
        b.material("icebound_tooth", Rarity.UNCOMMON, "It grows back. His, not yours.");
        b.material("shark_hide", Rarity.UNCOMMON, "Smooth one way, rude the other.");
        b.material("finn_fin", Rarity.RARE, "Hold it over your head in the snow and watch people run.");
        ICE_BREAKER = b.weapon("ice_breaker", 1.2, 1100, Rarity.RARE, BossSpec.mends("icebound"), "So, do you come here often?", List.of("A patient strike slows your foe for 3 seconds", "30% more damage to slowed foes"), SeaGear::iceBreaker);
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
        var b = BossSpec.of("waddlesworth", "Waddlesworth", "Emperor of Everything Cold").level(22).body(Waddlesworth::new, 2.2f, 4.2f).color(0xffc848)
            .arrives(Place.land(h -> h.is(Biomes.FROZEN_OCEAN) || h.is(Biomes.DEEP_FROZEN_OCEAN) || h.is(Biomes.SNOWY_BEACH) || h.is(Biomes.FROZEN_RIVER)), "A fanfare, and a fish", "An emperor with a very small crown holds court to the **{way}**.")
            .codex("An emperor penguin who took the word **emperor** seriously. He has a crown, a robe, and people who slide for him.",
                "His thick down stops **40%** of every blow. But strike one of his **sliding guards** and it slides back: **two of them into the emperor** and he lies on his back. When he slides himself, stand in front of something **solid**.",
                "**Frozen seas, rivers and beaches**.", "**Royal Decree**: three penguins slide through everybody in front of you.", "frozen seas and beaches");
        b.special("royal_decree", "Signed with a flipper.", List.of("Right click: three penguins slide off in front of you", "9 damage to each foe in the way, and they are thrown back", "Ready again after 12 seconds"), 240, SeaToys::decree);
        b.material("royal_down", Rarity.UNCOMMON, "So soft that it refuses to be a weapon.");
        b.material("crown_sardine", Rarity.UNCOMMON, "By appointment to His Majesty.");
        b.material("tiny_crown", Rarity.RARE, "It never fit. Nobody said so.");
        TUXEDO = b.item("tuxedo", p -> new Worn(p, "Always dressed for the occasion. The occasion is fish.", "Swim much faster"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.CHESTPLATE).durability(560).repairable(BossSpec.mends("down")).rarity(Rarity.RARE));
        b.weapon("sardine_sceptre", 1.7, 1000, Rarity.RARE, BossSpec.mends("sardine"), "Smells like authority.", List.of("A patient strike slaps your foe away"), SeaToys::sceptre);
        b.item("sardine_snack", p -> eaten(p, "Head first. Always head first.", "Speed II for 20 seconds", "Water breathing for 2 minutes"), () -> food(7, new MobEffectInstance(MobEffects.SPEED, 400, 1), new MobEffectInstance(MobEffects.WATER_BREATHING, 2400, 0)));
    }
    private static void octavian() {
        var b = BossSpec.of("octavian", "Octavian", "Eight Hands, No Patience").level(34).body(Octavian::new, 2.6f, 3.8f).color(0x84d4f0)
            .arrives(Place.land(h -> h.is(Biomes.STONY_SHORE) || h.is(Biomes.MUSHROOM_FIELDS) || h.is(Biomes.MANGROVE_SWAMP)), "Something is rattling its cutlery", "Somebody with a hat and far too many arms came ashore to the **{way}**.")
            .codex("An octopus who won his hat from a captain at cards. He holds **six things** and hits with all of them.",
                "Each attack belongs to a thing he holds. **Parry** it, or land a **heavy strike**, and that thing **flies out of his hand**. Every thing he holds also stops **10%** of a blow. Empty-handed, he is **stunned**, and then goes looking for new ones.",
                "**Stony shores, mangroves and mushroom islands**.", "**Extra Hands**: ghostly arms strike for you for 6 seconds.", "stony shores and mangroves");
        b.special("extra_hands", "Many hands make light work of people.", List.of("Right click: ghostly arms for 6 seconds", "Twice a second they strike the nearest foe within 4 blocks for 5 damage", "Ready again after 25 seconds"), 500, SeaToys::extraHands);
        b.material("grumpy_ink", Rarity.UNCOMMON, "It writes complaints by itself.");
        b.material("suction_cup", Rarity.UNCOMMON, "Plop.");
        b.material("captains_hat", Rarity.RARE, "Won fairly, with four aces in each of two hands.");
        b.weapon("pocket_anchor", .9, 1400, Rarity.RARE, BossSpec.mends("iron"), "It is a very big pocket.", List.of("A patient strike holds your foe to the ground", "and slows them for 2.5 seconds"), SeaToys::anchor);
        b.charge("ink_bomb", "Do not read until thrown.", List.of("Right click: a cloud of ink where you look, for 5 seconds", "Foes in it are blind, slow and weak"), 60, SeaToys::inkBomb);
        b.charge("plunger", "For when stairs are too slow.", List.of("Right click: pulls you to whatever solid thing you look at, up to 24 blocks away", "Sneak to let go", "No harm from falling while it pulls"), 20, SeaToys::grapple);
    }
    private static void chip() {
        var b = BossSpec.of("chip", "Chip", "Licensed to Gnaw").level(6).body(Chip::new, 2.4f, 3.6f).color(0xffd23c).dull()
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_RIVER) && !h.is(Biomes.FROZEN_RIVER) || h.is(Tags.Biomes.IS_TAIGA) && !h.is(Tags.Biomes.IS_SNOWY)), "You hear gnawing. Loud gnawing", "A very large beaver in a hard hat is measuring the land to the **{way}**.")
            .codex("A beaver with a hard hat, a vest and a plan. Nobody knows what the plan is for.",
                "Every **wall of logs** that stands makes him **20%** tougher. **Smash them**: when the last one falls, so does he. Or stand **behind a wall** when he swings or throws: **his own logs break it** and he can't bear it. When he calls **TIMBER**, step aside.",
                "**Riverbanks and taiga**.", "**Timber!**: a tree falls the way you look.", "riverbanks and taiga");
        LOGJAM = b.prop("logjam", 2.2f, 1.9f, 4, () -> net.minecraft.world.level.block.Blocks.SPRUCE_LOG, false);
        b.special("timber", "The tree is a loan. It comes back.", List.of("Right click: a tree falls the way you look, 12 blocks long", "16 damage to foes under it, and they can hardly walk for 2.5 seconds", "Ready again after 16 seconds"), 320, SeaToys::timber);
        b.material("gnawed_timber", Rarity.UNCOMMON, "Cut to size. Nobody asked which size.");
        b.material("beaver_oil", Rarity.UNCOMMON, "Waterproof, windproof, date-proof.");
        b.material("hard_hat", Rarity.RARE, "Safety first. Gnawing second.");
        BUCK_AXE = b.weapon("buck_axe", 1, 1100, Rarity.RARE, BossSpec.mends("gnawed"), "The teeth are real.", List.of("25% more damage to foes with at least half their health"), SeaToys::buckAxe);
        b.item("packed_lunch", p -> eaten(p, "Bark sandwich, no crust. The crust was the sandwich.", "Haste II for a minute", "Strength for 20 seconds"), () -> food(9, new MobEffectInstance(MobEffects.HASTE, 1200, 1), new MobEffectInstance(MobEffects.STRENGTH, 400, 0)));
    }
    private static void meltdown() {
        var b = BossSpec.of("meltdown", "Meltdown", "In Pieces, Thank You").level(14).body(Meltdown::new, 2.3f, 4.2f).color(0xff8a3c)
            .arrives(Place.land(h -> h.is(Tags.Biomes.IS_SNOWY)).when((w, p, at) -> w.isRaining() || w.isDarkOutside()), "Somebody built a snowman. Nobody built a snowman", "It was not there a moment ago. It stands to the **{way}** and it is looking at you.")
            .codex("A snowman who comes apart and is fine with it. He is at his calmest in three pieces.",
                "**Fire** does **50%** more to him. When he falls apart, **three snowballs** roll about on their own and nobody can hurt him. **Smash them**: each one costs him health for good, and if all three are gone he comes back **stunned**. Each one left **heals** him.",
                "**Snowy lands, at night or while it snows**.", "**Pull Yourself Together**: gives back **35%** of the health you have lost.", "snowy lands at night");
        b.special("pull_yourself_together", "Good advice, for once.", List.of("Right click: over 1.5 seconds, gives back 35% of the health you have lost", "Puts out fire", "Ready again after 45 seconds"), 900, SeaToys::pullTogether);
        b.material("stubborn_snow", Rarity.UNCOMMON, "It has been told to melt. It declined.");
        b.material("coal_eye", Rarity.UNCOMMON, "It still follows you around the room.");
        b.material("carrot_nose", Rarity.RARE, "He will smell you coming anyway.");
        b.weapon("carrot_rapier", 2.2, 800, Rarity.RARE, BossSpec.mends("carrot"), "En garde! Also, lunch.", List.of("Quick", "1 in 4 patient strikes feeds you a little"), SeaToys::rapier);
        b.charge("avalanche_ball", "Started small. They all do.", List.of("Right click: a huge snowball falls where you look, up to 24 blocks away", "11 damage to foes within 3 blocks, and slows them"), 40, SeaToys::avalanche);
        b.item("hot_cocoa", p -> eaten(p, "He drank it once. Only once.", "Regeneration for 15 seconds", "Fire resistance for 30 seconds"), () -> food(5, new MobEffectInstance(MobEffects.REGENERATION, 300, 0), new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0)));
    }
    private static void nightcap() {
        var b = BossSpec.of("nightcap", "Nightcap", "Last Light Before Bed").level(62).body(Nightcap::new, 2.8f, 3).color(0xffe080).swims()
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
        NEEDLE = b.weapon("toothpick", 2.6, 900, Rarity.RARE, BossSpec.mends("needle"), "For very big sandwiches.", List.of("Fast", "30% more damage while you stand in the dark"), null);
        b.charge("glow_jar", "The fireflies moved out. Something else moved in.", List.of("Right click: every foe within 28 blocks glows through walls for 15 seconds", "You see in the dark for a minute"), 100, SeaToys::glowJar);
    }
    private static void buster() {
        var b = BossSpec.of("buster", "Buster", "Full of Himself").level(46).body(Buster::new, 2.6f, 2.6f).color(0xffb040).dull().swims()
            .arrives(Place.water(h -> h.is(Biomes.WARM_OCEAN) || h.is(Biomes.LUKEWARM_OCEAN) || h.is(Biomes.DEEP_LUKEWARM_OCEAN), 5), "Something is taking a very deep breath", "A very round fish with a very high opinion of itself is to the **{way}**.")
            .codex("A pufferfish who has never lost an argument, because nobody stays until the end.",
                "**Every blow pumps him up**. Past half, his spines prick whoever strikes by hand. When he is **full he bursts**: get **7 blocks away**. Then he lies there, flat and sorry. Left alone he calms down.",
                "**Warm oceans**.", "**Puff Piece**: swell up, shrug off **60%** of every blow, then **burst**.", "warm oceans");
        b.special("puff_piece", "You are, in fact, kind of a big deal.", List.of("Right click: swell up for 3 seconds. Blows do 60% less, and who strikes you gets pricked", "Then you burst: 12 damage to foes within 5 blocks", "Ready again after 22 seconds"), 440, SeaLoot::puffPiece);
        b.material("rude_quill", Rarity.UNCOMMON, "It only writes insults.");
        b.material("doubtful_fillet", Rarity.UNCOMMON, "The chef says it is fine. The chef is sweating.");
        b.material("deflated_ego", Rarity.RARE, "It whistles a little if you squeeze it.");
        b.weapon("prickle_mace", 1.2, 1100, Rarity.RARE, BossSpec.mends("quill"), "Hug it. Go on.", List.of("A patient strike also does 4 damage to every other foe within 2 blocks"), SeaLoot::mace);
        b.charge("prickle_bomb", "The floor is fish.", List.of("Right click: spines all over the floor where you look, for 5 seconds", "3 damage a second to foes on it, and slows them"), 60, SeaLoot::prickleBomb);
        b.item("risky_sushi", p -> eaten(p, "One in every none has died of it. So far.", "Resistance for 20 seconds", "Water breathing for 3 minutes"), () -> food(8, new MobEffectInstance(MobEffects.RESISTANCE, 400, 0), new MobEffectInstance(MobEffects.WATER_BREATHING, 3600, 0)));
    }
    private static void atoll() {
        var b = BossSpec.of("atoll", "Atoll", "Not an Island").level(58).body(Atoll::new, 3.4f, 2.1f).color(0x48d4e4)
            .arrives(Place.land(h -> h.is(Biomes.BEACH) || h.is(Tags.Biomes.IS_JUNGLE)).when(Place.DAY), "An island just walked ashore", "A beach with a palm tree, and legs, came out of the sea to the **{way}**.")
            .codex("A turtle old enough to have her own beach. Sailors have marked her on maps eleven times, in eleven places.",
                "From the ground, her shell stops **75%** of every blow. **Right-click her to climb on her back**: up there every blow does **30%** more. When she shakes, **sneak** to hold on. If a **coconut** falls while you are up there, step aside and let it hit **her**.",
                "**Beaches and jungles, by day**.", "**Island Time**: everybody else takes it easy for 5 seconds.", "beaches and jungles by day");
        b.special("island_time", "It is always five o'clock on her.", List.of("Right click: foes within 9 blocks are very slow and weak for 5 seconds", "Regeneration II for you, for just as long", "Ready again after 25 seconds"), 500, SeaLoot::islandTime);
        b.material("island_shell", Rarity.UNCOMMON, "Hold it to your ear. It sighs.");
        b.material("stubborn_coconut", Rarity.UNCOMMON, "It has beaten better hammers than yours.");
        b.material("pocket_island", Rarity.RARE, "Population: one crab.");
        SHELLBACK = b.item("shellback", p -> new Worn(p, "Turn around. No, the other way.", "Blows from behind do 40% less"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.CHESTPLATE).durability(620).repairable(BossSpec.mends("shell")).rarity(Rarity.RARE));
        b.weapon("palm_reader", 1, 1000, Rarity.RARE, BossSpec.mends("coconut"), "I see a great lump in your future.", List.of("A patient strike throws your foe into the air"), SeaLoot::palm);
        b.charge("coconut_bomb", "Gravity does the rest.", List.of("Right click: throw it up to 24 blocks", "9 damage to foes within 2 blocks. They see stars and can hardly walk"), 40, SeaLoot::coconut);
    }
    private static void tuskwell() {
        var b = BossSpec.of("tuskwell", "Sir Tuskwell", "Knight of the Ice Floe").level(54).body(Tuskwell::new, 2.5f, 3.6f).color(0x58a8ff)
            .arrives(Place.land(h -> h.is(Biomes.FROZEN_OCEAN) || h.is(Biomes.DEEP_FROZEN_OCEAN) || h.is(Biomes.SNOWY_BEACH) || h.is(Biomes.SNOWY_PLAINS)).when(Place.DAY), "A horn sounds, rather badly", "A walrus in half a suit of armour demands satisfaction to the **{way}**.")
            .codex("A walrus who read one book about knights, and ate it. He has no horse. He has not noticed.",
                "From the front his shield stops **50%**. When he blows his horn he will **joust**: **sprint straight at him and strike as you meet**, and he is the one who falls. Or step aside and let him find a **wall**.",
                "**Snowy plains and frozen shores, by day**.", "**Full Tilt**: charge with a lance of ice.", "snowy plains and frozen shores by day");
        b.special("full_tilt", "Horse not included. Horse not needed.", List.of("Right click: charge 13 blocks the way you look", "13 damage to foes in the way, and they fly", "Ready again after 12 seconds"), 240, SeaLoot::fullTilt);
        b.material("walrus_ivory", Rarity.UNCOMMON, "He grows a new one every winter. He complains every spring.");
        b.material("knightly_whisker", Rarity.UNCOMMON, "Waxed twice a day.");
        b.material("dented_visor", Rarity.RARE, "You should see the wall.");
        PLUMED_HELM = b.item("plumed_helm", p -> new Worn(p, "The feather adds speed. Everybody knows that.", "Speed II while you sprint"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.HELMET).durability(440).repairable(BossSpec.mends("ivory")).rarity(Rarity.RARE));
        b.weapon("icicle_lance", 1.4, 1000, Rarity.RARE, BossSpec.mends("ivory"), "Serve cold.", List.of("A patient strike slows your foe for 1.5 seconds"), SeaLoot::lance);
        b.charge("thrown_gauntlet", "Sir! I have another one of these.", List.of("Right click: challenges the foe you look at, up to 20 blocks away", "For 10 seconds you have Strength, they are weak and glow, and other monsters forget about you"), 200, SeaLoot::gauntlet);
    }
    private static void thermidor() {
        var b = BossSpec.of("thermidor", "Thermidor", "Chef of the Day").level(42).body(Thermidor::new, 2.2f, 4.2f).color(0xff7020)
            .arrives(Place.land(h -> h.is(Biomes.BEACH) || h.is(Biomes.STONY_SHORE) || h.is(Biomes.MANGROVE_SWAMP)).when(Place.NIGHT), "Something smells delicious", "A lobster in a chef's hat is looking for ingredients to the **{way}**. You have arms and legs. That will do.")
            .codex("He escaped from a pot once. He kept the pot.",
                "He puts a **pot** on the fire in the middle of the fight. Every dinner makes his blows **15%** stronger and heals him. **Knock the pot over first and you get his dinner**: food, Strength and Regeneration. It also breaks his heart.",
                "**Beaches, stony shores and mangroves, at night**.", "**Chef's Kiss**: dinner for you and everybody on your side.", "beaches at night");
        STEWPOT = b.prop("stewpot", 1.5f, 1.6f, 4, () -> net.minecraft.world.level.block.Blocks.CAULDRON, true);
        b.special("chefs_kiss", "Mwah.", List.of("Right click: a hot meal for you and every player on your side within 8 blocks", "Strength for 15 seconds, Regeneration II for 5 seconds", "Ready again after 45 seconds"), 900, SeaLoot::chefsKiss);
        b.material("red_shell", Rarity.UNCOMMON, "It was blue before the accident.");
        b.material("secret_spice", Rarity.UNCOMMON, "It is paprika. Tell nobody.");
        b.material("tall_toque", Rarity.RARE, "The taller the hat, the longer the wait.");
        b.weapon("claw_cracker", .95, 1200, Rarity.RARE, BossSpec.mends("red_shell"), "Poetic justice, with butter.", List.of("A patient strike sets your foe on fire for 3 seconds"), SeaLoot::cracker);
        b.charge("boiling_soup", "Careful. Plate's hot.", List.of("Right click: throw it up to 18 blocks", "7 damage to foes within 3 blocks, and they burn for 5 seconds"), 40, SeaLoot::soup);
        b.item("lobster_roll", p -> eaten(p, "He would want you to have it. He would not.", "Strength for 30 seconds", "Saturation"), () -> food(10, new MobEffectInstance(MobEffects.STRENGTH, 600, 0), new MobEffectInstance(MobEffects.SATURATION, 20, 0)));
    }
    private static void plie() {
        var b = BossSpec.of("plie", "Pli\u00e9", "Prima Ballerina").level(50).body(Plie::new, 1.8f, 4.4f).color(0xff8cc4)
            .arrives(Place.land(h -> h.is(Biomes.CHERRY_GROVE) || h.is(Biomes.FROZEN_RIVER) || h.is(Biomes.MEADOW)), "Somewhere, a harp", "A very tall swan is dancing to the **{way}**. Do not clap.")
            .codex("The prettiest duckling, and she never let anyone forget it.",
                "Only blows struck **from inside her circle of light** count in full. From the dark, **75%** is lost. The light wanders: **move with it**. **Seven blows** from the light bring the curtain down and she is stunned. If nobody joins her, she bows, and **heals**.",
                "**Cherry groves, meadows and frozen rivers**.", "**Spotlight**: a circle where your side is strong and foes are weak.", "cherry groves and meadows");
        b.special("spotlight", "And now: you.", List.of("Right click: a light where you look, for 10 seconds", "Strength and Speed II for your side in it. Foes in it are weak and glow", "Ready again after 35 seconds"), 700, SeaLoot::spotlight);
        b.material("swan_quill", Rarity.UNCOMMON, "It signs autographs by itself.");
        b.material("silk_ribbon", Rarity.UNCOMMON, "Eleven metres. All one shoe.");
        b.material("tiny_tiara", Rarity.RARE, "She has forty. She counts them.");
        SLIPPERS = b.item("dancing_slippers", p -> new Worn(p, "They know the steps. You don't have to.", "Jump higher", "Falls hurt 70% less"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.BOOTS).durability(460).repairable(BossSpec.mends("ribbon")).rarity(Rarity.RARE));
        b.weapon("quill_fencer", 2, 900, Rarity.RARE, BossSpec.mends("swan_quill"), "The pen is mightier. This is both.", List.of("Quick", "A patient strike gives you Speed II for 2 seconds"), SeaLoot::fencer);
        b.charge("feather_fan", "Shoo.", List.of("Right click: blows every foe in front of you away, up to 8 blocks"), 60, SeaLoot::fan);
    }
    // ---- for players well past diamond ---------------------------------------------------------------------------
    /** What an item of it does, as its tooltip says it. */
    private static int n(BossSpec b, double harm) { return (int) b.gear(harm); }
    private static void beamer() {
        var b = BossSpec.of("beamer", "Old Beamer", "The Lighthouse That Left").level(66).body(Beamer::new, 3, 7.2f).color(0xffe060)
            .arrives(Place.land(h -> h.is(Biomes.STONY_SHORE) || h.is(Biomes.BEACH) || h.is(Biomes.SNOWY_BEACH)).when(Place.NIGHT), "The lighthouse is not where it was", "Something tall, bright and annoyed is walking along the coast to the **{way}**.")
            .codex("He stood in one place for two hundred years, and ships still hit the rocks. So he took the rock with him.",
                "His stone stops **50%** of every blow. When he lights his **beam**, hold up a **shield or a sword**: a guard throws the light back, a **parry** counts double, and **three** dazzle him. Dazzled, blows do **twice** as much. At half his health there are **two beams**.",
                "**Beaches and stony shores, at night**.", "**High Beam**: two seconds of burning light the way you look.", "beaches and stony shores at night");
        b.special("high_beam", "Please dip for oncoming traffic.", List.of("Right click: a beam of light the way you look for 2 seconds, 22 blocks far", n(b, SeaFinds.BEAM) + " damage five times, and it sets foes on fire", "Ready again after 16 seconds"), 320, SeaFinds::highBeam);
        b.material("stubborn_brick", Rarity.UNCOMMON, "It has views on mortar.");
        b.material("lens_shard", Rarity.UNCOMMON, "Look through it and everything is the horizon.");
        b.material("beamer_heart", Rarity.RARE, "Still warm. Still turning.");
        KEEPERS_CAP = b.item("keepers_cap", p -> new Worn(p, "Nobody lands on my watch.", "You see in the dark", "Foes within 12 blocks glow"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.HELMET).durability(620).repairable(BossSpec.mends("lens")).rarity(Rarity.RARE));
        b.weapon("door_knocker", .85, 1800, Rarity.RARE, BossSpec.mends("brick"), "Anybody home?", List.of("A patient strike throws everybody within 3 blocks of your foe back"), SeaFinds::knocker);
        b.charge("fog_in_a_jar", "Coastal. Vintage.", List.of("Right click: fog round you for 6 seconds. You are invisible in it", "Foes in it are blind and slow"), 200, SeaFinds::fog);
    }
    private static void aurora() {
        var b = BossSpec.of("aurora", "Aurora & Boris", "The Northern Lights, in Two Parts").level(70).body(Aurora::new, 1.5f, 2.8f).color(0x50ffb0)
            .arrives(Place.land(h -> h.is(Biomes.SNOWY_TAIGA) || h.is(Biomes.GROVE) || h.is(Biomes.SNOWY_PLAINS)).when(Place.NIGHT), "The sky is on the ground", "Green light and purple light are chasing each other to the **{way}**.")
            .codex("The northern lights are two foxes. They are twins, they share one life, and they do not take turns when they fight.",
                "Only the one who **shines** can be hurt, and they pass the light on. When they **crouch on both sides of you**, wait, then **step out of the line**: if they miss you they run **into each other**. Then both can be hurt. At half their life they wait for you to move first.",
                "**Snowy forests and plains, at night**.", "**Northern Lights**: two foxes of light run through your foes from both sides.", "snowy forests at night");
        b.special("northern_lights", "Batteries not needed.", List.of("Right click: two foxes of light run through the place you look at, up to 16 blocks away", n(b, SeaFinds.FOX) + " damage each", "Ready again after 15 seconds"), 300, SeaFinds::lights);
        b.material("aurora_fur", Rarity.UNCOMMON, "Green. Softer than it has any right to be.");
        b.material("boris_fur", Rarity.UNCOMMON, "Purple. It would like you to notice it too.");
        b.material("twin_star", Rarity.RARE, "They argued about who gets to drop it.");
        TWO_SCARF = b.item("shared_scarf", p -> new Worn(p, "Made for two necks.", "Speed II at night", "You leap higher"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.CHESTPLATE).durability(780).repairable(BossSpec.mends("aurora_fur")).rarity(Rarity.RARE));
        b.weapon("dusk_and_dawn", 1.9, 1600, Rarity.RARE, BossSpec.mends("aurora_fur"), "Two edges, two opinions.", List.of("Quick", "A patient strike hits a second time, for " + n(b, SeaFinds.DUSK) + " damage of light"), SeaFinds::dusk);
        b.charge("foxfire", "Follow it. Go on.", List.of("Right click: a light where you look, up to 20 blocks away, for 5 seconds", "Monsters within 10 blocks chase it instead of you, then it bursts: " + n(b, SeaFinds.FIRE) + " damage within 3 blocks"), 100, SeaFinds::foxfire);
    }
    private static void woolworth() {
        var b = BossSpec.of("woolworth", "Woolworth", "The Last Ice Age").level(74).body(Woolworth::new, 3.6f, 5.2f).color(0x70d0ff)
            .arrives(Place.land(h -> h.is(Biomes.SNOWY_PLAINS) || h.is(Biomes.ICE_SPIKES) || h.is(Biomes.SNOWY_SLOPES)).when(Place.DAY), "It got colder", "A hill of wool with an igloo on top is moving to the **{way}**.")
            .codex("The ice age ended. Nobody told him, and nobody is going to.",
                "His wool stops **40%** of every blow. When the **blizzard** comes, stand **behind a pillar of ice**; nothing else helps. When he **paws the ground**, stand so that a **pillar** is between you: he runs into it and is stunned. At half his health your pillar **breaks**, so have a second one in mind.",
                "**Snowy plains, slopes and ice spikes, by day**.", "**Cold Snap**: your own small blizzard.", "snowy plains by day");
        ICE_PILLAR = b.prop("icepillar", 1.6f, 4.4f, 4, () -> net.minecraft.world.level.block.Blocks.PACKED_ICE, true);
        b.special("cold_snap", "Wear a coat.", List.of("Right click: a blizzard within 8 blocks of you for 6 seconds, and it goes where you go", n(b, SeaFinds.SNAP) + " damage every second. Foes in it are slow", "Ready again after 25 seconds"), 500, SeaFinds::coldSnap);
        b.material("mammoth_wool", Rarity.UNCOMMON, "Itches like history.");
        b.material("ice_tusk", Rarity.UNCOMMON, "Somebody drew a little hunter on it. He did not do well.");
        b.material("pocket_igloo", Rarity.RARE, "The light is on. You hear a very small kettle.");
        WOOLLY_HAT = b.item("woolly_hat", p -> new Worn(p, "Grandmother made it. His grandmother.", "You do not freeze", "Resistance in cold lands"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.HELMET).durability(620).repairable(BossSpec.mends("wool")).rarity(Rarity.RARE));
        b.weapon("tusk_tusk", .8, 1800, Rarity.RARE, BossSpec.mends("tusk"), "Disappointed, but not surprised.", List.of("A patient strike freezes your foe to the spot for 1.5 seconds"), SeaFinds::tusk);
        b.charge("instant_pillar", "Just add water. And stand back.", List.of("Right click: a pillar of ice breaks out of the ground where you look, up to 16 blocks away", n(b, SeaFinds.SPIKE) + " damage to foes within 2 blocks, and up they go"), 50, SeaFinds::pillar);
    }
    private static void jormungarry() {
        var b = BossSpec.of("jormungarry", "Jormungarry", "The World Serpent (Small World)").level(78).body(Jormungarry::new, 2.2f, 2.3f).color(0x50f0b0).swims()
            .arrives(Place.water(h -> h.is(Tags.Biomes.IS_DEEP_OCEAN), 8), "The horizon moved", "A very long back just went by to the **{way}**. It is still going by.")
            .codex("He is long enough to go round the whole world. Not this one. A smaller one.",
                "When he swims **a ring round you**, you have four seconds. **Dive or rise** out of it, or stay and land **five blows from the inside**: then he chokes on his own tail. Do neither, and the ring closes. Outside the ring his scales stop **70%**. At half his health the water **pulls you in**.",
                "**Deep oceans**. Bring something to breathe.", "**Full Circle**: a ring of water that pulls your foes together and crushes them.", "deep oceans");
        b.special("full_circle", "What goes around.", List.of("Right click: a ring of water where you look, up to 18 blocks away, closes in 2 seconds", "It drags foes within 7 blocks to the middle, then does " + n(b, SeaFinds.CRUSH) + " damage", "Ready again after 18 seconds"), 360, SeaFinds::fullCircle);
        b.material("world_scale", Rarity.UNCOMMON, "There is a very small map on it. You are here.");
        b.material("rude_fin", Rarity.UNCOMMON, "It makes that gesture by itself.");
        b.material("his_own_tail", Rarity.RARE, "He says it tastes of regret.");
        LIFE_RING = b.item("garrys_ring", p -> new Worn(p, "Property of the S.S. Nobody Asked.", "You breathe under water and swim like a dolphin", "Blows in water do 15% less"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.CHESTPLATE).durability(780).repairable(BossSpec.mends("fin")).rarity(Rarity.RARE));
        b.weapon("ring_leader", 1.5, 1700, Rarity.RARE, BossSpec.mends("world_scale"), "Round and round and ow.", List.of("A patient strike also hits everybody within 4 blocks of you for " + n(b, SeaFinds.LASH) + " damage"), SeaFinds::whip);
        b.charge("bottled_tide", "Contents: one ocean. Shake to annoy.", List.of("Right click: a wave runs 14 blocks the way you look", n(b, SeaFinds.WAVE) + " damage to foes in the way, and it carries them along"), 60, SeaFinds::tide);
    }
    private static void kraig() {
        var b = BossSpec.of("kraig", "Kraig the Kraken", "Hands Everywhere").level(82).body(Kraig::new, 3.2f, 5.8f).color(0xffa040)
            .arrives(Place.land(h -> h.is(Biomes.STONY_SHORE) || h.is(Biomes.BEACH) || h.is(Biomes.WINDSWEPT_HILLS)).when(Place.NIGHT), "There are arms on the beach", "Too many arms, and somebody's ship, to the **{way}**.")
            .codex("He has sunk four hundred ships and hugged every one of them. The sea got too quiet, so he came up.",
                "**Cut his arms off first.** While three or more are up, **90%** of every blow on his head is lost. An arm falls along its line: **step aside**, then strike it while it lies there. **All six gone** and he is stunned until they grow back. At half his health they also **grab**: **dodge** or strike the arm to get free.",
                "**Beaches and stony shores, at night**.", "**The Seventh Arm**: one of his, on your side.", "beaches and stony shores at night");
        b.special("seventh_arm", "It waves back.", List.of("Right click: an arm breaks out of the ground where you look, up to 16 blocks away, for 8 seconds", "It slams the nearest foe within 7 blocks: " + n(b, SeaFinds.ARM) + " damage, about once every 2 seconds", "Ready again after 30 seconds"), 600, SeaFinds::seventhArm);
        b.material("clingy_sucker", Rarity.UNCOMMON, "It is not ready to let go.");
        b.material("deep_ink", Rarity.UNCOMMON, "Blacker than black. It is a bit smug about it.");
        b.material("mainmast", Rarity.RARE, "The crew got off in time. The parrot wrote a book.");
        b.weapon("home_wrecker", .75, 2000, Rarity.RARE, BossSpec.mends("sucker"), "It was an anchor once. It has moved on.", List.of("A patient strike drags everybody within 5 blocks of your foe to it, for " + n(b, SeaFinds.DRAG) + " damage"), SeaFinds::wrecker);
        b.charge("angry_bottle", "Dear sir or madam, AAAAARGH.", List.of("Right click: throw it up to 20 blocks", "Arms hold every foe within 4 blocks for 1.5 seconds: " + n(b, SeaFinds.HANDS) + " damage"), 80, SeaFinds::bottle);
        b.item("calamari_tower", p -> eaten(p, "He grows them back. He counted.", "Strength II for 20 seconds", "Resistance for 60 seconds"), () -> food(14, new MobEffectInstance(MobEffects.STRENGTH, 400, 1), new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0)));
    }
    private static void crocodial() {
        var b = BossSpec.of("crocodial", "Crocodial", "Never Late").level(86).body(Crocodial::new, 3.4f, 2.7f).color(0x68ecf0)
            .arrives(Place.land(h -> h.is(Biomes.SWAMP) || h.is(Biomes.MANGROVE_SWAMP) || h.is(Biomes.BEACH)).when(Place.DAY), "Something is ticking", "It has teeth, and it is on its way from the **{way}**.")
            .codex("He ate a grandfather clock, with the grandfather's permission. Since then he is never late, because he can always go back.",
                "Every blow pushes the **hand of his clock** on by an hour. Stop at **eleven**: who strikes then wakes the **alarm**. Strike at **twelve** and the clock **jams**. Miss it, and he **turns back time** and gets back what he lost, up to **10%**. His hide stops **40%**. At half his health every blow **falls twice**.",
                "**Swamps, mangroves and beaches, by day**.", "**Second Thoughts**: a watch that puts you back where you were.", "swamps by day");
        SECOND_THOUGHTS = b.item("second_thoughts", p -> new BossItem(p, null, "You would not do that again. Now you never did.", List.of("Right click: you are where you were 6 seconds ago", "You get back the health you had then, up to 40%", "Ready again after 45 seconds"), 900, false, SeaRelics::secondThoughts) { @Override boolean useful() { return false; } }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)); // not before it has been carried for a while: SeaTest tries it
        b.material("stopped_cog", Rarity.UNCOMMON, "It is right twice a day.");
        b.material("handbag_leather", Rarity.UNCOMMON, "He would like it back. He knows who you are.");
        b.material("chewed_cuckoo", Rarity.RARE, "It still comes out at noon. It has seen things.");
        PUNCTUAL_BOOTS = b.item("punctual_boots", p -> new Worn(p, "Two left feet, both on time.", "You are fast", "With over 90% health you are faster still"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.BOOTS).durability(700).repairable(BossSpec.mends("handbag")).rarity(Rarity.RARE));
        b.weapon("minute_hand", 1.6, 1900, Rarity.RARE, BossSpec.mends("cog"), "The hour hand got away.", List.of("A patient strike hits again a second later, for " + n(b, SeaRelics.ECHO) + " damage"), SeaRelics::minute);
        b.charge("egg_timer", "Soft, hard, or gone.", List.of("Right click: throw it up to 16 blocks. It rings after 2 seconds", n(b, SeaRelics.RINGS) + " damage within 4 blocks, and time stops there for 1.5 seconds"), 80, SeaRelics::eggTimer);
    }
    private static void mothership() {
        var b = BossSpec.of("mothership", "The Mothership", "Drawn to the Light").level(90).body(Mothership::new, 2.8f, 3.3f).color(0xb070ff)
            .arrives(Place.land(h -> h.is(Biomes.GROVE) || h.is(Biomes.SNOWY_TAIGA) || h.is(Biomes.FROZEN_PEAKS) || h.is(Biomes.ICE_SPIKES)).when(Place.NIGHT), "The lights went out", "Something soft and very large flew over, to the **{way}**.")
            .codex("There is no such thing as a small ice moth. There are only young ones.",
                "Her wings stop **50%** of every blow. **Smash a lantern** and it flares up: she throws herself into the flame, whatever she was doing. **Get away from it**, then strike while her wings are **burnt**. At half her health her powder **puts lanterns out**, so don't save them.",
                "**Groves, snowy forests and frozen peaks, at night**.", "**Plus Six**: six small moths of ice that hunt for you.", "snowy forests at night");
        MOTHLIGHT = b.prop("mothlight", .8f, 1.9f, 2, () -> net.minecraft.world.level.block.Blocks.LANTERN, true);
        b.special("plus_six", "You said you would bring someone.", List.of("Right click: six moths of ice fly out and hunt foes within 18 blocks", "Each bites twice: " + n(b, SeaRelics.NIP) + " damage, and the cold makes foes slow", "Ready again after 18 seconds"), 360, SeaRelics::plusSix);
        b.material("frost_silk", Rarity.UNCOMMON, "Cool to the touch. Cool in general.");
        b.material("moth_dust", Rarity.UNCOMMON, "Do not sneeze.");
        b.material("burnt_antenna", Rarity.RARE, "She would do it again.");
        SILK_CLOAK = b.item("silk_cloak", p -> new Worn(p, "Keep away from candles.", "You do not freeze", "Sneak in the air and you float down"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.CHESTPLATE).durability(860).repairable(BossSpec.mends("silk")).rarity(Rarity.RARE));
        b.weapon("silk_cutter", 2.4, 1900, Rarity.RARE, BossSpec.mends("silk"), "Cuts silk, wool, and conversations.", List.of("Quick", "A patient strike slows your foe for 2 seconds", "If they are slow already, it heals you by 1 heart"), SeaRelics::cutter);
        b.charge("mothball", "Keeps off moths, curses and guests.", List.of("Right click: everything bad that is on you ends: poison, slowness, fire, cold", "So it does for friends within 6 blocks"), 200, SeaRelics::mothball);
    }
    private static void unsinkable() {
        var b = BossSpec.of("unsinkable", "The Unsinkable III", "Third Time Lucky").level(94).body(Unsinkable::new, 3.8f, 4.4f).color(0x40e8a8)
            .arrives(Place.land(h -> h.is(Biomes.BEACH) || h.is(Biomes.SNOWY_BEACH) || h.is(Biomes.STONY_SHORE)).when(Place.DAY), "A ship ran aground, and kept going", "She is rowing over land to the **{way}**. Nobody is at the oars.")
            .codex("The first one sank. The second one sank on the way to look for the first one. This one decided to walk.",
                "Her planks stop **60%** of every blow, but she brings you the tools. Her **cannonballs** lie there for three seconds with a burning fuse: **strike one while you look at her** and it flies back. **Three holes** and she sinks into the ground. At half her health the fuses are **shorter** and there are twice as many.",
                "**Beaches and stony shores, by day**.", "**Full Broadside**: five guns fire where you look.", "beaches by day");
        b.special("broadside", "It is a ship's gun. Please mind the kick.", List.of("Right click: five cannonballs land side by side where you look, up to 18 blocks away", n(b, SeaRelics.GUNS) + " damage, and foes are thrown back", "Ready again after 14 seconds"), 280, SeaRelics::broadside);
        b.material("haunted_plank", Rarity.UNCOMMON, "It creaks when nobody steps on it.");
        b.material("cannon_brass", Rarity.UNCOMMON, "Warm. Always a little warm.");
        b.material("captains_log", Rarity.RARE, "Day 1: iceberg. Day 2: another iceberg. Day 3: we walk.");
        ADMIRALS_COAT = b.item("admirals_coat", p -> new Worn(p, "Went down with the ship. Came back up.", "In water or rain: Strength", "and Resistance"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.CHESTPLATE).durability(900).repairable(BossSpec.mends("cannon_brass")).rarity(Rarity.RARE));
        b.weapon("boarding_party", 1.7, 2000, Rarity.RARE, BossSpec.mends("cannon_brass"), "Bring your own hat.", List.of("A patient strike steals one good effect from your foe, for up to 30 seconds", "With nothing to steal it does " + n(b, SeaRelics.LOOT) + " more damage"), SeaRelics::cutlass);
        b.charge("loose_cannonball", "It has been told to stay. It has not listened.", List.of("Right click: it rolls the way you look and bursts at the first foe or wall", n(b, SeaRelics.ROLLS) + " damage within 3 blocks"), 50, SeaRelics::cannonball);
    }
    private static void proteus() {
        var b = BossSpec.of("proteus", "Proteus", "All of the Above").level(98).body(Proteus::new, 2.9f, 5.4f).color(0x90fff8)
            .arrives(Place.land(h -> h.is(Biomes.BEACH) || h.is(Biomes.STONY_SHORE) || h.is(Biomes.SNOWY_BEACH)).when(Place.RAIN), "The sea stood up", "It has a beard, and it is coming from the **{way}**.")
            .codex("The old man of the sea. Ask him what he is, and he will show you: everything. Nobody has held on to him long enough to hear the rest.",
                "He turns into a **crab**, a **shark** and an **eel**. As himself he loses only **30%** of a blow, as a beast **60%**. But when he **changes back** he glows for a second: **strike him then**, through **three changes in a row**, and he forgets how to do it. Miss one and you start again. At half his health he changes **twice without a break**.",
                "**Beaches and stony shores, when it rains**.", "**Shape Up**: be a crab, a shark and an eel yourself.", "beaches in the rain");
        b.special("shape_up", "You can be anything. Briefly.", List.of("Right click: you are the next beast for a moment", "Crab: " + n(b, SeaRelics.CLAWS) + " damage all round you. Shark: dash through foes, " + n(b, SeaRelics.TEETH) + " damage", "Eel: lightning on three foes, " + n(b, SeaRelics.SPARKS) + " damage each", "Ready again after 8 seconds"), 160, SeaRelics::shapeUp);
        b.material("living_water", Rarity.UNCOMMON, "It waves at you.");
        b.material("old_pearl", Rarity.UNCOMMON, "Older than the oyster.");
        b.material("old_mans_beard", Rarity.RARE, "There are three fish in it. They pay rent.");
        CROWN_OF_TIDES = b.item("crown_of_tides", p -> new Worn(p, "Heavy is the head. Also wet.", "You breathe under water", "In water or rain you see, dig and strike as if the sea helped"), () -> new Item.Properties().humanoidArmor(ArmorMaterials.NETHERITE, ArmorType.HELMET).durability(900).repairable(BossSpec.mends("pearl")).rarity(Rarity.RARE));
        b.weapon("four_thirds", 1.1, 2200, Rarity.RARE, BossSpec.mends("pearl"), "More than enough fork for anyone.", List.of("A patient strike sends a wave 9 blocks on,", n(b, SeaRelics.TIDE) + " damage to everybody else in its way"), SeaRelics::fork);
        b.charge("jar_of_change", "Keep the jar.", List.of("Right click: drink, and for 30 seconds you are strong, fast or tough,", "or you heal quickly for 10. You find out which"), 100, SeaRelics::jar);
    }
    /** Armour with a joke and a use. */
    private static final class Worn extends Item {
        private final String joke; private final List<String> lines;
        Worn(Properties p, String joke, String... lines) { super(p); this.joke = joke; this.lines = List.of(lines); }
        @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag flag) { BossItem.tell(out, joke, lines); }
    }

    @SubscribeEvent static void attributes(EntityAttributeCreationEvent e) { for (var type : List.of(JELLY_PAD.get(), PENGUARD.get(), SNOWBALL.get(), KRAKARM.get(), SERPENT.get(), BORIS.get(), BOMBSHELL.get())) e.put(type, LivingEntity.createLivingAttributes().add(Attributes.FOLLOW_RANGE, 1).add(Attributes.MAX_HEALTH, 20).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.1).build()); }

    @EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
    static final class Looks {
        private Looks() {}
        @SubscribeEvent static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(JELLY_PAD.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .8f)); e.registerEntityRenderer(PENGUARD.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .4f)); e.registerEntityRenderer(SNOWBALL.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .7f)); e.registerEntityRenderer(BOMBSHELL.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .5f)); e.registerEntityRenderer(KRAKARM.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .7f)); e.registerEntityRenderer(BORIS.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, .8f)); e.registerEntityRenderer(SERPENT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new); }
    }
}
