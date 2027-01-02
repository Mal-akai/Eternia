package eternia.science;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.rewards.Rewards;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Each player studies one technology at a time. Progress lives in their journal, so it survives death. */
public final class Research {
    private Research() {}
    /** A shortcut quest takes this share off the samples and the time. */
    static final double SHORTCUT = .4;

    static List<String> list(CompoundTag j, String key) {
        var out = new ArrayList<String>();
        for (String s : j.getStringOr(key, "").split(",")) if (!s.isEmpty()) out.add(s);
        return out;
    }
    private static boolean add(CompoundTag j, String key, String id) {
        var l = list(j, key);
        if (l.contains(id)) return false;
        l.add(id);
        j.putString(key, String.join(",", l));
        return true;
    }
    static boolean knows(ServerPlayer p, String id) { return list(PlayerPoints.journal(p), "sciKnown").contains(id); }

    static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)); }
    static int after(int n, boolean quest) { return quest ? (int) Math.ceil(n * (1 - SHORTCUT)) : n; }

    private static void say(ServerPlayer p, String text) { Voice.SCIENCE.line(text).from("Research Desk").to(p); }

    static void sync(ServerPlayer p, boolean open) {
        var j = PlayerPoints.journal(p);
        PacketDistributor.sendToPlayer(p, new ScienceSync(list(j, "sciKnown"), list(j, "sciQuests"), j.getStringOr("sciNow", ""),
            j.getIntOr("sciLeft", 0), j.getIntOr("sciTotal", 0), open));
    }

    private static boolean atDesk(ServerPlayer p) {
        for (var at : BlockPos.betweenClosed(p.blockPosition().offset(-5, -4, -5), p.blockPosition().offset(5, 4, 5)))
            if (p.level().getBlockState(at).is(Science.DESK.get())) return true;
        return false;
    }

    /** Takes the whole bill or nothing. Creative players pay nothing. */
    private static boolean pay(ServerPlayer p, Map<String, Integer> bill, boolean quest) {
        if (p.isCreative()) return true;
        var bag = p.getInventory();
        for (var e : bill.entrySet()) {
            int need = after(e.getValue(), quest) - bag.countItem(item(e.getKey()));
            if (need > 0) { say(p, "{-You still need " + need + " " + new ItemStack(item(e.getKey())).getHoverName().getString() + ".}"); return false; }
        }
        for (var e : bill.entrySet()) {
            int need = after(e.getValue(), quest);
            for (int i = 0; i < bag.getContainerSize() && need > 0; i++) {
                var s = bag.getItem(i);
                if (!s.is(item(e.getKey()))) continue;
                int n = Math.min(need, s.getCount());
                s.shrink(n);
                need -= n;
            }
        }
        bag.setChanged();
        return true;
    }

    static void ask(ServerPlayer p, ScienceSync.Ask a) {
        var t = Tech.ALL.get(a.id());
        if (t == null || !t.ready() || !p.isAlive() || p.isSpectator()) return;
        if (!atDesk(p)) { say(p, "{-Go to a Research Desk first.}"); return; }
        var j = PlayerPoints.journal(p);
        boolean known = knows(p, t.id());
        if (a.build() >= 0) {
            if (!known || a.build() >= t.builds().size()) return;
            var b = t.builds().get(a.build());
            if (!pay(p, b.cost(), false)) return;
            Rewards.give(p, new ItemStack(item(b.makes()), b.count()));
            p.level().playSound(null, p.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, .7f, 1.2f);
            return;
        }
        if (known) return;
        for (String n : t.needs()) if (!knows(p, n)) { say(p, "{-Learn " + Tech.ALL.get(n).name() + " first.}"); return; }
        String busy = j.getStringOr("sciNow", "");
        if (!busy.isEmpty()) { say(p, "{-You are already studying " + Tech.ALL.get(busy).name() + ".}"); return; }
        boolean quest = list(j, "sciQuests").contains(t.id());
        if (!pay(p, t.samples(), quest)) return;
        int ticks = after(t.minutes() * 1200, quest);
        j.putString("sciNow", t.id());
        j.putInt("sciLeft", ticks);
        j.putInt("sciTotal", ticks);
        PlayerPoints.save(p);
        say(p, "**Studying " + t.name() + ".** You can walk away and do other things.");
        sync(p, false);
    }

    /** A shortcut quest is done. If it is being studied right now, the rest goes faster. */
    static void quest(ServerPlayer p, String id) {
        var j = PlayerPoints.journal(p);
        if (list(j, "sciKnown").contains(id) || !add(j, "sciQuests", id)) return;
        if (j.getStringOr("sciNow", "").equals(id)) {
            j.putInt("sciLeft", after(j.getIntOr("sciLeft", 0), true));
            j.putInt("sciTotal", after(j.getIntOr("sciTotal", 0), true));
        }
        PlayerPoints.save(p);
        say(p, "{+Shortcut found!} **" + Tech.ALL.get(id).name() + "** now costs **40%** less to study.");
        sync(p, false);
    }
    static void nearby(ServerLevel l, BlockPos at, String id) { nearby(l, at, id, 16); }
    static void nearby(ServerLevel l, BlockPos at, String id, double far) {
        for (var p : l.players()) if (!p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(at)) < far * far) quest(p, id);
    }

    /** A look through the lens at a kind of creature this player had not looked at before. */
    static void studied(ServerPlayer p, net.minecraft.world.entity.LivingEntity e) {
        var j = PlayerPoints.journal(p);
        if (list(j, "sciSeen").size() >= 10 || !add(j, "sciSeen", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString())) return;
        PlayerPoints.save(p);
        if (list(j, "sciSeen").size() == 10) quest(p, "s3");
    }

    /** A fallen star has gone cold while they waited, a volcano is done with them, and a ghoul lives again. */
    public static void star(ServerLevel l, BlockPos at) { nearby(l, at, "m5"); }
    public static void erupted(ServerPlayer p) { if (p.isAlive() && !eternia.dev.Mock.is(p)) quest(p, "w5"); }
    public static void cured(ServerLevel l, BlockPos at) { nearby(l, at, "b5"); }
    /** Someone is back at the spot where they fell. */
    public static void body(ServerPlayer p) { if (!eternia.dev.Mock.is(p)) quest(p, "s6"); }
    /** Once a second: more Tao than the soul has room for, and one of every mote. */
    static void earns(ServerPlayer p) {
        var soul = eternia.life.Souls.of(p);
        if (soul.current() > soul.capacity()) quest(p, "f6");
        if (soul.capacity() >= 200) quest(p, "p7");
        if (PlayerPoints.journal(p).getBooleanOr("wordKnown", false)) quest(p, "s7");
        if (p.tickCount % 100 == 0 && p.getInventory().countItem(eternia.forging.Forging.HIIHIIROKANE.get()) > 0) quest(p, "m7");
        if (p.tickCount % 100 == 0 && p.getInventory().countItem(Science.PART.get()) > 0) quest(p, "m8");
        if (p.tickCount % 1200 == 0) Xenari.visit(p);
        if (p.tickCount % 100 == 0 && !p.level().dimension().equals(Stars.XENAR) && eternia.artisans.Ambient.land(p.level(), p.blockPosition()) == 0) quest(p, "f7");
        if (p.tickCount % 100 == 0 && Ring.MOTES.stream().allMatch(m -> p.getInventory().countItem(Ring.mote(m)) > 0)) quest(p, "m6");
    }
    /** Every kind of power plant that ran near each player, and when. */
    private static final Map<ServerPlayer, Map<net.minecraft.world.level.block.Block, Long>> PLANTS = new java.util.WeakHashMap<>();
    private static final int KINDS = 6;
    static void plant(ServerLevel l, BlockPos at, net.minecraft.world.level.block.state.BlockState s) {
        if (!s.is(Science.WIND.get()) && !s.is(Science.WATER.get()) && !s.is(Science.BOILER.get()) && !s.is(Science.GENERATOR.get()) && !s.is(Science.REACTOR.get()) && !s.is(Science.FUSION.get())) return;
        for (var p : l.players()) {
            if (p.distanceToSqr(Vec3.atCenterOf(at)) > 96 * 96 || eternia.dev.Mock.is(p)) continue;
            var seen = PLANTS.computeIfAbsent(p, k -> new java.util.HashMap<>());
            seen.put(s.getBlock(), l.getGameTime());
            if (seen.size() < KINDS) continue;
            seen.values().removeIf(t -> t < l.getGameTime() - 100);
            if (seen.size() == KINDS) quest(p, "p8");
        }
    }
    /** One more second alive in a Decaying Field. */
    static void decayed(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        int n = j.getIntOr("sciDecay", 0) + 1;
        if (n > 30) return;
        j.putInt("sciDecay", n);
        if (n == 30 && !eternia.dev.Mock.is(p)) quest(p, "w8");
    }
    /** Takes this many ticks off what is being studied, and names it. Null when nothing is. */
    static String hurry(ServerPlayer p, int ticks) {
        var j = PlayerPoints.journal(p);
        var t = Tech.ALL.get(j.getStringOr("sciNow", ""));
        if (t == null) return null;
        j.putInt("sciLeft", Math.max(20, j.getIntOr("sciLeft", 0) - ticks));
        PlayerPoints.save(p);
        sync(p, false);
        return t.name();
    }
    static void uranium(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        int n = j.getIntOr("sciUranium", 0);
        if (n >= 5 || eternia.dev.Mock.is(p)) return;
        j.putInt("sciUranium", ++n);
        PlayerPoints.save(p);
        if (n == 5) quest(p, "p5");
    }

    /** An Epic deposit, or a rarer one, mined out whole. */
    public static void dug(ServerPlayer p) { if (!eternia.dev.Mock.is(p)) quest(p, "p4"); }
    /** A pattern traced by hand at an enchanting table, one more of the sums a computer will do. */
    public static void traced(ServerPlayer p, String key) {
        var j = PlayerPoints.journal(p);
        if (eternia.dev.Mock.is(p) || list(j, "sciTraced").size() >= 10 || !add(j, "sciTraced", key)) return;
        PlayerPoints.save(p);
        if (list(j, "sciTraced").size() == 10) quest(p, "m4");
    }

    /** Mana went through a pump near these players. */
    static void pumped(ServerLevel l, BlockPos at, double n) {
        for (var p : l.players()) {
            if (p.isSpectator() || p.distanceToSqr(Vec3.atCenterOf(at)) > 256) continue;
            var j = PlayerPoints.journal(p);
            double sum = j.getDoubleOr("sciPumped", 0);
            if (sum >= 50) continue;
            j.putDouble("sciPumped", sum + n);
            PlayerPoints.save(p);
            if (sum + n >= 50) quest(p, "m2");
        }
    }

    /** For admins and test tools: teaches one technology, or all that can be studied when id is "all". Returns how many were new. */
    public static int grant(ServerPlayer p, String id) {
        var j = PlayerPoints.journal(p);
        int n = 0;
        for (var t : Tech.ALL.values()) if (t.ready() && (id.equals("all") || id.equals(t.id())) && add(j, "sciKnown", t.id())) {
            n++;
            if (j.getStringOr("sciNow", "").equals(t.id())) j.remove("sciNow");
        }
        PlayerPoints.save(p);
        sync(p, false);
        return n;
    }
    /** Forgets one technology with its shortcut and study time, or everything when id is "all". */
    public static int clear(ServerPlayer p, String id) {
        var j = PlayerPoints.journal(p);
        int n = 0;
        for (String key : List.of("sciKnown", "sciQuests")) {
            var l = list(j, key);
            int before = l.size();
            l.removeIf(t -> id.equals("all") || id.equals(t));
            if (key.equals("sciKnown")) n = before - l.size();
            j.putString(key, String.join(",", l));
        }
        if (id.equals("all") || id.equals(j.getStringOr("sciNow", ""))) j.remove("sciNow");
        if (id.equals("all") || id.equals("p1")) j.remove("sciStorm");
        if (id.equals("all") || id.equals("m2")) j.remove("sciPumped");
        if (id.equals("all") || id.equals("m4")) j.remove("sciTraced");
        if (id.equals("all") || id.equals("w8")) j.remove("sciDecay");
        if (id.equals("all") || id.equals("s3")) j.remove("sciSeen");
        PlayerPoints.save(p);
        sync(p, false);
        return n;
    }

    /** Once a second: study, and look for the shortcuts a player can do anywhere. */
    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !p.isAlive() || eternia.dev.Mock.is(p)) return;
        second(p);
    }
    static void second(ServerPlayer p) {
        if (p.isUsingItem() && p.getUseItem().is(Items.SPYGLASS)) quest(p, "s1");
        if (p.getMainHandItem().has(DataComponents.LODESTONE_TRACKER) || p.getOffhandItem().has(DataComponents.LODESTONE_TRACKER)) quest(p, "f1");
        var j = PlayerPoints.journal(p);
        if (j.getIntOr("smithXP", 0) > 0) quest(p, "m1");
        boolean dressed = true;
        for (var s : Suit.SLOTS) dressed &= BuiltInRegistries.ITEM.getKey(p.getItemBySlot(s).getItem()).getPath().startsWith("forged_");
        if (dressed) quest(p, "b4");
        if (p.getY() > 250) quest(p, "b2");
        if (p.getStats().getValue(Stats.CUSTOM.get(Stats.HORSE_ONE_CM)) >= 100_000) quest(p, "b3");
        if (eternia.forging.Forging.pure(p.getMainHandItem())) quest(p, "m3");
        if (p.getStats().getValue(Stats.CUSTOM.get(Stats.MINECART_ONE_CM)) >= 50_000) quest(p, "b1");
        if (p.level().isThundering() && p.level().canSeeSky(p.blockPosition()) && j.getIntOr("sciStorm", 0) < 120) {
            int s = j.getIntOr("sciStorm", 0) + 1;
            j.putInt("sciStorm", s);
            if (s == 120) quest(p, "p1");
        }
        String now = j.getStringOr("sciNow", "");
        if (now.isEmpty()) return;
        int left = j.getIntOr("sciLeft", 0) - 20;
        j.putInt("sciLeft", Math.max(0, left));
        if (left <= 0) {
            add(j, "sciKnown", now);
            j.remove("sciNow");
            var t = Tech.ALL.get(now);
            eternia.folk.Civic.did(p, "study");
            if (t != null && t.age() >= 5) eternia.land.Chronicle.first(p, "study:" + now, "**" + p.getGameProfile().name() + "** was the **first** to understand the **" + t.name() + "**.", "first understood the " + t.name());
            if (t != null) say(p, "{+You learned " + t.name() + "!} Use a **Research Desk** to build it.");
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .6f, 1.4f);
        }
        PlayerPoints.save(p);
        sync(p, false);
    }
}
