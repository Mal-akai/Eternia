package eternia.boss;

import eternia.artisans.PlayerPoints;
import eternia.rewards.Rewards;
import eternia.text.Voice;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The ladder of bosses (GOD/Noxys, 1 Jan 2027: "i dont want to make 100 bosses that can be killed at lvl 1 with diamond
 * armour and a sword. The bosses should be tough and grant alot of rewards like points and stuff"). Every boss has a level
 * of its own from 1 to 100, and everything that makes it strong or worth it follows from that one number: docs/BOSSES.md,
 * "The ladder". Fitted to how players grow, docs/SCALING.md. PROVISIONAL BALANCE: every number.
 */
public final class Ladder {
    private Ladder() {}
    public static final int TOP = 100;
    /** What a boss of level 1 has, and how many times as much health and how much more attack one of level 100 has. */
    static final double HEALTH = 320, ATTACK = 7, GROWS = 37.5, HARDER = 29;
    /** The level of Rentfree, who is no {@link BossSpec}. */
    public static final int RENTFREE = 2;
    /** Launch tests of fights compare numbers of level 1: bosses made while this is on are as strong as that. */
    private static boolean even;
    static boolean even() { return even; }
    public static <T> T evenly(java.util.function.Supplier<T> test) { even = true; try { return test.get(); } finally { even = false; } }

    private static double up(int level) { return (level - 1) / (TOP - 1.0); }
    // ---- how strong it is: the first steps are the steepest, because diamond gear alone should not carry anyone past about 10 ----
    public static double health(int level) { return Math.round(HEALTH * Math.pow(GROWS, Math.pow(up(level), .8)) / 5) * 5; }
    public static double attack(int level) { return Math.round((ATTACK + HARDER * Math.pow(up(level), .7)) * 2) / 2.0; }
    /** The part of its usual rest between two moves that it takes: 60% at the top. */
    static double pause(int level) { return 1 - .4 * up(level); }
    /** The most one blow takes, as a part of its full health, so that no bomb and no lucky blow ends a fight. */
    static final double BLOW = .12;

    // ---- what is made of it ----
    /** Damage a second of a weapon from a boss of this level: a little over diamond at 1, between adamantite and hihiirokane at 100. */
    static double power(int level) { return 12 + 33 * up(level); }
    static double blade(int level, double speed) { return Math.round(power(level) / speed * 2) / 2.0; }
    /** 0, 1 or 2: armour between iron and diamond, a little over diamond, a little over netherite. */
    static int plate(int level) { return level < 35 ? 0 : level < 70 ? 1 : 2; }

    // ---- who it is for ----
    /** Which level somebody can take on alone: 5 without points, 55 with every rank; a free soul goes from 30 to 100. Gear and skill come on top. */
    public static int strength(ServerPlayer p) { return PlayerPoints.sealed(p) ? strength(PlayerPoints.trained(p), 0) : Math.max(strength(PlayerPoints.ascended(p) ? 0 : PlayerPoints.trained(p), 0), strength(0, PlayerPoints.taoBase(p))); }
    static int strength(int ranks, int tao) { return tao > 0 ? 30 + Math.min(70, tao * 70 / 10_000) : 5 + Math.min(50, ranks * 50 / 120); }
    /** For the Codex. */
    public static String meant(int level) {
        if (level <= 5) return "iron armor and a good sword";
        if (level <= 10) return "diamond armor and some practice";
        if (level <= 55) return "about " + Math.round((level - 5) * 2.4 / 5) * 5 + " trained ranks";
        return "ascended players with about " + String.format(java.util.Locale.ROOT, "%,d", Math.round((level - 30) / 70.0 * 20) * 500) + " Tao";
    }
    /** How far above somebody a boss may stand before their blows get weaker, what each step beyond that takes off, and how much is left at least. */
    static final int SPARE = 5; static final double EACH = .05, LEAST = .1;
    /** The part of a blow that gets through to a boss of this level: nobody beats one far above them by never being hit. */
    static double reach(int level, int mine) { return Math.max(LEAST, 1 - EACH * Math.max(0, level - mine - SPARE)); }
    static String verdict(int level, int mine) {
        int over = level - mine; String less = " Your hits do " + Math.round((1 - reach(level, mine)) * 100) + "% less to it.";
        return over > 15 ? "{-Far too strong for you.}" + less + " Come back later, or bring stronger friends." : over > SPARE ? "**Hard for you.**" + less : over < -20 ? "{+You have outgrown it.}" : "{+A fair fight for you.}";
    }
    /** What a message about a boss ends with. */
    static String verdict(int level, ServerPlayer p) { int mine = strength(p); return " **Level " + level + "**, and you are about level " + mine + ". " + verdict(level, mine); }
    static Component named(int level, Component name) { return Component.literal("Lv " + level + " ").withColor(color(level)).append(name.copy().withColor(0xffffff)); }
    private static int color(int level) { return level <= 10 ? 0x93dbb6 : level <= 30 ? 0x8ac6ff : level <= 55 ? 0xc9a0ff : level <= 80 ? 0xffce71 : 0xff7a6b; }
    /** Which bosses come near a player first: mostly those near their own level, now and then one far above. Smallest first. */
    static double order(int level, int mine, double roll) { int over = level - mine; return roll + (over > 30 ? .8 : over > 15 ? .5 : over < -30 ? .5 : 0); }

    // ---- what it pays ----
    /** Physical Points, and as many Magika Points, for a first win. Every later win over the same boss is worth a third. */
    public static int points(int level) { return 20 + 3 * level; }
    /** God Coins for a first win. */
    public static int coins(int level) { return 1 + level / 20; }
    static int xp(int level) { return 150 + 10 * level; }
    /** One tier lower when it is not the first win. */
    static Rewards.Tier satchel(int level, boolean first) {
        int t = level < 15 ? 1 : level < 35 ? 2 : level < 60 ? 3 : level < 85 ? 4 : 5; return Rewards.Tier.values()[first ? t : t - 1];
    }
    private static final String WINS = "eternia_boss_wins";
    static int wins(ServerPlayer p, String id) { return p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getCompoundOrEmpty(WINS).getIntOr(id, 0); }
    /** Pays everybody who fought it and is still near, however many they are. */
    static void pay(ServerLevel w, LivingEntity boss, String id, String name, int level, java.util.Set<java.util.UUID> fighters, net.minecraft.world.damagesource.DamageSource last) {
        var all = earned(w, boss, fighters); if (all.isEmpty()) { Rush.fell(boss, all); return; }
        ServerPlayer hero = last.getEntity() instanceof ServerPlayer k && all.contains(k) ? k : all.getFirst();
        for (ServerPlayer p : all) owe(p, q -> pay(q, id, name, level));
        for (ServerPlayer p : all) FELL.remove(p.getUUID());
        // The world remembers the first who beat each boss, not every fight: there are many bosses, and they come back.
        var others = all.stream().filter(p -> p != hero).map(p -> "**" + p.getGameProfile().name() + "**").toList(); String with = others.isEmpty() ? "" : " together with " + (others.size() == 1 ? others.getFirst() : String.join(", ", others.subList(0, others.size() - 1)) + " and " + others.getLast());
        eternia.land.Chronicle.first(hero, "boss:" + id, "**" + hero.getGameProfile().name() + "** was the first to beat **" + name + "**, level " + level + with + ".", "beat " + name);
        Rush.fell(boss, all);
    }
    /** Pays now, or as soon as they are alive again. */
    static void owe(ServerPlayer p, java.util.function.Consumer<ServerPlayer> prize) { if (p.isAlive()) prize.accept(p); else OWED.computeIfAbsent(p.getUUID(), u -> new ArrayList<>()).add(prize); }
    /** How near a fighter has to be when a boss falls, and where and when those fell who can't be. */
    static final double PAID = 64;
    private record Grave(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> in, net.minecraft.world.phys.Vec3 at, long when) { }
    private static final java.util.Map<java.util.UUID, Grave> FELL = new java.util.HashMap<>(); private static final long MOURNED = 6000;
    private static final java.util.Map<java.util.UUID, List<java.util.function.Consumer<ServerPlayer>>> OWED = new java.util.HashMap<>();
    /** Everybody who fought it and is near, or died near it in this fight: whoever falls has earned their part when the others win. */
    static List<ServerPlayer> earned(ServerLevel w, LivingEntity boss, java.util.Set<java.util.UUID> fighters) {
        var out = new ArrayList<ServerPlayer>();
        for (ServerPlayer p : w.getServer().getPlayerList().getPlayers()) {
            if (!fighters.contains(p.getUUID()) || p.isSpectator()) continue; var g = FELL.get(p.getUUID());
            if (p.level() == w && p.distanceToSqr(boss) < PAID * PAID || g != null && g.in == w.dimension() && w.getGameTime() - g.when < MOURNED && g.at.distanceToSqr(boss.position()) < PAID * PAID) out.add(p);
        }
        return out;
    }
    static void listen() {
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) FELL.put(p.getUUID(), new Grave(p.level().dimension(), p.position(), p.level().getGameTime())); });
        // A prize given to the dead would lie where they fell.
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) settle(p); });
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && p.isAlive()) settle(p); });
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> { FELL.clear(); OWED.clear(); });
    }
    static void settle(ServerPlayer p) { var all = OWED.remove(p.getUUID()); if (all != null) all.forEach(x -> x.accept(p)); }
    static void pay(ServerPlayer p, String id, String name, int level) {
        eternia.hunt.Bounties.beat(p, id);
        boolean first = wins(p, id) == 0; CompoundTag kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG), all = kept.getCompoundOrEmpty(WINS);
        all.putInt(id, all.getIntOr(id, 0) + 1); kept.put(WINS, all); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        var got = new ArrayList<String>(); String points = PlayerPoints.award(p, first ? points(level) : points(level) / 3); if (!points.isEmpty()) got.add(points);
        if (first) { int n = coins(level); Rewards.give(p, new ItemStack(com.eternia.glory.GloryMod.GOD_COIN.get(), n)); got.add("{+" + n + " God Coin" + (n == 1 ? "" : "s") + "}"); }
        var bag = satchel(level, first); Rewards.give(p, Rewards.satchel(bag)); got.add("a {+" + bag.title() + " Satchel}");
        (PlayerPoints.systemus(p) ? Voice.SYSTEMUS : Voice.SOUL).say(first ? "First win: " + name : name + " beaten again", "**Level " + level + ".** You get " + String.join(", ", got.subList(0, got.size() - 1)) + (got.size() > 1 ? " and " : "") + got.getLast() + ".").to(p);
    }

    // ---- for operators and the launch test ----
    static List<String> steps() {
        var out = new ArrayList<String>(); var all = new java.util.TreeMap<Integer, String>(); all.put(RENTFREE, "Rentfree"); BossSpec.each(b -> all.merge(b.level(), b.name, (x, y) -> x + " AND " + y));
        all.forEach((n, who) -> out.add(n + " " + who)); return out;
    }
    public static String test(ServerLevel w) {
        var bad = new ArrayList<String>(); var seen = new java.util.HashMap<Integer, String>(); seen.put(RENTFREE, "rentfree");
        for (int n = 2; n <= TOP; n++) if (health(n) <= health(n - 1) || attack(n) < attack(n - 1) || points(n) <= points(n - 1)) bad.add("level " + n + " is not stronger than the one below");
        BossSpec.each(b -> {
            if (!b.placed()) { bad.add(b.id + " has no level"); return; }
            String other = seen.put(b.level(), b.id); if (other != null) bad.add(b.id + " and " + other + " share level " + b.level());
            Boss it = b.type.get().create(w, net.minecraft.world.entity.EntitySpawnReason.EVENT); var atk = it.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            if (it.getMaxHealth() != (float) health(b.level()) || it.getHealth() != it.getMaxHealth() || atk != attack(b.level())) bad.add(b.id + " has " + it.getHealth() + " health and " + atk + " attack at level " + b.level());
            it.gather(2); if (Math.abs(it.getMaxHealth() - health(b.level()) * 1.6) > 1) bad.add(b.id + " does not grow with two players"); it.discard();
        });
        if (strength(0, 0) != 5 || strength(120, 0) != 55 || strength(0, 10_000) != 100) bad.add("the strength of players");
        if (reach(10, 5) != 1 || Math.abs(reach(20, 5) - .5) > .001 || reach(90, 5) != LEAST) bad.add("blows against a boss far above");
        var p = eternia.dev.Mock.join(w, "ladder", w.getRespawnData().pos().getX(), 230, w.getRespawnData().pos().getZ());
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); p.getInventory().clearContent(); int had = PlayerPoints.naturalPoints(p);
            pay(p, "test", "Test", 40); int one = PlayerPoints.naturalPoints(p) - had; if (one < points(40)) bad.add("a first win gave " + one + " Physical Points");
            if (p.getInventory().countItem(com.eternia.glory.GloryMod.GOD_COIN.get()) != coins(40) || p.getInventory().countItem(Rewards.satchel(Rewards.Tier.EPIC).getItem()) != 1) bad.add("a first win gave no coins or satchel");
            pay(p, "test", "Test", 40); int two = PlayerPoints.naturalPoints(p) - had - one; if (two >= one / 2 || two <= 0) bad.add("a second win gave " + two);
            if (p.getInventory().countItem(com.eternia.glory.GloryMod.GOD_COIN.get()) != coins(40) || p.getInventory().countItem(Rewards.satchel(Rewards.Tier.RARE).getItem()) != 1) bad.add("a second win gave the wrong things");
            // A group: who fell is paid on coming back, and a friend who is gone no longer makes the boss tougher.
            var spec = BossSpec.ALL.get("hayfever"); var b = Bosses.arrive(w, p.position().add(4, 0, 0), spec); b.begin(Boss.NONE); b.provoke(p); var q = java.util.UUID.randomUUID(); var two2 = new java.util.HashSet<>(java.util.Set.of(p.getUUID(), q));
            if (earned(w, b, two2).size() != 1) bad.add("who earned a prize near a boss");
            p.snapTo(p.getX() + 500, p.getY(), p.getZ()); if (!earned(w, b, two2).isEmpty()) bad.add("somebody far away earned a prize");
            FELL.put(p.getUUID(), new Grave(w.dimension(), b.position(), w.getGameTime())); if (earned(w, b, two2).size() != 1) bad.add("who fell in the fight earned nothing"); FELL.remove(p.getUUID());
            int had2 = wins(p, "test"); OWED.computeIfAbsent(p.getUUID(), u -> new ArrayList<>()).add(x -> pay(x, "test", "Test", 40)); settle(p); settle(p); if (wins(p, "test") != had2 + 1) bad.add("what was owed was paid " + (wins(p, "test") - had2) + " times");
            b.discard();
            var friend = eternia.dev.Mock.join(w, "friend", p.getX() + 20, p.getY(), p.getZ());
            try { boolean was = Bosses.free(w, friend); Bosses.pause(p, w); if (!was || Bosses.free(w, friend)) bad.add("every friend brings a boss of their own"); } finally { eternia.dev.Mock.leave(friend); }
        } finally { eternia.dev.Mock.leave(p); }
        return "boss ladder " + (bad.isEmpty() ? "OK: " + String.join(", ", steps()) : "FAILED: " + bad);
    }
}
