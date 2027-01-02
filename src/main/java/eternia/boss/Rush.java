package eternia.boss;

import eternia.artisans.PlayerPoints;
import eternia.rewards.Rewards;
import eternia.text.Voice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Reply All, the boss rush: three letters ({@link Letter}) addressed to "Everybody" bring three bosses, one after another, each of a
 * higher level than the last. They come angry, and the next one is there ten seconds after the last fell. It is lost as soon as nobody is
 * left to fight, because a boss that is left alone mends. Whoever fought all three gets a prize on top of what each boss pays.
 * It costs three days of letters, so nobody earns more bosses by it. Lives in memory only: a restart ends it. PROVISIONAL BALANCE: every number.
 */
final class Rush {
    private Rush() {}
    /** Letters it takes, and bosses it brings. */
    static final int LETTERS = 3, BOSSES = 3;
    /** Ticks between two bosses, how long the next one waits for somebody to come near, and how far the group may be spread. */
    static final int BREATHER = 200, PATIENCE = 1200; static final double TEAM = 96;
    /** How far below the last boss the first may be. */
    static final int SPAN = 20;
    private static final String BEST = "eternia_boss_rush";

    private static final class Run {
        final ServerLevel w; final List<BossSpec> bosses; final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
        Vec3 at; int step = -1, wait, idle; Boss now; boolean fought;
        /** Who fought every boss so far. Null before the first has fallen. */
        Set<UUID> team;
        Run(ServerLevel w, List<BossSpec> bosses, Vec3 at) { this.w = w; this.bosses = bosses; this.at = at; }
        int top() { return bosses.getLast().level(); }
    }
    private static final List<Run> ALL = new ArrayList<>();
    static void stop() { ALL.forEach(r -> r.bar.removeAllPlayers()); ALL.clear(); }

    // ---- the letter ---------------------------------------------------------------------------------------------
    private static final Pattern NAME = Pattern.compile("(?:everybody|everyone|replyall)(\\d{0,3})");
    /** Which level a letter to everybody asks for, 0 when it leaves that open, or -1 when it is for somebody else. {@code plain} has only small letters and digits. */
    static int asks(String plain) { var m = NAME.matcher(plain); return !m.matches() ? -1 : m.group(1).isEmpty() ? 0 : Mth.clamp(Integer.parseInt(m.group(1)), 1, Ladder.TOP); }
    /** Three that can walk here, weakest first: the last is the one nearest to this level, the others stand up to {@link #SPAN} below it. Null when too few live in this world. */
    static List<BossSpec> bill(ServerLevel w, int level, RandomSource rng) {
        var all = new ArrayList<BossSpec>(); BossSpec.each(b -> { if (b.dimension == w.dimension() && !b.swims && b.place != null) all.add(b); }); if (all.size() < BOSSES) return null;
        all.sort(java.util.Comparator.comparingInt(BossSpec::level)); int last = BOSSES - 1;
        for (int i = last; i < all.size(); i++) if (Math.abs(all.get(i).level() - level) < Math.abs(all.get(last).level() - level)) last = i;
        int from = last; while (from > 0 && all.get(last).level() - all.get(from - 1).level() <= SPAN) from--; from = Math.min(from, last - 2);
        int middle = from + 1 + rng.nextInt(last - from - 1), first = from + rng.nextInt(middle - from); return List.of(all.get(first), all.get(middle), all.get(last));
    }
    /** One is going on here, also in the breather, when no boss is there. */
    static boolean near(ServerLevel w, Vec3 at) { for (Run r : ALL) if (r.w == w && r.at.distanceToSqr(at) < Bosses.APART * Bosses.APART) return true; return false; }
    /** Starts one round this player. Returns "" or what is in the way. */
    static String start(ServerLevel w, ServerPlayer p, int level) {
        if (near(w, p.position())) return "**Three bosses** are busy here already.";
        var bosses = bill(w, level > 0 ? level : Ladder.strength(p), w.getRandom()); if (bosses == null) return "**Too few bosses** live in this world.";
        Run r = new Run(w, bosses, p.position()); if (!next(r, p)) return Letter.NO_ROOM;
        ALL.add(r); Letter.fly(w, p, r.now); Letter.owes(p, w.getGameTime() + LETTERS * Letter.WAIT);
        return "";
    }

    // ---- one after another -----------------------------------------------------------------------------------------
    private static ServerPlayer nearest(Run r) {
        ServerPlayer best = null; double d = TEAM * TEAM;
        for (ServerPlayer p : r.w.players()) if (Boss.fair(p) && p.position().distanceToSqr(r.at) < d && (r.team == null || r.team.contains(p.getUUID()))) { best = p; d = p.position().distanceToSqr(r.at); }
        return best;
    }
    private static boolean next(Run r, ServerPlayer p) {
        BossSpec b = r.bosses.get(r.step + 1); BlockPos to = Letter.spot(r.w, p, b); Vec3 at = to != null && Place.fits(b, r.w, to) ? Vec3.atBottomCenterOf(to) : r.step < 0 ? null : r.at; if (at == null) return false;
        Boss it = Bosses.arrive(r.w, at, b); if (it == null) return false;
        r.step++; r.now = it; r.at = at; r.fought = false; r.idle = 0; r.bar.removeAllPlayers(); Bosses.pause(p, r.w);
        for (ServerPlayer q : r.w.players()) if (q.position().distanceTo(at) < Bosses.HEARD) {
            String way = Bosses.way(q.position(), it.blockPosition());
            if (r.step == 0) Voice.WORLD.say("Three bosses got " + (q == p ? "your" : "a") + " letter", "They come **one after another**, **without a rest**: " + list(r.bosses) + ". **Fight all three** for a big prize. **" + b.name + "** is first, **" + way + "** of you." + Ladder.verdict(r.top(), q)).to(q);
            else Voice.WORLD.say(r.step + 1 + " of " + BOSSES + ": " + b.name, "**Level " + b.level() + "**, **" + way + "** of you, and **already angry**." + (r.step == BOSSES - 1 ? " This is **the last one**." : "")).to(q);
        }
        return true;
    }
    private static String list(List<BossSpec> bosses) { var out = new ArrayList<String>(); for (var b : bosses) out.add("**" + b.name + "** (" + b.level() + ")"); return String.join(", ", out.subList(0, out.size() - 1)) + " and " + out.getLast(); }

    static void tick(LevelTickEvent.Post e) { if (!ALL.isEmpty() && e.getLevel() instanceof ServerLevel w) tick(w); }
    static void tick(ServerLevel w) { for (Run r : List.copyOf(ALL)) if (r.w == w) tick(r); }
    private static void tick(Run r) {
        if (r.now == null) {                                       // the breather
            r.wait--; if (r.wait % 10 != 0) return; var p = nearest(r);
            if (r.wait > 0) {
                r.bar.setName(Component.literal("Next: Lv " + r.bosses.get(r.step + 1).level() + " " + r.bosses.get(r.step + 1).name + " in " + (r.wait + 19) / 20)); r.bar.setProgress(Mth.clamp(r.wait / (float) BREATHER, 0, 1));
                for (ServerPlayer q : r.w.players()) if (q.position().distanceTo(r.at) < TEAM) r.bar.addPlayer(q); else r.bar.removePlayer(q); return;
            }
            if (p == null ? r.wait < -PATIENCE : !next(r, p) && r.wait < -PATIENCE) lost(r);
            return;
        }
        if (r.now.isRemoved() && !r.now.isDeadOrDying()) { lost(r); return; }
        if (r.now.now() == Boss.ARRIVE || r.now.isDeadOrDying()) return;
        if (r.now.getTarget() != null) r.fought = true;
        else if (!r.fought) { var p = nearest(r); if (p != null && p.distanceToSqr(r.now) < Boss.SIGHT * Boss.SIGHT) r.now.provoke(p); else if (++r.idle > PATIENCE) lost(r); }
    }
    /** Everybody is gone and this boss starts over: then a rush is lost. */
    static void calmed(Boss b) { for (Run r : List.copyOf(ALL)) if (r.now == b && r.fought) lost(r); }
    private static void lost(Run r) {
        ALL.remove(r); r.bar.removeAllPlayers();
        for (ServerPlayer q : r.w.players()) if (q.position().distanceTo(r.at) < TEAM * 2) Voice.WORLD.say("The three bosses win this one", "**Nobody was left to fight.** You beat **" + r.step + " of " + BOSSES + "**. What they paid is yours, but there is **no big prize**.").to(q);
    }
    /** A boss fell, and these were paid for it. */
    static void fell(LivingEntity boss, List<ServerPlayer> paid) {
        for (Run r : List.copyOf(ALL)) if (r.now == boss) {
            var who = new HashSet<UUID>(); for (ServerPlayer p : paid) who.add(p.getUUID()); if (r.team == null) { r.team = who; for (ServerPlayer p : paid) Letter.owes(p, r.w.getGameTime() + LETTERS * Letter.WAIT); } else r.team.retainAll(who);
            if (r.team.isEmpty()) { r.step++; lost(r); return; }
            // A fight can wander far from where it began.
            if (r.step < BOSSES - 1) { double y = Place.search(r.w, boss.position(), 4, 12); if (!Double.isNaN(y)) r.at = new Vec3(boss.getX(), y, boss.getZ()); r.now = null; r.wait = BREATHER; return; }
            ALL.remove(r); r.bar.removeAllPlayers(); int top = r.top(); var winners = paid.stream().filter(p -> r.team.contains(p.getUUID())).toList();
            for (ServerPlayer p : winners) Ladder.owe(p, q -> pay(q, top));
            r.w.playSound(null, BlockPos.containing(r.at), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 2, 1);
            var names = winners.stream().map(p -> "**" + p.getGameProfile().name() + "**").toList();
            eternia.land.Chronicle.first(winners.getFirst(), "rush:" + band(top), String.join(", ", names) + (names.size() == 1 ? " was" : " were") + " the first to beat **three bosses in a row**, up to level " + top + ".", "beat three bosses in a row");
        }
    }

    // ---- the prize -----------------------------------------------------------------------------------------------
    /** Levels 1 to 20, 21 to 40 and so on: each of them has a full prize of its own, once for every player. */
    static int band(int level) { return (level - 1) / 20; }
    private static boolean first(ServerPlayer p, int level) { return (p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getIntOr(BEST, 0) & 1 << band(level)) == 0; }
    /** What the last boss pays for a first win, and a better satchel. Later a third of the points and no coins, as for any boss. */
    static void pay(ServerPlayer p, int level) {
        boolean first = first(p, level); CompoundTag kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); kept.putInt(BEST, kept.getIntOr(BEST, 0) | 1 << band(level)); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        var got = new ArrayList<String>(); String points = PlayerPoints.award(p, first ? Ladder.points(level) : Ladder.points(level) / 3); if (!points.isEmpty()) got.add(points);
        if (first) { int n = Ladder.coins(level) + 1; Rewards.give(p, new ItemStack(com.eternia.glory.GloryMod.GOD_COIN.get(), n)); got.add("{+" + n + " God Coins}"); }
        var tiers = Rewards.Tier.values(); var bag = tiers[Math.min(tiers.length - 1, Ladder.satchel(level, first).ordinal() + 1)]; Rewards.give(p, Rewards.satchel(bag)); got.add("a {+" + bag.title() + " Satchel}");
        int b = band(level); (PlayerPoints.systemus(p) ? Voice.SYSTEMUS : Voice.SOUL).say("Three bosses in a row!", "On top of their own prizes you get " + String.join(", ", got.subList(0, got.size() - 1)) + (got.size() > 1 ? " and " : "") + got.getLast() + "."
            + (first ? b < 4 ? " The next full prize waits at **level " + ((b + 1) * 20 + 1) + "** and up." : "" : " The **full prize** is paid once for levels " + (b * 20 + 1) + " to " + (b + 1) * 20 + ".")).to(p);
    }

    // ---- the launch test -------------------------------------------------------------------------------------------
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    /** On the same floor as {@link Letter#test}. */
    static String test(ServerLevel w, BlockPos at) {
        check(asks("everybody") == 0 && asks("everyone40") == 40 && asks("replyall999") == 100 && asks("weathercock") == -1 && asks("everybodyelse") == -1, "whom a letter to everybody is for");
        for (Letter.To t : Letter.all()) check(asks(Letter.plain(t.name())) < 0, t.name() + " can't get a letter any more");
        for (int n = 1; n <= 100; n++) { var b = bill(w, n, w.getRandom()); check(b.get(0).level() < b.get(1).level() && b.get(1).level() < b.get(2).level() && (n < 10 || Math.abs(b.get(2).level() - n) < 6), "for level " + n + " come " + list(b)); }
        for (var d : List.of(net.minecraft.world.level.Level.NETHER, net.minecraft.world.level.Level.END)) { var there = w.getServer().getLevel(d); if (there != null) check(bill(there, 50, w.getRandom()) != null, "too few bosses in " + d); }
        var p = eternia.dev.Mock.join(w, "rusher", at.getX() + .5, at.getY(), at.getZ() + .5); var was = w.getDifficulty();
        try {
            w.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); p.getInventory().clearContent(); p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); p.setHealth(1000);
            var hand = net.minecraft.world.InteractionHand.MAIN_HAND; ItemStack s = new ItemStack(Bosses.LETTER.get(), 2); s.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Everybody 30")); p.setItemInHand(hand, s);
            s.use(w, p, hand); check(s.getCount() == 2 && ALL.isEmpty(), "two letters are enough"); s.setCount(4); p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(s));
            for (int i = 0; i < 12 && ALL.isEmpty(); i++) { s.use(w, p, hand); p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(s)); } check(ALL.size() == 1 && s.getCount() == 1, "it did not start: " + Letter.send(w, p, "Everybody 30"));
            check(Letter.send(w, p, "weathercock").contains("60 minutes"), "it costs less than three days: " + Letter.send(w, p, "weathercock"));
            Run r = ALL.getFirst(); var back = p.position(); var blow = w.damageSources().playerAttack(p); int had = PlayerPoints.naturalPoints(p), due = 0;
            for (int n = 0; n < BOSSES; n++) {
                for (int i = 0; i <= BREATHER && r.now == null; i++) tick(w); Boss b = r.now; check(b != null && r.step == n && b.spec() == r.bosses.get(n), "number " + (n + 1) + " did not come");
                b.begin(Boss.NONE); p.snapTo(b.getX() + 6, b.getY(), b.getZ()); tick(w); check(b.getTarget() == p, b.spec().id + " does not come angry"); tick(w); check(r.fought, "the fight is not noticed");
                due += Ladder.points(b.rank()); b.snapTo(at.getX() + 15.5, at.getY(), at.getZ() + 15.5); b.die(blow); if (n == 0) check(r.at.distanceTo(b.position()) < 2, "the next one comes where the first fight began"); check(n == BOSSES - 1 ? ALL.isEmpty() : r.now == null && ALL.size() == 1, "it does not go on after number " + (n + 1)); b.discard(); if (n == 0) { p.getPersistentData().remove(Player.PERSISTED_NBT_TAG); check(Letter.send(w, p, "weathercock").contains("Another boss") && !start(w, p, 30).isEmpty(), "another boss can be called in between"); } p.snapTo(back.x, back.y, back.z);
            }
            int got = PlayerPoints.naturalPoints(p) - had; check(got >= due + Ladder.points(r.top()), "it paid " + got + " points instead of " + (due + Ladder.points(r.top()))); check(!first(p, r.top()) && first(p, r.top() + 20), "the prize is not remembered");
            // Lost: the boss is left alone.
            String why = ""; for (int i = 0; i < 12 && ALL.isEmpty(); i++) why = start(w, p, 30); check(ALL.size() == 1, "a second one did not start: " + why); r = ALL.getFirst(); r.now.begin(Boss.NONE); r.now.settle(w); check(ALL.size() == 1, "it is lost before it began");
            p.snapTo(r.now.getX() + 6, r.now.getY(), r.now.getZ()); tick(w); tick(w); r.now.settle(w); check(ALL.isEmpty(), "it goes on without anybody"); r.now.discard();
            return "boss rush OK: " + list(r.bosses);
        } finally { stop(); eternia.dev.Mock.leave(p); w.getServer().setDifficulty(was, true); }
    }
}
