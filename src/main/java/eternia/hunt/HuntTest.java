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
        try { drops = drops(w, p, bad); recipes = recipes(w, bad) + "; " + Fieldcraft.test(w, bad); bounties = bounties(w, p, bad) + "; " + raven(w, bad); }
        catch (Exception e) { eternia.dev.Smoke.LOG.error("hunt test failed", e); return "hunts FAILED " + e; }
        return (bad.isEmpty() ? "hunts OK: " : "hunts FAILED " + bad + ": ") + drops + "; " + recipes + "; " + bounties;
    }

    private static List<ItemStack> roll(ServerLevel w, ServerPlayer killer, String creature) {
        var mob = BuiltInRegistries.ENTITY_TYPE.getValue(Hunts.id(creature)).create(w, EntitySpawnReason.COMMAND);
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
        if (n != 37) bad.add(n + " of 37 recipes loaded");
        if (made.contains(eternia.forging.Forging.ORICHALCUM.get())) bad.add("Star Metal must only come from the stardust of fallen stars");
        for (String path : List.of("forging/orichalcum_ingot", "hunting/orichalcum_from_living_stone"))
            if (w.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,Identifier.fromNamespaceAndPath("eternia",path))).isPresent())
                bad.add("Star Metal recipe still loaded: " + path);
        for (Item i : Hunts.all()) if (i != Ravens.WHISTLE.get() && !used.contains(i) && !made.contains(i)) bad.add(BuiltInRegistries.ITEM.getKey(i) + " is neither crafted nor used");
        return n + " recipes craft";
    }

    private static String bounties(ServerLevel w, ServerPlayer p, List<String> bad) {
        for (var g : Bounties.ALL.values()) {
            for (Identifier t : g.targets()) if (!BuiltInRegistries.ENTITY_TYPE.containsKey(t)) bad.add("bounty " + g.id() + " hunts unknown " + t);
            if (g.deliver() && BuiltInRegistries.ITEM.stream().noneMatch(i -> g.wants(new ItemStack(i)))) bad.add("bounty " + g.id() + " wants unknown " + g.item());
            if (g.hunt() == g.targets().isEmpty()) bad.add("bounty " + g.id() + " has no target");
            switch (g.kind()) {
                case "hunt", "deliver", "fish", "trade", "breed" -> { }
                case "clear" -> com.eternia.dungeons.DungeonRarity.valueOf(g.item().toUpperCase(java.util.Locale.ROOT));
                case "mine" -> check(bad, "bounty " + g.id() + " mines nothing", BuiltInRegistries.BLOCK.stream().anyMatch(b -> b.defaultBlockState().is(g.blocks())));
                case "explore" -> { if (g.item().startsWith("#")) check(bad, "bounty " + g.id() + " has no such place", w.registryAccess().lookupOrThrow(Registries.BIOME).get(g.biome()).filter(t -> t.size() > 0).isPresent()); else g.here(p); }
                default -> bad.add("bounty " + g.id() + " is of no known kind " + g.kind());
            }
            check(bad, "bounty " + g.id() + " says nothing", !g.letter().isEmpty() && g.task().split("\\*\\*", -1).length % 2 == 1 && g.letter().length() < 190);
        }
        p.getInventory().clearContent();
        p.removeData(Bounties.DATA);
        p.snapTo(net.minecraft.world.phys.Vec3.atCenterOf(w.getRespawnData().pos()));
        var d = Bounties.board(p);
        for (int i = 0; i < Bounties.SLOTS.length; i++) if (!Bounties.goal(d, i).slot().equals(Bounties.SLOTS[i])) bad.add("slot " + i + " drew the wrong goal");
        // A hunt: kills before accepting don't count, kills after do, and it pays exactly once.
        // The price on a boss: near the player's level, counted for whoever fought, paid double.
        var price = Bounties.goal(d, Bounties.BOSS); String boss = price.id().substring(5);
        check(bad, "the price on " + boss + " says nothing", price.boss() && price.letter().length() < 190 && price.task().split("\\*\\*", -1).length % 2 == 1 && price.worth() == 2);
        check(bad, "a beginner is sent to level " + eternia.boss.Spoils.spec(boss).level(), eternia.boss.Spoils.spec(boss).level() < 11);
        check(bad, "a price nobody took is hunted", Bounties.wanted(p).isEmpty());
        check(bad, "accept the price", Bounties.act(p, Bounties.BOSS, BountyAction.ACCEPT) && Bounties.wanted(p).equals(boss));
        Bounties.beat(p, boss.equals("hogwash") ? "chip" : "hogwash"); check(bad, "another boss counted", !Bounties.act(p, Bounties.BOSS, BountyAction.CLAIM));
        Bounties.beat(p, boss); check(bad, "a beaten boss is still wanted", Bounties.wanted(p).isEmpty());
        int esteem = d.getIntOr("esteem", 0); check(bad, "a beaten boss pays", Bounties.act(p, Bounties.BOSS, BountyAction.CLAIM) && d.getIntOr("esteem", 0) == esteem + price.points());
        p.removeData(Bounties.DATA); p.getInventory().clearContent(); d = Bounties.board(p);
        Bounties.put(d, 0, Bounties.ALL.get("rakefox_trouble"), Bounties.OFFERED, 0);
        kill(w, p, "rakefox", EntitySpawnReason.NATURAL);
        check(bad, "a hunt cannot be claimed before it is accepted", !Bounties.act(p, 0, BountyAction.CLAIM));
        check(bad, "accept", Bounties.act(p, 0, BountyAction.ACCEPT));
        kill(w, p, "rakefox", EntitySpawnReason.NATURAL);
        kill(w, p, "rakefox", EntitySpawnReason.SPAWNER);
        kill(w, p, "barkmaul", EntitySpawnReason.NATURAL);
        check(bad, "only the right kill counts (have " + d.getIntOr("have0", -1) + ")", d.getIntOr("have0", -1) == 1);
        check(bad, "an unfinished hunt is not paid", !Bounties.act(p, 0, BountyAction.CLAIM));
        // An accepted goal survives the next day; the others change.
        String before = d.getStringOr("goal1", "");
        d.putLong("day", Bounties.today(p) - 1);
        Bounties.board(p);
        check(bad, "an accepted goal outlives the day", d.getStringOr("goal0", "").equals("rakefox_trouble") && d.getIntOr("have0", 0) == 1);
        check(bad, "an unaccepted goal changes each day", !d.getStringOr("goal1", "").equals(before));
        kill(w, p, "rakefox", EntitySpawnReason.NATURAL);
        check(bad, "a finished hunt pays", Bounties.act(p, 0, BountyAction.CLAIM) && count(p, Rewards.satchel(Rewards.Tier.COMMON).getItem()) == 1);
        check(bad, "common bounty coins paid", eternia.economy.Money.balance(p)==20);
        check(bad, "a hunt pays once", !Bounties.act(p, 0, BountyAction.CLAIM) && !Bounties.act(p, 0, BountyAction.ACCEPT));
        // A delivery takes exactly what it asked for, across stacks.
        Item hide = Parts.ITEMS.get("barkmaul_hide").get();
        Bounties.put(d, 2, Bounties.ALL.get("hide_order"), Bounties.OFFERED, 0);
        Bounties.act(p, 2, BountyAction.ACCEPT);
        p.getInventory().setItem(5, new ItemStack(hide, 2));
        check(bad, "a short delivery is refused", !Bounties.act(p, 2, BountyAction.CLAIM) && count(p, hide) == 2);
        p.getInventory().setItem(20, new ItemStack(hide, 2));
        check(bad, "a delivery pays and keeps the change", Bounties.act(p, 2, BountyAction.CLAIM) && count(p, hide) == 1 && count(p, Rewards.satchel(Rewards.Tier.RARE).getItem()) == 1);
        check(bad, "rare bounty coins paid exactly once", eternia.economy.Money.balance(p)==170);
        int newOrders=0;
        for(String id:List.of("apothecary_stock","scribe_pigments","gem_lapidary","wyrm_archive","lens_order","field_herbs")){
            var g=Bounties.ALL.get(id);int slot=java.util.Arrays.asList(Bounties.SLOTS).indexOf(g.slot());
            p.getInventory().clearContent();
            Bounties.put(d,slot,g,Bounties.OFFERED,0);
            var material=BuiltInRegistries.ITEM.stream().filter(i->g.wants(new ItemStack(i))).findFirst().orElseThrow();
            p.getInventory().setItem(5,new ItemStack(material,g.count()+1));
            check(bad,"new order accept "+id,Bounties.act(p,slot,BountyAction.ACCEPT));
            check(bad,"new order delivery "+id,Bounties.act(p,slot,BountyAction.CLAIM)&&count(p,material)==1);
            check(bad,"new order paid twice "+id,!Bounties.act(p,slot,BountyAction.CLAIM));
            newOrders++;
        }
        p.getInventory().clearContent();
        return Bounties.ALL.size() + " bounty goals, hunt and delivery paid; "+newOrders+" new material orders paid once";
    }

    /** The raven's whole day, with a player who leaves while it is on its way. */
    private static String raven(ServerLevel w, List<String> bad) {
        var at = w.getRespawnData().pos();
        var p = eternia.dev.Mock.join(w, "raven", at.getX() + .5, at.getY() + 2, at.getZ() + .5);
        try {
            p.getInventory().clearContent();
            var d = Bounties.board(p);
            Bounties.put(d, 0, Bounties.ALL.get("rakefox_trouble"), Bounties.ACTIVE, 2);
            check(bad, "nobody without a raven can send one", !Ravens.send(p, d, 0));
            Ravens.tick(p);
            check(bad, "a raven came unasked", Ravens.bird(p) == null);
            Bounties.act(p, 0, BountyAction.CLAIM);
            check(bad, "the first quest earns the raven", Ravens.owned(d) && !Ravens.home(d) && count(p, Ravens.WHISTLE.get()) == 0);
            d.putLong("back", Ravens.now(p));
            fly(p, bad, "with its whistle");
            check(bad, "the raven brings its whistle", Ravens.home(d) && count(p, Ravens.WHISTLE.get()) == 1);
            // It leaves by itself with a finished hunt, and the reward survives a logout.
            Bounties.put(d, 1, Bounties.ALL.get("raiders"), Bounties.ACTIVE, 4);
            Bounties.put(d, 2, Bounties.ALL.get("hide_order"), Bounties.ACTIVE, 0);
            Ravens.bird(p).age = 100;
            Ravens.tick(p);
            var bird = Ravens.bird(p);
            check(bad, "the raven leaves with the proof", bird != null && bird.mode() == Raven.GO && d.getIntOr("state1", -1) == Bounties.SENT && Ravens.secondsAway(p, d) > 50);
            for (int i = 0; i < 60 && bird != null && !bird.isRemoved(); i++) bird.tick();
            check(bad, "the raven flies out of sight", bird != null && bird.isRemoved());
            int before = count(p, Rewards.satchel(Rewards.Tier.UNCOMMON).getItem());
            Ravens.tick(p);
            check(bad, "no reward before it is back", Ravens.bird(p) == null && before == 0);
            d.putLong("day", Bounties.today(p) - 1);
            Bounties.board(p);
            check(bad, "a quest on its way outlives the day", d.getIntOr("state1", -1) == Bounties.SENT);
            p = eternia.dev.Mock.again(p);
            d = p.getData(Bounties.DATA);
            d.putLong("back", Ravens.now(p));
            fly(p, bad, "with the reward");
            check(bad, "the raven pays once", count(p, Rewards.satchel(Rewards.Tier.UNCOMMON).getItem()) == 1 && d.getIntOr("state1", -1) == Bounties.PAID && Ravens.home(d));
            // A delivery only goes when it is sent, and takes its items along.
            Item hide = Parts.ITEMS.get("barkmaul_hide").get();
            p.getInventory().add(new ItemStack(hide, 4));
            Ravens.bird(p).age = 100;
            Ravens.tick(p);
            check(bad, "the raven took a delivery unasked", Ravens.home(d) && count(p, hide) == 4);
            check(bad, "a delivery is sent", Ravens.send(p, d, 2) && count(p, hide) == 1 && !Ravens.send(p, d, 2));
            d.putLong("back", Ravens.now(p));
            fly(p, bad, "again");
            check(bad, "a delivery is paid", count(p, Rewards.satchel(Rewards.Tier.RARE).getItem()) >= 1);
            // Every letter of every tale can be reached and finished, and the ranks open them.
            int letters = 0;
            for (; letters < 40; letters++) {
                Bounties.board(p);
                var g = Bounties.goal(d, Bounties.STORY);
                if (g == null) { if (d.getIntOr("tale", 0) >= Bounties.TALES.size() || Bounties.rank(d) == 6) break; Bounties.esteem(p, d, Bounties.NEEDS[Bounties.rank(d) + 1] - d.getIntOr("esteem", 0)); continue; }
                check(bad, g.id() + " came out of turn", g == Bounties.TALES.get(d.getIntOr("tale", 0)) && g.rank() <= Bounties.rank(d));
                Bounties.put(d, Bounties.STORY, g, Bounties.ACTIVE, g.count());
                if (g.deliver()) Bounties.put(d, Bounties.STORY, g, Bounties.SENT, 0); else Bounties.pack(p, d, Bounties.STORY);
                Bounties.pay(p, d, Bounties.STORY);
            }
            check(bad, "the tales stop at letter " + d.getIntOr("tale", 0), d.getIntOr("tale", 0) == Bounties.TALES.size());
            check(bad, "a high rank pays more", Bounties.coins(p, d, Bounties.ALL.get("rakefox_trouble")) == 20 * (10 + Bounties.rank(d)) / 10 && Bounties.rank(d) > 3);
            // Places and deeds.
            Bounties.put(d, 0, Bounties.ALL.get("deep_breath"), Bounties.ACTIVE, 0);
            Bounties.did(p, "explore", Bounties.ALL.get("deep_breath")::equals);
            check(bad, "a place is found", d.getIntOr("have0", 0) == 1);
            Bounties.put(d, 1, Bounties.ALL.get("first_dive"), Bounties.ACTIVE, 0);
            Bounties.put(d, 2, Bounties.ALL.get("deeper_dive"), Bounties.ACTIVE, 0);
            Bounties.cleared(p, 0);
            check(bad, "a Common dungeon counts only where it should", d.getIntOr("have1", 0) == 1 && d.getIntOr("have2", 0) == 0);
            return "raven earned, sent and back, " + Bounties.TALES.size() + " letters told";
        } finally { eternia.dev.Mock.leave(p); check(bad, "the raven stays behind", Ravens.bird(p) == null); }
    }

    private static void fly(ServerPlayer p, List<String> bad, String why) {
        Ravens.tick(p);
        var b = Ravens.bird(p);
        check(bad, "the raven comes " + why, b != null && b.mode() == Raven.COME);
        for (int i = 0; b != null && i < 150 && b.mode() == Raven.COME; i++) b.tick();
        check(bad, "the raven lands " + why, b != null && b.mode() == Raven.PERCH && b.distanceTo(p) < 2);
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
