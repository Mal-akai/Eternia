package eternia.relics;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import eternia.power.Vfx;
import eternia.relics.SacredRelics.Spec;
import eternia.vfx.SpellFx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * What the Sacred Relics do. Powers cost a charge from the relic itself (kept on the stack), never mana or stamina.
 * Saving throws follow D&D: a d20 plus a bonus for the creature's might against DC 15. A creature that saves takes half
 * damage and no condition. Ordinary defences (armour, resistances, barriers, Tao Ward) still apply.
 */
public final class RelicPowers {
    private RelicPowers() {}
    static final int DC = 15;
    private static final String LEFT = "relicCharges", DAWN = "relicDawn";
    // Player state: game times in persistent data.
    private static final String GROWN = "eternia_relic_grown", BLOOD = "eternia_relic_blood", SHROUD = "eternia_relic_shroud",
        THIRST = "eternia_relic_thirst", ARC = "eternia_relic_arc", SUN = "eternia_relic_sun";

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, RelicPowers::incoming);
        NeoForge.EVENT_BUS.addListener(RelicPowers::struck);
        NeoForge.EVENT_BUS.addListener(RelicPowers::slain);
        NeoForge.EVENT_BUS.addListener(RelicPowers::loosed);
        NeoForge.EVENT_BUS.addListener(RelicPowers::tick);
    }

    // ---- charges ----------------------------------------------------------------------------------------------

    static long dawn(ServerLevel l) { return l.getGameTime() / 24000L; }
    private static CompoundTag tag(ItemStack stack) { return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }
    static int charges(ItemStack stack, Spec s) { return Math.clamp(tag(stack).getIntOr(LEFT, s.charges()), 0, s.charges()); }
    private static void setCharges(ItemStack stack, int left, long day) {
        var t = tag(stack); t.putInt(LEFT, left); t.putLong(DAWN, day); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }
    /** A spent relic regains every charge at the next dawn. */
    private static void refill(ItemStack stack, Spec s, ServerLevel l) {
        var t = tag(stack);
        if (t.getIntOr(LEFT, s.charges()) < s.charges() && t.getLongOr(DAWN, dawn(l)) != dawn(l)) setCharges(stack, s.charges(), dawn(l));
    }

    static boolean use(ServerPlayer p, ItemStack stack, Spec s) {
        var l = (ServerLevel) p.level();
        // The skyward flourish is cosmetic. It never grants reach or spends a charge.
        if (s.id().equals("ruyi_jingu_bang") && p.getXRot() <= -75f) {
            var d = tag(stack);
            boolean show = !d.getBooleanOr("ruyiDisplay", false);
            if (show) d.putBoolean("ruyiDisplay", true);
            else d.remove("ruyiDisplay");
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(d));
            say(p, show ? "Fifty blocks of staff. Same reach." : "Staff display restored.", ChatFormatting.GOLD);
            p.getCooldowns().addCooldown(stack, 6);
            return true;
        }
        refill(stack, s, l);
        int left = charges(stack, s);
        if (left <= 0 && !p.isCreative()) { say(p, "The relic is spent. It wakes again at dawn.", ChatFormatting.GRAY); return false; }
        String tired = eternia.combat.Clash.tired(p);
        if (tired != null) { say(p, tired, ChatFormatting.GRAY); return false; }
        if (!cast(p, l, s)) return false;
        eternia.combat.Clash.cast(p);
        if (!p.isCreative()) setCharges(stack, left - 1, dawn(l));
        p.getCooldowns().addCooldown(stack, p.isCreative() ? 20 : s.cooldown());
        return true;
    }

    /** Runs while a relic is carried: dawn, and the staff's size. */
    static void carried(ItemStack stack, Spec s, ServerLevel l, Entity holder, EquipmentSlot slot) {
        if (holder.tickCount % 20 == 0) refill(stack, s, l);
        if (s.id().equals("ruyi_jingu_bang")) {
            boolean held = slot == EquipmentSlot.MAINHAND;
            boolean show = held && tag(stack).getBooleanOr("ruyiDisplay", false);
            boolean cast = held && active(holder, GROWN);
            var model = stack.get(DataComponents.CUSTOM_MODEL_DATA);
            if (!show && !cast) {
                if (model != null) stack.remove(DataComponents.CUSTOM_MODEL_DATA);
            } else {
                float mode = show ? 2f : 1f;
                float end = show ? 0 : (holder.getPersistentData().getLongOr(GROWN, 0L) & 4095L);
                if (model == null || model.floats().size() < 2 || model.floats().getFirst() != mode
                        || model.floats().get(1) != end)
                    stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
                        List.of(mode, end), List.of(), List.of(), List.of()));
            }
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private static boolean active(Entity e, String key) { return e.getPersistentData().getLongOr(key, 0L) > e.level().getGameTime(); }
    private static void until(Entity e, String key, int ticks) { e.getPersistentData().putLong(key, e.level().getGameTime() + ticks); }
    private static void say(ServerPlayer p, String text, ChatFormatting c) { p.sendSystemMessage(Component.literal(text).withStyle(c), true); }
    private static void sound(ServerPlayer p, SoundEvent s, float pitch) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 1f, pitch); }
    private static Vec3 middle(LivingEntity e) { return e.getBoundingBox().getCenter(); }

    /** Anyone the bearer may harm: never allies, protected players or their own pets. */
    private static boolean fair(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && !e.isSpectator() && !p.isAlliedTo(e)
            && !(e instanceof Player q && (q.isCreative() || !p.canHarmPlayer(q))) && !(e instanceof TamableAnimal pet && pet.isOwnedBy(p));
    }
    /** Powers that burst all around leave bystanders alone. */
    private static boolean foe(ServerPlayer p, LivingEntity e) {
        return fair(p, e) && (e instanceof Enemy || e instanceof Player || e instanceof eternia.creature.Beast || e instanceof eternia.dragonkind.InfernoDragon
            || e instanceof Mob m && m.getTarget() == p || p.getLastHurtMob() == e);
    }
    private static List<LivingEntity> near(ServerPlayer p, Vec3 at, double r, Predicate<LivingEntity> which) {
        var out = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r + 1),
            e -> which.test(e) && middle(e).distanceTo(at) <= r + e.getBbWidth() / 2));
        out.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        return out;
    }
    /** Living things the bearer can see in front of them, nearest first. {@code dot} is the cosine of half the angle. */
    private static List<LivingEntity> front(ServerPlayer p, double range, double dot) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        return near(p, eye, range, e -> fair(p, e) && middle(e).subtract(eye).normalize().dot(look) >= dot && p.hasLineOfSight(e));
    }
    private static List<LivingEntity> allies(ServerPlayer p, double r) {
        return near(p, p.position(), r, e -> e == p || e.isAlive() && (p.isAlliedTo(e) || e instanceof TamableAnimal pet && pet.isOwnedBy(p)));
    }

    /** True if the creature makes its saving throw. */
    static boolean saves(LivingEntity e) { return 1 + e.getRandom().nextInt(20) + Math.min(10, (int) (e.getMaxHealth() / 25)) >= DC; }

    /** Damage from a relic's power: always lands, even just after another blow. */
    private static void harm(ServerPlayer p, LivingEntity e, Element element, float amount, boolean sure) {
        var src = element == Element.NONE ? p.damageSources().thrown(p, p) : p.damageSources().indirectMagic(p, p);
        var hit = Hit.of(src).element(element);
        if (sure) hit.undodgeable();
        e.damageCooldownTime = 0;
        e.hurtServer((ServerLevel) p.level(), src, amount);
    }
    private static void push(ServerPlayer p, LivingEntity e, double strength, double lift) {
        Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1);
        d = d.lengthSqr() < 1e-4 ? p.getLookAngle().multiply(1, 0, 1) : d;
        double hold = 1 - Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        d = d.normalize().scale(strength * hold);
        e.setDeltaMovement(d.x, lift * hold, d.z);
        e.needsSync = true;
        if (e instanceof ServerPlayer q) q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(q));
    }
    private static void fx(ServerLevel l, Vec3 at, int kind, Vfx.Theme t, float size, int life, Vec3 dir, double length) {
        SpellFx.spawn(l, at, kind, Vfx.color(t), size, life, dir, (float) length, t.ordinal());
    }
    private static void line(ServerLevel l, Vec3 from, Vec3 to, int kind, Vfx.Theme t, float size) { fx(l, from, kind, t, size, 14, to.subtract(from), from.distanceTo(to)); }

    // ---- powers ---------------------------------------------------------------------------------------------------

    /** Returns false, and spends nothing, if the power has nothing to act on. */
    static boolean cast(ServerPlayer p, ServerLevel l, Spec s) {
        Vec3 eye = p.getEyePosition(), hand = eye.add(0, -.28, 0), look = p.getLookAngle();
        var t = s.theme();
        switch (s.id()) {
            case "mjolnir" -> {
                var aimed = Vfx.aimed(p, 30);
                Vec3 at = aimed != null ? middle(aimed) : l.clip(new ClipContext(eye, eye.add(look.scale(30)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                line(l, hand, at, SpellFx.ARC, t, .3f);
                line(l, at.add(0, 14, 0), at, SpellFx.ARC, t, .5f);
                fx(l, at.add(0, -.6, 0), SpellFx.WAVE, t, 4, 20, null, 0);
                l.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 2f, 1f);
                for (var e : near(p, at, 4, e -> fair(p, e))) {
                    float full = e == aimed ? 24 : 14;
                    harm(p, e, Element.LIGHTNING, saves(e) ? full / 2 : full, false);
                }
            }
            case "gungnir" -> {
                var target = Vfx.aimed(p, 40);
                if (target == null || !fair(p, target)) target = front(p, 40, .8).stream().filter(e -> foe(p, e)).findFirst().orElse(null);
                if (target == null) { say(p, "Gungnir finds no foe before you.", ChatFormatting.GRAY); return false; }
                line(l, hand, middle(target), SpellFx.LANCE, t, .35f);
                sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.5f);
                harm(p, target, Element.NONE, 32, true);
            }
            case "kusanagi" -> {
                fx(l, p.position().add(0, .2, 0), SpellFx.FAN, t, 10, 18, look.multiply(1, 0, 1), 0);
                sound(p, SoundEvents.ENDER_DRAGON_FLAP, 1.2f);
                for (var a : allies(p, 10)) a.clearFire();
                for (var e : front(p, 10, .5)) {
                    boolean held = saves(e);
                    float d = 16 + (e.isOnFire() ? 12 : 0);
                    harm(p, e, Element.WIND, held ? d / 2 : d, false);
                    push(p, e, held ? .7 : 1.6, .45);
                }
            }
            case "ruyi_jingu_bang" -> {
                until(p, GROWN, 200); reach(p);
                fx(l, p.position(), SpellFx.WAVE, t, 3, 16, null, 0);
                sound(p, SoundEvents.ANVIL_LAND, .6f);
                say(p, "The staff grows!", ChatFormatting.GOLD);
            }
            case "tyrfing" -> {
                float price = Math.min(p.getMaxHealth() * .2f, p.getHealth() - 1);
                if (price <= 0) { say(p, "You have no blood left to give.", ChatFormatting.RED); return false; }
                p.setHealth(p.getHealth() - price);
                until(p, BLOOD, 200);
                fx(l, p.position().add(0, .8, 0), SpellFx.IMBUE, t, .9f, 24, look, 0);
                sound(p, SoundEvents.WITHER_SHOOT, .6f);
                say(p, "Tyrfing drinks. Your next blow strikes twice as hard.", ChatFormatting.RED);
            }
            case "carnwennan" -> {
                until(p, SHROUD, 200);
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false));
                p.addEffect(new MobEffectInstance(Status.SUPPRESSED, 200, 0, false, false));
                fx(l, p.position().add(0, 1, 0), SpellFx.FADE, t, 1, 22, null, 0);
                sound(p, SoundEvents.SOUL_ESCAPE.value(), .7f);
            }
            case "houyi_bow" -> {
                var struck = near(p, eye, 24, e -> foe(p, e) && p.hasLineOfSight(e));
                if (struck.isEmpty()) { say(p, "No foe stands in sight.", ChatFormatting.GRAY); return false; }
                for (var e : struck.subList(0, Math.min(9, struck.size()))) {
                    line(l, middle(e).add(0, 10, 0), middle(e), SpellFx.EMBER, t, .5f);
                    fx(l, e.position(), SpellFx.FLAME, t, 1.4f, 20, null, 0);
                    boolean held = saves(e);
                    harm(p, e, Element.FIRE, held ? 9 : 18, false);
                    if (!held) burn(e, 120);
                }
                sound(p, SoundEvents.FIRECHARGE_USE, .7f);
            }
            case "aegis" -> {
                fx(l, p.position().add(0, .2, 0), SpellFx.SCAN_FAN, t, 10, 18, look.multiply(1, 0, 1), 0);
                sound(p, SoundEvents.WARDEN_SNIFF, .6f);
                for (var e : front(p, 10, .6)) if (!saves(e)) petrify(l, e, 100, p);
            }
            case "rod_of_asclepius" -> {
                for (var a : allies(p, 12)) {
                    a.heal(a.getMaxHealth() * .3f); cleanse(a, MobEffectCategory.HARMFUL);
                    fx(l, a.position(), SpellFx.MEND, t, 1.2f, 26, null, 0);
                }
                sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f);
            }
            case "xiuhcoatl" -> {
                Vec3 end = l.clip(new ClipContext(eye, eye.add(look.scale(20)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                line(l, hand, end, SpellFx.JET, t, .8f);
                sound(p, SoundEvents.ENDER_DRAGON_SHOOT, .8f);
                double len = end.distanceTo(eye);
                for (var e : near(p, eye.add(look.scale(len / 2)), len / 2 + 2, e -> fair(p, e))) {
                    double along = Math.clamp(middle(e).subtract(eye).dot(look), 0, len);
                    if (eye.add(look.scale(along)).distanceTo(middle(e)) > 1.4 + e.getBbWidth() / 2) continue;
                    boolean held = saves(e);
                    harm(p, e, Element.FIRE, held ? 11 : 22, false);
                    burn(e, held ? 60 : 160);
                }
            }
            case "zomorrodnegar" -> {
                fx(l, p.position().add(0, .8, 0), SpellFx.DISPEL, t, 4, 22, null, 0);
                sound(p, SoundEvents.BEACON_ACTIVATE, 1.6f);
                for (var a : allies(p, 10)) cleanse(a, MobEffectCategory.HARMFUL);
                for (var e : near(p, p.position(), 10, e -> foe(p, e))) {
                    cleanse(e, MobEffectCategory.BENEFICIAL);
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0), p);
                }
            }
            case "sharur" -> {
                fx(l, p.position(), SpellFx.FRACTURE, t, 7, 26, null, 0);
                sound(p, SoundEvents.GENERIC_EXPLODE.value(), .6f);
                for (var e : near(p, p.position(), 7, e -> foe(p, e))) {
                    boolean held = saves(e);
                    harm(p, e, Element.EARTH, held ? 9 : 18, false);
                    if (held) continue;
                    push(p, e, .4, .75);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 2), p);
                }
            }
            default -> { return false; }
        }
        return true;
    }

    private static void burn(LivingEntity e, int ticks) { e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), ticks)); }
    private static void petrify(ServerLevel l, LivingEntity e, int ticks, ServerPlayer by) {
        if (e.addEffect(new MobEffectInstance(Status.PARALYSIS, ticks, 0), by)) fx(l, e.position(), SpellFx.BIND, Vfx.Theme.EARTH, 1, 24, null, 0);
    }
    private static void cleanse(LivingEntity e, MobEffectCategory which) {
        for (var m : List.copyOf(e.getActiveEffects())) if (m.getEffect().value().getCategory() == which) e.removeEffect(m.getEffect());
    }

    // ---- passives -------------------------------------------------------------------------------------------------

    private static boolean unaware(ServerPlayer p, LivingEntity e) {
        return p.isInvisible() || e instanceof Mob m && m.getTarget() != p || e.getLookAngle().multiply(1, 0, 1).normalize().dot(p.getLookAngle().multiply(1, 0, 1).normalize()) > .4;
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        if (e.isCanceled() || e.getAmount() <= 0 || !(e.getEntity().level() instanceof ServerLevel l)) return;
        LivingEntity victim = e.getEntity();
        DamageSource src = e.getSource();
        if (victim instanceof ServerPlayer p) {
            if (SacredRelics.is(p.getMainHandItem(), "zomorrodnegar") && eternia.race.Physiology.magical(src)) e.setAmount(e.getAmount() * .7f);
        }
        if (!(src.getEntity() instanceof ServerPlayer p)) return;
        if (src.getDirectEntity() instanceof Projectile a && a.getPersistentData().getBooleanOr(SUN, false)) e.setAmount(e.getAmount() + 10);
        if (!src.is(DamageTypes.PLAYER_ATTACK) || src.getDirectEntity() != p) return;
        Spec s = SacredRelics.of(p.getMainHandItem());
        if (s == null) return;
        float amount = e.getAmount();
        switch (s.id()) {
            case "gungnir" -> Hit.of(src).undodgeable();
            case "tyrfing" -> { if (active(p, BLOOD)) { amount *= 2; p.getPersistentData().remove(BLOOD); } }
            case "carnwennan" -> {
                // A light tap is no ambush: the bonus scales with how much of a full blow this was.
                if (unaware(p, victim)) amount += 12 * Math.min(1, amount / (float) Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE)));
            }
            case "zomorrodnegar" -> { if (unholy(victim)) amount *= 1.3f; }
            default -> { }
        }
        if (active(p, SHROUD)) { p.getPersistentData().remove(SHROUD); p.removeEffect(MobEffects.INVISIBILITY); p.removeEffect(Status.SUPPRESSED); }
        e.setAmount(amount);
    }

    private static boolean unholy(LivingEntity e) {
        return eternia.race.Undeath.is(e) || e instanceof ServerPlayer q && eternia.race.Physiology.race(q).equals("demon");
    }

    /** After a blow with a relic lands. */
    private static void struck(LivingDamageEvent.Post e) {
        if (!e.getSource().is(DamageTypes.PLAYER_ATTACK) || !(e.getSource().getDirectEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel l)) return;
        Spec s = SacredRelics.of(p.getMainHandItem());
        if (s == null) return;
        LivingEntity victim = e.getEntity();
        switch (s.id()) {
            case "mjolnir" -> {
                if (active(p, ARC)) return;
                until(p, ARC, 15);
                near(p, middle(victim), 5, x -> x != victim && foe(p, x)).stream().limit(2).forEach(x -> {
                    line(l, middle(victim), middle(x), SpellFx.ARC, s.theme(), .14f);
                    harm(p, x, Element.LIGHTNING, 6, false);
                });
            }
            case "tyrfing" -> { if (p.getPersistentData().getLongOr(THIRST, 0L) == 0 && victim.isAlive()) until(p, THIRST, 600); }
            case "xiuhcoatl" -> burn(victim, 100);
            default -> { }
        }
    }

    private static void slain(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer dead) { for (String k : List.of(THIRST, BLOOD, GROWN, SHROUD)) dead.getPersistentData().remove(k); }
        if (e.getSource().getEntity() instanceof ServerPlayer p && p != e.getEntity() && SacredRelics.is(p.getMainHandItem(), "tyrfing")) {
            p.getPersistentData().remove(THIRST); p.heal(4);
        }
    }

    private static void loosed(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !(e.getEntity() instanceof Projectile a) || a.getType() != EntityTypes.ARROW && a.getType() != EntityTypes.SPECTRAL_ARROW
            || !(a.getOwner() instanceof ServerPlayer p) || !SacredRelics.is(p.getMainHandItem(), "houyi_bow") && !SacredRelics.is(p.getOffhandItem(), "houyi_bow")) return;
        a.getPersistentData().putBoolean(SUN, true);
        a.setRemainingFireTicks(2000);
    }

    private static void reach(ServerPlayer p) {
        boolean on = active(p, GROWN) && SacredRelics.is(p.getMainHandItem(), "ruyi_jingu_bang");
        var range = p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE); var sweep = p.getAttribute(Attributes.SWEEPING_DAMAGE_RATIO);
        var a = SacredRelics.key("grown_reach"); var b = SacredRelics.key("grown_sweep");
        if (range == null || sweep == null || on == (range.getModifier(a) != null)) return;
        if (on) {
            range.addOrUpdateTransientModifier(new AttributeModifier(a, 5, AttributeModifier.Operation.ADD_VALUE));
            sweep.addOrUpdateTransientModifier(new AttributeModifier(b, .5, AttributeModifier.Operation.ADD_VALUE));
        } else { range.removeModifier(a); sweep.removeModifier(b); }
    }

    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel l)) return;
        reach(p);
        long due = p.getPersistentData().getLongOr(THIRST, 0L);
        if (due != 0) {
            long left = due - l.getGameTime();
            if (left == 200) say(p, "Tyrfing hungers. Kill, or it will turn on you.", ChatFormatting.RED);
            if (left <= 0) {
                p.getPersistentData().remove(THIRST);
                // The curse wounds but never kills.
                if (!p.isCreative() && !p.isSpectator()) p.setHealth(Math.max(1, p.getHealth() - 8));
                sound(p, SoundEvents.WITHER_SHOOT, .5f);
                say(p, "Denied a life, Tyrfing takes your blood instead.", ChatFormatting.DARK_RED);
            }
        }
        if (p.tickCount % 20 != 0) return;
        Spec s = SacredRelics.of(p.getMainHandItem());
        if (s == null) return;
        if (s.id().equals("sharur")) {
            for (var m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p))
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
        } else if (s.id().equals("rod_of_asclepius")) {
            p.removeEffect(MobEffects.POISON); p.removeEffect(Status.FATAL_POISON);
            if (p.tickCount % 80 == 0) p.heal(1);
        }
    }

    // ---- CI ------------------------------------------------------------------------------------------------------

    /** Uses every power on fresh dummies, then checks the passives and charges. Any wrong result reads as FAILED. */
    public static String test(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        var bad = new ArrayList<String>();
        var report = new StringBuilder();
        ItemStack before = p.getMainHandItem().copy(), offBefore = p.getOffhandItem().copy();
        var mode = p.gameMode.getGameModeForPlayer();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        // Open air and level eyes, so nothing blocks the view of the dummy.
        Vec3 home = p.position(); float pitch = p.getXRot();
        p.teleportTo(home.x, 250, home.z); p.setXRot(5);
        for (Spec s : SacredRelics.STOCK) {
            p.removeAllEffects(); p.setHealth(p.getMaxHealth());
            var stack = new ItemStack(SacredRelics.RELICS.get(s.id()).get());
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var foe = EntityTypes.HUSK.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (foe == null) return "relics FAILED: no dummy";
            Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
            foe.setNoAi(true); foe.setNoGravity(true); foe.snapTo(at.x, p.getY(), at.z, 0, 0);
            foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); foe.setHealth(200);
            foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            foe.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0));
            l.addFreshEntity(foe);
            foe.setHealth(200); // a spawn may roll an Awakened creature, which starts with more
            if (s.id().equals("rod_of_asclepius")) p.setHealth(p.getMaxHealth() * .4f);
            float mine = p.getHealth();
            boolean ran = use(p, stack, s);
            float dealt = 200 - foe.getHealth();
            boolean ok = ran && charges(stack, s) == s.charges() - 1 && switch (s.id()) {
                case "ruyi_jingu_bang" -> p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) > 7;
                case "tyrfing" -> active(p, BLOOD) && p.getHealth() < mine;
                case "carnwennan" -> p.hasEffect(MobEffects.INVISIBILITY);
                case "aegis" -> { for (int i = 0; i < 40 && !foe.hasEffect(Status.PARALYSIS); i++) cast(p, l, s); yield foe.hasEffect(Status.PARALYSIS); }
                case "rod_of_asclepius" -> p.getHealth() > mine;
                case "zomorrodnegar" -> !foe.hasEffect(MobEffects.STRENGTH);
                default -> dealt > 0;
            };
            // One ordinary full blow, for the passives.
            foe.damageCooldownTime = 0; foe.clearFire(); foe.setHealth(200);
            foe.hurtServer(l, p.damageSources().playerAttack(p), 10);
            float blow = 200 - foe.getHealth();
            if (s.id().equals("xiuhcoatl") && !foe.isOnFire() || s.id().equals("carnwennan") && p.hasEffect(MobEffects.INVISIBILITY)
                || s.id().equals("tyrfing") && (active(p, BLOOD) || !active(p, THIRST))) ok = false;
            report.append(String.format(java.util.Locale.ROOT, " %s %.0f/%.0f;", s.id(), dealt, blow));
            while (charges(stack, s) > 0) setCharges(stack, charges(stack, s) - 1, dawn(l));
            if (use(p, stack, s)) ok = false;                         // spent
            setCharges(stack, 0, dawn(l) - 1); refill(stack, s, l);
            if (charges(stack, s) != s.charges()) ok = false;        // a new dawn
            if (!ok) bad.add(s.id());
            foe.discard();
            for (String k : List.of(THIRST, BLOOD, GROWN, SHROUD)) p.getPersistentData().remove(k);
            reach(p);
            if (s.id().equals("ruyi_jingu_bang")) {
                float previousPitch = p.getXRot();
                double reachBefore = p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
                try {
                    p.setXRot(-90f);
                    for (int toggle = 1; toggle >= 0; toggle--) {
                        use(p, stack, s);
                        carried(stack, s, l, p, EquipmentSlot.MAINHAND);
                        reach(p);
                        if (SacredRelics.staffGrowth(stack, l.getGameTime(), 0) != toggle
                                || charges(stack, s) != s.charges()
                                || p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) != reachBefore)
                            bad.add("staff cosmetic size");
                    }
                } finally { p.setXRot(previousPitch); }
            }
            p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(stack));
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, before); p.setItemInHand(InteractionHand.OFF_HAND, offBefore);
        p.teleportTo(home.x, home.y, home.z); p.setXRot(pitch);
        p.setGameMode(mode); p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        return "relics (power/blow damage):" + report + (bad.isEmpty() ? " all " + SacredRelics.STOCK.size() + " OK" : " FAILED " + bad);
    }
}
