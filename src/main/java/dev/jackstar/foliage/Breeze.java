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

    enum Kind { LEAF, GRASS, FLOWER, WATER }
    private static final Settings CFG = Settings.INSTANCE;
    private static final int RADIUS = 3;
    private static final double[] gust = new double[4];
    private static double clock, flow;
    private static long ticks;
    private static boolean passive;
    private final Kind kind;
    private final int phase;
    private final int count;

    private Breeze(Identifier id, NativeImage frames, Kind kind, int phase) {
        super(id, new FrameSize(frames.getWidth(), frames.getWidth()), frames,
            Optional.of(new AnimationMetadataSection(Optional.empty(), Optional.empty(),
                Optional.empty(), 1, false)), List.of(), Optional.empty());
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
                LoggerFactory.getLogger("betterfoliage_remastered").info("Defer vegetation motion to shader pack: {}", defer);
            }
            float rain = CFG.weather ? client.level.getRainLevel(1) : 0;
            float thunder = CFG.weather ? client.level.getThunderLevel(1) : 0;
            clock += .095 * CFG.windSpeed * (1 + .35 * rain + .25 * thunder);
            ticks++;
            flow += .5 * CFG.currentSpeed;
            double direction = .85 * Math.sin(clock * .19);
            double power = CFG.windStrength * (1 + rain * .55 + thunder * .45);
            for (int i = 0; i < gust.length; i++) {
                double t = clock + i * .67;
                gust[i] = power * (direction + .87 * Math.sin(t) + .31 * Math.sin(t * 2.37));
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
            if (passive) return (int) ((ticks / 2) % count);
            double t = flow + phase * count * .25;
            return Math.floorMod((long) (t + 1.3 * Math.sin(t * .16)), count);
        }
        if (passive) return 0;
        double weight = kind == Kind.FLOWER ? .67 : kind == Kind.LEAF ? 1.15 : 1;
        int shift = Math.clamp((int) Math.round(weight * gust[phase]), -RADIUS, RADIUS);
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
                    if (path.endsWith("_bottom")) h *= .5;
                    if (path.endsWith("_top")) h = .5 + .5 * h;
                    if (kind == Kind.LEAF) h = Math.abs(2 * h - 1);
                    int dx = (int) Math.round(offset * h * n / (kind == Kind.LEAF ? 32.0 : 16.0));
                    for (int x = 0; x < n; x++) {
                        int u = x - dx;
                        frames.setPixel(x, f * n + y, u < 0 || u >= n ? 0 : src.getPixel(u, y));
                    }
                }
            }
            return new Breeze(id, frames, kind, phase);
        } catch (RuntimeException e) {
            frames.close();
            throw e;
        }
    }
}
