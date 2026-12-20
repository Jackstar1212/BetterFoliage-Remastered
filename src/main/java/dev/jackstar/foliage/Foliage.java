package dev.jackstar.foliage;

import java.util.ArrayList;
import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class Foliage implements ClientModInitializer {
    public static boolean stableReload() {
        return Settings.INSTANCE.enabled && Settings.INSTANCE.stableReload;
    }

    @Override
    public void onInitializeClient() {
        // The atlas JSON references this codec even when all features are switched off.
        Clusters.register();
        FoliageScreen.install();
        if (!Settings.INSTANCE.enabled) return;
        Breeze.install();
        Detail.install();
        ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register(
            (model, ctx) -> wrap(model, ctx.state(), ctx.baker().materials())));
    }

    // Tags become available on joining a world. Check the vanilla class at bake time.
    private static BlockStateModel wrap(BlockStateModel model, BlockState state, MaterialBaker materials) {
        if (!(state.getBlock() instanceof LeavesBlock)) return Plants.wrap(model, state, materials);
        if (!(model instanceof SingleVariant)) return model;
        if (Settings.INSTANCE.density == 0) return model;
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
        var variants = new TextureAtlasSprite[Clusters.count(sprite.contents().width())];
        for (int i = 0; i < variants.length; i++) {
            var id = Clusters.id(name, i);
            var cluster = materials.get(new Material(id), id::toString).sprite();
            if (!cluster.contents().name().equals(id)) return model;
            variants[i] = cluster;
        }
        return new Crown(model, variants, tint, Species.of(name.getPath()),
            Snow.bake(materials, name, sprite.contents().width()));
    }

    private static boolean edge(float v) {
        return v == 0 || v == 1;
    }

    private static final class Crown extends WrapperBlockStateModel {
        private static final Direction[] SIDES = Direction.values();
        private static final int NS = (1 << Direction.NORTH.ordinal()) | (1 << Direction.SOUTH.ordinal());
        private static final int EW = (1 << Direction.EAST.ordinal()) | (1 << Direction.WEST.ordinal());
        private final TextureAtlasSprite[] variants;
        private final int tint;
        private final Species species;
        private final Snow[] coats;
        private static final Settings CFG = Settings.INSTANCE;

        Crown(BlockStateModel original, TextureAtlasSprite[] variants, int tint, Species species, Snow[] coats) {
            super(original);
            this.variants = variants;
            this.tint = tint;
            this.species = species;
            this.coats = coats;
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
            int detail = Detail.level(pos);
            if (detail == 2) return;
            int seed = (int) state.getSeed(pos);
            if (detail == 1 && (mix(seed ^ 0x3acc75b9) & 1) != 0) return;
            if (CFG.density < 1 && (mix(seed ^ 0x71067a45) >>> 8) >= CFG.density * 16777216) return;
            int open = 0;
            int layers = 0;
            var next = new BlockPos.MutableBlockPos();
            for (Direction d : SIDES) {
                var adjacent = view.getBlockState(next.setWithOffset(pos, d));
                if (CFG.snow && d == Direction.UP) {
                    if (adjacent.is(Blocks.SNOW)) layers = adjacent.getValue(BlockStateProperties.LAYERS);
                    else if (adjacent.is(Blocks.SNOW_BLOCK) || adjacent.is(Blocks.POWDER_SNOW)) layers = 8;
                }
                if (adjacent.isAir() || adjacent.is(Blocks.WATER)) open |= 1 << d.ordinal();
            }
            if (open == 0) return;
            boolean trimmed = state.getValue(BlockStateProperties.PERSISTENT)
                && ((open & (NS | EW)) == NS || (open & (NS | EW)) == EW);
            if (trimmed) return;
            // Mid-distance keeps the old compact silhouette without the extra snow geometry.
            Snow coat = null;
            if (layers > 0 && detail == 0 && coats != null && (open & (NS | EW)) != 0) {
                coat = coats[Snow.level(layers, species.snowBias(), mix(seed))];
                for (Direction face : SIDES) {
                    if (face.getAxis().isHorizontal() && (open & (1 << face.ordinal())) != 0) {
                        coat.edge(out, face, (seed & (1 << face.ordinal())) != 0);
                    }
                }
            }
            boolean snow = layers > 0;
            int offset = variants.length > 3 ? 3 * (Breeze.phase(pos.getX(), pos.getZ(), seed) / 2) : 0;
            // A single exposed face only needs one diagonal. Alternate it by position.
            if (detail == 1 || Integer.bitCount(open) == 1) {
                plane(out, open, (seed & 1) != 0, mix(seed), snow, coat, offset);
            } else {
                plane(out, open, false, mix(seed), snow, coat, offset);
                plane(out, open, true, mix(seed ^ 0x6ac690c5), snow, coat, offset);
            }
        }

        // Separate the two planes without consuming the base model's random stream.
        private static int mix(int x) {
            x ^= x >>> 16;
            x *= 0x7feb352d;
            x ^= x >>> 15;
            x *= 0x846ca68b;
            return x ^ (x >>> 16);
        }

        private static float extend(int open, Direction side, float length, int bits) {
            if ((open & (1 << side.ordinal())) == 0) return -.012f;
            return length * (1 + CFG.variation * ((bits & 15) * .06f - .45f));
        }

        // Each tuft gets its own silhouette, reach, slope and mirrored UV orientation.
        private void plane(QuadEmitter out, int open, boolean reverse, int seed, boolean snow, Snow coat, int offset) {
            int shape = ((seed >>> 21) & 127) >= 64 * CFG.variation ? species.mask() : (seed >>> 28) & 3;
            var sprite = variants[offset + (variants.length == 1 || shape == 3 ? 0 : shape)];
            float size = CFG.size * (1 + CFG.variation * (((seed >>> 24) & 15) * .028f - .21f));
            // Let frosted tips project beyond the cap even on short-needled spruce.
            float side = size * (coat == null ? species.side() : .19f + .72f * species.side());
            float xMin = -extend(open, Direction.WEST, side, seed);
            float xMax = 1 + extend(open, Direction.EAST, side, seed >>> 4);
            float az = -extend(open, Direction.NORTH, side, seed >>> 8);
            float bz = 1 + extend(open, Direction.SOUTH, side, seed >>> 12);
            float ax = reverse ? xMax : xMin;
            float bx = reverse ? xMin : xMax;
            float low = -extend(open, Direction.DOWN, species.down() * size, seed >>> 16);
            float high = 1 + extend(open, Direction.UP, species.up() * size, seed >>> 20);
            if (snow) high = .9375f;
            float lean = CFG.variation * (((seed >>> 6) & 15) - 7.5f) * .024f;
            int rotation = seed >>> 30;
            if (coat == null) {
                emit(out, sprite, tint, seed, rotation, ax, bx, az, bz, high, low, lean);
            } else {
                // Keep snow at the top even when the original tuft would be rotated.
                int mirror = (seed & 16) == 0 ? 3 : 0;
                lean *= .42f;
                emit(out, coat.green(), tint, seed, mirror, ax, bx, az, bz, high, low, lean);
                emit(out, coat.white(), -1, seed, mirror, ax, bx, az, bz, high, low, lean);
            }
        }

        private static void emit(QuadEmitter out, TextureAtlasSprite sprite, int tint, int seed, int rotation,
                                 float ax, float bx, float az, float bz, float high, float low, float lean) {
            for (int face = 0; face < 2; face++) {
                for (int i = 0; i < 4; i++) {
                    int corner = face == 0 ? i : 3 - i;
                    boolean top = corner == 0 || corner == 3;
                    float shift = top ? lean : -lean;
                    float along = corner < 2 ? Math.max(0, shift) : 1 + Math.min(0, shift);
                    int uv = (rotation + ((seed & 16) == 0 ? -corner : corner)) & 3;
                    out.pos(i, ax + (bx - ax) * along, top ? high : low, az + (bz - az) * along)
                       .uv(i, sprite.getU(uv < 2 ? .001f : .999f), sprite.getV(uv == 0 || uv == 3 ? .001f : .999f))
                       .color(i, -1);
                }
                out.tintIndex(tint).chunkLayer(ChunkSectionLayer.CUTOUT).emit();
            }
        }
    }
}
