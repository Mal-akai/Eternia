package eternia.word;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Every Word's direct verb power. A Word with no entry here cannot be rolled. */
public final class WordPowers {
    private WordPowers() {}
    public static final Map<String, WordPower> ALL = new LinkedHashMap<>();
    /** REFLECT: player → {until (game time), percent}. */
    static final Map<UUID, long[]> REFLECTING = new HashMap<>();

    private static void add(String word, String trueSoul, String enlightened, int cost, int cooldownSeconds, WordPower.Cast cast) {
        ALL.put(word, new WordPower(word, trueSoul, enlightened, cost, cooldownSeconds * 20, cast));
    }

    static {
        add("PUSH", "Shove whatever you look at far away.", "A shockwave throws back everything around you, and your target much further.", 15, 4, (p, en) -> {
            var t = aimed(p, 16);
            boolean any = false;
            if (t != null) { push(t, p.position(), en ? 3.0 : 2.0, 0.5); any = true; }
            if (en) for (var e : near(p, 6)) { push(e, p.position(), 1.6, 0.4); any = true; }
            if (any) { fx(p, ParticleTypes.GUST, 6); sound(p, SoundEvents.ENDER_DRAGON_FLAP, 1.2f); }
            return any;
        });
        add("PULL", "Drag whatever you look at to you.", "Everything nearby, items included, is drawn to you.", 15, 4, (p, en) -> {
            var t = aimed(p, 20);
            boolean any = false;
            if (t != null) { push(t, p.position(), -Math.min(2.2, 0.25 * t.distanceTo(p)), 0.3); any = true; }
            if (en) {
                for (var e : near(p, 10)) { push(e, p.position(), -Math.min(1.8, 0.2 * e.distanceTo(p)), 0.2); any = true; }
                any |= gather(p, 10);
            }
            if (any) sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.6f);
            return any;
        });
        add("LIFT", "Raise whatever you look at into the air.", "Lift every foe around you; you drift down gently.", 20, 8, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 6) : one(aimed(p, 16));
            for (var e : targets) e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, en ? 80 : 50, 1), p);
            if (en) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
            if (!targets.isEmpty()) fx(p, ParticleTypes.CLOUD, 12);
            return !targets.isEmpty();
        });
        add("SEVER", "Cut what you look at; armour barely helps.", "A deeper cut that keeps bleeding.", 20, 6, (p, en) -> {
            var t = aimed(p, 12);
            if (t == null) return false;
            var src = p.damageSources().playerAttack(p);
            Hit.of(src).resistBypass(1).barrierBypass(1);
            t.hurtServer(level(p), src, en ? 12f : 6f);
            if (en) t.addEffect(new MobEffectInstance(Status.FATAL_POISON, 80, 0), p);
            level(p).sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 1, 0, 0, 0, 0);
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f);
            return true;
        });
        add("HASTEN", "You move and work faster for a while.", "Your allies nearby are hastened too.", 15, 20, (p, en) -> {
            for (var a : allies(p, en ? 8 : 0)) {
                a.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, en ? 2 : 1));
                a.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, en ? 2 : 1));
            }
            fx(p, ParticleTypes.ELECTRIC_SPARK, 15);
            return true;
        });
        add("GATHER", "Call loose items and experience around you to your hand.", "Reach much further.", 10, 5, (p, en) -> gather(p, en ? 24 : 10));
        add("BIND", "Hold what you look at in place.", "Bind every foe around you, for longer.", 20, 10, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 5) : one(aimed(p, 16));
            for (var e : targets) e.addEffect(new MobEffectInstance(Status.PARALYSIS, en ? 100 : 60, 0), p);
            if (!targets.isEmpty()) fx(p, ParticleTypes.ENCHANT, 20);
            return !targets.isEmpty();
        });
        add("GUARD", "Ward your body against physical harm.", "Ward against physical and magical harm, stronger.", 20, 25, (p, en) -> {
            p.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 200, en ? 2 : 1));
            if (en) p.addEffect(new MobEffectInstance(Status.MAGIC_BARRIER, 200, 1));
            sound(p, SoundEvents.ANVIL_LAND, 1.6f);
            return true;
        });
        add("GROW", "Plants and crops around you grow at once.", "A far wider area grows, and your body mends.", 15, 10, (p, en) -> {
            int r = en ? 7 : 3, grown = 0;
            var base = p.blockPosition();
            for (var pos : BlockPos.betweenClosed(base.offset(-r, -1, -r), base.offset(r, 1, r)))
                if (net.minecraft.world.item.BoneMealItem.growCrop(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE_MEAL), level(p), pos.immutable())) grown++;
            if (en) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            if (grown > 0 || en) fx(p, ParticleTypes.HAPPY_VILLAGER, 20);
            return grown > 0 || en;
        });
        add("ENDURE", "Your body shrugs off harm for a while.", "Harder, with extra protection on top.", 20, 30, (p, en) -> {
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, en ? 2 : 1));
            if (en) p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2));
            return true;
        });
        add("MEND", "Close your wounds.", "Close your wounds fully and mend allies nearby.", 20, 15, (p, en) -> {
            p.heal(en ? 14f : 6f);
            p.clearFire();
            if (en) for (var a : allies(p, 6)) if (a != p) a.heal(8f);
            fx(p, ParticleTypes.HEART, 6);
            return true;
        });
        add("PURIFY", "Cleanse every harmful effect from yourself.", "Cleanse yourself and allies nearby, and put out flames.", 15, 15, (p, en) -> {
            for (var a : allies(p, en ? 8 : 0)) {
                var bad = new ArrayList<Holder<MobEffect>>();
                for (var i : a.getActiveEffects()) if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) bad.add(i.getEffect());
                bad.forEach(a::removeEffect);
                if (en) a.clearFire();
            }
            fx(p, ParticleTypes.SPLASH, 25);
            return true;
        });
        add("KINDLE", "Set what you look at alight.", "A ring of fire ignites every foe around you.", 15, 5, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 5) : one(aimed(p, 16));
            for (var e : targets) {
                var src = p.damageSources().playerAttack(p);
                Hit.of(src).element(Element.FIRE);
                e.hurtServer(level(p), src, en ? 6f : 4f);
                e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), en ? 140 : 100));
            }
            if (!targets.isEmpty()) { fx(p, ParticleTypes.FLAME, 25); sound(p, SoundEvents.FIRECHARGE_USE, 1f); }
            return !targets.isEmpty();
        });
        add("FREEZE", "Freeze what you look at solid for a moment.", "Freeze every foe around you.", 20, 10, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 6) : one(aimed(p, 16));
            for (var e : targets) {
                e.setTicksFrozen(e.getTicksRequiredToFreeze() + (en ? 200 : 120));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, en ? 100 : 60, 3), p);
            }
            if (!targets.isEmpty()) { fx(p, ParticleTypes.SNOWFLAKE, 30); sound(p, SoundEvents.GLASS_BREAK, 1.6f); }
            return !targets.isEmpty();
        });
        add("SLOW", "Slow what you look at to a crawl.", "Slow every foe around you, and weaken them.", 15, 8, (p, en) -> {
            List<LivingEntity> targets = en ? near(p, 7) : one(aimed(p, 20));
            for (var e : targets) {
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 160, en ? 3 : 2), p);
                if (en) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1), p);
            }
            return !targets.isEmpty();
        });
        add("REFLECT", "Melee blows against you rebound on the attacker (half) for 6 seconds.", "Full rebound for 10 seconds.", 25, 30, (p, en) -> {
            REFLECTING.put(p.getUUID(), new long[]{level(p).getGameTime() + (en ? 200 : 120), en ? 100 : 50});
            fx(p, ParticleTypes.END_ROD, 20);
            return true;
        });
        add("REVEAL", "Every creature near you glows, even through walls.", "A far wider sweep, and you see in the dark.", 10, 15, (p, en) -> {
            for (var e : near(p, en ? 48 : 24, true)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, en ? 400 : 200, 0), p);
            if (en) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
            return true;
        });
        add("HIDE", "Become unseen for a while.", "Longer, and creatures hunting you lose your trail.", 20, 30, (p, en) -> {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, en ? 400 : 200, 0));
            if (en) for (var e : near(p, 16, true)) if (e instanceof Mob m && m.getTarget() == p) m.setTarget(null);
            fx(p, ParticleTypes.SMOKE, 20);
            return true;
        });
        add("RESONATE", "A pulse of sound hurts and staggers everything around you.", "A wider, stronger pulse.", 20, 8, (p, en) -> {
            var targets = near(p, en ? 8 : 5);
            for (var e : targets) {
                var src = p.damageSources().playerAttack(p);
                Hit.of(src).element(Element.SOUND);
                e.hurtServer(level(p), src, en ? 7f : 4f);
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), p);
            }
            level(p).sendParticles(ParticleTypes.SONIC_BOOM, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
            sound(p, SoundEvents.WARDEN_SONIC_BOOM, 1.6f);
            return true;
        });
    }

    static void reflect(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        long[] r = REFLECTING.get(p.getUUID());
        if (r == null) return;
        if (level(p).getGameTime() > r[0]) { REFLECTING.remove(p.getUUID()); return; }
        if (e.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker != p)
            attacker.hurtServer(level(p), p.damageSources().thorns(p), e.getAmount() * r[1] / 100f);
    }

    static ServerLevel level(ServerPlayer p) { return (ServerLevel) p.level(); }
    static void sound(ServerPlayer p, SoundEvent s, float pitch) { level(p).playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 0.9f, pitch); }
    static void sound(ServerPlayer p, Holder<SoundEvent> s, float pitch) { sound(p, s.value(), pitch); }
    static void fx(ServerPlayer p, SimpleParticleType t, int n) { level(p).sendParticles(t, p.getX(), p.getY() + 1, p.getZ(), n, 0.7, 0.5, 0.7, 0.05); }

    static List<LivingEntity> one(LivingEntity e) { return e == null ? List.of() : List.of(e); }

    static LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var block = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        end = block.getLocation();
        LivingEntity best = null; double bestDist = Double.MAX_VALUE;
        for (var e : level(p).getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> e != p && e.isAlive() && !e.isSpectator())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < bestDist) { bestDist = eye.distanceToSqr(hit.get()); best = e; }
        }
        return best;
    }

    static List<LivingEntity> near(ServerPlayer p, double r) { return near(p, r, false); }

    /** Living things around the player that are not the player's allies (all of them with {@code everyone}). */
    static List<LivingEntity> near(ServerPlayer p, double r, boolean everyone) {
        return level(p).getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(r),
            e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(p) <= r * r
                && (everyone || (!p.isAlliedTo(e) && !(e instanceof ServerPlayer o && !p.canHarmPlayer(o))))
                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand));
    }

    /** The player and, within {@code r}, other players (0 = only the player). */
    static List<LivingEntity> allies(ServerPlayer p, double r) {
        var out = new ArrayList<LivingEntity>(); out.add(p);
        if (r > 0) for (var o : level(p).players()) if (o != p && o.distanceToSqr(p) <= r * r && !o.isSpectator()) out.add(o);
        return out;
    }

    static void push(LivingEntity e, Vec3 from, double strength, double lift) {
        strength *= 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (Math.abs(strength) < 1e-3) return;
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        if (d.lengthSqr() < 1e-4) d = new Vec3(0, 0, 1);
        d = d.normalize().scale(strength);
        e.setDeltaMovement(e.getDeltaMovement().add(d.x, lift, d.z));
        e.needsSync = true;
        if (e instanceof ServerPlayer sp) sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp));
    }

    static boolean gather(ServerPlayer p, double r) {
        var box = new AABB(p.blockPosition()).inflate(r);
        boolean any = false;
        for (var i : level(p).getEntitiesOfClass(ItemEntity.class, box, i -> i.isAlive())) { i.setPos(p.getX(), p.getY() + 0.5, p.getZ()); i.setNoPickUpDelay(); any = true; }
        for (var o : level(p).getEntitiesOfClass(ExperienceOrb.class, box, o -> o.isAlive())) { o.setPos(p.getX(), p.getY() + 0.5, p.getZ()); any = true; }
        if (any) fx(p, ParticleTypes.PORTAL, 20);
        return any;
    }
}
