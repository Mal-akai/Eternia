package eternia.death;

import eternia.fun.Fun;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Soul Run: the player becomes a ghost a short flight from their body, however far away that is, and has to reach it
 * before the Reaper reaches them. Soul lights on the way knock the Reaper back. Whoever arrives chooses to stand up
 * there, or to take everything home.
 *
 * <p>A ghost is a player in Spectator mode, so nothing in the world can touch them and they touch nothing. Where they
 * came from is saved with them, so leaving the game or a crash in the middle puts them back as they were.
 */
public final class SoulRun {
    private SoulRun() {}

    static final int LENGTH = 140, LIGHTS = 10, READY = 60, LIMIT = 20 * 75, CHOOSE = 20 * 60, SHIELD = 200;
    /** Blocks: how near counts as taking a light, reaching the body and being caught; the Reaper's head start, what a light costs it and what a missed one gives it, and the furthest it ever falls behind. */
    static final double GRAB = 3.4, REACH = 3.2, CAUGHT = 1.8, BEHIND = 28, KNOCK = 8, LEAP = 15, FAR = 50;
    /** The Reaper's speed in blocks a second: at first, more for each quick death, and more for each second. A ghost flies {@link #GLIDE}, or {@link #DASH} sprinting. */
    static final double SPEED = 9, FASTER = 1.5, HURRY = .12;
    static final double GLIDE = 12, DASH = 20;
    private static final String GHOST = "ghost", MARK = "eternia_soul_light";

    private enum Phase { READY, FLY, CHOOSE }
    private static final class Run {
        final int body; final ServerLevel level; final Vec3 from, to, way; final double length, speed;
        final List<Vec3> lights = new ArrayList<>(); final boolean[] gone = new boolean[LIGHTS]; final Map<Integer, Entity> shown = new HashMap<>();
        Phase phase = Phase.READY; int age, got; boolean sight; Vec3 hunter; Reaper reaper;
        Run(int body, ServerLevel level, Vec3 from, Vec3 to, int streak) {
            this.body = body; this.level = level; this.from = from; this.to = to; length = to.distanceTo(from); way = to.subtract(from).normalize(); speed = SPEED + FASTER * streak;
        }
    }
    private static final Map<UUID, Run> RUNS = new HashMap<>();
    private static final Map<UUID, Long> SHIELDS = new HashMap<>();

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && Fallen.data(p).contains(GHOST)) back(p); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { clear(p); SHIELDS.remove(p.getUUID()); } });
        bus.addListener(EventPriority.HIGHEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && busy(p)) { e.setCanceled(true); p.setHealth(Math.max(1, p.getHealth())); caught(p); } });
        bus.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && shielded(p) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) e.setCanceled(true);
            else if (e.getSource().getEntity() instanceof ServerPlayer p) drop(p);
        });
        bus.addListener((LivingChangeTargetEvent e) -> { if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && shielded(p)) e.setCanceled(true); });
        bus.addListener((AttackEntityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) drop(p); });
        bus.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity().entityTags().contains(MARK)) e.setCanceled(true); });
    }

    static boolean busy(ServerPlayer p) { return RUNS.containsKey(p.getUUID()); }
    static boolean choosing(ServerPlayer p) { var r = RUNS.get(p.getUUID()); return r != null && r.phase == Phase.CHOOSE; }

    // ---- setting off -----------------------------------------------------------------------------------------------

    /** Why the player can't set off now, or null. */
    static String refusal(ServerPlayer p) {
        if (busy(p)) return "You are already a ghost.";
        if (!p.isAlive() || p.isSpectator() || eternia.creation.Creation.pending(p)) return "Not now.";
        if (com.eternia.dungeons.DungeonRuntime.passing(p.level().dimension()) || p.level().dimension().equals(eternia.creation.WhiteRoom.DIMENSION) || p.level().dimension().equals(eternia.progress.Sanctum.DIMENSION)) return "**Leave this place first.**";
        if (p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 100 || eternia.combat.Duel.fighting(p)) return "{-You are in a fight!} Get away first.";
        return null;
    }

    static boolean start(ServerPlayer p, CompoundTag b) {
        if (Loot.close(p, b)) return false;
        String no = Fallen.stuck(p, b) != null ? Fallen.stuck(p, b) : Dogs.away(p, b) > 0 ? "**A dog is already on its way** with your things." : refusal(p);
        var l = Fallen.level(p, b);
        if (no == null && l == null) no = "That world is gone. **Send a Guild dog** for your body.";
        if (no != null) { Fallen.tell(p, no); return false; }
        Vec3 to = Fallen.at(b).add(0, .6, 0), from = to.add(LENGTH, 0, 0);
        double turn = p.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < 8; i++, turn += Math.PI / 4) {
            from = to.add(Math.cos(turn) * LENGTH, 0, Math.sin(turn) * LENGTH);
            if (l.getWorldBorder().isWithinBounds(from.x, from.z)) break;
        }
        // Off into the open air where there is sky, and level with the body where there is a roof.
        double high = to.y + 10;
        if (l.dimensionType().hasSkyLight()) { l.getChunk((int) Math.floor(from.x) >> 4, (int) Math.floor(from.z) >> 4); high = Math.clamp(l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(from.x), (int) Math.floor(from.z)) + 8, to.y + 6, to.y + 70); }
        from = new Vec3(from.x, Math.clamp(high, l.getMinY() + 8, l.getMaxY() - 8), from.z);

        var g = new CompoundTag();
        Fallen.place(g, (ServerLevel) p.level(), p.position());
        g.putFloat("yaw", p.getYRot()); g.putFloat("pitch", p.getXRot());
        g.putString("mode", p.gameMode.getGameModeForPlayer().getName());
        g.putFloat("wings", p.getAbilities().getFlyingSpeed());
        Fallen.data(p).put(GHOST, g);

        var r = new Run(Fallen.id(b), l, from, to, Fallen.streak(p));
        Vec3 side = new Vec3(-r.way.z, 0, r.way.x).normalize();
        double phase = p.getRandom().nextDouble() * 6;
        for (int i = 0; i < LIGHTS; i++) {
            // A corkscrew round the straight line, so that flying straight misses nearly all of them.
            double t = (i + 1.0) / (LIGHTS + 1), wide = Math.min(1, 2.2 * Math.sin(Math.PI * t));
            r.lights.add(from.lerp(to, t).add(side.scale(Math.sin(i * .9 + phase) * 10 * wide)).add(0, Math.cos(i * .9 + phase) * 5 * wide, 0));
        }
        r.hunter = from.subtract(r.way.scale(BEHIND));
        p.closeContainer(); p.stopRiding(); p.stopUsingItem();
        RUNS.put(p.getUUID(), r);
        p.getAbilities().setFlyingSpeed(0);   // the ghost is flown by DeathClient, towards where the player looks
        p.setGameMode(GameType.SPECTATOR);   // tells the client about the wings too
        p.teleportTo(l, from.x, from.y - p.getEyeHeight(), from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-r.way.x, r.way.z)), (float) -Math.toDegrees(Math.asin(r.way.y)), true);
        p.setDeltaMovement(Vec3.ZERO);
        if (!p.hasEffect(MobEffects.NIGHT_VISION)) { r.sight = true; p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, LIMIT + READY + CHOOSE + 400, 0, false, false, false)); }
        r.reaper = Reaper.TYPE.get().create(l, EntitySpawnReason.EVENT);
        if (r.reaper != null) { stand(r, p); l.addFreshEntity(r.reaper); }
        Fallen.sound(p, SoundEvents.SOUL_ESCAPE.value(), 1.5f, .7f);
        Fun.cheer(p, "YOU ARE A GHOST!", "{+Fly to your body!} Grab the **lights**. Don't let the {-Reaper} catch you!", 0x9ef4ff);
        return true;
    }

    // ---- flying ----------------------------------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        var until = SHIELDS.get(p.getUUID());
        if (until != null) {
            if (until <= p.level().getGameTime() || !p.isAlive()) SHIELDS.remove(p.getUUID());
            else if (p.tickCount % 4 == 0) ((ServerLevel) p.level()).sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + .1, p.getZ(), 3, .6, .1, .6, .01);
        }
        var r = RUNS.get(p.getUUID());
        if (r == null) return;
        var b = Fallen.find(p, r.body);
        // Moved by something stronger, or the body is no longer there: no harm done.
        if (b == null || p.level() != r.level || !p.isSpectator()) { back(p); return; }
        if (p.getCamera() != p) p.setCamera(p);   // clicking something would look through its eyes
        r.age++;
        switch (r.phase) {
            case READY -> {
                p.setDeltaMovement(Vec3.ZERO);
                if (p.getEyePosition().distanceToSqr(r.from) > 4) p.teleportTo(r.from.x, r.from.y - p.getEyeHeight(), r.from.z);
                if (r.age % 20 == 0 && r.age < READY) note(p, SoundEvents.NOTE_BLOCK_HAT.value(), 1);
                light(p, r, 0);
                if (r.age >= READY) { r.phase = Phase.FLY; r.age = 0; note(p, SoundEvents.NOTE_BLOCK_BELL.value(), 1.6f); }
            }
            case FLY -> fly(p, r);
            case CHOOSE -> {
                // They may look around, not wander off.
                if (p.position().distanceTo(r.to) > 24) p.teleportTo(r.to.x, r.to.y + 1, r.to.z);
                if (r.age >= CHOOSE) { finish(p, false); return; }
            }
        }
        if (RUNS.get(p.getUUID()) == r && (r.age % 2 == 0 || r.age == 1)) hud(p, r);   // not after the Reaper just ended it, or the gauge would come back for good
    }

    private static void fly(ServerPlayer p, Run r) {
        Vec3 me = p.getEyePosition();
        double done = me.subtract(r.from).dot(r.way);
        for (int i = 0; i < LIGHTS; i++) {
            if (r.gone[i]) continue;
            Vec3 at = r.lights.get(i);
            if (me.distanceTo(at) < GRAB) {
                r.gone[i] = true; r.got++;
                Vec3 off = r.hunter.subtract(me);
                r.hunter = me.add((off.lengthSqr() < .01 ? r.way.scale(-1) : off.normalize()).scale(Math.max(off.length(), Math.min(FAR, off.length() + KNOCK))));
                r.level.sendParticles(p, ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 14, .3, .3, .3, .12);
                note(p, SoundEvents.NOTE_BLOCK_CHIME.value(), (float) Math.pow(2, (new int[]{0, 2, 4, 5, 7, 9, 11, 12, 14, 16}[Math.min(9, r.got - 1)] - 7) / 12.0));
            } else if (done > at.subtract(r.from).dot(r.way) + 8) {
                r.gone[i] = true;
                Vec3 off = me.subtract(r.hunter);
                r.hunter = r.hunter.add(off.normalize().scale(Math.min(LEAP, Math.max(0, off.length() - CAUGHT))));   // never the whole way
                r.level.sendParticles(p, ParticleTypes.SQUID_INK, true, true, at.x, at.y, at.z, 6, .2, .2, .2, .03);
                note(p, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), .6f);
            }
        }
        light(p, r, done);
        Vec3 off = me.subtract(r.hunter);
        double step = Math.min(off.length(), (r.speed + HURRY * r.age / 20) / 20);
        r.hunter = r.hunter.add(off.normalize().scale(step));
        stand(r, p);
        double gap = me.distanceTo(r.hunter);
        if (r.age % (gap < 8 ? 8 : gap < 16 ? 14 : 24) == 0) note(p, SoundEvents.WARDEN_HEARTBEAT, 1);   // louder in the ear than on the screen
        if (me.distanceTo(r.to) < REACH || p.position().distanceTo(r.to) < REACH) { reach(p, r); return; }
        if (gap < CAUGHT || r.age >= LIMIT) caught(p);
    }

    /** The next three lights are lit; the rest wait, so they never have to stand in land that is not loaded yet. */
    private static void light(ServerPlayer p, Run r, double done) {
        int lit = 0;
        for (int i = 0; i < LIGHTS; i++) {
            var e = r.shown.get(i);
            if (r.gone[i] || lit >= 3) { if (e != null && r.gone[i]) { e.discard(); r.shown.remove(i); } continue; }
            lit++;
            Vec3 at = r.lights.get(i);
            if (e == null && r.level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(at))) {
                var d = EntityTypes.ITEM_DISPLAY.create(r.level, EntitySpawnReason.EVENT);
                if (d == null) continue;
                try {
                    d.load(TagValueInput.create(ProblemReporter.DISCARDING, r.level.registryAccess(), net.minecraft.nbt.TagParser.parseCompoundFully(
                        "{item:{id:\"minecraft:nether_star\",count:1,components:{\"minecraft:item_model\":\"eternia:soul_light\"}},billboard:\"center\",brightness:{sky:15,block:15},Glowing:1b,glow_color_override:6157032,"
                        + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.4f,2.4f,2.4f]}}")));
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException bad) { throw new IllegalStateException(bad); }
                d.setUUID(UUID.randomUUID());
                d.addTag(MARK);
                d.setPos(at.x, at.y, at.z);
                r.level.addFreshEntity(d);
                r.shown.put(i, d);
            }
            if (lit == 1 && r.age % 4 == 0) {   // a trail to the next one
                Vec3 me = p.getEyePosition(), off = at.subtract(me);
                for (int k = 1; k <= 5; k++) { var t = me.add(off.scale(.3 + k * .13)); r.level.sendParticles(p, ParticleTypes.SOUL_FIRE_FLAME, true, true, t.x, t.y - .4, t.z, 1, 0, 0, 0, 0); }
            }
        }
    }

    private static void stand(Run r, ServerPlayer p) {
        if (r.reaper == null) return;
        Vec3 off = p.getEyePosition().subtract(r.hunter);
        float yaw = (float) Math.toDegrees(Math.atan2(-off.x, off.z));
        r.reaper.hunting(r.phase == Phase.FLY);
        r.reaper.snapTo(r.hunter.x, r.hunter.y - 1.4, r.hunter.z, yaw, 0);
        r.reaper.setYBodyRot(yaw); r.reaper.setYHeadRot(yaw);
    }

    // ---- how it ends -----------------------------------------------------------------------------------------------

    private static void reach(ServerPlayer p, Run r) {
        r.phase = Phase.CHOOSE; r.age = 0;
        gone(r);
        if (r.got == LIGHTS) Fallen.calm(p);
        note(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2f);
        Fun.cheer(p, r.got == LIGHTS ? "PERFECT RUN!" : "YOU MADE IT!", r.got == LIGHTS ? "{+Every light!} You will wake at full health, and the Reaper calms down." : "**Stand up here**, or take everything **home**?", 0x7ff0e0);
        hud(p, r);
        Fallen.open(p);
    }

    /** The ghost becomes a player again: beside the body, or back where they set off from. */
    static boolean finish(ServerPlayer p, boolean here) {
        var r = RUNS.get(p.getUUID());
        if (r == null || r.phase != Phase.CHOOSE) return false;
        var b = Fallen.find(p, r.body);
        boolean perfect = r.got == LIGHTS;
        if (here && b != null) {
            var g = Fallen.data(p).getCompoundOrEmpty(GHOST);
            Fallen.place(g, r.level, Fallen.at(b));
            g.putFloat("yaw", p.getYRot());
            Fallen.data(p).put(GHOST, g);
        }
        back(p);
        if (perfect) { p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(Math.max(14, p.getFoodData().getFoodLevel())); }
        if (here) SHIELDS.put(p.getUUID(), p.level().getGameTime() + SHIELD);
        if (b == null) return true;
        if (here) eternia.science.Research.body(p);
        if (here) Fallen.take(p, b, "{+Nothing can hurt you for 10 seconds.}"); else Fallen.home(p, b, "Everything came home with you.");
        return true;
    }

    /** The Reaper won. A third of the Tao in the body is gone; the third time, the body comes home without any. */
    static void caught(ServerPlayer p) {
        var r = RUNS.get(p.getUUID());
        if (r == null) return;
        var b = Fallen.find(p, r.body);
        back(p);
        Fallen.sound(p, SoundEvents.SOUL_ESCAPE.value(), 1.5f, .5f);
        if (b == null) return;
        int had = Fallen.tao(b), fails = b.getIntOr("fails", 0) + 1;
        b.putInt("fails", fails);
        int lost = had - Fallen.tao(b);
        eternia.life.GaiaSun.get(p.level().getServer()).overflow(lost);
        String toll = lost > 0 ? " {-" + lost + " Tao lost.}" : "";
        if (fails >= Fallen.TRIES) { Fallen.home(p, b, "The Reaper got bored and **gave your things back**." + toll); return; }
        Fun.cheer(p, "CAUGHT!", "The Reaper sent you back." + toll + " **" + (Fallen.TRIES - fails) + (Fallen.TRIES - fails == 1 ? " try" : " tries") + " left.**", 0xff7a6b);
        Fallen.open(p);
    }

    private static void gone(Run r) {
        if (r.reaper != null) { r.level.sendParticles(ParticleTypes.SQUID_INK, r.reaper.getX(), r.reaper.getY() + 1.5, r.reaper.getZ(), 30, .5, .9, .5, .05); r.reaper.discard(); r.reaper = null; }
        r.shown.values().forEach(Entity::discard); r.shown.clear();
    }
    private static Run clear(ServerPlayer p) {
        var r = RUNS.remove(p.getUUID());
        if (r != null) { gone(r); if (r.sight) p.removeEffect(MobEffects.NIGHT_VISION); }
        return r;
    }

    /** Ends any run and makes the player whole again, at the place written down when they became a ghost. */
    static void back(ServerPlayer p) {
        clear(p);
        show(p, DeathNet.Hud.OFF);
        var d = Fallen.data(p);
        if (!d.contains(GHOST)) { if (p.isSpectator()) p.setGameMode(GameType.SURVIVAL); return; }   // their old life was wiped meanwhile
        var g = d.getCompoundOrEmpty(GHOST).copy();
        d.remove(GHOST);
        var l = p.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(g.getStringOr("dim", "minecraft:overworld"))));
        Vec3 at = Fallen.at(g);
        if (l == null) { l = p.level().getServer().overworld(); at = Vec3.atBottomCenterOf(l.getRespawnData().pos()); }
        p.teleportTo(l, at.x, at.y, at.z, Set.of(), g.getFloatOr("yaw", 0), 0, true);
        p.getAbilities().setFlyingSpeed(g.getFloatOr("wings", .05f));
        p.setGameMode(GameType.byName(g.getStringOr("mode", "survival"), GameType.SURVIVAL));
        p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0; p.clearFire();
    }

    // ---- safe for a moment -----------------------------------------------------------------------------------------

    static boolean shielded(ServerPlayer p) { return SHIELDS.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime(); }
    static void shield(ServerPlayer p, int ticks) { SHIELDS.put(p.getUUID(), p.level().getGameTime() + ticks); }
    /** Whoever strikes first gives up their safety. */
    private static void drop(ServerPlayer p) { SHIELDS.remove(p.getUUID()); }

    private static void note(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float pitch) {
        if (p.connection != null) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundEntityPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s), net.minecraft.sounds.SoundSource.PLAYERS, p, 1, pitch, p.getRandom().nextLong()));
    }
    private static void hud(ServerPlayer p, Run r) {
        int count = r.phase == Phase.READY ? 3 - r.age / 20 : 0;
        show(p, new DeathNet.Hud(r.phase.ordinal() + 1, count, r.got, (float) p.getEyePosition().distanceTo(r.hunter), (float) p.getEyePosition().distanceTo(r.to)));
    }
    private static void show(ServerPlayer p, DeathNet.Hud h) {
        shown = h.phase();
        if (p.connection != null) PacketDistributor.sendToPlayer(p, h);
    }

    // ---- launch test hooks -----------------------------------------------------------------------------------------

    /** What the last player told about their run was told: 0 is that it is over. */
    static int shown;
    /** Where the Reaper is. */
    public static Vec3 behind(ServerPlayer p) { var r = RUNS.get(p.getUUID()); return r == null ? p.position() : r.hunter; }
    /** Where a clever ghost would fly next. */
    public static Vec3 next(ServerPlayer p, boolean lights) {
        var r = RUNS.get(p.getUUID());
        if (r == null) return p.getEyePosition();
        if (lights) for (int i = 0; i < LIGHTS; i++) if (!r.gone[i]) return r.lights.get(i);
        return r.to;
    }
}
