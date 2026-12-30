package eternia.guide;

import com.eternia.dungeons.DungeonRarity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Launch test: every step can be finished, every drawn recipe really crafts, and the numbers in the text are still true. CI requires "guide OK". */
public final class GuideTest {
    private GuideTest() {}

    public static String test(ServerLevel w) {
        var bad = new ArrayList<String>();
        try { steps(bad); recipes(w, bad); facts(bad); follow(w, bad); }
        catch (Exception e) { eternia.dev.Smoke.LOG.error("guide test failed", e); return "guide FAILED " + e; }
        return bad.isEmpty() ? "guide OK, " + Quest.ALL.size() + " steps" : "guide FAILED " + bad;
    }

    private static void check(List<String> bad, String what, boolean ok) { if (!ok) bad.add(what); }

    private static void steps(List<String> bad) {
        var ids = new HashSet<String>();
        for (var q : Quest.ALL) {
            check(bad, q.id() + " twice", ids.add(q.id()));
            check(bad, q.id() + " is watched " + (Guide.watched(q.id()) == 0 ? "by nothing" : "twice"), Guide.watched(q.id()) == 1);
            check(bad, q.id() + " has no icon", exists(q.icon()));
            for (String s : q.steps()) check(bad, q.id() + " has an unfinished mark: " + s, s.split("\\*\\*", -1).length % 2 == 1);
        }
        check(bad, "a step is watched but not in the guide", Guide.watched() == ids.size());
    }
    private static boolean exists(String id) { return BuiltInRegistries.ITEM.containsKey(Identifier.parse(id)); }

    private static void recipes(ServerLevel w, List<String> bad) {
        for (var q : Quest.ALL) {
            if (q.grid().isEmpty()) continue;
            var cells = q.grid().subList(0, 9).stream().map(id -> id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)))).toList();
            var input = CraftingInput.of(3, 3, cells);
            var found = w.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, w);
            String made = found.map(r -> BuiltInRegistries.ITEM.getKey(r.value().assemble(input).getItem()).toString()).orElse("nothing");
            check(bad, q.id() + " recipe makes " + made, made.equals(q.grid().get(9)));
        }
    }

    /** If one of these fails, the game changed: correct the words in {@link Quest} (or the Help page) too. */
    private static void facts(List<String> bad) {
        check(bad, "Common dungeon is not 30 minutes", DungeonRarity.COMMON.runSeconds == 30 * 60);
        check(bad, "Common dungeon does not collapse in 5 minutes", DungeonRarity.COMMON.collapseSeconds == 5 * 60);
        check(bad, "Uncommon guardian is not twice as healthy", DungeonRarity.UNCOMMON.bossHealth == 2 * DungeonRarity.COMMON.bossHealth);
        var parts = eternia.science.Tech.ALL.get("m1");
        check(bad, "Machine Parts are not 3 minutes for 4 iron and 4 copper", parts.minutes() == 3 && parts.samples().equals(java.util.Map.of("minecraft:iron_ingot", 4, "minecraft:copper_ingot", 4)));
        check(bad, "there are not 48 things to study", eternia.science.Tech.ALL.size() == 48);
        check(bad, "a body does not come home after 3 tries", eternia.death.Fallen.TRIES == 3);
        check(bad, "a Guild dog is not 5 silver, 8 bones or 4 meat", eternia.death.Dogs.PRICE == 50 && eternia.death.Dogs.BONES == 8 && eternia.death.Dogs.MEAT == 4);
        check(bad, "binding is not 3 repairs, 4 candles, 5 touches and 3 things", eternia.soulbind.ItemSoul.REPAIRS == 3 && eternia.soulbind.Rite.CANDLES == 4 && eternia.soulbind.Rite.NEED == 5 && eternia.soulbind.Bonds.SLOTS == 3);
        check(bad, "Labyrinth is not 10 floors", DungeonRarity.LEGENDARY.floors() == 10);
    }

    /** A stand-in player walks through some steps. */
    private static void follow(ServerLevel w, List<String> bad) {
        ServerPlayer p = FakePlayerFactory.get(w, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("eternia-guide".getBytes()), "GuideTest"));
        p.getInventory().clearContent();
        Guide.forget(p);
        check(bad, "a new player starts at the first step", Guide.next(Guide.done(p)) == Quest.ALL.getFirst());
        Guide.look(p);
        check(bad, "an empty bag finished a step: " + Guide.done(p), Guide.done(p).stream().noneMatch(List.of("tools", "iron", "crystal", "clear", "spell")::contains));
        for (String id : List.of("minecraft:stone_pickaxe", "minecraft:iron_ingot", "eternia_artisans:uncut", "eternia_artisans:common_mana_crystal_dust", "eternia_artisans:magic_ink", "eternia:magisteel_ingot"))
            p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))));
        Guide.look(p);
        check(bad, "a full bag finished only " + Guide.done(p), Guide.done(p).containsAll(List.of("tools", "iron", "crystal", "dust", "ink", "mythril")));
        var zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        for (int i = 1; i < Quest.KILLS; i++) Guide.slain(p, zombie);
        check(bad, "9 monsters count as " + Guide.kills(p), Guide.kills(p) == Quest.KILLS - 1 && !Guide.done(p).contains("hunt"));
        Guide.slain(p, zombie);
        check(bad, "10 monsters", Guide.done(p).contains("hunt") && !Guide.done(p).contains("big"));
        for (var q : Quest.ALL) Guide.mark(p, q.id());
        check(bad, "the guide never ends", Guide.next(Guide.done(p)) == null);
        p.getInventory().clearContent();
        Guide.forget(p);
    }
}
