package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.client.effect.ClientEffects;
import com.leclowndu93150.thaumaturge.client.effect.FloatyLineRenderer;
import com.leclowndu93150.thaumaturge.client.effect.LateWorldRenderQueue;
import com.leclowndu93150.thaumaturge.client.effect.instance.BoltInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import dev.movingcastle.gadomancy.network.ManipulatorFxPayload;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The node manipulator's effects (the chief's look work). The server sends {@link ManipulatorFxPayload} to the players within 32 blocks and
 * {@link #handle} plays it; nothing here runs without a packet, and the drain lines are drawn by {@link NodeManipulatorRenderer} only while a
 * line is alive. From the original's {@code TileNodeManipulator} and its packets (LGPL), with {@code m} the manipulator's block:
 * <ul>
 * <li>{@link #drain}: {@code PacketTCWispyLine} (TC4 {@code drawFloatyLine}, the host's {@code FloatyLineRenderer}): 40 ticks, the primal's colour,
 * from the wand up 0.6 to 0.9 of a block.</li>
 * <li>{@link #pulse} and {@link #formed}: {@code PacketStartAnimation} 3 = {@code UtilsFX.doRuneEffects} with the red set: twenty runes drifting up
 * round the block, at the manipulator every 16th work tick and at each pillar once when the multiblock forms.</li>
 * <li>{@link #bolt}: {@code PacketTCNodeBolt} type 0 from the node (m + 0.5, +2.5, +0.5) to the pillar's tip at (+-0.7, -0.6, +-0.7) from it:
 * pillar 0 = (+,+), 1 = (-,+), 2 = (-,-), 3 = (+,-).</li>
 * <li>{@link #result}: {@code PacketStartAnimation} 4 = {@code doSparkleEffectsAround}: ten sparkles on the node's block and on each neighbour.</li>
 * </ul>
 */
public final class ManipulatorFx {
    /** The original's {@code RUNE_COLORS_RED}. */
    private static final int[] RUNES = {0xB60707, 0xEE3702, 0xF37B20, 0xFF6722, 0xFF6D30, 0xFF0000};
    /** TC4 bolt type 0: (0.6, 0.3, 0.6), additive. Width as the condenser's bolts (the same TC4 constructor numbers). */
    private static final int BOLT_COLOR = 0x994D99;
    private static final float BOLT_WIDTH = 0.2F;
    private static final int LINE_TICKS = 40;
    /** Our wand floats 0.2 above where TC4's pedestal held it, so the line starts there (original 0.8). */
    private static final double LINE_FROM = 1.0;

    /** A live drain line of one primal over one manipulator. */
    public record Line(int color, float length, long until) {
    }

    /**
     * Live lines per manipulator, one per primal: the original stacked a new 40-tick line every tick (up to forty at once, at four lengths);
     * here a new line of the same primal replaces the old one, so at most six are drawn. Client thread only.
     */
    private static final Map<BlockPos, Map<ResourceKey<IAspect>, Line>> LINES = new HashMap<>();

    private ManipulatorFx() {
    }

    /** A wisp line from the wand upward in the colour of {@code aspect}. */
    public static void drain(Level level, BlockPos manipulator, ResourceKey<IAspect> aspect) {
        if (!(level instanceof ClientLevel cl)) {
            return;
        }
        Holder<IAspect> holder = Aspects.resolve(cl, aspect);
        int color = holder == null ? 0xFFFFFF : holder.value().color();
        float length = 0.6F + cl.random.nextInt(4) / 10.0F;
        LINES.computeIfAbsent(manipulator.immutable(), k -> new HashMap<>()).put(aspect, new Line(color, length, cl.getGameTime() + LINE_TICKS));
    }

    /** Called by the manipulator's renderer every frame: draws its live lines and forgets the dead ones. */
    static void drawLines(ClientLevel level, BlockPos manipulator, float partialTick) {
        Map<ResourceKey<IAspect>, Line> lines = LINES.get(manipulator);
        if (lines == null) {
            return;
        }
        long now = level.getGameTime();
        float time = FloatyLineRenderer.time(now, partialTick);
        Vec3 origin = new Vec3(manipulator.getX() + 0.5, manipulator.getY() + LINE_FROM, manipulator.getZ() + 0.5);
        for (Iterator<Line> it = lines.values().iterator(); it.hasNext();) {
            Line line = it.next();
            // A line left over from another world or a rewound clock is dropped as well.
            if (now > line.until() || line.until() - now > LINE_TICKS) {
                it.remove();
                continue;
            }
            Vec3 up = new Vec3(0.0, line.length(), 0.0);
            LateWorldRenderQueue.enqueueBlockEntity(origin,
                    (pose, buffers) -> FloatyLineRenderer.draw(pose, buffers, up, time, line.color(), -0.02F, 1.0F, 0.15F));
        }
        if (lines.isEmpty()) {
            LINES.remove(manipulator);
        }
    }

    /** Twenty red runes round the manipulator. */
    public static void pulse(Level level, BlockPos manipulator) {
        runes(level, manipulator);
    }

    /** A bolt from the node to the tip of pillar {@code pillarIndex}. */
    public static void bolt(Level level, BlockPos manipulator, int pillarIndex) {
        if (!(level instanceof ClientLevel) || pillarIndex < 0 || pillarIndex > 3) {
            return;
        }
        Vec3 node = new Vec3(manipulator.getX() + 0.5, manipulator.getY() + 2.5, manipulator.getZ() + 0.5);
        double dx = pillarIndex == 0 || pillarIndex == 3 ? 0.7 : -0.7;
        double dz = pillarIndex <= 1 ? 0.7 : -0.7;
        BeamManager.addBolt(new BoltInstance(node, node.add(dx, -0.6, dz), BOLT_COLOR, BOLT_WIDTH, null));
    }

    /** The result landed on the node: sparkles on its block and the six around it. */
    public static void result(Level level, BlockPos nodePos) {
        if (!(level instanceof ClientLevel)) {
            return;
        }
        RandomSource r = level.random;
        sparkle(level, nodePos, r);
        for (Direction dir : Direction.values()) {
            sparkle(level, nodePos.relative(dir), r);
        }
    }

    /** The pillar at {@code pillarPos} formed: twenty red runes round it. */
    public static void formed(Level level, BlockPos pillarPos) {
        runes(level, pillarPos);
    }

    /** Original {@code doRuneEffects}: twenty runes within half a block of the block's centre, 30 to 39 ticks, rising at one of three speeds. */
    private static void runes(Level level, BlockPos pos) {
        runes(level, pos, RUNES);
    }

    private static void runes(Level level, BlockPos pos, int[] colors) {
        if (!(level instanceof ClientLevel)) {
            return;
        }
        RandomSource r = level.random;
        for (int i = 0; i < 20; i++) {
            int c = colors[r.nextInt(colors.length)];
            float gravity = -0.01F - (r.nextBoolean() ? (r.nextBoolean() ? 0.02F : 0.01F) : 0.0F);
            ClientEffects.blockRunes(level, pos.getX() + offset(r), pos.getY() + offset(r), pos.getZ() + offset(r), (c >> 16 & 255) / 255.0F,
                    (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, r.nextInt(10) + 30, gravity);
        }
    }

    /** TC4 {@code blockSparkle(x, y, z, -9999, 10)}, as the Book of Knowledge's finished note draws it. */
    private static void sparkle(Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 10; i++) {
            float c = 0.8F + r.nextFloat() * 0.2F;
            ClientEffects.drawSimpleSparkle(level, r, pos.getX() + r.nextFloat(), pos.getY() + r.nextFloat(), pos.getZ() + r.nextFloat(), 0.0, 0.0,
                    0.0, 0.5F + r.nextFloat() * 0.3F, c, c, 0.7F + r.nextFloat() * 0.3F, r.nextInt(10), 1.0F, 0.0F, 4);
        }
    }

    private static float offset(RandomSource r) {
        return r.nextFloat() * (r.nextBoolean() ? 1.0F : -1.0F) / 2.0F;
    }

    // ------------------------------------------------------------------ G4-4: the gate (the chief's look work)

    /** The original's {@code RUNE_COLORS_BLUE} ({@code doRuneEffects} with colour flag 1). */
    private static final int[] GATE_RUNES = {0x060956, 0x012578, 0x0C1556, 0x0100FF, 0x01018C};
    /** TC4 bolt type 2: (0.1, 0.1, 0.6), additive. */
    private static final int GATE_BOLT_COLOR = 0x1A1A99;

    /** A pulse at {@code pos}, the manipulator or one of the gate's pedestals: twenty blue runes. Original {@code PacketStartAnimation} 3, flag 1. */
    public static void gatePulse(Level level, BlockPos pos) {
        runes(level, pos, GATE_RUNES);
    }

    /** A bolt from the node of the gate at {@code manipulator} to the tip of pillar {@code pillarIndex} (the same ends as {@link #bolt}). */
    public static void gateBoltPillar(Level level, BlockPos manipulator, int pillarIndex) {
        if (!(level instanceof ClientLevel) || pillarIndex < 0 || pillarIndex > 3) {
            return;
        }
        Vec3 node = nodeOf(manipulator);
        double dx = pillarIndex == 0 || pillarIndex == 3 ? 0.7 : -0.7;
        double dz = pillarIndex <= 1 ? 0.7 : -0.7;
        BeamManager.addBolt(new BoltInstance(node, node.add(dx, -0.6, dz), GATE_BOLT_COLOR, BOLT_WIDTH, null));
    }

    /**
     * A bolt from the node of the gate at {@code manipulator} to the eye on the pedestal at {@code pedestal}, 1.5 above the pedestal's floor.
     * The original's end height was {@code manipulator.y + 1.5 + (manipulator.y - pedestal.y)}: the same point for a pedestal level with the
     * manipulator, mirrored the wrong way for one above or below it. Ported as intended (provisional: the user is asked).
     */
    public static void gateBoltPedestal(Level level, BlockPos manipulator, BlockPos pedestal) {
        if (!(level instanceof ClientLevel)) {
            return;
        }
        Vec3 eye = new Vec3(pedestal.getX() + 0.5, pedestal.getY() + 1.5, pedestal.getZ() + 0.5);
        BeamManager.addBolt(new BoltInstance(nodeOf(manipulator), eye, GATE_BOLT_COLOR, BOLT_WIDTH, null));
    }

    /** The eye on the pedestal at {@code pedestal} was consumed: original {@code PacketStartAnimation} 4, the sparkles of {@link #result}. */
    public static void gateEyes(Level level, BlockPos pedestal) {
        result(level, pedestal);
    }

    /**
     * The run ended with no labyrinth to open (ours, G4 Q6 a): the node coughs. A dozen puffs of smoke thrown outward and a few dim blue
     * sparkles falling from it, once.
     */
    public static void gateFizzle(Level level, BlockPos manipulator) {
        if (!(level instanceof ClientLevel)) {
            return;
        }
        RandomSource r = level.random;
        Vec3 node = nodeOf(manipulator);
        for (int i = 0; i < 12; i++) {
            double vx = (r.nextDouble() - 0.5) * 0.12;
            double vz = (r.nextDouble() - 0.5) * 0.12;
            level.addParticle(ParticleTypes.SMOKE, node.x + vx * 2.0, node.y + (r.nextDouble() - 0.5) * 0.3, node.z + vz * 2.0, vx,
                    0.02 + r.nextDouble() * 0.04, vz);
        }
        for (int i = 0; i < 6; i++) {
            ClientEffects.drawSimpleSparkle(level, r, node.x + (r.nextDouble() - 0.5) * 0.6, node.y + (r.nextDouble() - 0.5) * 0.6,
                    node.z + (r.nextDouble() - 0.5) * 0.6, 0.0, 0.0, 0.0, 0.4F + r.nextFloat() * 0.2F, 0.1F, 0.1F, 0.6F, r.nextInt(6), 1.0F, 0.05F, 4);
        }
    }

    /** The node's centre, two blocks over the manipulator. */
    private static Vec3 nodeOf(BlockPos manipulator) {
        return new Vec3(manipulator.getX() + 0.5, manipulator.getY() + 2.5, manipulator.getZ() + 0.5);
    }

    /** Client side of {@link ManipulatorFxPayload}. */
    public static void handle(ManipulatorFxPayload payload) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        switch (payload.kind()) {
            case ManipulatorFxPayload.DRAIN -> {
                if (payload.arg() >= 0 && payload.arg() < TTAspects.PRIMALS.size()) {
                    drain(level, payload.pos(), TTAspects.PRIMALS.get(payload.arg()));
                }
            }
            case ManipulatorFxPayload.PULSE -> pulse(level, payload.pos());
            case ManipulatorFxPayload.BOLT -> bolt(level, payload.pos(), payload.arg());
            case ManipulatorFxPayload.RESULT -> result(level, payload.pos());
            case ManipulatorFxPayload.FORMED -> formed(level, payload.pos());
            case ManipulatorFxPayload.GATE_PULSE -> gatePulse(level, payload.pos());
            case ManipulatorFxPayload.GATE_BOLT_PILLAR -> gateBoltPillar(level, payload.pos(), payload.arg());
            case ManipulatorFxPayload.GATE_BOLT_PEDESTAL -> gateBoltPedestal(level, payload.pos(), payload.other());
            case ManipulatorFxPayload.GATE_EYES -> gateEyes(level, payload.pos());
            case ManipulatorFxPayload.GATE_FIZZLE -> gateFizzle(level, payload.pos());
            default -> {
            }
        }
    }
}
