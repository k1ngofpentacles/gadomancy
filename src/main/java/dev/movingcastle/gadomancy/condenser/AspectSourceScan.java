package dev.movingcastle.gadomancy.condenser;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Thaumcraft 4's {@code EssentiaHandler.getSources} search, shared by the Essentia Condenser (range 5) and the Book of Knowledge (range 4):
 * the six slabs in the order DOWN, UP, NORTH, SOUTH, WEST, EAST, each running 0..range-1 blocks out along its axis (the centre line
 * included) and +-range across; only block entities that answer the host aspect container capability as an {@link IAspectSource}.
 */
public final class AspectSourceScan {
    private AspectSourceScan() {
    }

    private static final Direction[] ORDER = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    /** The sources around {@code origin}, in search order; {@code skip} drops block entities the caller does not want (itself, a linked mirror). */
    public static List<BlockPos> scan(ServerLevel level, BlockPos origin, int range, Predicate<BlockEntity> skip) {
        Set<BlockPos> found = new LinkedHashSet<>();
        for (Direction dir : ORDER) {
            for (int aa = -range; aa <= range; aa++) {
                for (int bb = -range; bb <= range; bb++) {
                    for (int cc = 0; cc < range; cc++) {
                        if (aa == 0 && bb == 0 && cc == 0) {
                            continue;
                        }
                        int x = origin.getX();
                        int y = origin.getY();
                        int z = origin.getZ();
                        if (dir.getStepY() != 0) {
                            x += aa;
                            y += cc * dir.getStepY();
                            z += bb;
                        } else if (dir.getStepX() == 0) {
                            x += aa;
                            y += bb;
                            z += cc * dir.getStepZ();
                        } else {
                            x += cc * dir.getStepX();
                            y += aa;
                            z += bb;
                        }
                        BlockPos at = new BlockPos(x, y, z);
                        if (!level.hasChunkAt(at)) {
                            continue;
                        }
                        BlockEntity be = level.getBlockEntity(at);
                        if (be == null || skip.test(be)) {
                            continue;
                        }
                        if (level.getCapability(AspectCapabilities.CONTAINER, at, null) instanceof IAspectSource) {
                            found.add(at);
                        }
                    }
                }
            }
        }
        return new ArrayList<>(found);
    }
}
