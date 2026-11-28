package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.effect.instance.BoltInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import com.leclowndu93150.thaumaturge.content.particle.BoreDebrisParticleOptions;
import com.leclowndu93150.thaumaturge.content.particle.BoreSparkleParticleOptions;
import com.leclowndu93150.thaumaturge.content.particle.BurstParticleOptions;
import dev.movingcastle.gadomancy.network.GrowingNodeFxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The growing node's effects (the chief's look work, {@code docs/consults/gadomancy-g4-3-growing-node-fx.md}). The server sends
 * {@link GrowingNodeFxPayload} to the players within 32 blocks and {@link #handle} routes it here; nothing runs without a packet. The host draws
 * everything: its bolts ({@code BoltInstance}, as the manipulator's), its bore debris and sparkle particles (TC4's {@code boreDigFx}, as the
 * condenser's absorb) and its burst particle (TC4's {@code FXBurst}). The 1.5x node itself is {@code mixin/client/NodeRendererMixin}.
 * Where the original sent each one (Gadomancy 1.7.10, LGPL):
 * <ul>
 * <li>{@link #zap}: {@code TileExtendedNode.handleGrowingNodeSecond} (a zap, every 8 ticks per entity that rolls) and {@code VortexExplosion.update}
 * phase 0 and 1 (4 magic damage, 1 in 16 per tick per entity): {@code PacketTCNodeBolt} type 0 from the node's centre to the entity's head.</li>
 * <li>{@link #drain}: {@code GrowingNodeBehavior.updateBehavior} (every 3 ticks while preying): the bolt from the growing node's centre to the
 * prey's centre, and {@code PacketAnimationAbsorb} with the same two ends, 7 ticks. The drained point is a real host aspect orb (server).</li>
 * <li>{@link #vortexLightning}: {@code PacketStartAnimation} 1, every tick of phase 0, and in phase 1 once per eaten block of the previous tick plus 0 to 3
 * more. The target point is rolled by the server as {@code ExplosionHelper.vortexLightning} does it on the client (a point within 2 blocks
 * round the node).</li>
 * <li>{@link #burst}: {@code PacketStartAnimation} 2, 1 in 8 ticks in phase 0 and 1 in 4 in phase 1.</li>
 * <li>{@link #absorbBlock}: {@code PacketAnimationAbsorb} (7 ticks) for each block the explosion removes in phase 1: the original animates them.</li>
 * </ul>
 */
public final class GrowingNodeFx {
    /** TC4 bolt type 0: (0.6, 0.3, 0.6), additive. Colour and width as the manipulator's node bolts. */
    private static final int BOLT_COLOR = 0x994D99;
    private static final float BOLT_WIDTH = 0.2F;
    /** The original's absorb ran 7 ticks, one crumb a tick. All seven start at once here and spread out along the way on their own speeds. */
    private static final int ABSORB_CRUMBS = 7;

    private GrowingNodeFx() {
    }

    /** A node bolt from {@code from} (the node's centre) to {@code to} (the entity's head). */
    public static void zap(Level level, Vec3 from, Vec3 to) {
        if (level instanceof ClientLevel) {
            BeamManager.addBolt(new BoltInstance(from, to, BOLT_COLOR, BOLT_WIDTH, null));
        }
    }

    /**
     * The drain's bolt between the two nodes and the stream from the prey ({@code to}) into the growing node ({@code from}). The original's
     * stream was crumbs of the block at the prey's position, which is the node block (no texture of its own): sparkles in the bolt's colour here.
     */
    public static void drain(Level level, Vec3 from, Vec3 to) {
        if (!(level instanceof ClientLevel cl)) {
            return;
        }
        BeamManager.addBolt(new BoltInstance(from, to, BOLT_COLOR, BOLT_WIDTH, null));
        RandomSource r = cl.random;
        for (int i = 0; i < ABSORB_CRUMBS; i++) {
            cl.addParticle(new BoreSparkleParticleOptions(from.x, from.y, from.z, 0.6F, 0.3F, 0.6F), to.x + spread(r), to.y + spread(r),
                    to.z + spread(r), 0.0, 0.0, 0.0);
        }
    }

    /** A bolt from the node to a point near it. */
    public static void vortexLightning(Level level, Vec3 node, Vec3 to) {
        zap(level, node, to);
    }

    /** A burst at the node (original {@code Thaumcraft.proxy.burst} with a size of 1 to 3). */
    public static void burst(Level level, Vec3 node) {
        if (level instanceof ClientLevel cl) {
            cl.addParticle(new BurstParticleOptions(cl.random.nextInt(3) + 1), node.x, node.y, node.z, 0.0, 0.0, 0.0);
        }
    }

    /** Crumbs of {@code state} from the block's centre {@code from} into the node {@code node}, 7 ticks. */
    public static void absorbBlock(Level level, Vec3 from, Vec3 node, BlockState state) {
        if (!(level instanceof ClientLevel cl) || state.isAir()) {
            return;
        }
        RandomSource r = cl.random;
        for (int i = 0; i < ABSORB_CRUMBS; i++) {
            cl.addParticle(new BoreDebrisParticleOptions(state, node.x, node.y, node.z, 0.0, 0.0, 0.0), from.x + spread(r), from.y + spread(r),
                    from.z + spread(r), 0.0, 0.0, 0.0);
        }
    }

    /** A point within the block round its centre. */
    private static double spread(RandomSource r) {
        return r.nextFloat() - 0.5;
    }

    public static void handle(GrowingNodeFxPayload payload) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        switch (payload.kind()) {
            case GrowingNodeFxPayload.ZAP -> zap(level, payload.from(), payload.to());
            case GrowingNodeFxPayload.DRAIN -> drain(level, payload.from(), payload.to());
            case GrowingNodeFxPayload.VORTEX_LIGHTNING -> vortexLightning(level, payload.from(), payload.to());
            case GrowingNodeFxPayload.BURST -> burst(level, payload.from());
            case GrowingNodeFxPayload.ABSORB_BLOCK -> absorbBlock(level, payload.to(), payload.from(), Block.stateById(payload.arg()));
            default -> {
            }
        }
    }
}
