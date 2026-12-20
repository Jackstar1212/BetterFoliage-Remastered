package dev.jackstar.foliage;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** Select pre-baked frames once per tick, independent of the number of loaded blocks. */
public final class Breeze extends SpriteContents {
    public interface Control {
        void foliage$set(Breeze sprite);
    }

    enum Kind { LEAF, GRASS, FLOWER, SAPLING, DRY, WATER }
    private static final Settings CFG = Settings.INSTANCE;
    private static final int RADIUS = 3;
    static final int PHASES = 8;
    private static final double[] gust = new double[PHASES];

    // One wave travels 32 blocks east or 64 blocks south per period. Whole columns
    // share a phase so double plants and the two halves of a leaf never separate.
    static int phase(int x, int z, int seed) {
        if (!CFG.travelingWind) return seed & (PHASES - 1);
        int jitter = (seed >>> 8 & 3) - 1;
        return Math.floorDiv(2 * x + z + jitter, 8) & (PHASES - 1);
    }
    static final int STREAMS = 12;
    private static final double[] currents = new double[STREAMS];
    private static double clock, flow;
    private static long ticks;
    private static volatile boolean passive;

    static boolean shaderWind() {
        return passive;
    }

    static boolean allowCurrent() {
        return !passive || CFG.seaWithShaders;
    }
    private final Kind kind;
    private final int phase;
    private final int count;
    private final double response;

    private Breeze(Identifier id, NativeImage frames, Kind kind, int phase) {
        super(id, new FrameSize(frames.getWidth(), frames.getWidth()), frames,
            Optional.of(new AnimationMetadataSection(Optional.empty(), Optional.empty(),
                Optional.empty(), 1, false)), List.of(), Optional.empty());
        String path = id.getPath();
        response = path.contains("spruce_leaves") ? .65 : path.contains("birch_leaves") ? 1.17
            : path.contains("cherry_leaves") ? .82 : path.contains("fern") ? .78
            : path.contains("tall_grass") ? 1.18 : 1;
        this.kind = kind;
        this.phase = phase;
        count = frames.getHeight() / frames.getWidth();
    }

    static void install() {
        var shader = shaderCheck();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || client.isPaused()) return;
            boolean defer = CFG.deferToShaders && shader.getAsBoolean();
            if (defer != passive) {
                passive = defer;
                LoggerFactory.getLogger("betterfoliage_remastered").info("Defer land motion to shader pack: {} (seaWithShaders=" + CFG.seaWithShaders + ")", defer);
            }
            float rain = CFG.weather ? client.level.getRainLevel(1) : 0;
            float thunder = CFG.weather ? client.level.getThunderLevel(1) : 0;
            clock += .095 * CFG.windSpeed * (1 + .35 * rain + .25 * thunder);
            ticks++;
            flow += .5 * CFG.currentSpeed;
            // Shared slow surge plus independent rates. No accumulation error between tall halves.
            double surge = .83 * Math.sin(flow * .092);
            for (int i = 0; i < STREAMS; i++) {
                double rate = .874 + .023 * ((i * 7) % STREAMS);
                currents[i] = flow * rate + surge + 1.12 * Math.sin(flow * (.063 + .004 * i) + 2.4 * i);
            }
            double direction = .85 * Math.sin(clock * .19);
            double power = CFG.windStrength * (1 + rain * .55 + thunder * .45);
            for (int i = 0; i < gust.length; i++) {
                double angle = i * (2 * Math.PI / PHASES);
                double t = clock - angle;
                gust[i] = power * (direction + .87 * Math.sin(t)
                    + .31 * Math.sin(clock * 2.37 - 2 * angle) + .12 * Math.sin(clock * .6 + angle));
            }
        });
    }

    private static BooleanSupplier shaderCheck() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return () -> false;
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var method = api.getMethod("isShaderPackInUse");
            var get = api.getMethod("getInstance");
            return () -> {
                try { return (boolean) method.invoke(get.invoke(null)); }
                catch (ReflectiveOperationException | LinkageError e) { return true; }
            };
        } catch (ReflectiveOperationException | LinkageError e) {
            return () -> true;
        }
    }

    @Override
    public AnimationState createAnimationState(GpuBufferSlice slice, int levels) {
        var state = super.createAnimationState(slice, levels);
        ((Control) state).foliage$set(this);
        return state;
    }

    public int target() {
        if (kind == Kind.WATER) {
            if (!allowCurrent()) return (int) ((ticks / 2) % count);
            double t = currents[phase] + (double) phase * count / STREAMS;
            return Math.floorMod((long) Math.floor(t), count);
        }
        if (passive) return 0;
        double weight = switch (kind) {
            case FLOWER -> .67;
            case LEAF -> 1.15;
            case DRY -> .28;
            case SAPLING -> .58;
            default -> 1;
        };
        if (phase >= PHASES) weight *= .52;
        weight *= response;
        int shift = Math.clamp((int) Math.round(weight * gust[phase % PHASES]), -RADIUS, RADIUS);
        return shift < 0 ? RADIUS - shift : shift;
    }

    static Breeze water(Identifier id, NativeImage sheet, int phase) {
        return new Breeze(id, sheet, Kind.WATER, phase);
    }

    // Frame zero is the unmodified texture. Shared boundary rows use the same displacement.
    static Breeze wind(Identifier id, NativeImage src, Kind kind, int phase, String path) {
        int n = src.getWidth();
        var frames = new NativeImage(n, n * (2 * RADIUS + 1), false);
        try {
            for (int f = 0; f <= 2 * RADIUS; f++) {
                int offset = f <= RADIUS ? f : RADIUS - f;
                for (int y = 0; y < n; y++) {
                    double h = 1 - y / (n - 1.0);
                    if (path.endsWith("_bottom") || path.contains("bottom_stage")) h *= .5;
                    if (path.endsWith("_top") || path.contains("top_stage")) h = .5 + .5 * h;
                    if (kind == Kind.LEAF) h = Math.abs(2 * h - 1);
                    int dx = (int) Math.round(offset * h * n / (kind == Kind.LEAF ? 32.0 : 16.0));
                    for (int x = 0; x < n; x++) {
                        int u = x - dx;
                        frames.setPixel(x, f * n + y, u < 0 || u >= n ? 0 : src.getPixel(u, y));
                    }
                }
            }
            return new Breeze(id, frames, kind, phase);
        } catch (RuntimeException | Error e) {
            frames.close();
            throw e;
        }
    }
}
