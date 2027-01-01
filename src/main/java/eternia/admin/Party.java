package eternia.admin;

import eternia.fun.Fun;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Events an operator starts with one click. Everyone is asked along, comes with one click, and is sent home to where they
 * were when it ends. One at a time. Also the double points hour, which needs no place.
 */
public final class Party {
    private Party() {}
    /** Seconds to get there before anything starts, and to say goodbye after the last wave. */
    static final int WAIT = 60, GOODBYE = 20, WAVES = 5, WAVE_TIME = 120, NEAR = 64;
    static final String FOE = "eternia_event_foe";

    private interface Start { void go(ServerLevel l, Vec3 at); }
    private static final class Now {
        String title; ServerLevel level; Vec3 at; float yaw; int wait, goodbye = -1; Start start; final Set<UUID> guests = new HashSet<>();
        boolean waves; int wave, left, alone; final List<Mob> foes = new ArrayList<>(); int all;
        ServerBossEvent bar;
    }
    private static Now now;
    private static long doubleUntil;

    static String title() { return now == null ? null : now.title; }
    static int guests() { return now == null ? 0 : now.guests.size(); }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {   // nobody starts early
            if (now != null && now.wait > 0 && e.getEntity() instanceof ServerPlayer a && e.getSource().getEntity() instanceof ServerPlayer b && a != b && (now.guests.contains(a.getUUID()) || now.guests.contains(b.getUUID()))) e.setCanceled(true);
        });
    }
    static void opened(MinecraftServer s) { clear(); doubleUntil = Staff.of(s).data.getLongOr("doubleUntil", 0); }
    static void clear() { if (now != null && now.bar != null) now.bar.removeAllPlayers(); now = null; doubleUntil = 0; }

    // ---- double points ----

    /** What every point earned by training is multiplied by. */
    public static int points() { return doubleUntil > System.currentTimeMillis() ? 2 : 1; }
    static int doubleMinutes() { return points() == 1 ? 0 : (int) ((doubleUntil - System.currentTimeMillis()) / 60_000) + 1; }
    static void doublePoints(MinecraftServer s, int minutes) {
        doubleUntil = minutes <= 0 ? 0 : System.currentTimeMillis() + minutes * 60_000L;
        Staff.of(s).data.putLong("doubleUntil", doubleUntil); Staff.of(s).setDirty();
        if (minutes > 0) all(s, "DOUBLE POINTS!", "All training counts {+twice} for **" + minutes + " minutes**.", 0xffd75e);
        else for (var p : Staff.online(s)) Staff.tell(p, "**Double points** are over.");
    }

    static void all(MinecraftServer s, String title, String line, int color) {
        for (var p : Staff.online(s)) { Fun.cheer(p, title, line, color); p.sendSystemMessage(Emphasis.CHAT.of("**" + title + "** " + line)); }
    }

    // ---- getting together ----

    static boolean gather(ServerPlayer host, String title, String line, boolean waves, Start start) {
        if (now != null) return false;
        now = new Now(); now.title = title; now.level = (ServerLevel) host.level(); now.at = host.position(); now.yaw = host.getYRot(); now.waves = waves; now.start = start;
        now.wait = waves || start != null ? WAIT : 0;
        for (var p : Staff.online(Staff.server(host))) {
            Fun.cheer(p, title.toUpperCase(java.util.Locale.ROOT), line, 0xff9a4d);
            p.sendSystemMessage(Emphasis.CHAT.of("**" + title + "** " + line + (now.wait > 0 ? " Starts in **" + WAIT + " seconds**.  " : "  ")).append(p == host ? Component.empty() : Staff.click("[COME ALONG]", "/event join")));
        }
        return true;
    }
    static boolean boss(ServerPlayer host, String name, String command) {
        return gather(host, name, "**Fight it together!** Bring your best gear.", false, (l, at) -> {
            var ahead = Vec3.directionFromRotation(0, now.yaw).scale(18).add(at);
            double y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(ahead.x), (int) Math.floor(ahead.z));
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(l).withPosition(new Vec3(ahead.x, y, ahead.z)), command);
        });
    }

    /** Why this player can't come along, or null. */
    static String join(ServerPlayer p) {
        if (now == null) return "{-No event is running.}";
        if (now.goodbye >= 0) return "{-It is over already.}";
        if (!p.isAlive() || p.isSpectator() || eternia.creation.Creation.pending(p)) return "{-Not right now.}";
        if (Snapshot.dungeon(p.level().dimension().identifier())) return "{-Leave the dungeon first.}";
        if (eternia.combat.Duel.fighting(p)) return "{-Finish your duel first.}";
        if (p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 200) return "{-You are in a fight.} Try again in **10 seconds**.";
        if (now.guests.contains(p.getUUID()) && p.level() == now.level && p.position().closerThan(now.at, NEAR)) return "You are there already.";
        var s = Staff.of(Staff.server(p)); s.leave(p);
        now.guests.add(p.getUUID());
        p.stopRiding(); p.fallDistance = 0;
        var to = beside(p); p.teleportTo(now.level, to.x, to.y, to.z, Set.of(), now.yaw, 0, true);
        Staff.tell(p, "**" + now.title + ":** you are here! **/event leave** takes you back to where you were.");
        return null;
    }
    /** A free place a few steps from the middle, so that guests don't land inside each other. */
    private static Vec3 beside(ServerPlayer p) {
        for (int i = 0; i < 24; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 2 + p.getRandom().nextDouble() * 3, x = now.at.x + Math.cos(a) * r, z = now.at.z + Math.sin(a) * r;
            for (int up : new int[] {0, 1, -1, 2, -2}) {
                var at = new Vec3(x, Math.floor(now.at.y) + up, z); var under = BlockPos.containing(at).below();
                if (now.level.getBlockState(under).isFaceSturdy(now.level, under, net.minecraft.core.Direction.UP) && now.level.noBlockCollision(p, p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at))
                    && now.level.getFluidState(under.above()).isEmpty()) return at;
            }
        }
        return now.at;
    }
    static boolean leave(ServerPlayer p) { if (now != null) now.guests.remove(p.getUUID()); return Staff.of(Staff.server(p)).back(p); }
    static boolean end(MinecraftServer s) {
        if (now == null) return false;
        var was = now; now = null;
        if (was.bar != null) was.bar.removeAllPlayers();
        was.foes.forEach(Mob::discard);
        for (UUID id : was.guests) {
            var p = s.getPlayerList().getPlayer(id); if (p == null) continue;
            if (p.level() == was.level && p.position().closerThan(was.at, 160) && p.isAlive()) { Staff.of(s).back(p); Staff.tell(p, "**" + was.title + "** is over. Thank you for coming!"); }
            else { Staff.of(s).person(p.getStringUUID()).remove("back"); Staff.of(s).setDirty(); }   // they walked home themselves
        }
        return true;
    }

    // ---- once a second ----

    private static List<ServerPlayer> there() { return now.level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().closerThan(now.at, NEAR)).toList(); }

    static void second(MinecraftServer s) {
        if (doubleUntil > 0 && points() == 1) doublePoints(s, 0);
        if (now == null) return;
        if (now.goodbye >= 0) { if (now.goodbye-- == 0) end(s); return; }
        if (now.wait > 0) {
            now.wait--;
            if (now.wait == 30 || now.wait == 10 || now.wait <= 3 && now.wait > 0) for (var p : there()) p.sendOverlayMessage(Emphasis.CHAT.of("**" + now.title + "** in **" + now.wait + (now.wait == 1 ? " second**" : " seconds**")));
            if (now.wait == 0) { if (now.start != null) now.start.go(now.level, now.at); if (now.waves) { now.bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS); wave(); } }
            return;
        }
        if (now.waves) waves();
    }

    // ---- monster waves ----

    private static void waves() {
        now.foes.removeIf(m -> !m.isAlive() || m.isRemoved());
        var here = there();
        for (var p : List.copyOf(now.bar.getPlayers())) if (!here.contains(p)) now.bar.removePlayer(p);
        here.forEach(now.bar::addPlayer);
        now.bar.setProgress(now.all == 0 ? 0 : Math.clamp((float) now.foes.size() / now.all, 0, 1));
        if (here.isEmpty()) { if (++now.alone >= 30) { all(now.level.getServer(), now.title, "The monsters won this time.", 0xff5147); now.foes.forEach(Mob::discard); now.goodbye = 0; } return; }
        now.alone = 0; now.left--;
        for (var m : now.foes) if (m.getTarget() == null || !m.getTarget().isAlive()) m.setTarget(here.get(m.getRandom().nextInt(here.size())));
        // The last stragglers glow; after a while the next wave comes anyway.
        if (now.foes.size() <= 3) now.foes.forEach(m -> m.setGlowingTag(true));
        if (!now.foes.isEmpty() && (now.left > 0 || now.wave == WAVES)) return;
        if (now.wave < WAVES) { wave(); return; }
        all(now.level.getServer(), now.title, "{+All " + WAVES + " waves beaten!} " + String.join(", ", here.stream().map(ServerPlayer::getScoreboardName).toList()), 0x7ee08a);
        for (var p : here) { Fun.confetti(now.level, p.position().add(0, 1.8, 0), 60); Fun.present(p); }
        now.bar.removeAllPlayers(); now.goodbye = GOODBYE;
        for (var p : here) Staff.tell(p, "A **present** for each of you. You go home in **" + GOODBYE + " seconds**.");
    }
    private static void wave() {
        int w = ++now.wave, players = Math.max(1, there().size()), n = Math.min(40, 2 + 2 * w + players * (1 + w / 2));
        now.left = WAVE_TIME;
        for (int i = 0; i < n; i++) spawn(w < 3 ? i % 3 == 2 ? EntityTypes.SPIDER : EntityTypes.HUSK : i % 4 == 0 ? EntityTypes.PILLAGER : i % 4 == 1 ? EntityTypes.SPIDER : i % 4 == 2 && w == WAVES ? EntityTypes.VINDICATOR : EntityTypes.HUSK);
        if (w == WAVES) for (int i = 0; i < 1 + players / 4; i++) spawn(EntityTypes.RAVAGER);
        now.all = now.foes.size();
        now.bar.setName(Component.literal("Wave " + w + " of " + WAVES));
        for (var p : there()) { Fun.cheer(p, "WAVE " + w + " OF " + WAVES, w == WAVES ? "{-The last and the biggest!}" : "**" + now.all + " monsters**", 0xff7a6b); p.playSound(net.minecraft.sounds.SoundEvents.RAID_HORN.value(), 32, 1); }
    }
    private static void spawn(EntityType<? extends Mob> type) {
        var l = now.level; var rng = l.getRandom();
        for (int tries = 0; tries < 12; tries++) {
            double a = rng.nextDouble() * Math.PI * 2, r = 14 + rng.nextDouble() * 8;
            int x = (int) Math.floor(now.at.x + Math.cos(a) * r), z = (int) Math.floor(now.at.z + Math.sin(a) * r);
            if (!eternia.world.Loaded.chunk(l, x >> 4, z >> 4)) continue;
            // In the open on the ground, under a roof on the same floor as the host.
            int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), y = Math.abs(top - now.at.y) <= 12 ? top : (int) Math.floor(now.at.y);
            var m = type.create(l, EntitySpawnReason.EVENT); if (m == null) return;
            m.snapTo(x + .5, y, z + .5, rng.nextFloat() * 360, 0);
            if (!l.noCollision(m) || l.getBlockState(new BlockPos(x, y - 1, z)).isAir()) { m.discard(); continue; }
            m.finalizeSpawn(l, l.getCurrentDifficultyAt(m.blockPosition()), EntitySpawnReason.EVENT, null);
            m.setPersistenceRequired(); m.addTag(FOE);
            l.addFreshEntity(m); now.foes.add(m);
            return;
        }
    }
    /** Foes that were saved with the world after their event was gone. */
    static boolean stray(net.minecraft.world.entity.Entity e) { return e.entityTags().contains(FOE); }

    /** Launch test: lets time pass. */
    static void hurry(MinecraftServer s, int seconds) { for (int i = 0; i < seconds; i++) second(s); }
    static List<Mob> foes() { return now == null ? List.of() : now.foes; }
    static int waveNow() { return now == null ? 0 : now.wave; }
}
