package eternia.world;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Draws a garden plant down on the earth of the planter below it. It looks at the world, so plants that already stand are right as well. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class PottedPlants {
    private PottedPlants() {}
    @SubscribeEvent static void models(ModelEvent.ModifyBakingResult e) {
        e.getBakingResult().blockStateModels().replaceAll((state, model) -> state.getBlock() instanceof SpiritGarden.GardenPlant ? new Potted(model) : model);
    }
    private static final class Potted extends DelegateBlockStateModel {
        private record Key(BlockStateModelPart part, int sunk) {}
        private final Map<Key, BlockStateModelPart> lowered = new ConcurrentHashMap<>();
        Potted(BlockStateModel model) { super(model); }
        @Override public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> out) {
            int from = out.size(), sunk = SpiritGarden.sunk(level.getBlockState(pos.below()));
            super.collectParts(level, pos, state, random, out);
            if (sunk > 0) for (int i = from; i < out.size(); i++) out.set(i, lowered.computeIfAbsent(new Key(out.get(i), sunk), Lowered::new));
        }
        @Override public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) { return null; }
    }
    private static final class Lowered implements BlockStateModelPart {
        private final BlockStateModelPart part;
        private final List<BakedQuad> loose;
        private final Map<Direction, List<BakedQuad>> sides = new EnumMap<>(Direction.class);
        Lowered(Potted.Key key) {
            part = key.part(); loose = lower(part.getQuads(null), key.sunk() / 16f);
            for (var d : Direction.values()) sides.put(d, lower(part.getQuads(d), key.sunk() / 16f));
        }
        private static List<BakedQuad> lower(List<BakedQuad> quads, float by) {
            var out = new ArrayList<BakedQuad>();
            for (var q : quads) out.add(new BakedQuad(lower(q.position0(), by), lower(q.position1(), by), lower(q.position2(), by), lower(q.position3(), by),
                q.packedUV0(), q.packedUV1(), q.packedUV2(), q.packedUV3(), q.direction(), q.materialInfo(), q.bakedNormals(), q.bakedColors()));
            return List.copyOf(out);
        }
        private static Vector3fc lower(Vector3fc at, float by) { return new Vector3f(at.x(), at.y() - by, at.z()); }
        @Override public List<BakedQuad> getQuads(Direction side) { return side == null ? loose : sides.get(side); }
        @Override public boolean useAmbientOcclusion() { return part.useAmbientOcclusion(); }
        @Override public TriState ambientOcclusion() { return part.ambientOcclusion(); }
        @Override public Material.Baked particleMaterial() { return part.particleMaterial(); }
        @Override public int materialFlags() { return part.materialFlags(); }
    }
}
