package eternia.creature;

import eternia.dev.Mock;
import eternia.model.Assets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test: the howl, the hunt, the theft, the escape and, above all, that a stolen item always comes back. CI requires "dust jackals OK". */
public final class JackalTest {
    private JackalTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static final int R = 14;   // walled in: past the loaded chunks nothing would tick them

    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(250); ServerPlayer p = null;
        w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 1);
        floor(w, at, Blocks.SMOOTH_STONE); clear(w, at);
        try { p = Mock.join(w, "robbed", at.getX() + .5, at.getY(), at.getZ() + .5); return run(w, at, p); }
        catch (Exception e) { eternia.dev.Smoke.LOG.error("dust jackals", e); return "dust jackals FAILED: " + e; }
        finally { clear(w, at); if (p != null) Mock.leave(p); floor(w, at, Blocks.AIR); }
    }
    private static void floor(ServerLevel w, BlockPos at, Block b) {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -1; y < 4; y++)
            if (y < 0 || Math.abs(x) == R || Math.abs(z) == R) w.setBlock(at.offset(x, y, z), b.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
    private static List<DustJackal> all(ServerLevel w, BlockPos at) { return w.getEntitiesOfClass(DustJackal.class, new AABB(at).inflate(R + 20), Entity::isAlive); }
    private static void clear(ServerLevel w, BlockPos at) { for (var e : w.getEntities((Entity) null, new AABB(at).inflate(R + 20), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard(); }
    private static DustJackal spawn(ServerLevel w, BlockPos at, double x, double z) {
        var j = (DustJackal) Creatures.BEASTS.get("dust_jackal").get().create(w, EntitySpawnReason.COMMAND);
        j.snapTo(at.getX() + .5 + x, at.getY(), at.getZ() + .5 + z, 0, 0); w.addFreshEntity(j); return j;
    }
    private static void step(ServerLevel w, BlockPos at) { for (var j : all(w, at)) { j.tickCount++; j.tick(); } }
    private static void ready(ServerPlayer p) { p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; p.setInvulnerableTime(0); p.removeAllEffects(); }
    private static int count(ServerPlayer p, net.minecraft.world.item.Item i) { int n = 0; for (var s : p.getInventory().getNonEquipmentItems()) if (s.is(i)) n += s.getCount(); return n; }

    private static String run(ServerLevel w, BlockPos at, ServerPlayer p) {
        var model = Assets.model("eternia", "dust_jackal"); var clips = Assets.animations("eternia", "dust_jackal");
        for (String c : new String[]{"howl", "laugh"}) { check(clips.containsKey(c), "no " + c); for (String b : clips.get(c).bones()) check(model.indexOf(b) >= 0, c + " moves a missing bone " + b); }
        check(JackalTest.class.getResource("/assets/eternia/sounds/creature/dust_jackal_howl.ogg") != null, "no howl to hear");

        var dodge = p.getAttribute(BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("eternia:dodge")).orElseThrow()); if (dodge != null) dodge.setBaseValue(0);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); ready(p); p.setYRot(0);
        var inv = p.getInventory(); inv.clearContent(); inv.setSelectedSlot(0);
        var whistle = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("eternia:raven_whistle")));
        inv.setItem(0, new ItemStack(Items.IRON_SWORD)); inv.setItem(1, whistle.copy());

        // It howls first, and nobody attacks while it does.
        var j = spawn(w, at, 0, 11); j.setTarget(p); step(w, at);
        check(j.act() == DustJackal.HOWL, "no howl before the hunt, but " + j.act());
        boolean hidden = false;
        for (int i = 0; i < 100; i++) { step(w, at); hidden |= j.veiled(); }
        check(p.getHealth() == p.getMaxHealth() && j.act() == DustJackal.NONE, "it bit during the howl");
        check(!j.rob(p), "it took the held sword or a bound item: " + j.loot());

        // Then it hides, comes from behind and takes the diamonds, a mouthful at most.
        inv.setItem(2, new ItemStack(Items.DIAMOND, 40)); DustJackal.calm(p, w.getGameTime());
        int ticks = 0; float worst = 0;
        while (!j.carrying() && ticks++ < 1200) { step(w, at); hidden |= j.veiled(); worst = Math.max(worst, p.getMaxHealth() - p.getHealth()); ready(p); }
        check(j.carrying() && hidden, "after " + ticks + " ticks: robbed " + j.carrying() + ", hid " + hidden);
        check(j.loot().is(Items.DIAMOND) && j.loot().getCount() == DustJackal.MOUTHFUL && count(p, Items.DIAMOND) == 40 - DustJackal.MOUTHFUL, "it took " + j.loot() + " and left " + count(p, Items.DIAMOND));
        check(worst > 1 && worst < 14, "one bite took " + worst);

        // Three run. A false one is worth nothing.
        var fakes = all(w, at).stream().filter(x -> x.fake).toList(); check(fakes.size() == DustJackal.FAKES, fakes.size() + " false jackals");
        for (var f : fakes) { check(!f.carrying() && !f.held().isEmpty(), "a mirage looks different, or holds something real"); f.hurtServer(w, w.damageSources().playerAttack(p), 1); check(f.isRemoved(), "a mirage took a blow"); }
        check(w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(R + 20)).isEmpty(), "a mirage dropped something");
        boolean laughed = false; double far = 0;
        for (int i = 0; i < 300; i++) { step(w, at); laughed |= j.act() == DustJackal.LAUGH; far = Math.max(far, j.distanceTo(p)); }
        check(laughed && far > 8, "it ran " + far + " blocks, laughed " + laughed);
        check(j.requiresCustomPersistence() && !j.removeWhenFarAway(1e6), "a thief can disappear with the loot");

        // Saved with the world, and out of its mouth when it dies.
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, w.registryAccess()); j.saveWithoutId(out);
        var twin = (DustJackal) Creatures.BEASTS.get("dust_jackal").get().create(w, EntitySpawnReason.COMMAND);
        twin.load(TagValueInput.create(ProblemReporter.DISCARDING, w.registryAccess(), out.buildResult()));
        check(twin.loot().is(Items.DIAMOND) && twin.loot().getCount() == DustJackal.MOUTHFUL, "after loading it holds " + twin.loot());
        j.snapTo(at.getX() + 5.5, at.getY(), at.getZ() + .5, 0, 0); j.kill(w);
        int dropped = w.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(R + 20)).stream().filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
        check(dropped == DustJackal.MOUTHFUL, "killed, it dropped " + dropped + " diamonds");
        clear(w, at);

        // Gone without dying: straight back to the owner.
        var k = spawn(w, at, 0, -4); DustJackal.calm(p, w.getGameTime()); int had = count(p, Items.DIAMOND);
        check(k.rob(p) && count(p, Items.DIAMOND) < had, "no second theft"); k.discard();
        check(count(p, Items.DIAMOND) == had, "it left with " + (had - count(p, Items.DIAMOND)) + " diamonds"); clear(w, at);

        // A blow into dust: it stands behind the attacker.
        var m = spawn(w, at, 0, 3); check(m.mirageStep(w, p) && m.getZ() < p.getZ() && m.distanceTo(p) < 6, "it dodged to " + m.position().subtract(p.position())); clear(w, at);
        // The whirlwind reaches someone who stays, once, and blinds them.
        var g = spawn(w, at, 0, 7); ready(p); g.sendWhirl(w, p.position()); int rounds = 0; g.setNoAi(false);
        g.setTarget(null); DustJackal.calm(p, w.getGameTime());
        while (g.whirling() && !p.hasEffect(MobEffects.BLINDNESS) && rounds++ < 120) { g.setTarget(null); g.whirlOnly(w); }
        check(p.hasEffect(MobEffects.BLINDNESS), "the whirlwind missed after " + rounds); clear(w, at);
        // A raised guard saves the bag.
        ready(p); p.tickCount += 100; p.gameMode.useItem(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND); p.tickCount += 8;
        var n = spawn(w, at, 0, 1.6); check(p.isBlocking() && !n.melee(w, p), "a blocked bite counts as a hit"); p.stopUsingItem();
        return "dust jackals OK (robbed after " + ticks + " ticks, worst bite " + worst + ", ran " + Math.round(far) + " blocks)";
    }
}
