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
        wear("hothead", "Warm, and getting warmer.", new BossArmour.Trick("Fire can't hurt you. Every fifth hit you take boils over:", "80% of a hit to foes within 4 blocks.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { quiet(p, MobEffects.FIRE_RESISTANCE, 0); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
                if (source.is(DamageTypeTags.IS_FIRE)) return 0;
                if (source.getEntity() == null || source.getEntity() == p) return amount;
                int n = p.getPersistentData().getIntOr("eternia_wear_heat", 0) + 1; p.getPersistentData().putInt("eternia_wear_heat", n % 5); if (n < 5) return amount;
                w.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 24, .6, .4, .6, 0); w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + .6, p.getZ(), 50, 1.6, .3, 1.6, .05); DeepGear.sound(w, p, SoundEvents.BLAZE_SHOOT, 1.5f, .6f);
                DeepGear.during(1, () -> true, () -> { for (LivingEntity e : BossItem.foes(p, 4)) BossItem.harm(p, e, (float) Math.max(1, DeepestGear.part(p, .8)), Element.FIRE); }); return amount;
            }
        });
        wear("loan_shark", "Everything in it is somebody else's.", new BossArmour.Trick("Pay it back with interest: within 5 seconds of a hit on you,", "your next full hit does half of it more (80% more at most).") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() instanceof LivingEntity e && e != p) { var kept = p.getPersistentData(); kept.putFloat("eternia_wear_due", amount * .5f); kept.putLong("eternia_wear_due_at", w.getGameTime()); } return amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                var kept = p.getPersistentData(); float due = kept.getFloatOr("eternia_wear_due", 0); if (!full || due <= 0) return amount;
                kept.remove("eternia_wear_due"); if (Math.abs(w.getGameTime() - kept.getLongOr("eternia_wear_due_at", -1000)) > 100) return amount;
                w.sendParticles(ParticleTypes.WAX_ON, foe.getX(), foe.getY() + 1, foe.getZ(), 10, .3, .4, .3, 1); DeepGear.sound(w, p, SoundEvents.CHAIN_HIT, 1.2f, 1.5f); return amount + Math.min(due, amount * .8f);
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
        wear("hangover", "Handle with care. And quietly.", new BossArmour.Trick("Falls don't hurt you, and your hits", "do 20% more while you are in the air.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return source.is(DamageTypeTags.IS_FALL) ? 0 : amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return p.onGround() || p.isInWater() ? amount : amount * 1.2f; }
        });
        wear("smelvin", "Forged by him, for somebody his size.", new BossArmour.Trick("What you wear and hold mends itself, and", "a hit on you heats your next full hit: 25% more.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (ready(p, "mending", 60)) for (var s : net.minecraft.world.entity.EquipmentSlot.values()) { var i = p.getItemBySlot(s); if (i.isDamaged()) i.setDamageValue(i.getDamageValue() - 1); } }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() != null && source.getEntity() != p) p.getPersistentData().putLong("eternia_wear_forged", w.getGameTime() + 100); return amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (!full || p.getPersistentData().getLongOr("eternia_wear_forged", 0) <= w.getGameTime()) return amount; p.getPersistentData().remove("eternia_wear_forged"); w.sendParticles(ParticleTypes.LAVA, foe.getX(), foe.getY() + 1, foe.getZ(), 6, .2, .3, .2, 0); return amount * 1.25f; }
        });
        wear("hot_potato", "Jacket potato.", new BossArmour.Trick("Every 12 seconds, whoever hits you by hand gets a hot potato:", "2 seconds later it bursts for a full hit, 3 blocks wide.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
                if (!source.isDirect() || !(source.getEntity() instanceof LivingEntity e) || e == p || !ready(p, "potato", 240)) return amount;
                DeepGear.sound(w, e, SoundEvents.TNT_PRIMED, 1.2f, 1.3f); DeepGear.during(40, () -> { w.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY() + e.getBbHeight() + .5, e.getZ(), 2, .1, .1, .1, .01); return e.isAlive() && p.isAlive() && e.level() == p.level(); }, () -> DeepestGear.burst(p, w, e, 1)); return amount;
            }
        });
        wear("deadline", "Cut to the minute.", new BossArmour.Trick("Below 40% health you have all the time in the world:", "hits on you do 25% less, and foes within 6 blocks are slow.") {
            private boolean late(ServerPlayer p) { return p.getHealth() < p.getMaxHealth() * .4f; }
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (late(p)) for (LivingEntity e : BossItem.foes(p, 6)) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 1, false, false), p); }
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return late(p) ? amount * .75f : amount; }
        });
        wear("checkmate", "Always one move ahead.", new BossArmour.Trick("Take turns. After a hit on you, your next full hit does 25% more.", "After your full hit, the next hit on you does 20% less.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || source.getEntity() == p) return amount; boolean mine = turn(p, w) == 1; turn(p, w, 2); return mine ? amount * .8f : amount; }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { if (!full) return amount; boolean mine = turn(p, w) == 2; turn(p, w, 1); return mine ? amount * 1.25f : amount; }
            /** Who moved last: 1 its wearer, 2 somebody else, 0 nobody in the last 6 seconds. */
            private int turn(ServerPlayer p, ServerLevel w) { return Math.abs(w.getGameTime() - p.getPersistentData().getLongOr("eternia_wear_turn_at", -1000)) < 120 ? p.getPersistentData().getIntOr("eternia_wear_turn", 0) : 0; }
            private void turn(ServerPlayer p, ServerLevel w, int who) { p.getPersistentData().putInt("eternia_wear_turn", who); p.getPersistentData().putLong("eternia_wear_turn_at", w.getGameTime()); }
        });
        wear("web_developer", "Hand-knitted. Count the hands.", new BossArmour.Trick("While you sneak, a full hit does 40% more.", "Every 8 seconds.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                if (!full || !p.isShiftKeyDown() || !ready(p, "web", 160)) return amount;
                w.sendParticles(ParticleTypes.ITEM_COBWEB, foe.getX(), foe.getY() + 1, foe.getZ(), 20, .3, .5, .3, .05); DeepGear.sound(w, foe, SoundEvents.SPIDER_HURT, 1, .6f); return amount * 1.4f;
            }
        });
        wear("head_count", "One size fits all of them.", new BossArmour.Trick("You grow back: below half your health", "you heal 1% of it every second.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (p.getHealth() >= p.getMaxHealth() * .5f || !ready(p, "regrow", 20)) return; p.heal(p.getMaxHealth() * .01f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 3, .4, .5, .4, 0); }
        });
        wear("simon", "He is still talking.", new BossArmour.Trick("In a fight it tells you to jump or sneak every 8 seconds.", "Do it within 3 seconds: 20% more damage for 5 seconds.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) {
                var kept = p.getPersistentData(); long now = w.getGameTime(), until = kept.getLongOr("eternia_wear_order_until", 0); boolean fights = p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 160 || p.getLastHurtMob() != null && p.tickCount - p.getLastHurtMobTimestamp() < 160;
                if (until > now && until - now <= 60) {
                    if (kept.getIntOr("eternia_wear_order", 0) == 1 ? p.onGround() : !p.isShiftKeyDown()) return;
                    kept.remove("eternia_wear_order_until"); kept.putLong("eternia_wear_good", now + 100); DeepGear.sound(w, p, SoundEvents.VILLAGER_YES, .7f, .7f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 10, .4, .6, .4, 0);
                } else if (fights && ready(p, "simon", 160)) {
                    int order = 1 + p.getRandom().nextInt(2); if (order == 2 && p.isShiftKeyDown()) order = 1; kept.putInt("eternia_wear_order", order); kept.putLong("eternia_wear_order_until", now + 60);
                    DeepGear.tell(p, "Simon says: **" + (order == 1 ? "JUMP" : "SNEAK") + "!**"); DeepGear.sound(w, p, SoundEvents.NOTE_BLOCK_BELL.value(), .7f, order == 1 ? 1.4f : .8f);
                }
            }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { long left = p.getPersistentData().getLongOr("eternia_wear_good", 0) - w.getGameTime(); return left > 0 && left <= 100 ? amount * 1.2f : amount; }
        });
        wear("lost_train", "Please stand behind the yellow line.", new BossArmour.Trick("Every 10 seconds a hit on you lets off steam:", "foes within 4 blocks are thrown back and hit 20% weaker for 5 seconds.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) {
                if (source.getEntity() == null || source.getEntity() == p || !ready(p, "steam", 200)) return amount;
                w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 60, .8, .5, .8, .25); DeepGear.sound(w, p, SoundEvents.FIRE_EXTINGUISH, 1.4f, .6f);
                for (LivingEntity e : BossItem.foes(p, 4)) { e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true), p); if (!Bosses.is(e)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.8).add(0, .25, 0)); } return amount;
            }
        });
        wear("piggy_bank", "Worth its weight.", new BossArmour.Trick("Every full hit saves a coin. Ten coins", "buy you 4 golden hearts for 30 seconds.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                if (!full) return amount; int n = p.getPersistentData().getIntOr("eternia_wear_coins", 0) + 1; p.getPersistentData().putInt("eternia_wear_coins", n % 10); if (n < 10) return amount;
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1, false, true)); w.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .6, .4, 1); DeepGear.sound(w, p, SoundEvents.PLAYER_LEVELUP, .8f, 1.6f); return amount;
            }
        });
        wear("white_dwarf", "You are the centre of something.", new BossArmour.Trick("Your hits do 8% more for every foe", "within 8 blocks, up to 24%.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return amount * (1 + .08f * (float) Math.min(3, BossItem.foes(p, 8).stream().filter(e -> !(e instanceof Prop)).count())); }
        });
        wear("minor_inconvenience", "Safety first. Yours, not theirs.", new BossArmour.Trick("In the dark you see everything, and your hits", "do 10% more to whoever stands in it.") {
            @Override protected void worn(ServerPlayer p, ServerLevel w) { if (w.getMaxLocalRawBrightness(p.blockPosition()) < 8) quiet(p, MobEffects.NIGHT_VISION, 0); }
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return w.getMaxLocalRawBrightness(foe.blockPosition()) < 8 ? amount * 1.1f : amount; }
        });
        wear("knock_knock", "Please use the other entrance.", new BossArmour.Trick("Every 8 seconds the door is shut:", "the next hit on you does 50% less.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || source.getEntity() == p || !ready(p, "door", 160)) return amount; DeepGear.sound(w, p, SoundEvents.WOODEN_DOOR_CLOSE, 1.2f, .8f); return amount * .5f; }
        });
        wear("magnetic_personality", "Keep away from compasses.", new BossArmour.Trick("Arrows and other shots bend away: 60% less damage.", "Nothing knocks you back.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.isDirect() || !(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile)) return amount; w.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 12, .5, .6, .5, .1); return amount * .4f; }
            @Override protected boolean steady() { return true; }
        });
        wear("wax_poetic", "Dry clean only. Do not iron. Do not light.", new BossArmour.Trick("Your full hits leave wax: the foe is slow for 2 seconds,", "and hits on slowed foes do 12% more.") {
            @Override protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) {
                boolean slow = foe.hasEffect(MobEffects.SLOWNESS); if (full) { foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, foe instanceof net.minecraft.world.entity.player.Player ? 20 : 40, 0, false, true), p); w.sendParticles(ParticleTypes.FALLING_HONEY, foe.getX(), foe.getY() + 1.2, foe.getZ(), 8, .3, .3, .3, 0); } return slow ? amount * 1.12f : amount;
            }
        });
        wear("loophole", "Billed by the second.", new BossArmour.Trick("Every 20 seconds one hit on you", "goes in at the front and out at the back.") {
            @Override protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || source.getEntity() == p || !ready(p, "hole", 400)) return amount; w.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, .2, .3, .2, .1); DeepGear.sound(w, p, SoundEvents.ENDERMAN_TELEPORT, 1, 1.5f); return 0; }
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
