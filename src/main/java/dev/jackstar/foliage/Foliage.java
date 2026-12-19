package dev.jackstar.foliage;

import java.util.ArrayList;
import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class Foliage implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Clusters.register();
        ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register(
            (model, ctx) -> wrap(model, ctx.state(), ctx.baker().materials())));
    }

    // Tags become available on joining a world. Check the vanilla class at bake time.
    private static BlockStateModel wrap(BlockStateModel model, BlockState state, net.minecraft.client.resources.model.sprite.MaterialBaker materials) {
        if (!(state.getBlock() instanceof LeavesBlock) || !(model instanceof SingleVariant)) return model;
        var parts = new ArrayList<BlockStateModelPart>(1);
        model.collectParts(RandomSource.create(0), parts);
        if (parts.size() != 1 || !parts.getFirst().getQuads(null).isEmpty()) return model;
        var part = parts.getFirst();
        var sprite = part.particleMaterial().sprite();
        int tint = -2;
        for (Direction side : Direction.values()) {
            var faces = part.getQuads(side);
            if (faces.size() != 1) return model;
            var face = faces.getFirst();
            var info = face.materialInfo();
            if (info.sprite() != sprite || (tint != -2 && tint != info.tintIndex())) return model;
            tint = info.tintIndex();
            for (int i = 0; i < 4; i++) {
                var pos = face.position(i);
                if (!edge(pos.x()) || !edge(pos.y()) || !edge(pos.z())) return model;
            }
        }
        var name = sprite.contents().name();
        if (!name.getNamespace().equals("minecraft") || !name.getPath().endsWith("_leaves")
                || sprite.isAnimated() || sprite.contents().width() > 512) return model;
        var id = Clusters.id(name);
        var cluster = materials.get(new net.minecraft.client.resources.model.sprite.Material(id), id::toString).sprite();
        return cluster.contents().name().equals(id) ? new Crown(model, cluster, tint) : model;
    }

    private static boolean edge(float v) {
        return v == 0 || v == 1;
    }

    private static final class Crown extends WrapperBlockStateModel {
        private static final Direction[] SIDES = Direction.values();
        private static final int NS = (1 << Direction.NORTH.ordinal()) | (1 << Direction.SOUTH.ordinal());
        private static final int EW = (1 << Direction.EAST.ordinal()) | (1 << Direction.WEST.ordinal());
        private final TextureAtlasSprite sprite;
        private final int tint;

        Crown(BlockStateModel original, TextureAtlasSprite sprite, int tint) {
            super(original);
            this.sprite = sprite;
            this.tint = tint;
        }

        @Override
        public Object createGeometryKey(BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random) {
            return null; // Exposure and offsets depend on the world, not just the block state.
        }

        @Override
        public void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                              RandomSource random, Predicate<Direction> cull) {
            super.emitQuads(out, view, pos, state, random, cull);
            if (!state.is(BlockTags.LEAVES)) return;
            int open = 0;
            var next = new BlockPos.MutableBlockPos();
            for (Direction d : SIDES) {
                var adjacent = view.getBlockState(next.setWithOffset(pos, d));
                if (adjacent.isAir() || adjacent.is(Blocks.WATER)) open |= 1 << d.ordinal();
            }
            if (open == 0) return;
            boolean trimmed = state.getValue(BlockStateProperties.PERSISTENT)
                && ((open & (NS | EW)) == NS || (open & (NS | EW)) == EW);
            if (trimmed) return;
            int seed = (int)state.getSeed(pos);

            float dx = ((seed & 255) / 255f - .5f) * .23f;
            float dz = ((seed >>> 8 & 255) / 255f - .5f) * .23f;
            float dy = ((seed >>> 16 & 255) / 255f - .5f) * .17f;
            float left = -extend(open, Direction.WEST, .19f - dx);
            float right = 1 + extend(open, Direction.EAST, .19f + dx);
            float front = -extend(open, Direction.NORTH, .19f - dz);
            float back = 1 + extend(open, Direction.SOUTH, .19f + dz);
            float bottom = -extend(open, Direction.DOWN, .36f - dy);
            float top = 1 + extend(open, Direction.UP, .36f + dy);
            plane(out, left, front, right, back, bottom, top, seed);
            plane(out, right, front, left, back, bottom, top, Integer.rotateRight(seed, 13));
        }

        private static float extend(int open, Direction side, float delta) {
            return (open & (1 << side.ordinal())) != 0 ? delta : -.012f;
        }

        // Both sides share identical UVs. Vary the mask orientation independently per plane.
        private void plane(QuadEmitter out, float ax, float az, float bx, float bz,
                           float low, float high, int seed) {
            int rotation = (seed >>> 9) & 3;
            for (int face = 0; face < 2; face++) {
                for (int i = 0; i < 4; i++) {
                    int corner = face == 0 ? i : 3 - i;
                    int uv = (corner + rotation) & 3;
                    out.pos(i, corner < 2 ? ax : bx, corner == 0 || corner == 3 ? high : low, corner < 2 ? az : bz)
                       .uv(i, sprite.getU(uv < 2 ? .001f : .999f), sprite.getV(uv == 0 || uv == 3 ? .001f : .999f))
                       .color(i, -1);
                }
                out.tintIndex(tint).chunkLayer(ChunkSectionLayer.CUTOUT).emit();
            }
        }
    }
}
