package eternia.creature;

import java.util.ArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Launch tests for the creature roster: every species spawns, and the attack building blocks really hurt. */
public final class CreatureTest {
    private CreatureTest() {}

    public static String test(ServerLevel w, ServerPlayer p) {
        int made = 0; var failed = new ArrayList<String>();
        Vec3 base = p.position().add(10, 0, 10);
        var spawned = new ArrayList<Beast>();
        for (var e : Creatures.BEASTS.entrySet()) {
            try {
                Beast b = e.getValue().get().create(w, EntitySpawnReason.COMMAND);
                if (b == null) { failed.add(e.getKey()); continue; }
                double x = base.x + (made % 6) * 4, z = base.z + (made / 6) * 4;
                int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);
                b.snapTo(x, y, z, 0, 0);
                if (w.addFreshEntity(b)) { made++; spawned.add(b); } else failed.add(e.getKey());
            } catch (Exception ex) { failed.add(e.getKey() + " (" + ex + ")"); }
        }
        // Attack blocks against a stand-in target.
        String melee = attack(w, base.add(0, 0, -16), "thornrunner", (b, t) -> b.melee(w, t));
        String bolt = attack(w, base.add(8, 0, -16), "embermantle", (b, t) -> b.bolt(w, t, eternia.power.Element.FIRE));
        String pulse = "checked a moment later";
        pulsePair(w, base.add(16, 0, -16));
        for (Beast b : spawned) b.discard();
        return "creatures: " + made + "/" + Creatures.BEASTS.size() + " spawned" + (failed.isEmpty() ? "" : " FAILED " + failed)
            + "; melee " + melee + "; elemental hit " + bolt + "; area pulse " + pulse;
    }

    /** One blow from a creature, for tests outside this package. */
    public static boolean claw(ServerLevel w, net.minecraft.world.entity.Mob b, LivingEntity t) { return ((Beast) b).melee(w, t); }

    private static String attack(ServerLevel w, Vec3 at, String id, java.util.function.BiConsumer<Beast, LivingEntity> how) {
        Beast b = Creatures.BEASTS.get(id).get().create(w, EntitySpawnReason.COMMAND);
        var t = net.minecraft.world.entity.EntityTypes.PIG.create(w, EntitySpawnReason.COMMAND);
        if (b == null || t == null) return "could not spawn";
        int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.z);
        b.snapTo(at.x, y, at.z, 0, 0); t.snapTo(at.x + 1.5, y, at.z, 0, 0);
        w.addFreshEntity(b); w.addFreshEntity(t);
        float before = t.getHealth();
        how.accept(b, t);
        int near = w.getEntitiesOfClass(LivingEntity.class, b.getBoundingBox().inflate(6), x -> x != b).size();
        String r = String.format(java.util.Locale.ROOT, "%s %.1f->%.1f (near %d, target affinity %s)", id, before, t.getHealth(), near,
            eternia.dragonkind.TaoAffinity.of(t));
        b.discard(); t.discard();
        return r;
    }

    // The area pulse finds its targets in the world, so it is tested a few ticks after the pair is placed.
    private static int[] forced;
    private static Beast warden; private static net.minecraft.world.entity.Mob pig; private static int wait; private static ServerLevel level;
    private static void pulsePair(ServerLevel w, Vec3 at) {
        warden = Creatures.BEASTS.get("basalt_warden").get().create(w, EntitySpawnReason.COMMAND);
        pig = net.minecraft.world.entity.EntityTypes.PIG.create(w, EntitySpawnReason.COMMAND);
        if (warden == null || pig == null) return;
        // Keep the spot loaded: the test player may be in the White Room while this runs.
        forced = new int[]{(int) Math.floor(at.x) >> 4, (int) Math.floor(at.z) >> 4};
        w.setChunkForced(forced[0], forced[1], true);
        int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.z);
        warden.snapTo(at.x, y, at.z, 0, 0); pig.snapTo(at.x + 1.5, y, at.z, 0, 0);
        warden.setNoAi(true); pig.setNoAi(true);
        w.addFreshEntity(warden); w.addFreshEntity(pig); wait = 10; level = w;
    }
    /** Called every server tick by the launch test; returns a result line once. */
    public static String tick() {
        if (warden == null || --wait > 0) return null;
        float before = pig.getHealth();
        warden.pulseTick(level, 0, eternia.power.Element.EARTH);
        String r = String.format(java.util.Locale.ROOT, "creature area pulse basalt_warden %.1f->%.1f (%s; pig at %.1f blocks)", before, pig.getHealth(), warden.pulseReport, pig.distanceTo(warden));
        warden.discard(); pig.discard(); warden = null; pig = null;
        if (forced != null) level.setChunkForced(forced[0], forced[1], false);
        return r;
    }

    /** Client screenshot helper: shows one group of species in an arc in front of the player, frozen. */
    public static void showcase(MinecraftServer server, java.util.UUID who, int group, int per) {
        ServerPlayer p = server.getPlayerList().getPlayer(who);
        if (p == null) return;
        ServerLevel w = server.overworld();
        if (group == 0 || group == 3) {  // a quiet spot away from earlier tests (Quantum Rain leaves craters)
            double x = p.getX() + (group == 0 ? 90 : 160), z = p.getZ() + 30;
            w.getChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
            int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            if (group == 3) {
                // Open sky over a bare stone stage, so forests and hills can't hide the lineup.
                y += 40;
                Vec3 f = Vec3.directionFromRotation(0, p.getYRot()), sd = new Vec3(-f.z, 0, f.x);
                for (int a = -20; a <= 20; a++) for (int d = -2; d <= 18; d++) {
                    Vec3 q = new Vec3(x, 0, z).add(f.scale(d)).add(sd.scale(a));
                    w.setBlockAndUpdate(net.minecraft.core.BlockPos.containing(q.x, y - 1, q.z), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
            p.teleportTo(w, x, y + 0.5, z, java.util.Set.of(), p.getYRot(), 8f, false);
        }
        boolean stage = group >= 3;
        for (Beast old : w.getEntitiesOfClass(Beast.class, p.getBoundingBox().inflate(48), b -> b.entityTags().contains("eternia_showcase"))) old.discard();
        var ids = new ArrayList<>(Creatures.BEASTS.keySet());
        int from = group * per;
        if (from >= ids.size()) return;
        var list = ids.subList(from, Math.min(ids.size(), from + per));
        float yaw = p.getYRot();
        Vec3 fwd = Vec3.directionFromRotation(0, yaw);
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
        for (int i = 0; i < list.size(); i++) {
            Beast b = Creatures.BEASTS.get(list.get(i)).get().create(w, EntitySpawnReason.COMMAND);
            if (b == null) continue;
            double offset = (i - (list.size() - 1) / 2.0) * 3.4;
            double depth = 9 + Math.abs(offset) * 0.15 + b.def.width() * 0.8;
            Vec3 at = p.position().add(fwd.scale(depth)).add(side.scale(offset));
            int y = stage ? (int) Math.floor(p.getY()) : w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
            // Face the player, turned a little to show a three-quarter view.
            Vec3 look = p.position().subtract(at);
            float face = (float) (Math.toDegrees(Math.atan2(look.z, look.x)) - 90) + 35;
            b.snapTo(at.x, y + (b.def.flies() ? 1.2 : 0), at.z, face, 0);
            b.setNoAi(true); b.setPersistenceRequired(); b.addTag("eternia_showcase");
            b.yBodyRot = face; b.yHeadRot = face; b.yBodyRotO = face; b.yHeadRotO = face;
            w.addFreshEntity(b);
        }
    }
}
