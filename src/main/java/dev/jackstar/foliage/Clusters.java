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
    private static final MapCodec<Clusters> CODEC = MapCodec.unit(new Clusters());

    static void register() {
        Registry.register(BuiltInClientRegistries.SPRITE_SOURCE_TYPE,
            Identifier.fromNamespaceAndPath(ID, "clusters"), CODEC);
    }

    static Identifier id(Identifier base) {
        return Identifier.fromNamespaceAndPath(ID, base.getPath());
    }

    @Override
    public MapCodec<Clusters> codec() {
        return CODEC;
    }

    @Override
    public void run(ResourceManager resources, Output output) {
        var maskId = Identifier.fromNamespaceAndPath(ID, "leafmask_32_default.png");
        var files = resources.listResources("textures/block", name ->
            name.getNamespace().equals("minecraft") && name.getPath().endsWith("_leaves.png")
            && !name.getPath().contains("bamboo_"));
        files.forEach((path, resource) -> {
            var key = id(TEXTURE_ID_CONVERTER.fileToId(path));
            output.add(key, loader -> {
                try (var in = resource.open(); var image = NativeImage.read(in);
                     var maskIn = resources.open(maskId); var mask = NativeImage.read(maskIn)) {
                    int size = image.getWidth();
                    if (image.getHeight() != size || size > 512) return null;
                    return generate(key, image, mask, size);
                } catch (IOException | RuntimeException e) {
                    LoggerFactory.getLogger(ID).warn("Skipping foliage texture {}", path, e);
                    return null;
                }
            });
        });
    }

    // Better Foliage's tiled alpha mask, Copyright (c) 2014 octarine-noise.
    // See LICENSE-BetterFoliage.txt. Source pixels come from the active pack.
    private static SpriteContents generate(Identifier key, NativeImage image, NativeImage mask, int size) {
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
            return new SpriteContents(key, new FrameSize(width, width), pixels);
        } catch (RuntimeException e) {
            pixels.close();
            throw e;
        }
    }
}
