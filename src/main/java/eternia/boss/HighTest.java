package eternia.boss;

import eternia.dev.Mock;
import eternia.model.Assets;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test, high above spawn: what makes each boss of {@link HighBosses} different from the others, and what its items do. */
final class HighTest {
    private HighTest() {}
    private static final int R = 20;
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(200); w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 2);
        floor(w, at, Blocks.SMOOTH_STONE); clear(w, at); var out = new StringBuilder();
        boolean ok = true;
        try {
            for (Supplier<String> s : List.<Supplier<String>>of(() -> pallbearer(w, at), () -> copycat(w, at), () -> deadbolt(w, at), () -> coo(w, at), () -> kettledrum(w, at), () -> weathercock(w, at), () -> curfew(w, at), () -> cumulonimbaa(w, at), () -> raccoonteur(w, at), () -> moomentum(w, at), () -> bill(w, at), () -> knightmare(w, at), () -> dingbat(w, at), () -> gustav(w, at), () -> wrapstar(w, at), () -> vangecko(w, at), () -> ursa(w, at), () -> paige(w, at), () -> mary(w, at), () -> hare(w, at), () -> wax(w, at), () -> statue(w, at), () -> buffoon(w, at), () -> schemer(w, at), () -> supreme(w, at), () -> sets(w, at), () -> gear(w, at))) {
                try { out.append(' ').append(s.get()).append(','); } catch (Exception e) { ok = false; out.append(" [").append(e.getMessage() == null ? e.toString() : e.getMessage()).append("],"); }
                clear(w, at);
            }
            return "high bosses " + (ok ? "OK:" : "FAILED:") + out;
        }
        finally { clear(w, at); floor(w, at, Blocks.AIR); }
    }
    private static void floor(ServerLevel w, BlockPos at, Block b) { for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) w.setBlock(at.offset(x, -1, z), b.defaultBlockState(), Block.UPDATE_CLIENTS); }
    /** One tick, as the world gives it: tick() alone does not move its clock. */
    private static void run(Entity e) { e.tickCount++; e.tick(); }
    private static void clear(ServerLevel w, BlockPos at) { for (Entity e : w.getEntities((Entity) null, new AABB(at).inflate(50, 28, 50), x -> !(x instanceof Player))) e.discard(); }

    /** Brings it here past its entrance, checks its files, and gives it somebody to fight who takes a lot and does nothing. */
    private static <T extends Boss> T start(ServerLevel w, BlockPos at, BossSpec b, Class<T> type) {
        var clips = Assets.animations("eternia", "boss/" + b.id); var table = w.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("eternia", "entities/" + b.id)));
        T it = type.cast(Bosses.arrive(w, Vec3.atBottomCenterOf(at), b)); check(it != null, b.id + " did not come");
        for (var m : it.moves()) check(clips.containsKey(m.id()), b.id + " has no clip " + m.id());
        for (String c : new String[]{"idle", "walk", "arrive", "stunned", "death"}) check(clips.containsKey(c), b.id + " has no clip " + c);
        check(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, b.id + " drops nothing");
        for (int i = 0; i < 60; i++) run(it);
        check(it.getTarget() == null, b.id + " picked a fight"); return it;
    }
    private static LivingEntity dummy(ServerLevel w, BlockPos at, double z) {
        LivingEntity foe = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary((net.minecraft.world.entity.Mob) foe); foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); foe.setHealth(1000); ((Mob) foe).setNoAi(true);
        foe.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5 + z, 0, 0); w.addFreshEntity(foe); return foe;
    }
    private static void blow(ServerLevel w, Boss b, LivingEntity by, float much) { b.damageCooldownTime = 0; b.hurtServer(w, w.damageSources().mobAttack(by), much); }
    /** A charge can carry it over the edge of this small floor in the sky, and then it never comes back to fight: about 1 fight in 200. */
    private static void ashore(Boss b) { if (b.getY() < b.den.y - 3) { b.snapTo(b.den.x, b.den.y, b.den.z, b.getYRot(), 0); b.setDeltaMovement(Vec3.ZERO); } }
    /** Lets it fight until this is so. */
    private static int until(Boss b, LivingEntity foe, int most, java.util.function.BooleanSupplier so) { int n = 0; while (!so.getAsBoolean() && n++ < most) { b.setLastHurtByMob(foe); foe.tickCount++; run(b); ashore(b); foe.damageCooldownTime = 0; if (foe.getHealth() < 500) foe.setHealth(1000); } return n > most ? -1 : n; }
    /** Plays for a while and says which of its moves it used, and that none of them did too much. */
    private static String spar(ServerLevel w, Boss b, LivingEntity foe, int ticks) {
        var used = new java.util.TreeSet<String>(); float worst = 0;
        for (int i = 0; i < ticks; i++) {
            if (i % 200 == 199) { Vec3 q = b.position().add(Math.cos(i), 0, Math.sin(i * .7) ).add((i / 200 % 3 - 1) * 9, 0, 3); foe.snapTo(net.minecraft.util.Mth.clamp(q.x, b.den.x - 16, b.den.x + 16), b.den.y, net.minecraft.util.Mth.clamp(q.z, b.den.z - 16, b.den.z + 16)); }
            foe.setHealth(1000); foe.damageCooldownTime = 0; b.setLastHurtByMob(foe); b.provoke(foe); run(b); used.add(b.now().id()); worst = Math.max(worst, 1000 - foe.getHealth());
        }
        used.remove(""); var never = new java.util.TreeSet<String>(); for (var m : b.moves()) if (!used.contains(m.id())) never.add(m.id());
        check(worst > 3 && worst < 14, b.spec().id + "'s worst blow took " + worst); return never.isEmpty() ? "" : " (not seen: " + never + ")";
    }
    private static void slay(ServerLevel w, BlockPos at, Boss b, LivingEntity foe, Item1 special) {
        Vec3 mid = Vec3.atBottomCenterOf(at); b.teleportTo(mid.x, mid.y, mid.z); b.setDeltaMovement(Vec3.ZERO);
        b.hurtServer(w, w.damageSources().genericKill(), Float.MAX_VALUE); for (int i = 0; i < 70 && !b.isRemoved(); i++) run(b);
        int n = w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(24), e -> e.getItem().is(special.get())).size(), kinds = w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(24)).size();
        check(b.isRemoved() && n == 1 && kinds >= 6, b.spec().id + " left " + n + " of its special item and " + kinds + " things in all");
    }
    private interface Item1 extends Supplier<net.minecraft.world.item.Item> { }

    private static String pallbearer(ServerLevel w, BlockPos at) {
        Pallbearer b = start(w, at, HighBosses.PALLBEARER, Pallbearer.class); LivingEntity foe = dummy(w, at, 4);
        float full = b.getMaxHealth(); blow(w, b, foe, full * .13f); run(b); check(b.props(w).size() == 1, b.props(w).size() + " graves after an eighth of its life");
        float hurt = b.getHealth(); int t = until(b, foe, 500, () -> b.getHealth() > hurt + 1); check(t > 0 && Math.abs(b.getHealth() - hurt - full * Pallbearer.BACK) < 2 && b.props(w).isEmpty(), "the grave gave back " + (b.getHealth() - hurt) + " after " + t);
        blow(w, b, foe, b.getHealth() - full * .74f); run(b); check(b.props(w).size() == 1, "no second grave");
        Prop g = b.props(w).getFirst(); float low = b.getHealth(); until(b, foe, 60, () -> b.now() == Boss.NONE); until(b, foe, 500, () -> b.now().id().equals("mourn")); run(b); run(b); for (int i = 0; i < 3; i++) { g.damageCooldownTime = 0; g.hurtServer(w, w.damageSources().mobAttack(foe), 4); }
        check(g.isRemoved() && b.stunned(), "a grave smashed while it digs did not stun it: " + b.now() + ", grave gone " + g.isRemoved() + " " + g.getHealth() + ", target " + b.getTarget()); until(b, foe, 300, () -> false); check(b.getHealth() <= low + .1, "it got health out of a smashed grave");
        String s = spar(w, b, foe, 1400); slay(w, at, b, foe, HighBosses.GRAVE_CONCERN::get); return "Pallbearer" + s;
    }
    private static String copycat(ServerLevel w, BlockPos at) {
        Copycat b = start(w, at, HighBosses.COPYCAT, Copycat.class); b.hold(Vec3.atBottomCenterOf(at), 30); for (int i = 0; i < 30; i++) run(b); LivingEntity foe = dummy(w, at, 3);
        blow(w, b, foe, 5); until(b, foe, 80, () -> b.now() == Boss.NONE); check(b.seen() == 0, "it learned from a statue");
        for (int k : new int[]{0, 1, 3}) { for (int i = 0; i < 6; i++) run(b); b.learn(k); } int t = until(b, foe, 400, b::stunned); check(t > 0, "three different moves did not trip it"); until(b, foe, 200, () -> !b.stunned());
        check(b.seen() == 0, "it remembers after a fall"); for (int k = 0; k < 3; k++) { for (int i = 0; i < 6; i++) run(b); b.learn(0); } t = until(b, foe, 200, () -> b.now().id().equals("laugh")); check(t > 0, "three of a kind did not make it laugh");
        until(b, foe, 300, () -> b.seen() == 0); b.begin(new Boss.Move("guard", 46)); for (int i = 0; i < 12; i++) run(b); float life = b.getHealth(), his = foe.getHealth(); foe.damageCooldownTime = 0; blow(w, b, foe, 8); check(b.getHealth() == life && foe.getHealth() < his, "the mirror did not send a blow back");
        String s = spar(w, b, foe, 1600); slay(w, at, b, foe, HighBosses.MIRROR::get); return "Copycat" + s;
    }
    private static String deadbolt(ServerLevel w, BlockPos at) {
        Deadbolt b = start(w, at, HighBosses.DEADBOLT, Deadbolt.class); LivingEntity foe = dummy(w, at, 3); float full = b.getHealth();
        for (int i = 0; i < 4; i++) { check(b.open() == i, b.open() + " locks open, not " + i); blow(w, b, foe, (float) Deadbolt.LOCK); }
        check(b.stunned() && Math.abs(full - b.getHealth() - Deadbolt.LOCK * 4.5 * Deadbolt.THROUGH) < 1, "four locks off: stunned " + b.stunned() + ", lost " + (full - b.getHealth()));
        float before = b.getHealth(); blow(w, b, foe, 20); check(Math.abs(before - b.getHealth() - 30) < 1, "open it lost " + (before - b.getHealth()) + " to a blow of 20");
        check(until(b, foe, 400, () -> b.open() == 0) > 0, "it did not lock up again"); String s = spar(w, b, foe, 1800); slay(w, at, b, foe, HighBosses.LOCKDOWN::get); return "Deadbolt" + s;
    }
    private static String coo(ServerLevel w, BlockPos at) {
        PigeonKing b = start(w, at, HighBosses.COO, PigeonKing.class); LivingEntity foe = dummy(w, at, 3); float full = b.getHealth();
        for (int i = 0; i < PigeonKing.COURT; i++) blow(w, b, foe, 30); check(b.court() == 0 && b.getHealth() == full, "his court left him at " + b.court() + " pigeons and " + b.getHealth()); blow(w, b, foe, 10); check(b.getHealth() == full - 10, "nobody stood in the way, and he lost " + (full - b.getHealth()));
        var bread = new ItemEntity(w, at.getX() + 6.5, at.getY() + .1, at.getZ() + .5, new ItemStack(Items.BREAD)); w.addFreshEntity(bread); for (int i = 0; i < 20; i++) bread.tick();
        check(until(b, foe, 500, () -> b.now().id().equals("feast")) > 0 && bread.isRemoved(), "he left the bread alone"); float life = b.getHealth(); blow(w, b, foe, 10); check(Math.abs(life - b.getHealth() - 15) < 1, "at table he lost " + (life - b.getHealth()));
        String s = spar(w, b, foe, 2400); until(b, foe, 400, b::onGround); slay(w, at, b, foe, HighBosses.COURT::get); return "Coo" + s;
    }
    private static String kettledrum(ServerLevel w, BlockPos at) {
        Kettledrum b = start(w, at, HighBosses.KETTLEDRUM, Kettledrum.class); LivingEntity foe = dummy(w, at.above(2), 8);
        blow(w, b, foe, 5); int t = until(b, foe, 600, b::singing); check(t > 0, "it does not play"); t = until(b, foe, 400, b::stunned); check(t > 0, "nobody was hit, and it did not fall over");
        until(b, foe, 200, () -> !b.stunned()); foe.snapTo(at.getX() + .5, at.getY(), at.getZ() + 4.5); until(b, foe, 900, b::singing); foe.setHealth(1000); float[] got = {0}; until(b, foe, 400, () -> { got[0] = Math.max(got[0], 1000 - foe.getHealth()); return !b.singing(); });
        check(got[0] > 3 && !b.stunned(), "its rings took " + got[0] + " of somebody who stood still"); String s = spar(w, b, foe, 1800); slay(w, at, b, foe, HighBosses.METRONOME::get); return "Kettledrum" + s;
    }

    private static void near(LivingEntity foe, Vec3 at) { foe.snapTo(at.x, at.y, at.z); }
    private static String weathercock(ServerLevel w, BlockPos at) {
        Weathercock b = start(w, at, HighBosses.WEATHERCOCK, Weathercock.class); LivingEntity foe = dummy(w, at, 3); blow(w, b, foe, 5);
        for (int side : new int[]{-4, 4}) {
            check(until(b, foe, 900, () -> b.points() != null) > 0, "the arrow never stops"); foe.setHealth(1000); near(foe, b.position().add(Vec3.atLowerCornerOf(b.points().getUnitVec3i()).scale(side))); float[] got = {0};
            until(b, foe, 60, () -> { got[0] = Math.max(got[0], 1000 - foe.getHealth()); return b.points() == null; }); check(side < 0 ? got[0] == 0 && b.stunned() : got[0] > 5 && !b.stunned(), "at " + side + " of the arrow the storm took " + got[0] + ", stunned " + b.stunned());
            until(b, foe, 200, () -> !b.stunned());
        }
        String s = spar(w, b, foe, 2000); slay(w, at, b, foe, HighBosses.CHANGE::get); return "Weathercock" + s;
    }
    private static String curfew(ServerLevel w, BlockPos at) {
        Curfew b = start(w, at, HighBosses.CURFEW, Curfew.class); LivingEntity foe = dummy(w, at, 3); blow(w, b, foe, 5); check(b.burning(w).size() == Curfew.LAMPS, b.burning(w).size() + " lanterns");
        check(until(b, foe, 1200, () -> b.burning(w).size() < 4 || b.stunned()) > 0, "she leaves the lanterns alone"); for (Prop p : b.burning(w)) { p.damageCooldownTime = 0; p.hurtServer(w, w.damageSources().mobAttack(foe), 4); }
        check(b.burning(w).isEmpty() && b.props(w).size() == 4, "a tap did not put them out"); check(until(b, foe, 900, () -> b.now().id().equals("blackout")) > 0, "no night fell with every lantern dark");
        Prop p = b.props(w).getFirst(); p.damageCooldownTime = 0; p.hurtServer(w, w.damageSources().mobAttack(foe), 4); check(b.stunned() && b.burning(w).size() == 1, "a light in the last moment did not stop her"); until(b, foe, 200, () -> !b.stunned());
        Vec3 lamp = b.burning(w).getFirst().position(), from = lamp.subtract(b.den).normalize(); b.teleportTo(lamp.x - from.x * 4, lamp.y, lamp.z - from.z * 4); near(foe, lamp.add(from.scale(2))); b.face(lamp, 360); b.begin(b.moves().getFirst()); check(until(b, foe, 24, b::stunned) > 0, "she flew past a burning lantern"); until(b, foe, 200, () -> !b.stunned());
        String s = spar(w, b, foe, 2600); slay(w, at, b, foe, HighBosses.STORY::get); check(b.props(w).isEmpty() || until(b, foe, 1, () -> false) < 0, "her lanterns stayed"); return "Curfew" + s;
    }
    private static String cumulonimbaa(ServerLevel w, BlockPos at) {
        Cumulonimbaa b = start(w, at, HighBosses.CUMULONIMBAA, Cumulonimbaa.class); LivingEntity foe = dummy(w, at, 3); float full = b.getHealth(); blow(w, b, foe, 10); check(Math.abs(full - b.getHealth() - 6) < .1, "through her wool a blow of 10 did " + (full - b.getHealth()));
        blow(w, b, foe, full * .25f); run(b); check(b.wool() == 4 && b.props(w).size() == 1, b.wool() + " banks left and " + b.props(w).size() + " tufts");
        for (boolean beside : new boolean[]{false, true}) {
            check(until(b, foe, 1200, () -> b.now().id().equals("bleat")) > 0, "she does not bleat"); run(b); Vec3 t = b.props(w).getFirst().position(); near(foe, beside ? t.add(1, 0, 0) : b.position().subtract(t.subtract(b.position()).normalize().scale(4))); foe.setHealth(1000); float[] got = {0};
            until(b, foe, 64, () -> { got[0] = Math.max(got[0], 1000 - foe.getHealth()); return b.stunned() || !b.now().id().equals("bleat"); }); check(beside ? got[0] == 0 && b.stunned() : got[0] > 5 && !b.stunned(), (beside ? "beside" : "away from") + " the wool the ground took " + got[0] + ", stunned " + b.stunned());
            if (!beside) { until(b, foe, 60, () -> b.now() == Boss.NONE); check(b.wool() == 5, "she did not eat her wool: " + b.wool()); } else until(b, foe, 200, () -> !b.stunned());
        }
        String s = spar(w, b, foe, 2200); slay(w, at, b, foe, HighBosses.NINE::get); return "Cumulonimbaa" + s;
    }

    private static void tap(ServerLevel w, Prop p, LivingEntity by) { p.damageCooldownTime = 0; p.hurtServer(w, w.damageSources().mobAttack(by), 4); }
    private static String raccoonteur(ServerLevel w, BlockPos at) {
        Raccoonteur b = start(w, at, HighBosses.RACCOONTEUR, Raccoonteur.class); LivingEntity foe = dummy(w, at, 3); blow(w, b, foe, 5);
        for (boolean his : new boolean[]{true, false}) {
            check(until(b, foe, 1200, b::hidden) > 0, "he never hides"); Vec3 was = b.keg(true).position(); float life = b.getHealth(); tap(w, b.keg(true), foe); blow(w, b, foe, 20); check(b.hidden() && b.getHealth() == life && b.props(w).size() == 3, "he was caught before the barrels stopped");
            check(until(b, foe, 300, b::choosing) > 0, "the barrels never stop"); check(b.keg(true).position().distanceTo(b.position()) < .5, "he is not in his barrel");
            if (his) { tap(w, b.keg(true), foe); check(b.stunned() && !b.hidden(), "the right barrel did not hold him"); until(b, foe, 200, () -> !b.stunned()); }
            else { Prop no = b.keg(false); foe.setHealth(1000); foe.damageCooldownTime = 0; near(foe, no.position().add(.8, 0, 0)); tap(w, no, foe); check(foe.getHealth() < 1000 && b.hidden(), "a wrong barrel did nothing"); check(until(b, foe, 200, () -> !b.hidden()) > 0 && b.now().id().equals("pop"), "he did not jump out"); }
            check(b.props(w).isEmpty(), "barrels were left");
        }
        check(until(b, foe, 1200, b::hidden) > 0, "he never hides again"); b.stun(60); float whole = b.getHealth(); blow(w, b, foe, 10);
        check(b.stunned() && !b.hidden() && b.props(w).isEmpty() && b.getHealth() < whole, "stunned in his barrel, he can't be hurt"); until(b, foe, 200, () -> !b.stunned());
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.SHELLS::get); return "Raccoonteur" + s;
    }
    private static String moomentum(ServerLevel w, BlockPos at) {
        Moomentum b = start(w, at, HighBosses.MOOMENTUM, Moomentum.class); LivingEntity foe = dummy(w, at, 3); blow(w, b, foe, 5); double[] g = {0};
        for (boolean walks : new boolean[]{false, true}) {
            check(until(b, foe, 1200, () -> b.now().id().equals("hurry")) > 0, "her bell never rings"); foe.setHealth(1000); float[] got = {0}; Vec3 mid = Vec3.atBottomCenterOf(at);
            until(b, foe, 130, () -> { if (walks) { g[0] += .025; near(foe, mid.add(Math.cos(g[0]) * 9, 0, Math.sin(g[0]) * 9)); } got[0] = Math.max(got[0], 1000 - foe.getHealth()); return b.stunned() || !b.now().id().equals("hurry"); });
            check(walks ? got[0] == 0 && b.stunned() : got[0] > 4 && !b.stunned(), (walks ? "walking on" : "standing still") + " cost " + got[0] + ", stunned " + b.stunned()); until(b, foe, 200, () -> !b.stunned());
        }
        check(HighBosses.twilight(12500) && HighBosses.twilight(23500) && !HighBosses.twilight(6000) && !HighBosses.twilight(18000), "she has no watch"); String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.TRAIL::get); return "Moomentum" + s;
    }
    private static String bill(ServerLevel w, BlockPos at) {
        PostBill b = start(w, at, HighBosses.BILL, PostBill.class); LivingEntity foe = dummy(w, at, 8); blow(w, b, foe, 5);
        for (boolean back : new boolean[]{false, true}) {
            near(foe, Vec3.atBottomCenterOf(at).add(0, 0, 8)); check(until(b, foe, 1200, () -> b.now().id().equals("mail")) > 0, "no mail today"); near(foe, b.position().add(b.look().scale(8))); foe.setHealth(1000); float[] got = {0}; float life = b.getHealth();
            until(b, foe, 200, () -> { got[0] = Math.max(got[0], 1000 - foe.getHealth()); if (back) for (Prop p : b.props(w)) if (p.distanceTo(foe) < 4 && p.damageCooldownTime < 500) tap(w, p, foe); return b.stunned() || !b.now().id().equals("mail") && b.props(w).isEmpty(); });
            check(back ? b.stunned() && got[0] == 0 && b.getHealth() < life - 20 : !b.stunned() && got[0] > 5, (back ? "three parcels sent back" : "three parcels taken") + ": he lost " + (life - b.getHealth()) + ", the golem " + got[0] + ", stunned " + b.stunned()); until(b, foe, 200, () -> !b.stunned());
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.SENDER::get); return "Bill" + s;
    }

    private static String knightmare(ServerLevel w, BlockPos at) {
        Knightmare b = start(w, at, HighBosses.KNIGHTMARE, Knightmare.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        for (boolean plays : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("board")) > 0, "he never lays his board"); near(foe, b.position().add(0, 0, 5)); foe.setHealth(1000); float[] got = {0};
            until(b, foe, 170, () -> { if (b.bad(foe.position()) == plays) near(foe, Knightmare.beside(foe.position())); got[0] = Math.max(got[0], 1000 - foe.getHealth()); return b.stunned() || !b.now().id().equals("board"); });
            check(plays ? got[0] == 0 && b.stunned() : got[0] > 5 && !b.stunned(), (plays ? "the safe squares" : "the wrong squares") + " cost " + got[0] + ", stunned " + b.stunned()); until(b, foe, 200, () -> !b.stunned());
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.GAMBIT::get); return "Knightmare" + s;
    }

    private static String dingbat(ServerLevel w, BlockPos at) {
        DingBat b = start(w, at, HighBosses.DINGBAT, DingBat.class); LivingEntity foe = dummy(w, at, 4); blow(w, b, foe, 5); check(b.props(w).size() == DingBat.BELLS, b.props(w).size() + " bells");
        check(until(b, foe, 1500, () -> b.now().id().equals("listen")) > 0, "he never listens"); foe.setHealth(1000); until(b, foe, 150, () -> !b.now().id().equals("listen")); check(!b.stunned() && foe.getHealth() < 970, "four dives took " + (1000 - foe.getHealth()) + ", stunned " + b.stunned());
        for (boolean away : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("listen")) > 0, "he listened only once"); Prop p = b.props(w).getFirst(); Vec3 bell = p.position(); near(foe, away ? bell.add(7, 0, 0) : bell.add(1, 0, 0)); tap(w, p, foe); check(b.props(w).size() == DingBat.BELLS, "a bell broke"); foe.setHealth(1000); float[] got = {0};
            until(b, foe, DingBat.FIRST + DingBat.FALL + 2, () -> { got[0] = Math.max(got[0], 1000 - foe.getHealth()); return b.stunned(); });
            check(b.position().subtract(bell).horizontalDistance() < 1.5, "he dived past the bell, " + b.position().distanceTo(bell)); check(away ? got[0] == 0 && b.stunned() : got[0] > 5 && !b.stunned(), (away ? "away from" : "beside") + " the bell his dive took " + got[0] + ", stunned " + b.stunned()); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE);
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.DINNER::get); return "Ding Bat" + s;
    }

    private static String gustav(ServerLevel w, BlockPos at) {
        Gustav b = start(w, at, HighBosses.GUSTAV, Gustav.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        for (boolean walks : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("eye")) > 0, "he never takes a deep breath"); until(b, foe, 1, () -> false); foe.setHealth(1000); float[] got = {0}; double[] far = {0, 0}; Vec3[] was = {b.calmSpot()};
            until(b, foe, 160, () -> { far[0] = Math.max(far[0], b.calmSpot().distanceTo(was[0])); far[1] = Math.max(far[1], b.calmSpot().distanceTo(b.position())); was[0] = b.calmSpot(); near(foe, walks ? b.calmSpot() : b.position().subtract(b.calmSpot().subtract(b.position()).normalize().scale(6)).add(.1, 0, 0)); got[0] = Math.max(got[0], 1000 - foe.getHealth()); return b.stunned() || !b.now().id().equals("eye"); });
            check(far[0] < .22 && far[1] > 3, "the eye moves " + far[0] + " a tick, up to " + far[1] + " away"); check(walks ? got[0] == 0 && b.stunned() : got[0] > 12 && !b.stunned(), (walks ? "inside" : "outside") + " his eye the storm took " + got[0] + ", stunned " + b.stunned()); until(b, foe, 200, () -> !b.stunned());
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.STORM::get); return "Gustav" + s;
    }

    private static String wrapstar(ServerLevel w, BlockPos at) {
        WrapStar b = start(w, at, HighBosses.WRAPSTAR, WrapStar.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        for (double pace : new double[]{.1, .26}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("encore")) > 0, "no encore"); foe.setHealth(1000); double[] way = {0}; float[] got = {0}; boolean[] down = {false};
            until(b, foe, 165, () -> { if (b.stunned()) return down[0] = true; if (!b.now().id().equals("encore")) return true; if (b.ticksInTest() > WrapStar.THROW) way[0] += pace / 5; near(foe, b.position().add(Math.cos(way[0]) * 5, 0, Math.sin(way[0]) * 5)); got[0] = Math.max(got[0], 1000 - foe.getHealth()); return false; });
            check(down[0] == pace > .2, "at " + pace + " a tick, " + b.turned() + " of the way round, stunned " + down[0]); check(pace > .2 || 1000 - foe.getHealth() > 4, "he pulled for " + (1000 - foe.getHealth())); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE);
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.SONG::get); return "Wrap Star" + s;
    }
    private static String vangecko(ServerLevel w, BlockPos at) {
        VanGecko b = start(w, at, HighBosses.VANGECKO, VanGecko.class); LivingEntity foe = dummy(w, at, 3); blow(w, b, foe, 5); check(b.props(w).size() == 3, b.props(w).size() + " pots");
        float[] took = new float[2]; for (int i = 0; i < 2; i++) {
            int want = (b.colour() + 1 - i) % 3; Prop pot = b.props(w).stream().filter(p -> p.getType() == HighBosses.POTS[want].type().get()).findFirst().orElseThrow(); near(foe, pot.position()); int c = b.colour(); until(b, foe, 4, () -> false); check(b.colour() == c, "he changed his mind in the middle"); near(foe, b.position().add(0, 0, 3)); b.setHealth(b.getMaxHealth()); blow(w, b, foe, 20); took[i] = b.getMaxHealth() - b.getHealth();
        }
        check(Math.abs(took[0] - took[1] * VanGecko.WRONG) < .6, "in the wrong colour a blow took " + took[0] + ", in his " + took[1]); for (int i = 0; i < 8 && !b.stunned(); i++) { b.setHealth(b.getMaxHealth()); blow(w, b, foe, 5); run(b); } check(b.stunned(), "six blows in his colour did not stun him, " + b.right());
        b.setHealth(b.getMaxHealth()); int was = b.colour(); check(until(b, foe, 500, () -> b.colour() != was) > 0, "he stays " + VanGecko.NAMES[was]); tap(w, b.props(w).getFirst(), foe); check(b.props(w).size() == 3, "a pot broke");
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.MASTERSTROKE::get); return "Vincent" + s;
    }
    private static String ursa(ServerLevel w, BlockPos at) {
        Ursa b = start(w, at, HighBosses.URSA, Ursa.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5); near(foe, b.position().add(0, 0, 5));
        for (boolean runs : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("wish")) > 0, "no star falls"); foe.setHealth(1000); boolean[] down = {false}; Vec3 home = foe.position(); int[] most = {0};
            until(b, foe, 165, () -> { if (b.stunned()) return down[0] = true; if (!b.now().id().equals("wish")) return true; most[0] = Math.max(most[0], b.caught());
                // At a player's running pace, straight to the star that lands next.
                Vec3 q = b.next(); if (runs && q != null) { Vec3 d = q.subtract(foe.position()).multiply(1, 0, 1); if (d.length() > .3) near(foe, foe.position().add(d.normalize().scale(Math.min(.26, d.length())))); } return false; });
            check(down[0] == runs, (runs ? "running, " : "standing still, ") + most[0] + " stars caught, stunned " + down[0]); check(runs || 1000 - foe.getHealth() > 3, "missed stars took " + (1000 - foe.getHealth())); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE);
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.WISH::get); return "Ursa" + s;
    }

    private static String paige(ServerLevel w, BlockPos at) {
        PaigeTurner b = start(w, at, HighBosses.PAIGE, PaigeTurner.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5); near(foe, b.position().add(0, 0, 5));
        for (boolean runs : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("read")) > 0, "she does not read"); foe.setHealth(1000); boolean[] down = {false}; int[] pages = {0};
            until(b, foe, 240, () -> { if (b.stunned()) return down[0] = true; if (!b.now().id().equals("read")) return true; pages[0] = Math.max(pages[0], b.props(w).size()); Vec3 q = b.gap(foe.position());
                if (runs && q != null) { Vec3 d = q.subtract(foe.position()).multiply(1, 0, 1); if (d.length() > .2) near(foe, foe.position().add(d.normalize().scale(Math.min(.26, d.length())))); } return false; });
            check(down[0] == runs && pages[0] == 2 * PaigeTurner.STRIPS, (runs ? "running, " : "standing still, ") + "stunned " + down[0] + ", " + pages[0] + " strips"); check(runs || 1000 - foe.getHealth() > 4, "three pages took " + (1000 - foe.getHealth())); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE); check(b.props(w).isEmpty(), "a page was left standing");
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.TWIST::get); return "Paige" + s;
    }
    private static String mary(ServerLevel w, BlockPos at) {
        MaryONette b = start(w, at, HighBosses.MARY, MaryONette.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        // 0 knows the dance, 1 does every step at once, 2 does none of them and wanders about.
        for (int how = 2; how >= 0; how--) {
            check(until(b, foe, 1500, () -> b.now().id().equals("lesson")) > 0, "no lesson"); near(foe, b.position().add(0, 0, 5)); foe.setHealth(1000); boolean[] down = {false}; int kind = how; double y = foe.getY();
            until(b, foe, 350, () -> {
                if (b.stunned()) return down[0] = true; if (!b.now().id().equals("lesson")) return true; var o = b.order(); boolean all = o != null && kind == 1, mine = o != null && kind == 0;
                foe.setShiftKeyDown(all || mine && o == MaryONette.Order.SNEAK); foe.setXRot(all || mine && o == MaryONette.Order.LOOK ? -80 : 0); boolean up = all || mine && o == MaryONette.Order.JUMP;
                near(foe, new Vec3(foe.getX() + (mine && o == MaryONette.Order.STAND ? 0 : foe.tickCount / 12 % 2 == 0 ? .15 : -.15), up ? y + .8 : y, foe.getZ())); foe.setOnGround(!up); return false; });
            foe.setShiftKeyDown(false); foe.setXRot(0); foe.setOnGround(true); near(foe, new Vec3(foe.getX(), y, foe.getZ()));
            if (how == 0) check(down[0] && foe.getHealth() == 1000, "a good pupil: stunned " + down[0] + ", lost " + (1000 - foe.getHealth())); else check(!down[0] && foe.getHealth() < 1000, "pupil " + how + ": stunned " + down[0] + ", lost " + (1000 - foe.getHealth())); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE);
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.MAGIC::get); return "Mary" + s;
    }
    private static String hare(ServerLevel w, BlockPos at) {
        HareApparent b = start(w, at, HighBosses.HARE, HareApparent.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        for (boolean hits : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("moon")) > 0, "no moon"); near(foe, b.position().add(0, 0, 4)); foe.setHealth(1000); boolean[] down = {false}; int[] n = {0}; double[] low = {99};
            until(b, foe, 230, () -> { if (b.stunned()) return down[0] = true; if (!b.now().id().equals("moon")) return true; Prop moon = b.moon(); if (moon == null) return false; n[0]++; if (n[0] > 30 && n[0] < 170) { low[0] = Math.min(low[0], moon.getY() - at.getY()); if (hits && n[0] % 25 == 0) tap(w, moon, foe); } return false; });
            check(down[0] == hits, (hits ? "three hits, " : "no hits, ") + "stunned " + down[0]); check(foe.hasEffect(net.minecraft.world.effect.MobEffects.JUMP_BOOST) || hits, "nobody got lighter"); check(hits || 1000 - foe.getHealth() > 2, "the moon took " + (1000 - foe.getHealth()));
            // Head 1.6 up, arms 3 long, and a jump of 3.3 blocks at least: the moon has to hang lower than that.
            check(low[0] > 3.5 && low[0] < 6, "the moon hangs " + low[0] + " up"); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE); check(b.props(w).isEmpty(), "a moon was left");
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.BOUNCE::get); return "Hare" + s;
    }

    private static String wax(ServerLevel w, BlockPos at) {
        WaxLyrical b = start(w, at, HighBosses.WAXY, WaxLyrical.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        // 0 lights nothing, 1 lights all four as fast as somebody can run, 2 lights one and stands before it.
        for (int how = 0; how < 3; how++) {
            check(until(b, foe, 1500, () -> b.now().id().equals("vigil")) > 0, "no vigil"); near(foe, b.position().add(0, 0, 3)); foe.setHealth(1000); boolean[] down = {false}; int[] n = {0, 0, 0}; int kind = how; Vec3 mid = b.position();
            until(b, foe, 340, () -> {
                if (b.stunned()) return down[0] = true; if (!b.now().id().equals("vigil")) return true; if (++n[0] < 20) return false;
                if (kind == 1 && n[0] % 30 == 0) for (int i = 0; i < 4; i++) if (!b.lit(i)) { near(foe, b.candle(i).position().add(.8, 0, 0)); tap(w, b.candle(i), foe); break; }
                if (kind == 2) { for (int i = 0; i < 4; i++) if (n[0] == 20 + i || !b.lit(i) && n[1] == 0 && n[0] > 24) { if (n[0] > 24) { n[2]++; n[1] = 1; } else if (i == 0) tap(w, b.candle(0), foe); } if (b.lit(0)) near(foe, mid.lerp(b.candle(0).position(), .5)); }
                return false; });
            if (kind == 1) check(down[0], "four candles and no stun after " + n[0]); else check(!down[0] && 1000 - foe.getHealth() > 1, "vigil " + kind + ": stunned " + down[0] + ", lost " + (1000 - foe.getHealth()));
            until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE); check(b.props(w).isEmpty(), "candles were left");
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.DAWN::get); return "Wax" + s;
    }
    private static String statue(ServerLevel w, BlockPos at) {
        StatueOfLimitations b = start(w, at, HighBosses.STATUE, StatueOfLimitations.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        // Blows struck before the seal: with none there is nothing to stamp, with three not enough, with eight it pays.
        for (int blows : new int[]{0, 3, 8}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("trial")) > 0, "no trial"); near(foe, b.position().add(0, 0, 4)); foe.setHealth(1000); b.setHealth(b.getMaxHealth()); boolean[] down = {false}; int[] n = {0}; float[] file = {0, 0};
            until(b, foe, 260, () -> {
                if (b.stunned()) return down[0] = true; if (!b.now().id().equals("trial")) return true; n[0]++; if (b.seal() == null) return false; check(b.seal().position().distanceTo(b.position()) > 5, "the seal is at his feet");
                if (n[0] % 12 == 0 && n[0] / 12 - 2 < blows) blow(w, b, foe, 2); file[0] = Math.max(file[0], b.file()); file[1] = b.getHealth(); if (n[0] == 150) tap(w, b.seal(), foe); return false; });
            check(down[0] == blows >= 5, blows + " blows: stunned " + down[0]); if (down[0]) check(file[1] - b.getHealth() > file[0], "a file of " + file[0] + " took " + (file[1] - b.getHealth())); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE); check(b.props(w).isEmpty(), "a seal was left");
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.ADJOURN::get); return "Statue" + s;
    }
    private static String buffoon(ServerLevel w, BlockPos at) {
        HotAirBuffoon b = start(w, at, HighBosses.BUFFOON, HotAirBuffoon.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        for (boolean nails : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("aloft")) > 0, "never took off"); near(foe, b.position()); foe.setHealth(1000); boolean[] down = {false}; int[] n = {0}; double[] top = {0, 0}; Vec3[] was = {null};
            until(b, foe, 300, () -> {
                if (b.stunned()) return down[0] = true; if (!b.now().id().equals("aloft")) return true; n[0]++; top[0] = Math.max(top[0], b.getY() - at.getY()); Prop a = b.anchor(); if (a == null) return false; if (was[0] != null) top[1] = Math.max(top[1], a.position().subtract(was[0]).horizontalDistance()); was[0] = a.position();
                if (nails && n[0] > 40 && n[0] % 24 == 0) tap(w, a, foe); return false; });
            check(down[0] == nails, "nailed " + nails + ", stunned " + down[0]); check(top[0] > 8, "only " + top[0] + " up"); check(top[1] < .2, "the anchor goes " + top[1] + " a tick"); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE); for (int i = 0; i < 60 && b.isNoGravity(); i++) run(b);
            check(!b.isNoGravity() && b.getY() - at.getY() < 1.5, "still " + (b.getY() - at.getY()) + " up"); check(nails || 1000 - foe.getHealth() > 2, "the ballast took " + (1000 - foe.getHealth())); check(b.props(w).isEmpty(), "an anchor was left");
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.RISE::get); return "Buffoon" + s;
    }
    private static String schemer(ServerLevel w, BlockPos at) {
        PyramidSchemer b = start(w, at, HighBosses.SCHEMER, PyramidSchemer.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        // Nobody knocks them over, then the biggest first at a running player's pace.
        for (boolean knocks : new boolean[]{false, true}) {
            check(until(b, foe, 1500, () -> b.now().id().equals("pitch")) > 0, "no pitch"); near(foe, b.position().add(0, 0, 3)); foe.setHealth(1000); boolean[] down = {false}; int[] n = {0, 0}; Vec3[] was = {foe.position()};
            until(b, foe, 350, () -> {
                if (b.stunned()) return down[0] = true; if (!b.now().id().equals("pitch")) return true; if (++n[0] < 24) return false; int big = -1; for (int i = 0; i < PyramidSchemer.RECRUITS; i++) if (b.recruit(i) != null) { n[1] = Math.max(n[1], b.steps(i)); if (big < 0 || b.steps(i) > b.steps(big)) big = i; }
                if (!knocks || big < 0) return false; Vec3 d = b.recruit(big).position().subtract(was[0]); if (d.length() > 1.8) { was[0] = was[0].add(d.normalize().scale(.24)); near(foe, was[0]); } else tap(w, b.recruit(big), foe); return false; });
            check(down[0] == knocks, "knocked over " + knocks + ", stunned " + down[0] + " after " + n[0]); check(knocks || n[1] == 4 && 1000 - foe.getHealth() > 1, "they grew to " + n[1] + " and took " + (1000 - foe.getHealth())); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE); check(b.props(w).isEmpty(), "a recruit was left");
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.INCOME::get); return "Schemer" + s;
    }
    private static String supreme(ServerLevel w, BlockPos at) {
        RainSupreme b = start(w, at, HighBosses.SUPREME, RainSupreme.class); LivingEntity foe = dummy(w, at, 5); blow(w, b, foe, 5);
        // 0 stands in the middle of nowhere, 1 waits at every rod and runs, 2 does so with four rods.
        for (int how = 0; how < 3; how++) {
            b.setHealth(b.getMaxHealth() * (how == 2 ? .4f : 1)); check(until(b, foe, 1500, () -> b.now().id().equals("reign")) > 0, "no reign"); near(foe, b.position().add(0, 0, 3)); foe.setHealth(1000); boolean[] down = {false}; int[] n = {0, 0}; Vec3[] was = {foe.position()}; int kind = how; float[] lost = {0};
            until(b, foe, 400, () -> {
                if (b.stunned()) return down[0] = true; if (!b.now().id().equals("reign")) return true; if (++n[0] < 24) return false; n[1] = Math.max(n[1], b.rods()); lost[0] = Math.max(lost[0], 1000 - foe.getHealth()); int to = -1; for (int i = 0; i < b.rods(); i++) if (!b.lit(i) && (to < 0 || b.rod(i).position().distanceTo(was[0]) < b.rod(to).position().distanceTo(was[0]))) to = i;
                if (kind == 0 || to < 0) return false; Vec3 d = b.rod(to).position().subtract(was[0]); double far = d.length(); if (b.falling() ? far < 4 : far > 1) { was[0] = was[0].add(d.normalize().scale(b.falling() ? -.24 : .24)); near(foe, was[0]); } return false; });
            check(down[0] == (kind > 0), "reign " + kind + ": stunned " + down[0] + " after " + n[0]); if (kind > 0) check(n[1] == kind + 2, n[1] + " rods"); else check(lost[0] > 2, "the clouds took " + lost[0]); until(b, foe, 200, () -> !b.stunned() && b.now() == Boss.NONE); check(b.props(w).isEmpty(), "a rod was left");
        }
        String s = spar(w, b, foe, 2400); slay(w, at, b, foe, HighBosses.REIGN::get); return "Supreme" + s;
    }
    private static void near(float got, double want, String what, double off) { check(Math.abs(got - want) < off, what + ": " + got + " instead of " + want); }
    private static void near(float got, double want, String what) { check(Math.abs(got - want) < .05, what + ": " + got + " instead of " + want); }
    /** What each of the first eleven sets does, without the armour's own protection. */
    private static String sets(ServerLevel w, BlockPos at) {
        ServerPlayer p = eternia.dev.Mock.join(w, "tailor", at.getX(), at.getY(), at.getZ()); var foe = net.minecraft.world.entity.EntityTypes.HUSK.create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary((net.minecraft.world.entity.Mob) foe); foe.setNoAi(true); foe.snapTo(p.getX() + 2, p.getY(), p.getZ()); w.addFreshEntity(foe);
        try {
            var hand = w.damageSources().mobAttack(foe); float most = p.getMaxHealth();
            near(HighArmour.BURY.hurt(p, w, hand, 10), 10, "no grave yet"); for (int i = 0; i < 5; i++) HighArmour.BURY.beat(p, w, foe); for (int i = 0; i < 4; i++) near(HighArmour.BURY.hurt(p, w, hand, 10), i < 3 ? 5 : 10, "buried blow " + i);
            p.setLastHurtByMob(null); near(HighArmour.COPY.hit(p, w, foe, 10, true), 10, "a stranger"); p.setLastHurtByMob(foe); near(HighArmour.COPY.hit(p, w, foe, 10, true), 12, "the last striker"); near(HighArmour.COPY.hit(p, w, foe, 10, false), 10, "a rushed hit");
            near(HighArmour.SAFE.hurt(p, w, hand, most * 2), most * .3, "the safe"); near(HighArmour.SAFE.hurt(p, w, hand, 1), 1, "a small blow on the safe");
            near(HighArmour.COURT.hit(p, w, foe, 10, true), 10.5, "one foe near the crown"); p.setOnGround(true); near(HighArmour.DRUM.hit(p, w, foe, 10, true), 10, "the drum on the ground"); p.setOnGround(false); near(HighArmour.DRUM.hit(p, w, foe, 10, true), 12, "the drum in the air"); p.setOnGround(true);
            near(HighArmour.HEIGHT.hit(p, w, foe, 10, true), 10 * (1 + .01 * Math.clamp((p.getBlockY() - w.getSeaLevel()) / 10, 0, 20)), "the comb at " + p.getBlockY());
            p.removeAllEffects(); p.setAbsorptionAmount(0); for (int i = 0; i < 19; i++) HighArmour.CLOUD.worn(p, w); near(p.getAbsorptionAmount(), 0, "the cloud too early"); for (int i = 0; i < 2; i++) HighArmour.CLOUD.worn(p, w); near(p.getAbsorptionAmount(), 6, "the cloud"); p.removeAllEffects(); p.setAbsorptionAmount(0);
            foe.setTarget(p); HighArmour.QUIET.worn(p, w); check(foe.getTarget() == p, "a foe beside you forgot you"); foe.snapTo(p.getX() + 12, p.getY(), p.getZ()); HighArmour.QUIET.worn(p, w); check(foe.getTarget() == null, "a foe 12 blocks away still knows you");
            p.setSprinting(true); for (int i = 0; i < 5; i++) HighArmour.DASH.worn(p, w); check(!p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "fast too early"); HighArmour.DASH.worn(p, w); check(p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "not fast after 3 seconds"); p.setSprinting(false);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200)); HighArmour.POST.worn(p, w); check(!p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "the poison was delivered");
            p.setHealth(most); near(HighArmour.LATER.hurt(p, w, hand, 8), 4, "half now"); for (int i = 0; i < 12; i++) HighArmour.LATER.worn(p, w); near(p.getHealth(), most - 4, "half later"); p.setHealth(2); HighArmour.LATER.hurt(p, w, hand, 40); for (int i = 0; i < 20; i++) HighArmour.LATER.worn(p, w); near(p.getHealth(), 1, "the half that can't kill"); p.setHealth(most);
            near(HighArmour.TAIL.hurt(p, w, hand, 2), 2, "a scratch on the tail"); near(HighArmour.TAIL.hurt(p, w, hand, 9), 0, "the tail"); near(HighArmour.TAIL.hurt(p, w, hand, 9), 9, "no tail left"); foe.snapTo(p.getX() + 2, p.getY(), p.getZ()); for (int i = 1; i <= 4; i++) near(HighArmour.STARS.hit(p, w, foe, 10, true), i == 4 ? 16 : 10, "hit " + i + " under the stars");
            p.setHealth(most); for (int i = 0; i < 12; i++) HighArmour.BOOKMARK.worn(p, w); p.setHealth(most * .35f); near(HighArmour.BOOKMARK.hurt(p, w, hand, most * .2f), most * .2, "the blow itself"); near(p.getHealth(), most, "the bookmark"); p.setHealth(most * .35f); HighArmour.BOOKMARK.hurt(p, w, hand, most * .2f); near(p.getHealth(), most * .35, "the bookmark twice"); p.setHealth(most);
            foe.setDeltaMovement(Vec3.ZERO); HighArmour.YANK.hurt(p, w, hand, 5); check(foe.getDeltaMovement().y > .8, "nobody was yanked"); foe.setDeltaMovement(Vec3.ZERO); HighArmour.YANK.hurt(p, w, hand, 5); check(foe.getDeltaMovement().y == 0, "yanked twice"); int lucky = 0; for (int i = 0; i < 2000; i++) { float hit = HighArmour.LUCKY.hit(p, w, foe, 10, true); if (hit > 15.9f) lucky++; else near(hit, 10, "no luck"); } check(lucky > 220 && lucky < 380, lucky + " lucky hits of 2000");
            foe.clearFire(); near(HighArmour.MELT.hurt(p, w, w.damageSources().onFire(), 10), 2, "fire on the candle"); near(HighArmour.MELT.hurt(p, w, hand, 10), 10, "a blow on the candle"); check(foe.isOnFire(), "whoever hit the candle did not burn"); foe.clearFire();
            for (int i = 1; i <= 12; i++) near(HighArmour.DISMISS.hurt(p, w, hand, 10), i % 6 == 0 ? 0 : 10, "blow " + i + " in court");
            near(HighArmour.FLOAT.hurt(p, w, w.damageSources().fall(), 20), 0, "the balloon's fall"); p.setHealth(most); near(HighArmour.FLOAT.hit(p, w, foe, 10, true), 11.5, "the balloon, full"); p.setHealth(most * .4f); near(HighArmour.FLOAT.hit(p, w, foe, 10, true), 10, "the balloon, half empty"); p.setHealth(most);
            foe.snapTo(p.getX() + 2, p.getY(), p.getZ()); int around = Math.min(6, HighGear.foes(p, p.position(), 8).size()); check(around > 0, "nobody to pay"); near(HighArmour.FOUNDER.hurt(p, w, hand, 10), 10 * (1 - .04 * around), "the founder"); near(HighArmour.FOUNDER.hurt(p, w, w.damageSources().fall(), 10), 10, "the founder's fall");
            p.tickCount += 200; near(HighArmour.CROWNED.hit(p, w, foe, 10, true), 12.5, "the king"); HighArmour.CROWNED.hurt(p, w, hand, 1); near(HighArmour.CROWNED.hit(p, w, foe, 10, true), 10, "a king somebody touched"); p.tickCount += 121; near(HighArmour.CROWNED.hit(p, w, foe, 10, true), 12.5, "the king again");
            return "22 sets";
        } finally { foe.discard(); eternia.dev.Mock.leave(p); }
    }

    private static String gear(ServerLevel w, BlockPos at) {
        for (BossSpec b : List.of(HighBosses.PALLBEARER, HighBosses.COPYCAT, HighBosses.DEADBOLT, HighBosses.COO, HighBosses.KETTLEDRUM, HighBosses.WEATHERCOCK, HighBosses.CURFEW, HighBosses.CUMULONIMBAA, HighBosses.RACCOONTEUR, HighBosses.MOOMENTUM, HighBosses.BILL, HighBosses.KNIGHTMARE, HighBosses.DINGBAT, HighBosses.GUSTAV, HighBosses.WRAPSTAR, HighBosses.VANGECKO, HighBosses.URSA, HighBosses.PAIGE, HighBosses.MARY, HighBosses.HARE, HighBosses.WAXY, HighBosses.STATUE, HighBosses.BUFFOON, HighBosses.SCHEMER, HighBosses.SUPREME)) for (var i : b.items) {
            var id = BuiltInRegistries.ITEM.getKey(i.get()); check(HighTest.class.getResource("/assets/eternia/items/" + id.getPath() + ".json") != null, "no picture for " + id);
        }
        ServerPlayer p = Mock.join(w, "high", at.getX() + .5, at.getY(), at.getZ() + .5);
        try {
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); p.setHealth(200); var dodge = BuiltInRegistries.ATTRIBUTE.get(Identifier.fromNamespaceAndPath("eternia", "dodge")); if (dodge.isPresent() && p.getAttribute(dodge.get()) != null) p.getAttribute(dodge.get()).setBaseValue(0);
            LivingEntity foe = dummy(w, at, 2); var blow = w.damageSources().mobAttack(foe);
            use(p, HighBosses.COURT.get()); p.damageCooldownTime = 0; p.hurtServer(w, blow, 10); check(p.getHealth() == 200 && HighGear.pigeons(p) == 2, "a pigeon let a blow through: " + p.getHealth());
            for (int i = 0; i < 2; i++) { p.damageCooldownTime = 0; p.hurtServer(w, blow, 10); }
            p.damageCooldownTime = 0; p.hurtServer(w, blow, 10); float lost = 200 - p.getHealth(); check(lost > 2, "the fourth blow took " + lost);
            use(p, HighBosses.GRAVE_CONCERN.get()); check(Math.abs(200 - p.getHealth() - lost / 2) < .6, "Grave Concern left " + p.getHealth() + " after a loss of " + lost);
            use(p, HighBosses.MIRROR.get()); float his = foe.getHealth(); foe.damageCooldownTime = 0; p.damageCooldownTime = 0; p.hurtServer(w, blow, 10); check(foe.getHealth() < his, "Hindsight sent nothing back");
            LivingEntity husk = EntityTypes.HUSK.create(w, EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary((net.minecraft.world.entity.Mob) husk); ((Mob) husk).setNoAi(true); husk.snapTo(at.getX() + 3.5, at.getY(), at.getZ() + .5); w.addFreshEntity(husk);
            use(p, HighBosses.LOCKDOWN.get()); check(husk.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "Lockdown let a husk go"); use(p, HighBosses.METRONOME.get());
            use(p, HighBosses.STORY.get()); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; husk.hurtServer(w, w.damageSources().playerAttack(p), 4); float rude = husk.getMaxHealth() - husk.getHealth(); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; husk.hurtServer(w, w.damageSources().playerAttack(p), 4); float plain = husk.getMaxHealth() - husk.getHealth(); check(rude > plain * 1.3, "waking a husk did " + rude + ", hitting it awake " + plain);
            p.setYRot(0); husk.setDeltaMovement(Vec3.ZERO); use(p, HighBosses.CHANGE.get()); check(husk.getDeltaMovement().z > .5, "Wind of Change left a husk standing"); use(p, HighBosses.NINE.get()); check(p.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION), "Cloud Nine gave nothing"); use(p, HighBosses.SENDER.get());
            var arrow = EntityTypes.ARROW.create(w, EntitySpawnReason.COMMAND); arrow.setOwner(husk); arrow.setPos(p.getX() + 1, p.getY() + 1, p.getZ()); arrow.setDeltaMovement(-1, 0, 0); var hit = new net.neoforged.neoforge.event.entity.ProjectileImpactEvent(arrow, new net.minecraft.world.phys.EntityHitResult(p)); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(hit); check(hit.isCanceled() && arrow.getOwner() == p, "an arrow was delivered");
            for (boolean moves : new boolean[]{false, true}) {
                Vec3 from = Vec3.atBottomCenterOf(at).add(-4, 0, 4); p.teleportTo(from.x, from.y, from.z); near(husk, from.add(moves ? 3 : 0, 0, .6)); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; husk.setDeltaMovement(Vec3.ZERO); if (moves) HighGear.blaze(p, w, ItemStack.EMPTY); else use(p, HighBosses.TRAIL.get());
                for (int i = 0; i < 8; i++) { if (moves) p.teleportTo(from.x + i, from.y, from.z); p.setOnGround(true); HighGear.stride(p); }
                check(HighGear.trail(w) == (moves ? 4 : 1), (moves ? "a run" : "standing still") + " left " + HighGear.trail(w) + " blasts"); HighGear.boom(w); check(husk.getHealth() < husk.getMaxHealth(), "nothing blew up under the husk"); check(p.getHealth() >= 1 && HighGear.trail(w) == 0, "blasts were left");
            }
            p.setYRot(0); p.setXRot(0); Vec3 stood = p.position(); near(husk, stood.add(0, 0, 10)); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; use(p, HighBosses.GAMBIT.get()); check(p.position().distanceTo(stood) > 8 && husk.getHealth() < husk.getMaxHealth(), "Knight's Gambit went " + p.position().distanceTo(stood) + " blocks and left the husk " + husk.getHealth());
            for (float mine : new float[]{200, 60}) { p.setHealth(mine); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; HighGear.underdog(p, w, husk, true); check(husk.getHealth() < husk.getMaxHealth() == mine < 100, "Pawn's Revenge with " + mine + " health left the husk " + husk.getHealth()); }
            p.snapTo(stood); near(husk, stood.add(0, 0, 11)); husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; use(p, HighBosses.DINNER.get()); HighGear.gong(w); check(husk.getHealth() < husk.getMaxHealth(), "Dinner Bell hurt nobody");
            for (boolean low : new boolean[]{false, true}) { p.setShiftKeyDown(low); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; HighGear.quiet(p, w, husk, true); check(husk.getHealth() < husk.getMaxHealth() == low, "Bat Out of Bell, sneaking " + low + ", left the husk " + husk.getHealth()); } p.setShiftKeyDown(false);
            near(husk, stood.add(0, 0, 4)); for (boolean bites : new boolean[]{false, true}) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.spin(p, w, bites ? 20 : 4); check(husk.getHealth() < 200 == bites && husk.getDeltaMovement().horizontalDistance() > .3, "Eye of the Storm left the husk " + husk.getHealth() + ", moving " + husk.getDeltaMovement()); }
            for (boolean up : new boolean[]{false, true}) { husk.setDeltaMovement(Vec3.ZERO); husk.setOnGround(!up); husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.seat(p, w, husk, true); check(husk.getHealth() < 200 == up && husk.getDeltaMovement().y > .3, "The Chairman, foe in the air " + up + ", left the husk " + husk.getHealth()); } husk.setOnGround(true); husk.setDeltaMovement(Vec3.ZERO);
            var coin = new net.minecraft.world.entity.item.ItemEntity(w, p.getX() + 8, p.getY(), p.getZ(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)); coin.setNoPickUpDelay(); w.addFreshEntity(coin); coin.setDeltaMovement(Vec3.ZERO); HighGear.gather(p, w); check(coin.getDeltaMovement().x < -.3, "the coat left a diamond lying there: " + coin.getDeltaMovement()); coin.discard();
            p.removeAllEffects(); HighGear.rush(p, w, husk, false); check(!p.hasEffect(net.minecraft.world.effect.MobEffects.HASTE), "a rushed swing was enough for Rush Hour"); HighGear.rush(p, w, husk, true); check(p.hasEffect(net.minecraft.world.effect.MobEffects.SPEED) && p.hasEffect(net.minecraft.world.effect.MobEffects.HASTE), "Rush Hour gave nothing");
            p.snapTo(stood); p.setYRot(0); p.setXRot(0); near(husk, stood.add(0, 0, 4)); husk.removeAllEffects(); husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.SONG.get()); check(husk.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS) && husk.getHealth() == 200, "One More Song holds nobody"); HighGear.due(w); check(husk.getHealth() < 200, "One More Song hurt nobody");
            for (int i = 0; i < 3; i++) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.drop(p, w, husk, true); check(husk.getHealth() < 200 == i > 1, "Mic Drop, hit " + i + ", left " + husk.getHealth()); } for (int i = 0; i < 3; i++) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.coat(p, w, husk, true); check(husk.getHealth() < 200 == i > 1, "Brush with Death, coat " + i + ", left " + husk.getHealth()); }
            husk.removeAllEffects(); for (int i = 0; i < 3; i++) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.paint(p, w, ItemStack.EMPTY); check(husk.getHealth() < 200, "Masterstroke " + i + " missed"); } check(husk.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS) && husk.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "the paint does nothing");
            husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.maul(p, w, husk, true); float bite = 200 - husk.getHealth(); check(bite > 2 && bite <= 8.1, "Bear Necessities took " + bite); husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.WISH.get()); HighGear.due(w); check(husk.getHealth() < 200, "no star fell on the husk");
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200)); HighGear.thinner(p, w, ItemStack.EMPTY); check(!p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "Paint Thinner left the poison");
            LivingEntity two = EntityTypes.HUSK.create(w, EntitySpawnReason.COMMAND); eternia.progress.Awakened.ordinary((net.minecraft.world.entity.Mob) two); ((Mob) two).setNoAi(true); near(two, stood.add(2, 0, 4)); w.addFreshEntity(two); husk.setDeltaMovement(Vec3.ZERO); husk.removeAllEffects();
            husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.TWIST.get()); check(husk.getHealth() < 200 && ((Mob) husk).getTarget() == two && ((Mob) two).getTarget() == husk, "Plot Twist surprised nobody"); HighGear.due(w); two.setHealth(two.getMaxHealth());
            husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.paper(p, w, husk, true); check(husk.getHealth() == 200, "the cut hurt at once"); HighGear.due(w); near(200 - husk.getHealth(), HighBosses.PAIGE.gear(6), "the paper cut"); check(HighGear.spoil(p, w, ItemStack.EMPTY) && husk.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "nothing was spoiled");
            husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.MAGIC.get()); check(husk.getDeltaMovement().y > .8 && husk.getHealth() == 200, "nobody jumped"); HighGear.due(w); check(husk.getHealth() < 200, "nobody landed");
            two.setHealth(two.getMaxHealth()); two.damageCooldownTime = 0; HighGear.tie(p, w, husk, true); check(two.getHealth() < two.getMaxHealth(), "String Theory pulled nobody"); two.discard(); HighGear.strings(p, w, ItemStack.EMPTY); check(p.hasEffect(net.minecraft.world.effect.MobEffects.JUMP_BOOST), "no strings");
            near(husk, stood.add(0, 0, 2)); husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.BOUNCE.get()); HighGear.thud(p, w); check(husk.getHealth() < 200, "the landing hurt nobody"); husk.removeAllEffects();
            for (boolean stuck : new boolean[]{false, true}) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.mash(p, w, husk, true); check(husk.getHealth() < 200 == stuck, "Mochi Masher, stuck " + stuck + ", left " + husk.getHealth()); }
            near(husk, stood.add(0, 0, 3)); husk.removeAllEffects(); husk.clearFire(); husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.DAWN.get()); HighGear.due(w); near(200 - husk.getHealth(), 8 * HighBosses.WAXY.gear(4), "Enlightenment");
            for (boolean burns : new boolean[]{false, true}) { if (!burns) husk.clearFire(); husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.snuff(p, w, husk, true); check(husk.getHealth() < 200 == burns && husk.isOnFire() != burns, "Snuff Said, burning " + burns + ", left " + husk.getHealth()); }
            husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.ADJOURN.get()); check(husk.getHealth() < 200 && husk.getEffect(net.minecraft.world.effect.MobEffects.SLOWNESS).getAmplifier() == 9, "the court let a husk go"); husk.removeAllEffects();
            for (int i = 1; i <= 4; i++) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.verdict(p, w, husk, true); check(husk.getHealth() < 200 == (i == 4), "Case Closed, swing " + i + ", left " + husk.getHealth()); }
            p.setHealth(100); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 200)); check(HighGear.bail(p, w, ItemStack.EMPTY) && !p.hasEffect(net.minecraft.world.effect.MobEffects.WITHER) && p.getHealth() >= 108, "no bail: " + p.getHealth());
            for (int i = 0; i < 2; i++) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.nail(p, w, husk, true); check(husk.getHealth() < 200 == (i == 0), "Anchors Away, swing " + i + ", left " + husk.getHealth()); } check(HighGear.party(p, w, ItemStack.EMPTY) && husk.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "nobody came to the party"); husk.removeAllEffects();
            husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.RISE.get()); check(husk.getHealth() < 200 && p.getDeltaMovement().y > 1.5, "you stayed down: " + p.getDeltaMovement());
            p.snapTo(stood); near(husk, stood.add(0, 0, 3)); husk.removeAllEffects(); husk.setHealth(200); husk.damageCooldownTime = 0; p.setHealth(50); use(p, HighBosses.INCOME.get()); HighGear.due(w); near(200 - husk.getHealth(), 10 * (int) HighBosses.SCHEMER.gear(2), "Passive Income", 2); check(p.getHealth() >= 60, "nobody paid: " + p.getHealth());
            p.removeAllEffects(); HighGear.takeover(p, w, husk, true); check(husk.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) && p.hasEffect(net.minecraft.world.effect.MobEffects.STRENGTH), "no takeover"); p.removeAllEffects(); husk.removeAllEffects();
            husk.setHealth(200); husk.damageCooldownTime = 0; use(p, HighBosses.REIGN.get()); HighGear.due(w); check(husk.getHealth() < 200 - 6 * HighBosses.SUPREME.gear(6), "it rained " + (200 - husk.getHealth()));
            for (int i = 0; i < 2; i++) { husk.setHealth(200); husk.damageCooldownTime = 0; HighGear.bolt(p, w, husk, true); check(husk.getHealth() < 200 == (i == 0 || w.isRainingAt(p.blockPosition().above())), "Bolt from the Blue, swing " + i + ", left " + husk.getHealth()); }
            husk.setDeltaMovement(Vec3.ZERO); husk.setHealth(200); husk.damageCooldownTime = 0; check(HighGear.flush(p, w, ItemStack.EMPTY) && husk.getHealth() < 200 && husk.getDeltaMovement().z > .8, "Royal Flush: " + husk.getDeltaMovement());
            return "84 items";
        } finally { Mock.leave(p); }
    }
    private static void use(ServerPlayer p, net.minecraft.world.item.Item i) { var s = new ItemStack(i); p.setItemInHand(InteractionHand.MAIN_HAND, s); check(s.use(p.level(), p, InteractionHand.MAIN_HAND).consumesAction(), i + " did nothing"); }
}
