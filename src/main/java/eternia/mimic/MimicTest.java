package eternia.mimic;

import eternia.model.Assets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Launch test: hiding, waking, saving, what they carry, how many loot chests are mimics, and their art. CI requires "mimics OK". */
public final class MimicTest {
    private MimicTest() {}

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    /** For other launch tests: a chest here that is really a mimic. */
    public static boolean hide(ServerLevel w, BlockPos at) { Disguise.plant(w, at, Kind.LOCKJAW, Direction.EAST, with()); return Disguise.at(w, at) != null; }
    private static Disguise.Contents with(ItemStack... s) { return new Disguise.Contents(List.of(s), PotDecorations.EMPTY, new CompoundTag()); }
    private static int count(List<ItemStack> l, net.minecraft.world.item.Item i) { return l.stream().filter(s -> s.is(i)).mapToInt(ItemStack::getCount).sum(); }
    private static List<ItemStack> dropped(ServerLevel w, AABB box) { return w.getEntitiesOfClass(ItemEntity.class, box).stream().map(ItemEntity::getItem).toList(); }

    public static String test(ServerLevel w) {
        // A stone floor in the sky, inside the chunk the launch test keeps loaded.
        var chunk = net.minecraft.world.level.ChunkPos.containing(w.getRespawnData().pos());
        BlockPos o = new BlockPos(chunk.getMinBlockX(), 240, chunk.getMinBlockZ());
        AABB area = new AABB(Vec3.atLowerCornerOf(o), Vec3.atLowerCornerOf(o.offset(16, 8, 16))).inflate(1);
        try {
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) w.setBlock(o.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
            ServerPlayer p = FakePlayerFactory.get(w, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("e7e12a1a-0000-4000-8000-00000000b0a3"), "MimicTester"));
            p.snapTo(o.getX() + 8.5, o.getY() + 1, o.getZ() + 1.5, 180, 0);   // looking away from the floor
            BlockPos at = o.offset(8, 1, 4);

            for (Kind k : Kind.values()) {
                var model = Assets.model("eternia", k.id()); var clips = Assets.animations("eternia", k.id());
                for (String c : new String[]{"idle", "walk", "attack", "special", "unfold", "fold", "folded"}) {
                    check(clips.containsKey(c), k + " has no " + c + " animation");
                    for (String bone : clips.get(c).bones()) check(model.indexOf(bone) >= 0, k + " " + c + " moves a missing bone " + bone);
                }
                for (String t : new String[]{"", "_glow"}) check(MimicTest.class.getResource("/assets/eternia/textures/entity/mimic/" + k.id() + t + ".png") != null, k + " texture missing");

                Disguise.plant(w, at, k, Direction.EAST, with(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.BREAD, 5)));
                check(w.getBlockState(at).is(k.block) && Disguise.at(w, at) == k, k + " is not hiding");
                // The mark survives saving and loading.
                BlockEntity copy = BlockEntity.loadStatic(at, w.getBlockState(at), w.getBlockEntity(at).saveWithFullMetadata(w.registryAccess()), w.registryAccess());
                check(copy != null && Disguise.marked(copy), k + " forgets what it is when saved");
                // A real right click.
                p.gameMode.useItemOn(p, w, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
                var found = w.getEntitiesOfClass(Mimic.class, area);
                check(found.size() == 1 && w.getBlockState(at).isAir(), k + " did not wake when opened");
                Mimic m = found.getFirst();
                check(m.act() == Mimic.Act.UNFOLD && m.grabbed == p, k + " did not grab the player");
                check(count(m.belly, Items.EMERALD) == 3 && count(m.belly, Items.BREAD) == 5 && dropped(w, area).isEmpty(), k + " lost what it carried on waking: " + m.belly);
                // Back into hiding with the same things and the same wounds, then out again.
                m.setHealth(10);
                Disguise.enter(w, m);
                check(m.isRemoved() && Disguise.at(w, at) == k && dropped(w, area).isEmpty(), k + " did not fold back up cleanly");
                m = Disguise.reveal(w, at, null, false);
                check(Math.abs(m.getHealth() - 10) < .1 && count(m.belly, Items.EMERALD) == 3 && count(m.belly, Items.BREAD) == 5, k + " changed while hidden");
                m.hurtServer(w, w.damageSources().genericKill(), 1e6f);
                var loot = dropped(w, area);
                check(count(loot, Items.EMERALD) >= 3 && count(loot, Items.BREAD) == 5, k + " kept your things when it died: " + loot);
                w.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, area, e -> e instanceof ItemEntity || e instanceof Mimic || e instanceof net.minecraft.world.entity.ExperienceOrb).forEach(net.minecraft.world.entity.Entity::discard);
            }

            // Swallowing: up to 16 of something stackable, never gear or the held item.
            var lock = Mimics.TYPES.get(Kind.LOCKJAW).get().create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            var inv = p.getInventory(); inv.clearContent(); inv.setSelectedSlot(0);
            inv.setItem(0, new ItemStack(Items.TORCH, 64)); inv.setItem(1, new ItemStack(Items.DIAMOND_SWORD));
            check(lock.swallow(p).isEmpty(), "it swallowed gear or the held item");
            inv.setItem(9, new ItemStack(Items.COBBLESTONE, 40));
            check(lock.swallow(p).getCount() == 16 && inv.getItem(9).getCount() == 24 && count(lock.belly, Items.COBBLESTONE) == 16, "swallowing went wrong");
            inv.clearContent();

            // Loot chests: about one in twenty, always the same ones, and the loot is what the chest would have held.
            int mimics = 0; BlockPos hungry = null, honest = null;
            for (int i = 0; i < 40000; i++) if (Disguise.chosen(w.getSeed(), new BlockPos(i * 7, i % 90, i * 13))) mimics++;
            check(Math.abs(mimics - 40000 / Disguise.LOOT_ODDS) < 200, "loot chests are mimics " + mimics + " times in 40000");
            for (int x = 0; x < 16; x++) for (int y = 1; y < 8; y++) for (int z = 0; z < 16; z++) {
                var q = o.offset(x, y, z);
                if (Disguise.chosen(w.getSeed(), q)) hungry = q; else honest = q;
            }
            var table = ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/simple_dungeon"));
            for (var q : new BlockPos[]{hungry, honest}) { w.setBlock(q, Blocks.CHEST.defaultBlockState(), 2); ((ChestBlockEntity) w.getBlockEntity(q)).setLootTable(table, 77); }
            check(Disguise.at(w, hungry) == Kind.LOCKJAW && Disguise.at(w, honest) == null, "the wrong loot chest is a mimic");
            var chest = (ChestBlockEntity) w.getBlockEntity(honest);
            int items = 0; for (int i = 0; i < 27; i++) items += chest.getItem(i).getCount();
            Mimic full = Disguise.reveal(w, hungry, p, false);
            check(items > 0 && full.belly.stream().mapToInt(ItemStack::getCount).sum() == items, "a loot chest mimic does not carry the chest's loot");
            full.belly.clear(); full.discard();
            // Once opened, an honest chest stays honest, and one a player placed is never a mimic.
            check(Disguise.at(w, honest) == null, "an opened chest turned into a mimic");
            chest.clearContent(); w.setBlock(honest, Blocks.AIR.defaultBlockState(), 2);

            // Creeping: closer, never within six blocks, with everything it carries. Not while it is watched.
            BlockPos far = o.offset(8, 1, 14);
            Disguise.plant(w, far, Kind.LOCKJAW, Direction.NORTH, with(new ItemStack(Items.EMERALD, 3)));
            p.snapTo(p.getX(), p.getY(), p.getZ(), 0, 0); p.yHeadRot = 0;
            check(Disguise.sees(p, far) && Disguise.creep(w, far, Kind.LOCKJAW, List.of(p)) == null, "it moved while watched");
            p.snapTo(p.getX(), p.getY(), p.getZ(), 180, 0); p.yHeadRot = 180;
            BlockPos now = far;
            for (int i = 0; i < 12; i++) { var next = Disguise.creep(w, now, Kind.LOCKJAW, List.of(p)); if (next != null) now = next; }
            check(!now.equals(far) && w.getBlockState(far).isAir() && Disguise.at(w, now) == Kind.LOCKJAW && Math.sqrt(p.distanceToSqr(Vec3.atCenterOf(now))) >= 6, "creeping went wrong");
            check(((ChestBlockEntity) w.getBlockEntity(now)).getItem(0).getCount() == 3 && dropped(w, area).isEmpty(), "it dropped its things while creeping");

            // A high roll tells a mimic from a chest; a low one says the same about both.
            w.setBlock(far, Blocks.CHEST.defaultBlockState(), 2);
            check(Disguise.look(w, p, now, 9).equals(Disguise.look(w, p, far, 9)) && !Disguise.look(w, p, now, 15).equals(Disguise.look(w, p, far, 15)), "Perception gives it away or never helps");
            // It would rather sit beside a real chest.
            BlockPos spot = Disguise.hidingPlace(w, o.offset(8, 1, 10), w.getRandom());
            check(spot != null && (spot.distManhattan(far) == 1 || spot.distManhattan(now) == 1), "it did not hide beside a chest: " + spot);
            Disguise.take(w, now, null);
            return "mimics OK: " + Kind.values().length + " kinds hide, wake, save and give everything back; loot chests " + mimics + " in 40000; crept from " + far.toShortString() + " to " + now.toShortString();
        } catch (Exception e) {
            eternia.dev.Smoke.LOG.error("mimic test failed", e);
            return "mimics FAILED " + e.getMessage();
        } finally {
            w.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, area, e -> e instanceof ItemEntity || e instanceof Mimic).forEach(net.minecraft.world.entity.Entity::discard);
            for (int y = 7; y >= 0; y--) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) w.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
