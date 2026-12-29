package eternia.hunt;

import eternia.creature.Creatures;
import eternia.rewards.Rewards;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Launch test: every part really drops, every recipe crafts, and a bounty can be accepted, done and paid. CI requires "hunts OK". */
public final class HuntTest {
    private HuntTest() {}

    public static String test(ServerLevel w) {
        var bad = new ArrayList<String>();
        ServerPlayer p = FakePlayerFactory.get(w, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("e7e12a1a-0000-4000-8000-00000000b0a2"), "BountyTester"));
        String drops, recipes, bounties;
        try { drops = drops(w, p, bad); recipes = recipes(w, bad); bounties = bounties(w, p, bad); }
        catch (Exception e) { eternia.dev.Smoke.LOG.error("hunt test failed", e); return "hunts FAILED " + e; }
        return (bad.isEmpty() ? "hunts OK: " : "hunts FAILED " + bad + ": ") + drops + "; " + recipes + "; " + bounties;
    }

    private static List<ItemStack> roll(ServerLevel w, ServerPlayer killer, String creature) {
        var mob = Creatures.BEASTS.get(creature).get().create(w, EntitySpawnReason.COMMAND);
        var src = killer == null ? w.damageSources().generic() : w.damageSources().playerAttack(killer);
        var params = new LootParams.Builder(w).withParameter(LootContextParams.THIS_ENTITY, mob).withParameter(LootContextParams.ORIGIN, killer == null ? mob.position() : killer.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, src).withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer).create(LootContextParamSets.ENTITY);
        return w.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Hunts.id("entities/" + creature))).getRandomItems(params);
    }

    private static String drops(ServerLevel w, ServerPlayer p, List<String> bad) {
        int pairs = 0;
        for (var part : Parts.ALL.values()) for (var d : part.drops()) {
            pairs++;
            Item item = Parts.ITEMS.get(part.id()).get();
            int hits = 0, most = 0, wild = 0;
            for (int i = 0; i < 80; i++) {
                int n = 0;
                for (ItemStack s : roll(w, p, d.creature())) if (s.is(item)) n += s.getCount();
                if (n > 0) hits++;
                most = Math.max(most, n);
                if (i < 10) for (ItemStack s : roll(w, null, d.creature())) if (s.is(item)) wild++;
            }
            if (hits == 0 || d.chance() >= 1 && hits < 80 || most != d.max() || wild > 0) bad.add(d.creature() + "->" + part.id() + " " + hits + "/80, most " + most + ", without a player " + wild);
        }
        return pairs + " drops from " + Parts.ALL.size() + " parts";
    }

    /** Crafts every hunting recipe from its own first listed ingredients, and checks every part is used somewhere. */
    private static String recipes(ServerLevel w, List<String> bad) {
        Set<Item> used = new HashSet<>(), made = new HashSet<>();
        int n = 0;
        for (var holder : w.getServer().getRecipeManager().getRecipes()) {
            var id = holder.id().identifier();
            if (!id.getNamespace().equals("eternia") || !id.getPath().startsWith("hunting/") || !(holder.value() instanceof CraftingRecipe r)) continue;
            n++;
            var place = r.placementInfo();
            place.ingredients().forEach(i -> i.items().forEach(h -> used.add(h.value())));
            int width = r instanceof net.minecraft.world.item.crafting.ShapedRecipe s ? s.getWidth() : 3, height = r instanceof net.minecraft.world.item.crafting.ShapedRecipe s ? s.getHeight() : 1;
            var grid = new ArrayList<ItemStack>();
            for (int slot : place.slotsToIngredientIndex()) grid.add(slot < 0 ? ItemStack.EMPTY : new ItemStack(place.ingredients().get(slot).items().findFirst().orElseThrow()));
            while (grid.size() < width * height) grid.add(ItemStack.EMPTY);
            var input = CraftingInput.of(width, height, grid);
            var found = w.getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, w);
            if (found.isEmpty() || !found.get().id().equals(holder.id())) bad.add("recipe " + id.getPath() + " crafts " + found.map(f -> f.id().toString()).orElse("nothing"));
            else made.add(r.assemble(input).getItem());
        }
        if (n != 17) bad.add(n + " of 17 recipes loaded");
        if (made.contains(eternia.forging.Forging.ORICHALCUM.get())) bad.add("Star Metal must only come from the stardust of fallen stars");
        for (String path : List.of("forging/orichalcum_ingot", "hunting/orichalcum_from_living_stone"))
            if (w.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath("eternia",path))).isPresent())
                bad.add("Star Metal recipe still loaded: " + path);
        for (Item i : Hunts.all()) if (!used.contains(i) && !made.contains(i)) bad.add(BuiltInRegistries.ITEM.getKey(i) + " is neither crafted nor used");
        return n + " recipes craft";
    }

    private static String bounties(ServerLevel w, ServerPlayer p, List<String> bad) {
        for (var g : Bounties.ALL.values()) {
            for (Identifier t : g.targets()) if (!BuiltInRegistries.ENTITY_TYPE.containsKey(t)) bad.add("bounty " + g.id() + " hunts unknown " + t);
            if (!g.hunt() && BuiltInRegistries.ITEM.stream().noneMatch(i -> g.wants(new ItemStack(i)))) bad.add("bounty " + g.id() + " wants unknown " + g.item());
            if (g.hunt() == g.targets().isEmpty()) bad.add("bounty " + g.id() + " has no target");
        }
        p.getInventory().clearContent();
        p.removeData(Bounties.DATA);
        p.snapTo(net.minecraft.world.phys.Vec3.atCenterOf(w.getRespawnData().pos()));
        var d = Bounties.board(p);
        for (int i = 0; i < Bounties.SLOTS.length; i++) if (!Bounties.ALL.get(d.getStringOr("goal" + i, "")).slot().equals(Bounties.SLOTS[i])) bad.add("slot " + i + " drew the wrong goal");
        // A hunt: kills before accepting don't count, kills after do, and it pays exactly once.
        Bounties.put(d, 0, Bounties.ALL.get("worg_trouble"), Bounties.OFFERED, 0);
        kill(w, p, "worg", EntitySpawnReason.NATURAL);
        check(bad, "a hunt cannot be claimed before it is accepted", !Bounties.act(p, 0, BountyAction.CLAIM));
        check(bad, "accept", Bounties.act(p, 0, BountyAction.ACCEPT));
        kill(w, p, "worg", EntitySpawnReason.NATURAL);
        kill(w, p, "worg", EntitySpawnReason.SPAWNER);
        kill(w, p, "owlbear", EntitySpawnReason.NATURAL);
        check(bad, "only the right kill counts (have " + d.getIntOr("have0", -1) + ")", d.getIntOr("have0", -1) == 1);
        check(bad, "an unfinished hunt is not paid", !Bounties.act(p, 0, BountyAction.CLAIM));
        // An accepted goal survives the next day; the others change.
        String before = d.getStringOr("goal1", "");
        d.putLong("day", Bounties.today(p) - 1);
        Bounties.board(p);
        check(bad, "an accepted goal outlives the day", d.getStringOr("goal0", "").equals("worg_trouble") && d.getIntOr("have0", 0) == 1);
        check(bad, "an unaccepted goal changes each day", !d.getStringOr("goal1", "").equals(before));
        kill(w, p, "worg", EntitySpawnReason.NATURAL);
        check(bad, "a finished hunt pays", Bounties.act(p, 0, BountyAction.CLAIM) && count(p, Rewards.satchel(Rewards.Tier.COMMON).getItem()) == 1);
        check(bad, "common bounty coins paid", eternia.economy.Money.balance(p)==20);
        check(bad, "a hunt pays once", !Bounties.act(p, 0, BountyAction.CLAIM) && !Bounties.act(p, 0, BountyAction.ACCEPT));
        // A delivery takes exactly what it asked for, across stacks.
        Item hide = Parts.ITEMS.get("owlbear_hide").get();
        Bounties.put(d, 2, Bounties.ALL.get("hide_order"), Bounties.OFFERED, 0);
        Bounties.act(p, 2, BountyAction.ACCEPT);
        p.getInventory().setItem(5, new ItemStack(hide, 2));
        check(bad, "a short delivery is refused", !Bounties.act(p, 2, BountyAction.CLAIM) && count(p, hide) == 2);
        p.getInventory().setItem(20, new ItemStack(hide, 2));
        check(bad, "a delivery pays and keeps the change", Bounties.act(p, 2, BountyAction.CLAIM) && count(p, hide) == 1 && count(p, Rewards.satchel(Rewards.Tier.RARE).getItem()) == 1);
        check(bad, "rare bounty coins paid exactly once", eternia.economy.Money.balance(p)==170);
        p.getInventory().clearContent();
        return Bounties.ALL.size() + " bounty goals, hunt and delivery paid";
    }

    private static void check(List<String> bad, String what, boolean ok) { if (!ok) bad.add(what); }

    private static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    private static void kill(ServerLevel w, ServerPlayer p, String id, EntitySpawnReason why) {
        var pos = p.blockPosition();
        var mob = Creatures.BEASTS.get(id).get().spawn(w, pos, why);
        if (mob == null) throw new IllegalStateException("could not spawn " + id);
        mob.hurtServer(w, w.damageSources().playerAttack(p), 10000f);
        if (mob.isAlive()) mob.die(w.damageSources().playerAttack(p));
        mob.discard();
    }
}
