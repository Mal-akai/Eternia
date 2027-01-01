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

/** The bosses of the surface of the land, fields, forests, swamps, deserts and mountains. Each one is made here as a {@link BossSpec}; its fight is a class of its own. */
final class LandBosses {
    private LandBosses() {}
    private static Predicate<Holder<Biome>> is(net.minecraft.tags.TagKey<Biome> tag) { return b -> b.is(tag); }

    static BossSpec.PropType strawMan, truffle;

    /** Called before the registries close. */
    static void all() { fields(); forests(); swamps(); deserts(); mountains(); }

    private static void fields() {
        var b = BossSpec.of("hayfever", "Hayfever", "The Scarecrow King").body(Hayfever::new, 1.5f, 3.6f).color(0xffc94f)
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
        b.weapon("royal_hayfork", 15, 1.6, 900, Rarity.RARE, BossSpec.mends("hayfever"), "For pointing at things that should leave.", List.of("A full hit sets the crows on your foe:", "it hits 20% weaker for 4 seconds."), (p, w, foe, full) -> {
            if (!full) return; give(foe, MobEffects.WEAKNESS, 80, 0, p); w.sendParticles(ParticleTypes.SQUID_INK, foe.getX(), foe.getEyeY() + .4, foe.getZ(), 6, .4, .3, .4, .02);
        });
        b.charge("crow_call", "It only knows one word, and it is rude.", List.of("Use: crows peck every foe within 10 blocks:", "a little damage, slow and weak for 6 seconds."), 60, (p, w, s) -> {
            var all = foes(p, 10); if (all.isEmpty()) return false; sound(w, p, SoundEvents.PARROT_IMITATE_PHANTOM, 2, .6f);
            for (LivingEntity e : all) { harm(p, e, 5, Element.WIND); give(e, MobEffects.SLOWNESS, 120, 1, p); give(e, MobEffects.WEAKNESS, 120, 0, p); w.sendParticles(ParticleTypes.SQUID_INK, e.getX(), e.getEyeY() + .5, e.getZ(), 14, .5, .5, .5, .05); }
            return true;
        });
    }

    private static void forests() {
        var b = BossSpec.of("hogwash", "Hogwash", "The Truffle Baron").body(Hogwash::new, 2.1f, 2.4f).color(0xffb050)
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
        b.weapon("tusk_cleaver", 20, 1, 1000, Rarity.RARE, BossSpec.mends("hogwash"), "Table manners, the short version.", List.of("A full hit throws your foe into the air."), (p, w, foe, full) -> { if (full && !Bosses.is(foe)) Boss.shove(foe, new Vec3(0, .55, 0)); });
        b.charge("truffle_stew", "The secret ingredient is that he is not invited.", List.of("Use: eat it. 4 hearts at once, and", "4 extra hearts for a minute."), 40, (p, w, s) -> { p.heal(8); p.getFoodData().eat(10, .8f); give(p, MobEffects.ABSORPTION, 1200, 1); sound(w, p, SoundEvents.PLAYER_BURP, 1, .8f); return true; });
    }

    private static void swamps() {
        var b = BossSpec.of("kermudgeon", "Kermudgeon", "The Grump of the Bog").body(Kermudgeon::new, 2.5f, 2.3f).color(0xff7ab0)
            .arrives(Place.land(is(Tags.Biomes.IS_SWAMP)), "Somebody woke the swamp up", "A **deep, annoyed croak** comes from the **{way}**.")
            .codex("A toad so old that a pond grew on him. Everything annoys him: hits, noise, you. The yellow bar is his **Grumpiness**: {-at 100% he throws a tantrum}, five jumps in a row.",
                "{+parry his tongue}. Raise a sword just before it hits and it ends in a **knot**: he is stunned and calms down. **Jump** over the ring when he lands, and walk out of his **gas**.",
                "in **swamps**. Calm until you hit him.",
                "**Frog in My Throat**. A tongue of your own: pull a foe to you, or yourself to a wall.", "Swamps");
        b.special("frog_in_my_throat", "Everyone will ask if you are all right.", List.of("Use: a tongue 18 blocks long. It pulls a foe to you,", "or you to the block you look at. Every 5 seconds."), 100, (p, w, s) -> {
            LivingEntity e = aim(p, 18); Vec3 mouth = p.getEyePosition().add(0, -.25, 0), end;
            if (e != null) { end = e.getEyePosition(); if (Bosses.is(e) || e.getBbWidth() > 2) yank(p, e.position()); else { yank(e, p.position()); harm(p, e, 4, Element.WATER); } }
            else { var hit = w.clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(18)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); if (hit.getType() == HitResult.Type.MISS) return false; end = hit.getLocation(); yank(p, end); p.resetFallDistance(); }
            SpellFx.spawn(w, mouth, SpellFx.BEAM, 0xee84a0, .16f, 8, end.subtract(mouth), (float) end.distanceTo(mouth)); sound(w, p, SoundEvents.FROG_TONGUE, 2, .7f); return true;
        });
        b.material("bog_hide", Rarity.UNCOMMON, "Never quite dry. Never quite sorry.");
        b.material("sticky_tongue", Rarity.UNCOMMON, "Put it down. You can't, can you?");
        b.material("grump_pearl", Rarity.RARE, "Two hundred years of bad mood, pressed.");
        b.weapon("tongue_lash", 13, 2, 850, Rarity.RARE, BossSpec.mends("kermudgeon"), "An argument you can win from over there.", List.of("A full hit sticks: your foe is", "much slower for 2 seconds."), (p, w, foe, full) -> { if (full) give(foe, MobEffects.SLOWNESS, 40, 2, p); });
        b.charge("leap_cream", "Apply to knees. Do not apply to soup.", List.of("Use: jump 3 blocks high and fall", "without harm for 90 seconds."), 20, (p, w, s) -> { give(p, MobEffects.JUMP_BOOST, 1800, 2); give(p, MobEffects.SLOW_FALLING, 1800, 0); sound(w, p, SoundEvents.SLIME_SQUISH, 1, 1.4f); return true; });
    }

    private static void deserts() {
        var b = BossSpec.of("prickly_pete", "Prickly Pete", "The Desert Gunslinger").body(PricklyPete::new, 1.5f, 3.9f).color(0xff4a6a)
            .arrives(Place.land(x -> x.is(Biomes.DESERT) || x.is(Tags.Biomes.IS_BADLANDS)), "This desert isn't big enough", "**A cactus with a hat** is waiting for you to the **{way}**.")
            .codex("A cactus who challenges people to **duels**. While his **spines** are out, {-hitting him up close hurts you} and does 60% less.",
                "{+be patient}. He shoots all his spines at once: stand **between the lines**. Then his **flowers open**, and he is bare for 6 seconds. In a duel, stand still and {+dodge when he says DRAW}: miss you and he is stunned. {-Hit him before that and he shoots at once}.",
                "in **deserts and badlands**. Calm until you hit him.",
                "**High Noon**. Shoot whoever you look at, up to 24 blocks away.", "Deserts and badlands");
        b.special("high_noon", "You have until the count of three. He can't count.", List.of("Use: shoot a spine at whoever you look at,", "up to 24 blocks away. Every 8 seconds."), 160, (p, w, s) -> {
            LivingEntity e = aim(p, 24); if (e == null) return false; Vec3 from = p.getEyePosition().add(0, -.3, 0), to = e.getBoundingBox().getCenter();
            harm(p, e, 16, Element.NONE); SpellFx.spawn(w, from, SpellFx.BEAM, 0xffe88a, .12f, 6, to.subtract(from), (float) to.distanceTo(from)); w.sendParticles(ParticleTypes.CRIT, to.x, to.y, to.z, 16, .2, .2, .2, .3); sound(w, p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.6f, .7f); return true;
        });
        b.material("iron_spine", Rarity.UNCOMMON, "He calls it a toothpick.");
        b.material("desert_bloom", Rarity.UNCOMMON, "Opens once a year, or when he is out of bullets.");
        b.material("cactus_heart", Rarity.RARE, "Soft in the middle, like all of them.");
        b.weapon("spine_saber", 14, 1.75, 900, Rarity.RARE, BossSpec.mends("prickly_pete"), "Mostly point.", List.of("A full hit leaves spines in the wound:", "poison for 4 seconds."), (p, w, foe, full) -> { if (full) give(foe, MobEffects.POISON, 80, 1, p); });
        b.charge("bloom_water", "Tastes like a garden, including the garden.", List.of("Use: ends every harmful effect on you", "and heals you for 10 seconds."), 20, (p, w, s) -> {
            for (var x : List.copyOf(p.getActiveEffects())) if (x.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(x.getEffect());
            p.clearFire(); give(p, MobEffects.REGENERATION, 200, 1); sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, 1.2f); return true;
        });
    }

    private static void mountains() {
        var b = BossSpec.of("wobbly", "Old Wobbly", "The Tower of Stones").body(Wobbly::new, 2f, 4.4f).color(0x58ffd0)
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
        b.weapon("cairn_hammer", 22, .9, 1200, Rarity.RARE, BossSpec.mends("wobbly"), "Five stones in a trench coat.", List.of("A full hit shakes the ground: others within", "3 blocks of your foe are hurt too."), (p, w, foe, full) -> {
            if (!full) return; for (LivingEntity e : foes(p, 8)) if (e != foe && e.distanceTo(foe) < 3) harm(p, e, 6, Element.EARTH); bits(w, foe.position().add(0, .2, 0), Blocks.STONE, 30, 1); sound(w, p, SoundEvents.MACE_SMASH_GROUND, .8f, .9f);
        });
        b.charge("stone_soup", "It really does only need the stone.", List.of("Use: eat it. 40% less damage", "for 30 seconds."), 40, (p, w, s) -> { give(p, MobEffects.RESISTANCE, 600, 1); p.getFoodData().eat(6, .6f); sound(w, p, SoundEvents.STONE_PLACE, 1, .6f); return true; });
    }

    // ---- small things ---------------------------------------------------------------------------------------------
    static void give(LivingEntity e, Holder<net.minecraft.world.effect.MobEffect> what, int ticks, int level) { e.addEffect(new MobEffectInstance(what, ticks, level, false, false, true)); }
    static void give(LivingEntity e, Holder<net.minecraft.world.effect.MobEffect> what, int ticks, int level, ServerPlayer by) { e.addEffect(new MobEffectInstance(what, ticks, level), by); }
    static void bits(ServerLevel w, Vec3 at, Block of, int n, double r) { w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, of.defaultBlockState()), at.x, at.y, at.z, n, r, r, r, .1); }
    private static void sound(ServerLevel w, ServerPlayer p, SoundEvent s, float volume, float pitch) { w.playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, volume, pitch); }
    /** Flies toward a point, far enough to get there. */
    static void yank(LivingEntity e, Vec3 to) { Vec3 d = to.subtract(e.position()); double l = d.length(); if (l > 1.5) Boss.shove(e, d.normalize().scale(Math.min(2.2, .35 + l * .13)).add(0, .2 + l * .012, 0)); }
}
