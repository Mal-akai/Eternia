package eternia.mythical;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import eternia.power.Vfx;

/** What Pindrop leaves behind. Inside Voice: monsters do not notice you. Quiet, Please, its heart: for a while, enemies near a spot who hurt anyone are shrieked at. */
final class Quiet {
    private Quiet() {}
    static final int WHISPER = 600, LASTS = 160, WAIT = 1200; static final double REACH = 10;
    private static final float SHRIEK = 14; private static final int AGAIN = 10;
    private record Room(ServerPlayer by, ServerLevel in, Vec3 at, long until, Map<UUID, Long> told) { }
    private static final Map<UUID, Long> HUSHED = new ConcurrentHashMap<>();
    private static final List<Room> ROOMS = new ArrayList<>();
    private static boolean shrieking;

    static void install() {
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && hushed(p) && e.getEntity() instanceof Mob m && !(m instanceof MythicalBeast) && m.getLastHurtByMob() != p && m.getTarget() != p) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> { if (!ROOMS.isEmpty() && !shrieking && e.getHealthDamage() > 0 && e.getSource().getEntity() instanceof LivingEntity f && f != e.getEntity() && f.level() instanceof ServerLevel w) loud(w, f); });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel w && !ROOMS.isEmpty()) ROOMS.removeIf(r -> r.by.isRemoved() || r.in == w && w.getGameTime() > r.until); });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> { ROOMS.clear(); HUSHED.clear(); });
    }
    static boolean hushed(ServerPlayer p) { return HUSHED.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime(); }
    static void whisper(ServerPlayer p) {
        HUSHED.put(p.getUUID(), p.level().getGameTime() + WHISPER);
        p.sendSystemMessage(Emphasis.CHAT.of("{+Monsters do not notice you} for **30 seconds**, unless you hit them."), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.PLAYERS, .6f, 1.6f);
    }
    static void please(ServerPlayer p) {
        ServerLevel w = p.level(); ROOMS.removeIf(r -> r.by == p); ROOMS.add(new Room(p, w, p.position(), w.getGameTime() + LASTS, new HashMap<>()));
        SpellFx.spawn(w, p.position().add(0, .1, 0), SpellFx.ZONE, Pindrop.VEIL, (float) REACH, LASTS, null, 0, Vfx.Theme.SOUND); SpellFx.spawn(w, p.position().add(0, .4, 0), SpellFx.RING, Pindrop.SOUL, (float) REACH, 14, null, 0, Vfx.Theme.SOUND);
        w.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.6f, .7f);
    }
    private static void loud(ServerLevel w, LivingEntity f) {
        long now = w.getGameTime();
        for (Room r : List.copyOf(ROOMS)) {
            ServerPlayer p = r.by;
            if (r.in != w || p.isRemoved() || now > r.until || f == p || !MythicalBeast.fair(f) || f.isAlliedTo(p) || f instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p) || f instanceof Player o && !p.canHarmPlayer(o)
                || f.distanceToSqr(r.at) > REACH * REACH || r.told.getOrDefault(f.getUUID(), 0L) > now) continue;
            r.told.put(f.getUUID(), now + AGAIN); Vec3 from = r.at.add(0, 3.5, 0), to = f.getBoundingBox().getCenter().subtract(from);
            SpellFx.spawn(w, from, SpellFx.BEAM, Pindrop.SOUL, .2f, 8, to, (float) to.length(), Vfx.Theme.SOUND); w.playSound(null, f.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, .7f, 1.7f);
            var hit = w.damageSources().indirectMagic(p, p); Hit.of(hit).element(Element.SOUND);
            shrieking = true; try { f.hurtServer(w, hit, eternia.progress.Might.later(p, f, SHRIEK)); } finally { shrieking = false; }
        }
    }
}
