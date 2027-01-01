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
    static BossSpec.PropType HOLLOW, NIGHT_BELL;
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
                at = at.atY(net.minecraft.util.Mth.floor(y + .01)); if (where.test(w.getBiome(at)) && Place.fits(boss, w, at) && eternia.world.Seasons.natural(w, at) && also.ok(w, p, at)) return at;
            }
            return null;
        };
    }

    /** Called before the registries close. */
    static void all() {
        motherlode(); peekaboo(); hothead(); loanShark(); dejaVu(); secondOpinion(); soulMate(); florence(); escargone(); DeepGear.register(); DeeperGear.register(); DeepArmour.all();
        ECHO = Bosses.ENTITIES.registerEntityType("deja_vu_echo", DejaVu.Echo::new, MobCategory.MISC, b -> b.sized(1.8f, 2.9f).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1));
        GLIMPSE = Bosses.ENTITIES.registerEntityType("ore_glimpse", DeepGear.Glimpse::new, MobCategory.MISC, b -> b.noLootTable().sized(0, 0).noSave().noSummon().clientTrackingRange(4).updateInterval(20));
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) DeepClient.install(ModLoadingContext.get().getActiveContainer().getEventBus());
    }

    private static void motherlode() {
        var b = BossSpec.of("motherlode", "Motherlode", "The Walking Vein").body(Motherlode::new, 2.7f, 2.7f).color(0xffb040)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD) && !x.is(Biomes.DEEP_DARK), (w, p, at) -> at.getY() < 45 && !w.canSeeSky(at)), "Something is digging", "**Something big is digging** to the **{way}**. Bring a **pickaxe**.")
            .codex("A mole as big as a cart, wearing **three seams of ore** it dug through: coal in front, redstone in the middle, diamond at the back. Each seam soaks up part of every hit and gives it an attack.",
                "**Mine it.** A **pickaxe** chips a seam off in 4 hits, and that stuns it. **Where you stand decides which seam:** front, side or back. Coal gone, no more fire. Redstone gone, no more charge. Diamond gone, no more crystals. When it digs in, **watch the crumbs and step away when they stop.**",
                "In caves, below height 45.", "**The Nose That Knows** shows the nearest ores through solid rock.", "Caves");
        b.special("nose_that_knows", "It is still sniffing.", List.of("Use: the nearest ores within 20 blocks", "shine through the rock for 10 seconds.", "Every 60 seconds."), 1200, DeepGear::sniff);
        b.material("golden_molar", Rarity.RARE, "What else would you call the tooth of a mole?");
        b.material("living_ore", Rarity.UNCOMMON, "It rolls back together when nobody looks."); b.material("mole_velvet", Rarity.UNCOMMON, "Softer than anything that lives under a rock should be.");
        SEAM_RIPPER = b.item("seam_ripper", p -> new Item(p) {
            @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag f) { BossItem.tell(out, "Two claws on a stick.", List.of("Breaking an ore takes up to 8 more", "of the same vein with it. Sneak to mine one.")); }
        }, () -> new Item.Properties().pickaxe(new ToolMaterial(net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1400, 9, 3, 16, BossSpec.mends("living_ore")), 1, -2.8f).rarity(Rarity.RARE));
        b.item("way_up", p -> new BossItem(p, null, "One glove. Five fingers. All of them shovels.", List.of("Use underground: hold still for 3 seconds", "and dig straight up to the surface.", "Every 3 minutes."), 3600, false, DeepGear::surface) {
            @Override boolean useful() { return false; }        // not in the open: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }
    private static void peekaboo() {
        var b = BossSpec.of("peekaboo", "Peekaboo", "The Statue That Was Over There").body(Peekaboo::new, 1.9f, 3.9f).color(0x58e4d8)
            .arrives(under(x -> x.is(BiomeTags.IS_OVERWORLD), (w, p, at) -> at.getY() < 8), "Was that statue there before?", "**A statue** stands to the **{way}**. It was not there a moment ago. **Don't blink.**")
            .codex("A statue with its hands over its eyes. **It only moves while nobody looks.** Looked at, it is stone, and hits hardly mark it.",
                "**Turn your back, listen for the scrape, then turn round at once.** Caught with its face uncovered, it is helpless for 4 seconds and takes **twice the damage**. If you stare for too long it puts out the light and comes from behind. At half its health it hides between two hollow copies.",
                "In the deepest caves, below height 8.", "**Peekaboo Hands:** cover your eyes, and nothing can see you.", "Deep caves");
        HOLLOW = b.prop("hollow_statue", 1.9f, 3.9f, 2, () -> Blocks.DEEPSLATE_TILES, true);
        b.special("peekaboo_hands", "If you can't see them, they can't see you.", List.of("Use: you are blind and invisible for 4 seconds,", "and monsters forget you. Hitting ends it.", "Every 40 seconds. Bosses are not fooled."), 800, DeepGear::hide);
        b.material("stolen_glance", Rarity.RARE, "It was looking at you. Now it has to.");
        b.material("watchful_stone", Rarity.UNCOMMON, "It blinks when you don't."); b.material("borrowed_grin", Rarity.UNCOMMON, "Somebody will want that back.");
        b.weapon("turn_around", 9, 1.6, 1200, Rarity.RARE, BossSpec.mends("watchful_stone"), "Made you look.", List.of("Full hits do 4 more damage", "to anyone who is not facing you."), DeepGear::backstab);
        gadget(b, "boo_horn", "Works on everybody. Once.", List.of("Use: BOO! Enemies within 8 blocks are thrown back,", "slowed, and monsters lose track of you.", "Every 30 seconds."), 600, DeepGear::boo);
    }
    /** Whether there is open lava close by. */
    private static boolean molten(net.minecraft.server.level.ServerLevel w, net.minecraft.core.BlockPos at) {
        for (int x = -12; x <= 12; x += 3) for (int z = -12; z <= 12; z += 3) for (int y = -6; y <= 2; y += 2) { var q = at.offset(x, y, z); if (eternia.world.Loaded.at(w, q) && w.getBlockState(q).is(Blocks.LAVA)) return true; }
        return false;
    }
    private static void hothead() {
        var b = BossSpec.of("hothead", "Hothead", "The Boiling Toad").body(Hothead::new, 2.7f, 2.6f).fireproof().color(0xff8a1c)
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
        b.weapon("boiling_point", 11, 1.1, 1300, Rarity.RARE, BossSpec.mends("cooled_temper"), "It was calm when you picked it up.", List.of("Every 5th full hit in a row bursts into flames", "and burns everything around the target."), DeepGear::boil);
        b.item("hothead_chili", p -> new BossItem(p, null, "The bowl is the mild part.", List.of("Fire Resistance for 6 minutes,", "Strength for 1 minute."), 0, false, null), () -> food(9, .8f, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 7200), new MobEffectInstance(MobEffects.STRENGTH, 1200)).rarity(Rarity.RARE));
    }
    private static void loanShark() {
        var b = BossSpec.of("loan_shark", "Loan Shark", "He Knows Where You Live").body(LoanShark::new, 2.6f, 2.4f).in(Level.NETHER).fireproof().color(0xffd040)
            .arrives(under(x -> x.is(BiomeTags.IS_NETHER), (w, p, at) -> true), "You have a payment due", "**A fin in the ground** is coming from the **{way}**. It wears a hat.")
            .codex("A shark in a hat that **swims through solid ground**. The health it bites off is only **a loan**.",
                "**Hit it within 10 seconds and you get the health back.** Too late, and it keeps it with interest. Nothing reaches it while only the fin shows. **Guard its bite** and it lies on dry land, helpless. Parry it for even longer. When it leaps, dodge: that one goes through a guard.",
                "Anywhere in the Nether.", "**Shady Contract:** 6 hearts right now. Pay them back later, or by hitting things.", "The Nether");
        b.special("shady_contract", "Nobody has ever read page two.", List.of("Use: heals 6 hearts at once. You then owe 7:", "half a heart goes every 2 seconds, and your", "hits pay it off. Every 90 seconds."), 1800, DeepGear::sign);
        b.material("bottomless_hat", Rarity.RARE, "You can see coins at the bottom. There is no bottom.");
        b.material("gold_tooth", Rarity.UNCOMMON, "It bit the last dentist."); b.material("repossessed_hide", Rarity.UNCOMMON, "It used to belong to somebody who was late.");
        b.weapon("interest_rate", 9.5, 1.5, 1300, Rarity.RARE, BossSpec.mends("gold_tooth"), "Small print on every tooth.", List.of("Each full hit on an enemy", "heals you by half a heart."), DeepGear::interest);
        gadget(b, "debt_collector", "It always finds you.", List.of("Use: hooks whoever you look at within 16 blocks", "and pulls them to you. Something too heavy", "pulls you instead. Every 10 seconds."), 200, DeepGear::collect);
    }
    private static void dejaVu() {
        var b = BossSpec.of("deja_vu", "Déjà Vu", "The Cat That Walked Past Twice").body(DejaVu::new, 1.9f, 2.9f).in(Level.END).color(0xb060ff)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> at.getX() * (double) at.getX() + at.getZ() * (double) at.getZ() > 600 * 600), "Didn't that cat just walk past?", "**A black cat** walked past to the **{way}**. Then it walked past again.")
            .codex("A cat as tall as a horse. **Everything it does happens twice:** 3 seconds after each attack, an **echo** makes the same one in the same place.",
                "**Remember where it struck, and don't stand there 3 seconds later.** Your own hits land twice as well, so keep hitting. Dodge, guard or parry **an attack and then its echo**, and it trips over the difference and is stunned.",
                "On the outer islands of the End.", "**Yesterday's Collar** takes you back to where you were 5 seconds ago, as healthy as you were.", "The End");
        YESTERDAYS_COLLAR = b.item("yesterdays_collar", p -> new BossItem(p, null, "You have worn this before.", List.of("Use: go back to where you were 5 seconds ago,", "with the health you had then.", "Every 90 seconds. Keep it with you."), 1800, false, DeepGear::back) {
            @Override boolean useful() { return false; }        // not before it has been carried for a while: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        b.material("tenth_life", Rarity.RARE, "Cats have nine. This one went back for more.");
        b.material("echo_fur", Rarity.UNCOMMON, "You pet it and feel it again a moment later."); b.material("twice_pearl", Rarity.UNCOMMON, "There is one of it. There is one of it.");
        b.weapon("double_take", 7.5, 1.9, 1200, Rarity.RARE, BossSpec.mends("twice_pearl"), "Hits first. Hits first.", List.of("Full hits land again one second later", "for 3.5 damage."), DeepGear::twice);
        b.item("leftovers", p -> new BossItem(p, null, "Didn't you just eat this?", List.of("Half of the time it is still there", "after you have eaten it."), 0, false, null) {
            @Override public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) { ItemStack was = s.copy(), left = super.finishUsingItem(s, level, e); return !level.isClientSide() && e instanceof ServerPlayer p && !p.isCreative() && level.getRandom().nextBoolean() ? was : left; }
        }, () -> food(7, .8f).stacksTo(16).rarity(Rarity.RARE));
    }

    // ---- the second wave --------------------------------------------------------------------------------------
    private static boolean island(net.minecraft.core.BlockPos at) { return at.getX() * (double) at.getX() + at.getZ() * (double) at.getZ() > 600 * 600; }
    private static void secondOpinion() {
        var b = BossSpec.of("second_opinion", "Second Opinion", "The Ettin That Disagrees").body(SecondOpinion::new, 2.6f, 4.3f).in(Level.NETHER).fireproof().color(0xffb030)
            .arrives(under(x -> x.is(Biomes.CRIMSON_FOREST) || x.is(Biomes.WARPED_FOREST), (w, p, at) -> w.getBlockState(at.below()).is(net.minecraft.tags.BlockTags.NYLIUM)), "Somebody is arguing", "**Two voices** are shouting at each other to the **{way}**. They share **one body**.")
            .codex("An ettin sewn together from a red half and a blue half. **The two heads agree about nothing.** Red swings a club, Blue throws fire.",
                "**Hurt both halves evenly.** Hit one side too often and that head puts on a **bucket**: it takes **75% less damage**. Aim at the **other side** until they are even, and the heads **bang together**: stunned. A head in a bucket doesn't use its arm. Now and then they stop to argue. Use it.",
                "In the crimson and warped forests of the Nether.", "**Spare Head:** it watches your back. Hits from behind do 60% less for 10 seconds.", "Nether forests");
        b.special("spare_head", "It has opinions about your back.", List.of("Use: for 10 seconds, hits from behind", "do 60% less damage to you.", "Every 40 seconds."), 800, DeeperGear::watch);
        b.material("final_say", Rarity.RARE, "Both of them wanted it. Now it is yours.");
        b.material("stubborn_hide", Rarity.UNCOMMON, "It won't be told."); b.material("split_horn", Rarity.UNCOMMON, "One half says it is the better half.");
        b.weapon("yea_or_nay", 10.5, 1.15, 1300, Rarity.RARE, BossSpec.mends("split_horn"), "Ask it twice.", List.of("Half of your full hits", "do 7 more damage."), DeeperGear::toss);
        b.item("humble_pie", p -> new BossItem(p, null, "Neither of them would eat it.", List.of("Resistance for 1 minute."), 0, false, null), () -> food(10, .8f, new MobEffectInstance(MobEffects.RESISTANCE, 1200)).rarity(Rarity.RARE));
    }
    private static void soulMate() {
        var b = BossSpec.of("soul_mate", "Soul Mate", "The Bride Who Said Yes For You").body(SoulMate::new, 1.9f, 3.9f).in(Level.NETHER).fireproof().color(0x40e8e8)
            .arrives(under(x -> x.is(Biomes.SOUL_SAND_VALLEY), (w, p, at) -> true), "You are invited to a wedding", "**A bride** is waiting to the **{way}**. The groom is **you**.")
            .codex("She rose from the soul sand in her wedding dress, and she has picked you. **Her chain binds you to her.** While it holds, **30% of every hit you land on her hurts you too**.",
                "**Dodge the chain, or guard it.** If it catches you, **stop hitting and run**: 11 blocks away it snaps, and that breaks her heart. She is stunned. When she opens her arms, get away: no guard stops that hug.",
                "In the soul sand valleys of the Nether.", "**Till Death:** bind yourself to an enemy. For 8 seconds it takes half of what you take.", "Soul sand valleys");
        b.special("till_death", "For better or worse. Mostly worse.", List.of("Use on an enemy within 16 blocks:", "for 8 seconds it takes half of the", "damage you take. Every 30 seconds."), 600, DeeperGear::vow);
        b.material("cold_bouquet", Rarity.RARE, "You caught it. Congratulations.");
        b.material("soul_lace", Rarity.UNCOMMON, "Something old."); b.material("tarnished_vow", Rarity.UNCOMMON, "Something borrowed. Nobody wants it back.");
        b.weapon("heartbreaker", 8.5, 1.6, 1200, Rarity.RARE, BossSpec.mends("tarnished_vow"), "It's not you, it's the sword.", List.of("A full hit does 7 more damage to anyone", "you have not hit for 10 seconds."), DeeperGear::first);
        gadget(b, "runaway_veil", "Cold feet are fast feet.", List.of("Use: no more Slowness, and Speed III", "for 5 seconds. Every 30 seconds."), 600, DeeperGear::flee);
    }
    private static void florence() {
        var b = BossSpec.of("florence", "Florence Nightshade", "The Nurse Who Makes It Worse").body(Florence::new, 2.1f, 3.9f).color(0xff70d0)
            .arrives(under(x -> x.is(Biomes.LUSH_CAVES), (w, p, at) -> true), "The nurse will see you now", "**A very large flower in a nurse's cap** is doing her rounds to the **{way}**. You are **on her list**.")
            .codex("A nightshade that believes it is a nurse. Her petals soak up **45% of every hit**. Every now and then she calls her **flowers**, and they **ring one after the other**.",
                "**Watch the flowers and remember the order.** Then hit them **in that order**: she gets a taste of her own medicine and is stunned for over 5 seconds, and hits do **twice the damage**. The wrong flower poisons you and heals her. Listen: each flower rings higher than the one before.",
                "In lush caves.", "**Second Aid Kit** heals you and everyone around you, as often as you like.", "Lush caves");
        NIGHT_BELL = b.prop("night_bell", .9f, 1.5f, 1, () -> Blocks.FLOWERING_AZALEA_LEAVES, true);
        b.special("second_aid_kit", "The first one was hers.", List.of("Use: heals 3 hearts, and 1 more over 5 seconds,", "for you, your pets and every player within", "8 blocks who is not fighting you. Every 60 seconds."), 1200, DeeperGear::mend);
        b.material("clean_bill", Rarity.RARE, "You are perfectly healthy. She had to write it down.");
        b.material("nightshade_petal", Rarity.UNCOMMON, "Take two and don't call in the morning."); b.material("bandage_vine", Rarity.UNCOMMON, "It wraps itself. Sometimes too well.");
        b.weapon("bedside_manner", 7.5, 1.8, 1200, Rarity.RARE, BossSpec.mends("nightshade_petal"), "This will only sting a little.", List.of("Full hits poison for 3 seconds, and do", "3.5 more damage to the poisoned."), DeeperGear::nurse);
        b.item("placebo", p -> new BossItem(p, null, "Ninety percent sugar. Ten percent lies.", List.of("Use: cures every bad effect you have."), 100, true, DeeperGear::believe) {
            @Override boolean useful() { return false; }        // not for the healthy: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    }
    private static void escargone() {
        var b = BossSpec.of("escargone", "Snailed It", "The Snail That Ate the Armory").body(Escargone::new, 2.7f, 2.9f).in(Level.END).color(0x90f050)
            .arrives(under(x -> x.is(BiomeTags.IS_END), (w, p, at) -> island(at)), "Something left a trail", "**A trail of slime** leads to the **{way}**. There are **swords** stuck in whatever made it.")
            .codex("A snail as big as a hut, with the weapons of everyone before you in its shell. **It licks the weapon in your hand**, and a slimy weapon does **90% less damage** to it.",
                "**Bring two weapons.** When yours is slimy, hit the snail **3 times with something else**, even your **bare fists**, and it is clean again. **Dodge the tongue** and it sticks to the floor: stunned. Leave it alone while it rolls: the shell takes most of every hit.",
                "On the outer islands of the End.", "**Snail Mail** sends what you hold in your other hand to your **Ender Chest**.", "The End");
        b.item("snail_mail", p -> new BossItem(p, null, "Slow, but it gets there. Actually it is instant.", List.of("Use: sends the items in your other hand", "to your Ender Chest. Every 5 seconds."), 100, false, DeeperGear::post) {
            @Override boolean useful() { return false; }        // not with an empty hand: DeepTest tries it
        }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
        b.material("house_key", Rarity.RARE, "It carried the house. This was under the mat.");
        b.material("void_slime", Rarity.UNCOMMON, "It sticks to nothing. Literally."); b.material("half_eaten_blade", Rarity.UNCOMMON, "Somebody was very proud of this once.");
        b.weapon("sticky_fingers", 8.5, 1.6, 1300, Rarity.RARE, BossSpec.mends("half_eaten_blade"), "You can't put it down.", List.of("Full hits slow the target", "for 2 seconds."), DeeperGear::stick);
        gadget(b, "lost_and_found", "Mostly lost. Now found.", List.of("Use: every item and all experience lying", "within 24 blocks comes to you.", "Every 15 seconds."), 300, DeeperGear::find);
    }
}
