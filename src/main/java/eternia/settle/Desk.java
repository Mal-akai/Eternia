package eternia.settle;

import eternia.text.Voice;
import eternia.city.Capital;
import eternia.economy.Money;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** What a founder can decide: where to settle, what to build, what to order. Every click on the city page ends here and is checked again. */
final class Desk {
    private Desk() {}
    /** Lots that Veyr buys from one settlement in a day, by stage. */
    static int sells(Settlement s) { return 6 + s.stage * 4; }
    private static final String[] NAMES = {"Mudwick", "Newhearth", "Lastchance", "Kettleford", "Bramblewick", "Firstlight", "Tumbledown", "Goodacre", "Oddly", "Pebbleton", "Hopewell", "Sevenpots", "Wandersend", "Larkrise", "Nettlebed", "Someday"};

    // ---- founding ----

    static String land(ServerLevel l, BlockPos p) {
        var b = l.getBiome(p); String id = b.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        if (id.contains("birch")) return "birch";
        if (id.contains("jungle")) return "jungle";
        if (id.contains("dark") || id.contains("swamp") || id.contains("pale")) return "dark";
        if (id.contains("desert") || id.contains("savanna") || id.contains("badlands") || id.contains("beach")) return "dry";
        return id.contains("taiga") || id.contains("snow") || id.contains("frozen") || id.contains("ice") || id.contains("grove") || id.contains("peak") || id.contains("slope") || b.value().coldEnoughToSnow(p, l.getSeaLevel()) ? "cold" : "meadow";
    }
    /** Why nobody can settle here, or null. */
    static String refuse(ServerLevel l, ServerPlayer p, BlockPos at) {
        if (l.dimension() != Level.OVERWORLD) return "{-Nobody wants to live here.} Plant it in the **Overworld**.";
        if (Settlements.owned(l, p.getUUID()) instanceof Settlement s) return "You already lead **" + s.name + "**. {-One settlement each.}";
        if (Capital.intersects(l, at, 160) || eternia.city.town.Town.near(l, at, 160)) return "{-Too close to a city.} Go a little further out.";
        for (var s : Settlements.of(l).all) if (Math.hypot(s.banner.getX() - at.getX(), s.banner.getZ() - at.getZ()) < Rules.APART) return "{-Too close to " + s.name + ".} Settlements need **" + Rules.APART + " blocks** between them.";
        return null;
    }
    /** Founds a camp around a banner that was just planted: a store, two tents and four people. Null when it worked. */
    static String found(ServerLevel l, ServerPlayer p, BlockPos at) {
        String no = refuse(l, p, at); if (no != null) return no;
        var s = new Settlement(); s.id = Settlements.of(l).next; s.owner = p.getUUID(); s.ownerName = p.getGameProfile().name(); s.banner = at.immutable(); s.land = land(l, at);
        s.name = NAMES[Math.floorMod(at.hashCode() * 31 + s.id, NAMES.length)];
        if (!pitch(l, s, "store")) return "{-No flat, dry ground for a City Store close by.} Try a more open place.";
        pitch(l, s, "tent"); pitch(l, s, "tent");
        s.stuff[Stuff.WOOD.ordinal()] = 400; s.stuff[Stuff.STONE.ordinal()] = 120; s.stuff[Stuff.FOOD.ordinal()] = 60; s.stuff[Stuff.METAL.ordinal()] = 20;
        Settlements.of(l).next++; Settlements.of(l).all.add(s);
        for (int i = 0; i < 4; i++) Life.arrive(l, s);
        s.write(l, "**" + s.ownerName + "** planted the banner. It began with 4 people."); s.clock = 1; s.tell(s.ownerName + " planted the banner. **" + s.name + "** began."); eternia.land.Chronicle.deed(p, "city", "**" + s.ownerName + "** founded **" + s.name + "**.", "founded " + s.name);
        Settlements.of(l).setDirty();
        if (wand(p).isEmpty()) p.getInventory().placeItemBackInInventory(new ItemStack(Settle.WAND.get()), net.minecraft.util.Prediction.SERVER_ONLY);
        eternia.fun.Fun.cheer(p, s.name.toUpperCase(java.util.Locale.ROOT), "**4 settlers** are here. {+They build by themselves!}", 0xffd75e);
        Voice.CITY.say("Your banner stands!", "**Click it** for your city page. Your {+Builder's Wand}: **right-click**, pick a building, place it. Name the town with **/settlement name**.").from(s.name).to(p);
        return null;
    }
    /** Finds a spot near the banner for a building and plans it there, its front towards the banner. */
    static boolean pitch(ServerLevel l, Settlement s, String id) {
        for (int r = 7; r <= Math.min(30, s.stage().radius() - 6); r += 2) for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8 + s.id; var p = s.banner.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
            if (!eternia.world.Loaded.column(l, p)) continue;
            var ground = Ground.under(l, new BlockPos(p.getX(), Ground.top(l, p.getX(), p.getZ()), p.getZ()));
            if (Math.abs(ground.getY() - s.banner.getY()) > 7) continue;
            var way = Direction.getApproximateNearest(s.banner.getX() - p.getX(), 0, s.banner.getZ() - p.getZ());
            if (fits(l, s, id, ground, Ground.turn(way), 2) == null) { site(s, id, ground, Ground.turn(way)); return true; }
        }
        return false;
    }

    // ---- building ----

    static String fits(ServerLevel l, Settlement s, String id, BlockPos at, int turn) { return fits(l, s, id, at, turn, 0); }
    /** Null when it can stand there with this many free blocks to the next building, or why not. */
    static String fits(ServerLevel l, Settlement s, String id, BlockPos at, int turn, int gap) {
        var plan = s.plan(id); var t = Settlement.turn(turn);
        BlockPos a = at.offset(plan.low().rotate(t)), b = at.offset(plan.high().rotate(t)), low = BlockPos.min(a, b), high = BlockPos.max(a, b);
        if (!s.near(low, 0) || !s.near(high, 0)) return "{-Outside your land.} It reaches **" + s.stage().radius() + " blocks** from the banner.";
        if (s.banner.getX() >= low.getX() - 2 && s.banner.getX() <= high.getX() + 2 && s.banner.getZ() >= low.getZ() - 2 && s.banner.getZ() <= high.getZ() + 2) return "The **banner** is in the way.";
        for (var x : s.sites) {
            var p = s.plan(x); BlockPos c = x.world(p.low()), d = x.world(p.high()), lo = BlockPos.min(c, d), hi = BlockPos.max(c, d);
            if (low.getX() <= hi.getX() + gap && high.getX() >= lo.getX() - gap && low.getZ() <= hi.getZ() + gap && high.getZ() >= lo.getZ() - gap) return "The **" + s.title(x.plan) + "** is in the way.";
        }
        return Ground.refuse(l, plan, at, turn);
    }
    private static Settlement.Site site(Settlement s, String id, BlockPos at, int turn) { var x = new Settlement.Site(); x.id = s.nextSite++; x.plan = id; x.at = at.immutable(); x.turn = turn; s.sites.add(x); return x; }
    /** What a player still has to learn before this can be planned, or null. "tech:id:name" is a technology, "spells:n" is any n spells. */
    static String lacks(ServerPlayer p, String id) {
        var k = Rules.KINDS.get(id); if (k == null || k.asks().isEmpty() || p.isCreative()) return null;
        var a = k.asks().split(":");
        if (a[0].equals("tech")) return eternia.science.Science.knows(p, a[1]) ? null : "Research **" + a[2] + "** first (Codex, Science).";
        long knows = eternia.artisans.PlayerPoints.skills(p).stream().filter(x -> x.startsWith("spell_")).count(), needs = Long.parseLong(a[1]);
        return knows >= needs ? null : "Learn **" + needs + " spells** first. You know **" + knows + "**.";
    }
    static String place(ServerPlayer p, Settlement s, String id, BlockPos at, int turn) {
        if (s.ruined || !s.friend(p.getUUID())) return "{-This is not your settlement.}";
        var k = Rules.KINDS.get(id);
        if (k == null && !s.designs.containsKey(id)) return "{-There is no such plan.}";
        if (k != null && k.stage() > s.stage) return "You need a **" + Rules.STAGES.get(k.stage()).title() + "** for that.";
        if (lacks(p, id) instanceof String no) return no;
        if (id.equals("store") && s.sites.stream().anyMatch(x -> x.plan.equals("store"))) return "One **City Store** is enough. Build a **Storehouse** for more room.";
        if (Crew.open(s).size() >= 5) return "{-Five plans are waiting already.} Let your builders catch up.";
        String no = fits(p.level(), s, id, at, turn); if (no != null) return no;
        site(s, id, at, turn); Settlers.assign(p.level(), s);
        return null;
    }
    static String copy(ServerPlayer p, Settlement s, BlockPos a, BlockPos b) {
        if (s.designs.size() >= Copies.MOST) return "{-You have " + Copies.MOST + " copies already.} Forget one on the **Build** page first.";
        var drawn = Copies.draw(p.level(), a, b, p.getDirection().getOpposite());
        String id = "own" + (s.designs.keySet().stream().mapToInt(k -> Integer.parseInt(k.substring(3))).max().orElse(0) + 1);
        var plan = Copies.read(id, drawn);
        if (plan.cost().values().stream().mapToInt(Integer::intValue).sum() < 12) return "{-There is hardly anything to copy.} It takes **wood, stone and metal** blocks.";
        String title = "My house " + id.substring(3); drawn.putString("title", title);
        s.designs.put(id, new Settlement.Design(title, drawn, plan));
        return null;
    }

    // ---- the page ----

    static void open(ServerPlayer p, Settlement s, String tab) { send(p, s, tab, ""); }
    static void send(ServerPlayer p, Settlement s, String tab, String said) { PacketDistributor.sendToPlayer(p, new SettleSync(page(p, s, tab, said))); }

    static CompoundTag page(ServerPlayer p, Settlement s, String tab, String said) {
        var t = new CompoundTag(); var next = s.stage + 1 < Rules.STAGES.size() ? Rules.STAGES.get(s.stage + 1) : null;
        t.putInt("id", s.id); t.putString("tab", tab); t.putString("said", said); t.putString("name", s.name); t.putString("land", s.land); t.putString("owner", s.ownerName); t.putInt("stage", s.stage); t.putString("title", s.stage().title());
        t.putBoolean("ruined", s.ruined); t.putInt("people", s.people.size()); t.putInt("most", s.stage().people()); t.putInt("beds", s.beds()); t.putInt("mood", (int) Math.round(s.mood)); t.putInt("wants", (int) Life.wants(s)); t.putInt("room", s.room()); t.putInt("trouble", Life.trouble(s));
        t.putInt("damage", (int) Math.ceil(s.damage() * 100)); t.putString("lacks", s.lacks == null ? "" : s.lacks.title()); t.putString("focus", s.focus == null ? "" : s.focus.id());
        for (var k : Stuff.values()) { t.putInt("has_" + k.id(), (int) s.has(k)); t.putInt("rate_" + k.id(), (int) Math.round(s.rate[k.ordinal()] * 10)); }
        var why = new ListTag(); for (var r : Life.reasons(s)) { var o = new CompoundTag(); o.putString("text", r.text()); o.putInt("mood", r.mood()); why.add(o); } t.put("why", why);
        if (next != null) {
            t.putString("next", next.title()); var a = new ListTag();
            for (var n : Life.needs(s)) { var o = new CompoundTag(); o.putString("text", n.text()); o.putBoolean("met", n.met()); o.putString("have", n.have()); a.add(o); }
            if (next.count() > 0) { var o = new CompoundTag(); int have = p.getInventory().countItem(Rules.item(next.bring())); o.putString("text", "You bring **" + next.count() + " " + new ItemStack(Rules.item(next.bring())).getHoverName().getString() + "**"); o.putBoolean("met", have >= next.count() || p.isCreative()); o.putString("have", Math.min(have, next.count()) + "/" + next.count()); a.add(o); }
            t.put("needs", a);
        }
        var work = new ListTag();
        for (var x : s.sites) { var o = new CompoundTag(); o.putInt("id", x.id); o.putString("plan", x.plan); o.putString("title", s.title(x.plan)); o.putBoolean("done", x.done); o.putInt("part", x.done ? (int) Math.ceil(x.damage * 100) : 100 * x.cursor / Math.max(1, s.plan(x).cells().size())); work.add(o); }
        t.put("sites", work);
        var own = new ListTag(); s.designs.forEach((k, d) -> { var o = new CompoundTag(); o.putString("id", k); o.putString("title", d.title()); o.putInt("beds", d.plan().beds().size()); for (var c : d.plan().cost().entrySet()) o.putInt(c.getKey().id(), c.getValue()); own.add(o); }); t.put("own", own);
        var news = new ListTag(); s.news.forEach(n -> news.add(StringTag.valueOf(n))); t.put("news", news);
        var locked = new CompoundTag(); for (var k : Rules.KINDS.values()) if (lacks(p, k.id()) instanceof String no) locked.putString(k.id(), no); t.put("locked", locked);
        var now = Perils.now(s); t.putString("now", now != null ? now.kind.title : s.peril == null ? "" : s.peril.title); t.putInt("nowIn", now != null || s.peril == null ? 0 : s.perilIn); t.putString("sky", s.sky); t.putInt("held", s.held);
        var perils = new ListTag();
        for (var k : Perils.Kind.values()) {
            if (k == Perils.Kind.STORM) continue;   // the same buildings answer both
            boolean both = k == Perils.Kind.QUAKE; var o = new CompoundTag(); o.putString("title", both ? "Earthquakes and storms" : k.title); o.putString("harm", both ? "Walls crack and roofs come down." : k.harm); o.putString("guard", k.guard); o.putInt("ready", Perils.answers(s, k.guard).size());
            for (var x : s.sites) if (Rules.KINDS.get(x.plan) instanceof Rules.Kind b && b.guard().equals(k.guard)) o.putString("has_" + x.plan, !x.done ? "being built" : !x.works() ? "broken" : !Perils.staffed(s, x) ? "nobody works there" : "ready");
            perils.add(o);
        }
        t.put("perils", perils);
        var book = new ListTag(); long today = l0(p) / 24000; for (int i = s.book.size() - 1; i >= 0; i--) { String b = s.book.get(i); int cut = b.indexOf('|'); long ago = today - Long.parseLong(b.substring(0, cut)); book.add(StringTag.valueOf((ago <= 0 ? "**Today:** " : ago == 1 ? "**Yesterday:** " : "**" + ago + " days ago:** ") + b.substring(cut + 1))); } t.put("book", book);
        t.putBoolean("trade", s.first("trade") != null); t.putInt("left", sells(s) - today(p.level(), s)); t.putLong("coins", Money.balance(p) + Money.bank(p));
        int carries = 0; for (int i = 9; i < 36; i++) carries += Stuff.value(p.getInventory().getItem(i)) * p.getInventory().getItem(i).getCount(); t.putInt("carries", carries);
        t.putBoolean("mine", p.getUUID().equals(s.owner)); t.putBoolean("friend", s.friend(p.getUUID()));
        return t;
    }
    private static long l0(ServerPlayer p) { return p.level().getOverworldClockTime(); }
    private static int today(ServerLevel l, Settlement s) { long day = l.getOverworldClockTime() / 24000; if (s.day != day) { s.day = day; s.sold = 0; } return s.sold; }

    /** A click on the page. Returns what to say. */
    static String act(ServerPlayer p, Settlement s, String what, String with, int n) {
        var l = p.level().getServer().overworld(); var k = Stuff.of(with);   // orders come from other dimensions too
        if (s.ruined) return what.equals("claim") ? claim(p, s) : "{-This is a ruin.}";
        if (!s.friend(p.getUUID())) return "{-This is not your settlement.}";
        switch (what) {
            case "plan" -> {
                var kind = Rules.KINDS.get(with); var own = s.designs.get(with);
                if (kind == null && own == null) return "{-There is no such plan.}";
                if (kind != null && kind.stage() > s.stage) return "You need a **" + Rules.STAGES.get(kind.stage()).title() + "** for that.";
                if (lacks(p, with) instanceof String no) return no;
                Wand.hold(grab(p), with, s.title(with), s.land, own == null ? null : own.drawn());
                Wand.say(p, "**Point at the ground** and **right-click** to place the **" + s.title(with) + "**.");
                return "";
            }
            case "copy" -> { Wand.hold(grab(p), "copy", "copy a building", s.land, null); Wand.say(p, "**Right-click** one **corner** of your building, then the **opposite corner** up at the roof."); return ""; }
            case "wand" -> { grab(p); return "It is in your hand."; }
            case "forget" -> { if (s.sites.stream().anyMatch(x -> x.plan.equals(with))) return "One of them still stands. {-Take it off the list first.}"; s.designs.remove(with); return "Forgotten."; }
            case "drop" -> {
                var x = s.site(n); if (x == null) return "";
                if (x.plan.equals("store")) return "The **City Store** has to stay.";
                boolean new_ = !x.done && x.cursor == 0; Trophies.clear(l, s, x); Crew.drop(s, x); Settlers.assign(l, s);
                return new_ ? "Cancelled." : "Your people leave the **" + s.title(x.plan) + "** alone now. What stands stays standing.";
            }
            case "focus" -> { s.focus = k == s.focus ? null : k; return s.focus == null ? "Everyone works as usual." : "{+More " + s.focus.id() + "}, a little less of the rest."; }
            case "grow" -> { String no = Life.grow(p, s); return no == null ? "{+Congratulations!}" : no; }
            case "put" -> { int got = 0; for (int i = 9; i < 36; i++) got += put(s, p.getInventory().getItem(i)); p.getInventory().setChanged(); return got == 0 ? "Nothing in your bag for the store. {-Your hotbar is left alone.}" : "{+" + got + "} put in the City Store."; }
            case "take" -> {
                if (k == null) return ""; int units = 16 * k.worth();
                if (s.has(k) < units) return "{-There is not enough} " + k.id() + ".";
                s.add(k, -units); p.getInventory().placeItemBackInInventory(new ItemStack(switch (k) { case WOOD -> Rules.item(log(s)); case STONE -> Items.COBBLESTONE; case FOOD -> Items.BREAD; case METAL -> Items.IRON_INGOT; }, 16), net.minecraft.util.Prediction.SERVER_ONLY);
                return "You take 16 of them.";
            }
            case "buy" -> { return k == null ? "" : buy(p, s, k, Math.clamp(n, 1, 8)); }
            case "sell" -> { return k == null ? "" : sell(p, s, k); }
            case "leave" -> {
                if (!p.getUUID().equals(s.owner)) return "Only **" + s.ownerName + "** can do that.";
                for (var x : List.copyOf(s.people)) Settlers.gone(l, x); s.people.clear(); Life.fall(l, s); return "";
            }
            default -> { return ""; }
        }
    }
    static String log(Settlement s) { return "minecraft:" + Draft.Palette.of(s.land).wood() + "_log"; }
    private static ItemStack wand(ServerPlayer p) {
        if (p.getMainHandItem().is(Settle.WAND.get())) return p.getMainHandItem();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Settle.WAND.get())) return p.getInventory().getItem(i);
        return ItemStack.EMPTY;
    }
    /** Puts the wand in the player's hand, a new one if they lost it: whoever closes the page can place at once. */
    static ItemStack grab(ServerPlayer p) {
        var bag = p.getInventory(); var wand = wand(p); int from = -1, to = bag.getSelectedSlot();
        for (int i = 0; i < bag.getContainerSize() && !wand.isEmpty(); i++) if (bag.getItem(i) == wand) { from = i; break; }
        if (from >= 0 && from < 9) to = from;
        else {
            for (int i = 0; i < 9 && !bag.getItem(to).isEmpty(); i++) if (bag.getItem(i).isEmpty()) to = i;
            var other = bag.getItem(to);
            if (from < 0) { wand = new ItemStack(Settle.WAND.get()); bag.setItem(to, wand); if (!other.isEmpty()) bag.placeItemBackInInventory(other, net.minecraft.util.Prediction.SERVER_ONLY); }
            else { bag.setItem(to, wand); bag.setItem(from, other); }
        }
        bag.setSelectedSlot(to); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(to));
        return wand;
    }
    /** Puts as much of this stack in the store as there is room for. Returns how much that was. */
    static int put(Settlement s, ItemStack x) {
        var k = Stuff.of(x); if (k == null) return 0; int each = Stuff.value(x), n = (int) Math.min(x.getCount(), (s.room() - s.has(k)) / each);
        if (n <= 0) return 0; s.add(k, n * each); x.shrink(n); return n * each;
    }

    // ---- the Trade Post ----

    static String buy(ServerPlayer p, Settlement s, Stuff k, int lots) {
        if (s.first("trade") == null) return "Build a **Trade Post** first.";
        if (s.has(k) + k.lot * lots > s.room()) return "{-No room} for that much " + k.id() + ". A **Storehouse** makes room.";
        if (!p.isCreative() && !Money.charge(p, (long) k.buy * lots)) return "{-You can't pay that:} **" + Money.format((long) k.buy * lots) + "**.";
        s.add(k, k.lot * lots); s.lacks = null;
        var at = s.first("trade").at; p.level().playSound(null, at, net.minecraft.sounds.SoundEvents.HORSE_GALLOP, net.minecraft.sounds.SoundSource.NEUTRAL, 1, 1);
        return "{+" + k.lot * lots + " " + k.id() + "} arrived from Veyr.";
    }
    static String sell(ServerPlayer p, Settlement s, Stuff k) {
        if (s.first("trade") == null) return "Build a **Trade Post** first.";
        if (today(p.level(), s) >= sells(s)) return "{-Veyr buys no more today.} Tomorrow again.";
        if (s.has(k) < k.lot) return "{-There is not enough} " + k.id() + ".";
        s.add(k, -k.lot); s.sold++; Money.reward(p, k.sell);
        return "Sold for {+" + Money.format(k.sell) + "}.";
    }

    static String claim(ServerPlayer p, Settlement s) {
        if (Settlements.owned(p.level(), p.getUUID()) instanceof Settlement other) return "You already lead **" + other.name + "**. {-One settlement each.}";
        if (!p.isCreative() && !Money.charge(p, Rules.CLAIM)) return "{-You can't pay that:} **" + Money.format(Rules.CLAIM) + "** for bread and tools.";
        Life.claim(p.level(), s, p.getUUID(), p.getGameProfile().name());
        return "{+It is yours now.}";
    }
}
