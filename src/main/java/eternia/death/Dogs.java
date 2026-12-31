package eternia.death;

import eternia.economy.Money;
import eternia.fun.Fun;
import eternia.soulbind.Soulbound;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * The Guild's dogs (GOD/Noxys, 30 Dec 2026: "the guild dogs can fetch your stuff for you for a price or you can bribe
 * them with bones or meat"). Like the raven, what counts is in the owner's data and the animal only shows it, so nothing
 * is lost when somebody logs out. PROVISIONAL: every number.
 */
public final class Dogs {
    private Dogs() {}
    /** The price in copper, the bribes, and the ticks a dog is away for each. */
    public static final int PRICE = 50, BONES = 8, MEAT = 4, PAID = 600, BRIBED = 1800;
    /** How long it sits with you once it has brought your things, in ticks. */
    private static final int SITS = 60;
    private static final String KEPT = "dog";

    private static final class Show { Wolf dog; boolean coming; int age, sat; Vec3 last = Vec3.ZERO; }
    private static final Map<UUID, Show> SHOWN = new HashMap<>();

    // ---- the errand ------------------------------------------------------------------------------------------------

    private static long now(ServerPlayer p) { return p.level().getServer().overworld().getGameTime(); }
    static boolean out(ServerPlayer p) { return Fallen.data(p).contains(KEPT); }
    /** Seconds until a dog is back with this body, 0 when none went for it. */
    static int away(ServerPlayer p, CompoundTag b) {
        var d = Fallen.data(p).getCompoundOrEmpty(KEPT);
        return d.getIntOr("body", 0) == Fallen.id(b) && out(p) ? (int) Math.max(1, (d.getLongOr("back", 0) - now(p) + 19) / 20) : 0;
    }
    static long purse(ServerPlayer p) { return Money.bank(p) + Money.balance(p); }
    private static int count(ServerPlayer p, java.util.function.Predicate<ItemStack> what) { int n = 0; for (int i = 0; i < 36; i++) if (what.test(p.getInventory().getItem(i))) n += p.getInventory().getItem(i).getCount(); return n; }
    private static boolean bone(ItemStack s) { return s.is(Items.BONE); }
    private static boolean meat(ItemStack s) { return s.is(ItemTags.MEAT) && !Soulbound.is(s); }
    static boolean treats(ServerPlayer p) { return count(p, Dogs::bone) >= BONES || count(p, Dogs::meat) >= MEAT; }
    private static void eat(ServerPlayer p, java.util.function.Predicate<ItemStack> what, int n) {
        for (int i = 0; i < 36 && n > 0; i++) { var s = p.getInventory().getItem(i); if (what.test(s)) { int k = Math.min(n, s.getCount()); s.shrink(k); n -= k; } }
        p.inventoryMenu.broadcastChanges();
    }

    /** Sends a dog for this body, for coins or for a treat. */
    static boolean send(ServerPlayer p, CompoundTag b, boolean bribe) {
        String no = Fallen.stuck(p, b);
        if (no == null && out(p)) no = "**A dog is already out for you.** One at a time.";
        if (no == null && SoulRun.busy(p)) no = "You are a ghost.";
        if (no == null && bribe && !treats(p)) no = "The dog wants **" + BONES + " bones** or **" + MEAT + " pieces of meat**.";
        if (no == null && !bribe && purse(p) < PRICE) no = "The Guild asks **" + Money.format(PRICE) + "**. You have " + Money.format(purse(p)) + ".";
        if (no == null && Loot.close(p, b)) return false;
        if (no == null && !bribe && !Money.charge(p, PRICE)) no = "**Make some room** for your change first.";
        if (no != null) { Fallen.tell(p, no); return false; }
        if (bribe) { if (count(p, Dogs::bone) >= BONES) eat(p, Dogs::bone, BONES); else eat(p, Dogs::meat, MEAT); }
        var d = new CompoundTag();
        int trip = bribe ? BRIBED : PAID;
        d.putInt("body", Fallen.id(b)); d.putLong("back", now(p) + trip);
        Fallen.data(p).put(KEPT, d);
        Fun.cheer(p, "GOOD DOG!", "Back with your things in **" + trip / 20 + " seconds**.", 0xffdd63);
        show(p, false);
        return true;
    }
    static void hurry(ServerPlayer p) { if (out(p)) Fallen.data(p).getCompoundOrEmpty(KEPT).putLong("back", now(p)); }
    static void gone(ServerPlayer p) { var s = SHOWN.remove(p.getUUID()); if (s != null) discard(s.dog); }

    static void tick(ServerPlayer p) {
        var s = SHOWN.get(p.getUUID());
        if (s != null && (s.dog.isRemoved() || s.dog.level() != p.level())) { gone(p); s = null; }
        if (s != null) run(p, s);
        if (!out(p) || p.tickCount % 10 != 0) return;
        var d = Fallen.data(p).getCompoundOrEmpty(KEPT);
        var b = Fallen.find(p, d.getIntOr("body", 0));
        if (b == null) { Fallen.data(p).remove(KEPT); Fallen.tell(p, "**The Guild dog turned round:** your body is not out there any more."); return; }
        if (d.getLongOr("back", 0) - now(p) > BRIBED) d.putLong("back", now(p));   // a clock that was set back must not keep the things
        if (now(p) < d.getLongOr("back", 0) || SoulRun.refusal(p) != null) return;   // it waits until its owner is somewhere it can go
        if (s == null || !s.coming) show(p, true);
    }

    // ---- the dog ---------------------------------------------------------------------------------------------------

    private static void discard(Wolf w) { for (var x : w.getPassengers()) x.discard(); w.discard(); }
    private static void show(ServerPlayer p, boolean coming) {
        gone(p);
        var l = (ServerLevel) p.level();
        var w = EntityTypes.WOLF.create(l, EntitySpawnReason.COMMAND);
        if (w == null) { if (coming) deliver(p); return; }
        var look = new CompoundTag();
        look.putBoolean("Invulnerable", true); look.putBoolean("PersistenceRequired", true);
        w.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), look));
        w.setUUID(UUID.randomUUID());
        w.setTame(true, false);
        w.setCustomName(Component.literal("Guild Dog")); w.setCustomNameVisible(true);
        w.addTag(Fallen.MARK);
        w.goalSelector.removeAllGoals(g -> true); w.targetSelector.removeAllGoals(g -> true);
        Vec3 at = ground(p, coming ? 10 : 2);
        w.snapTo(at.x, at.y, at.z, p.getYRot() + (coming ? 180 : 0), 0);
        l.addFreshEntity(w);
        if (coming) {
            var pack = EntityTypes.ITEM_DISPLAY.create(l, EntitySpawnReason.COMMAND);
            if (pack != null) {
                var how = new CompoundTag(); how.put("item", Fallen.write(p, new ItemStack(Items.BUNDLE)));
                how.put("transformation", transformation());
                pack.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), how));
                pack.setUUID(UUID.randomUUID()); pack.addTag(Fallen.MARK);
                pack.snapTo(at.x, at.y + .8, at.z, 0, 0);
                l.addFreshEntity(pack);
                pack.startRiding(w, true, false);
            }
        }
        var s = new Show(); s.dog = w; s.coming = coming;
        SHOWN.put(p.getUUID(), s);
        bark(w);
    }
    private static CompoundTag transformation() {
        var t = new CompoundTag();
        t.put("translation", floats(0, .1f, 0)); t.put("scale", floats(.6f, .6f, .6f)); t.put("left_rotation", floats(0, 0, 0, 1)); t.put("right_rotation", floats(0, 0, 0, 1));
        return t;
    }
    private static net.minecraft.nbt.ListTag floats(float... f) { var l = new net.minecraft.nbt.ListTag(); for (float x : f) l.add(net.minecraft.nbt.FloatTag.valueOf(x)); return l; }
    private static void bark(Wolf w) { w.level().playSound(null, w.getX(), w.getY(), w.getZ(), SoundEvents.WOLF_SOUNDS.values().iterator().next().adultSounds().ambientSound().value(), SoundSource.PLAYERS, 1, 1); }

    /** A place to stand this far away, in front of the player if there is one, else where they stand themselves. */
    private static Vec3 ground(ServerPlayer p, double far) {
        var l = p.level();
        for (int i = 0; i < 12; i++) {
            double turn = Math.toRadians(p.getYRot() + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 30);
            var from = BlockPos.containing(p.getX() - Math.sin(turn) * far, p.getY(), p.getZ() + Math.cos(turn) * far);
            for (int y : new int[]{0, 1, -1, 2, -2, 3, -3, -4, 4}) {
                var at = from.above(y);
                if (eternia.world.Loaded.at(l, at) && l.getBlockState(at).getCollisionShape(l, at).isEmpty() && l.getBlockState(at.above()).getCollisionShape(l, at.above()).isEmpty() && l.getFluidState(at).isEmpty()
                    && l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP)) return Vec3.atBottomCenterOf(at);
            }
        }
        return p.position();
    }

    private static void run(ServerPlayer p, Show s) {
        s.age++;
        var w = s.dog;
        if (s.sat > 0) { w.getLookControl().setLookAt(p); if (s.age - s.sat >= SITS) { puff(w); gone(p); } return; }
        if (s.age % 5 == 1) {
            if (s.coming) w.getNavigation().moveTo(p, 1.7);
            else { Vec3 off = w.position().subtract(p.position()).multiply(1, 0, 1); off = off.lengthSqr() < .01 ? p.getLookAngle() : off.normalize(); w.getNavigation().moveTo(w.getX() + off.x * 10, w.getY(), w.getZ() + off.z * 10, 1.8); }
        }
        if (!s.coming) { if (s.age >= 60) { puff(w); gone(p); } return; }
        if (w.distanceTo(p) > 2 && s.age < 120) return;   // it finds a way in the end, even where there is none to walk
        if (s.age < 10) return;
        if (SoulRun.refusal(p) != null) { gone(p); return; }
        bark(w); s.sat = s.age; w.getNavigation().stop(); w.setInSittingPose(true);
        ((ServerLevel) w.level()).sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1, w.getZ(), 5, .3, .2, .3, 0);
        for (var x : w.getPassengers()) x.discard();
        deliver(p);
    }
    private static void puff(Wolf w) { ((ServerLevel) w.level()).sendParticles(ParticleTypes.POOF, w.getX(), w.getY() + .4, w.getZ(), 14, .3, .3, .3, .02); }
    private static void deliver(ServerPlayer p) {
        var d = Fallen.data(p).getCompoundOrEmpty(KEPT);
        var b = Fallen.find(p, d.getIntOr("body", 0));
        Fallen.data(p).remove(KEPT);
        if (b != null) Fallen.home(p, b, "**The Guild dog** brought everything.");
    }
}
