package dev.movingcastle.gadomancy.manipulator;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * What a formed manipulator is for (original {@code TileNodeManipulator.MultiblockType}). The Gate of the Voidwalkers forms with 150 vis of each primal,
 * starts work at 120 of each and drains up to 150 (the original's {@code ELDRITCH_PORTAL_CREATOR_*} constants), runs 400 ticks, and replaces the
 * randomization focus with the redirection focus. The enum's order is saved (the entity writes the ordinal): append only.
 */
public enum ManipulatorMode {
    /** Original {@code NODE_MANIPULATOR}: forms for 100 vis of each primal, work starts at 70 of each, 120 is the most it takes of one; 300 ticks. */
    NODE_MANIPULATOR(100, 70, 120, 300, "node_manipulator"),
    /** Original {@code E_PORTAL_CREATOR}: 150 / 120 / 150, 400 ticks, four eyed ancient pedestals within reach. */
    E_PORTAL_CREATOR(150, 120, 150, 400, "e_portal_creator");

    /** Vis of each primal the wand pays to form (the original's {@code costsNodeManipulatorMultiblock}). */
    public final int formVis;
    /** Every primal must have at least this much work done before the run starts ({@code NODE_MANIPULATION_POSSIBLE_WORK_START}). */
    public final int workStart;
    /** The most of one primal the manipulator takes from the wand ({@code NODE_MANIPULATION_WORK_ASPECT_CAP}). */
    public final int aspectCap;
    /** Work ticks of one run (the original's {@code workTick < 300} / {@code < 400}). */
    public final int runTicks;
    /** The research entry that lets a player form this mode (the original's {@code getResearchNeeded}). */
    public final ResourceLocation research;

    ManipulatorMode(int formVis, int workStart, int aspectCap, int runTicks, String research) {
        this.formVis = formVis;
        this.workStart = workStart;
        this.aspectCap = aspectCap;
        this.runTicks = runTicks;
        this.research = Gadomancy.id(research);
    }

    /** The focus block this mode's pattern has above the manipulator (meta 0 for the node mode, meta 3 for the gate). */
    public Block focusBlock() {
        return this == NODE_MANIPULATOR ? GBlocks.RANDOMIZATION_FOCUS.get() : GBlocks.REDIRECTION_FOCUS.get();
    }

    public boolean needsPedestals() {
        return this == E_PORTAL_CREATOR;
    }

    /** The mode whose focus is {@code block}, or null. */
    public static ManipulatorMode ofFocus(Block block) {
        for (ManipulatorMode mode : values()) {
            if (mode.focusBlock() == block) {
                return mode;
            }
        }
        return null;
    }
}
