package dev.movingcastle.gadomancy.api;

import dev.movingcastle.gadomancy.claw.InfusionClawEntity;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The list of things an Infusion Claw can click (see {@link ClawTarget}). Registration is thread-safe, so it may run from parallel mod
 * setup; targets are matched in the order they were registered and the first match wins.
 */
public final class ClawTargets {
    private static final List<ClawTarget> TARGETS = new CopyOnWriteArrayList<>();

    private ClawTargets() {
    }

    /** Appends a target. Call on both sides (common setup): a claw's comparator and its start check read the list on the server only, but a shared setup keeps the sides alike. */
    public static void register(ClawTarget target) {
        TARGETS.add(target);
    }

    /** The first target that matches the block at {@code pos}, or null. */
    @Nullable
    public static ClawTarget find(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(pos);
        for (ClawTarget target : TARGETS) {
            if (target.matches(level, pos, state, be)) {
                return target;
            }
        }
        return null;
    }

    /**
     * The owner of the Infusion Claw working on the target at {@code targetPos} (the claw sits directly above it), or null when no claw is
     * there or it has no owner. A target's {@link ClawTarget#click} may use it to credit the job to the owner; the fake player's own UUID
     * is not the owner's.
     */
    @Nullable
    public static UUID clawOwner(Level level, BlockPos targetPos) {
        return level.getBlockEntity(targetPos.above()) instanceof InfusionClawEntity claw ? claw.ownerId() : null;
    }

    /** For tests: removes a target registered earlier. */
    public static void unregister(ClawTarget target) {
        TARGETS.remove(target);
    }
}
