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
        if (!(level instanceof ClientLevel)) {
            return;
        }
        RandomSource r = level.random;
        for (int i = 0; i < 20; i++) {
            int c = RUNES[r.nextInt(RUNES.length)];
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
            default -> {
            }
        }
    }
}
