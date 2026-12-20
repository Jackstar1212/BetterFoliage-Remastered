package dev.jackstar.foliage;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

/** Untinted snow and tinted foliage share a silhouette and a wind phase. */
record Snow(TextureAtlasSprite green, TextureAtlasSprite white, TextureAtlasSprite fringe) {
    private static final Identifier SNOW = Identifier.parse("minecraft:textures/block/snow.png");
    private static final int LEVELS = 4;
    private static final int GREEN = 0, WHITE = 1, FRINGE = 2;

    private static Identifier id(Identifier base, int level, int part) {
        return Identifier.fromNamespaceAndPath("betterfoliage_remastered",
            base.getPath() + "_snow_" + level + "_" + part);
    }

    static void register(ResourceManager resources, SpriteSource.Output output, Identifier base, Resource leaf) {
        if (!Settings.INSTANCE.snow || Settings.INSTANCE.snowAmount == 0 || resources.getResource(SNOW).isEmpty()) return;
        for (int i = 0; i < LEVELS; i++) {
            int level = i;
            var mask = Clusters.maskId((Species.of(base.getPath()).mask() + level) % 3);
            for (int j = 0; j <= FRINGE; j++) {
                int part = j;
                var key = id(base, level, part);
                output.add(key, loader -> {
                    try (var stream = leaf.open(); var image = NativeImage.read(stream)) {
                        int size = image.getWidth();
                        if (size < 2 || size > 32 || size != image.getHeight()) return null;
                        try (var m = resources.open(mask); var alpha = NativeImage.read(m);
                             var s = resources.open(SNOW); var snow = NativeImage.read(s)) {
                            return generate(key, image, alpha, snow, level, part, base.hashCode() & 3);
                        }
                    } catch (IOException | RuntimeException e) {
                        LoggerFactory.getLogger("betterfoliage_remastered").warn("Skipping {}", key, e);
                        return null;
                    }
                });
            }
        }
    }

    private static SpriteContents generate(Identifier key, NativeImage leaf, NativeImage mask,
                                            NativeImage snow, int level, int part, int phase) {
        int size = leaf.getWidth();
        int n = part == FRINGE ? size : size * 2;
        var pixels = new NativeImage(n, n, false);
        try {
            for (int x = 0; x < n; x++) {
                // Broad lobes with a broken, pixel-sized lower edge.
                int column = x * 16 / n;
                double lip = (.085 + .088 * level + (part == FRINGE ? 0 : .16))
                    * Settings.INSTANCE.snowAmount + .078 * Math.sin(column * 1.35 + phase)
                    + .046 * Math.cos(column * 3.7);
                for (int y = 0; y < n; y++) {
                    int color = leaf.getPixel(x % size, y % size);
                    if (part != FRINGE) color &= mask.getPixel(x * mask.getWidth() / n, y * mask.getHeight() / n) | 0xffffff;
                    double noise = ((x * 31 + y * 17 + x * y * 7) & 15) / 80.0 - .09;
                    boolean covered = (y + .5) / n < lip + noise;
                    int value = 0;
                    if (covered && part != GREEN) {
                        int ice = snow.getPixel((x % size) * snow.getWidth() / size,
                            (y % size) * snow.getHeight() / size);
                        value = (color & 0xff000000) | (ice & 0xffffff);
                    } else if (!covered && part == GREEN) value = color;
                    pixels.setPixel(x, y, value);
                }
            }
            if (part != FRINGE && Settings.INSTANCE.leafWind) {
                var wind = Breeze.wind(key, pixels, Breeze.Kind.LEAF, phase + Breeze.PHASES, "");
                pixels.close();
                return wind;
            }
            return new SpriteContents(key, new FrameSize(n, n), pixels);
        } catch (RuntimeException | Error e) {
            pixels.close();
            throw e;
        }
    }

    static Snow[] bake(MaterialBaker materials, Identifier base, int size) {
        if (!Settings.INSTANCE.snow || Settings.INSTANCE.snowAmount == 0 || size < 2 || size > 32) return null;
        var result = new Snow[LEVELS];
        for (int i = 0; i < LEVELS; i++) {
            var sprites = new TextureAtlasSprite[3];
            for (int j = 0; j < sprites.length; j++) {
                var key = id(base, i, j);
                sprites[j] = materials.get(new Material(key), key::toString).sprite();
                if (!sprites[j].contents().name().equals(key)) return null;
            }
            result[i] = new Snow(sprites[GREEN], sprites[WHITE], sprites[FRINGE]);
        }
        return result;
    }

    static int level(int layers, int bias, int seed) {
        float scatter = ((seed & 15) - 7.5f) * .12f * Settings.INSTANCE.variation;
        return Math.clamp((int)Math.floor((layers - 1 + bias + scatter) / 2), 0, LEVELS - 1);
    }

    void edge(QuadEmitter out, Direction face, boolean flip) {
        out.square(face, 0, 0, 1, 1, -.003f);
        for (int i = 0; i < 4; i++) {
            out.uv(i, fringe.getU((i < 2) ^ flip ? .001f : .999f),
                fringe.getV(i == 0 || i == 3 ? .001f : .999f)).color(i, -1);
        }
        out.tintIndex(-1).chunkLayer(ChunkSectionLayer.CUTOUT).emit();
    }
}
