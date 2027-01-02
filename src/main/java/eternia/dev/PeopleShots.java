package eternia.dev;

import eternia.folk.Citizen;
import eternia.folk.client.TalkScreen;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only, with -Deternia.peopleshots=true and a world that has Veyr (./gradlew runClient -Pworld=NAME): a day in the city, with
 * "Eternia UI step NAME" logged for screenshots, and how far everyone near the player walked and who got stuck. -Deternia.peopleshots.from=N starts later.
 */
public final class PeopleShots {
    private PeopleShots() {}
    private record Shot(String name, String time, double x, double y, double z, float yaw, float pitch) {}
    private static final Shot[] SHOTS = {
        new Shot("crowd", "noon", 0, 0, 0, 0, 0),
        new Shot("plaza", "11300", -13, 1.5, 16, 215, 6), new Shot("market", "6200", -0.5, 1.6, 47, 180, 4), new Shot("palace", "3500", -0.5, 2, -94, 180, 12),
        new Shot("manors", "9000", -60, 7, -52, 150, 20), new Shot("homes", "1400", -54, 4, 0.5, 90, 14), new Shot("inn", "12500", -9, 2.2, 13, 200, 8), new Shot("evening", "11500", 12, 4, 12, 135, 12), new Shot("night", "16000", -56, 3, 8, 90, 15),
        new Shot("cast", "noon", 0, 0, 0, 0, 0), new Shot("king", "3500", .5, 7.4, -101.2, 180, -4), new Shot("bastion", "3500", -64.5, 6.4, -98.5, 180, 4), new Shot("hearth", "3500", -64.5, 3.4, -66.5, 180, 4)};
    private static int t = -1, shot = Integer.getInteger("eternia.peopleshots.from", 0);
    private static final Map<Integer, net.minecraft.world.phys.Vec3> SEEN = new HashMap<>();

    public static void install() { NeoForge.EVENT_BUS.addListener(PeopleShots::tick); }
    private static void step(String name) { Smoke.LOG.info("Eternia UI step {}", name); }
    private static void op(String s) { SmokeClient.op(Minecraft.getInstance(), s); }

    private static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance(); var server = mc.getSingleplayerServer();
        if (mc.player == null || mc.level == null || server == null) return;
        if (t % 10 == 0) mc.gui.hud.getChat().clearMessages(true);
        if (++t == 20) server.execute(() -> { var p = server.getPlayerList().getPlayers().getFirst(); eternia.creation.Creation.complete(p, 0, "warrior"); });
        if (t == 60) { op("gamemode spectator"); op("weather clear"); op("gamerule spawn_mobs false"); op("disaster natural false"); }
        if (t < 80) return;
        int k = (t - 80) % 280;
        if (shot >= Integer.getInteger("eternia.peopleshots.to", SHOTS.length)) { if (k == 20) mc.stop(); return; }
        var s = SHOTS[shot];
        if (k == 0) {
            mc.gui.setScreen(null);
            int floor = eternia.city.Capital.ready(server.overworld()) ? eternia.city.Citizens.floor(server.overworld()) : 64;
            op("time set " + s.time);
            if (sky()) { op("fill -12 200 -4 12 200 14 minecraft:smooth_stone"); op("execute in minecraft:overworld run tp @s 0.5 201 0.5 0 0"); op("gamemode creative"); }
            else { op("execute in minecraft:overworld run tp @s " + s.x + " " + (floor + s.y + 1) + " " + s.z + " " + s.yaw + " " + s.pitch); }
            server.execute(() -> { var p = server.getPlayerList().getPlayers().getFirst(); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); p.getAbilities().flying = !sky(); p.onUpdateAbilities(); p.getInventory().clearContent(); });   // people only walk for someone who is there
        }
        if (mc.gui.hud.isHidden() == (sky() || shot == 10)) mc.gui.hud.toggle();
        if (shot == 0) crowd(mc, k);
        if (shot == 9) cast(k);
        if (shot == 10) king(mc, k);
        if ((shot == 1 || shot == 10) && k == 10) op("people admin clear");
        if (k == 60) server.execute(() -> { SEEN.clear(); server.overworld().getAllEntities().forEach(x -> { if (x instanceof Citizen c) SEEN.put(c.getId(), c.position()); }); });
        if (k == 240 || k == 255) step(s.name + (k == 240 ? "" : "-2"));
        if (k == 262) server.execute(() -> {
            int all = 0, near = 0, moved = 0, sit = 0, bed = 0, late = 0; var stuck = new StringBuilder();
            for (var x : server.overworld().getAllEntities()) if (x instanceof Citizen c) {
                if (c.late() > 200) Smoke.LOG.info("Eternia stuck {}", why(server.overworld(), c));
                all++; if (c.act() == Citizen.SIT) sit++; if (c.isSleeping()) bed++;
                if (c.distanceTo(server.getPlayerList().getPlayers().getFirst()) > 64) continue;
                near++;
                var was = SEEN.get(c.getId()); if (was != null && was.distanceTo(c.position()) > 3) moved++;
                if (c.late() > 200 || c.isInWall()) { late++; stuck.append(' ').append(c.slot).append('@').append(c.blockPosition().toShortString().replace(" ", "")).append(c.way()).append(c.isInWall() ? "(wall)" : ""); }
            }
            Smoke.LOG.info("Eternia people {}: {} people, {} near, {} walked, {} sit, {} sleep, {} held up:{}", s.name, all, near, moved, sit, bed, late, stuck);
        });
        if (k == 279) shot++;
    }
    /** What stands round someone who does not get on, and how far their path goes. */
    private static String why(net.minecraft.server.level.ServerLevel l, Citizen c) {
        var out = new StringBuilder(c.slot + " at " + c.position() + " " + c.way() + " busy " + c.busy());
        var path = c.getNavigation().getPath();
        out.append(path == null ? " no path" : " path " + path.getNextNodeIndex() + "/" + path.getNodeCount() + " to " + path.getEndNode() + " reach " + path.canReach());
        for (int dz = -5; dz <= 5; dz++) {
            out.append('\n');
            for (int dx = -7; dx <= 7; dx++) {
                var p = c.blockPosition().offset(dx, 0, dz);
                boolean low = !l.getBlockState(p).getCollisionShape(l, p).isEmpty(), high = !l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty();
                out.append(dx == 0 && dz == 0 ? '@' : low ? high ? '#' : 'o' : high ? '^' : l.getEntitiesOfClass(Citizen.class, new net.minecraft.world.phys.AABB(p)).isEmpty() ? '.' : 'c');
            }
        }
        return out.toString();
    }
    /** These two stand on a floor in the sky, with rows of people in front of the player. */
    private static boolean sky() { return shot == 0 || shot == 9; }
    private static void cast(int k) {
        switch (k) {
            case 30 -> { op("tp @s 0.5 201 -2.5 0 2"); op("people admin heads"); }
            case 60 -> step("heads-1");
            case 80 -> op("tp @s -5.5 201 -2.5 0 2");
            case 110 -> { step("heads-2"); op("tp @s 6.5 201 -2.5 0 2"); }
            case 140 -> step("heads-3");
            default -> { }
        }
    }
    private static void king(Minecraft mc, int k) {
        switch (k) {
            case 130 -> step("king-sits");
            case 150 -> { for (var x : mc.level.entitiesForRendering()) if (x instanceof Citizen c && c.getName().getString().startsWith("King Ilyan")) mc.gameMode.interact(mc.player, c, new net.minecraft.world.phys.EntityHitResult(c), net.minecraft.world.InteractionHand.MAIN_HAND); }
            case 180 -> { step("king-talk"); click(mc, "ask"); }
            case 205 -> click(mc, "ask:0");
            case 238 -> step("king-asked");
            default -> { }
        }
    }
    private static void click(Minecraft mc, String answer) { if (mc.gui.screen() instanceof TalkScreen s && s.spot(answer) instanceof int[] at) SmokeClient.click(mc, at[0], at[1]); }
    private static void crowd(Minecraft mc, int k) {
        switch (k) {
            case 30 -> op("people admin crowd");
            case 100 -> { op("tp @s 0.5 201 1.5 0 8"); step("crowd-a"); }
            case 130 -> { op("tp @s 0.5 204 0.5 0 25"); }
            case 155 -> { step("crowd-b"); op("tp @s -4.5 201 2.8 0 6"); }
            case 175 -> { Citizen c = null; for (var x : mc.level.entitiesForRendering()) if (x instanceof Citizen o && (c == null || o.distanceTo(mc.player) < c.distanceTo(mc.player))) c = o; if (c != null) { mc.gameMode.interact(mc.player, c, new net.minecraft.world.phys.EntityHitResult(c), net.minecraft.world.InteractionHand.MAIN_HAND); } }
            case 205 -> { step("talk"); if (mc.gui.screen() instanceof TalkScreen s && s.spot("chat") instanceof int[] at) SmokeClient.click(mc, at[0], at[1]); }
            case 222 -> step("talk-2");
            case 225 -> op("people admin friends");
            case 235 -> mc.gui.setScreen(null);   // a friend waves goodbye
            case 275 -> op("people admin clear");
            default -> { }
        }
    }
}
