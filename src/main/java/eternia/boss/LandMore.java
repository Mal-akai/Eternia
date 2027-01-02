package eternia.boss;

import static eternia.boss.BossItem.aim;
import static eternia.boss.BossItem.foes;
import static eternia.boss.BossItem.harm;
import static eternia.boss.LandBosses.bits;
import static eternia.boss.LandBosses.give;
import static eternia.boss.LandBosses.quiet;
import static eternia.boss.LandBosses.ready;
import static eternia.boss.LandBosses.sound;
import static eternia.boss.LandBosses.wear;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import eternia.power.Vfx;

/** The third five bosses of the land: badlands, sunflower fields, flower forests, birch woods and wet woods. */
final class LandMore {
    private LandMore() {}
    static void all() { badlands(); sunflowers(); flowers(); bridges(); wetlands(); }

    private static void badlands() {
        var b = BossSpec.of("rollo", "Rollo", "The Ball Boy").level(41).body(Rollo::new, 2.2f, 2.3f).color(0xffe06a)
            .arrives(Place.land(x -> x.is(Tags.Biomes.IS_BADLANDS)), "Something round is rolling about", "**A beetle with a headband** is warming up to the **{way}**.")
            .codex("A dung beetle who would like you to know that it is **clay**. He serves it at people, and his shell stops 40% of every blow.",
                "{+hit the ball back}, or **parry** it. He returns it faster each time. Win the rally, **two returns**, or three once he is half beaten, and it bowls him over: {+he lies on his back, stunned}. Run from his charge sideways, and don't stand {-right behind him}.",
                "in **badlands**. Calm until you hit him.", "**The Ball Is in Your Court**. Kick a ball of clay 16 blocks ahead, through everyone in the way.", "Badlands");
        LandBosses.clayBall = b.prop("clay_ball", 1.7f, 1.7f, 99, () -> Blocks.TERRACOTTA, false);
        b.special("ball_in_your_court", "New balls, please.", List.of("Use: kicks a ball 16 blocks ahead: " + (int) b.gear(11) + " damage and", "a shove to all in its way. Every 12 seconds."), 240, (p, w, s) -> {
            Vec3 d = p.getLookAngle().multiply(1, 0, 1); if (d.lengthSqr() < .01) return false; d = d.normalize(); Vec3 from = p.position().add(0, .8, 0);
            double far = w.clip(new net.minecraft.world.level.ClipContext(from, from.add(d.scale(16)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getLocation().distanceTo(from);
            for (double i = 1; i < far; i += .7) { Vec3 q = from.add(d.scale(i)); bits(w, q, Blocks.TERRACOTTA, 7, .35); }
            for (LivingEntity e : foes(p, 17)) { Vec3 to = e.position().subtract(p.position()); double along = to.dot(d); if (along > 0 && along < far + 1 && to.subtract(d.scale(along)).horizontalDistance() < 1.2 + e.getBbWidth() * .5 && Math.abs(to.y) < 2.5 && harm(p, e, (float) b.gear(11), Element.EARTH) && !Bosses.is(e)) Boss.shove(e, d.scale(1).add(0, .35, 0)); }
            sound(w, p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .6f); sound(w, p, SoundEvents.ROOTED_DIRT_BREAK, 2, .6f); return true;
        });
        b.material("polished_shell", Rarity.UNCOMMON, "Buffed daily. Mostly by rolling.");
        b.material("well_rolled_clay", Rarity.UNCOMMON, "It is clay. He checked. You didn't.");
        b.material("lucky_headband", Rarity.RARE, "Unwashed since the finals.");
        b.weapon("the_backhand", 1.7, 950, Rarity.RARE, BossSpec.mends("rollo"), "Advantage: you.", List.of("A full hit sends your foe flying", "twice as far."), (p, w, foe, full) -> { if (!full || Bosses.is(foe)) return; Boss.shove(foe, foe.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.7).add(0, .2, 0)); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1, foe.getZ(), 10, .3, .4, .3, .3); });
        b.charge("half_time_orange", "Cut in four. He ate three.", List.of("Use: heals for 8 seconds and you run", "faster for 1 minute."), 20, (p, w, s) -> { give(p, MobEffects.REGENERATION, 160, 1); give(p, MobEffects.SPEED, 1200, 0); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, 1.2f); return true; });
    }

    private static void sunflowers() {
        var b = BossSpec.of("helia", "Helia", "Her Radiance").level(49).body(Helia::new, 1.7f, 4.6f).color(0xfff08a)
            .arrives(Place.land(x -> x.is(Biomes.SUNFLOWER_PLAINS) || x.is(Biomes.PLAINS) || x.is(Biomes.FLOWER_FOREST)).when(Place.DAY), "The flowers have turned to look", "**Every sunflower** is bowing to the **{way}**.")
            .codex("A sunflower who found out that the sun can't see her, and took over its job. Every 20 seconds or so she **shines**, and nothing in the open stays unburnt.",
                "{+hide behind a hedge}. She grows three of them first, so get one **between you and her face** before the bar is full. Walls work too. {+If nobody saw her shine} she droops, stunned for 5 seconds.",
                "in **sunflower fields, plains and flower forests by day**. Calm until you hit her.", "**A Place in the Sun**. Burn whoever you look at, up to 24 blocks away.", "Sunflower fields");
        LandBosses.sunHedge = b.prop("sun_hedge", 2f, 2f, 5, () -> Blocks.AZALEA_LEAVES, false);
        b.special("place_in_the_sun", "There is only room for one.", List.of("Use: a sunbeam burns whoever you look at, up to", "24 blocks away, for " + (int) b.gear(12) + " damage. Every 10 seconds."), 200, (p, w, s) -> {
            LivingEntity e = aim(p, 24); if (e == null) return false; Vec3 from = p.getEyePosition().add(0, -.3, 0), to = e.position().add(0, e.getBbHeight() * .6, 0).subtract(from);
            SpellFx.spawn(w, from, SpellFx.BEAM, 0xffd044, .3f, 9, to, (float) to.length(), Vfx.Theme.FIRE); harm(p, e, (float) b.gear(12), Element.FIRE); e.igniteForSeconds(4); w.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY() + 1, e.getZ(), 30, .4, .6, .4, .05); sound(w, p, SoundEvents.FIRECHARGE_USE, 1.4f, 1.3f); return true;
        });
        b.material("sun_petal", Rarity.UNCOMMON, "Warm on one side, vain on both.");
        b.material("toasted_seed", Rarity.UNCOMMON, "Roasted by her own opinion of herself.");
        b.material("golden_fan", Rarity.RARE, "For cooling down after being too hot.");
        b.weapon("ray_of_sunshine", 1.7, 900, Rarity.RARE, BossSpec.mends("helia"), "You are one, aren't you.", List.of("A full hit sets your foe on fire", "for 4 seconds."), (p, w, foe, full) -> { if (!full) return; foe.igniteForSeconds(4); w.sendParticles(ParticleTypes.FLAME, foe.getX(), foe.getY() + 1, foe.getZ(), 10, .3, .4, .3, .03); });
        b.charge("sunscreen", "Factor four hundred.", List.of("Use: fire and lava can't hurt you", "for 2 minutes."), 20, (p, w, s) -> { give(p, MobEffects.FIRE_RESISTANCE, 2400, 0); sound(w, p, SoundEvents.HONEY_BLOCK_SLIDE, 1.4f, 1.3f); return true; });
    }

    private static void flowers() {
        var b = BossSpec.of("beatrix", "Queen Beatrix", "Her Buzzesty").level(45).body(Beatrix::new, 1.8f, 3.6f).color(0xfff0a0)
            .arrives(Place.land(x -> x.is(Biomes.FLOWER_FOREST) || x.is(Biomes.MEADOW) || x.is(Biomes.CHERRY_GROVE) || x.is(Biomes.BIRCH_FOREST)).when(Place.DAY), "You hear a very grand buzzing", "**A queen without a hive** is holding court to the **{way}**.")
            .codex("The largest bee there is, and the best dressed. At her word a **swarm** hunts one of you, and it {-can't be hit}.",
                "{+lead the swarm into her}. It flies straight at the one who glows, a little faster than you walk, so **run around her** until she stands in between: her own bees sting her and she is stunned. Stay off the **honey**, it makes you slow.",
                "in **flower forests, meadows, cherry groves and birch forests by day**. Calm until you hit her.", "**Bee Yourself**. Bees sting whoever you look at, and all foes around them.", "Flower forests and meadows");
        LandBosses.swarm = b.prop("royal_swarm", 1.5f, 1.6f, 99, () -> Blocks.HONEYCOMB_BLOCK, false);
        b.special("bee_yourself", "Everyone else is taken.", List.of("Use: bees sting whoever you look at, up to 20 blocks", "away, and foes near them: " + (int) b.gear(8) + " damage and poison. Every 12 seconds."), 240, (p, w, s) -> {
            LivingEntity t = aim(p, 20); if (t == null) return false;
            for (LivingEntity e : foes(p, 25)) if (e.distanceTo(t) < 4) { harm(p, e, (float) b.gear(8), Element.EARTH); give(e, MobEffects.POISON, 80, 0, p); w.sendParticles(ParticleTypes.WAX_ON, e.getX(), e.getY() + 1, e.getZ(), 24, .5, .6, .5, 2); }
            sound(w, p, SoundEvents.BEEHIVE_EXIT, 2, .8f); w.playSound(null, t.blockPosition(), SoundEvents.BEE_STING, net.minecraft.sounds.SoundSource.PLAYERS, 2, .8f); return true;
        });
        b.material("royal_fuzz", Rarity.UNCOMMON, "By appointment.");
        b.material("royal_jelly", Rarity.UNCOMMON, "Not for toast. Well. Once.");
        b.material("queens_stinger", Rarity.RARE, "She had a spare. Queens do.");
        b.weapon("the_bees_knees", 2.2, 850, Rarity.RARE, BossSpec.mends("beatrix"), "Technically it's the other end.", List.of("A full hit poisons your foe", "for 3 seconds."), (p, w, foe, full) -> { if (!full) return; give(foe, MobEffects.POISON, 60, 1, p); w.sendParticles(ParticleTypes.WAX_ON, foe.getX(), foe.getY() + 1, foe.getZ(), 6, .3, .4, .3, 1); });
        b.charge("royal_toast", "Cheers, Your Majesty.", List.of("Use: heals 4 hearts and cures", "poison, and fills you up."), 40, (p, w, s) -> { p.heal(8); p.removeEffect(MobEffects.POISON); p.getFoodData().eat(8, .8f); sound(w, p, SoundEvents.HONEY_DRINK.value(), 1, 1); return true; });
    }

    private static void bridges() {
        var b = BossSpec.of("tollbert", "Tollbert", "The Bridge Troll").level(57).body(Tollbert::new, 2.2f, 4.2f).color(0xffe08a)
            .arrives(Place.land(x -> x.is(Biomes.BIRCH_FOREST) || x.is(Biomes.OLD_GROWTH_BIRCH_FOREST) || x.is(Biomes.FOREST) || x.is(Biomes.WINDSWEPT_FOREST)), "Somebody is asking for change", "**A troll without a bridge** is charging people anyway to the **{way}**.")
            .codex("His bridge fell down with him under it. He kept the best part. Like every troll he {-heals all the time}.",
                "{+burn him}: for 12 seconds he can't heal. Fire, a **torch in your hand**, a burning sword or a fire spell all work. {+Smash the lantern} he puts down while he is near it, and the fire stuns him too. When he shouts, jump the ring, or **drop an emerald**: paid is paid.",
                "in **birch and oak forests**. Calm until you hit him.", "**Walk It Off**. Heal 6 hearts in 12 seconds.", "Birch and oak forests");
        LandBosses.lantern = b.prop("troll_lantern", 1f, 1.5f, 1, () -> Blocks.LANTERN, true);
        b.special("walk_it_off", "A troll's answer to everything.", List.of("Use: you heal 6 hearts in 12 seconds.", "Every 50 seconds."), 1000, (p, w, s) -> { give(p, MobEffects.REGENERATION, 300, 1); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 30, .5, .7, .5, 0); sound(w, p, SoundEvents.RAVAGER_CELEBRATE, 1, 1.2f); return true; });
        b.material("troll_hide", Rarity.UNCOMMON, "Grows back. Has been asked not to.");
        b.material("old_bridge_stone", Rarity.UNCOMMON, "Load-bearing, until recently.");
        b.material("toll_box", Rarity.RARE, "Three buttons, a tooth and an apology.");
        b.weapon("no_trespassing", 1.0, 1100, Rarity.RARE, BossSpec.mends("tollbert"), "It says so right on it.", List.of("A full hit pushes your foe back", "and slows it for 3 seconds."), (p, w, foe, full) -> { if (!full) return; give(foe, MobEffects.SLOWNESS, 60, 1, p); if (!Bosses.is(foe)) Boss.shove(foe, foe.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.6).add(0, .2, 0)); bits(w, foe.position().add(0, 1, 0), Blocks.OAK_PLANKS, 12, .3); });
        b.charge("lantern_toss", "Handle with care. Then don't.", List.of("Use: throws a lantern at whoever you look at, up", "to 16 blocks away: " + (int) b.gear(7) + " damage and fire all around."), 40, (p, w, s) -> {
            LivingEntity t = aim(p, 16); if (t == null) return false; for (LivingEntity e : foes(p, 22)) if (e.distanceTo(t) < 3.5) { harm(p, e, (float) b.gear(7), Element.FIRE); e.igniteForSeconds(5); }
            w.sendParticles(ParticleTypes.FLAME, t.getX(), t.getY() + .6, t.getZ(), 80, 1.4, .5, 1.4, .06); w.sendParticles(ParticleTypes.LAVA, t.getX(), t.getY() + .6, t.getZ(), 10, .8, .3, .8, 0); sound(w, p, SoundEvents.SNOWBALL_THROW, 1, .6f); w.playSound(null, t.blockPosition(), SoundEvents.GLASS_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 2, .7f); return true;
        });
    }

    private static void wetlands() {
        var b = BossSpec.of("escargoliath", "Escargoliath", "The Slow Doom").level(53).body(Escargoliath::new, 2.8f, 3.4f).color(0xc8ff9a)
            .arrives(Place.land(x -> x.is(Tags.Biomes.IS_SWAMP) || x.is(Biomes.OLD_GROWTH_PINE_TAIGA) || x.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || x.is(Biomes.OLD_GROWTH_BIRCH_FOREST)), "It will be here by Thursday", "**Something very slow** has been coming for you from the **{way}** for a week.")
            .codex("He is never in a hurry, and he **never stops**: he even bites and spits while he walks. His skin stops 30% of every blow, and the slime he leaves behind {-slows you}.",
                "{+jump and hit his eyes}, or shoot them. With **both shut** he is stunned. Hurt him enough and he pulls into his shell and {-spins at you}: nothing harms him then, so dodge. Keep moving, and keep a **clean piece of floor** behind you.",
                "in **swamps and old forests**. Calm until you hit him.", "**Slippery When Wet**. Slide away fast while foes near you stick to the floor.", "Swamps and old forests");
        b.special("slippery_when_wet", "There was a sign. He ate it.", List.of("Use: you are very fast for 6 seconds, and foes within", "8 blocks very slow for 4. Every 25 seconds."), 500, (p, w, s) -> {
            give(p, MobEffects.SPEED, 120, 3); for (LivingEntity e : foes(p, 8)) give(e, MobEffects.SLOWNESS, 80, 2, p); w.sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY() + .2, p.getZ(), 160, 3.5, .1, 3.5, .1); sound(w, p, SoundEvents.SLIME_SQUISH, 2, .6f); return true;
        });
        b.material("spiral_shell", Rarity.UNCOMMON, "Hold it to your ear: someone is complaining.");
        b.material("doom_slime", Rarity.UNCOMMON, "Arrives eventually. Leaves never.");
        b.material("eye_on_a_stalk", Rarity.RARE, "It keeps an eye out. Itself.");
        b.weapon("shell_shock", 1.1, 1100, Rarity.RARE, BossSpec.mends("escargoliath"), "It hurts on Thursday.", List.of("A full hit slows your foe more each time,", "up to three times."), (p, w, foe, full) -> { if (!full) return; var had = foe.getEffect(MobEffects.SLOWNESS); give(foe, MobEffects.SLOWNESS, 80, had == null ? 0 : Math.min(2, had.getAmplifier() + 1), p); w.sendParticles(ParticleTypes.ITEM_SLIME, foe.getX(), foe.getY() + .6, foe.getZ(), 14, .3, .4, .3, .1); });
        b.charge("garlic_butter", "He would rather not talk about it.", List.of("Use: fills you up completely and you", "take 20% less damage for 30 seconds."), 20, (p, w, s) -> { p.getFoodData().eat(20, .8f); give(p, MobEffects.RESISTANCE, 600, 0); sound(w, p, SoundEvents.GENERIC_EAT.value(), 1, .8f); return true; });
    }

    static void wardrobe() {
        wear("rollo", "Aerodynamic, if you curl up.", new BossArmour.Trick("Hits from behind do", "50% less to you.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { Vec3 at = source.getSourcePosition(); if (at == null) return amount; Vec3 to = at.subtract(p.position()).multiply(1, 0, 1); return to.lengthSqr() > .01 && to.normalize().dot(Vec3.directionFromRotation(0, p.getYRot())) < -.2 ? amount * .5f : amount; }
        });
        wear("helia", "Do look directly at her.", new BossArmour.Trick("Whoever hits you by hand burns for", "4 seconds. Fire does 50% less to you.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.isDirect() && source.getEntity() instanceof LivingEntity e && BossItem.foe(p, e)) e.igniteForSeconds(4); return source.is(DamageTypeTags.IS_FIRE) ? amount * .5f : amount; }
        });
        wear("beatrix", "Fit for a queen. Bring an attendant.", new BossArmour.Trick("You and your friends within 12 blocks", "run and dig faster.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.SPEED, 0); quiet(p, MobEffects.HASTE, 0); for (ServerPlayer q : w.players()) if (q != p && q.distanceTo(p) < 12 && !BossItem.foe(p, q)) { q.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SPEED, 40, 0, true, false)); q.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.HASTE, 40, 0, true, false)); } }
        });
        wear("tollbert", "Some assembly required. By a river.", new BossArmour.Trick("Below half your hearts you heal half a", "heart every second, unless you burn.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (!p.isOnFire() && p.getHealth() < p.getMaxHealth() * .5f && ready(p, "troll", 20)) { p.heal(1); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 3, .4, .5, .4, 0); } }
        });
        wear("escargoliath", "Fashionably late.", new BossArmour.Trick("Nothing slows you, and whoever hits", "you by hand is slowed for 3 seconds.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { p.removeEffect(MobEffects.SLOWNESS); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.isDirect() && source.getEntity() instanceof LivingEntity e && BossItem.foe(p, e)) give(e, MobEffects.SLOWNESS, 60, 1, p); return amount; }
        });
    }
}
