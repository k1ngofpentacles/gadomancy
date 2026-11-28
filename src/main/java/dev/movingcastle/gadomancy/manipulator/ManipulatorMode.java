package dev.movingcastle.gadomancy.manipulator;

/**
 * What a formed manipulator is for (original {@code TileNodeManipulator.MultiblockType}). One value now; the Gate of the Voidwalkers (G4-4) is the
 * second: it forms with 150 vis of each primal, starts work at 120 of each and drains up to 150 (the original's
 * {@code ELDRITCH_PORTAL_CREATOR_*} constants), and replaces the randomization focus with the redirection focus.
 */
public enum ManipulatorMode {
    /** Original {@code NODE_MANIPULATOR}: forms for 100 vis of each primal, work starts at 70 of each, 120 is the most it takes of one. */
    NODE_MANIPULATOR(100, 70, 120);

    /** Vis of each primal the wand pays to form (the original's {@code costsNodeManipulatorMultiblock}). */
    public final int formVis;
    /** Every primal must have at least this much work done before the run starts ({@code NODE_MANIPULATION_POSSIBLE_WORK_START}). */
    public final int workStart;
    /** The most of one primal the manipulator takes from the wand ({@code NODE_MANIPULATION_WORK_ASPECT_CAP}). */
    public final int aspectCap;

    ManipulatorMode(int formVis, int workStart, int aspectCap) {
        this.formVis = formVis;
        this.workStart = workStart;
        this.aspectCap = aspectCap;
    }
}
