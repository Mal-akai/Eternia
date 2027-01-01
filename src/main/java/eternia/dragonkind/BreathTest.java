package eternia.dragonkind;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Makes a dragon breathe on cue, without its AI, for the launch test and for filming the effect. */
public final class BreathTest {
    private BreathTest() {}
    private static InfernoDragon dragon;
    private static Vec3 target;
    private static int time;

    /** A dragon at {@code from}, about to breathe at {@code to}. build may be null for a random one. */
    public static boolean cue(ServerLevel w, String element, int stage, String build, Vec3 from, Vec3 to) {
        var p = Profiles.live.get(TaoAffinity.profileId(element));
        if (dragon != null) dragon.discard();
        dragon = p == null ? null : Engine.spawn(w, from, p, stage, Body.find(build));
        if (dragon == null) return false;
        dragon.setNoAi(true);
        float yaw = (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
        dragon.snapTo(from.x, from.y, from.z, yaw, 0);
        dragon.setYBodyRot(yaw); dragon.setYHeadRot(yaw);
        target = to; time = 0;
        return true;
    }

    /** One game tick of it; false once it is over. */
    public static boolean step(ServerLevel w) {
        if (dragon == null || dragon.isRemoved() || ++time > 60) return false;
        if (time <= 52) dragon.rehearse(w, time, target, false);
        return true;
    }

    public static void clear() { if (dragon != null) dragon.discard(); dragon = null; }

    // ---- launch test ----------------------------------------------------------------------------------------------

    private static net.minecraft.world.entity.LivingEntity victim, bystander;
    private static boolean testing, colored;

    private static net.minecraft.server.level.ServerPlayer waiting;
    private static int wait; static int tries;
    /** The client has drawn a dragon's breath. */
    public static volatile boolean drawn;
    /** Runs it in two seconds, once the other tests have put the player back and the land there is loaded. */
    public static void soon(net.minecraft.server.level.ServerPlayer player) { waiting = player; wait = 40; tries = 0; }

    /** Starts one: high above the player, a fire dragon breathes on one husk while another stands beside the cone. */
    private static void begin(net.minecraft.server.level.ServerPlayer player) {
        var w = (ServerLevel) player.level();
        Vec3 at = new Vec3(player.getX(), Math.min(w.getMaxY() - 20, player.getY() + 60), player.getZ());
        if (tries == 0) {
            int before = small(w, player);
            eternia.race.Physiology.act(player, "breath");
            eternia.dev.Smoke.LOG.info("Eternia smoke: half-dragon breath drawn once: {}", small(w, player) == before + 1);
        }
        victim = husk(w, at); bystander = husk(w, at.add(12, 0, 0));
        testing = cue(w, "fire", 1, "reaver", at.add(0, 0, 13), at.add(0, 1.6, 0)) && victim != null && bystander != null;
        colored = false;
        if (testing) dragon.setNoGravity(true);
        if (!testing) eternia.dev.Smoke.LOG.error("Eternia smoke: dragon breath FAILED: could not set the scene");
    }
    private static int small(ServerLevel w, net.minecraft.server.level.ServerPlayer p) {
        return w.getEntitiesOfClass(eternia.vfx.SpellFx.class, p.getBoundingBox().inflate(6), e -> e.kind() == eternia.vfx.SpellFx.BREATH).size();
    }
    private static net.minecraft.world.entity.LivingEntity husk(ServerLevel w, Vec3 at) {
        var h = net.minecraft.world.entity.EntityTypes.HUSK.create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (h == null) return null;
        h.snapTo(at.x, at.y, at.z, 0, 0); h.setNoAi(true); h.setNoGravity(true);
        return w.addFreshEntity(h) ? h : null;
    }

    /** Called every server tick by the launch test. */
    public static void tick() {
        if (waiting != null && --wait <= 0) { var p = waiting; waiting = null; begin(p); }
        if (!testing) return;
        var w = (ServerLevel) dragon.level();
        boolean early = time < 23 && !victim.isAlive();
        if (step(w) && !early) { colored |= dragon.beamColor() == eternia.vfx.BreathStyle.FIRE.mid; return; }
        testing = false;
        String wrong = early ? "it hurt before it came out" : !colored ? "no stream was sent to players" : victim.isAlive() ? "the target was not hurt"
            : bystander.getHealth() < bystander.getMaxHealth() ? "it hurt someone beside the cone" : dragon.beamColor() != 0 || dragon.action() != 0 ? "it never stopped (tick " + time + ", action " + dragon.action() + ", removed " + dragon.getRemovalReason() + ", health " + dragon.getHealth() + ")" : null;
        if (wrong == null) eternia.dev.Smoke.LOG.info("Eternia smoke: dragon breath OK"); else eternia.dev.Smoke.LOG.error("Eternia smoke: dragon breath FAILED: {}", wrong);
        bystander.discard(); victim.discard(); clear();
        // A slow computer can miss the whole breath between two pictures: breathe again until it was seen.
        if (wrong == null && !drawn && net.neoforged.fml.loading.FMLEnvironment.getDist().isClient() && ++tries < 6 && !w.players().isEmpty()) { waiting = w.players().getFirst(); wait = 20; }
    }
}
