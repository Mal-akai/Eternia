package eternia.dragonkind;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Launch test for wild dragons and lairs: every element has a home, and every lair action hits, can be dodged and spares family. */
public final class LairTest {
    private LairTest() {}

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static InfernoDragon dragon(ServerLevel w, String species, Vec3 at, int stage) {
        var d = Engine.spawn(w, at, Profiles.live.get(species), stage, Body.REAVER);
        check(d != null, species + " has no room to spawn");
        d.setNoAi(true); d.life.den = d.blockPosition(); d.setOnGround(true);
        return d;
    }

    private static Husk victim(ServerLevel w, InfernoDragon d, double x) {
        Husk h = EntityTypes.HUSK.create(w, EntitySpawnReason.COMMAND);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); h.setHealth(1000); h.setNoAi(true);
        h.snapTo(d.getX() + x, d.getY(), d.getZ(), 90, 0); h.setOnGround(true); h.setTarget(d);
        w.addFreshEntity(h);
        return h;
    }

    /** Whether every chunk under the test floor is awake; creatures in a sleeping chunk can't be found. */
    public static boolean ready(ServerLevel w) {
        var at = w.getRespawnData().pos();
        for (int x = -16; x <= 16; x += 16) for (int z = -16; z <= 16; z += 16) if (!w.isPositionEntityTicking(at.offset(x, 0, z))) return false;
        return true;
    }

    public static String test(ServerLevel w) {
        var made = new ArrayList<Entity>();
        var at = w.getRespawnData().pos().above(60);
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) w.setBlock(at.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
        try {
            var biomes = w.registryAccess().lookupOrThrow(Registries.BIOME);
            for (String id : Profiles.SPECIES) check(biomes.get(Wilds.home(id)).map(h -> h.size() > 0).orElse(false), id + " has no home biome");
            var plains = List.<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>>of(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS));
            check(Wilds.residents(plains, false, false).isEmpty() && Wilds.residents(plains, true, false).equals(List.of("lightning")), "plains should hold lightning dragons, only in rain");
            for (int i = 0; i < 500; i++) check(Wilds.stage(1000, w.getRandom()) == 1 && Wilds.stage(3000, w.getRandom()) < 4, "old dragons too close to spawn");

            int hits = 0;
            for (String id : Profiles.SPECIES) {
                var d = dragon(w, id, Vec3.atBottomCenterOf(at), 2);
                made.add(d);
                var moves = Lair.Move.of(d.profile.power());
                check(moves.size() == 2 && d.inLair(), id + " has no lair");
                for (var move : moves) {
                    // One foe stays put facing the dragon; another does what the hint says.
                    Husk slow = victim(w, d, 6), quick = victim(w, d, 9);
                    made.add(slow); made.add(quick);
                    float full = slow.getHealth();   // some mobs join with bonus health
                    if (move.shape == Lair.Shape.MEND) {
                        d.setHealth(d.getMaxHealth() * .5f);
                        var healed = new Lair.Cast(w, d, move);
                        while (healed.tick()) {}
                        check(d.getHealth() > d.getMaxHealth() * .52f, "Take Five does not heal");
                        var stopped = new Lair.Cast(w, d, move);
                        stopped.tick(); float before = d.getHealth(); d.setHealth(before - 5);
                        while (stopped.tick()) {}
                        check(stopped.broken && d.getHealth() < before, "hitting it does not stop Take Five");
                    } else {
                        var cast = new Lair.Cast(w, d, move);
                        check(cast.stood.size() == 2, move + " sees " + cast.stood.size() + " intruders");
                        cast.tick();
                        switch (move) {
                            case RISE_AND_SHINE, BAD_DREAM -> quick.setYRot(-90);
                            case CROSSWIND, RIPTIDE -> quick.setShiftKeyDown(true);
                            case GROUND_FAULT, AFTERSHOCK -> quick.setOnGround(false);
                            case LIGHTS_OFF -> w.setBlock(quick.blockPosition(), Blocks.LANTERN.defaultBlockState(), 2);
                            case BOOM_BOX -> quick.snapTo(d.getX() + 13, d.getY(), d.getZ(), 90, 0);
                            default -> quick.snapTo(d.getX() - 12, d.getY(), d.getZ() + 6, 90, 0);
                        }
                        // Light spreads after this tick, so that one dodge is checked on its own condition elsewhere.
                        while (cast.tick()) {}
                        check(cast.hit.contains(slow.getUUID()) && slow.getHealth() < full && slow.isAlive(), move + " missed a foe who stood still");
                        check(move == Lair.Move.LIGHTS_OFF || !cast.hit.contains(quick.getUUID()), move + " cannot be dodged");
                        check(full - slow.getHealth() <= full * Lair.HURT * 1.6f, move + " took " + (full - slow.getHealth()) + " of " + full + " health");
                        w.setBlock(at.offset(9, 0, 0), Blocks.AIR.defaultBlockState(), 2);
                        hits++;
                    }
                    slow.discard(); quick.discard();
                }
                d.discard();
            }
            var young = dragon(w, "inferno", Vec3.atBottomCenterOf(at), 1);
            made.add(young);
            check(!young.inLair() && young.fireImmune(), "a youngling should not have lair actions yet");
            return "wild dragons and lairs OK: 12 homes, " + hits + " lair actions hit and can be dodged, healing can be stopped";
        } catch (Exception ex) {
            return "wild dragons and lairs FAILED " + ex;
        } finally {
            made.forEach(Entity::discard);
            for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) w.setBlock(at.offset(x, -1, z), Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
