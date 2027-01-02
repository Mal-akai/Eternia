package eternia.boss;

import static eternia.boss.BossItem.aim;
import static eternia.boss.BossItem.foes;
import static eternia.boss.BossItem.harm;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import eternia.power.Vfx;

/** The bosses of the surface of the land, fields, forests, swamps, deserts and mountains. Each one is made here as a {@link BossSpec}; its fight is a class of its own. */
final class LandBosses {
    private LandBosses() {}
    private static Predicate<Holder<Biome>> is(net.minecraft.tags.TagKey<Biome> tag) { return b -> b.is(tag); }

    static BossSpec.PropType strawMan, truffle, sprout, clayBall, sunHedge, swarm, lantern, briarRing, gardenGnome, tablet, pumpkinHead;

    /** Called before the registries close. */
    static void all() { fields(); forests(); swamps(); deserts(); mountains(); savannas(); taigas(); groves(); jungles(); mushrooms(); LandMore.all(); LandHigh.all(); LandTop.all(); wardrobe(); LandMore.wardrobe(); LandHigh.wardrobe(); LandTop.wardrobe(); }

    private static void fields() {
        var b = BossSpec.of("hayfever", "Hayfever", "The Scarecrow King").level(1).body(Hayfever::new, 1.5f, 3.6f).color(0xffc94f)
            .arrives(Place.land(x -> x.is(Biomes.PLAINS) || x.is(Biomes.SUNFLOWER_PLAINS) || x.is(Biomes.MEADOW)), "The crows have gone quiet", "**A scarecrow** that nobody put there stands to the **{way}**.")
            .codex("A scarecrow who crowned himself with a bucket. He hides among **straw men** who look just like him.",
                "{+find the real one}: he **sways**, he **looks around**, and his **eyes glow**. Hit him and he falls over, open to 50% more damage. {-Hit a straw man} and the crows come for you. His **three jabs** can be blocked: stop all three and his fork gets stuck.",
                "on **plains, sunflower plains and meadows**. Calm until you hit him.",
                "**The Last Straw**. Everything near you forgets you, and you are unseen for 5 seconds.", "Plains and meadows");
        strawMan = b.prop("straw_man", 1.5f, 3.6f, 1, () -> Blocks.HAY_BLOCK, false);
        b.special("last_straw", "He kept it for an emergency.", List.of("Use: everything within 16 blocks forgets you.", "You are unseen and fast for 5 seconds. Every 45 seconds."), 900, (p, w, s) -> {
            bits(w, p.position().add(0, 1, 0), Blocks.HAY_BLOCK, 80, .6); sound(w, p, SoundEvents.GRASS_BREAK, 2, .7f);
            for (Mob m : w.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16))) if (m.getTarget() == p && !Bosses.is(m)) m.setTarget(null);
            give(p, MobEffects.INVISIBILITY, 100, 0); give(p, MobEffects.SPEED, 100, 1); return true;
        });
        b.material("royal_straw", Rarity.UNCOMMON, "The good kind. It itches with dignity.");
        b.material("midnight_feather", Rarity.UNCOMMON, "Dropped by a crow with standards.");
        b.material("dented_crown", Rarity.RARE, "Formerly a bucket. Do not say so near him.");
        b.weapon("royal_hayfork", 1.6, 900, Rarity.RARE, BossSpec.mends("hayfever"), "For pointing at things that should leave.", List.of("A full hit sets the crows on your foe:", "it hits 20% weaker for 4 seconds."), (p, w, foe, full) -> {
            if (!full) return; give(foe, MobEffects.WEAKNESS, 80, 0, p); w.sendParticles(ParticleTypes.SQUID_INK, foe.getX(), foe.getEyeY() + .4, foe.getZ(), 6, .4, .3, .4, .02);
        });
        b.charge("crow_call", "It only knows one word, and it is rude.", List.of("Use: crows peck every foe within 10 blocks:", "a little damage, slow and weak for 6 seconds."), 60, (p, w, s) -> {
            var all = foes(p, 10); if (all.isEmpty()) return false; sound(w, p, SoundEvents.PARROT_IMITATE_PHANTOM, 2, .6f);
            for (LivingEntity e : all) { harm(p, e, 5, Element.WIND); give(e, MobEffects.SLOWNESS, 120, 1, p); give(e, MobEffects.WEAKNESS, 120, 0, p); w.sendParticles(ParticleTypes.SQUID_INK, e.getX(), e.getEyeY() + .5, e.getZ(), 14, .5, .5, .5, .05); }
            return true;
        });
    }

    private static void forests() {
        var b = BossSpec.of("hogwash", "Hogwash", "The Truffle Baron").level(5).body(Hogwash::new, 2.1f, 2.4f).color(0xffb050)
            .arrives(Place.land(x -> x.is(Biomes.FOREST) || x.is(Biomes.BIRCH_FOREST) || x.is(Biomes.OLD_GROWTH_BIRCH_FOREST) || x.is(Biomes.FLOWER_FOREST) || x.is(Biomes.DARK_FOREST) || x.is(Biomes.WINDSWEPT_FOREST)), "Something is snorting in the woods", "**A very large boar** is digging up the forest to the **{way}**.")
            .codex("A boar who grows a garden on his back and eats **giant truffles** in the middle of a fight. Every truffle makes him {-bigger and stronger}, up to three.",
                "{+make him miss}. **Dodge** his charge at the last moment, or stand in front of a **tree**: he crashes, lies there dizzy and coughs up all he ate. {+Smash the truffles} before he gets to them.",
                "in **oak, birch, dark and flower forests**. Calm until you hit him.",
                "**Hog Wild**. Charge 9 blocks ahead and run over whoever is in the way.", "Forests");
        truffle = b.prop("giant_truffle", 1f, .8f, 2, () -> Blocks.ROOTED_DIRT, true);
        b.special("hog_wild", "Hold it by the handle. That end is the handle.", List.of("Use: charge 9 blocks ahead and run over", "everyone in the way. Every 15 seconds."), 300, (p, w, s) -> {
            Vec3 d = p.getLookAngle().multiply(1, 0, 1); if (d.lengthSqr() < .01) return false; d = d.normalize(); Vec3 from = p.position(); double far = 0;
            for (double k = .5; k <= 9; k += .5) { Vec3 to = d.scale(k); if (!w.noCollision(p, p.getBoundingBox().move(to).move(0, .6, 0))) break; far = k; }
            if (far < 1) return false;
            for (LivingEntity e : foes(p, far + 2)) { Vec3 to = e.position().subtract(from); double a = to.dot(d); if (a > -.5 && a < far + 1.5 && Math.abs(to.y) < 2.5 && to.subtract(d.scale(a)).horizontalDistance() < 1.6 + e.getBbWidth() * .5 && harm(p, e, 14, Element.EARTH)) Boss.shove(e, d.scale(.6).add(0, .5, 0)); }
            Boss.shove(p, d.scale(far * .24).add(0, .18, 0)); p.resetFallDistance(); give(p, MobEffects.RESISTANCE, 15, 2);
            for (double k = 0; k < far; k++) bits(w, from.add(d.scale(k)).add(0, .2, 0), Blocks.DIRT, 8, .3);
            sound(w, p, SoundEvents.RAVAGER_ROAR, .8f, 1.5f); return true;
        });
        b.material("bristle_hide", Rarity.UNCOMMON, "Waterproof, mudproof, hugproof.");
        b.material("black_truffle", Rarity.UNCOMMON, "Smells like money and feet.");
        b.material("baron_tusk", Rarity.RARE, "The famous one. The other one was only good.");
        b.weapon("tusk_cleaver", 1, 1000, Rarity.RARE, BossSpec.mends("hogwash"), "Table manners, the short version.", List.of("A full hit throws your foe into the air."), (p, w, foe, full) -> { if (full && !Bosses.is(foe)) Boss.shove(foe, new Vec3(0, .55, 0)); });
        b.charge("truffle_stew", "The secret ingredient is that he is not invited.", List.of("Use: eat it. 4 hearts at once, and", "4 extra hearts for a minute."), 40, (p, w, s) -> { p.heal(8); p.getFoodData().eat(10, .8f); give(p, MobEffects.ABSORPTION, 1200, 1); sound(w, p, SoundEvents.PLAYER_BURP, 1, .8f); return true; });
    }

    private static void swamps() {
        var b = BossSpec.of("kermudgeon", "Kermudgeon", "The Grump of the Bog").level(9).body(Kermudgeon::new, 2.5f, 2.3f).color(0xff7ab0)
            .arrives(Place.land(is(Tags.Biomes.IS_SWAMP)), "Somebody woke the swamp up", "A **deep, annoyed croak** comes from the **{way}**.")
            .codex("A toad so old that a pond grew on him. Everything annoys him: hits, noise, you. The yellow bar is his **Grumpiness**: {-at 100% he throws a tantrum}, five jumps in a row.",
                "{+parry his tongue}. Raise a sword just before it hits and it ends in a **knot**: he is stunned and calms down. **Jump** over the ring when he lands, and walk out of his **gas**.",
                "in **swamps**. Calm until you hit him.",
                "**Frog in My Throat**. A tongue of your own: pull a foe to you, or yourself to a wall.", "Swamps");
        b.special("frog_in_my_throat", "Everyone will ask if you are all right.", List.of("Use: a tongue 18 blocks long. It pulls a foe to you,", "or you to the block you look at. Every 5 seconds."), 100, (p, w, s) -> {
            LivingEntity e = aim(p, 18); Vec3 mouth = p.getEyePosition().add(0, -.25, 0), end;
            if (e != null) { end = e.getEyePosition(); if (Bosses.is(e) || e.getBbWidth() > 2) yank(p, e.position()); else { yank(e, p.position()); harm(p, e, 4, Element.WATER); } }
            else { var hit = w.clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(18)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); if (hit.getType() == HitResult.Type.MISS) return false; end = hit.getLocation(); yank(p, end); p.resetFallDistance(); }
            SpellFx.spawn(w, mouth, SpellFx.CORD, 0xee84a0, .16f, 8, end.subtract(mouth), (float) end.distanceTo(mouth), Vfx.Theme.PHYSICAL); sound(w, p, SoundEvents.FROG_TONGUE, 2, .7f); return true;
        });
        b.material("bog_hide", Rarity.UNCOMMON, "Never quite dry. Never quite sorry.");
        b.material("sticky_tongue", Rarity.UNCOMMON, "Put it down. You can't, can you?");
        b.material("grump_pearl", Rarity.RARE, "Two hundred years of bad mood, pressed.");
        b.weapon("tongue_lash", 2, 850, Rarity.RARE, BossSpec.mends("kermudgeon"), "An argument you can win from over there.", List.of("A full hit sticks: your foe is", "much slower for 2 seconds."), (p, w, foe, full) -> { if (full) give(foe, MobEffects.SLOWNESS, 40, 2, p); });
        b.charge("leap_cream", "Apply to knees. Do not apply to soup.", List.of("Use: jump 3 blocks high and fall", "without harm for 90 seconds."), 20, (p, w, s) -> { give(p, MobEffects.JUMP_BOOST, 1800, 2); give(p, MobEffects.SLOW_FALLING, 1800, 0); sound(w, p, SoundEvents.SLIME_SQUISH, 1, 1.4f); return true; });
    }

    private static void deserts() {
        var b = BossSpec.of("prickly_pete", "Prickly Pete", "The Desert Gunslinger").level(13).body(PricklyPete::new, 1.5f, 3.9f).color(0xff4a6a)
            .arrives(Place.land(x -> x.is(Biomes.DESERT) || x.is(Tags.Biomes.IS_BADLANDS)), "This desert isn't big enough", "**A cactus with a hat** is waiting for you to the **{way}**.")
            .codex("A cactus who challenges people to **duels**. While his **spines** are out, {-hitting him up close hurts you} and does 60% less.",
                "{+be patient}. He shoots all his spines at once: stand **between the lines**. Then his **flowers open**, and he is bare for 6 seconds. In a duel, stand still and {+dodge when he says DRAW}: miss you and he is stunned. {-Hit him before that and he shoots at once}.",
                "in **deserts and badlands**. Calm until you hit him.",
                "**High Noon**. Shoot whoever you look at, up to 24 blocks away.", "Deserts and badlands");
        b.special("high_noon", "You have until the count of three. He can't count.", List.of("Use: shoot a spine at whoever you look at,", "up to 24 blocks away. Every 8 seconds."), 160, (p, w, s) -> {
            LivingEntity e = aim(p, 24); if (e == null) return false; Vec3 from = p.getEyePosition().add(0, -.3, 0), to = e.getBoundingBox().getCenter();
            harm(p, e, 16, Element.NONE); SpellFx.spawn(w, from, SpellFx.BEAM, 0xffe88a, .12f, 6, to.subtract(from), (float) to.distanceTo(from), Vfx.Theme.PHYSICAL); w.sendParticles(ParticleTypes.CRIT, to.x, to.y, to.z, 16, .2, .2, .2, .3); sound(w, p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.6f, .7f); return true;
        });
        b.material("iron_spine", Rarity.UNCOMMON, "He calls it a toothpick.");
        b.material("desert_bloom", Rarity.UNCOMMON, "Opens once a year, or when he is out of bullets.");
        b.material("cactus_heart", Rarity.RARE, "Soft in the middle, like all of them.");
        b.weapon("spine_saber", 1.75, 900, Rarity.RARE, BossSpec.mends("prickly_pete"), "Mostly point.", List.of("A full hit leaves spines in the wound:", "poison for 4 seconds."), (p, w, foe, full) -> { if (full) give(foe, MobEffects.POISON, 80, 1, p); });
        b.charge("bloom_water", "Tastes like a garden, including the garden.", List.of("Use: ends every harmful effect on you", "and heals you for 10 seconds."), 20, (p, w, s) -> {
            for (var x : List.copyOf(p.getActiveEffects())) if (x.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(x.getEffect());
            p.clearFire(); give(p, MobEffects.REGENERATION, 200, 1); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, 1.2f); return true;
        });
    }

    private static void mountains() {
        var b = BossSpec.of("wobbly", "Old Wobbly", "The Tower of Stones").level(17).body(Wobbly::new, 2f, 4.4f).color(0x58ffd0)
            .arrives(Place.land(x -> x.is(Biomes.STONY_PEAKS) || x.is(Biomes.WINDSWEPT_HILLS) || x.is(Biomes.WINDSWEPT_GRAVELLY_HILLS) || x.is(Biomes.MEADOW) || x.is(Biomes.SAVANNA_PLATEAU) || x.is(Biomes.WINDSWEPT_SAVANNA)), "Some stones are not staying put", "**A tall stack of stones** just waved from the **{way}**.")
            .codex("Hikers piled him up, one stone each, and one day he said thank you. He has **five stones** under his head. The more he has, {-the less your hits do} and the further he falls.",
                "{+heavy strikes} (hold attack) **knock a stone out**. So does a plunge from above. With each one gone he is smaller and softer. When he **falls over**, step to the side and hit him while he lies there. {-Leave him alone and he stacks himself up again}: a heavy strike stops that too.",
                "on **windswept hills, stony peaks, meadows and high savannas**. Calm until you hit him.",
                "**The Tipping Point**. Stamp, and every foe within 6 blocks flies into the air.", "Hills and mountains");
        b.special("tipping_point", "It was always going to fall on somebody.", List.of("Use: stamp on the ground. Every foe within", "6 blocks is hurt and thrown up. Every 15 seconds."), 300, (p, w, s) -> {
            if (!p.onGround()) return false; for (LivingEntity e : foes(p, 6)) if (harm(p, e, 9, Element.EARTH) && !Bosses.is(e)) Boss.shove(e, new Vec3(0, .85, 0));
            for (int i = 0; i < 24; i++) { double a = i / 24.0 * Math.PI * 2; for (double r = 2; r < 7; r += 2) bits(w, p.position().add(Math.cos(a) * r, .2, Math.sin(a) * r), Blocks.STONE, 3, .2); }
            sound(w, p, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, .7f); return true;
        });
        b.material("balanced_stone", Rarity.UNCOMMON, "Put it on anything. It stays.");
        b.material("lucky_pebble", Rarity.UNCOMMON, "Somebody made a wish on this one.");
        b.material("humming_core", Rarity.RARE, "It hums the song hikers hum.");
        b.weapon("cairn_hammer", .9, 1200, Rarity.RARE, BossSpec.mends("wobbly"), "Five stones in a trench coat.", List.of("A full hit shakes the ground: others within", "3 blocks of your foe are hurt too."), (p, w, foe, full) -> {
            if (!full) return; for (LivingEntity e : foes(p, 8)) if (e != foe && e.distanceTo(foe) < 3) harm(p, e, 6, Element.EARTH); bits(w, foe.position().add(0, .2, 0), Blocks.STONE, 30, 1); sound(w, p, SoundEvents.MACE_SMASH_GROUND, .8f, .9f);
        });
        b.charge("stone_soup", "It really does only need the stone.", List.of("Use: eat it. 40% less damage", "for 30 seconds."), 40, (p, w, s) -> { give(p, MobEffects.RESISTANCE, 600, 1); p.getFoodData().eat(6, .6f); sound(w, p, SoundEvents.STONE_PLACE, 1, .6f); return true; });
    }

    private static void savannas() {
        var b = BossSpec.of("dandelion", "Dandelion", "The Mane Event").level(21).body(Dandelion::new, 2f, 2.7f).color(0xffd84a)
            .arrives(Place.land(is(Tags.Biomes.IS_SAVANNA)), "The grass is purring", "**A lion with a flower for a mane** is sunbathing to the **{way}**.")
            .codex("A lion whose mane is a **dandelion clock**. While he wears it, {-blows do half}. When he roars, the seeds fly off and grow into **four flowers**.",
                "{+stomp the flowers}. One hit each. Get all four and he is **stunned with shame**, and stays bare. Every flower you miss {-heals him}, and his mane grows back.",
                "in **savannas**. Calm until you hit him.", "**Make a Wish**. Blow every foe near you away, and heal 3 hearts.", "Savannas");
        sprout = b.prop("dandelion_sprout", .9f, 1.1f, 1, () -> Blocks.DANDELION, true);
        b.special("make_a_wish", "If you say it out loud it still works.", List.of("Use: foes within 8 blocks are blown away", "and you heal 3 hearts. Every 30 seconds."), 600, (p, w, s) -> {
            for (LivingEntity e : foes(p, 8)) { Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1); d = d.lengthSqr() < .01 ? p.getLookAngle() : d.normalize(); harm(p, e, 3, Element.WIND); if (!Bosses.is(e)) Boss.shove(e, d.scale(1.7).add(0, .5, 0)); }
            p.heal(6); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 90, .4, .4, .4, .35); w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 40, .4, .4, .4, .4); sound(w, p, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.6f, .8f); return true;
        });
        b.material("dandelion_fluff", Rarity.UNCOMMON, "Do not sneeze.");
        b.material("sunny_pelt", Rarity.UNCOMMON, "Still warm on the side that faced south.");
        b.material("dent_de_lion", Rarity.RARE, "It means lion's tooth. Somebody had to check.");
        b.weapon("the_pride", 1.6, 950, Rarity.RARE, BossSpec.mends("dandelion"), "Comes before the fall. Usually yours.", List.of("A full hit roars: foes within 4 blocks", "hit 20% weaker for 4 seconds."), (p, w, foe, full) -> { if (!full) return; for (LivingEntity e : foes(p, 4)) give(e, MobEffects.WEAKNESS, 80, 0, p); w.sendParticles(ParticleTypes.END_ROD, foe.getX(), foe.getY() + 1, foe.getZ(), 10, .3, .4, .3, .1); });
        b.charge("dandelion_tea", "Served at noon, on the warm rock.", List.of("Use: run and dig faster for 2 minutes."), 20, (p, w, s) -> { give(p, MobEffects.SPEED, 2400, 1); give(p, MobEffects.HASTE, 2400, 1); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, 1.1f); return true; });
    }

    private static void taigas() {
        var b = BossSpec.of("hootenanny", "Hootenanny", "The Night Owlbear").level(25).body(Hootenanny::new, 2.1f, 3.9f).color(0xffc022)
            .arrives(Place.land(x -> x.is(Tags.Biomes.IS_TAIGA) || x.is(Biomes.GROVE)), "Something turned its head all the way round", "**Two yellow eyes** are looking at you from the **{way}**.")
            .codex("Half owl, half bear, all night shift. She only sees **what moves**.",
                "{+stand still when her eyes glow}. Don't walk, don't hit. {-Whoever moves is pounced on}. If nobody does, she **nods off** for 4 seconds.",
                "in **taigas and snowy groves**. Calm until you hit her.", "**Hoo's There?**. See everybody within 40 blocks through walls.", "Taigas and groves");
        b.special("hoos_there", "It's always an owl.", List.of("Use: everyone within 40 blocks glows through", "walls for 15 seconds. Every 30 seconds."), 600, (p, w, s) -> {
            for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), e -> e != p && e.isAlive() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && !e.isSpectator())) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false));
            give(p, MobEffects.NIGHT_VISION, 400, 0); sound(w, p, SoundEvents.NOTE_BLOCK_FLUTE.value(), 2, .5f); return true;
        });
        b.material("owlbear_down", Rarity.UNCOMMON, "The softest part of a very bad evening.");
        b.material("great_talon", Rarity.UNCOMMON, "Opens letters, doors and bears.");
        b.material("sleepless_eye", Rarity.RARE, "It blinks when you are not looking. You are always looking.");
        b.weapon("bear_arms", 1.05, 1050, Rarity.RARE, BossSpec.mends("hootenanny"), "A right, according to the bear.", List.of("A full hit does 6 more to a creature", "that is not after you yet."), (p, w, foe, full) -> { if (full && foe instanceof Mob m && m.getTarget() != p && !Bosses.is(foe)) { foe.damageCooldownTime = 0; harm(p, foe, 6, Element.NONE); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1, foe.getZ(), 16, .3, .4, .3, .3); } });
        b.charge("warm_milk", "With honey, and one feather.", List.of("Use: heals for 10 seconds, fills you up, and you", "feel rested: no phantoms for 3 nights."), 20, (p, w, s) -> { give(p, MobEffects.REGENERATION, 200, 1); p.getFoodData().eat(8, .8f); p.resetStat(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST)); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, .9f); return true; });
    }

    private static void groves() {
        var b = BossSpec.of("bumbershoot", "Bumbershoot", "The Lonely Parasol").level(29).body(Bumbershoot::new, 1.6f, 4.3f).color(0xff6aa8)
            .arrives(Place.land(x -> x.is(Biomes.CHERRY_GROVE) || x.is(Biomes.MEADOW) || x.is(Biomes.FLOWER_FOREST)), "Somebody forgot an umbrella", "**A parasol on one leg** is hopping about to the **{way}**.")
            .codex("He was left on a bench a hundred years ago and has been angry ever since. **Nothing gets through his front**, and {-he sends arrows and spells back}.",
                "{+get behind him}. He turns slowly, and blows in his back do 50% more. When he folds up to stab, **dodge or step aside**: he gets {+stuck in the ground}. Shots work while he floats.",
                "in **cherry groves, meadows and flower forests**. Calm until you hit him.", "**Rain Check**. Every shot near you turns round, and you float for 10 seconds.", "Cherry groves");
        b.special("rain_check", "Good for one rainy day, every day.", List.of("Use: shots within 10 blocks fly back, you float", "and take 40% less damage for 3 seconds. Every 20 seconds."), 400, (p, w, s) -> {
            for (var x : w.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, p.getBoundingBox().inflate(10), x -> x.getOwner() != p)) { x.setDeltaMovement(x.getDeltaMovement().scale(-1.2)); x.setOwner(p); x.needsSync = true; }
            give(p, MobEffects.SLOW_FALLING, 200, 0); give(p, MobEffects.RESISTANCE, 60, 1); w.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 2, p.getZ(), 50, 1.4, .6, 1.4, .1); sound(w, p, SoundEvents.SHIELD_BLOCK.value(), 1, 1.4f); return true;
        });
        b.material("oiled_paper", Rarity.UNCOMMON, "Rain hates this one trick.");
        b.material("parasol_rib", Rarity.UNCOMMON, "Bends, does not break, holds a grudge.");
        b.material("wooden_sandal", Rarity.RARE, "Just the one. There was only ever the one.");
        b.weapon("parasol_blade", 1.9, 850, Rarity.RARE, BossSpec.mends("bumbershoot"), "Looks like rain.", List.of("A full hit in the back does 5 more."), (p, w, foe, full) -> { Vec3 to = p.position().subtract(foe.position()).multiply(1, 0, 1); if (full && to.lengthSqr() > .01 && to.normalize().dot(Vec3.directionFromRotation(0, foe.getYRot())) < -.3) { foe.damageCooldownTime = 0; harm(p, foe, 5, Element.NONE); w.sendParticles(ParticleTypes.CHERRY_LEAVES, foe.getX(), foe.getY() + 1.2, foe.getZ(), 12, .3, .4, .3, .1); } });
        b.charge("petal_storm", "Spring, all at once.", List.of("Use: petals cut every foe within 8 blocks", "and slow them for 4 seconds."), 60, (p, w, s) -> {
            var all = foes(p, 8); if (all.isEmpty()) return false; for (LivingEntity e : all) { harm(p, e, 7, Element.WIND); give(e, MobEffects.SLOWNESS, 80, 1, p); }
            w.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 1.5, p.getZ(), 200, 4, 1.4, 4, .2); sound(w, p, SoundEvents.CHERRY_LEAVES_BREAK, 2, .7f); return true;
        });
    }

    private static void jungles() {
        var b = BossSpec.of("snapdragon", "Madame Snapdragon", "The Hungry Garden").level(37).body(Snapdragon::new, 2.2f, 4.4f).color(0xff5ab0)
            .arrives(Place.land(is(Tags.Biomes.IS_JUNGLE)), "The flowers are wearing lipstick", "**A flower as big as a house** is licking its lips to the **{way}**.")
            .codex("A lady, a garden and a mouth. She can't walk, but she {-eats people}: inside her you are chewed for a second and a half.",
                "{+hit her while she chews}. Three good hits, yours or a friend's, and she chokes, **spits you out** and is stunned. A **dodge** slips out too. Her bite reaches 6 blocks and her vines 5, so step in **right after a bite**.",
                "in **jungles**. Calm until you hit her.", "**Big Bite**. Take 14 damage out of whoever stands in front of you, and heal 2 hearts.", "Jungles");
        b.special("big_bite", "Chew before you swallow.", List.of("Use: bites whoever you look at, up to 5 blocks", "away, and heals you 2 hearts. Every 8 seconds."), 160, (p, w, s) -> {
            LivingEntity e = aim(p, 5); if (e == null) return false; harm(p, e, 14, Element.NONE); p.heal(4); bits(w, e.position().add(0, 1, 0), Blocks.PEONY, 30, .3); w.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + 1, e.getZ(), 14, .3, .3, .3, .2); sound(w, p, SoundEvents.EVOKER_FANGS_ATTACK, 1.6f, .7f); return true;
        });
        b.material("velvet_petal", Rarity.UNCOMMON, "Bruises easily. So did the last gardener.");
        b.material("sticky_nectar", Rarity.UNCOMMON, "Sweet, slow and full of regret.");
        b.material("madames_pearls", Rarity.RARE, "She insists they are real. Nobody argued twice.");
        b.weapon("garden_shears", 2.1, 850, Rarity.RARE, BossSpec.mends("snapdragon"), "For deadheading.", List.of("A full hit heals you half a heart."), (p, w, foe, full) -> { if (full) { p.heal(1); w.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 2.1, p.getZ(), 1, .2, .1, .2, 0); } });
        b.charge("nectar_bomb", "Free samples. Very free.", List.of("Use: throws nectar at whoever you look at, up to", "16 blocks away. Foes near it are stuck for 1.5 seconds."), 40, (p, w, s) -> {
            LivingEntity t = aim(p, 16); if (t == null) return false; for (LivingEntity e : foes(p, 22)) if (e.distanceTo(t) < 3.5) { harm(p, e, 4, Element.WATER); if (!Bosses.is(e)) give(e, MobEffects.SLOWNESS, 30, 6, p); }
            w.sendParticles(ParticleTypes.LANDING_HONEY, t.getX(), t.getY() + 1, t.getZ(), 90, 1.4, .8, 1.4, .1); sound(w, p, SoundEvents.HONEY_BLOCK_BREAK, 2, .7f); w.playSound(null, t.blockPosition(), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 2, .6f); return true;
        });
    }

    private static void mushrooms() {
        var b = BossSpec.of("morel", "Maestro Morel", "The Fungus Symphony").level(33).body(Morel::new, 1.4f, 4.4f).color(0x58ffa0)
            .arrives(Place.land(x -> x.is(Biomes.DARK_FOREST) || x.is(Biomes.MUSHROOM_FIELDS) || x.is(Biomes.PALE_GARDEN)), "Someone is tuning a tree", "**A mushroom in a tailcoat** is raising his baton to the **{way}**.")
            .codex("He conducts whatever is near, and now that is you. A drum beats **once a second**.",
                "{+hit him on the beat}. The bar turns **green** and says NOW: those hits do **50% more**, others {-40% less}. **Five in a row** and he loses count, stunned. Jump over the rings of his drum.",
                "in **dark forests, pale gardens and mushroom fields**. Calm until you hit him.", "**Earworm**. Every foe within 10 blocks has to dance for 5 seconds.", "Dark forests and mushroom fields");
        b.special("earworm", "You are humming it now. Sorry.", List.of("Use: foes within 10 blocks dance: they hop, walk", "slowly and hit 20% weaker for 5 seconds. Every 25 seconds."), 500, (p, w, s) -> {
            var all = foes(p, 10); if (all.isEmpty()) return false;
            for (LivingEntity e : all) { give(e, MobEffects.SLOWNESS, 100, 1, p); give(e, MobEffects.WEAKNESS, 100, 0, p); if (!Bosses.is(e)) Boss.shove(e, new Vec3(0, .5, 0)); w.sendParticles(ParticleTypes.NOTE, e.getX(), e.getEyeY() + .6, e.getZ(), 6, .4, .2, .4, 1); }
            for (float n : new float[]{1, 1.26f, 1.5f}) sound(w, p, SoundEvents.NOTE_BLOCK_BANJO.value(), 2, n); return true;
        });
        b.material("sheet_mushroom", Rarity.UNCOMMON, "Hums in C. Smells in B flat.");
        b.material("drumskin_cap", Rarity.UNCOMMON, "Bouncy, and a little offended.");
        b.material("first_baton", Rarity.RARE, "He never missed a beat. Until today.");
        b.weapon("tuning_fork", 1.7, 900, Rarity.RARE, BossSpec.mends("morel"), "Everything is a little flat afterwards.", List.of("Every fourth full hit rings out:", "8 damage to all foes within 4 blocks of it."), (p, w, foe, full) -> {
            if (!full) return; var kept = p.getPersistentData(); int n = kept.getIntOr("eternia_tuning", 0) + 1; kept.putInt("eternia_tuning", n % 4); sound(w, p, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, .6f + .3f * n); if (n < 4) return;
            for (LivingEntity e : foes(p, 9)) if (e.distanceTo(foe) < 4) { e.damageCooldownTime = 0; harm(p, e, 8, Element.SOUND); } w.sendParticles(ParticleTypes.NOTE, foe.getX(), foe.getEyeY(), foe.getZ(), 20, 1.4, .6, 1.4, 1); sound(w, p, SoundEvents.BELL_BLOCK, 2, 1.4f);
        });
        b.charge("mushroom_march", "Left, right, left, mushroom.", List.of("Use: hit harder and run faster", "for 45 seconds."), 20, (p, w, s) -> { give(p, MobEffects.STRENGTH, 900, 0); give(p, MobEffects.SPEED, 900, 0); sound(w, p, SoundEvents.NOTE_BLOCK_SNARE.value(), 2, 1); return true; });
    }

    /** A full set of each: {@link BossArmour}. */
    private static void wardrobe() {
        wear("hayfever", "Dressed to scare.", new BossArmour.Trick("Every 20 seconds, one hit on you", "strikes only straw.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || !ready(p, "straw", 400)) return amount; bits(w, p.position().add(0, 1, 0), Blocks.HAY_BLOCK, 40, .4); sound(w, p, SoundEvents.GRASS_BREAK, 1.6f, .7f); return 0; }
        });
        wear("hogwash", "One size fits all barons.", new BossArmour.Trick("A meal heals you 2 hearts and", "makes you hit harder for 15 seconds.") {
            @Override protected void ate(ServerPlayer p, ServerLevel w) { if (!ready(p, "feast", 200)) return; p.heal(4); give(p, MobEffects.STRENGTH, 300, 0); sound(w, p, SoundEvents.PLAYER_BURP, 1, .6f); }
        });
        wear("kermudgeon", "Comes pre-dampened.", new BossArmour.Trick("You jump three blocks high, falls", "don't hurt, and you breathe under water.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.JUMP_BOOST, 3); quiet(p, MobEffects.WATER_BREATHING, 0); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) ? 0 : amount; }
        });
        wear("prickly_pete", "Hugs are at your own risk.", new BossArmour.Trick("Whoever hits you by hand", "takes 4 damage.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.isDirect() && source.getEntity() instanceof LivingEntity e && e != p && !source.is(net.minecraft.world.damagesource.DamageTypes.THORNS) && BossItem.foe(p, e)) { var s = w.damageSources().thorns(p); e.hurtServer(w, s, 4); w.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + 1, e.getZ(), 6, .2, .3, .2, .1); } return amount; }
        });
        wear("wobbly", "Lift with your knees.", new BossArmour.Trick("You can't be knocked back, and", "take 20% less damage while you stand still.") {
            @Override protected boolean steady() { return true; }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return p.getKnownMovement().horizontalDistance() < .05 ? amount * .8f : amount; }
        });
        wear("dandelion", "Best worn facing south.", new BossArmour.Trick("Under an open sky by day, you heal", "half a heart every 3 seconds.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (p.tickCount % 60 == 0 && p.getHealth() < p.getMaxHealth() && w.isBrightOutside() && w.canSeeSky(p.blockPosition().above())) { p.heal(1); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 2, p.getZ(), 4, .3, .2, .3, .02); } }
        });
        wear("hootenanny", "For people who are up anyway.", new BossArmour.Trick("You see in the dark. Stand still for 2 seconds", "and monsters lose sight of you.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) {
                quiet(p, MobEffects.NIGHT_VISION, 0); var kept = p.getPersistentData(); int still = p.getKnownMovement().horizontalDistance() < .02 ? kept.getIntOr("eternia_still", 0) + 1 : 0; kept.putInt("eternia_still", still);
                if (still >= 4) for (Mob m : w.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24))) if (m.getTarget() == p && !Bosses.is(m) && m.distanceTo(p) > 3) { m.setTarget(null); m.getNavigation().stop(); }
            }
        });
        wear("bumbershoot", "Rain or shine, mostly rain.", new BossArmour.Trick("Shots do 40% less to you, and", "you fall slowly while you sneak.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) ? amount * .6f : amount; }
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (p.isShiftKeyDown() && !p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 12, 0, true, false)); }
        });
        wear("snapdragon", "Water twice a week. Stand back.", new BossArmour.Trick("Whoever you defeat feeds you:", "2 hearts and a good meal.") {
            @Override protected void beat(ServerPlayer p, ServerLevel w, LivingEntity foe) { p.heal(4); p.getFoodData().eat(4, .5f); w.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 2, p.getZ(), 3, .3, .2, .3, 0); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, .7f); }
        });
        wear("morel", "Tails optional, timing not.", new BossArmour.Trick("Each full hit within 2 seconds of the last", "does 4% more, up to 20%.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                if (!full) return amount; var kept = p.getPersistentData(); long now = w.getGameTime(); int n = now - kept.getLongOr("eternia_tempo_at", -100) <= 40 ? Math.min(5, kept.getIntOr("eternia_tempo", 0) + 1) : 0;
                kept.putLong("eternia_tempo_at", now); kept.putInt("eternia_tempo", n); if (n > 0) sound(w, p, SoundEvents.NOTE_BLOCK_PLING.value(), .6f, .9f + .15f * n); return amount * (1 + .04f * n);
            }
        });
    }
    static void wear(String id, String joke, BossArmour.Trick trick) { BossSpec.ALL.get(id).armour(joke, trick); }
    /** An effect that stays while something is worn and doesn't fill the screen. */
    static void quiet(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> e, int level) { p.addEffect(new MobEffectInstance(e, 260, level, true, false)); }
    /** True once in so many ticks. */
    static boolean ready(ServerPlayer p, String what, int every) { var kept = p.getPersistentData(); long now = p.level().getGameTime(); if (kept.getLongOr("eternia_wear_" + what, 0) > now) return false; kept.putLong("eternia_wear_" + what, now + every); return true; }

    // ---- small things ---------------------------------------------------------------------------------------------
    static void give(LivingEntity e, Holder<net.minecraft.world.effect.MobEffect> what, int ticks, int level) { e.addEffect(new MobEffectInstance(what, ticks, level, false, false, true)); }
    static void give(LivingEntity e, Holder<net.minecraft.world.effect.MobEffect> what, int ticks, int level, ServerPlayer by) { e.addEffect(new MobEffectInstance(what, ticks, level), by); }
    static void bits(ServerLevel w, Vec3 at, Block of, int n, double r) { w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, of.defaultBlockState()), at.x, at.y, at.z, n, r, r, r, .1); }
    static void sound(ServerLevel w, ServerPlayer p, SoundEvent s, float volume, float pitch) { w.playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, volume, pitch); }
    /** Flies toward a point, far enough to get there. */
    static void yank(LivingEntity e, Vec3 to) { Vec3 d = to.subtract(e.position()); double l = d.length(); if (l > 1.5) Boss.shove(e, d.normalize().scale(Math.min(2.2, .35 + l * .13)).add(0, .2 + l * .012, 0)); }
}
