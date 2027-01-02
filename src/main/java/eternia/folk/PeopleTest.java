package eternia.folk;

import eternia.dev.Mock;
import eternia.economy.Money;
import eternia.hunt.Bounties;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Launch test: the lines and shelves, a whole talk with every answer checked, and everyone's way through the city. CI requires "people OK". */
public final class PeopleTest {
    private PeopleTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    /** Someone with this role who only stands about: no place in the city's list. */
    public static Citizen stand(ServerLevel l, String role, BlockPos at, float yaw) { return stand(l, "stand_" + role, role, at, yaw); }
    public static Citizen stand(ServerLevel l, String as, String role, BlockPos at, float yaw) {
        var c = People.CITIZEN.get().create(l, EntitySpawnReason.COMMAND);
        Folks.dress(c, l.getSeed(), as, role, "", role.equals("child") ? "home1" : "", 0);
        c.home = c.work = at;
        c.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0); c.setYBodyRot(yaw); c.setYHeadRot(yaw);
        c.addTag("eternia_test_people");
        l.addFreshEntity(c);
        return c;
    }

    private static String say(ServerPlayer p, Citizen c, String... ids) { for (String id : ids) Talk.pick(p, c.getId(), id); return Talk.said(p); }

    static void floor(ServerLevel l, BlockPos at, boolean there) {
        for (int x = -3; x <= 12; x++) for (int z = -3; z <= 3; z++) l.setBlock(at.offset(x, -1, z), (there ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
    }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, q = null; Villager v = null;
        var made = new HashSet<Citizen>();
        var at = l.getRespawnData().pos().atY(300);
        try {
            l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 0);   // or whoever is put there cannot be found
            int goods = 0;
            for (String role : Lines.at("roles").keySet()) {
                goods += Lines.trades(Lines.role(role)).size();
                for (String part : new String[] {"about", "work"}) check(!Lines.strings(Lines.role(role), part).isEmpty(), role + " has nothing to say for " + part);
                for (String city : Lines.CITIES.keySet()) {
                var there = new Persona(city + "_x", "Someone", "cheerful", role, "", false);
                goods += there.lines("trades").equals(Lines.strings(Lines.role(role), "trades")) ? 0 : Lines.trades(Lines.role(there)).size();   // what that city sells instead
                }
            }
            for (var f : Lines.FAVOURS) {
                check(f.coins() > 0 && !f.ask().isEmpty() && f.roles().stream().allMatch(r -> Lines.at("roles", r) != null || Cast.PEOPLE.containsKey(r)), "favour " + f.id());
                check(f.carries() ? Lines.at("roles", f.to()) != null || Cast.PEOPLE.containsKey(f.to()) : f.item().startsWith("#") || Lines.item(f.item()) != Items.AIR, "favour " + f.id() + " asks for " + f.item());
            }
            for (String t : Lines.TEMPERS) for (String w : Lines.strings(Lines.temper(t), "gifts")) check(w.startsWith("#") || Lines.item(w) != Items.AIR, t + " likes " + w);

            // Everyone with a story: words, a trade, a thing to hold and a face of their own.
            var faces = new HashSet<Integer>();
            for (var c : Cast.PEOPLE.values()) {
                check(Lines.at("roles", c.role()) != null && Lines.at("tempers", c.temper()) != null && (c.house().isEmpty() || Cast.HOUSES.containsKey(c.house())), c.name() + " is no one the city knows");
                check(!c.own("chat").isEmpty() && (c.holds().isEmpty() || Lines.item(c.holds()) != Items.AIR), c.name() + " has nothing to say or holds nothing");
                check(faces.add(c.look().pack()) && Look.of(c.look().pack()).equals(c.look()), c.name() + " has someone else's face");
                check(c.house().equals(Look.BADGES[c.look().badge()]), c.name() + " wears the badge of " + Look.BADGES[c.look().badge()]);
            }

            floor(l, at, true);
            p = Mock.join(l, "people", at.getX() + .5, 300, at.getZ() + .5);
            var healer = stand(l, "healer", at.east(1), 90); made.add(healer);
            var smith = stand(l, "smith", at.east(2), 90); made.add(smith);
            var home = stand(l, "resident", at.east(3), 90); made.add(home);

            // Talking warms them up once a day; a page answers only what it offered.
            Talk.open(p, healer);
            check(!Talk.said(p).isEmpty() && healer.act() != Citizen.SIT, "the healer said nothing");
            say(p, healer, "chat", "chat");
            check(Bonds.points(p, healer.who().key()) == Bonds.CHAT, "two chats in a day gave " + Bonds.points(p, healer.who().key()));
            Talk.pick(p, healer.getId(), "mend"); Talk.pick(p, smith.getId(), "chat");
            check(Bonds.points(p, smith.who().key()) == 0, "someone answered who was not asked");

            // Healing is free for newcomers.
            p.removeAllEffects(); p.setHealth(2); p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
            say(p, healer, "heal");
            check(p.getHealth() == p.getMaxHealth() && !p.hasEffect(MobEffects.POISON), "the healer healed to " + p.getHealth());

            // Presents: rare things and rubbish come back, a liked one counts more, one a day.
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD)); say(p, healer, "gift");
            check(p.getMainHandItem().is(Items.DIAMOND_SWORD), "a sword was taken as a present");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 2)); say(p, healer, "gift");
            check(p.getMainHandItem().getCount() == 2, "dirt was taken as a present");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKIE, 3)); say(p, healer, "gift", "gift");
            check(p.getMainHandItem().getCount() == 2 && Bonds.points(p, healer.who().key()) > Bonds.CHAT, "a present left " + p.getMainHandItem().getCount() + " cookies");

            // Mending costs coins, and nothing happens without them.
            var pick = new ItemStack(Items.IRON_PICKAXE); pick.setDamageValue(200);
            p.setItemInHand(InteractionHand.MAIN_HAND, pick);
            Talk.open(p, smith); say(p, smith, "mend");
            check(p.getMainHandItem().getDamageValue() == 200, "mended for nothing");
            Money.reward(p, 1000); long had = Money.balance(p);
            say(p, smith, "mend");
            check(p.getMainHandItem().getDamageValue() == 0 && Money.balance(p) < had, "mending: damage " + p.getMainHandItem().getDamageValue() + ", coins " + had + " to " + Money.balance(p));

            // A favour: asked, brought, paid, and not twice in a day.
            Lines.Favour f = null; Citizen asks = null;
            for (int i = 0; i < 60 && (f == null || f.carries()); i++) { asks = stand(l, "resident", at.east(3), 90); made.add(asks); asks.become(new Persona("test_" + i, "Test Person", "cheerful", "resident", "Kin", false), Look.of(asks.look()), 1, false); f = Talk.today(p, asks.who()); }
            check(f != null && !f.carries(), "nobody wants anything today");
            Talk.open(p, asks); say(p, asks, "favour", "favour_yes");
            check(Bonds.favour(p).getStringOr("id", "").equals(f.id()), "the favour " + f.id() + " was not taken on");
            say(p, asks, "favour");
            check(!Bonds.favour(p).isEmpty(), "paid for nothing");
            for (var i : net.minecraft.core.registries.BuiltInRegistries.ITEM) if (f.wants(new ItemStack(i))) { for (int n = f.count(); n > 0; n -= 64) p.getInventory().add(new ItemStack(i, Math.min(n, i.getDefaultMaxStackSize()))); break; }
            had = Money.balance(p); int guild = Bounties.esteem(p);
            say(p, asks, "back", "favour");
            check(Bonds.favour(p).isEmpty() && Money.balance(p) >= had + f.coins() && Bounties.esteem(p) == guild + 1, "favour " + f.id() + ": coins " + had + " to " + Money.balance(p) + ", said: " + Talk.said(p));
            say(p, asks, "favour");
            check(Bonds.favour(p).isEmpty() && Bonds.done(p, asks.who().key(), "favour"), "a second favour in a day");

            // The King answers what he is asked, and a message for him arrives at him and nobody else.
            var king = stand(l, Cast.MONARCH, "monarch", at.east(4), 90); made.add(king);
            var smithy = stand(l, "forge", "smith", at.east(5), 90); made.add(smithy);
            check(king.who().name().equals("King Ilyan") && king.who().first().equals("King Ilyan") && smithy.who().name().equals("Marten Kettleblack"), "the cast: " + king.who() + ", " + smithy.who());
            var note = new net.minecraft.nbt.CompoundTag(); note.putString("id", "roof"); note.putString("from", "dorin"); note.putString("name", "Dorin");
            Bonds.favour(p, note);
            Talk.open(p, smithy);
            check(!Bonds.favour(p).isEmpty(), "the smith took the King's message");
            Talk.open(p, king);
            check(Bonds.favour(p).isEmpty() && Talk.said(p).startsWith("Every beam") && Bonds.points(p, "dorin") == Bonds.FAVOUR, "the King was told, and said: " + Talk.said(p));
            say(p, king, "ask", "ask:0");
            check(Talk.said(p).contains("vote"), "asked how he became king: " + Talk.said(p));
            Talk.open(p, smith);

            // Two at once: each has a page and a friendship of their own, and nobody is thrown out of a shop by the next customer.
            q = Mock.join(l, "people_two", at.getX() + 2.5, 300, at.getZ() + 1.5);
            var baker = stand(l, "baker", at.east(3), 90); made.add(baker);
            check(baker.typeHolder().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "cannot_be_possessed"))), "a demon could wear someone nobody can hurt");
            Talk.open(p, baker); Talk.open(q, baker);
            check(!Talk.said(q).isEmpty() && !Talk.said(p).isEmpty(), "the baker talks to one at a time");
            say(q, baker, "chat");
            check(Bonds.points(q, baker.who().key()) == Bonds.CHAT && Bonds.points(p, baker.who().key()) == 0, "friendship went to the wrong one");
            say(p, baker, "shop");
            check(baker.getTradingPlayer() == p && p.containerMenu != p.inventoryMenu, "the shop did not open");
            say(q, baker, "shop");
            check(baker.getTradingPlayer() == p && q.containerMenu == q.inventoryMenu && Talk.said(q).startsWith("One moment"), "two at one counter: " + Talk.said(q));
            p.closeContainer(); say(q, baker, "shop");
            check(baker.getTradingPlayer() == q, "the next customer was not served");
            q.closeContainer(); Talk.open(p, smith);

            // Somebody has something small for every race, once a day, and nobody likes to meet their own face.
            for (var e : Lines.at("kinds").entrySet()) {
                var kind = e.getValue().getAsJsonObject();
                check(java.util.Arrays.stream(Lines.text(kind, "role").split(" ")).allMatch(Lines.at("roles")::has) && Lines.item(Lines.text(kind, "item")) != net.minecraft.world.item.Items.AIR && kind.get("count").getAsInt() > 0 && Lines.text(kind, "line").contains("**"), "the present for " + e.getKey());
            }
            eternia.race.PlaytestRace.become(p, "kobold"); p.getInventory().clearContent();
            Talk.open(p, smith); say(p, smith, "treat");
            check(p.getInventory().contains(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET)) && Talk.said(p).contains("gold nuggets"), "nothing for a kobold: " + Talk.said(p));
            Talk.open(p, smith); check(!Talk.offers(p, "treat"), "a second present");
            eternia.race.PlaytestRace.become(p, "human");

            // Friends pay less.
            Bonds.add(p, smith.who().key(), 100);
            check(Bonds.price(p, smith.who().key(), 100) == 80, "a dear friend pays " + Bonds.price(p, smith.who().key(), 100));
            Talk.close(p);
            check(!smith.talking(), "still talking after goodbye");

            // A villager is someone, and always the same one.
            v = EntityTypes.VILLAGER.create(l, EntitySpawnReason.COMMAND); v.snapTo(at.getX() + 1.5, 300, at.getZ() + 1.5, 0, 0); l.addFreshEntity(v);
            var who = Persona.of(v);
            check(who.village() && !who.name().isBlank() && Persona.of(v).equals(who), "a villager without a name");
            Talk.open(p, v); Talk.pick(p, v.getId(), "chat");
            check(Bonds.points(p, who.key()) == Bonds.CHAT + 1, "a villager cannot be talked to, or likes a human no better: " + Bonds.points(p, who.key()));

            // A villager of the first Veyr becomes someone, with the same job at the same spot.
            var old = EntityTypes.VILLAGER.create(l, EntitySpawnReason.COMMAND); old.snapTo(at.getX() + 5.5, 300, at.getZ() + 1.5, 0, 0); old.addTag("eternia_capital_resident"); old.setCustomName(net.minecraft.network.chat.Component.literal("Master Smith")); l.addFreshEntity(old);
            eternia.city.Citizens.replace(l, old);
            var now = l.getEntitiesOfClass(Citizen.class, old.getBoundingBox().inflate(.2)); made.addAll(now);
            check(old.isRemoved() && now.size() == 1 && now.getFirst().who().role().equals("smith") && now.getFirst().entityTags().contains("eternia_capital_resident"), "the old smith became " + now);
            return "people OK (" + Lines.at("roles").size() + " trades, " + goods + " goods, " + Lines.FAVOURS.size() + " favours; " + eternia.city.Citizens.test() + ")";
        } catch (Exception e) {
            eternia.dev.Smoke.LOG.error("people", e);
            return "people FAILED: " + e.getMessage();
        } finally {
            floor(l, at, false);   // later tests need the open sky
            made.forEach(Citizen::discard); if (v != null) v.discard();
            if (p != null) { Talk.forget(p); Mock.leave(p); }
            if (q != null) { Talk.forget(q); Mock.leave(q); }
        }
    }
}
