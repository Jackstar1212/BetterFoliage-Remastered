package dev.jackstar.foliage;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

/** Track only sections that emitted vegetation. Never retain a render view or baked model. */
final class Detail {
    private static final Settings CFG = Settings.INSTANCE;
    private static final ConcurrentHashMap<Long, Integer> sections = new ConcurrentHashMap<>();
    private static volatile BlockPos observer;
    private static WeakReference<ClientLevel> previousWorld = new WeakReference<>(null);
    private static int step;
    private static boolean pending;
    private static Iterator<Long> scan;
    private static final ThreadLocal<Last> cache = ThreadLocal.withInitial(Last::new);

    private static final class Last {
        long key;
        BlockPos origin;
        int level;
    }

    static int level(BlockPos pos) {
        BlockPos origin = observer;
        if (origin == null) return 0;
        long key = SectionPos.asLong(pos);
        Last last = cache.get();
        if (last.origin != origin || last.key != key) {
            last.origin = origin;
            last.key = key;
            Integer previous = sections.get(key);
            last.level = tier(origin, key, previous == null ? -1 : previous);
            if (previous == null || previous != last.level) sections.put(key, last.level);
        }
        return last.level;
    }

    private static int tier(BlockPos p, long key, int previous) {
        double dx = SectionPos.x(key) * 16 + 8 - p.getX();
        double dy = SectionPos.y(key) * 16 + 8 - p.getY();
        double dz = SectionPos.z(key) * 16 + 8 - p.getZ();
        double squared = dx * dx + dy * dy + dz * dz;
        int near = CFG.detailDistance + (previous == 0 ? 8 : 0);
        int far = CFG.detailDistance * 2 + (previous == 1 ? 8 : 0);
        return squared <= near * near ? 0 : squared <= far * far ? 1 : 2;
    }

    static void install() {
        if (!CFG.distanceDetail) return;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ClientLevel world = mc.level;
            if (previousWorld.get() != world) {
                previousWorld = new WeakReference<>(world);
                observer = null;
                sections.clear();
                scan = null;
                pending = false;
            }
            if (world == null || mc.getCameraEntity() == null) return;
            BlockPos p = mc.getCameraEntity().blockPosition();
            if (observer == null || observer.distSqr(p) >= 64) {
                observer = new BlockPos(p.getX(), p.getY(), p.getZ());
                pending = true;
            }
            if (scan == null && !pending) return;
            if (++step % 2 != 0) return;
            // Continue the current pass even if the camera moves again. Another
            // pass uses the latest origin for entries we have already visited.
            if (scan == null) {
                scan = sections.keySet().iterator();
                pending = false;
            }
            int budget = 4;
            int checks = 1024;
            while (checks-- > 0 && scan.hasNext()) {
                Long key = scan.next();
                Integer previous = sections.get(key);
                if (previous == null) continue;
                int x = SectionPos.x(key), y = SectionPos.y(key), z = SectionPos.z(key);
                if (!world.getChunkSource().hasChunk(x, z)) {
                    sections.remove(key, previous);
                    continue;
                }
                int target = tier(observer, key, previous);
                if (target == previous || !sections.replace(key, previous, target)) continue;
                // The upper half of a plant rooted at y=15 may live one section above.
                world.setSectionRangeDirty(x, y, z, x, y + 1, z);
                if (--budget == 0) break;
            }
            if (!scan.hasNext()) scan = null;
        });
    }
}
