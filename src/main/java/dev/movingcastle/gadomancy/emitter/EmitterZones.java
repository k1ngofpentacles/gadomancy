package dev.movingcastle.gadomancy.emitter;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * The loaded emitters of each level, so every guard is a lookup in a (usually empty or missing) set and nothing scans a level that has no
 * emitter (the original kept one static list of every protector, client and server alike, and tested the world flag per entry).
 *
 * <p>Server thread only: block entities add themselves in {@code onLoad} and leave in {@code setRemoved}, the guards run in server events.
 * Levels are the keys (identity, weak), so a stopped integrated server cannot leak its emitters into the next world; the stop event clears the map anyway.
 */
@EventBusSubscriber(modid = dev.movingcastle.gadomancy.Gadomancy.MODID)
public final class EmitterZones {
    private static final Map<Level, Set<EnervationEmitterEntity>> LOADED = new WeakHashMap<>();

    private EmitterZones() {
    }

    static void add(EnervationEmitterEntity emitter) {
        Level level = emitter.getLevel();
        if (level != null && !level.isClientSide()) {
            LOADED.computeIfAbsent(level, l -> Collections.newSetFromMap(new IdentityHashMap<>())).add(emitter);
        }
    }

    static void remove(EnervationEmitterEntity emitter) {
        Level level = emitter.getLevel();
        if (level == null) {
            return;
        }
        Set<EnervationEmitterEntity> set = LOADED.get(level);
        if (set != null) {
            set.remove(emitter);
            if (set.isEmpty()) {
                LOADED.remove(level);
            }
        }
    }

    /** True when the level has at least one loaded emitter (the guards' first and usually only test). */
    public static boolean any(Level level) {
        return !level.isClientSide() && LOADED.containsKey(level);
    }

    /** True when the point is inside an active zone. */
    public static boolean contains(Level level, Vec3 point) {
        Set<EnervationEmitterEntity> set = LOADED.get(level);
        if (set != null) {
            for (EnervationEmitterEntity emitter : set) {
                AABB zone = emitter.zone();
                if (zone != null && zone.contains(point)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True when the box overlaps an active zone. */
    public static boolean intersects(Level level, AABB box) {
        Set<EnervationEmitterEntity> set = LOADED.get(level);
        if (set != null) {
            for (EnervationEmitterEntity emitter : set) {
                AABB zone = emitter.zone();
                if (zone != null && zone.intersects(box)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True when the entity's box overlaps an active zone. */
    public static boolean protects(Entity entity) {
        Level level = entity.level();
        return any(level) && intersects(level, entity.getBoundingBox());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LOADED.clear();
    }
}
