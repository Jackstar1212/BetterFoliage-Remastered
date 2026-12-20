package dev.jackstar.foliage;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Near-only foliage attached to the existing wall, stem or ceiling. */
final class Hanging extends WrapperBlockStateModel {
    private final TextureAtlasSprite sprite;
    private final boolean bamboo;

    private Hanging(BlockStateModel model, TextureAtlasSprite sprite, boolean bamboo) {
        super(model);
        this.sprite = sprite;
        this.bamboo = bamboo;
    }

    static BlockStateModel wrap(BlockStateModel model, BlockState state, MaterialBaker materials) {
        boolean bamboo = state.is(Blocks.BAMBOO);
        String texture;
        if (bamboo && Settings.INSTANCE.bambooDetail) {
            var leaves = state.getValue(BlockStateProperties.BAMBOO_LEAVES);
            if (leaves == BambooLeaves.NONE) return model;
            texture = leaves == BambooLeaves.LARGE ? "bamboo_large_leaves" : "bamboo_small_leaves";
        } else if (!Settings.INSTANCE.hangingDetail) return model;
        else if (state.is(Blocks.VINE)) texture = "vine";
        else if (state.is(Blocks.HANGING_ROOTS)) texture = "hanging_roots";
        else if (state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)) {
            // Never duplicate berries or their light.
            texture = "cave_vines";
        } else return model;
        var key = Identifier.parse("minecraft:block/" + texture);
        var sprite = materials.get(new Material(key), key::toString).sprite();
        if (!sprite.contents().name().equals(key) || sprite.isAnimated()) return model;
        return new Hanging(model, sprite, bamboo);
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }

    @Override
    public void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                          RandomSource random, Predicate<Direction> cull) {
        super.emitQuads(out, view, pos, state, random, cull);
        if (Detail.level(pos) != 0) return;
        int seed = Plants.column(pos.getX() + pos.getY() * 7, pos.getZ());
        float side = .23f + (seed & 15) * .035f;
        float length = .38f + ((seed >> 5) & 15) * .017f;
        if (state.is(Blocks.VINE)) {
            for (var dir : Direction.Plane.HORIZONTAL) {
                if (!state.getValue(VineBlock.getPropertyForFace(dir))) continue;
                int x = dir.getStepX(), z = dir.getStepZ();
                strip(out, .5f + .45f * x + (side - .5f) * z, .5f + .45f * z + (side - .5f) * x,
                    .86f, length, .22f * z, .22f * x, -.17f * x, -.17f * z, 0);
            }
        } else {
            double angle = (seed & 255) * Math.PI / 128;
            float dx = (float)Math.cos(angle), dz = (float)Math.sin(angle);
            float radius = bamboo ? .55f : .29f;
            float reach = bamboo ? .21f : .15f;
            strip(out, .5f, .5f, bamboo ? .84f : .998f, length,
                radius * dx, radius * dz, -reach * dz, reach * dx, -1);
        }
    }

    private void strip(QuadEmitter out, float x, float z, float y, float h, float dx, float dz,
                       float sx, float sz, int tint) {
        for (int face = 0; face < 2; face++) {
            for (int i = 0; i < 4; i++) {
                int corner = face == 0 ? i : 3 - i;
                boolean top = corner == 0 || corner == 3;
                float sign = (corner < 2 ? -1 : 1) * (top ? .8f : 1);
                out.pos(i, x + dx * sign + (top ? 0 : sx), top ? y : y - h, z + dz * sign + (top ? 0 : sz))
                    .uv(i, sprite.getU(corner < 2 ? .001f : .999f), sprite.getV(top ? .001f : .999f))
                    .color(i, -1);
            }
            out.tintIndex(tint).chunkLayer(ChunkSectionLayer.CUTOUT).emit();
        }
    }
}