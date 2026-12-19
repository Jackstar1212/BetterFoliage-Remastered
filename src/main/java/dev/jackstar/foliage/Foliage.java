package dev.jackstar.foliage;

import java.util.ArrayList;
import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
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
        ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register(
            (model, ctx) -> wrap(model, ctx.state())));
    }

    // Tags become available on joining a world. Check the vanilla class at bake time.
    private static BlockStateModel wrap(BlockStateModel model, BlockState state) {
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
        return new Crown(model, sprite, tint);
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
                if (adjacent.isAir() || adjacent.is(net.minecraft.world.level.block.Blocks.WATER)) open |= 1 << d.ordinal();
            }
            if (open == 0) return;
            boolean trimmed = state.getValue(BlockStateProperties.PERSISTENT)
                && ((open & (NS | EW)) == NS || (open & (NS | EW)) == EW);
            int seed = (int)state.getSeed(pos);
            float scale = trimmed ? 0.34f : 1f;
            float dx = ((seed & 255) / 255f - .5f) * .12f;
            float dz = ((seed >>> 8 & 255) / 255f - .5f) * .12f;
            float dy = ((seed >>> 16 & 255) / 255f - .5f) * .08f;
            float left = -extend(open, Direction.WEST, .075f - dx, scale);
            float right = 1 + extend(open, Direction.EAST, .075f + dx, scale);
            float front = -extend(open, Direction.NORTH, .075f - dz, scale);
            float back = 1 + extend(open, Direction.SOUTH, .075f + dz, scale);
            float bottom = -extend(open, Direction.DOWN, .125f - dy, scale);
            float top = 1 + extend(open, Direction.UP, .125f + dy, scale);
            plane(out, left, front, right, back, bottom, top, seed < 0);
            plane(out, right, front, left, back, bottom, top, (seed & 0x1000000) != 0);
        }

        private static float extend(int open, Direction side, float delta, float scale) {
            return (open & (1 << side.ordinal())) != 0 ? delta * scale : -.012f;
        }

        private void plane(QuadEmitter out, float ax, float az, float bx, float bz,
                           float low, float high, boolean flip) {
            for (int face = 0; face < 2; face++) {
                for (int i = 0; i < 4; i++) {
                    boolean first = (i < 2) == (face == 0);
                    boolean up = i == 0 || i == 3;
                    out.pos(i, first ? ax : bx, up ? high : low, first ? az : bz)
                       .uv(i, sprite.getU(first ^ flip ? .001f : .999f), sprite.getV(up ? .001f : .999f))
                       .color(i, -1);
                }
                out.tintIndex(tint).chunkLayer(ChunkSectionLayer.CUTOUT).animated(sprite.isAnimated())
                   .shadeDirectionOverride(Direction.UP).ambientOcclusion(TriState.FALSE).emit();
            }
        }
    }
}
