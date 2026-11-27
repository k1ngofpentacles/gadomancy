package dev.movingcastle.gadomancy.condenser;

import net.minecraft.util.StringRepresentable;

/**
 * What an Essentia Condenser block is (original {@code multiblockYIndex}: master at 0, middle 1, top 2; unformed = {@code multiblockId} -1).
 * A block state, so an unformed condenser has no ticker. Parts find each other by position: the master is the bottom block.
 */
public enum CondenserPart implements StringRepresentable {
    NONE("none", -1),
    BOTTOM("bottom", 0),
    MIDDLE("middle", 1),
    TOP("top", 2);

    private final String name;
    private final int index;

    CondenserPart(String name, int index) {
        this.name = name;
        this.index = index;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public boolean formed() {
        return this != NONE;
    }

    /** Blocks above the master (0, 1, 2); -1 when unformed. */
    public int index() {
        return index;
    }
}
