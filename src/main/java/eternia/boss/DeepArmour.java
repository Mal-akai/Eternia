package eternia.boss;

import eternia.power.Element;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.phys.Vec3;

/** What a full set of armour from each boss of the deep does: {@link BossArmour}. PROVISIONAL BALANCE. */
final class DeepArmour {
    private DeepArmour() {}

    static void all() {
        wear("motherlode", "Dig in.", new BossArmour.Trick("You dig 40% faster, and", "explosions do half as much to you.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.HASTE, 1); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return source.is(DamageTypeTags.IS_EXPLOSION) ? amount * .5f : amount; }
        });
        wear("peekaboo", "Don't blink. Seriously, don't.", new BossArmour.Trick("Your full hits do 20% more to", "whoever isn't looking at you.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                if (!full || sees(foe, p.position())) return amount;
                w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getEyeY(), foe.getZ(), 8, .3, .3, .3, .1); return amount * 1.2f;
            }
        });
        wear("hothead", "Warm, and getting warmer.", new BossArmour.Trick("Fire can't hurt you. Every fifth hit you take boils over:", "6 damage to foes within 4 blocks.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.FIRE_RESISTANCE, 0); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
                if (source.is(DamageTypeTags.IS_FIRE)) return 0;
                if (source.getEntity() == null || source.getEntity() == p) return amount;
                int n = p.getPersistentData().getIntOr("eternia_wear_heat", 0) + 1; p.getPersistentData().putInt("eternia_wear_heat", n % 5); if (n < 5) return amount;
                w.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 24, .6, .4, .6, 0); w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + .6, p.getZ(), 50, 1.6, .3, 1.6, .05); DeepGear.sound(w, p, SoundEvents.BLAZE_SHOOT, 1.5f, .6f);
                DeepGear.during(1, () -> true, () -> { for (LivingEntity e : BossItem.foes(p, 4)) BossItem.harm(p, e, 6, Element.FIRE); }); return amount;
            }
        });
        wear("loan_shark", "Everything in it is somebody else's.", new BossArmour.Trick("Pay it back with interest: within 5 seconds of a hit on you,", "your next full hit does half of that hit more, 8 at most.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() instanceof LivingEntity e && e != p) { var kept = p.getPersistentData(); kept.putFloat("eternia_wear_due", Math.min(8, amount * .5f)); kept.putLong("eternia_wear_due_at", w.getGameTime()); } return amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                var kept = p.getPersistentData(); float due = kept.getFloatOr("eternia_wear_due", 0); if (!full || due <= 0) return amount;
                kept.remove("eternia_wear_due"); if (Math.abs(w.getGameTime() - kept.getLongOr("eternia_wear_due_at", -1000)) > 100) return amount;
                w.sendParticles(ParticleTypes.WAX_ON, foe.getX(), foe.getY() + 1, foe.getZ(), 10, .3, .4, .3, 1); DeepGear.sound(w, p, SoundEvents.CHAIN_HIT, 1.2f, 1.5f); return amount + due;
            }
        });
        wear("deja_vu", "You have worn this before.", new BossArmour.Trick("Every 10 seconds, a full hit", "lands a second time, half as hard.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                if (!full || !ready(p, "again", 200)) return amount;
                DeepGear.during(12, () -> true, () -> { if (!foe.isAlive() || foe.level() != p.level() || !p.isAlive()) return; boolean[] hit = new boolean[1]; eternia.progress.Might.exact(() -> hit[0] = DeepGear.extra(p, w, foe, amount * .5, null)); if (hit[0]) { w.sendParticles(ParticleTypes.REVERSE_PORTAL, foe.getX(), foe.getY() + 1, foe.getZ(), 24, .3, .5, .3, .05); DeepGear.sound(w, foe, SoundEvents.PLAYER_ATTACK_STRONG, 1, .6f); } });
                return amount;
            }
        });
        wear("second_opinion", "Both halves disagree on the size.", new BossArmour.Trick("It changes its mind every 10 seconds. Red: your hits do 15% more.", "Teal: hits on you do 15% less.") {
            boolean red(ServerLevel w) { return w.getGameTime() / 200 % 2 == 0; }
            @Override protected void worn(ServerPlayer p, ServerLevel w) {
                int mood = red(w) ? 1 : 2; if (p.getPersistentData().getIntOr("eternia_wear_mood", 0) == mood) return; p.getPersistentData().putInt("eternia_wear_mood", mood);
                w.sendParticles(mood == 1 ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.WARPED_SPORE, p.getX(), p.getY() + 1, p.getZ(), 30, .4, .6, .4, 0); DeepGear.sound(w, p, SoundEvents.PIGLIN_BRUTE_AMBIENT, .35f, mood == 1 ? .8f : 1.4f);
            }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return red(w) ? amount * 1.15f : amount; }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return red(w) ? amount : amount * .85f; }
        });
        wear("soul_mate", "Something borrowed, and never returned.", new BossArmour.Trick("With a friend or pet within 10 blocks, hits on you", "do 15% less. All alone, your hits do 10% more.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return company(p, w, foe) ? amount : amount * 1.1f; }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return company(p, w, source.getEntity()) ? amount * .85f : amount; }
        });
        wear("florence", "Wash hands before wearing.", new BossArmour.Trick("Poison and withering can't touch you. After 6 seconds", "without a hit, you heal half a heart a second.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) {
                p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.WITHER); if (w.getGameTime() - p.getPersistentData().getLongOr("eternia_wear_hit", -1000) < 120 || p.getHealth() >= p.getMaxHealth() || !ready(p, "nurse", 20)) return;
                p.heal(1); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 4, .4, .5, .4, 0);
            }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { p.getPersistentData().putLong("eternia_wear_hit", w.getGameTime()); return amount; }
        });
        wear("escargone", "Home is where the back is.", new BossArmour.Trick("There is a shell on your back:", "hits from behind do half as much.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
                if (source.getSourcePosition() == null || !DeeperGear.behind(p, source.getSourcePosition())) return amount;
                DeepGear.sound(w, p, SoundEvents.SHULKER_HURT_CLOSED, 1, 1.2f); return amount * .5f;
            }
        });
    }

    private static boolean sees(LivingEntity e, Vec3 at) { return Vec3.directionFromRotation(0, e.getYHeadRot()).dot(at.subtract(e.position()).multiply(1, 0, 1).normalize()) > .2; }
    /** Is anybody near who is on this player's side? A player they are fighting isn't. */
    private static boolean company(ServerPlayer p, ServerLevel w, net.minecraft.world.entity.Entity foe) {
        return !w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), e -> e != p && e != foe && e.isAlive() && !e.isSpectator() && (e instanceof OwnableEntity pet && pet.getOwner() == p || e instanceof ServerPlayer o && o.getLastHurtByMob() != p && p.getLastHurtByMob() != o)).isEmpty();
    }
    private static void wear(String id, String joke, BossArmour.Trick trick) { BossSpec.ALL.get(id).armour(joke, trick); }
    private static void quiet(ServerPlayer p, Holder<MobEffect> e, int level) { p.addEffect(new MobEffectInstance(e, 260, level, true, false)); }
    private static boolean ready(ServerPlayer p, String what, int every) { var kept = p.getPersistentData(); long now = p.level().getGameTime(); if (kept.getLongOr("eternia_wear_" + what, 0) > now) return false; kept.putLong("eternia_wear_" + what, now + every); return true; }
}
