package eternia.boss;

import static eternia.boss.SeaGear.*;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** Armour made from the bosses of water and ice: what a full set of each does. */
final class SeaArmour {
    private SeaArmour() {}
    /** The shares the tricks work with; the texts below say the same. */
    static final float GULPED = .5f, THIRD = 1.3f, AMBUSH = 1.4f, AXE = 1.15f, DARK = 1.15f, TUCKED = .6f, CHARGE = 1.25f, DANCE = .8f;
    static final int GULP = 240, LURK = 60, INK = 1200, BACK = 6000, PUMPS = 5; static final double SHOCK = 4, POP = 8;

    private static void wear(String id, String joke, BossArmour.Trick trick) { BossSpec.ALL.get(id).armour(joke, trick); }
    private static void quiet(ServerPlayer p, Holder<MobEffect> e, int ticks, int level) { p.addEffect(new MobEffectInstance(e, ticks, level, true, false)); }
    private static boolean ready(ServerPlayer p, String what, int every) { var kept = p.getPersistentData(); long now = p.level().getGameTime(); if (kept.getLongOr("eternia_wear_" + what, 0) > now) return false; kept.putLong("eternia_wear_" + what, now + every); return true; }
    /** One more each time, back to none after so many ticks without. */
    private static int count(ServerPlayer p, String what, int within) { var kept = p.getPersistentData(); long now = p.level().getGameTime(); int n = now - kept.getLongOr("eternia_wear_" + what + "_at", -9999) <= within ? kept.getIntOr("eternia_wear_" + what, 0) + 1 : 1; kept.putLong("eternia_wear_" + what + "_at", now); kept.putInt("eternia_wear_" + what, n); return n; }
    private static void forget(ServerPlayer p, String what) { p.getPersistentData().putInt("eternia_wear_" + what, 0); }
    private static LivingEntity striker(ServerPlayer p, DamageSource s) { return s.isDirect() && s.getEntity() instanceof LivingEntity e && e != p ? e : null; }

    static void all() {
        wear("gulpepper", "One size swallows all.", new BossArmour.Trick("Every 12 seconds it swallows a blow:", "half of it is gone and heals you instead.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) {
                if (s.getEntity() == null || !ready(p, "gulp", GULP)) return amount; p.heal(amount * GULPED); sound(p, p.position(), SoundEvents.GENERIC_DRINK.value(), 1.4f, .5f); return amount * (1 - GULPED);
            }
        });
        wear("voltaire", "Do not wear near toast.", new BossArmour.Trick("While you are wet, each full hit", "jumps to 2 more foes for 4 damage.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                if (!full || !p.isInWaterOrRain()) return amount; int n = 0; Vec3 from = middle(foe);
                for (LivingEntity e : foes(p, from, 6)) { if (e == foe || n++ >= 2) continue; Vec3 to = middle(e); for (int i = 1; i < 9; i++) { Vec3 q = from.lerp(to, i / 9.0); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y, q.z, 2, .08, .08, .08, 0); } later(p, () -> SeaGear.hurt(p, e, SHOCK, Element.LIGHTNING)); }
                return amount;
            }
        });
        wear("southpaw", "Undefeated. Unwashed.", new BossArmour.Trick("Every third full hit in a row", "does 30% more and sends them flying.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                if (!full || count(p, "punch", 60) < 3) return amount; forget(p, "punch"); sound(p, foe.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.4f, .6f);
                later(p, () -> Boss.shove(foe, foe.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .35, 0))); return amount * THIRD;
            }
        });
        wear("brrtha", "Hand-knitted. Hoof-knitted.", new BossArmour.Trick("Whoever strikes you by hand", "can hardly move for 2 seconds.", "Snow and cold never freeze you.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) {
                if (s.is(DamageTypeTags.IS_FREEZING)) return 0; if (striker(p, s) instanceof LivingEntity e) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2), p); w.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY(.6), e.getZ(), 14, .3, .4, .3, .02); } return amount;
            }
            @Override protected void worn(ServerPlayer p, ServerLevel w) { p.setTicksFrozen(0); }
        });
        wear("finn", "They never see it coming. They see a fin.", new BossArmour.Trick("After 3 seconds without a fight", "your next full hit does 40% more.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { boolean calm = count(p, "lurk", LURK) == 1; if (!full || !calm) return amount; sound(p, foe.position(), SoundEvents.TRIDENT_HIT, 1.2f, .7f); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY(.6), foe.getZ(), 24, .3, .4, .3, .5); return amount * AMBUSH; }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { if (s.getEntity() != null) count(p, "lurk", LURK); return amount; }
        });
        wear("waddlesworth", "You may now waddle.", new BossArmour.Trick("Swim like a penguin", "and breathe under water.", "Fast on snow and ice.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) {
                if (p.isInWater()) { quiet(p, MobEffects.DOLPHINS_GRACE, 30, 0); quiet(p, MobEffects.WATER_BREATHING, 60, 0); }
                var below = w.getBlockState(p.getBlockPosBelowThatAffectsMyMovement()); if (below.is(net.minecraft.tags.BlockTags.ICE) || below.is(net.minecraft.tags.BlockTags.SNOW)) quiet(p, MobEffects.SPEED, 25, 1);
            }
        });
        wear("octavian", "When in doubt, leave in a cloud.", new BossArmour.Trick("Below 30% health you vanish in ink:", "foes within 6 blocks are blind,", "you are unseen for 4 seconds.", "Ready again after a minute.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) {
                if (p.getHealth() > p.getMaxHealth() * .3f || !ready(p, "ink", INK)) return; Vec3 at = middle(p); w.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, 90, 1.2, .8, 1.2, .1); sound(p, at, SoundEvents.SQUID_SQUIRT, 2, .7f);
                quiet(p, MobEffects.INVISIBILITY, 80, 0); quiet(p, MobEffects.SPEED, 80, 1);
                for (LivingEntity e : foes(p, at, 6)) { e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), p); if (e instanceof net.minecraft.world.entity.Mob m && !(m instanceof Boss)) m.setTarget(null); }
            }
        });
        wear("chip", "Safety first. Gnawing second.", new BossArmour.Trick("You dig and chop much faster.", "Axes do 15% more.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.HASTE, 30, 1); }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return p.getMainHandItem().is(ItemTags.AXES) ? amount * AXE : amount; }
        });
        wear("meltdown", "Some assembly required.", new BossArmour.Trick("A deadly blow only takes you apart:", "you are back with 3 hearts.", "Ready again after 5 minutes.") {
            @Override protected boolean saves(ServerPlayer p, ServerLevel w) {
                if (!ready(p, "apart", BACK)) return false; Vec3 at = middle(p); w.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y, at.z, 80, .5, .7, .5, .2); w.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 60, .7, .8, .7, .1);
                sound(p, at, SoundEvents.SNOW_BREAK, 2, .6f); sound(p, at, SoundEvents.PLAYER_HURT_FREEZE, 1, 1.4f); p.setHealth(Math.min(6, p.getMaxHealth())); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, 4, false, false)); say(p, "You came **apart**. Ready again in **5 minutes**."); return true;
            }
        });
        wear("nightcap", "Five more minutes.", new BossArmour.Trick("You see in the dark.", "In the dark your hits do 15% more", "and foes you hit glow.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.NIGHT_VISION, 260, 0); }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (w.getMaxLocalRawBrightness(p.blockPosition()) > 7) return amount; foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0), p); return amount * DARK; }
        });
        wear("buster", "Breathe in. Keep breathing in.", new BossArmour.Trick("Every blow pumps you up.", "The fifth within 15 seconds bursts:", "8 damage to foes within 4 blocks.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) {
                if (s.getEntity() == null) return amount; int n = count(p, "pump", 300); sound(p, p.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1, .6f + n * .12f); if (n < PUMPS) return amount; forget(p, "pump");
                later(p, () -> { Vec3 at = middle(p); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, .6, .4, .6, 0); w.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 70, .4, .4, .4, 1); sound(p, at, SoundEvents.PUFFER_FISH_BLOW_OUT, 2, .8f); for (LivingEntity e : foes(p, at, 4)) if (SeaGear.hurt(p, e, POP, Element.WATER)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.8).add(0, .3, 0)); }); return amount;
            }
        });
        wear("atoll", "Nobody home.", new BossArmour.Trick("Sneak to tuck into your shell:", "every blow does 40% less", "and nothing knocks you back.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { if (!p.isShiftKeyDown()) return amount; sound(p, p.position(), SoundEvents.SHIELD_BLOCK.value(), 1, .6f); return amount * TUCKED; }
            @Override protected boolean steady(ServerPlayer p) { return p.isShiftKeyDown(); }
        });
        wear("tuskwell", "Most of a knight.", new BossArmour.Trick("Hits while you sprint do 25% more.", "Nothing knocks you back while you sprint.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return p.isSprinting() ? amount * CHARGE : amount; }
            @Override protected boolean steady(ServerPlayer p) { return p.isSprinting(); }
        });
        wear("thermidor", "If you can't stand the heat, you are not wearing this.", new BossArmour.Trick("Fire and lava can't hurt you.", "Your full hits set foes on fire.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { return s.is(DamageTypeTags.IS_FIRE) ? 0 : amount; }
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.FIRE_RESISTANCE, 30, 0); }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (full) foe.igniteForSeconds(4); return amount; }
        });
        wear("plie", "Chin up. Toes out. Run.", new BossArmour.Trick("You are faster and falls don't hurt.", "While you sprint, blows do 20% less.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.SPEED, 25, 0); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { return s.is(DamageTypeTags.IS_FALL) ? 0 : p.isSprinting() ? amount * DANCE : amount; }
        });
        wear("beamer", "The light is on. You are home.", new BossArmour.Trick("Every 10 seconds, whoever strikes you by hand", "is dazzled: " + n("beamer", 4) + " damage, blind for 3 seconds.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { if (!(striker(p, s) instanceof LivingEntity e) || !ready(p, "dazzle", 200)) return amount; eternia.vfx.SpellFx.spawn(w, p.getEyePosition().add(0, .6, 0), eternia.vfx.SpellFx.FLASH, 0xffe488, 3, 10, null, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.4f, 1.8f); e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), p); later(p, () -> SeaGear.hurt(p, e, n("beamer", 4), Element.LIGHT)); return amount; }
        });
        wear("aurora", "They take turns. They were asked to.", new BossArmour.Trick("Full hits take turns:", "green heals you by 2 hearts,", "purple does " + n("aurora", 3) + " more damage.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (!full) return amount; boolean green = count(p, "turns", 1200) % 2 == 1; w.sendParticles(green ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.WITCH, foe.getX(), foe.getY(.6), foe.getZ(), 14, .4, .5, .4, .02); if (green) p.heal(4); return green ? amount : amount + n("aurora", 3); }
        });
        wear("woolworth", "It has never been washed. It remembers.", new BossArmour.Trick("Below half health", "blows do 30% less", "and foes within 6 blocks are slow.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { p.setTicksFrozen(0); if (p.getHealth() > p.getMaxHealth() * .5f) return; w.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1, p.getZ(), 16, 2.5, .8, 2.5, .03); for (LivingEntity e : foes(p, p.position(), 6)) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1), p); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { return p.getHealth() <= p.getMaxHealth() * .5f ? amount * .7f : amount; }
        });
        wear("jormungarry", "Goes all the way round.", new BossArmour.Trick("Every fourth full hit in a row", "a ring of water does " + n("jormungarry", 5) + " damage", "to everybody within 4 blocks of you.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (!full || count(p, "ring", 80) < 4) return amount; forget(p, "ring"); later(p, () -> { sound(p, p.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4f, .8f); for (int i = 0; i < 28; i++) { double a = i * .2244; w.sendParticles(ParticleTypes.SPLASH, p.getX() + Math.cos(a) * 3.4, p.getY() + .8, p.getZ() + Math.sin(a) * 3.4, 4, .1, .3, .1, .1); } for (LivingEntity e : foes(p, p.position().add(0, 1, 0), 4)) { e.damageCooldownTime = 0; SeaGear.hurt(p, e, n("jormungarry", 5), Element.WATER); } }); return amount; }
        });
        wear("kraig", "More hands make light work.", new BossArmour.Trick("Every 8 seconds, whoever strikes you by hand", "is held for 1.5 seconds.", "You do 20% more to foes who can hardly move.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { if (striker(p, s) instanceof LivingEntity e && ready(p, "hands", 160)) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 5), p); w.sendParticles(ParticleTypes.SQUID_INK, e.getX(), e.getY(.4), e.getZ(), 30, .5, .5, .5, .03); sound(p, e.position(), SoundEvents.SLIME_ATTACK, 1.6f, .6f); } return amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return foe.hasEffect(MobEffects.SLOWNESS) ? amount * 1.2f : amount; }
        });
        wear("crocodial", "Made to measure. He did the measuring.", new BossArmour.Trick("Every twelfth full hit", "strikes twelve:", "it does 150% more.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (!full) return amount; int c = count(p, "clock", 1200); if (c == 11) sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, .8f); if (c < 12) return amount; forget(p, "clock"); sound(p, foe.position(), SoundEvents.BELL_BLOCK, 2, 1.2f); w.sendParticles(ParticleTypes.REVERSE_PORTAL, foe.getX(), foe.getY(.6), foe.getZ(), 60, .4, .5, .4, .1); return amount * 2.5f; }
        });
        wear("mothership", "Dry clean only. In the dark.", new BossArmour.Trick("You leap higher and falls don't hurt.", "While you are in the air", "your full hits do 25% more.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.JUMP_BOOST, 25, 1); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { return s.is(DamageTypeTags.IS_FALL) ? 0 : amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (!full || p.onGround()) return amount; w.sendParticles(ParticleTypes.SNOWFLAKE, foe.getX(), foe.getY(.6), foe.getZ(), 20, .4, .4, .4, .05); return amount * 1.25f; }
        });
        wear("unsinkable", "She went down twice. You will not.", new BossArmour.Trick("Every third blow you take", "your guns fire: " + n("unsinkable", 5) + " damage", "to foes within 5 blocks.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { if (s.getEntity() == null || count(p, "guns", 200) < 3) return amount; forget(p, "guns"); later(p, () -> { sound(p, p.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 1); for (int i = 0; i < 8; i++) { double a = i * .785; w.sendParticles(ParticleTypes.EXPLOSION, p.getX() + Math.cos(a) * 3, p.getY() + 1, p.getZ() + Math.sin(a) * 3, 1, .2, .2, .2, 0); } for (LivingEntity e : foes(p, p.position().add(0, 1, 0), 5)) { e.damageCooldownTime = 0; SeaGear.hurt(p, e, n("unsinkable", 5), Element.FIRE); } }); return amount; }
        });
        wear("proteus", "One size fits whatever you are.", new BossArmour.Trick("It changes every 10 seconds:", "Crab: blows do 30% less. Shark: full hits", "do 25% more. Eel: they do " + n("proteus", 3) + " more damage.") {
            private int shape(ServerPlayer p) { return p.tickCount / 200 % 3; }
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.WATER_BREATHING, 25, 0); int n = shape(p); w.sendParticles(n == 0 ? ParticleTypes.BUBBLE_POP : n == 1 ? ParticleTypes.SPLASH : ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 5, .4, .6, .4, .02); if (p.tickCount % 200 < 10) say(p, List.of("**Crab**: blows do 30% less", "**Shark**: full hits do 25% more", "**Eel**: full hits crackle").get(n)); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource s, float amount) { return shape(p) == 0 ? amount * .7f : amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return !full || shape(p) == 0 ? amount : shape(p) == 1 ? amount * 1.25f : amount + n("proteus", 3); }
        });
    }
    private static int n(String boss, double harm) { return (int) SeaFinds.harm(boss, harm); }
    /** After the blow that set it off is over, so the two don't count as one. */
    private static void later(ServerPlayer p, Runnable what) { go(p, k -> { if (k < 2) return true; what.run(); return false; }); }
}
