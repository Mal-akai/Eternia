package eternia.codex;

import eternia.dev.Mock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.block.Blocks;

/** Launch test: every creature has a page, and pages open by looking and by winning, never through a wall. CI requires "discovery OK". */
public final class DiscoveryTest {
    private DiscoveryTest() {}
    /** Never met in a normal game, or only there to test the model engine. */
    private static final Set<String> NO_PAGE = Set.of("giant", "illusioner", "rig_test", "graybox_dragon", "inferno_dragon");

    public static String test(ServerLevel w) {
        var wrong = new ArrayList<>(Bestiary.MISTAKES);
        for (var t : BuiltInRegistries.ENTITY_TYPE) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (t.getCategory() != MobCategory.MISC && DefaultAttributes.hasSupplier(t) && !NO_PAGE.contains(key.getPath()) && !Bestiary.BY_ID.containsKey(key.getPath())) wrong.add(key + " has no page (wild_notes.txt)");
        }
        for (var e : Bestiary.BY_HEALTH) {
            if (!e.id().startsWith("dragon_")) try { Bestiary.type(e.id()); } catch (IllegalStateException x) { wrong.add(x.getMessage()); }
            if (e.text().isBlank() || e.health() <= 0 || e.home().equals("Unknown")) wrong.add(e.title() + " has an empty page");
        }
        double x = 8.5, y = 250, z = 8.5;
        var p = Mock.join(w, "finder", x, y, z);
        var made = new ArrayList<Mob>();
        var wall = List.of(BlockPos.containing(x, y, z + 3), BlockPos.containing(x, y + 1, z + 3));
        try {
            p.setNoGravity(true); p.snapTo(x, y, z, 0, 0);
            var pig = EntityTypes.PIG.create(w, EntitySpawnReason.COMMAND); var cow = EntityTypes.COW.create(w, EntitySpawnReason.COMMAND);
            for (Mob m : new Mob[]{pig, cow}) { m.setNoAi(true); m.setNoGravity(true); made.add(m); }
            pig.snapTo(x, y + 1, z + 6, 0, 0); cow.snapTo(x, y + 1, z - 6, 0, 0);
            w.addFreshEntity(pig); w.addFreshEntity(cow);
            w.waitForEntities(new net.minecraft.world.level.ChunkPos(0, 0), 1);
            for (var at : wall) w.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
            Discovery.look(p);
            if (Discovery.knows(p, "pig")) wrong.add("a pig was seen through a wall");
            for (var at : wall) w.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            Discovery.look(p);
            if (!Discovery.knows(p, "pig")) wrong.add("a pig in plain sight was not discovered");
            if (Discovery.knows(p, "cow")) wrong.add("a cow behind the player was discovered");
            cow.hurtServer(w, w.damageSources().playerAttack(p), 1000);
            if (Discovery.defeated(p, "cow") != 1) wrong.add("a beaten cow counts as " + Discovery.defeated(p, "cow"));
            p = Mock.again(p);
            if (!Discovery.knows(p, "pig") || Discovery.defeated(p, "cow") != 1) wrong.add("forgotten after coming back");
            Discovery.forget(p);
            if (Discovery.knows(p, "pig")) wrong.add("a new character remembers");
        } finally {
            for (var at : wall) w.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            made.forEach(net.minecraft.world.entity.Entity::discard); Mock.leave(p);
        }
        return wrong.isEmpty() ? "discovery OK, " + Bestiary.BY_HEALTH.size() + " creatures" : "discovery FAILED: " + String.join("; ", wrong);
    }
}
