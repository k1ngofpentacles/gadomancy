package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityJarNode;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The node manipulator's multiblock (original {@code RegisteredMultiblocks.incompleteNodeManipulatorMultiblock} / {@code complete...}), offsets from
 * the manipulator: the randomization focus at (0,1,0), a free node at (0,2,0), four corners (+-1,0,+-1) and the block above each. Unformed the corners are
 * the host's ancient pedestal and ancient stone; formed they are our pillar and pillar top (the original swapped the TC4 cosmetic metas 15 / 11 for the
 * stone machine's 15 / 11).
 *
 * <p>Every check is a handful of block reads at fixed offsets. The corner order is the original's pillar index (its bolt table
 * {@code getRelPillarLoc}: 0 = (+,+), 1 = (-,+), 2 = (-,-), 3 = (+,-)).
 */
public final class ManipulatorPattern {
    /** x and z offsets of the four corners, in the original's pillar order. */
    public static final int[][] CORNERS = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
    /** Block update flags of the swaps: tell clients only (the original used flag 0 and then {@code markBlockForUpdate}). */
    private static final int SWAP = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private ManipulatorPattern() {
    }

    public static BlockPos focus(BlockPos manipulator) {
        return manipulator.above();
    }

    public static BlockPos node(BlockPos manipulator) {
        return manipulator.above(2);
    }

    public static BlockPos pillar(BlockPos manipulator, int corner) {
        return manipulator.offset(CORNERS[corner][0], 0, CORNERS[corner][1]);
    }

    public static BlockPos pillarTop(BlockPos manipulator, int corner) {
        return pillar(manipulator, corner).above();
    }

    /**
     * The way a formed pillar leans: inward, toward the node. The host's ancient pillar (the mesh) leans toward the south-east corner of its block when
     * it faces north, and the blockstate turns it clockwise by 90 degrees per step, so the corner at (+,+) faces south, (-,+) west, (-,-) north, (+,-) east.
     * (The original gave its pillars the orientations 5, 3, default and 4 for the same effect.)
     */
    public static Direction facing(int corner) {
        return switch (corner) {
            case 0 -> Direction.SOUTH;
            case 1 -> Direction.WEST;
            case 2 -> Direction.NORTH;
            default -> Direction.EAST;
        };
    }

    // ------------------------------------------------------------------ the node

    /**
     * The node block at {@code pos} if it is free (user, g4 Q3 a): the host's node block whose entity is not energized, not being jarred, and is not the jar
     * node (a node held in a jar is another block anyway; its entity extends the plain node's, hence the explicit test). A node an attenuator
     * holds is free: no code of ours.
     */
    @Nullable
    public static BlockEntityNode freeNode(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).is(TTBlocks.NODE.get())) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof BlockEntityNode node && !(node instanceof BlockEntityJarNode) && !node.isEnergized() && !node.isJarring()) {
            return node;
        }
        return null;
    }

    // ------------------------------------------------------------------ the pattern

    /** The pattern before forming: the focus, a free node, ancient pedestals at the corners and ancient stone above them. The manipulator itself is not tested. */
    public static boolean unformedPresent(Level level, BlockPos manipulator) {
        return unformedPresent(level, manipulator, ManipulatorMode.NODE_MANIPULATOR);
    }

    /** The same for a mode: its focus block above the manipulator. The gate's four pedestals are not part of this check ({@link PedestalScan}). */
    public static boolean unformedPresent(Level level, BlockPos manipulator, ManipulatorMode mode) {
        if (!level.getBlockState(focus(manipulator)).is(mode.focusBlock()) || freeNode(level, node(manipulator)) == null) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (!level.getBlockState(pillar(manipulator, i)).is(TTBlocks.PEDESTAL_ANCIENT.get())
                    || !level.getBlockState(pillarTop(manipulator, i)).is(TTBlocks.STONE_ANCIENT.get())) {
                return false;
            }
        }
        return true;
    }

    /** The pattern while formed: the same, with our pillar and pillar top at the corners. Run every tick by a formed manipulator. */
    public static boolean formedPresent(Level level, BlockPos manipulator) {
        return formedPresent(level, manipulator, ManipulatorMode.NODE_MANIPULATOR);
    }

    /** The same for a mode (the gate's pedestals are checked by the entity through its {@link PedestalScan}). */
    public static boolean formedPresent(Level level, BlockPos manipulator, ManipulatorMode mode) {
        if (!level.getBlockState(focus(manipulator)).is(mode.focusBlock()) || freeNode(level, node(manipulator)) == null) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (!level.getBlockState(pillar(manipulator, i)).is(GBlocks.MANIPULATOR_PILLAR.get())
                    || !level.getBlockState(pillarTop(manipulator, i)).is(GBlocks.MANIPULATOR_PILLAR_TOP.get())) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ swapping

    /**
     * Swaps the eight corner blocks for the pillars (original {@code formMultiblock}); an ancient pedestal holding an item drops it first. Does no checks.
     * The manipulator's own state and block event are the caller's.
     */
    public static void swapToFormed(ServerLevel level, BlockPos manipulator) {
        for (int i = 0; i < 4; i++) {
            BlockPos bottom = pillar(manipulator, i);
            if (level.getBlockEntity(bottom) instanceof BlockEntityPedestal pedestal && !pedestal.getItem().isEmpty()) {
                ItemStack held = pedestal.getItem();
                pedestal.setItem(ItemStack.EMPTY);
                Containers.dropItemStack(level, bottom.getX() + 0.5, bottom.getY() + 1.0, bottom.getZ() + 0.5, held);
            }
            BlockState pillar = GBlocks.MANIPULATOR_PILLAR.get().defaultBlockState()
                    .setValue(dev.movingcastle.gadomancy.manipulator.ManipulatorPillarBlock.FACING, facing(i));
            level.setBlock(bottom, pillar, SWAP);
            level.setBlock(pillarTop(manipulator, i), GBlocks.MANIPULATOR_PILLAR_TOP.get().defaultBlockState(), SWAP);
        }
    }

    /**
     * Puts the stand-ins back wherever a formed part still stands (original {@code breakMultiblock}: a position that already holds something else, or
     * nothing, is left alone). The focus, the node and the manipulator are never touched.
     */
    public static void swapToStandIns(ServerLevel level, BlockPos manipulator) {
        for (int i = 0; i < 4; i++) {
            BlockPos bottom = pillar(manipulator, i);
            if (level.getBlockState(bottom).is(GBlocks.MANIPULATOR_PILLAR.get())) {
                level.setBlock(bottom, TTBlocks.PEDESTAL_ANCIENT.get().defaultBlockState(), SWAP);
            }
            BlockPos top = pillarTop(manipulator, i);
            if (level.getBlockState(top).is(GBlocks.MANIPULATOR_PILLAR_TOP.get())) {
                level.setBlock(top, TTBlocks.STONE_ANCIENT.get().defaultBlockState(), SWAP);
            }
        }
    }
}
