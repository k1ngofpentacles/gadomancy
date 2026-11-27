package dev.movingcastle.gadomancy.jar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import dev.movingcastle.gadomancy.Gadomancy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Mirrored jar networks (original {@code TileRemoteJar.JarNetwork}): an in-memory table id -> loaded jars, no saved data. A jar joins when
 * it loads (or is linked) and leaves when it unloads or is removed; any number of jars, in any dimensions, while loaded.
 *
 * <p><b>Balancing</b> (original {@code update()}): take the fullest and the emptiest jar (by amount; fullest = first of the maxima,
 * emptiest = last of the minima in join order); if they differ by more than 1 and the emptier takes the fullest's aspect (same aspect,
 * label permitting: another aspect or another label blocks the pair, as in the original), move essentia. The original moves 1 per 3 ticks;
 * on the host's 250-size jar (Q2 a, user 2026-11-27) it is {@link #STEP} per {@link #PERIOD} ticks, clamped to half the difference so
 * the pair never overshoots (a difference of 2 to {@link #STEP} x 2 moves what evens it out, never more).
 *
 * <p><b>No work when idle</b> (Q2 a): a network is only looked at after a member's contents change (or a member joins). A pass that moves
 * something changes contents, which queues the next pass {@link #PERIOD} ticks later; a pass that moves nothing queues nothing. With no
 * network pending the server tick returns at once.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class MirrorNetworks {
    /** Essentia moved per pass (the original's 1, scaled by the host jar's size: 250 / 64, rounded to 4; Q2 a). */
    public static final int STEP = 4;
    /** Ticks between passes of one network (the original's rate). */
    public static final int PERIOD = 3;

    private static final Map<UUID, Net> NETS = new HashMap<>();
    private static final Set<Net> PENDING = new LinkedHashSet<>();
    private static long now;

    private MirrorNetworks() {
    }

    private static final class Net {
        final UUID id;
        final List<GadoJarEntity> jars = new ArrayList<>();
        long nextRun;
        long lastRun = Long.MIN_VALUE / 2;
        long passes;
        boolean pending;

        Net(UUID id) {
            this.id = id;
        }
    }

    /** The jars currently in a network (loaded ones; a copy). */
    public static List<GadoJarEntity> members(UUID id) {
        Net net = NETS.get(id);
        return net == null ? List.of() : new ArrayList<>(net.jars);
    }

    public static void join(GadoJarEntity jar, UUID id) {
        Net net = NETS.computeIfAbsent(id, Net::new);
        if (!net.jars.contains(jar)) {
            net.jars.add(jar);
        }
        queue(net);
    }

    public static void leave(GadoJarEntity jar, UUID id) {
        if (id == null) {
            return;
        }
        Net net = NETS.get(id);
        if (net == null) {
            return;
        }
        net.jars.remove(jar);
        if (net.jars.isEmpty()) {
            NETS.remove(id);
            PENDING.remove(net);
        } else {
            queue(net);
        }
    }

    /** A member's contents changed: look at its network once. */
    public static void changed(GadoJarEntity jar) {
        UUID id = jar.networkId();
        Net net = id == null ? null : NETS.get(id);
        if (net != null) {
            queue(net);
        }
    }

    /** Whether any network waits for a pass (idle check for tests). */
    public static boolean anyPending() {
        return !PENDING.isEmpty();
    }

    /** How many balancing passes one network has had (tests: an even network adds none); 0 if the id is unknown. */
    public static long passCount(UUID id) {
        Net net = NETS.get(id);
        return net == null ? 0 : net.passes;
    }

    private static void queue(Net net) {
        if (net.jars.size() < 2) {
            return;
        }
        net.nextRun = Math.max(now + 1, net.lastRun + PERIOD);
        if (!net.pending) {
            net.pending = true;
            PENDING.add(net);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        now = event.getServer().getTickCount();
        if (PENDING.isEmpty()) {
            return;
        }
        List<Net> due = null;
        for (Net net : PENDING) {
            if (net.nextRun <= now) {
                if (due == null) {
                    due = new ArrayList<>();
                }
                due.add(net);
            }
        }
        if (due == null) {
            return;
        }
        for (Net net : due) {
            PENDING.remove(net);
            net.pending = false;
        }
        for (Net net : due) {
            net.lastRun = now;
            pass(net);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        NETS.clear();
        PENDING.clear();
    }

    /** One balancing pass; a transfer changes both jars' contents, which queues the next pass through {@link #changed}. */
    private static void pass(Net net) {
        net.passes++;
        net.jars.removeIf(jar -> jar.isRemoved() || jar.getLevel() == null || !jar.getLevel().isLoaded(jar.getBlockPos()));
        if (net.jars.size() < 2) {
            return;
        }
        GadoJarEntity fullest = null;
        GadoJarEntity emptiest = null;
        for (GadoJarEntity jar : net.jars) {
            if (fullest == null || jar.amount() > fullest.amount()) {
                fullest = jar;
            }
            if (emptiest == null || jar.amount() <= emptiest.amount()) {
                emptiest = jar;
            }
        }
        if (fullest == emptiest || emptiest.amount() + 1 >= fullest.amount()) {
            return;
        }
        ResourceKey<IAspect> key = fullest.aspectKey();
        if (key == null || emptiest.acceptsFromNetwork(key) <= 0) {
            return;
        }
        int step = Math.min(STEP, (fullest.amount() - emptiest.amount()) / 2);
        int moved = step - emptiest.addFromNetwork(key, step);
        if (moved > 0) {
            fullest.takeForNetwork(key, moved);
        }
    }
}
