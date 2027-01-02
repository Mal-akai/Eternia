package eternia.boss;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The bosses of caves, volcanoes, the Nether and the End. Each one is made here as a {@link BossSpec}; its fight is a class of its own, and what its items do is in {@link DeepGear}. */
final class DeepBosses {
    private DeepBosses() {}
    static DeferredItem<? extends Item> SEAM_RIPPER, BOTTLED_TEMPER, YESTERDAYS_COLLAR;
    static BossSpec.PropType POLE, WAX_PUDDLE, WAY_IN, WAY_OUT;
    static BossSpec.PropType HOLLOW, NIGHT_BELL, STALE_BOTTLE, PAWN;
    static DeferredHolder<EntityType<?>, EntityType<DejaVu.Echo>> ECHO;
    static DeferredHolder<EntityType<?>, EntityType<DeepGear.Glimpse>> GLIMPSE;

    /** An item made from a boss that is used again and again. */
    private static DeferredItem<BossItem> gadget(BossSpec b, String id, String joke, List<String> lines, int wait, BossItem.Use use) { return b.item(id, p -> new BossItem(p, null, joke, lines, wait, false, use), () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE)); }
    private static Item.Properties food(int nutrition, float saturation, MobEffectInstance... effects) {
        var eat = Consumables.defaultFood(); if (effects.length > 0) eat.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(effects)));
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible().build(), eat.build());
    }

    /** On the floor of a cave, of which most of the rock around a player has none: many quick looks, each given up at the first block that is not air. */
    private static Place under(java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> where, Place.Test also) {
        return (boss, w, p, r) -> {
            for (int i = 0; i < 600; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = 14 + r.nextDouble() * 34; var at = net.minecraft.core.BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY() + r.nextInt(25) - 12, p.getZ() + Math.sin(a) * d);
                if (!eternia.world.Loaded.at(w, at) || !w.getBlockState(at).isAir()) continue;
                double y = Place.search(w, net.minecraft.world.phys.Vec3.atBottomCenterOf(at), 1, 8); if (Double.isNaN(y)) continue;
                at = at.atY(net.minecraft.util.Mth.floor(y + .01)); if (where.test(eternia.world.Loaded.biome(w, at)) && Place.fits(boss, w, at) && eternia.world.Seasons.natural(w, at) && also.ok(w, p, at)) return at;
            }
            return null;
        };
    }

    /** Called before the registries close. */
    static void all() {
        motherlode(); peekaboo(); hothead(); loanShark(); dejaVu(); secondOpinion(); soulMate(); florence(); escargone(); hangover(); smelvin(); hotPotato(); deadline(); checkmate(); webDeveloper(); headCount(); simon(); lostTrain(); piggyBank(); whiteDwarf(); minor(); knockKnock(); magnet(); waxPoetic(); loophole(); DeepGear.register(); DeeperGear.register(); DeepestGear.register(); DeepTopGear.register(); DeepLastGear.register(); DeepOddGear.register(); DeepArmour.all();
        ECHO = Bosses.ENTITIES.registerEntityType("deja_vu_echo", DejaVu.Echo::new, MobCategory.MISC, b -> b.sized(1.8f, 2.9f).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1));
        GLIMPSE = Bosses.ENTITIES.registerEntityType("ore_glimpse", DeepGear.Glimpse::new, MobCategory.MISC, b -> b.noLootTable().sized(0, 0).noSave().noSummon().clientTrackingRange(4).updateInterval(20));
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) DeepClient.install(ModLoadingContext.get().getActiveContainer().getEventBus());
    }

    private static void motherlode() {
        var b = BossSpec.of("motherlode", "Motherlode", "The Walking Vein").level(7).body(Motherlode::new, 2.7f, 2.7f).color(0xffb040)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD) && !x.is(Biomes.DEEP_DARK), (w, p, at) -> at.getY() < 45 && !w.canSeeSky(at)), "Something is digging", "**Something big is digging** to the **{way}**. Bring a **pickaxe**.")
            .codex("A mole as big as a cart, wearing **three seams of ore** it dug through: coal in front, redstone in the middle, diamond at the back. Each seam soaks up part of every hit and gives it an attack.",
                "**Mine it.** A **pickaxe** chips a seam off in 4 hits, and that stuns it. **Where you stand decides which seam:** front, side or back. Coal gone, no more fire. Redstone gone, no more charge. Diamond gone, no more crystals. When it digs in, **watch the crumbs and step away when they stop.**",
                "In caves, below height 45.", "**The Nose That Knows** shows the nearest ores through solid rock.", "Caves");
        b.special("nose_that_knows", "It is still sniffing.", List.of("Use: the nearest ores within 20 blocks", "shine through the rock for 10 seconds.", "Every 60 seconds."), 1200, DeepGear::sniff);
        b.material("golden_molar", Rarity.RARE, "What else would you call the tooth of a mole?");
        b.material("living_ore", Rarity.UNCOMMON, "It rolls back together when nobody looks."); b.material("mole_velvet", Rarity.UNCOMMON, "Softer than anything that lives under a rock should be.");
        b.trick("On a pickaxe: takes up to 8 more ores of the same vein.");
        SEAM_RIPPER = b.item("seam_ripper", p -> new Item(p) {
            @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag f) { BossItem.tell(out, "Two claws on a stick.", List.of("Breaking an ore takes up to 8 more", "of the same vein with it. Sneak to mine one.")); }
        }, () -> new Item.Properties().pickaxe(new ToolMaterial(net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1400, 9, 3, 16, BossSpec.mends("living_ore")), 1, -2.8f).rarity(Rarity.RARE));
        b.item("way_up", p -> new BossItem(p, null, "One glove. Five fingers. All of them shovels.", List.of("Use underground: hold still for 3 seconds", "and dig straight up to the surface.", "Every 3 minutes."), 3600, false, DeepGear::surface) {
            @Override boolean useful() { return false; }        // not in the open: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }
    private static void peekaboo() {
        var b = BossSpec.of("peekaboo", "Peekaboo", "The Statue That Was Over There").level(19).body(Peekaboo::new, 1.9f, 3.9f).color(0x58e4d8)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD), (w, p, at) -> at.getY() < 8), "Was that statue there before?", "**A statue** stands to the **{way}**. It was not there a moment ago. **Don't blink.**")
            .codex("A statue with its hands over its eyes. **It only moves while nobody looks.** Looked at, it is stone, and hits hardly mark it.",
                "**Turn your back, listen for the scrape, then turn round at once.** Caught with its face uncovered, it is helpless for 4 seconds and takes **twice the damage**. If you stare for too long it puts out the light and comes from behind. At half its health it hides between two hollow copies.",
                "In the deepest caves, below height 8.", "**Peekaboo Hands:** cover your eyes, and nothing can see you.", "Deep caves");
        HOLLOW = b.prop("hollow_statue", 1.9f, 3.9f, 2, () -> Blocks.DEEPSLATE_TILES, true);
        b.special("peekaboo_hands", "If you can't see them, they can't see you.", List.of("Use: you are blind and invisible for 4 seconds,", "and monsters forget you. Hitting ends it.", "Every 40 seconds. Bosses are not fooled."), 800, DeepGear::hide);
        b.material("stolen_glance", Rarity.RARE, "It was looking at you. Now it has to.");
        b.material("watchful_stone", Rarity.UNCOMMON, "It blinks when you don't."); b.material("borrowed_grin", Rarity.UNCOMMON, "Somebody will want that back.");
        b.weapon("turn_around", 1.6, 1200, Rarity.RARE, BossSpec.mends("watchful_stone"), "Made you look.", List.of("Full hits do 50% more damage", "to anyone who is not facing you."), DeepGear::backstab);
        gadget(b, "boo_horn", "Works on everybody. Once.", List.of("Use: BOO! Enemies within 8 blocks are thrown back,", "slowed, and monsters lose track of you.", "Every 30 seconds."), 600, DeepGear::boo);
    }
    /** Whether there is open lava close by. */
    private static boolean molten(net.minecraft.server.level.ServerLevel w, net.minecraft.core.BlockPos at) {
        for (int x = -12; x <= 12; x += 3) for (int z = -12; z <= 12; z += 3) for (int y = -6; y <= 2; y += 2) { var q = at.offset(x, y, z); if (eternia.world.Loaded.at(w, q) && w.getBlockState(q).is(Blocks.LAVA)) return true; }
        return false;
    }
    private static void hothead() {
        var b = BossSpec.of("hothead", "Hothead", "The Boiling Toad").level(31).body(Hothead::new, 2.7f, 2.6f).fireproof().color(0xff8a1c)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD), (w, p, at) -> at.getY() > 50 ? eternia.world.Volcanoes.near(w, at, 260) : molten(w, at)), "Something croaked", "**Something hot and very cross** sits to the **{way}**.")
            .codex("A toad with a volcano on its back and no patience at all. **Every hit heats it up.** Cold, it shrugs off a good part of each hit. **Hot, it takes nearly twice as much.** At the boil it **blows up**.",
                "**Hit, count, stop.** Watch its temper bar: fight while it is yellow, **stop when it turns red**, wait a moment, go on. Hammering the button ends in an explosion that reaches 8 blocks. **Dodge** or **parry** it, and the toad is spent and stunned. Rain and water cool it faster.",
                "Near volcanoes, and beside lava in caves.", "**Bottled Temper** keeps the damage you take and throws it back at everyone around you.", "Volcanoes and lava caves");
        BOTTLED_TEMPER = b.item("bottled_temper", p -> new BossItem(p, null, "Shake well.", List.of("Carried: fills up with the damage you take.", "Use: throws it all at the enemies", "within 6 blocks. Every 20 seconds."), 400, false, DeepGear::uncork) {
            @Override boolean useful() { return false; }        // not before it has been filled: DeepTest tries it
            @Override public boolean isBarVisible(ItemStack s) { return DeepGear.temper(s) > 0; }
            @Override public int getBarWidth(ItemStack s) { return Math.round(13 * DeepGear.temper(s) / DeepGear.BOTTLE); }
            @Override public int getBarColor(ItemStack s) { return 0xff8a1c; }
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        b.material("anger_issue", Rarity.RARE, "One of many.");
        b.material("cooled_temper", Rarity.UNCOMMON, "It said it was fine. It was not fine."); b.material("toad_bellows", Rarity.UNCOMMON, "Squeeze it and it swears.");
        b.weapon("boiling_point", 1.1, 1300, Rarity.RARE, BossSpec.mends("cooled_temper"), "It was calm when you picked it up.", List.of("Every 5th full hit in a row bursts into flames:", "another full hit to everything around the target."), DeepGear::boil);
        b.item("hothead_chili", p -> new BossItem(p, null, "The bowl is the mild part.", List.of("Fire Resistance for 6 minutes,", "Strength for 1 minute."), 0, false, null), () -> food(9, .8f, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 7200), new MobEffectInstance(MobEffects.STRENGTH, 1200)).rarity(Rarity.RARE));
    }
    private static void loanShark() {
        var b = BossSpec.of("loan_shark", "Loan Shark", "He Knows Where You Live").level(43).body(LoanShark::new, 2.6f, 2.4f).in(Level.NETHER).fireproof().color(0xffd040)
            .arrives(under(x -> x.is(BiomeTags.IS_NETHER), (w, p, at) -> true), "You have a payment due", "**A fin in the ground** is coming from the **{way}**. It wears a hat.")
            .codex("A shark in a hat that **swims through solid ground**. The health it bites off is only **a loan**.",
                "**Hit it within 10 seconds and you get the health back.** Too late, and it keeps it with interest. Nothing reaches it while only the fin shows. **Guard its bite** and it lies on dry land, helpless. Parry it for even longer. When it leaps, dodge: that one goes through a guard.",
                "Anywhere in the Nether.", "**Shady Contract:** 6 hearts right now. Pay them back later, or by hitting things.", "The Nether");
        b.special("shady_contract", "Nobody has ever read page two.", List.of("Use: heals 6 hearts at once. You then owe 7:", "half a heart goes every 2 seconds, and your", "hits pay it off. Every 90 seconds."), 1800, DeepGear::sign);
        b.material("bottomless_hat", Rarity.RARE, "You can see coins at the bottom. There is no bottom.");
        b.material("gold_tooth", Rarity.UNCOMMON, "It bit the last dentist."); b.material("repossessed_hide", Rarity.UNCOMMON, "It used to belong to somebody who was late.");
        b.weapon("interest_rate", 1.5, 1300, Rarity.RARE, BossSpec.mends("gold_tooth"), "Small print on every tooth.", List.of("Each full hit on an enemy", "heals you by half a heart."), DeepGear::interest);
        gadget(b, "debt_collector", "It always finds you.", List.of("Use: hooks whoever you look at within 16 blocks", "and pulls them to you. Something too heavy", "pulls you instead. Every 10 seconds."), 200, DeepGear::collect);
    }
    private static void dejaVu() {
        var b = BossSpec.of("deja_vu", "Déjà Vu", "The Cat That Walked Past Twice").level(67).body(DejaVu::new, 1.9f, 2.9f).in(Level.END).color(0xb060ff)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> at.getX() * (double) at.getX() + at.getZ() * (double) at.getZ() > 600 * 600), "Didn't that cat just walk past?", "**A black cat** walked past to the **{way}**. Then it walked past again.")
            .codex("A cat as tall as a horse. **Everything it does happens twice:** 3 seconds after each attack, an **echo** makes the same one in the same place.",
                "**Remember where it struck, and don't stand there 3 seconds later.** Your own hits land twice as well, so keep hitting. Dodge, guard or parry **an attack and then its echo**, and it trips over the difference and is stunned.",
                "On the outer islands of the End.", "**Yesterday's Collar** takes you back to where you were 5 seconds ago, as healthy as you were.", "The End");
        YESTERDAYS_COLLAR = b.item("yesterdays_collar", p -> new BossItem(p, null, "You have worn this before.", List.of("Use: go back to where you were 5 seconds ago,", "with the health you had then.", "Every 90 seconds. Keep it with you."), 1800, false, DeepGear::back) {
            @Override boolean useful() { return false; }        // not before it has been carried for a while: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        b.material("tenth_life", Rarity.RARE, "Cats have nine. This one went back for more.");
        b.material("echo_fur", Rarity.UNCOMMON, "You pet it and feel it again a moment later."); b.material("twice_pearl", Rarity.UNCOMMON, "There is one of it. There is one of it.");
        b.weapon("double_take", 1.9, 1200, Rarity.RARE, BossSpec.mends("twice_pearl"), "Hits first. Hits first.", List.of("Full hits land again one second later,", "40% as hard."), DeepGear::twice);
        b.item("leftovers", p -> new BossItem(p, null, "Didn't you just eat this?", List.of("Half of the time it is still there", "after you have eaten it."), 0, false, null) {
            @Override public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) { ItemStack was = s.copy(), left = super.finishUsingItem(s, level, e); return !level.isClientSide() && e instanceof ServerPlayer p && !p.isCreative() && level.getRandom().nextBoolean() ? was : left; }
        }, () -> food(7, .8f).stacksTo(16).rarity(Rarity.RARE));
    }

    // ---- the second wave --------------------------------------------------------------------------------------
    private static boolean island(net.minecraft.core.BlockPos at) { return at.getX() * (double) at.getX() + at.getZ() * (double) at.getZ() > 600 * 600; }
    private static void secondOpinion() {
        var b = BossSpec.of("second_opinion", "Second Opinion", "The Ettin That Disagrees").level(39).body(SecondOpinion::new, 2.6f, 4.3f).in(Level.NETHER).fireproof().color(0xffb030)
            .arrives(under(x -> x.is(Biomes.CRIMSON_FOREST) || x.is(Biomes.WARPED_FOREST), (w, p, at) -> w.getBlockState(at.below()).is(net.minecraft.tags.BlockTags.NYLIUM)), "Somebody is arguing", "**Two voices** are shouting at each other to the **{way}**. They share **one body**.")
            .codex("An ettin sewn together from a red half and a blue half. **The two heads agree about nothing.** Red swings a club, Blue throws fire.",
                "**Hurt both halves evenly.** Hit one side too often and that head puts on a **bucket**: it takes **75% less damage**. Aim at the **other side** until they are even, and the heads **bang together**: stunned. A head in a bucket doesn't use its arm. Now and then they stop to argue. Use it.",
                "In the crimson and warped forests of the Nether.", "**Spare Head:** it watches your back. Hits from behind do 60% less for 10 seconds.", "Nether forests");
        b.special("spare_head", "It has opinions about your back.", List.of("Use: for 10 seconds, hits from behind", "do 60% less damage to you.", "Every 40 seconds."), 800, DeeperGear::watch);
        b.material("final_say", Rarity.RARE, "Both of them wanted it. Now it is yours.");
        b.material("stubborn_hide", Rarity.UNCOMMON, "It won't be told."); b.material("split_horn", Rarity.UNCOMMON, "One half says it is the better half.");
        b.weapon("yea_or_nay", 1.15, 1300, Rarity.RARE, BossSpec.mends("split_horn"), "Ask it twice.", List.of("Half of your full hits", "do 75% more damage."), DeeperGear::toss);
        b.item("humble_pie", p -> new BossItem(p, null, "Neither of them would eat it.", List.of("Resistance for 1 minute."), 0, false, null), () -> food(10, .8f, new MobEffectInstance(MobEffects.RESISTANCE, 1200)).rarity(Rarity.RARE));
    }
    private static void soulMate() {
        var b = BossSpec.of("soul_mate", "Soul Mate", "The Bride Who Said Yes For You").level(51).body(SoulMate::new, 1.9f, 3.9f).in(Level.NETHER).fireproof().color(0x40e8e8)
            .arrives(under(x -> x.is(Biomes.SOUL_SAND_VALLEY), (w, p, at) -> true), "You are invited to a wedding", "**A bride** is waiting to the **{way}**. The groom is **you**.")
            .codex("She rose from the soul sand in her wedding dress, and she has picked you. **Her chain binds you to her.** While it holds, **30% of every hit you land on her hurts you too**.",
                "**Dodge the chain, or guard it.** If it catches you, **stop hitting and run**: 11 blocks away it snaps, and that breaks her heart. She is stunned. When she opens her arms, get away: no guard stops that hug.",
                "In the soul sand valleys of the Nether.", "**Till Death:** bind yourself to an enemy. For 8 seconds it takes half of what you take.", "Soul sand valleys");
        b.special("till_death", "For better or worse. Mostly worse.", List.of("Use on an enemy within 16 blocks:", "for 8 seconds it takes half of the", "damage you take. Every 30 seconds."), 600, DeeperGear::vow);
        b.material("cold_bouquet", Rarity.RARE, "You caught it. Congratulations.");
        b.material("soul_lace", Rarity.UNCOMMON, "Something old."); b.material("tarnished_vow", Rarity.UNCOMMON, "Something borrowed. Nobody wants it back.");
        b.weapon("heartbreaker", 1.6, 1200, Rarity.RARE, BossSpec.mends("tarnished_vow"), "It's not you, it's the sword.", List.of("A full hit does 80% more to anyone", "you have not hit for 10 seconds."), DeeperGear::first);
        gadget(b, "runaway_veil", "Cold feet are fast feet.", List.of("Use: no more Slowness, and Speed III", "for 5 seconds. Every 30 seconds."), 600, DeeperGear::flee);
    }
    private static void florence() {
        var b = BossSpec.of("florence", "Florence Nightshade", "The Nurse Who Makes It Worse").level(15).body(Florence::new, 2.1f, 3.9f).color(0xff70d0)
            .arrives(under(x -> x.is(Biomes.LUSH_CAVES), (w, p, at) -> true), "The nurse will see you now", "**A very large flower in a nurse's cap** is doing her rounds to the **{way}**. You are **on her list**.")
            .codex("A nightshade that believes it is a nurse. Her petals soak up **45% of every hit**. Every now and then she calls her **flowers**, and they **ring one after the other**.",
                "**Watch the flowers and remember the order.** Then hit them **in that order**: she gets a taste of her own medicine and is stunned for over 5 seconds, and hits do **twice the damage**. The wrong flower poisons you and heals her. Listen: each flower rings higher than the one before.",
                "In lush caves.", "**Second Aid Kit** heals you and everyone around you, as often as you like.", "Lush caves");
        NIGHT_BELL = b.prop("night_bell", .9f, 1.5f, 1, () -> Blocks.FLOWERING_AZALEA_LEAVES, true);
        b.special("second_aid_kit", "The first one was hers.", List.of("Use: heals 3 hearts, and 1 more over 5 seconds,", "for you, your pets and every player within", "8 blocks who is not fighting you. Every 60 seconds."), 1200, DeeperGear::mend);
        b.material("clean_bill", Rarity.RARE, "You are perfectly healthy. She had to write it down.");
        b.material("nightshade_petal", Rarity.UNCOMMON, "Take two and don't call in the morning."); b.material("bandage_vine", Rarity.UNCOMMON, "It wraps itself. Sometimes too well.");
        b.weapon("bedside_manner", 1.8, 1200, Rarity.RARE, BossSpec.mends("nightshade_petal"), "This will only sting a little.", List.of("Full hits poison for 3 seconds, and do", "50% more damage to the poisoned."), DeeperGear::nurse);
        b.item("placebo", p -> new BossItem(p, null, "Ninety percent sugar. Ten percent lies.", List.of("Use: cures every bad effect you have."), 100, true, DeeperGear::believe) {
            @Override boolean useful() { return false; }        // not for the healthy: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    }
    private static void escargone() {
        var b = BossSpec.of("escargone", "Snailed It", "The Snail That Ate the Armory").level(63).body(Escargone::new, 2.7f, 2.9f).in(Level.END).color(0x90f050)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> island(at)), "Something left a trail", "**A trail of slime** leads to the **{way}**. There are **swords** stuck in whatever made it.")
            .codex("A snail as big as a hut, with the weapons of everyone before you in its shell. **It licks the weapon in your hand**, and a slimy weapon does **90% less damage** to it.",
                "**Bring two weapons.** When yours is slimy, hit the snail **3 times with something else**, even your **bare fists**, and it is clean again. **Dodge the tongue** and it sticks to the floor: stunned. Leave it alone while it rolls: the shell takes most of every hit.",
                "On the outer islands of the End.", "**Snail Mail** sends what you hold in your other hand to your **Ender Chest**.", "The End");
        b.item("snail_mail", p -> new BossItem(p, null, "Slow, but it gets there. Actually it is instant.", List.of("Use: sends the items in your other hand", "to your Ender Chest. Every 5 seconds."), 100, false, DeeperGear::post) {
            @Override boolean useful() { return false; }        // not with an empty hand: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
        b.material("house_key", Rarity.RARE, "It carried the house. This was under the mat.");
        b.material("void_slime", Rarity.UNCOMMON, "It sticks to nothing. Literally."); b.material("half_eaten_blade", Rarity.UNCOMMON, "Somebody was very proud of this once.");
        b.weapon("sticky_fingers", 1.6, 1300, Rarity.RARE, BossSpec.mends("half_eaten_blade"), "You can't put it down.", List.of("Full hits slow the target", "for 2 seconds."), DeeperGear::stick);
        gadget(b, "lost_and_found", "Mostly lost. Now found.", List.of("Use: every item and all experience lying", "within 24 blocks comes to you.", "Every 15 seconds."), 300, DeeperGear::find);
    }

    // ---- the third wave: for players far beyond diamond -------------------------------------------------------
    private static void hangover() {
        var b = BossSpec.of("hangover", "Hangover", "Please Don't Shout").level(27).body(Hangover::new, 2.4f, 4.4f).color(0xff90a8)
            .arrives(under(x -> x.is(Biomes.DRIPSTONE_CAVES), (w, p, at) -> true), "Somebody is groaning", "**A bat the size of a barn door** is nursing its head to the **{way}**. **Be very quiet**, or don't.")
            .codex("A giant cave bat with an ice bag and a very bad morning. When it has had enough, it **hangs itself up under the ceiling**, out of reach, and sleeps itself well while stalactites come down on you.",
                "**Throw something at it.** An arrow, a snowball, an egg, a spell: anything that flies knocks it off the ceiling, stunned. Nothing to throw? It drops its **bottles** on the floor. Look **at the bat** and **hit a bottle**: it flies where you look.",
                "In dripstone caves.", "**Hair of the Bat** throws you high into the air and lets you down gently.", "Dripstone caves");
        STALE_BOTTLE = b.prop("stale_bottle", .6f, 1.2f, 1, () -> Blocks.GLASS, true);
        b.special("hair_of_the_bat", "The only known cure.", List.of("Use: jump about 9 blocks up", "and come down slowly.", "Every 15 seconds."), 300, DeepestGear::soar);
        b.material("ice_bag", Rarity.RARE, "Still cold. Still not helping.");
        b.material("night_fluff", Rarity.UNCOMMON, "It wants five more minutes."); b.material("sore_tooth", Rarity.UNCOMMON, "It hurt more coming out.");
        b.weapon("last_call", 1.6, 1400, Rarity.RARE, BossSpec.mends("sore_tooth"), "Drink up.", List.of("Full hits do 50% more", "while you are in the air."), DeepestGear::drop);
        gadget(b, "one_for_the_road", "Nobody knows what is in it. Nobody asks.", List.of("Use on an enemy within 16 blocks: everyone", "within 3 blocks of it hits 20% weaker", "and sees double for 6 seconds. Every 20 seconds."), 400, DeepestGear::round);
    }
    private static void smelvin() {
        var b = BossSpec.of("smelvin", "Smelvin", "He Who Smelt It").level(71).body(Smelvin::new, 3f, 4.7f).fireproof().color(0xff8a28)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD), (w, p, at) -> at.getY() < 40 && molten(w, at)), "Hammer blows in the dark", "**Somebody is forging** to the **{way}**. Judging by the noise, it is **a weapon for you**.")
            .codex("A smith with a furnace for a belly and an anvil for an arm. In the middle of a fight he **makes himself a new weapon**: a great sword, a spiked star or a bundle of spears. With it he hits much harder.",
                "**Spoil his work.** While the metal on his arm glows, **hit him 4 times** before the sixth blow of his hammer (once more for each friend): the work bursts and he is stunned. His hammer sends out rings of fire, so **jump between your hits**.",
                "Beside lava, deep in caves.", "**Strike While Hot** makes your weapon glow: 30% more damage and fire for 12 seconds.", "Beside lava in deep caves");
        b.special("strike_while_hot", "Careful, this end is the hot one. So is the other.", List.of("Use: for 12 seconds your hits do 30% more", "damage and set enemies on fire.", "Every 45 seconds."), 900, DeepestGear::heat);
        b.material("seal_of_approval", Rarity.RARE, "He only ever gave it to himself.");
        b.material("undying_ember", Rarity.UNCOMMON, "It has been glowing since before you were born."); b.material("star_slag", Rarity.UNCOMMON, "What is left when a masterpiece goes wrong.");
        b.weapon("anvil_dropper", 1.05, 1600, Rarity.RARE, BossSpec.mends("star_slag"), "Look up.", List.of("Every fourth full hit drops an anvil:", "80% of a hit to all foes within 3 blocks."), DeepestGear::drops);
        b.item("pocket_forge", p -> new BossItem(p, null, "Do not put it in your pocket.", List.of("Use: mends what you hold in your other hand", "by a quarter. Every 60 seconds."), 1200, false, DeepestGear::mend) {
            @Override boolean useful() { return false; }        // not with whole things: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }
    private static void hotPotato() {
        var b = BossSpec.of("hot_potato", "Hot Potato", "You Have It Now").level(79).body(HotPotato::new, 2.9f, 4.2f).in(Level.NETHER).fireproof().color(0xffa030)
            .arrives(under(x -> x.is(Biomes.BASALT_DELTAS), (w, p, at) -> true), "Something smells delicious", "**A very large, very angry potato** sits to the **{way}**. **It is ticking.**")
            .codex("He fell into the fire a long time ago and never forgave anybody. He plays one game: **whoever holds the hot potato when it goes off gets everything**.",
                "**When you have it, hit him**: then he has it. When he has it, **don't let him touch you**, or it is yours again. Dodge, and run from his rolls. If it goes off **in his hands**, he loses a good bite of his health and is stunned.",
                "In the basalt deltas of the Nether.", "**Pass It On** puts a ticking potato on an enemy. If they fall early, it hops to the next one.", "Basalt deltas");
        b.special("pass_it_on", "Tag.", List.of("Use on an enemy within 16 blocks: after 4 seconds", "it bursts for 150% of a hit within 3 blocks.", "Every 20 seconds."), 400, DeepestGear::pass);
        b.material("last_fuse", Rarity.RARE, "It went out. You are almost sure.");
        b.material("fireproof_peel", Rarity.UNCOMMON, "The healthiest part, they say."); b.material("magma_starch", Rarity.UNCOMMON, "Makes a very stiff collar.");
        b.weapon("masher", 1.1, 1500, Rarity.RARE, BossSpec.mends("fireproof_peel"), "With butter, please.", List.of("Full hits set foes on fire, and do", "35% more to whoever already burns."), DeepestGear::mash);
        b.item("twice_baked", p -> new BossItem(p, null, "Once by him, once by you.", List.of("Fire Resistance for 5 minutes", "and Strength for 1 minute."), 0, false, null), () -> food(12, .9f, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000), new MobEffectInstance(MobEffects.STRENGTH, 1200)).rarity(Rarity.RARE));
    }
    private static void deadline() {
        var b = BossSpec.of("deadline", "Deadline", "He Is Never Late").level(87).body(Deadline::new, 2f, 4.8f).in(Level.NETHER).fireproof().color(0xffd060)
            .arrives(under(x -> x.is(Biomes.NETHER_WASTES), (w, p, at) -> true), "You are expected", "**Somebody with a scythe and a very large clock** waits to the **{way}**. **You are late.**")
            .codex("The executioner of the Nether. Sand runs through the glass in his chest. **When it is out, he strikes down everything within 9 blocks**, and no guard stops that.",
                "**Every hit costs you a second of sand**, so you choose when he strikes. Save your health, drop the sand when you are ready, and **be 10 blocks away** when the bell rings. His scythe gets stuck: he is stunned for 5 seconds and hits do **80% more**. Whoever is still there feeds him. When the hands of his clock go round on the floor, **jump over them**.",
                "In the Nether wastes.", "**Five More Minutes:** for 6 seconds nothing hurts you. Then you get half of it.", "Nether wastes");
        b.special("five_more_minutes", "You can't stop time. You can ask nicely.", List.of("Use: for 6 seconds you take no damage.", "Then you take half of all of it at once.", "Every 90 seconds."), 1800, DeepestGear::postpone);
        b.material("stopped_watch", Rarity.RARE, "Right twice a day. He was right every time.");
        b.material("grave_silk", Rarity.UNCOMMON, "It rustles when nobody moves."); b.material("hour_sand", Rarity.UNCOMMON, "Sixty minutes, if you are careful.");
        b.weapon("overtime", 1.3, 1600, Rarity.RARE, BossSpec.mends("hour_sand"), "Unpaid, of course.", List.of("The less health a foe has left, the more", "full hits do: up to 60% more."), DeepestGear::reap);
        gadget(b, "snooze_button", "Hit it. Hit it again.", List.of("Use: foes within 8 blocks freeze for", "3.5 seconds (players are slowed for 1.5).", "Not for bosses. Every 40 seconds."), 800, DeepestGear::snooze);
    }
    private static void checkmate() {
        var b = BossSpec.of("checkmate", "Checkmate", "The Queen Who Plays Both Sides").level(99).body(Checkmate::new, 2.1f, 5.1f).in(Level.END).color(0xb878ff)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> island(at)), "It is your move", "**A queen, half white and half black,** has set up her board to the **{way}**. She has **never lost**.")
            .codex("The whole End is her board, in squares of 3 blocks. She holds up a **piece**, and a moment later **every square it could take from hers is struck**.",
                "**Know your chess.** **Rook:** straight lines. **Bishop:** diagonals. **Knight:** two squares and one to the side. Stand where the piece **can't** go. If nobody is hit, she is **in check**: stunned for 5 seconds. Below half health she shows the squares later, plays **two moves in a row**, and the **Queen** goes straight and diagonal. Smash her pawns before they reach you, and when she trades places with you, **move**: a tower is coming down.",
                "On the outer islands of the End.", "**Castling** lets you trade places with whoever you look at.", "The End");
        PAWN = b.prop("pawn", .8f, 1.5f, 1, () -> Blocks.QUARTZ_BLOCK, true);
        b.special("castling", "The king is safe. Are you the king?", List.of("Use: trade places with whoever you look at,", "up to 24 blocks away. You end up behind a boss.", "Every 15 seconds."), 300, DeepestGear::castle);
        b.material("fallen_crown", Rarity.RARE, "She says it slipped.");
        b.material("chequered_ivory", Rarity.UNCOMMON, "White on one side. It depends who asks."); b.material("royal_void", Rarity.UNCOMMON, "A square with nothing on it. Not even the square.");
        b.weapon("queens_gambit", 1.6, 1800, Rarity.RARE, BossSpec.mends("chequered_ivory"), "Accepted.", List.of("Every third full hit also strikes in eight lines", "around you, 6 blocks far, for 60% of a hit."), DeepestGear::lines);
        b.item("promotion", p -> new BossItem(p, null, "You walked all the way across. You earned it.", List.of("Use: heals 40% of your health. Strength II", "and Speed II for 30 seconds."), 600, true, DeepestGear::promote), () -> new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
    }

    // ---- the fourth wave --------------------------------------------------------------------------------------
    static DeferredItem<? extends Item> SEVERANCE_PACKAGE;
    private static void webDeveloper() {
        var b = BossSpec.of("web_developer", "Web Developer", "She Feels You Typing").level(75).body(WebDeveloper::new, 3.2f, 3.1f).color(0xff90c0)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD) && !x.is(Biomes.DEEP_DARK), (w, p, at) -> at.getY() < 0), "A thread just moved", "**Something with eight legs and a cardigan** is knitting to the **{way}**. **Walk softly.**")
            .codex("A spider as big as a cart, so old that **she can't see any more**. She feels your steps in her threads, and every attack goes **where she felt you last**.",
                "**Sneak.** After a second without a step she has lost you: then a hit from you does **more than twice the damage**. Move away at once, for she stabs at the spot it came from. **Three such hits** and she is stunned for 6 seconds. While she feels you, a third of every hit is lost in the wool. When she pulls her **eight threads** tight, stand between them.",
                "In the deepest caves, below height 0.", "**World Wide Web** catches everyone around an enemy. They take 20% more damage from you.", "The deepest caves");
        b.special("world_wide_web", "You have been added to the group.", List.of("Use on an enemy within 20 blocks: everyone within", "4 blocks of it is stuck for 3 seconds and takes", "20% more damage from you for 6. Every 20 seconds."), 400, DeepTopGear::web);
        b.material("bug_report", Rarity.RARE, "It says: works as intended.");
        b.material("debugged_silk", Rarity.UNCOMMON, "All the flies have been taken out."); b.material("blind_eye", Rarity.UNCOMMON, "Somebody turned it.");
        b.weapon("stack_trace", 1.7, 1600, Rarity.RARE, BossSpec.mends("debugged_silk"), "The problem is always further up.", List.of("Each full hit in a row on the same enemy", "does 8% more, up to 40%."), DeepTopGear::stack);
        b.item("hyperlink", p -> new BossItem(p, null, "Click here.", List.of("Use: a thread pulls you to the block you look at,", "up to 24 blocks away. Sneak to let go.", "Every 6 seconds."), 120, false, DeepTopGear::link) {
            @Override boolean useful() { return false; }        // not at the open sky: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }
    private static void headCount() {
        var b = BossSpec.of("head_count", "Head Count", "It Was Three a Moment Ago").level(83).body(HeadCount::new, 3.6f, 4.9f).in(Level.NETHER).fireproof().color(0x50d070)
            .arrives(under(x -> x.is(BiomeTags.IS_NETHER), (w, p, at) -> molten(w, at)), "Somebody is arguing with itself", "**A hydra** lies by the lava to the **{way}**. It has **three heads**. For now.")
            .codex("A hydra that has lost count of itself. Every head that is awake bites and breathes fire, so **three heads are bad and five are worse**.",
                "Now and then it holds a **head count**: one to five heads come up. **Hit it once for every head, then stop.** You have 5 seconds, and shots count too. Right, and a head **falls asleep**. One blow too many or too few, and **one more wakes up**. With none awake it is stunned for 7 seconds and takes 80% more damage. Jump over the rings while you count, and **agree who hits** when you are not alone.",
                "Beside lava in the Nether.", "**Three Heads Are Better:** for 8 seconds two more heads bite after each of your hits.", "Beside lava in the Nether");
        b.special("three_heads", "You are not hearing voices. They are right there.", List.of("Use: for 8 seconds two heads bite along with", "every hit of yours, for 30% of it each.", "Every 45 seconds."), 900, DeepTopGear::heads);
        b.material("headless_portrait", Rarity.RARE, "A very good likeness, up to the neck.");
        b.material("regrowing_scale", Rarity.UNCOMMON, "Break it in half and you have two."); b.material("knotted_neck", Rarity.UNCOMMON, "They never could agree which way to go.");
        SEVERANCE_PACKAGE = b.weapon("severance_package", 1.05, 1700, Rarity.RARE, BossSpec.mends("regrowing_scale"), "All of them, please.", List.of("Full hits do 35% more to foes above", "three quarters of their health. A kill", "heals you by 10% of your health."), DeepTopGear::behead);
        b.item("hydra_jerky", p -> new BossItem(p, null, "Chew. It may chew back.", List.of("Regeneration II for 20 seconds", "and Absorption II for 2 minutes."), 0, false, null), () -> food(11, .9f, new MobEffectInstance(MobEffects.REGENERATION, 400, 1), new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1)).rarity(Rarity.RARE));
    }
    private static void simon() {
        var b = BossSpec.of("simon", "Simon Glares", "Do as He Says").level(91).body(Simon::new, 2.9f, 4.8f).in(Level.END).color(0xffd040)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> island(at)), "Simon says: come here", "**An enormous eye in a hat** is staring at you from the **{way}**. It looks **disappointed**.")
            .codex("An eye with five smaller eyes and a lot of opinions. He plays one game with everybody: **Simon says**.",
                "He calls out an order and one of his eyes lights up: **jump** (green), **sneak** (blue), **don't move** (red), **run** (yellow) or **hit me** (purple). You have 2 seconds. **Do it only if he said \"Simon says\"!** Wrong, and his glare hits you wherever you are. **Three right answers in a row**, from everybody, make him dizzy for 6 seconds, and he takes 80% more damage.",
                "On the outer islands of the End.", "**Because I Said So** throws an enemy into the air and slams them down.", "The End");
        b.special("because_i_said_so", "That is the whole reason.", List.of("Use on an enemy within 16 blocks: throws them up", "and slams them down for 120% of a hit. Bosses", "only get the slam. Every 12 seconds."), 240, DeepTopGear::said);
        b.material("simons_monocle", Rarity.RARE, "He could see perfectly well. It was for the look.");
        b.material("glaring_lens", Rarity.UNCOMMON, "It disapproves of you from every side."); b.material("bossy_nerve", Rarity.UNCOMMON, "The nerve of it.");
        b.weapon("what_did_i_say", 1.5, 1700, Rarity.RARE, BossSpec.mends("glaring_lens"), "He won't say it again.", List.of("Every 5 seconds, a full hit", "does 70% more."), DeepTopGear::order);
        gadget(b, "megaphone", "FOR WHEN YOU ARE RIGHT.", List.of("Use: enemies within 16 blocks glow through walls", "for 15 seconds and hit 20% weaker for 8.", "Every 30 seconds."), 600, DeepTopGear::shout);
    }

    // ---- the fifth wave ---------------------------------------------------------------------------------------
    static BossSpec.PropType RAIL_SIGNAL, LUCKY_COIN; static DeferredItem<? extends Item> SAVINGS_ACCOUNT;
    private static void lostTrain() {
        var b = BossSpec.of("lost_train", "Lost Train of Thought", "Now Where Was It Going?").level(47).body(LostTrain::new, 2.9f, 3.9f).fireproof().color(0x90f4ff)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD) && !x.is(Biomes.DEEP_DARK), (w, p, at) -> at.getY() < 30 && !w.canSeeSky(at)), "A whistle in the dark", "**A train** stands in the cave to the **{way}**. There are **no rails**.")
            .codex("The ghost of a mine train. It left a hundred years ago and **forgot where it was going** on the way. It is very sorry, and it is not going to stop for you.",
                "When it sounds its bell it takes **three runs** in a row, straight at you. Beside the track stands a **signal**. **Step off the track and hit the signal** before the train is past it: the train brakes and is stunned for 6 seconds. Its steam goes out **to the sides**, so stand in front of it or behind it, and **jump** when it whistles.",
                "In caves below height 30.", "**One-Track Mind:** charge 12 blocks straight ahead, through everybody.", "Caves below height 30");
        RAIL_SIGNAL = b.prop("rail_signal", .9f, 2.6f, 1, () -> Blocks.IRON_BLOCK, true);
        b.special("one_track_mind", "There is no second track.", List.of("Use: charge 12 blocks straight ahead for 120% of", "a hit to everybody in the way. Sneak to stop.", "Every 12 seconds."), 240, DeepLastGear::track);
        b.material("lost_ticket", Rarity.RARE, "One way. It doesn't say which.");
        b.material("ghost_coal", Rarity.UNCOMMON, "It burns, but only out of habit."); b.material("whistling_brass", Rarity.UNCOMMON, "Hum a tune and it joins in.");
        b.weapon("derailer", 1.05, 1500, Rarity.RARE, BossSpec.mends("whistling_brass"), "Needs a run-up.", List.of("Full hits do 45% more and throw foes back", "when you come running."), DeepLastGear::derail);
        gadget(b, "all_aboard", "Mind the doors.", List.of("Use: you and everyone with you within 12 blocks", "get Speed II and Jump Boost for 15 seconds.", "Every 45 seconds."), 900, DeepLastGear::aboard);
    }
    private static void piggyBank() {
        var b = BossSpec.of("piggy_bank", "Piggy Bankrupt", "Your Savings Are Safe With Him").level(59).body(PiggyBank::new, 2.9f, 3.6f).in(Level.NETHER).fireproof().color(0xffd040)
            .arrives(under(x -> x.is(BiomeTags.IS_NETHER), (w, p, at) -> true), "Something jingled", "**A boar of solid gold** in a banker's hat is trotting to the **{way}**. It **jingles**.")
            .codex("The piglins put all their gold into one pig. Then the pig got up. Its gold takes the force out of your hits, but **every hit knocks a coin out of it**.",
                "**Pick up 5 coins and hit it**: that cracks the gold and does 60% more damage. **Three cracks** and it breaks open, stunned for 6 seconds. But **when it hits you, you drop your coins**. So decide: pay now, or keep fighting with a full purse? Step aside when it charges, and run from its shadow when it jumps.",
                "Anywhere in the Nether.", "**Savings Account:** every hit saves a coin, and each coin heals you later.", "The Nether");
        LUCKY_COIN = b.prop("lucky_coin", .7f, 1f, 1, () -> Blocks.GOLD_BLOCK, true);
        SAVINGS_ACCOUNT = b.item("savings_account", p -> new BossItem(p, null, "Interest not included.", List.of("Carried: each of your hits saves a coin, up to 20.", "Use: heals 2% of your health for each coin.", "Every 30 seconds."), 600, false, DeepLastGear::withdraw) {
            @Override boolean useful() { return false; }        // not before there is something in it: DeepTest tries it
            @Override public boolean isBarVisible(ItemStack s) { return DeepLastGear.coins(s) > 0; }
            @Override public int getBarWidth(ItemStack s) { return Math.round(13f * DeepLastGear.coins(s) / DeepLastGear.SAVES); }
            @Override public int getBarColor(ItemStack s) { return 0xffd040; }
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        b.material("last_penny", Rarity.RARE, "He said he would rather die than part with it.");
        b.material("cold_cash", Rarity.UNCOMMON, "Cold, hard, and shaped like a slice of pig."); b.material("golden_crackling", Rarity.UNCOMMON, "Very crisp. Very bad for your teeth.");
        b.weapon("jackpot", 1.6, 1500, Rarity.RARE, BossSpec.mends("cold_cash"), "This time. This time for sure.", List.of("One full hit in six", "does 150% more."), DeepLastGear::jackpot);
        b.item("pork_futures", p -> new BossItem(p, null, "Buy low, eat high.", List.of("Absorption IV and Luck", "for 3 minutes."), 0, false, null), () -> food(10, 1f, new MobEffectInstance(MobEffects.ABSORPTION, 3600, 3), new MobEffectInstance(MobEffects.LUCK, 3600)).rarity(Rarity.RARE));
    }
    private static void whiteDwarf() {
        var b = BossSpec.of("white_dwarf", "White Dwarf", "Small, Dense and Very Bright").level(95).body(WhiteDwarf::new, 2.2f, 4.6f).in(Level.END).color(0xa0d4ff)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> island(at)), "You feel lighter", "**A star with a beard** has come down to the **{way}**. Everything near it **weighs more than it should**.")
            .codex("A king of the dwarves who mined so deep that he came out in a star. He never left it. Now he **is** one, and everything falls toward him.",
                "When he lifts his arms he **turns gravity off**: you rise and go round him like a moon. **Hit him 6 times** before it comes back (3 more for each friend). Then he drops out of the sky, stunned for 6 seconds, and you float down. Too slow, and **you** drop. While you are up there, **a bell means guard**. On the ground, **run** when he pulls: his hammer comes down after it, and no guard stops that.",
                "On the outer islands of the End.", "**Centre of Attention** makes your enemies fall toward one of them, and then bursts.", "The End");
        b.special("centre_of_attention", "Everybody gets one moment.", List.of("Use on an enemy within 20 blocks: for 2 seconds foes", "within 8 blocks fall toward it. Then it bursts for 130%", "of a hit within 3 blocks. Every 25 seconds."), 500, DeepLastGear::centre);
        b.material("burnt_out_crown", Rarity.RARE, "Still warm. It will be for a billion years.");
        b.material("beard_of_light", Rarity.UNCOMMON, "One hair is enough to read by."); b.material("dense_matter", Rarity.UNCOMMON, "A spoonful weighs as much as a house. This is two spoonfuls.");
        b.weapon("heavy_metal", 1.0, 1900, Rarity.RARE, BossSpec.mends("dense_matter"), "Best played loud.", List.of("Full hits pull foes within 5 blocks to the one", "you hit, and do 35% of a hit to them."), DeepLastGear::weigh);
        gadget(b, "pocket_moon", "Please put it back when you are done.", List.of("Use: jump 4 blocks high", "and fall slowly for 12 seconds.", "Every 30 seconds."), 600, DeepLastGear::moon);
    }
    private static void minor() {
        var b = BossSpec.of("minor_inconvenience", "Minor Inconvenience", "Three Feet Tall").level(3).body(Minor::new, 1.3f, 2.6f).color(0xf4c438)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD) && !x.is(Biomes.DEEP_DARK), (w, p, at) -> at.getY() < 55 && !w.canSeeSky(at)), "Your torch went out", "**Something small** is giggling in the dark to the **{way}**. Bring **torches**.")
            .codex("A kobold who works nights, and would like it to be night all day. It steals **torches**. Yours, mostly.",
                "**It can't stand light.** Place a **torch** within 9 blocks of it: dazzled, it stands still for 5 seconds and takes 70% more damage. Then it squints for a while, and the next torch has to wait. In the dark your hits do 30% less. It blows torches out, and **every fourth hit** knocks one out of its bag, so you never run dry.",
                "In caves below height 55.", "**Who Turned Off the Lights:** blinds foes near you, and you see in the dark.", "Caves below height 55");
        b.special("lights_off", "It wasn't me.", List.of("Use: foes within 8 blocks are blind and 20% weaker", "for 4 seconds, and you see in the dark for 30.", "Every 30 seconds."), 600, DeepOddGear::dark);
        b.material("employee_badge", Rarity.RARE, "Employee of the month. There is one employee.");
        b.material("scuffed_scale", Rarity.UNCOMMON, "It has been through a lot. Mostly tunnels."); b.material("borrowed_wick", Rarity.UNCOMMON, "It meant to give it back.");
        b.weapon("small_claims", 1.7, 700, Rarity.RARE, BossSpec.mends("scuffed_scale"), "This one is mine. And this one.", List.of("Full hits do 30% more to anyone", "who stands in the dark."), DeepOddGear::claim);
        gadget(b, "lightbulb_moment", "You had one, once.", List.of("Use: see in the dark for 2 minutes. Foes within", "16 blocks glow for 10 seconds.", "Every minute."), 1200, DeepOddGear::idea);
    }
    private static void knockKnock() {
        var b = BossSpec.of("knock_knock", "Knock Knock", "Who's There?").level(11).body(KnockKnock::new, 2.4f, 4.4f).color(0xcc7440)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD) && !x.is(Biomes.DEEP_DARK), (w, p, at) -> at.getY() < 45 && !w.canSeeSky(at)), "Somebody knocked", "**A door** stands in the cave to the **{way}**. There is **no house**.")
            .codex("A door that leads nowhere. Something moved in behind it, and it has **very long arms**. Nobody has ever finished the joke.",
                "Shut, the door stops 40% of every hit. After **three knocks** it opens, and the thing inside reaches for you. Now **right-click the door and slam it** on its fingers: stunned for 6 seconds. Too slow, and it pulls you in. Step aside when the whole door falls over, no guard stops that.",
                "In caves below height 45.", "**Not Today:** for 3 seconds hits on you do 60% less, and throw the attacker back.", "Caves below height 45");
        b.special("not_today", "We don't want any.", List.of("Use: for 3 seconds hits on you do 60% less,", "and whoever hits you by hand is thrown back.", "Every 20 seconds."), 400, DeepOddGear::shut);
        b.material("brass_knocker", Rarity.RARE, "It still has an opinion about visitors.");
        b.material("stubborn_oak", Rarity.UNCOMMON, "It refuses to be a table."); b.material("creaky_hinge", Rarity.UNCOMMON, "Oil does not help. It likes the noise.");
        b.weapon("door_prize", 1.05, 900, Rarity.RARE, BossSpec.mends("stubborn_oak"), "Congratulations.", List.of("Knock, knock: every third full hit does", "75% more and throws the foe back."), DeepOddGear::prize);
        b.item("back_door", p -> new BossItem(p, null, "Every wall has one, if you ask nicely.", List.of("Use before a wall: step through it,", "if there is room behind it, up to 8 blocks.", "Every 20 seconds."), 400, false, DeepOddGear::back) {
            @Override boolean useful() { return false; }        // not in the open: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }
    private static void magnet() {
        var b = BossSpec.of("magnetic_personality", "Magnetic Personality", "People Are Drawn to Him").level(23).body(Magnet::new, 2.6f, 4.9f).color(0x5094f4)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD) && !x.is(Biomes.DEEP_DARK), (w, p, at) -> at.getY() < 30 && !w.canSeeSky(at)), "Your compass spins", "**Something heavy** hums to the **{way}**. Your **armour** wants to go there.")
            .codex("A golem that somebody gave a horseshoe magnet for a head. Everything he meets **sticks to him**: swords, shields, one minecart.",
                "You are **plus** or **minus**, and so is he. **With the other pole** your hits do 25% more, but he can pull you in. **With the same pole** he can't, but your hits do 55% less. **Hit a switch** to change yours. When he starts to pull, be the **same** as he is: if he catches nobody, his own scrap buries him, stunned for 6 seconds.",
                "In caves below height 30.", "**Animal Magnetism:** pulls all foes within 10 blocks to you.", "Caves below height 30");
        POLE = b.prop("pole", 1, 1.6f, 1, () -> Blocks.IRON_BLOCK, true);
        b.special("animal_magnetism", "You have it. Nobody knows why.", List.of("Use: pulls all foes within 10 blocks to you", "and slows them for 3 seconds.", "Every 20 seconds."), 400, DeepOddGear::draw);
        b.material("moral_compass", Rarity.RARE, "It points at whoever is wrong. It points at you.");
        b.material("heart_of_lodestone", Rarity.UNCOMMON, "It beats whenever you walk past an anvil."); b.material("polar_scrap", Rarity.UNCOMMON, "Two pieces of it will not stay in one pocket.");
        b.weapon("pole_position", 1.0, 1200, Rarity.RARE, BossSpec.mends("polar_scrap"), "Hot and cold, near and far.", List.of("Full hits take turns: one pulls the foe to you,", "the next does 60% more and throws it away."), DeepOddGear::poles);
        b.item("iron_rations", p -> new BossItem(p, null, "High in iron. Only iron.", List.of("Haste II for 2 minutes,", "Resistance for 30 seconds."), 0, false, null), () -> food(8, .9f, new MobEffectInstance(MobEffects.HASTE, 2400, 1), new MobEffectInstance(MobEffects.RESISTANCE, 600)).rarity(Rarity.RARE));
    }
    private static void waxPoetic() {
        var b = BossSpec.of("wax_poetic", "Lord Byrn", "A Poem in Eleven Hundred Verses").level(35).body(WaxPoetic::new, 1.9f, 4.7f).in(Level.NETHER).fireproof().color(0xffc848)
            .arrives(under(x -> x.is(BiomeTags.IS_NETHER), (w, p, at) -> true), "Somebody clears his throat", "**A candle in a velvet coat** is reading aloud to the **{way}**. Nobody asked.")
            .codex("He was a poet who swore to read until his candle went out. It never did, so now he **is** the candle.",
                "His **big verse** sets everybody within 22 blocks on fire, wherever they stand. **Step into the wax** he drips on the floor: a coat of it makes you slow, but it **stops that fire**. If everybody wears one, he burns out and is stunned for 6 seconds. You have 2 seconds from his deep breath.",
                "Anywhere in the Nether.", "**Wax On, Wax Off:** foes near you get stuck, and fire can't hurt you.", "The Nether");
        WAX_PUDDLE = b.prop("wax_puddle", 1.9f, .25f, 1, () -> Blocks.HONEYCOMB_BLOCK, true);
        b.special("wax_on_wax_off", "It takes years to learn the second half.", List.of("Use: foes within 6 blocks are stuck in wax for 4 seconds,", "players for a second and a half. Fire can't hurt you", "for 20 seconds. Every 25 seconds."), 500, DeepOddGear::wax);
        b.material("rejected_poem", Rarity.RARE, "It rhymes 'inferno' with 'inferno'.");
        b.material("vintage_wax", Rarity.UNCOMMON, "A good year. Notes of smoke and regret."); b.material("velvet_wick", Rarity.UNCOMMON, "It only burns for people of taste.");
        b.weapon("purple_prose", 1.6, 1400, Rarity.RARE, BossSpec.mends("vintage_wax"), "Never use one word where forty would do.", List.of("Every fourth full hit ends the verse: fire", "for 90% of a hit to all before you, 5 blocks far."), DeepOddGear::prose);
        gadget(b, "midnight_oil", "Burn it at both ends.", List.of("Use: Speed II and Haste II", "for 20 seconds.", "Every minute."), 1200, DeepOddGear::oil);
    }
    private static void loophole() {
        var b = BossSpec.of("loophole", "Loophole", "Attorney at Large").level(55).body(Loophole::new, 2, 5.2f).in(Level.END).color(0x2c9cff)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> island(at)), "You have been served", "**Somebody in a suit** is waiting to the **{way}**. There is a **hole** where his stomach should be.")
            .codex("He found a way out of every contract, and then out of the world. He objects to **everything**.",
                "He leaves **two holes** that are one: what goes into the **blue** one comes out of the **orange** one behind him. When he takes aim, **get the blue hole between you and his beam**: it hits him in the back, and he is stunned for 6 seconds. You can **walk through** them too, and for 4 seconds your hits do 30% more. Otherwise he objects to 30% of every hit.",
                "On the outer islands of the End.", "**On a Technicality:** an enemy falls through the floor and lands on it, hard.", "The End");
        WAY_IN = b.prop("way_in", 1.9f, 2.5f, 1, () -> Blocks.OBSIDIAN, true); WAY_OUT = b.prop("way_out", 1.9f, 2.5f, 1, () -> Blocks.OBSIDIAN, true);
        b.special("technicality", "Read the floor before you stand on it.", List.of("Use on an enemy within 18 blocks: it falls out of the air", "onto the place it stood, for 140% of a hit.", "Every 20 seconds."), 400, DeepOddGear::technicality);
        b.material("exhibit_a", Rarity.RARE, "Your fingerprints are on it now.");
        b.material("loose_ends", Rarity.UNCOMMON, "Somebody forgot to tie these."); b.material("bent_glass", Rarity.UNCOMMON, "You can see the back of your own head.");
        b.weapon("cross_examination", 1.6, 1600, Rarity.RARE, BossSpec.mends("bent_glass"), "And where were you when I hit him?", List.of("Full hits also do 45% of a hit to", "the last other foe you hit."), DeepOddGear::cross);
        gadget(b, "escape_clause", "Paragraph nine. It is always paragraph nine.", List.of("Use: back 8 blocks, unseen for 4 seconds, and rid of", "Slowness, Blindness and Weakness.", "Every 20 seconds."), 400, DeepOddGear::escape);
    }
}
