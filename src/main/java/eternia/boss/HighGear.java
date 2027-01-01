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

/** What the items of the dungeon, city and sky bosses do. PROVISIONAL BALANCE. */
final class HighGear {
    private HighGear() {}
    /** Ticks: how far back Grave Concern digs, how long the mirror, the pigeons and the metronome last; ticks from beat to beat, and how far off it a blow may land. */
    static final int DEPTH = 100, MIRROR = 100, COURT = 600, SONG = 240, BEAT = 16, OFF = 3;

    private record Wound(int at, float much) { }
    private record Lure(ServerLevel w, Vec3 at, long until, ServerPlayer by) { }
    private static final class Kit { final Deque<Wound> wounds = new ArrayDeque<>(); int mirror = -1, court = -1, pigeons, song = -1, combo; }
    private static final Map<ServerPlayer, Kit> KITS = new WeakHashMap<>();
    private static final List<Lure> LURES = new ArrayList<>();
    private static boolean busy;
    private static Kit kit(ServerPlayer p) { return KITS.computeIfAbsent(p, x -> new Kit()); }

    static void listen() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOW, HighGear::coming);
        bus.addListener((LivingDamageEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getHealthDamage() > 0) { Deque<Wound> w = kit(p).wounds; w.add(new Wound(p.tickCount, e.getHealthDamage())); while (w.size() > 60) w.poll(); } });
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        bus.addListener((LevelTickEvent.Post e) -> { if (!LURES.isEmpty() && e.getLevel() instanceof ServerLevel w && w.getGameTime() % 5 == 0) lures(w); });
    }
    private static void sound(ServerPlayer p, SoundEvent s, float loud, float pitch) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, loud, pitch); }
    private static void tell(ServerPlayer p, String text) { p.sendOverlayMessage(Component.literal(text).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)); }
    /** Whoever this player's gear may harm. */
    private static List<LivingEntity> foes(ServerPlayer p, Vec3 at, double r) { return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> e != p && e.isAlive() && !e.isAlliedTo(p) && e.position().distanceTo(at) < r + e.getBbWidth() * .5 && (e instanceof Enemy || e instanceof ServerPlayer o && p.canHarmPlayer(o) && !o.isCreative() && !o.isSpectator() || e == p.getLastHurtMob() || e instanceof Mob m && m.getTarget() == p)); }
    /** A little more harm right after a blow, as it is written. */
    private static void extra(ServerPlayer p, ServerLevel w, LivingEntity foe, float much, Element element) {
        if (busy || !foe.isAlive()) return;
        DamageSource s = w.damageSources().indirectMagic(p, p); Hit.of(s).element(element);
        busy = true; foe.damageCooldownTime = 0; try { Might.exact(() -> foe.hurtServer(w, s, much)); } finally { busy = false; }
    }

    private static void coming(LivingIncomingDamageEvent e) {
        DamageSource s = e.getSource(); if (busy || e.getAmount() <= 0) return;
        if (s.getEntity() instanceof ServerPlayer by && by != e.getEntity() && s.is(DamageTypes.PLAYER_ATTACK)) {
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
        if (t.song > now && (SONG - (t.song - now)) % BEAT == 0) { sound(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.6f, .9f); SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.RING, 0x9fe8ff, 1.2f, 6, null, 0); }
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
        tell(p, n == 0 ? "Nobody is here" : n == 1 ? "One monster is near" : n + " monsters are near"); sound(p, SoundEvents.CANDLE_EXTINGUISH, 2, .6f); SpellFx.spawn(w, p.position().add(0, .2, 0), SpellFx.RING, 0x6fe3e8, 12, 16, null, 0); return true;
    }

    // ---- Copycat ----------------------------------------------------------------------------------------------
    static boolean mirror(ServerPlayer p, ServerLevel w, ItemStack stack) { kit(p).mirror = p.tickCount + MIRROR; sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 2, .7f); SpellFx.spawn(w, p.position().add(0, 1, 0), SpellFx.FLASH, 0xffe9a8, 1.4f, 8, null, 0); return true; }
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
        var all = w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5, 3, 5), e -> e != p && e.isAlive() && !e.isAlliedTo(p) && !(e instanceof net.minecraft.world.entity.animal.Animal) && !(e instanceof net.minecraft.world.entity.npc.villager.AbstractVillager) && !(e instanceof ServerPlayer o && (!p.canHarmPlayer(o) || o.isCreative() || o.isSpectator()))); if (all.isEmpty()) { tell(p, "Nobody near enough"); return false; }
        for (LivingEntity e : all) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, e instanceof ServerPlayer ? 30 : 60, 6, false, false), p); e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_CHAIN.defaultBlockState()), e.getX(), e.getY(.5), e.getZ(), 30, e.getBbWidth() * .6, e.getBbHeight() * .3, e.getBbWidth() * .6, .02);
        }
        SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.CIRCLE, 0xffc23d, 5, 14, null, 0); sound(p, SoundEvents.CHAIN_PLACE, 2, .6f); return true;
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
    static boolean crumbs(ServerPlayer p, ServerLevel w, ItemStack stack) { LURES.add(new Lure(w, p.position(), w.getGameTime() + 100, p)); forget(p, w, 14); sound(p, SoundEvents.CROP_PLANTED, 2, .8f); return true; }
    private static void lures(ServerLevel w) {
        LURES.removeIf(l -> l.w == w && l.until < w.getGameTime());
        for (Lure l : LURES) if (l.w == w) {
            w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.BREAD))), l.at.x, l.at.y + .1, l.at.z, 5, .5, .05, .5, .02);
            for (Mob m : w.getEntitiesOfClass(Mob.class, new AABB(l.at, l.at).inflate(14), m -> m instanceof Enemy && !Bosses.is(m) && m.getMaxHealth() < 150)) { if (m.getTarget() == l.by) { m.setTarget(null); m.setLastHurtByMob(null); } m.getNavigation().moveTo(l.at.x, l.at.y, l.at.z, 1.1); }
        }
    }

    // ---- Kettledrum -------------------------------------------------------------------------------------------
    static boolean beat(ServerPlayer p, ServerLevel w, ItemStack stack) { kit(p).song = p.tickCount + SONG; tell(p, "Hit on the beat"); return true; }
    static void jump(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || busy) return; int n = 0;
        for (LivingEntity e : foes(p, foe.position(), 5)) if (e != foe && n++ < 2) {
            Vec3 a = foe.getBoundingBox().getCenter(), d = e.getBoundingBox().getCenter().subtract(a); SpellFx.spawn(w, a, SpellFx.BEAM, 0x9fe8ff, .1f, 5, d.normalize(), (float) d.length()); extra(p, w, e, 3, Element.LIGHTNING);
        }
        if (n > 0) sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, .5f, 1.8f);
    }
    static boolean strike(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 at = p.pick(24, 1, false).getLocation(); Kettledrum.bolt(w, at); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.RING, 0x9fe8ff, 3, 10, null, 0);
        for (LivingEntity e : foes(p, at, 3)) extra(p, w, e, 8, Element.LIGHTNING); return true;
    }
    /** For the launch test. */
    static int pigeons(ServerPlayer p) { return kit(p).pigeons; }
}
