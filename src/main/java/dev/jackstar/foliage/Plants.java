package dev.jackstar.foliage;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.LoggerFactory;

final class Plants extends WrapperBlockStateModel {
    private static final Settings CFG = Settings.INSTANCE;
    private final TextureAtlasSprite base;
    private final TextureAtlasSprite[] phases;

    private Plants(BlockStateModel model, TextureAtlasSprite base, TextureAtlasSprite[] phases) {
        super(model);
        this.base = base;
        this.phases = phases;
    }

    private static Breeze.Kind kind(String path) {
        return switch (path) {
            case "block/seagrass", "block/tall_seagrass_top", "block/tall_seagrass_bottom" ->
                CFG.seaCurrent ? Breeze.Kind.WATER : null;
            case "block/short_grass", "block/tall_grass_bottom", "block/tall_grass_top",
                 "block/fern", "block/large_fern_top", "block/large_fern_bottom" ->
                CFG.grassWind ? Breeze.Kind.GRASS : null;
            case "block/poppy", "block/dandelion", "block/blue_orchid", "block/allium", "block/azure_bluet",
                 "block/red_tulip", "block/white_tulip", "block/pink_tulip", "block/orange_tulip",
                 "block/oxeye_daisy", "block/cornflower", "block/lily_of_the_valley", "block/wither_rose" ->
                CFG.flowerWind ? Breeze.Kind.FLOWER : null;
            default -> null;
        };
    }

    private static Identifier id(String path, int i) {
        return Identifier.fromNamespaceAndPath("betterfoliage_remastered", path + "_phase_" + i);
    }

    static void register(ResourceManager resources, SpriteSource.Output output) {
        resources.listResources("textures/block", key -> key.getNamespace().equals("minecraft")
                && key.getPath().endsWith(".png")).forEach((key, file) -> {
            String path = SpriteSource.TEXTURE_ID_CONVERTER.fileToId(key).getPath();
            var type = kind(path);
            if (type == null) return;
            for (int i = 0; i < 4; i++) {
                int phase = i;
                var sprite = id(path, i);
                output.add(sprite, loader -> {
                    try (var input = file.open()) {
                        var image = NativeImage.read(input);
                        int width = image.getWidth();
                        if (type == Breeze.Kind.WATER && width == 16 &&
                                image.getHeight() == width * (path.equals("block/seagrass") ? 18 : 19)) {
                            // The vanilla sheets also animate their last row. Keep the anchor still.
                            if (!path.endsWith("_top")) {
                                for (int y = 2 * width - 1; y < image.getHeight(); y += width)
                                    for (int x = 0; x < width; x++)
                                        image.setPixel(x, y, image.getPixel(x, width - 1));
                            }
                            return Breeze.water(sprite, image, phase);
                        }
                        try (image) {
                            if (type == Breeze.Kind.WATER || width < 2 || width > 32 || image.getHeight() != width) return null;
                            return Breeze.wind(sprite, image, type, phase, path);
                        }
                    } catch (IOException | RuntimeException e) {
                        LoggerFactory.getLogger("betterfoliage_remastered").warn("Skipping {}", path, e);
                        return null;
                    }
                });
            }
        });
    }

    static BlockStateModel wrap(BlockStateModel model, MaterialBaker materials) {
        var original = model.particleMaterial().sprite();
        var name = original.contents().name();
        String path = name.getPath();
        var type = kind(path);
        if (!name.getNamespace().equals("minecraft") || type == null ||
                original.isAnimated() != (type == Breeze.Kind.WATER)) return model;
        var variants = new TextureAtlasSprite[4];
        for (int i = 0; i < variants.length; i++) {
            var id = id(path, i);
            var sprite = materials.get(new Material(id), id::toString).sprite();
            if (!(sprite.contents() instanceof Breeze)) return model;
            variants[i] = sprite;
        }
        return new Plants(model, original, variants);
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }

    @Override
    public void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                          RandomSource random, Predicate<Direction> cull) {
        // Identical column key for upper and lower halves, including across section boundaries.
        int hash = pos.getX() * 0x9e3779b9 + pos.getZ() * 0x50e52d13;
        var target = phases[(hash ^ (hash >>> 13)) & 3];
        out.pushTransform(q -> {
            for (int i = 0; i < 4; i++) {
                if (q.u(i) < base.getU0() || q.u(i) > base.getU1()
                        || q.v(i) < base.getV0() || q.v(i) > base.getV1()) return true;
            }
            for (int i = 0; i < 4; i++) {
                q.uv(i, target.getU((q.u(i) - base.getU0()) / (base.getU1() - base.getU0())),
                        target.getV((q.v(i) - base.getV0()) / (base.getV1() - base.getV0())));
            }
            return true;
        });
        try {
            super.emitQuads(out, view, pos, state, random, cull);
        } finally {
            out.popTransform();
        }
    }
}
