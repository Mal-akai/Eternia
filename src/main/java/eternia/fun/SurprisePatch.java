package eternia.fun;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Two little loot landmarks in fresh land. No entity spawns, no repeating timers, and no container is ever overwritten. */
final class SurprisePatch {
    private SurprisePatch() {}
    enum Kind { PETALS("petals"), CAIRN("cairn");
        final String loot; Kind(String loot) { this.loot=loot; }
    }
    private record Spot(int x,int z,Kind kind,long seed) {}
    private record Piece(BlockPos position,BlockState state) {}
    private static final Map<ServerLevel, ArrayDeque<Spot>> QUEUE=new WeakHashMap<>();
    static final int ONE_IN=220;

    static void newChunk(ChunkEvent.Load e) {
        if (!e.isNewChunk() || !(e.getLevel() instanceof ServerLevel l) || l.dimension()!=Level.OVERWORLD) return;
        var c=e.getChunk().getPos(); long seed=l.getSeed() ^ c.x()*341873128712L ^ c.z()*132897987541L ^ 0x6A7E20C5L;
        int r=new Random(seed).nextInt(ONE_IN);
        if (r>=2) return;
        synchronized (QUEUE) { QUEUE.computeIfAbsent(l,q->new ArrayDeque<>()).addLast(new Spot(c.x(),c.z(),Kind.values()[r],seed)); }
    }
    static void tick(ServerLevel l) {
        Spot s;
        synchronized (QUEUE) {
            var q=QUEUE.get(l); if (q==null) return;
            s=q.pollFirst(); if (q.isEmpty()) QUEUE.remove(l);
        }
        if (s==null || !eternia.world.Loaded.chunk(l, s.x,s.z)) return;
        int x=(s.x<<4)+5,z=(s.z<<4)+5;
        build(l,new BlockPos(x,l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z),s.kind,s.seed);
    }
    static boolean build(ServerLevel l,BlockPos c,Kind kind,long seed) {
        if (c.getY()+3>=l.getMaxY()) return false;
        var parts=new ArrayList<Piece>();
        // Entire footprint is checked before the first block is written; a previously opened chest cannot be refilled.
        for (int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            BlockPos p=c.offset(x,0,z);
            if (!eternia.world.Loaded.at(l, p) || !l.getBlockState(p).isAir() || !l.getBlockState(p.above()).isAir()) return false;
            BlockState g=l.getBlockState(p.below());
            if (!g.is(BlockTags.SUBSTRATE_OVERWORLD) && !g.is(BlockTags.SAND) && !g.is(Blocks.SNOW)) return false;
        }
        for (int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            int d=Math.abs(x)+Math.abs(z);
            var p=c.offset(x,0,z);
            if (kind==Kind.PETALS && d==3) parts.add(new Piece(p,(x*z>0?Blocks.FLOWERING_AZALEA_LEAVES:Blocks.AZALEA_LEAVES).defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true)));
            if (kind==Kind.CAIRN && d==3) parts.add(new Piece(p,(x*z>0?Blocks.POLISHED_DEEPSLATE:Blocks.SMOOTH_STONE).defaultBlockState()));
            if (d==2 && (x==0||z==0)) {
                parts.add(new Piece(p,(kind==Kind.CAIRN?Blocks.POLISHED_DEEPSLATE:Blocks.MOSS_BLOCK).defaultBlockState()));
                parts.add(new Piece(p.above(),(kind==Kind.CAIRN?Blocks.LANTERN:Blocks.AZALEA).defaultBlockState()));
            }
        }
        for (var p:parts) l.setBlock(p.position,p.state,18);   // 16: neighbours are not asked, they may not be made yet
        l.setBlock(c,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,Direction.SOUTH),18);
        if (l.getBlockEntity(c) instanceof RandomizableContainerBlockEntity chest) {
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,Fun.id("fun/"+kind.loot)),seed);
            return true;
        }
        return false;
    }
}
