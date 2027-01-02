package eternia.boss;

import eternia.dev.Mock;
import eternia.model.Assets;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch check of the bosses of water and ice: the one thing each of them does that nobody else does, and how to beat it. */
public final class SeaTest {
    private SeaTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static final int R = 24;

    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(200); w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 2);
        var said = new java.util.ArrayList<String>();
        for (var one : List.<java.util.function.Function<Arena, String>>of(SeaTest::gulpepper, SeaTest::voltaire, SeaTest::southpaw, SeaTest::brrtha, SeaTest::finn, SeaTest::waddlesworth, SeaTest::octavian, SeaTest::chip, SeaTest::meltdown, SeaTest::nightcap, SeaTest::buster, SeaTest::atoll, SeaTest::tuskwell, SeaTest::thermidor, SeaTest::plie, SeaTest::beamer, SeaTest::aurora, SeaTest::woolworth, SeaTest::jormungarry, SeaTest::kraig, SeaTest::crocodial, SeaTest::mothership, SeaTest::unsinkable, SeaTest::proteus, SeaTest::finds, SeaTest::relics, SeaTest::loot, SeaTest::wardrobe, SeaTest::gear, SeaTest::toys)) {
            var a = new Arena(w, at);
            try { a.build(Blocks.SNOW_BLOCK); said.add(one.apply(a)); }
            catch (Exception e) { e.printStackTrace(); said.add("FAILED: " + e); }
            finally { a.build(Blocks.AIR); }
        }
        String all = String.join(", ", said); return "sea bosses " + (all.contains("FAILED") ? all : "OK (" + all + ")");
    }

    private record Arena(ServerLevel w, BlockPos at) {
        void build(Block b) {
            for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { w.setBlock(at.offset(x, -1, z), b.defaultBlockState(), Block.UPDATE_CLIENTS); for (int y = 0; y < 5; y++) if (!w.getBlockState(at.offset(x, y, z)).isAir()) w.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); }
            for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(60, 30, 60), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard();
        }
        Vec3 spot(double x, double z) { return Vec3.atBottomCenterOf(at).add(x, 0, z); }
        <B extends Boss> B boss(String id) {
            var s = BossSpec.ALL.get(id); var clips = Assets.animations("eternia", "boss/" + id);
            for (String c : List.of("idle", "walk", "arrive", "stunned", "death")) check(clips.containsKey(c), id + " has no clip " + c);
            @SuppressWarnings("unchecked") B b = (B) s.type.get().create(w, EntitySpawnReason.EVENT); for (var m : b.moves()) check(clips.containsKey(m.id()), id + " has no clip " + m.id());
            var loot = w.getServer().reloadableRegistries().getLootTable(b.getLootTable().orElseThrow()); check(loot != net.minecraft.world.level.storage.loot.LootTable.EMPTY, id + " leaves nothing");
            b.snapTo(spot(0, 0)); w.addFreshEntity(b); return b;
        }
        LivingEntity golem(double x, double z) {
            LivingEntity g = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND); g.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); g.setHealth(1000); ((Mob) g).setNoAi(true); g.snapTo(spot(x, z)); w.addFreshEntity(g); return g;
        }
        /** Until the move is over, or so long. Returns how many ticks it took. */
        int run(Boss b, int most, java.util.function.BooleanSupplier until) { int n = 0; while (n++ < most && !until.getAsBoolean()) step(b); return n; }
        float blow(Boss b, LivingEntity by, float amount) { float was = b.getHealth(); b.damageCooldownTime = 0; b.hurtServer(w, w.damageSources().mobAttack(by), amount); return was - b.getHealth(); }
    }
    /** Ticks by hand do not count by themselves. */
    private static void step(Boss b) { b.tickCount++; b.tick(); }
    private static void near(double is, double want, String what) { check(Math.abs(is - want) < Math.max(.6, want * .06), what + ": " + is + " instead of " + want); }

    private static String gulpepper(Arena a) {
        Gulpepper g = a.boss("gulpepper"); var foe = a.golem(0, 2.6); foe.setHealth(1000); a.blow(g, foe, 5); g.face(foe.position(), 360);
        // It swallows him; three blows from the inside and it has enough.
        g.begin(g.moves().get(2)); a.run(g, 30, () -> foe.getVehicle() == g); check(foe.getVehicle() == g && g.now().id().equals("full"), "nobody was swallowed, it is at " + g.now());
        for (int i = 0; i < 5; i++) step(g);
        for (int i = 0; i < Gulpepper.KICKS; i++) near(a.blow(g, foe, 10), 15, "a blow from the inside"); step(g); step(g);
        check(foe.getVehicle() == null && g.stunned(), "three blows from the inside left it " + g.now());
        // Without them it spits him out by itself.
        a.run(g, 120, () -> !g.stunned()); rest(foe); foe.snapTo(g.ahead(2.6)); g.begin(g.moves().get(2)); a.run(g, 30, () -> foe.getVehicle() == g); check(foe.getVehicle() == g, "nobody was swallowed again");
        int n = a.run(g, 200, () -> foe.getVehicle() == null); check(n > 80 && n < 120, "he was inside for " + n + " ticks");
        // And something nasty makes it sick, but a stick does not.
        foe.snapTo(a.spot(15, 15)); a.run(g, 60, () -> g.now() == Boss.NONE);
        for (var what : List.of(Items.STICK, Items.PUFFERFISH)) {
            var food = new ItemEntity(a.w, g.ahead(5).x, g.getY() + .3, g.ahead(5).z, new ItemStack(what)); food.setDeltaMovement(Vec3.ZERO); a.w.addFreshEntity(food); foe.snapTo(g.ahead(18));
            g.begin(g.moves().get(1)); a.run(g, 58, () -> { food.tick(); return g.stunned(); }); check(g.stunned() == (what == Items.PUFFERFISH) && food.isRemoved() == g.stunned(), "after " + what + " it is at " + g.now()); food.discard(); g.begin(Boss.NONE);
        }
        return "Gulpepper swallowed a golem";
    }
    private static String voltaire(Arena a) {
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = 0; y < 3; y++) a.w.setBlock(a.at.offset(x, y, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        Voltaire v = a.boss("voltaire"); var foe = a.golem(4, 0); a.blow(v, foe, 5); for (int i = 0; i < 40; i++) step(v);
        near(v.getY(), a.at.getY() + 3, "it floats at");
        v.calm(); v.begin(Boss.NONE); rest(foe); foe.snapTo(a.spot(12, 0)); foe.setOnGround(true); float was = foe.getHealth(); v.begin(v.moves().get(2)); a.run(v, 50, () -> foe.getHealth() < was); near(was - foe.getHealth(), BossSpec.ATTACK * 2.1, "the discharge"); a.run(v, 70, () -> v.now() != v.moves().get(2)); check(!v.stunned(), "it shorted out though it hit somebody");
        // Jelly keeps him safe, and then it has hit nobody.
        a.blow(v, foe, 5); v.begin(v.moves().get(1)); a.run(v, 40, () -> v.now() == v.moves().get(2)); var pads = a.w.getEntitiesOfClass(JellyPad.class, new AABB(a.at).inflate(30)); check(pads.size() >= 2 && v.now() == v.moves().get(2), pads.size() + " pads, then " + v.now());
        var pad = pads.getFirst(); foe.snapTo(pad.getX(), pad.getBoundingBox().maxY, pad.getZ()); foe.setOnGround(true); foe.damageCooldownTime = 0; float then = foe.getHealth();
        check(JellyPad.under(foe) && !Voltaire.grounded(foe), "he does not stand on the jelly"); a.run(v, 70, v::stunned); check(v.stunned() && foe.getHealth() == then, "on jelly he lost " + (then - foe.getHealth()) + " and it is at " + v.now());
        foe.setDeltaMovement(Vec3.ZERO); pad.tick(); check(foe.getDeltaMovement().y > .8, "the jelly did not throw him: " + foe.getDeltaMovement());
        return "Voltaire shorted out";
    }
    private static String southpaw(Arena a) {
        Southpaw s = a.boss("southpaw"); var foe = a.golem(0, 3); a.blow(s, foe, 5); s.face(foe.position(), 360); near(a.blow(s, foe, 20), 10, "a blow into its gloves");
        float was = foe.getHealth(); s.begin(s.moves().get(2)); for (int i = 0; i < 52; i++) { foe.damageCooldownTime = 0; foe.setDeltaMovement(Vec3.ZERO); foe.snapTo(s.ahead(3)); step(s); } near(was - foe.getHealth(), BossSpec.ATTACK * 3.4, "its combination");
        for (int i = 0; i < 3; i++) s.answered(null, "parry"); step(s); step(s); check(s.stunned(), "three parries left it " + s.now()); a.run(s, 90, () -> !s.stunned());
        s.begin(s.moves().get(3)); step(s); s.answered(null, "dodge"); step(s); step(s); check(s.stunned(), "a dodged haymaker left it " + s.now()); return "Southpaw saw stars";
    }
    private static String brrtha(Arena a) {
        Brrtha b = a.boss("brrtha"); var foe = a.golem(0, 4); step(b); near(a.blow(b, foe, 20), 7, "a blow on ice"); check(b.plates() == 4, b.plates() + " plates");
        for (int i = 0; i < 4; i++) a.blow(b, foe, 20); check(b.plates() == 4, "five blows cost a plate"); a.blow(b, foe, 20); check(b.plates() == 3, "six blows left " + b.plates());
        // A wall breaks one more.
        for (int x = -6; x <= 6; x++) for (int y = 0; y < 4; y++) a.w.setBlock(a.at.offset(x, y, 8), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        foe.snapTo(a.spot(0, 14)); b.snapTo(a.spot(0, 0)); b.face(foe.position(), 360); b.begin(b.moves().get(2)); a.run(b, 90, b::stunned); check(b.stunned() && b.plates() == 2, "the wall left it " + b.now() + " with " + b.plates() + " plates at " + b.position().subtract(a.spot(0, 0)));
        b.crack(a.w); b.crack(a.w); a.run(b, 200, () -> !b.stunned()); near(a.blow(b, foe, 20), 20, "a blow without ice");
        for (var clip : List.of(0, 7, 15)) check(Assets.animations("eternia", "boss/brrtha").containsKey("wear_" + clip), "no clip wear_" + clip);
        b.begin(b.moves().get(4)); a.run(b, 62, () -> b.now() == Boss.NONE); check(b.plates() == 4, "it froze on " + b.plates() + " plates"); return "Brrtha froze over";
    }
    private static String finn(Arena a) {
        Finn f = a.boss("finn"); var foe = a.golem(0, 7); a.blow(f, foe, 5); f.begin(Boss.NONE); near(a.blow(f, foe, 20), 7, "a blow on the fin");
        float was = foe.getHealth(); f.begin(f.moves().get(1)); a.run(f, 20, () -> f.now() == f.moves().get(2)); check(a.blow(f, foe, 50) == 0, "a blow reached it below the ground"); a.run(f, 60, () -> foe.getHealth() < was); near(was - foe.getHealth(), BossSpec.ATTACK * 1.6, "its jaws");
        check(f.position().distanceTo(foe.position()) < 2, "it came up " + f.position().distanceTo(foe.position()) + " blocks away"); a.run(f, 40, () -> f.now() == Boss.NONE); check(!f.stunned(), "it hit and lies there");
        f.begin(f.moves().get(1)); a.run(f, 20, () -> f.now() == f.moves().get(2)); for (int i = 0; i < 34; i++) step(f); foe.snapTo(a.spot(12, 12)); a.run(f, 60, f::stunned); check(f.stunned(), "it missed and is at " + f.now()); near(a.blow(f, foe, 20), 30, "a blow on a fish out of water"); return "Finn missed";
    }

    private static void step(ServerLevel w, Boss b) { step(b); for (Minion m : Minion.of(w, b)) { m.tickCount++; m.tick(); } }
    private static int run(Arena a, Boss b, int most, java.util.function.BooleanSupplier until) { int n = 0; while (n++ < most && !until.getAsBoolean()) step(a.w, b); return n; }
    private static void hate(Boss b, LivingEntity foe) { b.setLastHurtByMob(foe); b.provoke(foe); }
    private static void poke(Arena a, Minion m, LivingEntity by, float amount) { m.damageCooldownTime = 0; m.hurtServer(a.w, a.w.damageSources().mobAttack(by), amount); }

    private static String waddlesworth(Arena a) {
        Waddlesworth b = a.boss("waddlesworth"); var foe = a.golem(0, 9); near(a.blow(b, foe, 20), 12, "a blow into his down");
        b.begin(b.moves().get(1)); run(a, b, 20, () -> Minion.of(a.w, b).size() == 2); var all = Minion.of(a.w, b); check(all.size() == 2, all.size() + " guards came");
        // Left alone, one slides into whoever he hates.
        b.begin(Boss.NONE); b.calm(); float was = foe.getHealth(); int n = 0; for (; n < 160 && foe.getHealth() == was; n++) { b.provoke(foe); foe.damageCooldownTime = 0; b.snapTo(a.spot(0, 0)); b.begin(Boss.NONE); step(a.w, b); } near(was - foe.getHealth(), BossSpec.ATTACK * .8, "a guard's slide after " + n);
        // Struck from the far side, two of them bowl him over.
        for (Minion m : Minion.of(a.w, b)) { m.snapTo(a.spot(0, 5)); foe.snapTo(a.spot(0, 7)); foe.setYRot(180); foe.setYHeadRot(180); b.snapTo(a.spot(0, 0)); float had = b.getHealth(); poke(a, m, foe, 6); for (int i = 0; i < 26 && !m.isRemoved(); i++) { m.tickCount++; m.tick(); } near(had - b.getHealth(), Waddlesworth.BUMP, "a guard struck back into him"); }
        step(b); check(b.stunned(), "two guards left him " + b.now()); near(a.blow(b, foe, 20), 30, "a blow on his back"); return "Waddlesworth was bowled over by his guards";
    }
    private static String octavian(Arena a) {
        Octavian o = a.boss("octavian"); var foe = a.golem(0, 3); check(o.things() == 6, o.things() + " things"); near(a.blow(o, foe, 20), 8, "a blow at full hands");
        for (int i = 0; i < 64; i++) check(Assets.animations("eternia", "boss/octavian").containsKey("wear_" + i), "no clip wear_" + i);
        // A parry takes the very thing he struck with.
        o.begin(o.moves().get(0)); step(o); o.answered(null, "parry"); step(o); step(o); check((o.state() & 1) == 0 && o.things() == 5, "a parried cutlass left " + o.state());
        o.begin(Boss.NONE); for (int i = 0; i < 9; i++) a.blow(o, foe, 4); check(o.things() == 4, "eight more blows left " + o.things()); for (int i = 0; i < 6; i++) o.drop(a.w, i); step(o); step(o); check(o.things() == 0 && o.stunned(), "empty hands left him " + o.now());
        a.run(o, 120, () -> !o.stunned()); int n = a.run(o, 400, () -> { hate(o, foe); return o.things() == 6; }); check(n > 200 && n < 300, "new things after " + n); return "Octavian lost his cutlass";
    }
    private static String chip(Arena a) {
        Chip c = a.boss("chip"); var foe = a.golem(0, 6); for (int i = 0; i < 2; i++) { foe.snapTo(a.spot(i * 9 - 4, 9)); c.face(foe.position(), 360); c.begin(c.moves().get(3)); for (int k = 0; k < 30; k++) step(c); } int walls = c.props(a.w).size(); check(walls == 2, walls + " walls"); c.calm(); c.begin(Boss.NONE); near(a.blow(c, foe, 20), 12, "a blow behind two walls");
        // One of them comes down on whoever stands in its line.
        var wall = c.props(a.w).getFirst(); foe.snapTo(wall.position().add(0, 0, 5)); foe.setDeltaMovement(Vec3.ZERO); for (var p : c.props(a.w)) if (p != wall) p.snapTo(wall.position().add(0, 0, -12)); rest(foe); float was = foe.getHealth(); c.provoke(foe); c.begin(c.moves().get(4)); for (int i = 0; i < 28; i++) step(c);
        near(was - foe.getHealth(), BossSpec.ATTACK * 1.7, "the falling wall"); check(c.props(a.w).size() == 1, c.props(a.w).size() + " walls after one fell");
        // His own axe breaks the other, which upsets him.
        c.calm(); c.begin(Boss.NONE); c.props(a.w).getFirst().snapTo(c.ahead(3)); foe.snapTo(a.spot(0, 18)); c.begin(c.moves().get(0)); for (int i = 0; i < 20 && !c.stunned(); i++) step(c); check(c.stunned() && c.props(a.w).isEmpty(), "his own axe left him " + c.now() + " and " + c.props(a.w).size() + " walls");
        a.run(c, 80, () -> !c.stunned()); var last = c.prop(a.w, SeaBosses.LOGJAM, a.spot(5, 0)); for (int i = 0; i < 20 && !last.isRemoved(); i++) { last.damageCooldownTime = 0; last.hurtServer(a.w, a.w.damageSources().mobAttack(foe), 8); } step(c); step(c); check(last.isRemoved() && c.stunned(), "his last wall smashed left him " + c.now()); return "Chip felled his own wall";
    }
    private static String meltdown(Arena a) {
        Meltdown m = a.boss("meltdown"); var foe = a.golem(0, 5); a.blow(m, foe, 60); float had = m.getHealth(); m.begin(m.moves().get(3)); step(a.w, m); step(a.w, m); check(Minion.of(a.w, m).size() == 3, Minion.of(a.w, m).size() + " balls"); check(a.blow(m, foe, 20) == 0, "he was hurt while he is apart");
        for (Minion b : Minion.of(a.w, m)) for (int i = 0; i < Meltdown.BLOWS; i++) poke(a, b, foe, 6); near(had - m.getHealth(), m.getMaxHealth() * .15, "three balls smashed"); for (int i = 0; i < 40 && !m.stunned(); i++) step(a.w, m); check(m.stunned(), "nothing left of him, and he is at " + m.now());
        run(a, m, 120, () -> !m.stunned()); float low = m.getHealth(); m.provoke(foe); m.begin(m.moves().get(3)); int n = run(a, m, 260, () -> { hate(m, foe); return m.now() == Boss.NONE; }); near(m.getHealth() - low, m.getMaxHealth() * .12, "three balls that came home after " + n + " ticks"); check(!m.stunned(), "whole and stunned");
        check(1000 - foe.getHealth() > 5, "no ball hit anybody"); near(a.blow(m, foe, 10), 10, "a plain blow"); return "Meltdown came apart";
    }
    private static String nightcap(Arena a) {
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = 0; y < 5; y++) a.w.setBlock(a.at.offset(x, y, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        Nightcap b = a.boss("nightcap"); var foe = a.golem(0, 4); a.blow(b, foe, 5);
        for (boolean right : new boolean[]{false, true}) {
            rest(foe); b.provoke(foe); b.begin(b.moves().get(2)); step(b); step(b); var lights = b.props(a.w); check(lights.size() == 4, lights.size() + " lights"); check(a.blow(b, foe, 20) == 0, "hurt while it hides");
            var one = lights.stream().filter(p -> (p.getType() == SeaBosses.LURE.type().get()) == right).findFirst().orElseThrow(); foe.snapTo(one.position()); for (int i = 0; i < 12 && !one.isRemoved(); i++) { one.damageCooldownTime = 0; one.hurtServer(a.w, a.w.damageSources().mobAttack(foe), 8); } foe.damageCooldownTime = 0; step(b); step(b);
            check(b.stunned() == right, (right ? "the true" : "a false") + " light left it " + b.now()); if (right) check(b.props(a.w).isEmpty(), "lights stayed"); else check(foe.getHealth() < 1000, "the trick did nothing");
        }
        a.run(b, 120, () -> !b.stunned()); rest(foe); foe.snapTo(a.spot(0, 3)); b.provoke(foe); b.begin(b.moves().get(2)); for (int i = 0; i < 92; i++) { hate(b, foe); if (b.now() == b.moves().get(2)) for (var p : b.props(a.w)) if (p.getType() == SeaBosses.LURE.type().get()) { foe.snapTo(p.position()); foe.damageCooldownTime = 0; } step(b); }
        check(1000 - foe.getHealth() >= BossSpec.ATTACK * 1.7, "its jaws in the dark took " + (1000 - foe.getHealth())); check(b.props(a.w).isEmpty(), "lights stayed"); return "Nightcap was caught by its light";
    }
    private static String buster(Arena a) {
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = 0; y < 5; y++) a.w.setBlock(a.at.offset(x, y, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        Buster b = a.boss("buster"); var foe = a.golem(0, 4); int n = 0; for (; n < 40 && b.now() != b.moves().get(3); n++) { b.begin(Boss.NONE); near(a.blow(b, foe, 10), 10, "a blow"); step(b); step(b); }
        check(n >= 8 && n <= 14, n + " blows to fill him"); rest(foe); float was = foe.getHealth(); b.snapTo(a.spot(0, 0)); foe.snapTo(a.spot(0, 4)); a.run(b, 60, b::stunned); near(was - foe.getHealth(), BossSpec.ATTACK * 2.3, "the bang"); check(b.stunned() && b.full() == 0, "after the bang " + b.now() + " " + b.full());
        a.run(b, 130, () -> !b.stunned()); rest(foe); b.snapTo(a.spot(0, 0)); foe.snapTo(a.spot(0, 10)); b.begin(b.moves().get(3)); a.run(b, 60, b::stunned); check(foe.getHealth() == 1000, "the bang reached ten blocks"); return "Buster burst after " + n + " blows";
    }
    private static String atoll(Arena a) {
        Atoll b = a.boss("atoll"); var foe = a.golem(0, 5); near(a.blow(b, foe, 20), 5, "a blow on her shell"); foe.snapTo(b.getX(), b.getBoundingBox().maxY, b.getZ()); check(b.aboard(foe), "he is not on her back"); near(a.blow(b, foe, 20), 26, "a blow from her back");
        // She shakes him off, unless he holds on.
        for (boolean holds : new boolean[]{true, false}) { rest(foe); foe.setDeltaMovement(Vec3.ZERO); foe.snapTo(b.getX(), b.getBoundingBox().maxY, b.getZ()); foe.setShiftKeyDown(holds); hate(b, foe); b.begin(b.moves().get(2)); for (int i = 0; i < 26; i++) step(b); check(foe.getHealth() == 1000 == holds, (holds ? "holding on" : "standing there") + " he has " + foe.getHealth()); }
        // And she drops one on herself.
        rest(foe); foe.setDeltaMovement(Vec3.ZERO); foe.snapTo(b.getX(), b.getBoundingBox().maxY, b.getZ()); hate(b, foe); b.begin(b.moves().get(3)); a.run(b, 46, () -> { foe.snapTo(b.getX(), b.getBoundingBox().maxY, b.getZ()); return b.stunned(); }); check(b.stunned(), "her own coconut left her " + b.now());
        var p = Mock.join(a.w, "sailor", a.at.getX() + .5, a.at.getY(), a.at.getZ() + 4.5); try { a.run(b, 90, () -> !b.stunned()); b.begin(Boss.NONE); b.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO); check(b.aboard(p), "a click left him at " + p.position()); } finally { Mock.leave(p); } return "Atoll was boarded";
    }
    private static String tuskwell(Arena a) {
        Tuskwell b = a.boss("tuskwell"); var foe = a.golem(0, 12); b.face(foe.position(), 360); near(a.blow(b, foe, 20), 10, "a blow on his shield");
        float was = foe.getHealth(); hate(b, foe); b.begin(b.moves().get(3)); a.run(b, 70, () -> foe.getHealth() < was); near(was - foe.getHealth(), BossSpec.ATTACK * 2, "his lance"); check(!b.stunned(), "he won and fell");
        // Run at him and strike, and it is he who falls.
        a.run(b, 60, () -> b.now() == Boss.NONE); rest(foe); b.calm(); b.snapTo(a.spot(0, -8)); foe.setDeltaMovement(Vec3.ZERO); foe.snapTo(a.spot(0, 6)); b.face(foe.position(), 360); foe.setYRot(180); foe.setYHeadRot(180); foe.setSprinting(true); hate(b, foe); b.begin(b.moves().get(3));
        a.run(b, 70, () -> { if (b.now() == b.moves().get(4) && b.distanceTo(foe) < 5.5) a.blow(b, foe, 5); return b.stunned(); }); check(b.stunned() && foe.getHealth() == 1000, "the joust left him " + b.now() + " and the other " + foe.getHealth()); return "Sir Tuskwell was unseated";
    }
    private static String thermidor(Arena a) {
        Thermidor b = a.boss("thermidor"); var foe = a.golem(0, 9); hate(b, foe); b.begin(b.moves().get(3)); for (int i = 0; i < 20; i++) step(b); check(b.props(a.w).size() == 1, b.props(a.w).size() + " pots");
        a.blow(b, foe, 40); float low = b.getHealth(); b.begin(b.moves().get(4)); for (int i = 0; i < 24; i++) { hate(b, foe); step(b); } check(b.state() == 1 && b.props(a.w).isEmpty(), "he has eaten " + b.state()); near(b.getHealth() - low, b.getMaxHealth() * Thermidor.FILLS, "dinner gave back");
        b.begin(Boss.NONE); b.calm(); b.begin(b.moves().get(3)); for (int i = 0; i < 20; i++) step(b); var pot = b.props(a.w).getFirst(); for (int i = 0; i < 12 && !pot.isRemoved(); i++) { pot.damageCooldownTime = 0; pot.hurtServer(a.w, a.w.damageSources().mobAttack(foe), 10); } step(b); step(b);
        check(b.stunned() && b.state() == 0 && foe.hasEffect(MobEffects.STRENGTH), "without his dinner he is " + b.now() + ", fed " + b.state()); return "Thermidor lost his dinner";
    }
    private static String plie(Arena a) {
        Plie b = a.boss("plie"); var foe = a.golem(0, 4); hate(b, foe); step(b); check(b.light() != null, "no light"); foe.snapTo(b.light().add(8, 0, 0)); near(a.blow(b, foe, 20), 5, "a blow from the dark"); foe.snapTo(b.light()); near(a.blow(b, foe, 10), 12, "a blow from the light");
        for (int i = 1; i < Plie.CURTAIN; i++) a.blow(b, foe, 5); step(b); step(b); check(b.stunned(), "the curtain left her " + b.now());
        a.run(b, 120, () -> !b.stunned()); foe.snapTo(a.spot(18, 18)); a.blow(b, foe, 40); float low = b.getHealth(); b.begin(b.moves().get(4)); for (int i = 0; i < 38; i++) { hate(b, foe); step(b); } check(b.getHealth() > low, "her bow gave nothing back"); return "Plie lost the audience";
    }
    /** Its helpers too; the world does not tick them while a test runs. */
    private static void both(Arena a, Boss b) { step(b); for (Minion m : Minion.of(a.w, b)) { m.tickCount++; m.tick(); } }
    private static void cut(Arena a, Minion m, LivingEntity by, float amount) { m.damageCooldownTime = 0; m.hurtServer(a.w, a.w.damageSources().mobAttack(by), amount); }
    /** At half its health a boss of high level changes its ways. */
    private static void fury(Arena a, Elder b, LivingEntity foe) { b.calm(); b.begin(Boss.NONE); hate(b, foe); b.setHealth(b.getMaxHealth() * .4f); b.wait = 9; step(b); check(b.furious(), b.spec().id + " stays calm at half its health"); }
    private static String beamer(Arena a) {
        Beamer b = a.boss("beamer"); var foe = a.golem(0, 8); hate(b, foe); near(a.blow(b, foe, 20), 10, "a blow on his stone"); rest(foe); b.begin(b.moves().get(2)); a.run(b, 118, () -> { hate(b, foe); return foe.getHealth() < 1000; }); check(foe.getHealth() < 1000 && foe.isOnFire(), "the beam missed"); foe.clearFire();
        b.reflect(foe, Beamer.GUARD); step(b); check(!b.stunned(), "one guard dazzled him"); b.reflect(foe, Beamer.PARRY); step(b); step(b); check(b.stunned(), "three did not dazzle him"); near(a.blow(b, foe, 10), 20, "a blow while he is dazzled"); fury(a, b, foe); return "Old Beamer was dazzled";
    }
    private static String aurora(Arena a) {
        Aurora b = a.boss("aurora"); var foe = a.golem(0, 5); hate(b, foe); both(a, b); var m = b.boris(); check(m != null, "she has no brother"); boolean his = b.his(); Runnable swap = () -> { };
        float was = b.getHealth(); b.damageCooldownTime = 0; cut(a, m, foe, 10); float viaHim = was - b.getHealth(); float viaHer = a.blow(b, foe, 10); near(his ? viaHim : viaHer, 10, "the one who shines"); check((his ? viaHer : viaHim) == 0, "the dull one lost " + (his ? viaHer : viaHim));
        for (int i = 0; i < 200 && b.his() == his; i++) { hate(b, foe); both(a, b); foe.setHealth(1000); foe.snapTo(a.spot(0, 5)); } check(b.his() != his, "the light stays where it is");
        // They wait on both sides; whoever stays is hit, whoever steps out sees them meet.
        for (boolean stays : new boolean[]{true, false}) {
            b.calm(); b.begin(Boss.NONE); rest(foe); foe.snapTo(a.spot(0, 0)); b.snapTo(a.spot(0, 7)); m.snapTo(a.spot(0, -7)); hate(b, foe); b.begin(b.moves().get(3));
            for (int i = 0; i < 60 && !b.stunned() && foe.getHealth() == 1000; i++) { hate(b, foe); both(a, b); if (!stays && b.now() == b.moves().get(3) && b.ticksIn() == 16) foe.snapTo(a.spot(6, 0)); foe.damageCooldownTime = 0; }
            check(stays ? foe.getHealth() < 1000 && !b.stunned() : b.stunned() && foe.getHealth() == 1000, (stays ? "he stayed: " : "he stepped aside: ") + b.now() + ", he has " + foe.getHealth() + ", they are " + b.position().distanceTo(m.position()) + " apart");
        }
        was = b.getHealth(); b.damageCooldownTime = 0; cut(a, m, foe, 10); near(was - b.getHealth(), 15, "the brother, stunned"); fury(a, b, foe); m.tick(); b.discard(); m.tick(); check(m.isRemoved(), "the brother stayed"); return "Aurora and Boris bumped heads";
    }
    private static String woolworth(Arena a) {
        Woolworth b = a.boss("woolworth"); var foe = a.golem(0, 12); hate(b, foe); near(a.blow(b, foe, 20), 12, "a blow on his wool"); b.face(foe.position(), 360); var p = b.prop(a.w, SeaBosses.ICE_PILLAR, a.spot(0, 8)); check(b.sheltered(a.w, foe), "no shelter behind a pillar"); foe.snapTo(a.spot(8, 8)); check(!b.sheltered(a.w, foe), "shelter beside a pillar");
        rest(foe); foe.snapTo(a.spot(0, 10)); b.begin(b.moves().get(2)); for (int i = 0; i < 60; i++) { hate(b, foe); step(b); foe.snapTo(a.spot(0, 10)); } check(foe.getHealth() == 1000, "the blizzard went through the ice: " + foe.getHealth());
        for (var q : b.props(a.w)) q.discard(); for (int i = 0; i < 40; i++) { hate(b, foe); step(b); foe.damageCooldownTime = 0; } check(foe.getHealth() < 1000, "a calm blizzard");
        b.calm(); b.begin(Boss.NONE); rest(foe); foe.snapTo(a.spot(0, 14)); b.snapTo(a.spot(0, -6)); b.face(foe.position(), 360); b.prop(a.w, SeaBosses.ICE_PILLAR, a.spot(0, 4)); b.begin(b.moves().get(3)); a.run(b, 90, () -> { hate(b, foe); return b.stunned(); }); check(b.stunned() && foe.getHealth() == 1000, "the pillar left him " + b.now()); fury(a, b, foe); return "Woolworth ran into his own ice";
    }
    private static String jormungarry(Arena a) {
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) for (int y = 0; y < 5; y++) a.w.setBlock(a.at.offset(x, y, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        Jormungarry b = a.boss("jormungarry"); var foe = a.golem(0, 5); hate(b, foe); both(a, b); check(b.parts().size() == Jormungarry.PARTS, b.parts().size() + " pieces of body"); near(a.blow(b, foe, 10), 10, "a blow"); float had = b.getHealth(); b.damageCooldownTime = 0; cut(a, b.parts().get(2), foe, 10); near(had - b.getHealth(), 10, "a blow on his body");
        for (boolean fights : new boolean[]{false, true}) {
            b.calm(); b.begin(Boss.NONE); rest(foe); foe.snapTo(a.spot(0, 0)); b.snapTo(a.spot(0, 5)); hate(b, foe); b.begin(b.moves().get(1)); double off = 0;
            for (int i = 0; i < 116 && !b.stunned(); i++) { hate(b, foe); both(a, b); foe.snapTo(a.spot(0, 0)); foe.damageCooldownTime = 0; if (i > 30 && b.now() == b.moves().get(1)) off = Math.max(off, Math.abs(b.position().subtract(b.middle()).horizontalDistance() - Jormungarry.ring(b.ticksIn()))); if (fights && i >= 40 && i % 4 == 0) near(a.blow(b, foe, 10), 10, "from the inside"); }
            check(off < .8, "he leaves his ring by " + off); check(fights == b.stunned(), (fights ? "five blows from the inside" : "nothing") + " left him " + b.now()); if (!fights) check(foe.getHealth() < 1000 - BossSpec.ATTACK * 2, "the ring only took " + (1000 - foe.getHealth()));
        }
        fury(a, b, foe); return "Jormungarry choked on his own tail";
    }
    private static String kraig(Arena a) {
        Kraig b = a.boss("kraig"); var foe = a.golem(0, 9); hate(b, foe); b.begin(b.moves().get(0)); for (int i = 0; i < 20; i++) { hate(b, foe); both(a, b); } check(b.arms().size() == Kraig.ARMS, b.arms().size() + " arms"); near(a.blow(b, foe, 50), 5, "a blow on his head past six arms");
        rest(foe); int n = 0; while (n++ < 300 && foe.getHealth() == 1000) { hate(b, foe); both(a, b); foe.snapTo(a.spot(0, 9)); } check(foe.getHealth() < 1000, "no arm came down");
        fury(a, b, foe); boolean held = false; for (n = 0; n < 600 && !held; n++) { hate(b, foe); both(a, b); foe.snapTo(a.spot(0, 9)); foe.setHealth(1000); for (var m : b.arms()) held |= b.held(m) == foe; } check(held, "no arm took hold"); var it = b.arms().stream().filter(m -> b.held(m) == foe).findFirst().orElseThrow(); cut(a, it, foe, 9); check(b.held(it) == null, "a struck arm holds on");
        b.calm(); for (var m : List.copyOf(b.arms())) for (int i = 0; i < 9 && m.isAlive() && !m.isRemoved(); i++) cut(a, m, foe, 9); check(b.arms().isEmpty(), b.arms().size() + " arms left"); hate(b, foe); step(b); step(b); check(b.stunned(), "without arms he is " + b.now()); near(a.blow(b, foe, 10), 15, "a blow on his head"); return "Kraig ran out of arms";
    }
    private static String crocodial(Arena a) {
        Crocodial b = a.boss("crocodial"); var foe = a.golem(0, 5); hate(b, foe); step(b); check(b.hour() == 1, "he starts at " + b.hour()); near(a.blow(b, foe, 20), 12, "a blow on his hide"); check(b.hour() == 2, "a blow left the hand at " + b.hour());
        b.hour(11); a.blow(b, foe, 5); step(b); step(b); check(!b.stunned() && b.now().id().equals("rewind"), "a blow at eleven left him " + b.now()); float low = b.getHealth(); a.run(b, 60, () -> b.now() == Boss.NONE); check(b.getHealth() > low, "time gave nothing back"); check(b.hour() <= 2, "after twelve comes " + b.hour());
        b.begin(Boss.NONE); b.calm(); hate(b, foe); b.hour(0); a.blow(b, foe, 5); step(b); step(b); check(b.stunned(), "a blow at twelve left him " + b.now()); near(a.blow(b, foe, 10), 15, "a blow while he is jammed"); a.run(b, 200, () -> !b.stunned());
        // Left alone, the hand goes round by itself and time turns back.
        b.calm(); b.begin(Boss.NONE); b.hour(11); boolean turned = false; for (int i = 0; i < 160 && !turned; i++) { hate(b, foe); foe.setHealth(1000); foe.snapTo(a.spot(0, 5)); step(b); turned = b.now().id().equals("rewind"); } check(turned, "the clock stands still at " + b.hour()); fury(a, b, foe); check(b.hour() >= 0 && b.hour() < 12, "fury broke the clock"); return "Crocodial was late";
    }
    private static String mothership(Arena a) {
        Mothership b = a.boss("mothership"); var foe = a.golem(0, 6); hate(b, foe); near(a.blow(b, foe, 20), 10, "a blow on her wings"); for (int i = 0; i < 60 && b.props(a.w).isEmpty(); i++) { hate(b, foe); step(b); foe.setHealth(1000); foe.snapTo(a.spot(0, 6)); } check(!b.props(a.w).isEmpty(), "no lantern");
        b.calm(); b.begin(Boss.NONE); rest(foe); var lamp = b.props(a.w).getFirst(); Vec3 at = lamp.position(); for (int i = 0; i < 4 && !lamp.isRemoved(); i++) { lamp.damageCooldownTime = 0; lamp.hurtServer(a.w, a.w.damageSources().mobAttack(foe), 10); } check(b.now().id().equals("drawn"), "a lantern burns and she is " + b.now());
        foe.snapTo(at.add(9, 0, 0)); a.run(b, 60, b::stunned); check(b.stunned() && foe.getHealth() == 1000, "the flame left her " + b.now() + " and him " + foe.getHealth()); check(b.position().subtract(at).horizontalDistance() < 1.5, "she fell beside it"); a.run(b, 200, () -> !b.stunned());
        b.calm(); b.begin(Boss.NONE); rest(foe); foe.snapTo(a.spot(3, 0)); b.light(a.w, a.spot(3, 0)); a.run(b, 60, () -> { hate(b, foe); return b.stunned(); }); check(foe.getHealth() < 1000 - BossSpec.ATTACK, "who stood in the flame lost " + (1000 - foe.getHealth())); fury(a, b, foe); return "The Mothership flew into a lamp";
    }
    private static String unsinkable(Arena a) {
        Unsinkable b = a.boss("unsinkable"); var foe = a.golem(0, 9); hate(b, foe); near(a.blow(b, foe, 20), 8, "a blow on her planks"); b.face(foe.position(), 360); b.begin(b.moves().get(1)); for (int i = 0; i < 48 && Minion.of(a.w, b).isEmpty(); i++) { hate(b, foe); both(a, b); } check(!Minion.of(a.w, b).isEmpty(), "no cannonballs"); for (var m : Minion.of(a.w, b)) m.discard();
        b.calm(); b.begin(Boss.NONE); rest(foe); foe.snapTo(a.spot(0, 9)); var left = b.shell(a.w, a.spot(1, 9)); for (int i = 0; i < 80 && !left.isRemoved(); i++) { hate(b, foe); left.tickCount++; left.tick(); } check(left.isRemoved() && foe.getHealth() < 1000, "it did not go off: " + foe.getHealth());
        for (int n = 1; n <= Unsinkable.HOLES; n++) { b.calm(); b.begin(Boss.NONE); rest(foe); b.snapTo(a.spot(0, 0)); foe.snapTo(a.spot(0, 9)); foe.setYRot(180); foe.setYHeadRot(180); foe.setXRot(0); var m = b.shell(a.w, a.spot(0, 7.5)); cut(a, m, foe, 9); for (int i = 0; i < 40 && !m.isRemoved(); i++) { m.tickCount++; m.tick(); } check(m.isRemoved() && b.holes() == n % Unsinkable.HOLES, "after " + n + " cannonballs she has " + b.holes() + " holes"); }
        step(b); step(b); check(b.stunned(), "three holes left her " + b.now()); near(a.blow(b, foe, 10), 15, "a blow on a sunken ship"); fury(a, b, foe); return "The Unsinkable III sank";
    }
    private static String proteus(Arena a) {
        Proteus b = a.boss("proteus"); var foe = a.golem(0, 6); hate(b, foe); near(a.blow(b, foe, 20), 6, "a blow on the old man"); int[] shapes = {2, 3, 4};
        for (boolean misses : new boolean[]{true, false}) for (int n = 0; n < 3; n++) {
            b.calm(); b.begin(Boss.NONE); rest(foe); b.snapTo(a.spot(0, 0)); foe.snapTo(a.spot(0, 9)); hate(b, foe); b.begin(b.moves().get(shapes[n])); boolean struck = false, seen = false;
            for (int i = 0; i < 70 && b.now() == b.moves().get(shapes[n]); i++) { hate(b, foe); step(b); foe.setHealth(1000); foe.snapTo(a.spot(0, 9)); if (b.form() == n + 1 && !seen) { seen = true; near(a.blow(b, foe, 10), 6, "a blow on shape " + n); } if (b.slipping() && !struck && !(misses && n == 1)) { struck = true; near(a.blow(b, foe, 10), 10, "a blow as he changes back"); check(b.form() == 0, "he still looks like " + b.form()); } }
            check(seen, "he never was shape " + n); step(b); step(b); if (!misses && n == 2) check(b.stunned(), "three changes left him " + b.now() + " with " + b.holds()); else check(!b.stunned() && b.holds() == (misses ? n == 0 ? 1 : n - 1 : n + 1), (misses ? "missing" : "holding on") + ", " + n + ": " + b.holds());
            if (misses && n == 2) b.restart(a.w);
        }
        near(a.blow(b, foe, 10), 15, "a blow while he can't change"); fury(a, b, foe); check(b.form() == 0, "fury made him " + b.form()); return "Proteus forgot what he was";
    }
    /** What the last four leave behind. */
    private static String relics(Arena a) {
        var p = Mock.join(a.w, "keeper", a.at.getX() + .5, a.at.getY(), a.at.getZ() + .5); int done = 0;
        try {
            for (var h : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(h).setBaseValue(0); p.setOnGround(true); LivingEntity one = a.golem(0, 4); p.setLastHurtMob(one);
            for (Object[] o : new Object[][]{{"egg_timer", 42, SeaFinds.harm("crocodial", SeaRelics.RINGS), 4, 20f}, {"plus_six", 160, SeaFinds.harm("mothership", SeaRelics.NIP) * 12, 4, 0f}, {"broadside", 26, SeaFinds.harm("unsinkable", SeaRelics.GUNS), 6, 15f}, {"loose_cannonball", 24, SeaFinds.harm("unsinkable", SeaRelics.ROLLS), 6, 0f}, {"shape_up", 12, SeaFinds.harm("proteus", SeaRelics.CLAWS), 3, 0f}, {"shape_up", 12, SeaFinds.harm("proteus", SeaRelics.TEETH), 2, 0f}, {"shape_up", 12, SeaFinds.harm("proteus", SeaRelics.SPARKS), 4, 0f}}) {
                rest(one); one.snapTo(a.spot(0, (int) o[3])); one.setDeltaMovement(Vec3.ZERO); p.snapTo(a.spot(0, 0)); p.setYRot(0); p.setYHeadRot(0); p.setXRot((float) o[4]); use(a, p, (String) o[0]);
                for (int i = 0; i < (int) o[1]; i++) { SeaGear.pass(); one.damageCooldownTime = 0; one.setDeltaMovement(Vec3.ZERO); for (Minion m : a.w.getEntitiesOfClass(Minion.class, new AABB(a.at).inflate(30))) m.tick(); } double did = 1000 - one.getHealth(), want = (double) o[2]; check(did > want * .7 && did < want * 1.6, o[0] + " did " + did + " instead of " + want); done++; for (int i = 0; i < 180; i++) SeaGear.pass();
            }
            // The watch: back to where and how healthy they were, but not all the way from the brink.
            var watch = new ItemStack(SeaBosses.SECOND_THOUGHTS.get()); p.getInventory().add(watch); p.snapTo(a.spot(0, 0)); p.setHealth(p.getMaxHealth()); check(!SeaRelics.secondThoughts(p, a.w, watch), "it remembers what never was"); for (int i = 0; i < 4; i++) SeaRelics.remember(p); p.snapTo(a.spot(6, 6)); p.setHealth(1);
            check(SeaRelics.secondThoughts(p, a.w, watch) && p.position().distanceTo(a.spot(0, 0)) < .5, "the watch left them at " + p.position().subtract(a.spot(0, 0))); near(p.getHealth(), 1 + p.getMaxHealth() * SeaRelics.MOST, "the watch's health"); done++;
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 1)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 0)); use(a, p, "mothball"); check(!p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.SPEED), "the mothball took the wrong things"); p.removeAllEffects(); use(a, p, "jar_of_change"); check(p.getActiveEffects().size() == 1, "the jar did nothing"); done += 2;
            rest(one); one.snapTo(a.spot(0, 2)); one.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 0)); p.removeAllEffects(); SeaRelics.cutlass(p, a.w, one, true); check(!one.hasEffect(MobEffects.REGENERATION) && p.hasEffect(MobEffects.REGENERATION), "nothing stolen"); rest(one); SeaRelics.cutlass(p, a.w, one, true); pass(4); near(1000 - one.getHealth(), SeaFinds.harm("unsinkable", SeaRelics.LOOT), "the cutlass"); rest(one); SeaRelics.minute(p, a.w, one, true); pass(22); near(1000 - one.getHealth(), SeaFinds.harm("crocodial", SeaRelics.ECHO), "the minute hand"); done += 3;
            for (var e : java.util.Map.of(SeaBosses.PUNCTUAL_BOOTS.get(), MobEffects.SPEED, SeaBosses.CROWN_OF_TIDES.get(), MobEffects.WATER_BREATHING).entrySet()) { p.removeAllEffects(); var i = new ItemStack(e.getKey()); p.setItemSlot(p.getEquipmentSlotForItem(i), i); SeaRelics.worn(p, a.w); check(p.hasEffect(e.getValue()), i + " does nothing"); done++; }
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(SeaBosses.SILK_CLOAK.get())); p.setShiftKeyDown(true); p.setOnGround(false); SeaRelics.worn(p, a.w); check(p.hasEffect(MobEffects.SLOW_FALLING), "the cloak does not float"); p.setShiftKeyDown(false); p.setOnGround(true); done++; return done + " relics work";
        } finally { Mock.leave(p); }
    }
    private static String finds(Arena a) {
        var p = Mock.join(a.w, "collector", a.at.getX() + .5, a.at.getY(), a.at.getZ() + .5); int done = 0;
        try {
            for (var h : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(h).setBaseValue(0); p.setOnGround(true); LivingEntity one = a.golem(0, 4); p.setLastHurtMob(one);
            for (Object[] o : new Object[][]{{"high_beam", 42, SeaFinds.harm("beamer", SeaFinds.BEAM) * 5, 4, 0f}, {"northern_lights", 24, SeaFinds.harm("aurora", SeaFinds.FOX) * 2, 4, 20f}, {"foxfire", 101, SeaFinds.harm("aurora", SeaFinds.FIRE), 4, 20f}, {"cold_snap", 100, SeaFinds.harm("woolworth", SeaFinds.SNAP) * 5, 4, 0f}, {"instant_pillar", 12, SeaFinds.harm("woolworth", SeaFinds.SPIKE), 4, 20f}, {"full_circle", 41, SeaFinds.harm("jormungarry", SeaFinds.CRUSH), 4, 20f}, {"bottled_tide", 18, SeaFinds.harm("jormungarry", SeaFinds.WAVE), 4, 0f}, {"seventh_arm", 60, SeaFinds.harm("kraig", SeaFinds.ARM) * 1.3, 5, 30f}, {"angry_bottle", 12, SeaFinds.harm("kraig", SeaFinds.HANDS), 4, 20f}}) {
                rest(one); one.snapTo(a.spot(0, (int) o[3])); one.setDeltaMovement(Vec3.ZERO); p.snapTo(a.spot(0, 0)); p.setYRot(0); p.setYHeadRot(0); p.setXRot((float) o[4]); use(a, p, (String) o[0]);
                for (int i = 0; i < (int) o[1]; i++) { SeaGear.pass(); one.damageCooldownTime = 0; one.setDeltaMovement(Vec3.ZERO); for (Minion m : a.w.getEntitiesOfClass(Minion.class, new AABB(a.at).inflate(30))) m.tick(); } double did = 1000 - one.getHealth(), want = (double) o[2]; check(did > want * .7 && did < want * 2.2, o[0] + " did " + did + " instead of " + want); done++; for (int i = 0; i < 180; i++) SeaGear.pass();
            }
            rest(one); p.snapTo(a.spot(0, 2)); use(a, p, "fog_in_a_jar"); pass(3); check(one.hasEffect(MobEffects.BLINDNESS) && p.hasEffect(MobEffects.INVISIBILITY), "no fog"); done++; pass(130);
            var armour = java.util.Map.of(SeaBosses.KEEPERS_CAP.get(), MobEffects.NIGHT_VISION, SeaBosses.TWO_SCARF.get(), MobEffects.JUMP_BOOST); for (var e : armour.entrySet()) { p.removeAllEffects(); var i = new ItemStack(e.getKey()); p.setItemSlot(p.getEquipmentSlotForItem(i), i); SeaFinds.worn(p, a.w); check(p.hasEffect(e.getValue()), i + " does nothing"); done++; }
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(SeaBosses.WOOLLY_HAT.get())); p.setTicksFrozen(100); SeaFinds.worn(p, a.w); check(p.getTicksFrozen() == 0, "cold under the hat"); done++; return done + " finds of theirs work";
        } finally { Mock.leave(p); }
    }
    /** What each full set does for its wearer. */
    private static String wardrobe(Arena a) {
        var p = Mock.join(a.w, "tailor", a.at.getX() + .5, a.at.getY(), a.at.getZ() + .5); int done = 0;
        try {
            for (var h : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(h).setBaseValue(0); LivingEntity foe = a.golem(0, 3); p.setLastHurtMob(foe); var two = EntityTypes.HUSK.create(a.w, EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary(two); two.setNoAi(true); two.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); two.setHealth(1000); two.snapTo(a.spot(2, 4)); a.w.addFreshEntity(two); var hand = a.w.damageSources().mobAttack(foe);
            for (String set : List.of("gulpepper", "voltaire", "southpaw", "brrtha", "finn", "waddlesworth", "octavian", "chip", "meltdown", "nightcap", "buster", "atoll", "tuskwell", "thermidor", "plie", "beamer", "aurora", "woolworth", "jormungarry", "kraig", "crocodial", "mothership", "unsinkable", "proteus")) {
                for (var t : BossArmour.SLOTS) {
                    String id = set + "_" + t.getName(); var i = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", id)).getDefaultInstance(); check(i.getItem() instanceof BossArmour.Piece, "no " + id); p.setItemSlot(t.getSlot(), i);
                    check(SeaTest.class.getResource("/data/eternia/recipe/boss/" + id + ".json") != null, id + " has no recipe"); check(i.isValidRepairItem(new ItemStack(Items.STICK)) == false, id + " is mended with a stick");
                }
                check(SeaTest.class.getResource("/assets/eternia/geo/armour/" + set + ".geo.json") != null, set + " has no shape"); check(SeaTest.class.getResource("/data/eternia/tags/item/repairs/" + set + ".json") != null, set + " can't be mended");
                p.removeAllEffects(); p.setHealth(p.getMaxHealth()); rest(foe, two); foe.setDeltaMovement(Vec3.ZERO); foe.snapTo(a.spot(0, 3)); p.snapTo(a.spot(0, 0)); p.setShiftKeyDown(false); p.setSprinting(false); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                var k = BossArmour.of(p); check(k != null, set + " is no set"); k.worn(p, a.w);
                switch (set) {
                    case "gulpepper" -> { p.setHealth(5); near(k.hurt(p, a.w, hand, 8), 4, "a swallowed blow"); near(p.getHealth(), 9, "he has"); near(k.hurt(p, a.w, hand, 8), 8, "the next blow"); }
                    case "voltaire" -> { near(k.hit(p, a.w, foe, 10, true), 10, "a dry hit"); a.w.setBlock(a.at, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS); p.doTick(); k.hit(p, a.w, foe, 10, true); pass(4); a.w.setBlock(a.at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); check(two.getHealth() < 1000, "it did not jump, wet " + p.isInWaterOrRain()); }
                    case "southpaw" -> { k.hit(p, a.w, foe, 10, true); near(k.hit(p, a.w, foe, 10, true), 10, "the second"); near(k.hit(p, a.w, foe, 10, true), 13, "the third"); near(k.hit(p, a.w, foe, 10, true), 10, "the fourth"); }
                    case "brrtha" -> { k.hurt(p, a.w, hand, 5); check(foe.hasEffect(MobEffects.SLOWNESS) && k.hurt(p, a.w, a.w.damageSources().freeze(), 5) == 0, "not cold"); }
                    case "finn" -> { near(k.hit(p, a.w, foe, 10, true), 14, "an ambush"); near(k.hit(p, a.w, foe, 10, true), 10, "after it"); }
                    case "waddlesworth" -> check(p.hasEffect(MobEffects.SPEED), "slow on snow");
                    case "octavian" -> { check(!p.hasEffect(MobEffects.INVISIBILITY), "gone too early"); p.setHealth(4); k.worn(p, a.w); check(p.hasEffect(MobEffects.INVISIBILITY) && foe.hasEffect(MobEffects.BLINDNESS), "no ink"); }
                    case "chip" -> { p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE)); near(k.hit(p, a.w, foe, 20, true), 23, "an axe"); check(p.hasEffect(MobEffects.HASTE), "no haste"); }
                    case "meltdown" -> { p.damageCooldownTime = 0; eternia.combat.Clash.fresh(p); p.setHealth(1); p.hurtServer(a.w, hand, 15); check(p.isAlive() && p.getHealth() == 6, "apart he has " + p.getHealth()); check(!k.saves(p, a.w), "twice in a row"); }
                    case "nightcap" -> check(p.hasEffect(MobEffects.NIGHT_VISION), "dark");
                    case "buster" -> { for (int i = 0; i < 4; i++) k.hurt(p, a.w, hand, 1); pass(4); check(foe.getHealth() == 1000, "burst too soon"); k.hurt(p, a.w, hand, 1); pass(4); check(foe.getHealth() < 1000, "no burst"); }
                    case "atoll" -> { near(k.hurt(p, a.w, hand, 10), 10, "standing"); p.setShiftKeyDown(true); near(k.hurt(p, a.w, hand, 10), 6, "tucked in"); check(k.steady(p), "knocked about"); }
                    case "tuskwell" -> { near(k.hit(p, a.w, foe, 20, true), 20, "standing"); p.setSprinting(true); near(k.hit(p, a.w, foe, 20, true), 25, "charging"); }
                    case "thermidor" -> { k.hit(p, a.w, foe, 10, true); check(foe.isOnFire() && k.hurt(p, a.w, a.w.damageSources().lava(), 9) == 0, "no heat"); foe.clearFire(); }
                    case "plie" -> { p.setSprinting(true); near(k.hurt(p, a.w, hand, 10), 8, "dancing"); check(k.hurt(p, a.w, a.w.damageSources().fall(), 9) == 0, "she fell"); }
                    case "beamer" -> { k.hurt(p, a.w, hand, 5); pass(4); near(1000 - foe.getHealth(), SeaFinds.harm("beamer", 4), "the dazzled one lost"); check(foe.hasEffect(MobEffects.BLINDNESS), "not blind"); }
                    case "aurora" -> { p.setHealth(5); near(k.hit(p, a.w, foe, 10, true), 10, "green"); near(p.getHealth(), 9, "green left"); near(k.hit(p, a.w, foe, 10, true), 10 + SeaFinds.harm("aurora", 3), "purple"); }
                    case "woolworth" -> { near(k.hurt(p, a.w, hand, 10), 10, "healthy"); p.setHealth(4); near(k.hurt(p, a.w, hand, 10), 7, "hurt"); k.worn(p, a.w); check(foe.hasEffect(MobEffects.SLOWNESS), "no cold"); }
                    case "jormungarry" -> { for (int i = 0; i < 3; i++) k.hit(p, a.w, foe, 10, true); pass(4); check(foe.getHealth() == 1000, "a ring too soon"); k.hit(p, a.w, foe, 10, true); pass(4); near(1000 - foe.getHealth(), SeaFinds.harm("jormungarry", 5), "the ring"); }
                    case "crocodial" -> { for (int i = 1; i < 12; i++) near(k.hit(p, a.w, foe, 10, true), 10, "hour " + i); near(k.hit(p, a.w, foe, 10, true), 25, "twelve"); near(k.hit(p, a.w, foe, 10, true), 10, "one"); }
                    case "mothership" -> { p.setOnGround(true); near(k.hit(p, a.w, foe, 10, true), 10, "on the ground"); p.setOnGround(false); near(k.hit(p, a.w, foe, 10, true), 12.5, "in the air"); check(k.hurt(p, a.w, a.w.damageSources().fall(), 9) == 0, "fell"); p.setOnGround(true); }
                    case "unsinkable" -> { for (int i = 0; i < 2; i++) k.hurt(p, a.w, hand, 1); pass(4); check(foe.getHealth() == 1000, "guns too soon"); k.hurt(p, a.w, hand, 1); pass(4); near(1000 - foe.getHealth(), SeaFinds.harm("unsinkable", 5), "the guns"); }
                    case "proteus" -> { int t = p.tickCount; p.tickCount = 100; near(k.hurt(p, a.w, hand, 10), 7, "a crab"); near(k.hit(p, a.w, foe, 10, true), 10, "a crab's hit"); p.tickCount = 300; near(k.hit(p, a.w, foe, 10, true), 12.5, "a shark"); p.tickCount = 500; near(k.hit(p, a.w, foe, 10, true), 10 + SeaFinds.harm("proteus", 3), "an eel"); p.tickCount = t; }
                    case "kraig" -> { near(k.hit(p, a.w, foe, 10, true), 10, "free"); k.hurt(p, a.w, hand, 5); near(k.hit(p, a.w, foe, 10, true), 12, "held"); }
                    default -> { }
                }
                done++;
            }
            return done + " sets of armour work";
        } finally { Mock.leave(p); }
    }
    private static String loot(Arena a) {
        var p = Mock.join(a.w, "diner", a.at.getX() + .5, a.at.getY(), a.at.getZ() + .5); int done = 0;
        try {
            for (var h : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(h).setBaseValue(0); p.setXRot(0); p.setOnGround(true); LivingEntity one = a.golem(0, 4); p.setLastHurtMob(one);
            for (Object[] o : new Object[][]{{"puff_piece", 63, SeaLoot.POP, 4}, {"prickle_bomb", 110, 15.0, 4}, {"coconut_bomb", 14, 9.0, 4}, {"full_tilt", 16, SeaLoot.LANCE, 2}, {"boiling_soup", 31, 7.0, 4}, {"feather_fan", 1, 3.0, 4}, {"thrown_gauntlet", 1, 2.0, 4}}) {
                rest(one); one.snapTo(a.spot(0, (int) o[3])); one.setDeltaMovement(Vec3.ZERO); p.snapTo(a.spot(0, 0)); p.setYRot(0); p.setYHeadRot(0); p.setXRot(0); use(a, p, (String) o[0]); for (int i = 0; i < (int) o[1]; i++) { SeaGear.pass(); one.damageCooldownTime = 0; }
                double did = 1000 - one.getHealth(), want = (double) o[2]; check(did > want * .7 && did < want * 2.2, o[0] + " did " + did + " instead of " + want); done++; for (int i = 0; i < 130; i++) SeaGear.pass();
            }
            rest(one); p.removeAllEffects(); p.setXRot(20); use(a, p, "spotlight"); pass(3); pass(9); check(one.hasEffect(MobEffects.WEAKNESS), "the spotlight did nothing"); done++; rest(one); use(a, p, "island_time"); check(one.hasEffect(MobEffects.SLOWNESS) && p.hasEffect(MobEffects.REGENERATION), "nobody is on island time"); done++;
            p.removeAllEffects(); use(a, p, "chefs_kiss"); check(p.hasEffect(MobEffects.STRENGTH), "dinner did nothing"); done++;
            // A shell on the back stops blows from behind.
            p.removeAllEffects(); float[] lost = new float[2]; for (int i = 0; i < 2; i++) { p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(SeaBosses.SHELLBACK.get())); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; p.setYRot(0); one.snapTo(a.spot(0, i == 0 ? 3 : -3)); p.hurtServer(a.w, a.w.damageSources().mobAttack(one), 8); lost[i] = p.getMaxHealth() - p.getHealth(); }
            check(lost[1] < lost[0] * .75, "from the front " + lost[0] + ", from behind " + lost[1]); done++; return done + " more things of theirs work";
        } finally { Mock.leave(p); }
    }
    private static String toys(Arena a) {
        var p = Mock.join(a.w, "plumber", a.at.getX() + .5, a.at.getY(), a.at.getZ() + .5); int done = 0;
        try {
            for (var h : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(h).setBaseValue(0); p.setYRot(0); p.setXRot(0); p.setYHeadRot(0); p.setOnGround(true);
            LivingEntity one = a.golem(0, 4); p.setLastHurtMob(one); one.setYRot(180); one.setYHeadRot(180);
            for (Object[] o : new Object[][]{{"royal_decree", 24, SeaToys.GUARD}, {"extra_hands", 30, SeaToys.SLAP * 2}, {"ink_bomb", 30, 2.0}, {"timber", 16, SeaToys.TREE}, {"avalanche_ball", 20, 11.0}, {"night_light", 1, SeaToys.LAMP}}) {
                rest(one); one.snapTo(a.spot(0, 4)); one.setYRot(180); one.setYHeadRot(180); p.snapTo(a.spot(0, 0)); p.setYRot(0); p.setYHeadRot(0); p.setXRot(0); use(a, p, (String) o[0]);
                for (int i = 0; i < (int) o[1]; i++) { SeaGear.pass(); one.damageCooldownTime = 0; for (Minion m : a.w.getEntitiesOfClass(Minion.class, new AABB(a.at).inflate(30))) m.tick(); }
                double did = 1000 - one.getHealth(), want = (double) o[2]; check(did > want * .7 && did < want * 2.2, o[0] + " did " + did + " instead of " + want); done++; for (int i = 0; i < 130; i++) SeaGear.pass();
            }
            p.setHealth(4); use(a, p, "pull_yourself_together"); pass(32); near(p.getHealth(), 4 + (p.getMaxHealth() - 4) * SeaToys.MEND, "pulled together he has"); done++;
            p.setXRot(40); use(a, p, "plunger"); pass(2); check(p.getDeltaMovement().length() > .2, "the plunger did not pull"); done++; pass(40); rest(one); use(a, p, "glow_jar"); check(one.hasEffect(MobEffects.GLOWING), "no glow"); done++;
            for (String food : List.of("sardine_snack", "packed_lunch", "hot_cocoa")) { var s = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", food))); p.getFoodData().setFoodLevel(5); check(s.has(net.minecraft.core.component.DataComponents.FOOD), food + " cannot be eaten"); s.finishUsingItem(a.w, p); check(p.getFoodData().getFoodLevel() > 5, food + " filled nobody"); done++; }
            return done + " more things work";
        } finally { Mock.leave(p); }
    }

    private static String gear(Arena a) {
        var p = Mock.join(a.w, "angler", a.at.getX() + .5, a.at.getY(), a.at.getZ() + .5); var done = new HashSet<String>();
        try {
            for (var h : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(h).setBaseValue(0);
            p.setYRot(0); p.setXRot(0); p.setYHeadRot(0); p.setOnGround(true);
            LivingEntity one = a.golem(0, 4), two = a.golem(3, 7); p.setLastHurtMob(one);
            // A golem is nobody's foe until you strike it; two husks are.
            two.discard(); var husk = EntityTypes.HUSK.create(a.w, EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary(husk); husk.setNoAi(true); husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500); husk.setHealth(500); husk.snapTo(a.spot(2, 7)); a.w.addFreshEntity(husk);
            rest(one, husk); use(a, p, "live_wire"); double first = 1000 - one.getHealth(), second = husk.getMaxHealth() - husk.getHealth(); check(first >= SeaGear.WIRE * .9 && second > 0 && second < first, "the wire did " + first + " and " + second); done.add("wire");
            rest(one, husk); use(a, p, "bottled_bolt"); pass(12); check(1000 - one.getHealth() > 9, "the bolt did " + (1000 - one.getHealth())); done.add("bolt");
            rest(one, husk); use(a, p, "spit_take"); pass(SeaGear.GULP + 1); check(1000 - one.getHealth() > 7, "the spit take did " + (1000 - one.getHealth())); done.add("spit");
            rest(one, husk); one.snapTo(a.spot(0, 2)); use(a, p, "thin_ice"); pass(5); check(SeaGear.under(p), "not under the ground"); float had = p.getHealth(); p.damageCooldownTime = 0; p.hurtServer(a.w, a.w.damageSources().mobAttack(one), 6); check(p.getHealth() == had, "hurt under the ground"); pass(25);
            check(!SeaGear.under(p) && 1000 - one.getHealth() > 11, "the breach did " + (1000 - one.getHealth())); done.add("ice");
            p.snapTo(a.spot(0, 0)); use(a, p, "cold_shoulder"); p.damageCooldownTime = 0; p.hurtServer(a.w, a.w.damageSources().mobAttack(one), 5); check(p.getHealth() < had && one.hasEffect(MobEffects.SLOWNESS), "the cold shoulder: " + (had - p.getHealth()) + " lost, slowed " + one.hasEffect(MobEffects.SLOWNESS)); float lost = had - p.getHealth(); check(lost <= 2.6, "it let " + lost + " of 5 through"); done.add("shoulder");
            rest(one, husk); one.snapTo(a.spot(0, 5)); use(a, p, "snow_globe"); pass(70); check(1000 - one.getHealth() > 1 && one.hasEffect(MobEffects.SLOWNESS), "the globe did " + (1000 - one.getHealth())); done.add("globe");
            rest(one, husk); for (int i = 0; i < 3; i++) SeaGear.leftHook(p, a.w, one, true); pass(3); check(1000 - one.getHealth() > SeaGear.HOOK * SeaGear.BANG * .9, "the third hook banged for " + (1000 - one.getHealth())); done.add("hook");
            p.setXRot(60); use(a, p, "jelly_pad"); check(!a.w.getEntitiesOfClass(JellyPad.class, new AABB(a.at).inflate(8)).isEmpty(), "no pad"); done.add("pad");
            return done.size() + " things they leave behind work";
        } finally { Mock.leave(p); }
    }
    private static void use(Arena a, net.minecraft.server.level.ServerPlayer p, String id) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", id)); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)); p.getCooldowns().removeCooldown(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
        check(p.getMainHandItem().use(a.w, p, InteractionHand.MAIN_HAND).consumesAction(), id + " did nothing");
    }
    private static void pass(int ticks) { for (int i = 0; i < ticks; i++) SeaGear.pass(); }
    private static void rest(LivingEntity... all) { for (var e : all) { e.setHealth(e.getMaxHealth()); e.damageCooldownTime = 0; e.removeAllEffects(); } }
}
