package dev.movingcastle.gadomancy.block;

import net.minecraft.util.StringRepresentable;

/**
 * What an Aura Pylon block is in a formed column (peak, master, middle, input, from the top; the peak has its own block). The role is
 * a block state so that an unformed pylon has no ticker ({@code getTicker} sees only the state): only the master ticks.
 */
public enum PylonRole implements StringRepresentable {
    /** Not part of a formed column. */
    NONE("none"),
    /** The bottom pylon: takes essentia from the conduit beneath it. */
    INPUT("input"),
    MIDDLE("middle"),
    /** The top pylon, directly under the peak: scans for crystals, burns essentia, calls the effect hook. */
    MASTER("master");

    private final String name;

    PylonRole(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public boolean formed() {
        return this != NONE;
    }
}
