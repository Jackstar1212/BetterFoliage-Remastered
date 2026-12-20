package dev.jackstar.foliage;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.ArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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
    private final Layer[] layers;
    private final boolean pot, bed, upper;
    private final TextureAtlasSprite blade;
    private final String plant;

    private record Layer(TextureAtlasSprite base, TextureAtlasSprite[] phases, Breeze.Kind type, int tint) {}

    private Plants(BlockStateModel model, Layer[] layers, String plant, boolean pot, boolean bed,
                   boolean upper, TextureAtlasSprite blade) {
        super(model);
        this.layers = layers;
        this.plant = plant;
        this.pot = pot;
        this.bed = bed;
        this.upper = upper;
        this.blade = blade;
    }

    private static Breeze.Kind kind(String path) {
        return switch (path) {
            case "block/kelp", "block/kelp_plant", "block/seagrass", "block/tall_seagrass_top", "block/tall_seagrass_bottom" -> Breeze.Kind.WATER;
            case "block/short_grass", "block/tall_grass_bottom", "block/tall_grass_top",
                 "block/fern", "block/large_fern_top", "block/large_fern_bottom", "block/bush",
                 "block/firefly_bush", "block/firefly_bush_emissive" -> Breeze.Kind.GRASS;
            case "block/short_dry_grass", "block/tall_dry_grass", "block/dead_bush" -> Breeze.Kind.DRY;
            case "block/azalea_side", "block/flowering_azalea_side", "block/potted_azalea_bush_side",
                 "block/potted_flowering_azalea_bush_side", "block/bamboo_singleleaf", "block/bamboo_stage0",
                 "block/mangrove_propagule" -> Breeze.Kind.SAPLING;
            case "block/poppy", "block/dandelion", "block/blue_orchid", "block/allium", "block/azure_bluet",
                 "block/red_tulip", "block/white_tulip", "block/pink_tulip", "block/orange_tulip",
                 "block/oxeye_daisy", "block/cornflower", "block/lily_of_the_valley", "block/wither_rose",
                 "block/golden_dandelion", "block/torchflower", "block/cactus_flower",
                 "block/open_eyeblossom", "block/open_eyeblossom_emissive", "block/closed_eyeblossom",
                 "block/sunflower_bottom", "block/sunflower_top", "block/lilac_bottom", "block/lilac_top",
                 "block/rose_bush_bottom", "block/rose_bush_top", "block/peony_bottom", "block/peony_top",
                 "block/pitcher_crop_bottom_stage_4", "block/pitcher_crop_top_stage_4" -> Breeze.Kind.FLOWER;
            default -> path.endsWith("_sapling") ? Breeze.Kind.SAPLING : null;
        };
    }

    private static boolean motion(Breeze.Kind type) {
        return switch (type) {
            case WATER -> CFG.seaCurrent;
            case FLOWER -> CFG.flowerWind;
            case SAPLING -> CFG.saplingWind;
            case GRASS, DRY -> CFG.grassWind;
            default -> false;
        };
    }

    private static boolean needed(Breeze.Kind type) {
        return motion(type) || (CFG.potWind && type != Breeze.Kind.WATER);
    }

    private static int copies(Breeze.Kind type) {
        return type == Breeze.Kind.WATER ? Breeze.STREAMS : Breeze.PHASES + 1;
    }

    private static Identifier id(String path, int i) {
        return Identifier.fromNamespaceAndPath("betterfoliage_remastered", path + "_phase_" + i);
    }

    static void register(ResourceManager resources, SpriteSource.Output output) {
        resources.listResources("textures/block", key -> key.getNamespace().equals("minecraft")
                && key.getPath().endsWith(".png")).forEach((key, file) -> {
            String path = SpriteSource.TEXTURE_ID_CONVERTER.fileToId(key).getPath();
            var type = kind(path);
            if (type == null || !needed(type) || (path.startsWith("block/kelp") && !CFG.kelpCurrent)) return;
            if (type == Breeze.Kind.WATER) {
                try {
                    var meta = file.metadata().getSection(net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.TYPE);
                    if (meta.isEmpty() || meta.get().frames().isPresent() || meta.get().interpolatedFrames()
                            || meta.get().defaultFrameTime() != 2) return;
                } catch (IOException | RuntimeException e) {
                    LoggerFactory.getLogger("betterfoliage_remastered").warn("Skipping {}", path, e);
                    return;
                }
            }
            for (int i = motion(type) ? 0 : Breeze.PHASES; i < copies(type); i++) {
                int phase = i;
                var sprite = id(path, i);
                output.add(sprite, loader -> {
                    try (var input = file.open()) {
                        var image = NativeImage.read(input);
                        try {
                            return load(sprite, image, type, phase, path);
                        } catch (RuntimeException | Error e) {
                            image.close();
                            throw e;
                        }
                    } catch (IOException | RuntimeException e) {
                        LoggerFactory.getLogger("betterfoliage_remastered").warn("Skipping {}", path, e);
                        return null;
                    }
                });
            }
        });
    }

    private static Breeze load(Identifier sprite, NativeImage image, Breeze.Kind type, int phase, String path) {
        int width = image.getWidth();
        if (type == Breeze.Kind.WATER && width == 16 &&
                image.getHeight() == width * (path.startsWith("block/kelp") ? 20 : path.equals("block/seagrass") ? 18 : 19)) {
            // The vanilla sheets also animate their last row. Keep the anchor still.
            if (!path.endsWith("_top") && !path.startsWith("block/kelp")) {
                for (int y = 2 * width - 1; y < image.getHeight(); y += width)
                    for (int x = 0; x < width; x++)
                        image.setPixel(x, y, image.getPixel(x, width - 1));
            }
            return Breeze.water(sprite, image, phase);
        }
        Breeze result = null;
        if (type != Breeze.Kind.WATER && width >= 2 && width <= 32 && image.getHeight() == width) {
            result = Breeze.wind(sprite, image, type, phase, path);
        }
        image.close();
        return result;
    }

    static BlockStateModel wrap(BlockStateModel model, BlockState state, MaterialBaker materials) {
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!key.getNamespace().equals("minecraft")) return model;
        String block = key.getPath();
        if (block.equals("bamboo") || block.equals("vine") || block.equals("hanging_roots")
                || block.equals("cave_vines") || block.equals("cave_vines_plant")) {
            return Hanging.wrap(model, state, materials);
        }
        boolean pot = block.startsWith("potted_");
        String plant = pot ? block.substring(7) : block;
        boolean bed = plant.equals("pink_petals") || plant.equals("wildflowers");
        if (plant.startsWith("kelp") && !CFG.kelpCurrent) return model;
        if (!bed && kind("block/" + plant) == null && !switch (plant) {
            case "tall_grass", "large_fern", "tall_seagrass", "lilac", "sunflower", "rose_bush", "peony",
                 "pitcher_plant", "azalea", "flowering_azalea", "azalea_bush", "flowering_azalea_bush",
                 "bamboo" -> true;
            default -> false;
        }) return model;
        var parts = new ArrayList<BlockStateModelPart>();
        model.collectParts(RandomSource.create(0), parts);
        var layers = new ArrayList<Layer>();
        for (var part : parts) {
            for (var face : part.getQuads(null)) {
                var info = face.materialInfo();
                var base = info.sprite();
                var name = base.contents().name();
                if (!name.getNamespace().equals("minecraft") || layers.stream().anyMatch(l -> l.base == base)) continue;
                var type = kind(name.getPath());
                if (type == null || base.isAnimated() != (type == Breeze.Kind.WATER)) continue;
                int size = base.contents().width();
                if (size < 2 || size > 32 || size != base.contents().height()) continue;
                if (type == Breeze.Kind.WATER) {
                    int frames = name.getPath().startsWith("block/kelp") ? 20 : name.getPath().equals("block/seagrass") ? 18 : 19;
                    if (size != 16 || base.contents().getUniqueFrames().size() != frames) continue;
                }
                boolean animate = pot ? CFG.potWind : motion(type);
                var variants = new TextureAtlasSprite[animate ? copies(type) : 0];
                for (int i = pot ? Breeze.PHASES : 0; i < variants.length; i++) {
                    var id = id(name.getPath(), i);
                    var sprite = materials.get(new Material(id), id::toString).sprite();
                    if (!(sprite.contents() instanceof Breeze)) {
                        variants = new TextureAtlasSprite[0];
                        break;
                    }
                    variants[i] = sprite;
                }
                layers.add(new Layer(base, variants, type, info.tintIndex()));
            }
        }
        if (!bed && layers.isEmpty()) return model;
        boolean upper = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
            && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
        var type = bed ? Breeze.Kind.FLOWER : layers.getFirst().type;
        boolean detail = !upper && (pot ? CFG.potDetail : switch (type) {
            case GRASS, DRY -> CFG.grassDetail;
            case FLOWER -> CFG.flowerDetail;
            case SAPLING -> CFG.saplingDetail;
            default -> false;
        });
        if (plant.equals("cactus_flower") || plant.equals("bamboo") || plant.equals("dead_bush")) detail = false;
        if (!detail && layers.stream().noneMatch(l -> l.phases.length > 0)) return model;
        TextureAtlasSprite blade = null;
        if (detail) {
            if (type == Breeze.Kind.FLOWER || plant.contains("azalea")) {
                // A green frond adds volume without repeating petals or the flower head.
                var id = Identifier.parse("minecraft:block/fern");
                blade = materials.get(new Material(id), id::toString).sprite();
                if (!blade.contents().name().equals(id)) blade = null;
            } else {
                blade = layers.getFirst().base;
            }
        }
        return new Plants(model, layers.toArray(Layer[]::new), plant, pot, bed, upper, blade);
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }

    static int column(int x, int z) {
        int h = x * 0x9e3779b9 + z * 0x50e52d13;
        h = (h ^ (h >>> 16)) * 0x7feb352d;
        return (h ^ (h >>> 15)) & Integer.MAX_VALUE;
    }

    private int phase(BlockAndTintGetter view, BlockPos pos, int seed) {
        if (layers[0].type == Breeze.Kind.WATER) {
            // Four disjoint sets guarantee that even diagonal neighbours never share a clock.
            int tile = (pos.getX() & 1) | ((pos.getZ() & 1) << 1);
            return (5 * (tile + 4 * (seed % (Breeze.STREAMS / 4)))) % Breeze.STREAMS;
        }
        int sky = CFG.shelter ? view.getBrightness(LightLayer.SKY, upper ? pos.below() : pos) : 15;
        if (sky <= (pot ? 12 : 9)) return -1;
        int phase = Breeze.phase(pos.getX(), pos.getZ(), seed);
        return pot || sky < 15 ? Breeze.PHASES : phase;
    }

    // Use the water in the upper cell for both sides of each joint. A root
    // vertex never moves, and the two sections can be meshed independently.
    private Vec3 joint(BlockAndTintGetter view, BlockPos pos, boolean kelp) {
        var fluid = view.getFluidState(pos);
        if (fluid.isEmpty()) return Vec3.ZERO;
        var flow = fluid.getFlow(view, pos);
        return flow.scale(CFG.flowStrength * (kelp ? .13 : .09));
    }

    private boolean continues(BlockState state) {
        return state.is(Blocks.KELP_PLANT) || state.is(Blocks.KELP);
    }

    @Override
    public void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                          RandomSource random, Predicate<Direction> cull) {
        boolean water = !bed && layers[0].type == Breeze.Kind.WATER;
        boolean skipWind = !water && (bed || Breeze.shaderWind() || layers[0].phases.length == 0);
        if (skipWind && blade == null) {
            super.emitQuads(out, view, pos, state, random, cull);
            return;
        }
        // Both halves sample the same root section, even at a vertical section boundary.
        int detail = Detail.level(upper ? pos.below() : pos);
        if (!water && detail > 0) {
            super.emitQuads(out, view, pos, state, random, cull);
            return;
        }
        int seed = column(pos.getX(), pos.getZ());
        int phase = skipWind ? -1 : phase(view, pos, seed);
        boolean transform = phase >= 0 && layers[0].phases.length > 0;
        if (transform) {
            boolean current = water && CFG.flowStrength > 0 && Breeze.allowCurrent();
            boolean kelp = current && plant.startsWith("kelp");
            // Each joint belongs to the lower segment's detail tier. The upper
            // segment can live across a section boundary at a different tier.
            boolean nearTop = current && detail == 0;
            boolean nearBase = kelp && (pos.getY() & 15) == 0 ? Detail.level(pos.below()) == 0 : nearTop;
            boolean joined = upper || (kelp && nearBase && view.getBlockState(pos.below()).is(Blocks.KELP_PLANT));
            boolean nextCell = nearTop && (kelp ? continues(view.getBlockState(pos.above()))
                : !upper && plant.equals("tall_seagrass"));
            Vec3 bottom = joined && nearBase ? joint(view, pos, kelp) : Vec3.ZERO;
            Vec3 top = !nearTop ? Vec3.ZERO : nextCell ? joint(view, pos.above(), kelp)
                : (joined && nearBase ? bottom : joint(view, pos, kelp)).scale(1.45);
            boolean bend = bottom != Vec3.ZERO || top != Vec3.ZERO;
            out.pushTransform(q -> {
                next: for (Layer layer : layers) {
                    if (layer.phases.length == 0) continue;
                    var base = layer.base;
                    for (int i = 0; i < 4; i++) {
                        if (q.u(i) < base.getU0() || q.u(i) > base.getU1()
                                || q.v(i) < base.getV0() || q.v(i) > base.getV1()) continue next;
                    }
                    var target = layer.phases[phase];
                    for (int i = 0; i < 4; i++) {
                        if (bend) {
                            Vec3 delta = q.y(i) > .5f ? top : bottom;
                            q.pos(i, q.x(i) + (float) delta.x, q.y(i), q.z(i) + (float) delta.z);
                        }
                        q.uv(i, target.getU((q.u(i) - base.getU0()) / (base.getU1() - base.getU0())),
                                target.getV((q.v(i) - base.getV0()) / (base.getV1() - base.getV0())));
                    }
                    break;
                }
                return true;
            });
        }
        try {
            super.emitQuads(out, view, pos, state, random, cull);
        } finally {
            if (transform) out.popTransform();
        }
        if (blade == null || detail != 0) return;
        if (bed) {
            int count = state.getValue(BlockStateProperties.FLOWER_AMOUNT);
            int turn = state.getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue();
            for (int i = 0; i < count; i++) {
                int corner = (turn + 2 - i) & 3;
                frond(out, seed + i, (corner == 0 || corner == 3) ? .25f : .75f, corner < 2 ? .25f : .75f,
                    .01f, .16f, .22f, 1, -1);
            }
            return;
        }
        var primary = layers[0];
        boolean flower = primary.type == Breeze.Kind.FLOWER;
        boolean shrub = primary.type == Breeze.Kind.SAPLING;
        boolean fern = plant.contains("fern");
        boolean crown = plant.contains("azalea");
        float y = crown ? .52f : pot ? .32f : .012f;
        float h = (flower ? .27f : shrub ? .62f : fern ? .71f : .53f) * (.85f + ((seed >>> 9) & 7) * .035f);
        float width = flower ? .46f : shrub ? .94f : .85f;
        int tint = flower || crown ? -1 : primary.tint;
        int color = flower || crown ? 0xff77ae51 : -1;
        for (int i = 0; i < (fern || shrub ? 2 : 1); i++) {
            frond(out, seed + i * 64, .5f, .5f, y, h * (pot ? .68f : 1),
                width * (pot ? .66f : 1), tint, color);
        }
    }

    private void frond(QuadEmitter out, int seed, float x, float z, float y, float h, float width, int tint, int color) {
        double angle = (seed & 255) * Math.PI / 128;
        float dx = (float) Math.cos(angle) * width * .5f;
        float dz = (float) Math.sin(angle) * width * .5f;
        float spread = (seed & 256) == 0 ? .32f : -.32f;
        for (int face = 0; face < 2; face++) {
            for (int i = 0; i < 4; i++) {
                int c = face == 0 ? i : 3 - i;
                boolean top = c == 0 || c == 3;
                float sign = (c < 2 ? -1 : 1) * (top ? 1 : .55f);
                float shift = top ? spread : 0;
                out.pos(i, x + dx * sign - dz * shift, top ? y + h : y, z + dz * sign + dx * shift)
                    .uv(i, blade.getU(c < 2 ? .06f : .94f), blade.getV(top ? .13f : .995f))
                    .color(i, color);
            }
            out.tintIndex(tint).chunkLayer(ChunkSectionLayer.CUTOUT).emit();
        }
    }
}
