package dev.jackstar.foliage;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

/** Generated afresh for each block atlas. No world, model or texture references are cached. */
final class Clusters implements SpriteSource {
    private static final String ID = "betterfoliage_remastered";
    private static final String[] MASKS = {"default", "fine", "jumbled"};
    private static final MapCodec<Clusters> CODEC = MapCodec.unit(new Clusters());

    static void register() {
        Registry.register(BuiltInClientRegistries.SPRITE_SOURCE_TYPE,
            Identifier.fromNamespaceAndPath(ID, "clusters"), CODEC);
    }

    static int variants(int resolution) {
        // Keep high resolution packs from tripling an already large atlas allocation.
        return resolution <= 128 ? MASKS.length : 1;
    }

    static int count(int size) {
        return variants(size) * (Settings.INSTANCE.leafWind && size <= 32 ? 4 : 1);
    }

    static Identifier maskId(int index) {
        return Identifier.fromNamespaceAndPath(ID, "leafmask_32_" + MASKS[index] + ".png");
    }

    static Identifier id(Identifier base, int index) {
        return Identifier.fromNamespaceAndPath(ID, base.getPath() + "_" + MASKS[index % MASKS.length] + "_" + 2 * (index / MASKS.length));
    }

    @Override
    public MapCodec<Clusters> codec() {
        return CODEC;
    }

    @Override
    public void run(ResourceManager resources, Output output) {
        if (!Settings.INSTANCE.enabled) return;
        Plants.register(resources, output);
        if (Settings.INSTANCE.density == 0) return;
        var files = resources.listResources("textures/block", name ->
            name.getNamespace().equals("minecraft") && name.getPath().endsWith("_leaves.png")
            && !name.getPath().contains("bamboo_"));
        files.forEach((path, resource) -> {
            var base = TEXTURE_ID_CONVERTER.fileToId(path);
            int width;
            try (var input = resource.open()) {
                var info = net.minecraft.util.PngInfo.fromStream(input);
                width = info.width();
                if (width > 512 || info.height() != width) return;
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger(ID).warn("Skipping {}", path, e);
                return;
            }
            if (width >= 2 && width <= 32) Snow.register(resources, output, base, resource);
            for (int i = 0; i < count(width); i++) {
                int index = i;
                var maskId = maskId(i % MASKS.length);
                var key = id(base, i);
                output.add(key, loader -> {
                    try (var in = resource.open(); var image = NativeImage.read(in)) {
                        int size = image.getWidth();
                        if (image.getHeight() != size || size > 512 || index >= count(size)) return null;
                        try (var maskIn = resources.open(maskId); var mask = NativeImage.read(maskIn)) {
                            return generate(key, image, mask, size, 2 * (index / MASKS.length));
                        }
                    } catch (IOException | RuntimeException e) {
                        LoggerFactory.getLogger(ID).warn("Skipping foliage texture {}", path, e);
                        return null;
                    }
                });
            }
        });
    }

    // Better Foliage's tiled alpha mask, Copyright (c) 2014 octarine-noise.
    // See LICENSE-BetterFoliage.txt. Source pixels come from the active pack.
    private static SpriteContents generate(Identifier key, NativeImage image, NativeImage mask, int size, int phase) {
        int width = 2 * size;
        var pixels = new NativeImage(width, width, false);
        try {
            for (int y = 0; y < width; y++) {
                for (int x = 0; x < width; x++) {
                    int alpha = mask.getPixel(x * mask.getWidth() / width, y * mask.getHeight() / width);
                    int color = image.getPixel(x % size, y % size);
                    pixels.setPixel(x, y, color & (alpha | 0x00ffffff));
                }
            }
            if (Settings.INSTANCE.leafWind && size <= 32) {
                var animated = Breeze.wind(key, pixels, Breeze.Kind.LEAF, phase, "");
                pixels.close();
                return animated;
            }
            return new SpriteContents(key, new FrameSize(width, width), pixels);
        } catch (RuntimeException | Error e) {
            pixels.close();
            throw e;
        }
    }
}
