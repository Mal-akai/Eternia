package eternia.settle;

import eternia.text.Voice;
import eternia.text.Emphasis;
import eternia.world.Disasters;
import eternia.world.Loaded;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What comes for a settlement: raiders, earthquakes and storms. Everything is announced three minutes before, only
 * happens while its founder or a friend is there, and has an answer from science and one from magic. Drought and frost
 * are the world's own weather, {@link Disasters.Climate}; here they only cost the harvest.
 */
final class Perils {
    private Perils() {}
    enum Kind {
        RAID("Raiders", "raid", "They smash buildings and empty the store."), QUAKE("Earthquake", "ground", "Walls and roofs come down."),
        STORM("Storm", "ground", "Lightning and wind tear roofs open."), HARVEST("Drought and frost", "harvest", "The farms bring much less.");
        final String title, guard, harm;
        Kind(String title, String guard, String harm) { this.title = title; this.guard = guard; this.harm = harm; }
    }
    /** Seconds of warning, seconds of quiet after a camp became a village, and between two perils. */
    static final int WARN = 180, FIRST = 1200, LEAST = 2100, MORE = 1800;
    /** How long raiders stay, a quake shakes and a storm rages, in seconds; how near a friend has to be. */
    static final int RAID = 300, SHAKE = 10, RAGE = 45, THERE = 128;
    /** Raiders, the most blocks they smash, and the part of all buildings that a quake and a storm bring down, by stage. */
    private static final int[] RAIDERS = {0, 5, 12, 18}, SMASH = {0, 35, 140, 220}, SLOW = {1, 6, 3, 3};
    private static final double[] FALLS = {0, .08, .12, .15}, BLOWN = {0, .04, .06, .08};
    /** What is left of the harm with one answer, and with two or more. */
    static final double ONE = .15, TWO = .03;
    static final String RAIDER = "eternia_settle_raider";
    private static final String[] CHIEFS = {"Big Mitts", "Captain Grabby", "Lady Lightfinger", "Two-Sack Tom", "Uncle Yoink", "The Tax Man"}, SIDES = {"north", "east", "south", "west"};

    /** What is going on right now. It is not saved: after a restart the worst is over. */
    static final class Now {
        final Kind kind; int left; final List<UUID> foes = new ArrayList<>(); final Map<UUID, BlockPos> seen = new HashMap<>(); int smashed, stolen, all, alone; double owed; boolean called;
        final ServerBossEvent bar;
        Now(Kind kind, int left) {
            this.kind = kind; this.left = left;
            bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), kind == Kind.RAID ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        }
    }
    static final Map<Integer, Now> NOW = new HashMap<>();
    static void clear() { for (var n : NOW.values()) n.bar.removeAllPlayers(); NOW.clear(); }

    // ---- what stands against it ----

    /** Buildings that answer this and have somebody at work in them. */
    static List<Settlement.Site> answers(Settlement s, String guard) {
        var out = new ArrayList<Settlement.Site>();
        for (var x : s.sites) if (x.works() && Rules.KINDS.get(x.plan) instanceof Rules.Kind k && k.guard().equals(guard) && staffed(s, x)) out.add(x);
        return out;
    }
    static boolean staffed(Settlement s, Settlement.Site x) { return s.people.stream().anyMatch(p -> p.job == x.id); }
    /** The part of the harm that still gets through. */
    static double through(Settlement s, String guard) { int n = answers(s, guard).size(); return n == 0 ? 1 : n == 1 ? ONE : TWO; }

    /** What the weather leaves of a harvest, 1 for all of it. */
    static double harvest(Settlement s, Disasters.Climate c) {
        double left = switch (c) { case DROUGHT, LONG_WINTER, YEAR_WITHOUT_SUMMER -> .4; case HEATWAVE, COLD_SNAP -> .6; case DELUGE -> .7; default -> 1; };
        return left == 1 || answers(s, "harvest").isEmpty() ? left == 1 ? 1 : left : 1;
    }
    static String called(Disasters.Climate c) { return switch (c) { case DROUGHT -> "drought"; case LONG_WINTER -> "Long Winter"; case YEAR_WITHOUT_SUMMER -> "year without summer"; case HEATWAVE -> "heatwave"; case COLD_SNAP -> "cold snap"; case DELUGE -> "endless rain"; default -> ""; }; }

    // ---- when ----

    static List<ServerPlayer> there(ServerLevel l, Settlement s) { return Life.players(l, s).stream().filter(p -> p.level() == l && p.blockPosition().closerThan(s.banner, THERE)).toList(); }
    static Now now(Settlement s) { return NOW.get(s.id); }
    /** Whether everyone without a post stays indoors. */
    static boolean hide(Settlement s) { return now(s) != null || s.peril != null && s.perilIn <= 20; }

    /** Once a second while somebody of the settlement plays. */
    static void second(ServerLevel l, Settlement s) {
        var n = now(s);
        if (n != null) { run(l, s, n); return; }
        if (s.stage < 1 || !Life.near(l, s) || there(l, s).isEmpty()) return;
        if (s.peril == null) {
            if (s.quiet > 0 && --s.quiet > 0) return;
            announce(l, s, pick(l, s)); return;
        }
        s.perilIn--;
        if (s.perilIn == 60 || s.perilIn == 10) for (var p : there(l, s)) p.sendOverlayMessage(Emphasis.CHAT.of("{-" + s.peril.title + "} in **" + (s.perilIn == 60 ? "1 minute" : "10 seconds") + "**"));
        if (s.perilIn == 20) Settlers.recall(l, s);
        if (s.perilIn <= 0) start(l, s, s.peril, false);
    }
    private static Kind pick(ServerLevel l, Settlement s) {
        int r = l.getRandom().nextInt(s.stage == 1 ? 3 : 5); boolean calm = l.getDifficulty() == Difficulty.PEACEFUL;
        return r == 2 || calm && s.stage == 1 ? Kind.STORM : r > 2 || calm ? Kind.QUAKE : Kind.RAID;
    }
    static void announce(ServerLevel l, Settlement s, Kind k) {
        s.peril = k; s.perilIn = WARN; s.side = l.getRandom().nextInt(4); int n = answers(s, k.guard).size();
        String what = switch (k) { case RAID -> "**Raiders** were seen in the **" + SIDES[s.side] + "**. {-They are here in 3 minutes!}"; case QUAKE -> "The wells ripple and the dogs howl. {-An earthquake comes in 3 minutes!}"; default -> "The sky turns black. {-A great storm is here in 3 minutes!}"; };
        String help = n > 0 ? " {+You are ready:} your **" + s.title(answers(s, k.guard).getFirst().plan) + "** stands." : k == Kind.RAID ? " **Fight them**, or build an **Arc Tower** or a **Ward Stone**." : s.stage > 1 ? " Build a **Steadying Engine** or a **Stone Circle**, or fill the **City Store** for repairs." : " **Fill the City Store**, so that your builders can mend everything.";
        Life.tell(l, s, what + help);
        for (var p : there(l, s)) { p.playSound(SoundEvents.BELL_BLOCK, 1, .7f); eternia.fun.Fun.cheer(p, k.title.toUpperCase(java.util.Locale.ROOT) + "!", k == Kind.RAID ? "From the **" + SIDES[s.side] + "**, in {-3 minutes}" : "In {-3 minutes}", 0xff7a50); }
    }

    static void start(ServerLevel l, Settlement s, Kind k, boolean called) {
        s.peril = null; s.perilIn = 0; s.quiet = LEAST + l.getRandom().nextInt(MORE);
        var n = new Now(k, k == Kind.RAID ? RAID : k == Kind.QUAKE ? SHAKE : RAGE); n.called = called; NOW.put(s.id, n);
        if (k == Kind.RAID && !muster(l, s, n)) { NOW.remove(s.id); Life.tell(l, s, "The raiders lost their way. {+Nobody came.}"); return; }
        if (k == Kind.STORM) Disasters.weather(l, "thunder " + (RAGE + 15) + "s");
        Settlers.recall(l, s);
    }

    // ---- while it lasts ----

    private static void run(ServerLevel l, Settlement s, Now n) {
        n.left--;
        for (var p : List.copyOf(n.bar.getPlayers())) if (p.level() != l || !p.blockPosition().closerThan(s.banner, THERE)) n.bar.removePlayer(p);
        for (var p : l.players()) if (p.blockPosition().closerThan(s.banner, THERE)) n.bar.addPlayer(p);
        // Nobody is robbed of a fight they could not see: when all friends leave or fall, the raiders take what they can carry and go.
        n.alone = there(l, s).stream().noneMatch(ServerPlayer::isAlive) ? n.alone + 1 : 0; if (n.alone >= 40) n.left = Math.min(n.left, 1);
        boolean over = switch (n.kind) { case RAID -> raid(l, s, n); case QUAKE -> quake(l, s, n); default -> storm(l, s, n); };
        if (over || s.ruined) finish(l, s, n);
    }
    /** Everything is over: how it went goes into the city's book. */
    static void finish(ServerLevel l, Settlement s, Now n) {
        n.bar.removeAllPlayers(); NOW.remove(s.id); for (var id : n.foes) if (l.getEntity(id) instanceof Mob m) m.discard();
        for (var x : s.sites) if (x.done && Crew.loaded(l, s, x)) Crew.look(l, s, x);
        if (s.ruined) return;
        boolean won = n.kind == Kind.RAID ? n.foes.isEmpty() : true, well = won && n.smashed <= 12;
        String how = n.smashed == 0 ? "{+Not a brick was lost.}" : "**" + n.smashed + " blocks** broke" + (n.stolen > 0 ? ", and the store lost **" + n.stolen + "**." : ".");
        String line = switch (n.kind) {
            case RAID -> won ? "{+Raiders came and were beaten.} " + how : "{-Raiders came and got away.} " + how;
            case QUAKE -> "**The ground shook.** " + how; default -> "**A great storm** passed over. " + how; };
        s.write(l, line); s.tell(line); Life.tell(l, s, line + (n.smashed > 0 ? " Your builders start mending." : ""));
        if (won) { s.held++; s.proud = 1200; }
        if (won && n.kind == Kind.RAID && !there(l, s).isEmpty()) eternia.land.Chronicle.deed(l, "raid", s.owner, s.ownerName, "**" + s.name + "** beat back the {-raiders}.", "leads " + s.name + ", where the raiders lost");
        int coins = n.kind == Kind.RAID && won ? 20 * s.stage : 0;
        for (var p : there(l, s)) {
            if (coins > 0) { eternia.economy.Money.reward(p, coins); Voice.CITY.say("Veyr sends its thanks", "{++" + eternia.economy.Money.format(coins) + "} for a raid that was beaten.").to(p); }
            eternia.fun.Fun.cheer(p, well ? "SAFE!" : won ? "IT IS OVER" : "THEY GOT AWAY", how, well ? 0x9ff08a : 0xffd75e);
        }
        Settlers.recall(l, s); Settlements.of(l).setDirty();
    }

    // ---- raiders ----

    private static boolean muster(ServerLevel l, Settlement s, Now n) {
        if (l.getDifficulty() == Difficulty.PEACEFUL) return false;
        var r = l.getRandom(); int count = Trophies.raiders(s, RAIDERS[s.stage]); BlockPos from = null;
        for (int i = 0; i < 12 && from == null; i++) {
            double a = (s.side - 1 + (i + 1) / 2 * (i % 2 == 0 ? 1 : -1) * .35) * Math.PI / 2, d = Math.min(s.stage().radius(), 56) - i;
            var p = s.banner.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
            if (!Loaded.area(l, p.offset(-4, 0, -4), p.offset(4, 0, 4))) continue;
            var q = Settlers.out(l, p); if (l.getFluidState(q.below()).isEmpty() && Math.abs(q.getY() - s.banner.getY()) < 24) from = q;
        }
        if (from == null) return false;
        for (int i = 0; i < count; i++) {
            var type = i == 0 && s.stage == 3 ? EntityTypes.RAVAGER : s.stage == 1 || i % 5 < 3 ? EntityTypes.PILLAGER : EntityTypes.VINDICATOR;
            var foe = (Mob) type.create(l, EntitySpawnReason.EVENT); if (foe == null) continue;
            var at = Settlers.out(l, from.offset(r.nextInt(9) - 4, 0, r.nextInt(9) - 4));
            foe.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, r.nextFloat() * 360, 0);
            foe.finalizeSpawn(l, l.getCurrentDifficultyAt(at), EntitySpawnReason.EVENT, null);
            foe.setPersistenceRequired(); foe.addTag(RAIDER);
            // A village has no walls or towers yet: no raider with five times the health comes for it.
            if (s.stage == 1) eternia.progress.Awakened.ordinary(foe);
            if (i == (s.stage == 3 ? 1 : 0)) { foe.setCustomName(Component.literal(CHIEFS[r.nextInt(CHIEFS.length)])); foe.setCustomNameVisible(true); foe.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, RAID * 20, 0, true, false)); }
            if (l.addFreshEntity(foe)) { n.foes.add(foe.getUUID()); n.seen.put(foe.getUUID(), at); }
        }
        n.all = n.foes.size();
        l.playSound(null, from, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 64, 1);
        return n.all > 0;
    }
    /** Whether creatures there are loaded and move. */
    private static boolean awake(ServerLevel l, BlockPos p) { return l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.pack(p)) && l.isPositionEntityTicking(p); }
    /** A raider that outlived its raid, as after a restart, does not stay. */
    static boolean stray(net.minecraft.world.entity.Entity e) { return e.entityTags().contains(RAIDER) && NOW.values().stream().noneMatch(n -> n.foes.contains(e.getUUID())); }

    private static boolean raid(ServerLevel l, Settlement s, Now n) {
        var foes = new ArrayList<Mob>();
        n.foes.removeIf(id -> {
            var e = l.getEntity(id); if (e instanceof Mob m && m.isAlive()) { foes.add(m); n.seen.put(id, m.blockPosition()); return false; }
            // Gone with its land, as when the last defender falls, is not beaten: only one that is missing where the land is loaded.
            return e != null || n.left % 10 == 0 && n.seen.get(id) instanceof BlockPos at && awake(l, at.offset(-16, 0, -16)) && awake(l, at.offset(16, 0, 16)) && awake(l, at.offset(-16, 0, 16)) && awake(l, at.offset(16, 0, -16));
        });
        n.bar.setName(Emphasis.CHAT.of("**" + s.name + ":** " + n.foes.size() + " raiders left")); n.bar.setProgress(Math.clamp(n.foes.size() / (float) Math.max(1, n.all), 0, 1));
        if (n.foes.isEmpty()) return true;
        if (n.left <= 0 || s.people.isEmpty()) {
            for (var m : foes) { l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 10, .3, .5, .3, .02); m.discard(); }
            for (var k : Stuff.values()) { double part = s.has(k) * .1; s.add(k, -part); n.stolen += (int) part; }
            return true;
        }
        var wards = s.sites.stream().filter(x -> x.plan.equals("ward")).filter(x -> answers(s, "raid").contains(x)).toList();
        for (var m : foes) {
            // They came for the city: only a player in their way stops them.
            if (m.getTarget() != null && !(m.getTarget() instanceof Player)) m.setTarget(null);
            boolean kept = false; for (var w : wards) if (m.blockPosition().closerThan(w.at, Guards.WARD + 4)) kept = true;
            var x = near(l, s, m.blockPosition());
            if (x == null) { if (m.getTarget() == null || n.left % 5 == 0) { var goal = goal(s, m); if (goal != null) m.getNavigation().moveTo(goal.at.getX() + .5, goal.at.getY() + 1, goal.at.getZ() + .5, 1.1); } continue; }
            if (kept || n.smashed >= SMASH[s.stage] || (m.getId() + n.left) % SLOW[s.stage] != 0) continue;
            if (smash(l, s, x, m.blockPosition().above(), 5, n)) {
                m.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                var k = Stuff.values()[l.getRandom().nextInt(4)]; int took = (int) Math.min(3, s.has(k)); s.add(k, -took); n.stolen += took;
            }
            if (l.getRandom().nextInt(4) == 0) { var goal = goal(s, m); if (goal != null) m.getNavigation().moveTo(goal.at.getX() + .5, goal.at.getY() + 1, goal.at.getZ() + .5, 1); }
        }
        return false;
    }
    private static Settlement.Site goal(Settlement s, Mob m) { var all = s.sites.stream().filter(x -> x.done && !x.plan.equals("store")).toList(); return all.isEmpty() ? null : all.get(Math.floorMod(m.getId() + m.tickCount / 600, all.size())); }
    private static Settlement.Site near(ServerLevel l, Settlement s, BlockPos p) {
        for (var x : s.sites) if (x.done) { var plan = s.plan(x); BlockPos a = x.world(plan.low()), b = x.world(plan.high()); var box = new AABB(Math.min(a.getX(), b.getX()) - 2, Math.min(a.getY(), b.getY()) - 2, Math.min(a.getZ(), b.getZ()) - 2, Math.max(a.getX(), b.getX()) + 3, Math.max(a.getY(), b.getY()) + 3, Math.max(a.getZ(), b.getZ()) + 3); if (box.contains(Vec3.atCenterOf(p))) return x; }
        return null;
    }
    /** Breaks one block of a building close to a place. The store and what a friend took out are never touched. */
    private static boolean smash(ServerLevel l, Settlement s, Settlement.Site x, BlockPos by, int reach, Now n) {
        var cells = s.plan(x).cells(); var r = l.getRandom();
        for (int i = 0; i < 60; i++) { var c = cells.get(r.nextInt(cells.size())); var at = x.world(c.at()); if (at.closerThan(by, reach) && fell(l, c, at, true)) { n.smashed++; return true; } }
        return false;
    }
    /** Takes one block of a building away, if it still stands. */
    private static boolean fell(ServerLevel l, Plans.Cell c, BlockPos at, boolean loud) {
        if (c.at().getY() <= 0 || !Crew.counts(c.state())) return false;
        var b = l.getBlockState(at); if (!b.is(c.state().getBlock()) || b.is(Settle.STORE.get())) return false;
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), at.getX() + .5, at.getY() + .5, at.getZ() + .5, 12, .3, .3, .3, .05);
        if (loud) l.playSound(null, at, b.getSoundType(l, at, null).getBreakSound(), SoundSource.BLOCKS, 1, .8f);
        l.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS); return true;
    }

    // ---- the ground and the sky ----

    /** Brings down a part of every building, the higher the likelier. {@code most} is that part, spread over so many seconds. */
    private static void crumble(ServerLevel l, Settlement s, Now n, double most, int seconds, int above) {
        var r = l.getRandom(); int heard = 0;
        for (var x : s.sites) {
            if (!x.done || !Crew.loaded(l, s, x)) continue;
            var plan = s.plan(x); var cells = plan.cells(); int high = Math.max(1, plan.high().getY());
            n.owed += cells.stream().filter(c -> Crew.counts(c.state()) && c.at().getY() > 0).count() * most / seconds;
            for (int i = 0; i < 200 && n.owed >= 1; i++) { var c = cells.get(r.nextInt(cells.size())); if (c.at().getY() < above * high / 10 || r.nextInt(high + 2) > c.at().getY() + 1) continue; if (fell(l, c, x.world(c.at()), heard++ < 4)) { n.owed--; n.smashed++; } }
        }
    }
    private static boolean quake(ServerLevel l, Settlement s, Now n) {
        double part = through(s, "ground");
        n.bar.setName(Emphasis.CHAT.of("**Earthquake!**" + (part < 1 ? " Your city {+holds}." : ""))); n.bar.setProgress(Math.clamp(n.left / (float) SHAKE, 0, 1));
        for (var p : l.players()) if (p.blockPosition().closerThan(s.banner, THERE * 2)) { Disasters.shake(p, part < 1 ? .7f : 1.6f, 25); l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, .5f, .4f); }
        crumble(l, s, n, FALLS[s.stage] * part, SHAKE, 0);
        if (part < 1) for (var x : answers(s, "ground")) Guards.hum(l, s, x);
        return n.left <= 0;
    }
    private static boolean storm(ServerLevel l, Settlement s, Now n) {
        double part = through(s, "ground"); var r = l.getRandom();
        n.bar.setName(Emphasis.CHAT.of("**Storm!**" + (part < 1 ? " The lightning goes {+where you want it}." : ""))); n.bar.setProgress(Math.clamp(n.left / (float) RAGE, 0, 1));
        crumble(l, s, n, BLOWN[s.stage] * part, RAGE, 5);
        if (n.left % 4 == 0) {
            var safe = answers(s, "ground"); var from = safe.isEmpty() ? s.sites.stream().filter(x -> x.done && Crew.loaded(l, s, x)).toList() : safe;
            if (!from.isEmpty()) {
                var x = from.get(r.nextInt(from.size())); var plan = s.plan(x); var at = x.world(new BlockPos(0, plan.high().getY() + 1, plan.low().getZ() / 2));
                var bolt = EntityTypes.LIGHTNING_BOLT.create(l, EntitySpawnReason.EVENT);
                if (bolt != null) { bolt.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5); bolt.setVisualOnly(true); l.addFreshEntity(bolt); }
                if (safe.isEmpty()) for (int i = 0; i < 3; i++) smash(l, s, x, at.below(2), 5, n); else Guards.hum(l, s, x);
            }
        }
        return n.left <= 0;
    }
    /** A real earthquake of the world is felt in the settlements round it. */
    static void quaked(ServerLevel l, BlockPos center, int magnitude) {
        for (var s : Settlements.of(l).all) if (s.stage > 0 && !s.ruined && now(s) == null && s.banner.closerThan(center, magnitude * 60) && Life.near(l, s) && !there(l, s).isEmpty()) start(l, s, Kind.QUAKE, true);
    }
}
