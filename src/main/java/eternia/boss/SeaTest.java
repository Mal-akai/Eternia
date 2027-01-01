package eternia.boss;

import eternia.dev.Mock;
import eternia.model.Assets;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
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
        for (var one : List.<java.util.function.Function<Arena, String>>of(SeaTest::gulpepper, SeaTest::voltaire, SeaTest::southpaw, SeaTest::brrtha, SeaTest::finn, SeaTest::gear)) {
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

    private static String gear(Arena a) {
        var p = Mock.join(a.w, "angler", a.at.getX() + .5, a.at.getY(), a.at.getZ() + .5); var done = new HashSet<String>();
        try {
            for (var h : List.of(eternia.power.Stats.CRIT_CHANCE, eternia.power.Stats.DODGE)) p.getAttribute(h).setBaseValue(0);
            p.setYRot(0); p.setXRot(0); p.setYHeadRot(0); p.setOnGround(true);
            LivingEntity one = a.golem(0, 4), two = a.golem(3, 7); p.setLastHurtMob(one);
            // A golem is nobody's foe until you strike it; two husks are.
            two.discard(); var husk = EntityTypes.HUSK.create(a.w, EntitySpawnReason.COMMAND); husk.setNoAi(true); husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500); husk.setHealth(500); husk.snapTo(a.spot(2, 7)); a.w.addFreshEntity(husk);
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
