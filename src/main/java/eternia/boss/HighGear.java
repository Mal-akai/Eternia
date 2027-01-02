package eternia.boss;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.progress.Might;
import eternia.vfx.SpellFx;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import eternia.power.Vfx;

/** What the items of the dungeon, city and sky bosses do. PROVISIONAL BALANCE. */
final class HighGear {
    private HighGear() {}
    /** Ticks: how far back Grave Concern digs, how long the mirror, the pigeons and the metronome last; ticks from beat to beat, and how far off it a blow may land. */
    static final int DEPTH = 100, MIRROR = 100, COURT = 600, SONG = 240, BEAT = 16, OFF = 3;

    private record Wound(int at, float much) { }
    private record Lure(ServerLevel w, Vec3 at, long until, ServerPlayer by, boolean bread) { }
    private static final class Kit { final Deque<Wound> wounds = new ArrayDeque<>(); int mirror = -1, court = -1, pigeons, song = -1, combo, swings, cloud = -1, refuse = -1, row, trail = -1, gale = -1, bounce = -1, mic, colour, coats, verdict, nail, bolt; double top; Vec3 step = Vec3.ZERO; java.lang.ref.WeakReference<LivingEntity> last, canvas; }
    private record Step(long at, ServerPlayer by, ServerLevel w, Vec3 pos) { }
    private record Soon(long at, ServerPlayer by, ServerLevel w, LivingEntity foe) { }
    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<Soon> SOON = new ArrayList<>();
    private static final List<Step> GONGS = new ArrayList<>();
    /** What happens to somebody, or some place, a little later. */
    private record Due(long at, ServerPlayer by, ServerLevel w, Runnable what) { }
    private static final List<Due> DUE = new ArrayList<>();
    private static final Map<ServerPlayer, Kit> KITS = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> ASLEEP = new WeakHashMap<>();
    private static final List<Lure> LURES = new ArrayList<>();
    private static boolean busy;
    private static Kit kit(ServerPlayer p) { return KITS.computeIfAbsent(p, x -> new Kit()); }

    static void listen() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOW, HighGear::coming);
        bus.addListener((LivingDamageEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getHealthDamage() > 0) { Deque<Wound> w = kit(p).wounds; w.add(new Wound(p.tickCount, e.getHealthDamage())); while (w.size() > 60) w.poll(); } });
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        bus.addListener(HighGear::shot);
        bus.addListener((LevelTickEvent.Post e) -> { if (!DUE.isEmpty() && e.getLevel() instanceof ServerLevel w) due(w, w.getGameTime()); });
        bus.addListener((LevelTickEvent.Post e) -> { if (!(SOON.isEmpty() && STEPS.isEmpty() && GONGS.isEmpty()) && e.getLevel() instanceof ServerLevel w) { soon(w); steps(w); gongs(w); } });
        bus.addListener((LevelTickEvent.Post e) -> { if (!(LURES.isEmpty() && ASLEEP.isEmpty()) && e.getLevel() instanceof ServerLevel w && w.getGameTime() % 5 == 0) { lures(w); dreams(w); } });
    }
    private static void sound(ServerPlayer p, SoundEvent s, float loud, float pitch) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, loud, pitch); }
    private static void tell(ServerPlayer p, String text) { p.sendOverlayMessage(Component.literal(text).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)); }
    /** Whoever this player's gear may harm. */
    static List<LivingEntity> foes(ServerPlayer p, Vec3 at, double r) { return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> BossItem.foe(p, e) && e.position().distanceTo(at) < r + e.getBbWidth() * .5 && (e instanceof Enemy || e instanceof ServerPlayer || e == p.getLastHurtMob() || e instanceof Mob m && m.getTarget() == p)); }
    /** A little more harm right after a blow, as it is written. */
    static void extra(ServerPlayer p, ServerLevel w, LivingEntity foe, float much, Element element) {
        if (busy || !foe.isAlive()) return;
        DamageSource s = w.damageSources().indirectMagic(p, p); Hit.of(s).element(element);
        busy = true; foe.damageCooldownTime = 0; try { Might.exact(() -> foe.hurtServer(w, s, much)); } finally { busy = false; }
    }

    private static void coming(LivingIncomingDamageEvent e) {
        DamageSource s = e.getSource(); if (busy || e.getAmount() <= 0) return;
        if (s.getEntity() instanceof ServerPlayer by && by != e.getEntity() && s.is(DamageTypes.PLAYER_ATTACK)) {
            Long until = ASLEEP.remove(e.getEntity()); if (until != null && until > by.level().getGameTime()) { e.setAmount(e.getAmount() * 1.5f); e.getEntity().removeEffect(MobEffects.SLOWNESS); tell(by, "Rude awakening!"); }
            int k = KITS.containsKey(by) ? kit(by).song - by.tickCount : -1;
            if (k > 0 && by.getAttackStrengthScale(.5f) > .8f) { int off = (SONG - k) % BEAT; if (Math.min(off, BEAT - off) <= OFF) { e.setAmount(e.getAmount() * 1.35f); sound(by, SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.4f); tell(by, "On the beat!"); } }
        }
        if (!(e.getEntity() instanceof ServerPlayer p) || !KITS.containsKey(p) || !(s.getEntity() instanceof LivingEntity by) || by == p) return;
        Kit t = kit(p);
        if (t.court > p.tickCount && t.pigeons > 0 && e.getAmount() >= 1) {
            e.setCanceled(true); t.pigeons--; sound(p, SoundEvents.PARROT_HURT, 1, 1.3f); tell(p, t.pigeons == 0 ? "The last pigeon took it" : "A pigeon took it! " + t.pigeons + " left");
            p.level().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.FEATHER))), p.getX(), p.getY() + 1.6, p.getZ(), 12, .4, .3, .4, .1); return;
        }
        if (t.mirror > p.tickCount) {
            float half = e.getAmount() * .5f; e.setAmount(half); sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.5f);
            DamageSource back = p.damageSources().thorns(p); busy = true; try { Might.exact(() -> by.hurtServer(p.level(), back, half)); } finally { busy = false; }
        }
    }
    private static void tick(ServerPlayer p) {
        Kit t = KITS.get(p); if (t == null) return; ServerLevel w = p.level(); int now = p.tickCount;
        if (t.song > now && (SONG - (t.song - now)) % BEAT == 0) { sound(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.6f, .9f); SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0x9fe8ff, 1.2f, 6, null, 0, Vfx.Theme.SOUND); }
        if (t.cloud == now) { t.cloud = -1; burst(p, w); } else if (t.cloud > now && now % 2 == 0) { double a = now * .5; w.sendParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(a), p.getY() + .4 + now % 9 * .15, p.getZ() + Math.sin(a), 1, .1, .1, .1, 0); }
        if (t.trail > now) stride(p);
        if (t.gale > now) spin(p, w, t.gale - now);
        if (t.bounce > now) hop(p, w, t);
        if (t.refuse > now && now % 2 == 0) { double a = now * .6; w.sendParticles(ParticleTypes.WAX_ON, p.getX() + Math.cos(a) * 1.3, p.getY() + 1, p.getZ() + Math.sin(a) * 1.3, 1, 0, .5, 0, 0); }
        if (t.mirror > now && now % 3 == 0) { double a = now * .3; w.sendParticles(ParticleTypes.END_ROD, p.getX() + Math.cos(a), p.getY() + 1, p.getZ() + Math.sin(a), 1, 0, .2, 0, 0); }
        if (t.court > now) for (int i = 0; i < t.pigeons; i++) { double a = now * .18 + i * Math.PI * 2 / 3; w.sendParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(a) * 1.1, p.getY() + 1.9, p.getZ() + Math.sin(a) * 1.1, 0, 0, 0, 0, 0); }
    }

    // ---- the Pallbearer ---------------------------------------------------------------------------------------
    static boolean dig(ServerPlayer p, ServerLevel w, ItemStack stack) {
        float sum = 0; for (Wound x : kit(p).wounds) if (p.tickCount - x.at < DEPTH) sum += x.much;
        if (p.getHealth() >= p.getMaxHealth()) { tell(p, "You are not hurt"); return false; }
        kit(p).wounds.clear(); p.heal(Math.max(2, sum * .5f)); sound(p, SoundEvents.SOUL_ESCAPE.value(), 2, .8f); sound(p, SoundEvents.SHOVEL_FLATTEN.value(), 1, .7f); w.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + .6, p.getZ(), 24, .5, .5, .5, .04); return true;
    }
    static void bury(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!foe.isDeadOrDying() || foe.getMaxHealth() < 10) return;
        p.heal(p.getMaxHealth() * .1f); w.sendParticles(ParticleTypes.SOUL, foe.getX(), foe.getY() + .8, foe.getZ(), 12, .3, .4, .3, .03); sound(p, SoundEvents.SHOVEL_FLATTEN.value(), 1, .6f);
    }
    static boolean wake(ServerPlayer p, ServerLevel w, ItemStack stack) {
        int n = 0; for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24), e -> e instanceof Enemy && e.isAlive())) { e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false)); n++; }
        tell(p, n == 0 ? "Nobody is here" : n == 1 ? "One monster is near" : n + " monsters are near"); sound(p, SoundEvents.CANDLE_EXTINGUISH, 2, .6f); SpellFx.spawn(w, p.position().add(0, .2, 0), SpellFx.RING, 0x6fe3e8, 12, 16, null, 0, Vfx.Theme.LIGHT); return true;
    }

    // ---- Copycat ----------------------------------------------------------------------------------------------
    static boolean mirror(ServerPlayer p, ServerLevel w, ItemStack stack) { kit(p).mirror = p.tickCount + MIRROR; sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 2, .7f); SpellFx.spawn(w, p.position().add(0, 1, 0), SpellFx.FLASH, 0xffe9a8, 1.4f, 8, null, 0, Vfx.Theme.LIGHT); return true; }
    static void twice(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy || ++kit(p).combo % 3 != 0) return;
        extra(p, w, foe, 3, Element.NONE); sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.5f); w.sendParticles(ParticleTypes.SWEEP_ATTACK, foe.getX(), foe.getY(.6), foe.getZ(), 1, 0, 0, 0, 0);
    }
    static boolean vanish(ServerPlayer p, ServerLevel w, ItemStack stack) {
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false)); forget(p, w, 16);
        w.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 50, .5, .8, .5, .03); sound(p, SoundEvents.GLASS_BREAK, 1, 1.3f); return true;
    }
    private static void forget(ServerPlayer p, ServerLevel w, double r) { for (Mob m : w.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r), m -> m.getTarget() == p && !Bosses.is(m) && m.getMaxHealth() < 150)) { m.setTarget(null); m.setLastHurtByMob(null); m.getNavigation().stop(); } }

    // ---- Deadbolt ---------------------------------------------------------------------------------------------
    static boolean chain(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = BossItem.foes(p, 5); all.removeIf(e -> e instanceof net.minecraft.world.entity.animal.Animal); if (all.isEmpty()) { tell(p, "Nobody near enough"); return false; }
        for (LivingEntity e : all) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, e instanceof ServerPlayer ? 30 : 60, 6, false, false), p); e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_CHAIN.defaultBlockState()), e.getX(), e.getY(.5), e.getZ(), 30, e.getBbWidth() * .6, e.getBbHeight() * .3, e.getBbWidth() * .6, .02);
        }
        SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.ZONE, 0xffc23d, 5, 14, null, 0, Vfx.Theme.PHYSICAL); sound(p, SoundEvents.CHAIN_PLACE, 2, .6f); return true;
    }
    static void cut(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && !busy && foe.getArmorValue() > 0) { extra(p, w, foe, 4, Element.NONE); sound(p, SoundEvents.ANVIL_LAND, .4f, 1.7f); } }
    static boolean spring(ServerPlayer p, ServerLevel w, ItemStack stack) {
        if (!p.onGround()) { tell(p, "You need the ground for that"); return false; }
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90, 0, false, false)); Boss.shove(p, new Vec3(p.getLookAngle().x * .3, 1.15, p.getLookAngle().z * .3));
        sound(p, SoundEvents.SLIME_BLOCK_HIT, 2, 1.4f); w.sendParticles(ParticleTypes.POOF, p.getX(), p.getY(), p.getZ(), 16, .3, .05, .3, .05); return true;
    }

    // ---- Coo d'État -------------------------------------------------------------------------------------------
    static boolean court(ServerPlayer p, ServerLevel w, ItemStack stack) { Kit t = kit(p); t.court = p.tickCount + COURT; t.pigeons = 3; sound(p, SoundEvents.PARROT_AMBIENT, 2, .6f); tell(p, "Three pigeons guard you"); return true; }
    static void finish(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && !busy && foe.isAlive() && foe.getHealth() < foe.getMaxHealth() * .3f) { extra(p, w, foe, 5, Element.NONE); sound(p, SoundEvents.PLAYER_ATTACK_CRIT, 1, .7f); } }
    static boolean crumbs(ServerPlayer p, ServerLevel w, ItemStack stack) { LURES.add(new Lure(w, p.position(), w.getGameTime() + 100, p, true)); forget(p, w, 14); sound(p, SoundEvents.CROP_PLANTED, 2, .8f); return true; }
    private static void lures(ServerLevel w) {
        LURES.removeIf(l -> l.w == w && l.until < w.getGameTime());
        for (Lure l : LURES) if (l.w == w) {
            if (!l.bread) w.sendParticles(ParticleTypes.NOTE, l.at.x, l.at.y + 1.4, l.at.z, 2, .4, .3, .4, 1); else w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.BREAD))), l.at.x, l.at.y + .1, l.at.z, 5, .5, .05, .5, .02);
            for (Mob m : w.getEntitiesOfClass(Mob.class, new AABB(l.at, l.at).inflate(14), m -> m instanceof Enemy && !Bosses.is(m) && m.getMaxHealth() < 150)) { if (m.getTarget() == l.by) { m.setTarget(null); m.setLastHurtByMob(null); } m.getNavigation().moveTo(l.at.x, l.at.y, l.at.z, 1.1); }
        }
    }

    // ---- Kettledrum -------------------------------------------------------------------------------------------
    static boolean beat(ServerPlayer p, ServerLevel w, ItemStack stack) { kit(p).song = p.tickCount + SONG; tell(p, "Hit on the beat"); return true; }
    static void jump(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; int n = 0;
        for (LivingEntity e : foes(p, foe.position(), 5)) if (e != foe && n++ < 2) {
            Vec3 a = foe.getBoundingBox().getCenter(), d = e.getBoundingBox().getCenter().subtract(a); SpellFx.spawn(w, a, SpellFx.BEAM, 0x9fe8ff, .1f, 5, d.normalize(), (float) d.length(), Vfx.Theme.LIGHTNING); extra(p, w, e, 3, Element.LIGHTNING);
        }
        if (n > 0) sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, .5f, 1.8f);
    }
    static boolean strike(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 at = p.pick(24, 1, false).getLocation(); Kettledrum.bolt(w, at); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.RING, 0x9fe8ff, 3, 10, null, 0, Vfx.Theme.LIGHTNING);
        for (LivingEntity e : foes(p, at, 3)) BossItem.harm(p, e, 8, Element.LIGHTNING); return true;
    }
    // ---- Weathercock ------------------------------------------------------------------------------------------
    static boolean blow(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot()); for (LivingEntity e : foes(p, p.position(), 8)) Boss.shove(e, way.scale(Bosses.is(e) ? .2 : 1.5).add(0, .5, 0));
        for (int i = 0; i < 60; i++) { double a = w.getRandom().nextDouble() * Math.PI * 2, r = w.getRandom().nextDouble() * 7; w.sendParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(a) * r, p.getY() + .3 + w.getRandom().nextDouble() * 1.6, p.getZ() + Math.sin(a) * r, 0, way.x, .1, way.z, .8); }
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, false)); sound(p, SoundEvents.ENDER_DRAGON_FLAP, 1.5f, 1.2f); return true;
    }
    static void peck(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && !busy && foe.getHealth() > p.getHealth()) { extra(p, w, foe, 4, Element.NONE); sound(p, SoundEvents.COPPER_HIT, 1, 1.3f); } }
    static boolean egg(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity who = BossItem.aim(p, 24); Vec3 eye = p.getEyePosition(), at = who != null ? who.getBoundingBox().getCenter() : p.pick(24, 1, false).getLocation(), d = at.subtract(eye); int n = (int) (d.length() * 2);
        for (int i = 2; i < n; i++) { Vec3 q = eye.add(d.scale(i / (double) n)); w.sendParticles(ParticleTypes.WAX_ON, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
        w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0); w.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 20, .4, .4, .4, .15); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.TURTLE_EGG_BREAK, SoundSource.PLAYERS, 2, .7f);
        for (LivingEntity e : foes(p, at, 3)) { BossItem.harm(p, e, 7, Element.WIND); Vec3 off = e.position().subtract(at).multiply(1, 0, 1); if (!Bosses.is(e)) Boss.shove(e, (off.lengthSqr() < .05 ? d.multiply(1, 0, 1).normalize() : off.normalize()).scale(.8).add(0, .3, 0)); }
        return true;
    }

    // ---- Curfew -----------------------------------------------------------------------------------------------
    static boolean sleep(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = BossItem.foes(p, 8); all.removeIf(e -> e instanceof net.minecraft.world.entity.animal.Animal); if (all.isEmpty()) { tell(p, "Nobody to read to"); return false; }
        for (LivingEntity e : all) {
            int t = e instanceof ServerPlayer ? 30 : 80; ASLEEP.put(e, w.getGameTime() + t); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, t, 6, false, false), p);
            w.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY() + e.getBbHeight() + .3, e.getZ(), 4, .3, .2, .3, 0);
        }
        dreams(w); SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.ZONE, 0xffc85a, 8, 14, null, 0, Vfx.Theme.LIGHT); sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 2, .6f); return true;
    }
    /** Nobody who sleeps is after anyone. */
    private static void dreams(ServerLevel w) {
        ASLEEP.entrySet().removeIf(e -> e.getKey().level() == w && (e.getValue() < w.getGameTime() || !e.getKey().isAlive()));
        for (LivingEntity e : ASLEEP.keySet()) if (e.level() == w) { if (e instanceof Mob m && !Bosses.is(m)) { m.setTarget(null); m.setLastHurtByMob(null); m.getNavigation().stop(); } w.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + e.getBbHeight() + .2, e.getZ(), 0, .1, .15, 0, .2); }
    }
    static void dark(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && !busy && w.getMaxLocalRawBrightness(foe.blockPosition()) <= 7) { extra(p, w, foe, 4, Element.DARKNESS); w.sendParticles(ParticleTypes.SQUID_INK, foe.getX(), foe.getY(.6), foe.getZ(), 8, .2, .3, .2, .05); } }
    static boolean syrup(ServerPlayer p, ServerLevel w, ItemStack stack) { p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 102, 2, false, false)); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600, 0, false, false)); sound(p, SoundEvents.HONEY_DRINK.value(), 1, 1); return true; }

    // ---- Cumulonimbaa -----------------------------------------------------------------------------------------
    static boolean cloud(ServerPlayer p, ServerLevel w, ItemStack stack) { p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, false, false)); kit(p).cloud = p.tickCount + 200; w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 40, .6, .6, .6, .03); sound(p, SoundEvents.WOOL_PLACE, 2, .7f); return true; }
    private static void burst(ServerPlayer p, ServerLevel w) {
        SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0xbfe8ff, 5, 10, null, 0, Vfx.Theme.PHYSICAL); sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 1.4f);
        for (LivingEntity e : foes(p, p.position(), 5)) { BossItem.harm(p, e, 6, Element.LIGHTNING); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY(.5), e.getZ(), 14, .3, .5, .3, .1); }
    }
    static void lamb(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy || ++kit(p).swings % 3 != 0) return; Vec3 at = foe.position(); Kettledrum.bolt(w, at);
        extra(p, w, foe, 4, Element.LIGHTNING); for (LivingEntity e : foes(p, at, 3)) if (e != foe) extra(p, w, e, 4, Element.LIGHTNING);
    }
    static boolean lining(ServerPlayer p, ServerLevel w, ItemStack stack) {
        float gone = p.getMaxHealth() - p.getHealth(); if (gone <= 0) { tell(p, "You are not hurt"); return false; }
        boolean wet = w.isRainingAt(p.blockPosition().above()); p.heal(gone * (wet ? 2 : 1) / 3f); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 16, .4, .6, .4, .03); sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.2f); return true;
    }
    // ---- the Raccoonteur --------------------------------------------------------------------------------------
    static boolean swap(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity e = BossItem.aim(p, 20); if (e == null) { tell(p, "Look at a foe"); return false; }
        if (Bosses.is(e) || e.getMaxHealth() >= 150 && !(e instanceof ServerPlayer) || e.isPassenger() || e.isVehicle() || e.getBbWidth() > 2) { tell(p, "Too big to fit under a cup"); return false; }
        Vec3 mine = p.position(), his = e.position(); float yaw = p.getYRot(), pitch = p.getXRot();
        if (!w.noCollision(e, e.getBoundingBox().move(mine.subtract(his)).deflate(.05)) || !w.noCollision(p, p.getBoundingBox().move(his.subtract(mine)).deflate(.05))) { tell(p, "No room"); return false; }
        for (Vec3 q : new Vec3[]{mine, his}) w.sendParticles(ParticleTypes.LARGE_SMOKE, q.x, q.y + 1, q.z, 24, .4, .7, .4, .02);
        if (e instanceof ServerPlayer o) o.connection.teleport(mine.x, mine.y, mine.z, o.getYRot(), o.getXRot()); else e.teleportTo(mine.x, mine.y, mine.z);
        p.connection.teleport(his.x, his.y, his.z, yaw + 180, pitch); p.resetFallDistance(); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, false, false), p); sound(p, SoundEvents.ENDERMAN_TELEPORT, 1, 1.4f); return true;
    }
    static void behind(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy || Vec3.directionFromRotation(0, foe.getYHeadRot()).dot(p.position().subtract(foe.position()).multiply(1, 0, 1).normalize()) > .2) return;
        extra(p, w, foe, (float) HighBosses.RACCOONTEUR.gear(5), Element.NONE); sound(p, SoundEvents.PLAYER_ATTACK_CRIT, 1, 1.4f); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY(.7), foe.getZ(), 10, .2, .2, .2, .2);
    }
    static boolean away(ServerPlayer p, ServerLevel w, ItemStack stack) { p.removeEffect(MobEffects.SLOWNESS); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 2, false, false)); w.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + .2, p.getZ(), 24, .4, .1, .4, .05); sound(p, SoundEvents.BUNDLE_DROP_CONTENTS, 2, .8f); return true; }

    // ---- Moomentum --------------------------------------------------------------------------------------------
    static boolean blaze(ServerPlayer p, ServerLevel w, ItemStack stack) { Kit t = kit(p); t.trail = p.tickCount + 100; t.step = p.position().add(0, 9, 0); sound(p, SoundEvents.BELL_BLOCK, 2, 1.2f); tell(p, "Run!"); return true; }
    static void rush(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full || busy) return; p.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 1, false, false)); }
    static void stride(ServerPlayer p) { Kit t = kit(p); ServerLevel w = p.level(); if (p.onGround() && p.position().distanceTo(t.step) > 1.5) { t.step = p.position(); STEPS.add(new Step(w.getGameTime() + 20, p, w, t.step)); SpellFx.spawn(w, t.step.add(0, .1, 0), SpellFx.RING, 0xffa84c, 1.8f, 20, null, 0, Vfx.Theme.SOUND); } }
    /** For the launch test: how many blasts are waiting, and all of them now. */
    static int trail(ServerLevel w) { return (int) STEPS.stream().filter(s -> s.w == w).count(); }
    static void boom(ServerLevel w) { STEPS.replaceAll(s -> new Step(0, s.by, s.w, s.pos)); steps(w); }
    private static void steps(ServerLevel w) {
        for (Step s : List.copyOf(STEPS)) if (s.w == w) {
            if (!s.by.isRemoved() && s.by.level() == w && s.at > w.getGameTime()) continue; STEPS.remove(s); if (s.by.isRemoved() || s.by.level() != w) continue;
            w.sendParticles(ParticleTypes.FLAME, s.pos.x, s.pos.y + .3, s.pos.z, 20, .5, .3, .5, .06); w.sendParticles(ParticleTypes.EXPLOSION, s.pos.x, s.pos.y + .4, s.pos.z, 1, 0, 0, 0, 0); w.playSound(null, net.minecraft.core.BlockPos.containing(s.pos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, .5f, 1.6f);
            for (LivingEntity e : foes(s.by, s.pos, 1.8)) BossItem.harm(s.by, e, (float) HighBosses.MOOMENTUM.gear(4), Element.FIRE);
        }
    }
    static boolean milk(ServerPlayer p, ServerLevel w, ItemStack stack) { for (var e : List.copyOf(p.getActiveEffects())) if (!e.getEffect().value().isBeneficial()) p.removeEffect(e.getEffect()); p.heal(4); sound(p, SoundEvents.GENERIC_DRINK.value(), 1, 1.2f); return true; }
    private static void soon(ServerLevel w) {
        for (Soon s : List.copyOf(SOON)) if (s.w == w) {
            if (!s.foe.isAlive() || s.by.isRemoved() || s.by.level() != w || s.foe.level() != w) { SOON.remove(s); continue; }
            if (s.at > w.getGameTime()) { if ((s.at - w.getGameTime()) % 5 == 0) w.sendParticles(ParticleTypes.FLAME, s.foe.getX(), s.foe.getY() + s.foe.getBbHeight() + .4, s.foe.getZ(), 4, .1, .1, .1, .01); continue; }
            SOON.remove(s); Vec3 at = s.foe.getBoundingBox().getCenter();
            s.foe.damageCooldownTime = 0; BossItem.harm(s.by, s.foe, (float) HighBosses.BILL.gear(9), Element.FIRE); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, .2, .2, .2, 0); w.playSound(null, s.foe.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1, 1.3f);
        }
    }

    // ---- Bill -------------------------------------------------------------------------------------------------
    static boolean refuse(ServerPlayer p, ServerLevel w, ItemStack stack) { kit(p).refuse = p.tickCount + 100; sound(p, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 2, .7f); tell(p, "Nothing gets delivered"); return true; }
    private static void shot(net.neoforged.neoforge.event.entity.ProjectileImpactEvent e) {
        if (!(e.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit) || !(hit.getEntity() instanceof ServerPlayer p) || !KITS.containsKey(p) || kit(p).refuse <= p.tickCount) return;
        var shot = e.getProjectile(); var from = shot.getOwner(); if (from == p) return; e.setCanceled(true);
        Vec3 v = shot.getDeltaMovement(); double speed = Math.max(1, v.length()); Vec3 way = from != null ? from.getBoundingBox().getCenter().subtract(shot.position()).normalize().add(0, .06, 0) : v.normalize().scale(-1);
        shot.setOwner(p); shot.setPos(shot.position().add(way.scale(1.2))); shot.setDeltaMovement(way.scale(speed)); shot.needsSync = true; sound(p, SoundEvents.SHIELD_BLOCK.value(), 1, 1.5f);
    }
    static void open(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        Kit t = kit(p); if (!full || busy) return; if (t.last == null || t.last.get() != foe) { t.last = new java.lang.ref.WeakReference<>(foe); t.row = 0; return; }
        t.row = Math.min(4, t.row + 1); extra(p, w, foe, t.row, Element.NONE); if (t.row == 4) sound(p, SoundEvents.BOOK_PAGE_TURN, 2, 1.5f);
    }
    static boolean notice(ServerPlayer p, ServerLevel w, ItemStack stack) { LivingEntity e = BossItem.aim(p, 24); if (e == null) { tell(p, "Look at a foe"); return false; } SOON.add(new Soon(w.getGameTime() + 40, p, w, e)); sound(p, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 2, .8f); return true; }

    // ---- Knightmare --------------------------------------------------------------------------------------------
    static boolean jump(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 from = p.position(), d = Vec3.directionFromRotation(0, p.getYRot()), to = null; var aim = w.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(40)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        double far = aim.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 10 : Math.min(10, aim.getLocation().subtract(from).horizontalDistance());
        for (double k = Math.max(0, far); to == null && k >= 0; k -= .5) { Vec3 q = from.add(d.scale(k)); double y = Place.search(w, q, 5, 8); if (!Double.isNaN(y) && w.noCollision(p, p.getBoundingBox().move(q.x - from.x, y - from.y, q.z - from.z).deflate(.05))) to = new Vec3(q.x, y, q.z); }
        if (to == null) { tell(p, "No square to land on"); return false; }
        for (int i = 1; i < 12; i++) { Vec3 q = from.lerp(to, i / 12.0).add(0, Math.sin(i / 12.0 * Math.PI) * 3, 0); w.sendParticles(ParticleTypes.CLOUD, q.x, q.y + .5, q.z, 3, .2, .2, .2, .01); }
        p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot()); p.resetFallDistance(); SpellFx.spawn(w, to.add(0, .1, 0), SpellFx.RING, 0xffa850, 3, 10, null, 0, Vfx.Theme.PHYSICAL); w.playSound(null, net.minecraft.core.BlockPos.containing(to), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1, .8f);
        for (LivingEntity e : foes(p, to, 3)) BossItem.harm(p, e, (float) HighBosses.KNIGHTMARE.gear(6), Element.EARTH); return true;
    }
    static void underdog(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy || p.getHealth() >= p.getMaxHealth() * .5f) return;
        extra(p, w, foe, (float) HighBosses.KNIGHTMARE.gear(3), Element.NONE); sound(p, SoundEvents.PLAYER_ATTACK_CRIT, 1, .8f); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY(.7), foe.getZ(), 12, .3, .3, .3, .2);
    }

    // ---- Ding Bat ---------------------------------------------------------------------------------------------
    static boolean dine(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var aim = w.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(12)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        Vec3 q = aim.getLocation().subtract(p.getLookAngle().scale(.4)), at = new Vec3(q.x, Place.floor(w, q, 1, 8), q.z);
        LURES.add(new Lure(w, at, w.getGameTime() + 80, p, false)); GONGS.add(new Step(w.getGameTime() + 80, p, w, at)); forget(p, w, 14); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 3, 1); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0xffb048, 4, 80, null, 0, Vfx.Theme.SOUND); return true;
    }
    /** For the launch test: lets every dinner bell go off now. */
    static void gong(ServerLevel w) { GONGS.replaceAll(s -> new Step(0, s.by, s.w, s.pos)); gongs(w); }
    private static void gongs(ServerLevel w) {
        for (Step s : List.copyOf(GONGS)) if (s.w == w) {
            if (s.by.isRemoved() || s.by.level() != w) { GONGS.remove(s); continue; } if (s.at > w.getGameTime()) { if ((s.at - w.getGameTime()) % 20 == 0) w.playSound(null, net.minecraft.core.BlockPos.containing(s.pos), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2, 1); continue; }
            GONGS.remove(s); SpellFx.spawn(w, s.pos.add(0, .1, 0), SpellFx.RING, 0xffb048, 4, 12, null, 0, Vfx.Theme.SOUND); w.sendParticles(ParticleTypes.EXPLOSION, s.pos.x, s.pos.y + .8, s.pos.z, 3, 1, .4, 1, 0); w.playSound(null, net.minecraft.core.BlockPos.containing(s.pos), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 4, .5f);
            for (LivingEntity e : foes(s.by, s.pos, 4)) BossItem.harm(s.by, e, (float) HighBosses.DINGBAT.gear(9), Element.SOUND);
        }
    }
    static void quiet(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && !busy && p.isShiftKeyDown()) { extra(p, w, foe, (float) HighBosses.DINGBAT.gear(5), Element.NONE); sound(p, SoundEvents.BELL_BLOCK, 1, 1.5f); } }
    static boolean hush(ServerPlayer p, ServerLevel w, ItemStack stack) { p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 240, 0, false, false)); forget(p, w, 24); w.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 16, .4, .6, .4, .02); sound(p, SoundEvents.GENERIC_EAT.value(), 1, 1.2f); return true; }

    // ---- Gustav -----------------------------------------------------------------------------------------------
    static boolean gale(ServerPlayer p, ServerLevel w, ItemStack stack) { kit(p).gale = p.tickCount + 121; sound(p, SoundEvents.BREEZE_INHALE, 2, .7f); return true; }
    /** One tick of the storm round a player, {@code left} ticks before its end. */
    static void spin(ServerPlayer p, ServerLevel w, int left) {
        for (int i = 0; i < 5; i++) { double a = i * Math.PI * .4 + left * .35, r = 3 + i * .9; w.sendParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(a) * r, p.getY() + .3 + i * .4, p.getZ() + Math.sin(a) * r, 0, Math.sin(a), 0, -Math.cos(a), .5); }
        if (left % 4 != 0) return; boolean bites = left % 20 == 0; if (bites) sound(p, SoundEvents.BREEZE_SHOOT, 1, .9f);
        for (LivingEntity e : foes(p, p.position(), 7)) {
            if (!Bosses.is(e)) { Vec3 c = e.position().subtract(p.position()).multiply(1, 0, 1); c = c.lengthSqr() < .01 ? new Vec3(1, 0, 0) : c.normalize(); e.setDeltaMovement(new Vec3(c.z * .5, .08, -c.x * .5).add(c.scale(.12))); e.needsSync = true; }
            if (bites) BossItem.harm(p, e, (float) HighBosses.GUSTAV.gear(2), Element.WIND);
        }
    }
    static void seat(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return;
        if (!foe.onGround()) { extra(p, w, foe, (float) HighBosses.GUSTAV.gear(5), Element.WIND); sound(p, SoundEvents.SHIELD_BREAK.value(), 1, .8f); }
        if (!Bosses.is(foe) && foe.isAlive()) { foe.push(0, .55, 0); foe.needsSync = true; }
    }
    static boolean wind(ServerPlayer p, ServerLevel w, ItemStack stack) { eternia.artisans.PlayerPoints.restoreStamina(p, Math.round(eternia.artisans.PlayerPoints.staminaMax(p) * .5f)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, false, false)); w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .6, .4, .08); sound(p, SoundEvents.BREEZE_JUMP, 1, 1.2f); return true; }
    /** Everything that lies about comes along, except what somebody has just thrown away. */
    static void gather(ServerPlayer p, ServerLevel w) {
        for (var e : w.getEntities(p, p.getBoundingBox().inflate(12), e -> e instanceof net.minecraft.world.entity.ExperienceOrb || e instanceof net.minecraft.world.entity.item.ItemEntity i && !i.hasPickUpDelay() && p.getInventory().getSlotWithRemainingSpace(i.getItem()) + p.getInventory().getFreeSlot() > -2)) {
            Vec3 d = p.position().add(0, .8, 0).subtract(e.position()); double l = d.length(); if (l < 1) continue; e.setDeltaMovement(d.scale(Math.min(.7, .2 + l * .06) / l).add(0, .08, 0)); e.needsSync = true;
        }
    }

    // ---- Wrap Star --------------------------------------------------------------------------------------------
    static boolean song(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = foes(p, p.position(), 10); if (all.isEmpty()) { tell(p, "Nobody in the audience"); return false; } int n = 0;
        for (LivingEntity e : all) {
            if (n++ >= 5) break; Vec3 from = p.position().add(0, 1, 0), d = e.getBoundingBox().getCenter().subtract(from); SpellFx.spawn(w, from, SpellFx.CORD, 0xf0e0b8, .2f, 12, d.normalize(), (float) d.length(), Vfx.Theme.PHYSICAL);
            int t = e instanceof ServerPlayer ? 30 : 80; if (!Bosses.is(e)) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, t, 6, false, false), p); e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0); } DUE.add(new Due(w.getGameTime() + t, p, w, () -> snap(p, w, e)));
        }
        sound(p, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 2, .8f); return true;
    }
    static void drop(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy || ++kit(p).mic % 3 != 0) return; Vec3 at = foe.position(); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.RING, 0xffcf50, 4, 10, null, 0, Vfx.Theme.SOUND); sound(p, SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.5f);
        for (LivingEntity e : foes(p, at, 4)) extra(p, w, e, (float) HighBosses.WRAPSTAR.gear(4), Element.SOUND);
    }
    /** For the launch test: everything that is due happens now. */
    static void due(ServerLevel w) { due(w, Long.MAX_VALUE); }
    private static void due(ServerLevel w, long now) {
        for (Due d : List.copyOf(DUE)) { if (d.by.isRemoved() || d.by.level() != d.w) { DUE.remove(d); continue; } if (d.w != w || d.at > now) continue; DUE.remove(d); d.what.run(); }
    }
    private static void snap(ServerPlayer p, ServerLevel w, LivingEntity e) { if (!e.isAlive() || e.level() != w) return; BossItem.harm(p, e, (float) HighBosses.WRAPSTAR.gear(7), Element.NONE); w.sendParticles(ParticleTypes.POOF, e.getX(), e.getY(.5), e.getZ(), 14, .3, .5, .3, .04); w.playSound(null, e.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 2, .7f); }

    // ---- Vincent van Gecko ------------------------------------------------------------------------------------
    static boolean paint(ServerPlayer p, ServerLevel w, ItemStack stack) {
        int c = kit(p).colour++ % 3; Vec3 way = Vec3.directionFromRotation(0, p.getYRot()); var dye = new net.minecraft.core.particles.DustParticleOptions(VanGecko.TINT[c], 2);
        for (int i = 1; i <= 24; i++) { Vec3 q = p.position().add(way.scale(i * .5)); w.sendParticles(dye, q.x, q.y + .2, q.z, 6, .5, .1, .5, 0); }
        for (LivingEntity e : foes(p, p.position().add(way.scale(6)), 7.5)) {
            Vec3 d = e.position().subtract(p.position()); double far = d.x * way.x + d.z * way.z; if (far < 0 || far > 12.5 || d.subtract(way.scale(far)).horizontalDistance() > 1.3 + e.getBbWidth() * .5 || Math.abs(d.y) > 3) continue;
            BossItem.harm(p, e, (float) HighBosses.VANGECKO.gear(6), c == 0 ? Element.FIRE : c == 1 ? Element.ICE : Element.LIGHT);
            if (c == 0) e.igniteForSeconds(5); else if (c == 1) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, e instanceof ServerPlayer ? 30 : 80, 2), p); else { e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0), p); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), p); }
        }
        sound(p, SoundEvents.SLIME_BLOCK_PLACE, 2, .8f); return true;
    }
    static void coat(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; Kit t = kit(p); if (t.canvas == null || t.canvas.get() != foe) { t.canvas = new java.lang.ref.WeakReference<>(foe); t.coats = 0; }
        var dye = new net.minecraft.core.particles.DustParticleOptions(VanGecko.TINT[t.coats % 3], 1.8f); w.sendParticles(dye, foe.getX(), foe.getY(.6), foe.getZ(), 16, foe.getBbWidth() * .5, foe.getBbHeight() * .3, foe.getBbWidth() * .5, 0);
        if (++t.coats % 3 == 0) { extra(p, w, foe, (float) HighBosses.VANGECKO.gear(6), Element.NONE); sound(p, SoundEvents.SLIME_BLOCK_BREAK, 1.5f, .8f); SpellFx.spawn(w, foe.getBoundingBox().getCenter(), SpellFx.FLASH, 0xffffff, 1.2f, 6, null, 0, Vfx.Theme.PHYSICAL); }
    }
    static boolean thinner(ServerPlayer p, ServerLevel w, ItemStack stack) { for (var e : List.copyOf(p.getActiveEffects())) if (e.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) p.removeEffect(e.getEffect()); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, false, false)); sound(p, SoundEvents.BOTTLE_EMPTY, 1, 1); return true; }

    // ---- Ursa -------------------------------------------------------------------------------------------------
    static void star(ServerLevel w, Vec3 at) { for (int i = 0; i < 12; i++) w.sendParticles(ParticleTypes.END_ROD, at.x + i * .25, at.y + i * .8, at.z + i * .15, 2, .08, .2, .08, 0); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.RING, 0xffe070, 2.5f, 8, null, 0, Vfx.Theme.LIGHT); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 2, .7f); }
    static boolean wish(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity who = BossItem.aim(p, 24); Vec3 at = who != null ? who.position() : p.pick(24, 1, false).getLocation(); var all = foes(p, at, 14); if (all.isEmpty()) { tell(p, "Nobody to wish upon"); return false; }
        for (int i = 0; i < 7; i++) { LivingEntity e = all.get(i % all.size()); Vec3 q = e.position(); SpellFx.spawn(w, q.add(0, .1, 0), SpellFx.ZONE, 0xffe070, 2.5f, 12 + i * 7, null, 0, Vfx.Theme.LIGHT); DUE.add(new Due(w.getGameTime() + 12 + i * 7, p, w, () -> { star(w, q); for (LivingEntity x : foes(p, q, 2.5)) BossItem.harm(p, x, (float) HighBosses.URSA.gear(4), Element.LIGHT); })); }
        sound(p, SoundEvents.BEACON_ACTIVATE, 1.5f, 1.6f); return true;
    }
    static void maul(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && !busy) { extra(p, w, foe, Math.min((float) HighBosses.URSA.gear(8), foe.getHealth() * .04f), Element.NONE); w.sendParticles(ParticleTypes.END_ROD, foe.getX(), foe.getY(.6), foe.getZ(), 5, .2, .3, .2, .05); } }

    // ---- Paige Turner -----------------------------------------------------------------------------------------
    static boolean twist(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = foes(p, p.position(), 12); if (all.isEmpty()) { tell(p, "Nobody to surprise"); return false; } var mobs = all.stream().filter(e -> e instanceof Mob && !Bosses.is(e)).map(e -> (Mob) e).toList();
        for (LivingEntity e : all) BossItem.harm(p, e, (float) HighBosses.PAIGE.gear(6), Element.NONE);
        for (int s = 0; s < 8; s++) DUE.add(new Due(w.getGameTime() + s * 20, p, w, () -> turn(mobs))); turn(mobs);
        for (LivingEntity e : all) w.sendParticles(ParticleTypes.ENCHANT, e.getX(), e.getY() + e.getBbHeight() + .6, e.getZ(), 20, .3, .3, .3, .4); SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0xffc46a, 12, 12, null, 0, Vfx.Theme.LIGHT); sound(p, SoundEvents.BOOK_PAGE_TURN, 3, .6f); return true;
    }
    /** Everybody in the story is angry with the next one. */
    private static void turn(List<Mob> all) { var left = all.stream().filter(LivingEntity::isAlive).toList(); if (left.size() < 2) { for (Mob m : left) m.setTarget(null); return; } for (int i = 0; i < left.size(); i++) { Mob o = left.get((i + 1) % left.size()); left.get(i).setLastHurtByMob(o); left.get(i).setTarget(o); } }
    static void paper(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; float each = (float) HighBosses.PAIGE.gear(6) / 3;
        for (int i = 1; i <= 3; i++) DUE.add(new Due(w.getGameTime() + i * 20, p, w, () -> { if (foe.isAlive() && foe.level() == w) { extra(p, w, foe, each, Element.NONE); w.sendParticles(ParticleTypes.DAMAGE_INDICATOR, foe.getX(), foe.getY(.7), foe.getZ(), 2, .2, .2, .2, 0); } })); sound(p, SoundEvents.BOOK_PAGE_TURN, 1, 1.7f);
    }
    static boolean spoil(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = foes(p, p.position(), 32); if (all.isEmpty()) { tell(p, "No story here"); return false; }
        for (LivingEntity e : all) { e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0), p); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0), p); } sound(p, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.5f, 1.2f); return true;
    }

    // ---- Mary O'Nette -----------------------------------------------------------------------------------------
    static boolean magic(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = foes(p, p.position(), 10); if (all.isEmpty()) { tell(p, "Nobody is listening"); return false; } float much = (float) HighBosses.MARY.gear(8);
        for (LivingEntity e : all) {
            SpellFx.spawn(w, e.position().add(0, 10, 0), SpellFx.CORD, 0xff8fb4, .1f, 14, new Vec3(0, -1, 0), 10, Vfx.Theme.PHYSICAL); if (!Bosses.is(e)) { e.setDeltaMovement(0, 1, 0); e.needsSync = true; if (e instanceof ServerPlayer o) o.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(o)); }
            DUE.add(new Due(w.getGameTime() + 24, p, w, () -> { if (!e.isAlive() || e.level() != w) return; e.resetFallDistance(); BossItem.harm(p, e, much, Element.NONE); w.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + .2, e.getZ(), 14, .4, .1, .4, .2); w.playSound(null, e.blockPosition(), SoundEvents.PLAYER_BIG_FALL, SoundSource.PLAYERS, 2, .8f); }));
        }
        tell(p, "Jump, please"); sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 3, 1.3f); return true;
    }
    static void tie(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; LivingEntity e = foes(p, foe.position(), 7).stream().filter(x -> x != foe).min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(foe))).orElse(null); if (e == null) return;
        Vec3 a = foe.getBoundingBox().getCenter(), d = e.getBoundingBox().getCenter().subtract(a); SpellFx.spawn(w, a, SpellFx.CORD, 0xff8fb4, .1f, 8, d.normalize(), (float) d.length(), Vfx.Theme.PHYSICAL); extra(p, w, e, (float) HighBosses.MARY.gear(7), Element.NONE); sound(p, SoundEvents.NOTE_BLOCK_HARP.value(), 1, 1.5f);
        if (!Bosses.is(e) && d.horizontalDistance() > 1.5) { Vec3 v = d.multiply(1, 0, 1).normalize().scale(-Math.min(.9, d.length() * .2)); e.push(v.x, .2, v.z); e.needsSync = true; }
    }
    static boolean strings(ServerPlayer p, ServerLevel w, ItemStack stack) { p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 400, 2, false, false)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false)); sound(p, SoundEvents.NOTE_BLOCK_HARP.value(), 2, 1.3f); return true; }

    // ---- Hare Apparent ----------------------------------------------------------------------------------------
    static boolean bounce(ServerPlayer p, ServerLevel w, ItemStack stack) { Kit t = kit(p); t.bounce = p.tickCount + 241; t.top = p.getY(); p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 240, 3, false, false)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 240, 0, false, false)); sound(p, SoundEvents.BEACON_ACTIVATE, 2, 1.5f); tell(p, "Jump!"); return true; }
    /** One tick of moon walking: a fall of more than a block and a half ends in a blow. */
    private static void hop(ServerPlayer p, ServerLevel w, Kit t) {
        p.resetFallDistance(); if (!p.onGround()) { t.top = Math.max(t.top, p.getY()); if (p.tickCount % 2 == 0) w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(), p.getZ(), 1, .1, 0, .1, 0); return; }
        double fell = t.top - p.getY(); t.top = p.getY(); if (fell > 1.5) thud(p, w);
    }
    static void thud(ServerPlayer p, ServerLevel w) { SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0xe8f0ff, 4, 10, null, 0, Vfx.Theme.LIGHT); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + .2, p.getZ(), 16, 1, .1, 1, .05); sound(p, SoundEvents.MACE_SMASH_GROUND, 1.2f, 1.2f); for (LivingEntity e : foes(p, p.position(), 4)) BossItem.harm(p, e, (float) HighBosses.HARE.gear(8), Element.NONE); }
    static void mash(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; var slow = foe.getEffect(MobEffects.SLOWNESS); if (slow != null && slow.getAmplifier() >= 2) { extra(p, w, foe, (float) HighBosses.HARE.gear(7), Element.NONE); sound(p, SoundEvents.MACE_SMASH_AIR, 1, .9f); }
        foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, foe instanceof ServerPlayer ? 20 : 40, 3), p); w.sendParticles(ParticleTypes.ITEM_SNOWBALL, foe.getX(), foe.getY() + .2, foe.getZ(), 8, .3, .1, .3, 0);
    }

    // ---- Wax Lyrical ------------------------------------------------------------------------------------------
    static boolean light(ServerPlayer p, ServerLevel w, ItemStack stack) {
        if (foes(p, p.position(), 14).isEmpty()) { tell(p, "Nobody here to enlighten"); return false; } float much = (float) HighBosses.WAXY.gear(4); sound(p, SoundEvents.FIRECHARGE_USE, 2, 1.2f);
        for (int i = 0; i < 8; i++) { int n = i; DUE.add(new Due(w.getGameTime() + 4 + i * 5, p, w, () -> {
            var all = foes(p, p.position(), 14); if (all.isEmpty()) return; all.sort(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))); LivingEntity e = all.get(n % Math.min(3, all.size())); double g = Math.PI / 4 * n; Vec3 a = p.position().add(Math.cos(g) * 1.2, 2, Math.sin(g) * 1.2), d = e.getBoundingBox().getCenter().subtract(a);
            for (double x = 0; x < d.length(); x += .4) { Vec3 q = a.add(d.normalize().scale(x)); w.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 1, .02, .02, .02, 0); } sound(p, SoundEvents.BLAZE_SHOOT, .7f, 1.5f); e.damageCooldownTime = 0; if (BossItem.harm(p, e, much, Element.FIRE)) e.igniteForSeconds(4);
        })); }
        return true;
    }
    static void snuff(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; if (!foe.isOnFire()) { foe.igniteForSeconds(5); w.sendParticles(ParticleTypes.FLAME, foe.getX(), foe.getY(.6), foe.getZ(), 12, .3, .4, .3, .02); return; }
        foe.clearFire(); extra(p, w, foe, (float) HighBosses.WAXY.gear(8), Element.FIRE); w.sendParticles(ParticleTypes.LARGE_SMOKE, foe.getX(), foe.getY(.7), foe.getZ(), 14, .3, .4, .3, .02); sound(p, SoundEvents.CANDLE_EXTINGUISH, 2, .7f);
    }
    static boolean idea(ServerPlayer p, ServerLevel w, ItemStack stack) { p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 900, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 900, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 900, 1, false, false)); w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 2.3, p.getZ(), 10, .1, .1, .1, .01); sound(p, SoundEvents.FLINTANDSTEEL_USE, 2, 1); return true; }

    // ---- the Statue of Limitations ----------------------------------------------------------------------------
    static boolean adjourn(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = foes(p, p.position(), 10); if (all.isEmpty()) { tell(p, "The court is empty"); return false; } SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0xffd76a, 10, 12, null, 0, Vfx.Theme.EARTH); sound(p, SoundEvents.ANVIL_LAND, 2, .6f);
        for (LivingEntity e : all) { if (!Bosses.is(e)) still(p, e, e instanceof ServerPlayer ? 30 : 80); BossItem.harm(p, e, (float) HighBosses.STATUE.gear(8), Element.NONE); } return true;
    }
    /** Rooted: no walking and no jumping. */
    private static void still(ServerPlayer p, LivingEntity e, int ticks) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 9, false, true), p); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0, false, false), p); e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0); e.needsSync = true; }
    static void verdict(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full || busy) return; Kit t = kit(p); if (++t.verdict < 4) return; t.verdict = 0; extra(p, w, foe, (float) HighBosses.STATUE.gear(13), Element.NONE); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY(.7), foe.getZ(), 24, .4, .5, .4, .3); sound(p, SoundEvents.ANVIL_LAND, 1, .9f); }
    static boolean bail(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var bad = p.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(e -> e.value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL).toList(); if (bad.isEmpty() && p.getHealth() >= p.getMaxHealth()) return false;
        bad.forEach(p::removeEffect); p.clearFire(); p.heal(8); sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1, .7f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 14, .4, .6, .4, 0); return true;
    }

    // ---- the Hot Air Buffoon ----------------------------------------------------------------------------------
    static boolean rise(ServerPlayer p, ServerLevel w, ItemStack stack) {
        for (LivingEntity e : foes(p, p.position(), 5)) if (BossItem.harm(p, e, (float) HighBosses.BUFFOON.gear(7), Element.FIRE)) e.igniteForSeconds(4);
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0, false, false)); p.setDeltaMovement(Vec3.ZERO); Boss.shove(p, new Vec3(0, 1.75, 0)); w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + .2, p.getZ(), 50, 1.4, .1, 1.4, .06); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.getX(), p.getY() + .2, p.getZ(), 10, .8, .1, .8, .02); sound(p, SoundEvents.BLAZE_SHOOT, 2, .5f); return true;
    }
    static void nail(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; Kit t = kit(p); if (t.nail - p.tickCount > 80) t.nail = 0; if (t.nail > p.tickCount) return; t.nail = p.tickCount + 80;
        if (!Bosses.is(foe)) still(p, foe, 30); extra(p, w, foe, (float) HighBosses.BUFFOON.gear(6), Element.NONE); sound(p, SoundEvents.ANVIL_PLACE, 1, .8f); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + .2, foe.getZ(), 16, .4, .1, .4, .2);
    }
    static boolean party(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = new ArrayList<>(foes(p, p.position(), 7)); LivingEntity seen = BossItem.aim(p, 7); if (seen != null && !all.contains(seen)) all.add(seen); all.removeIf(Bosses::is); if (all.isEmpty()) { tell(p, "No guests light enough"); return false; }
        for (LivingEntity e : all) { e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, e instanceof ServerPlayer ? 30 : 60, 2), p); w.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY(), e.getZ(), 8, .3, .1, .3, .02); } sound(p, SoundEvents.PUFFER_FISH_BLOW_UP, 2, 1.2f); return true;
    }

    // ---- the Pyramid Schemer ----------------------------------------------------------------------------------
    static boolean income(ServerPlayer p, ServerLevel w, ItemStack stack) {
        if (foes(p, p.position(), 8).isEmpty()) { tell(p, "Nobody here to pay you"); return false; } sound(p, SoundEvents.PLAYER_LEVELUP, 1, .7f);
        for (int i = 0; i < 10; i++) DUE.add(new Due(w.getGameTime() + 2 + 20 * i, p, w, () -> {
            var all = foes(p, p.position(), 8); int n = 0; SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0xffcc40, 8, 10, null, 0, Vfx.Theme.LIGHT);
            for (LivingEntity e : all) { e.damageCooldownTime = 0; if (!BossItem.harm(p, e, (float) HighBosses.SCHEMER.gear(2), Element.NONE)) continue; n++; Vec3 a = e.position().add(0, 1, 0), d = p.position().add(0, 1, 0).subtract(a); for (double x = 0; x < 1; x += .12) { Vec3 q = a.add(d.scale(x)); w.sendParticles(ParticleTypes.WAX_ON, q.x, q.y, q.z, 1, 0, 0, 0, 0); } }
            if (n > 0) { p.heal(Math.min(n, 4)); sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, .7f, 1.3f); }
        })); return true;
    }
    static void takeover(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, foe instanceof ServerPlayer ? 50 : 100, 0), p); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100, 0, false, false));
        w.sendParticles(ParticleTypes.WAX_ON, foe.getX(), foe.getY(.7), foe.getZ(), 8, .3, .4, .3, .1); sound(p, SoundEvents.CHAIN_PLACE, 1, 1.4f);
    }
    static boolean handshake(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity e = BossItem.aim(p, 5); if (e == null) { tell(p, "Nobody to shake hands with"); return false; } BossItem.harm(p, e, (float) HighBosses.SCHEMER.gear(12), Element.NONE);
        if (!Bosses.is(e)) Boss.shove(e, Vec3.directionFromRotation(0, p.getYRot()).scale(1.7).add(0, .6, 0)); w.sendParticles(ParticleTypes.WAX_ON, e.getX(), e.getY(.6), e.getZ(), 24, .4, .5, .4, .2); sound(p, SoundEvents.ANVIL_LAND, 1, 1.4f); return true;
    }

    // ---- Rain Supreme -----------------------------------------------------------------------------------------
    private static void flash(ServerLevel w, LivingEntity e) { SpellFx.spawn(w, e.position().add(0, 14, 0), SpellFx.BEAM, 0x9fe8ff, .5f, 8, new Vec3(0, -1, 0), 14, Vfx.Theme.LIGHTNING); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY(.6), e.getZ(), 24, .4, .5, .4, .3); w.playSound(null, e.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, .6f, 1.5f); }
    static boolean reign(ServerPlayer p, ServerLevel w, ItemStack stack) {
        if (foes(p, p.position(), 16).isEmpty()) { tell(p, "Nobody to rain on"); return false; } sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 1, 1);
        for (int i = 0; i < 8; i++) DUE.add(new Due(w.getGameTime() + 4 + 20 * i, p, w, () -> {
            var all = foes(p, p.position(), 16); if (all.isEmpty()) return; LivingEntity e = java.util.Collections.min(all, java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))); flash(w, e); e.damageCooldownTime = 0; BossItem.harm(p, e, (float) HighBosses.SUPREME.gear(6), Element.LIGHTNING);
        })); return true;
    }
    static void bolt(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; Kit t = kit(p); if (t.bolt - p.tickCount > 60) t.bolt = 0; if (t.bolt > p.tickCount && !w.isRainingAt(p.blockPosition().above())) return; t.bolt = p.tickCount + 60; flash(w, foe); extra(p, w, foe, (float) HighBosses.SUPREME.gear(9), Element.LIGHTNING);
    }
    static boolean flush(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = new ArrayList<>(foes(p, p.position(), 8)); LivingEntity seen = BossItem.aim(p, 8); if (seen != null && !all.contains(seen)) all.add(seen); if (all.isEmpty() && !p.isOnFire()) { tell(p, "Nobody to wash away"); return false; } p.clearFire();
        for (LivingEntity e : all) { BossItem.harm(p, e, (float) HighBosses.SUPREME.gear(6), Element.WATER); Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1); if (!Bosses.is(e)) Boss.shove(e, (d.lengthSqr() < .01 ? Vec3.directionFromRotation(0, p.getYRot()) : d.normalize()).scale(1.4).add(0, .45, 0)); }
        SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0x58a8f0, 8, 12, null, 0, Vfx.Theme.WATER); for (int i = 0; i < 40; i++) { double a = i * Math.PI / 20; w.sendParticles(ParticleTypes.SPLASH, p.getX() + Math.cos(a) * 3, p.getY() + .4, p.getZ() + Math.sin(a) * 3, 6, .5, .4, .5, .2); } sound(p, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, .8f); return true;
    }

    /** For the launch test. */
    static int pigeons(ServerPlayer p) { return kit(p).pigeons; }
}
