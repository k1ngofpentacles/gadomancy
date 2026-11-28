package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * The gate's pedestal scan (original {@code TileNodeManipulator.checkEldritchEyes}): around the manipulator, x and z from -8 to +8 and y from -5 to +10, in
 * the original's loop order (x, then z, then y innermost), at most one pedestal per (x, z) column (the original's {@code break} after the first match),
 * stopping at four. A match is a host ancient pedestal with its block entity and, when eyes are asked for, an eldritch eye in it.
 *
 * <p>Lane call (mechanical): the eight pattern corner positions ({@code +-1, 0..1, +-1}) are left out. Unformed they are themselves host ancient
 * pedestals, which the original's own pedestal (a different block from the cosmetic one at its corners) never confused.
 *
 * <p>Cost: the original rescans 4,624 positions every tick. This keeps the four positions it found and re-checks only those; a full rescan happens only
 * when one of them fails, and a failed rescan is treated exactly as the original treats a failed scan (the partial list it found is kept as the buffer). A
 * pedestal added earlier in the scan order while the four stand does not displace them (the original would have picked it); the answer to "are there four"
 * is the same.
 */
public final class PedestalScan {
    public static final int NEEDED = 4;
    public static final int RANGE_XZ = 8;
    public static final int RANGE_DOWN = 5;
    public static final int RANGE_UP = 10;

    private final List<BlockPos> found = new ArrayList<>();

    /** The pedestals the last check found (the original's {@code bufferedCCPedestals}); fewer than four when the last check failed. */
    public List<BlockPos> found() {
        return this.found;
    }

    public void clear() {
        this.found.clear();
    }

    /** True when four pedestals (holding eyes, if {@code needEyes}) are around {@code origin}. Re-checks the found four, rescans only if one fails. */
    public boolean check(ServerLevel level, BlockPos origin, boolean needEyes) {
        if (this.found.size() == NEEDED) {
            boolean all = true;
            for (BlockPos pos : this.found) {
                if (!matches(level, pos, needEyes)) {
                    all = false;
                    break;
                }
            }
            if (all) {
                return true;
            }
        }
        List<BlockPos> fresh = scan(level, origin, needEyes);
        this.found.clear();
        this.found.addAll(fresh);
        return fresh.size() >= NEEDED;
    }

    /** The full scan, with the original's loop order. Public for the pack test. */
    public static List<BlockPos> scan(ServerLevel level, BlockPos origin, boolean needEyes) {
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -RANGE_XZ; dx <= RANGE_XZ; dx++) {
            for (int dz = -RANGE_XZ; dz <= RANGE_XZ; dz++) {
                for (int dy = -RANGE_DOWN; dy <= RANGE_UP; dy++) {
                    if (isCorner(dx, dy, dz)) {
                        continue;
                    }
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (matches(level, pos, needEyes)) {
                        out.add(pos);
                        if (out.size() >= NEEDED) {
                            return out;
                        }
                        break;
                    }
                }
            }
        }
        return out;
    }

    /** The eight positions of the pattern's corner pedestals and stones. */
    public static boolean isCorner(int dx, int dy, int dz) {
        return (dx == 1 || dx == -1) && (dz == 1 || dz == -1) && (dy == 0 || dy == 1);
    }

    /** Original {@code checkTile}: an ancient pedestal with a block entity, and an eldritch eye in it when asked. */
    public static boolean matches(ServerLevel level, BlockPos pos, boolean needEyes) {
        if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(TTBlocks.PEDESTAL_ANCIENT.get())) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof BlockEntityPedestal pedestal)) {
            return false;
        }
        if (!needEyes) {
            return true;
        }
        ItemStack held = pedestal.getItem();
        return !held.isEmpty() && held.is(TTItems.ELDRITCH_EYE.get());
    }
}
