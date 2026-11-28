package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthHelper;
import com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthView;
import com.leclowndu93150.thaumaturge.config.ThaumaturgeServerConfig;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.eldritch.EldritchPlacement;
import com.leclowndu93150.thaumaturge.content.eldritch.portal.PortalLink;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.registry.TTBlockEntities;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import com.leclowndu93150.thaumaturge.content.blockentity.AbstractSyncedBlockEntity;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.gadomancy.network.ManipulatorFxPayload;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The Node Manipulator's block entity (adapted from Gadomancy 1.7.10's {@code TileNodeManipulator}, LGPL). One wand slot and the run's state: the work
 * amounts per primal (the original's {@code workAspectList}), the working flag and the tick. Unformed it does nothing at all (the original overrode
 * {@code updateEntity} and never called the wand pedestal's recharge); the block only has a ticker while formed.
 *
 * <p>Per tick, formed: the pattern check (a miss unforms), then either one drain step or one work tick. The wand gives 100 centivis (= 1 vis) of the
 * first primal, in a shuffled order, whose work amount is under the cap and which it holds at least 100 centivis of; work starts when nothing more can be
 * drained and every primal's amount is at least the start level. Work lasts 300 ticks, then one result is applied to the free node above the focus (and
 * the vis is lost when there is none), and the cycle repeats while the wand has vis.
 */
public final class NodeManipulatorEntity extends AbstractSyncedBlockEntity {
    /** Work ticks of one run ({@code workTick < 300} in {@code manipulationTick}). */
    public static final int RUN_TICKS = 300;
    /** Centivis taken from the wand per drain step (the original's {@code >= 100} test and {@code amt - 100}). */
    public static final int DRAIN_CENTIVIS = 100;
    /** The original sends the animation packet every 16th work tick. */
    public static final int PULSE_EVERY = 16;
    private static final int PRIMALS = TTAspects.PRIMALS.size();

    private final int[] work = new int[PRIMALS];
    private boolean working;
    private int workTick;
    private ItemStack wand = ItemStack.EMPTY;
    private ManipulatorMode mode = ManipulatorMode.NODE_MANIPULATOR;
    /** The gate's pedestal buffers (the original's {@code bufferedCCPedestals}, one per kind of scan so that each keeps its cache); never saved. */
    private final PedestalScan anyScan = new PedestalScan();
    private final PedestalScan eyeScan = new PedestalScan();
    /** A stalled gate (eyes missing at run tick 0 or 1) rechecks its eyes once per this many ticks (lane review: cost). */
    public static final int STALL_RESCAN_EVERY = 20;
    /** Ticks left before a stalled gate rechecks; not saved. */
    private int stallWait;
    /** G4-4 staging ({@code /gadomancy gate <pos> run}): the run ends without opening a labyrinth. Saved with the run. */
    private boolean staged;

    public NodeManipulatorEntity(BlockPos pos, BlockState state) {
        super(GBlocks.NODE_MANIPULATOR_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ state

    public boolean isFormed() {
        return this.getBlockState().getValue(NodeManipulatorBlock.FORMED);
    }

    public ManipulatorMode mode() {
        return this.mode;
    }

    public boolean isWorking() {
        return this.working;
    }

    public int workTick() {
        return this.workTick;
    }

    /** The work done so far for the primal at {@code index} in {@link TTAspects#PRIMALS}. */
    public int work(int index) {
        return this.work[index];
    }

    /** Sets the work amount of a primal (tests, and nothing else). */
    public void setWork(int index, int amount) {
        this.work[index] = amount;
    }

    public ItemStack getWand() {
        return this.wand;
    }

    /** The slot takes any wand or staff (the original's pedestal took wands, staffs and sceptres and vis amulets; an amulet did nothing in this tile). */
    public static boolean validWand(ItemStack stack) {
        return stack.getItem() instanceof ItemWand;
    }

    public void setWand(ItemStack stack) {
        this.wand = stack;
        this.setChangedAndSync();
    }

    // ------------------------------------------------------------------ ticking

    public static void tick(Level level, BlockPos pos, BlockState state, NodeManipulatorEntity be) {
        if (level instanceof ServerLevel server) {
            be.serverTick(server);
        }
    }

    /** One tick of a formed manipulator (original {@code checkMultiblockTick} then {@code multiblockTick}). Public so the pack test can run runs by hand. */
    public void serverTick(ServerLevel level) {
        if (!this.isFormed()) {
            return;
        }
        // the gate's pattern includes four pedestals found by the scan (original checkMultiblock: complete pattern && checkEldritchEyes(false))
        if (!ManipulatorPattern.formedPresent(level, this.worldPosition, this.mode)
                || this.mode.needsPedestals() && !this.anyScan.check(level, this.worldPosition, false)) {
            this.unform(level, true);
            return;
        }
        if (!this.working) {
            this.aspectChecks(level);
        } else if (this.mode == ManipulatorMode.E_PORTAL_CREATOR) {
            this.gateTick(level);
        } else {
            this.manipulationTick(level);
        }
    }

    /**
     * Original {@code multiblockTick}, {@code E_PORTAL_CREATOR} while working: every tick the four pedestals must hold eyes. Without them, a run past its
     * first tick is cancelled (work, tick and flag cleared; the drained vis is lost); at tick 0 or 1 nothing happens this tick (the original's stall).
     */
    private void gateTick(ServerLevel level) {
        // lane review (workspace rule: no per-tick work for idle content): a stalled gate rescans its 4,624 positions once a second, not every tick
        if (this.workTick <= 1 && this.stallWait > 0) {
            this.stallWait--;
            return;
        }
        if (!this.eyeScan.check(level, this.worldPosition, true)) {
            if (this.workTick > 1) {
                this.clearWork();
                this.setChanged();
            } else {
                this.stallWait = STALL_RESCAN_EVERY - 1;
            }
            return;
        }
        this.stallWait = 0;
        this.workTick++;
        if (this.workTick < this.mode.runTicks) {
            this.gateEffects(level);
        } else {
            this.finishRun(level);
        }
    }

    /** The packets of {@code eldritchPortalCreationTick}: every 16th tick a pulse, every 8th a pedestal pulse, then the two kinds of bolts. */
    private void gateEffects(ServerLevel level) {
        BlockPos at = this.worldPosition;
        if ((this.workTick & 15) == 0) {
            ManipulatorFxPayload.send(level, at, ManipulatorFxPayload.GATE_PULSE, 0);
        }
        if ((this.workTick & 7) == 0) {
            int index = this.workTick >> 3 & 3;
            if (index < this.eyeScan.found().size()) {
                ManipulatorFxPayload.send(level, this.eyeScan.found().get(index), ManipulatorFxPayload.GATE_PULSE, 0);
            }
        }
        if (level.getRandom().nextBoolean()) {
            ManipulatorFxPayload.send(level, at, ManipulatorFxPayload.GATE_BOLT_PILLAR, level.getRandom().nextInt(4));
        }
        if (level.getRandom().nextInt(4) == 0) {
            int index = level.getRandom().nextInt(4);
            // the original's zero offset when the buffer has no such pedestal: the bolt ends at the manipulator
            BlockPos pedestal = index < this.eyeScan.found().size() ? this.eyeScan.found().get(index) : at;
            ManipulatorFxPayload.send(level, at, ManipulatorFxPayload.GATE_BOLT_PEDESTAL, 0, pedestal);
        }
    }

    /** The found pedestals of the last scan (tests and the scene). */
    public java.util.List<BlockPos> pedestals() {
        return this.eyeScan.found();
    }

    /**
     * Staging for the scene and the QA kit ({@code /gadomancy gate <pos> run}): starts the gate's run at once, the work at the start level, and marks it so
     * that its end opens no labyrinth (no portal, no eyes consumed, the node stays). False unless this is a formed gate that is not already running.
     */
    public boolean stageRun() {
        if (!this.isFormed() || this.mode != ManipulatorMode.E_PORTAL_CREATOR || this.working) {
            return false;
        }
        java.util.Arrays.fill(this.work, this.mode.workStart);
        this.workTick = 0;
        this.working = true;
        this.staged = true;
        this.setChanged();
        return true;
    }

    public boolean isStaged() {
        return this.staged;
    }

    /** Original {@code doAspectChecks}: drain one step from the wand, or, when nothing can be drained, see whether the work may start. */
    private void aspectChecks(ServerLevel level) {
        int drained = this.drainOne(level.getRandom());
        if (drained >= 0) {
            ManipulatorFxPayload.send(level, this.worldPosition, ManipulatorFxPayload.DRAIN, drained);
            this.setChanged();
            return;
        }
        for (int i = 0; i < PRIMALS; i++) {
            if (this.work[i] < this.mode.workStart) {
                return;
            }
        }
        this.working = true;
        this.setChanged();
    }

    /**
     * Original {@code drainAspectFromWand}: the first primal, in a shuffled order, that the wand holds 100 centivis of and whose work amount is under the
     * cap pays 100 centivis and gains 1 work. Returns that primal's index, or -1 (no wand, or nothing to take).
     */
    private int drainOne(RandomSource random) {
        if (!validWand(this.wand)) {
            return -1;
        }
        int[] order = {0, 1, 2, 3, 4, 5};
        for (int i = order.length - 1; i > 0; i--) { // Collections.shuffle
            int j = random.nextInt(i + 1);
            int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        for (int index : order) {
            ResourceKey<IAspect> key = TTAspects.PRIMALS.get(index);
            int have = WandVisHelper.getVis(this.wand, key);
            if (have >= DRAIN_CENTIVIS && this.work[index] < this.mode.aspectCap) {
                WandVisHelper.storeVis(this.wand, key, have - DRAIN_CENTIVIS);
                this.work[index]++;
                return index;
            }
        }
        return -1;
    }

    /** Original {@code manipulationTick}: 299 ticks of animation packets, then the result. */
    private void manipulationTick(ServerLevel level) {
        this.workTick++;
        if (this.workTick < this.mode.runTicks) {
            if (this.workTick % PULSE_EVERY == 0) {
                ManipulatorFxPayload.send(level, this.worldPosition, ManipulatorFxPayload.PULSE, 0);
            }
            if (level.getRandom().nextInt(4) == 0) {
                ManipulatorFxPayload.send(level, this.worldPosition, ManipulatorFxPayload.BOLT, level.getRandom().nextInt(4));
            }
        } else {
            this.finishRun(level);
        }
    }

    /**
     * Original {@code scheduleManipulation}: {@code overSized = sum(work - 70) / 6}, the chance {@code (int)(overSized / 50 * 100)}; the work state is cleared
     * and, with a free node above the focus, results are drawn until one applies. Without a node the vis is lost.
     */
    public void finishRun(ServerLevel level) {
        if (this.mode == ManipulatorMode.E_PORTAL_CREATOR) {
            this.schedulePortalCreation(level);
            return;
        }
        float overSized = this.overSize(this.mode.workStart);
        this.workTick = 0;
        this.working = false;
        java.util.Arrays.fill(this.work, 0);
        BlockPos nodePos = ManipulatorPattern.node(this.worldPosition);
        BlockEntityNode node = ManipulatorPattern.freeNode(level, nodePos);
        if (node != null) {
            int percChance = percChance(overSized);
            ManipulationResults.applyOne(level, level.getRandom(), node, percChance);
            ManipulatorFxPayload.send(level, nodePos, ManipulatorFxPayload.RESULT, 0);
            node.setChanged();
        }
        this.setChanged();
    }

    /**
     * Original {@code schedulePortalCreation}: work cleared; with the node above the focus still a node, the host labyrinth is opened first (user, g4 Q6 a).
     * If it cannot be (the Outer Lands missing, the host's cap, the labyrinth switched off), the run fizzles: eyes and node stay, the vis is lost, and
     * players within 16 blocks are told. Otherwise the four eyes are consumed, the node goes, the host's eldritch portal takes its place linked into the
     * new maze, and the gate is recorded ({@link GatePortals}). The pattern misses the node on the next tick and the manipulator unforms.
     */
    private void schedulePortalCreation(ServerLevel level) {
        boolean wasStaged = this.staged;
        this.clearWork();
        this.staged = false;
        BlockPos nodePos = ManipulatorPattern.node(this.worldPosition);
        if (!(level.getBlockEntity(nodePos) instanceof BlockEntityNode)) {
            this.setChanged();
            return;
        }
        if (wasStaged) { // staging: the run is the point; no labyrinth, no eyes, the node stays
            this.setChanged();
            return;
        }
        Optional<LabyrinthView> view = ThaumaturgeServerConfig.LABYRINTH.enabled.get()
                ? LabyrinthHelper.open(level.getServer(), GlobalPos.of(level.dimension(), nodePos), Optional.empty()) : Optional.empty();
        if (view.isEmpty()) {
            this.fizzle(level);
            this.setChanged();
            return;
        }
        for (BlockPos pedestal : new java.util.ArrayList<>(this.eyeScan.found())) {
            if (level.getBlockEntity(pedestal) instanceof BlockEntityPedestal be) {
                be.setItem(ItemStack.EMPTY);
                ManipulatorFxPayload.send(level, pedestal, ManipulatorFxPayload.GATE_EYES, 0);
            }
        }
        level.removeBlock(nodePos, false);
        EldritchPlacement.place(level, nodePos, TTBlocks.ELDRITCH_PORTAL.get().defaultBlockState(), TTBlockEntities.ELDRITCH_PORTAL.get())
                .ifPresent(portal -> portal.setLink(PortalLink.intoLabyrinth(view.get().id())));
        GatePortals.get(level.getServer()).record(level.dimension(), nodePos, view.get().id());
        this.setChanged();
    }

    private void fizzle(ServerLevel level) {
        ManipulatorFxPayload.send(level, this.worldPosition, ManipulatorFxPayload.GATE_FIZZLE, 0);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 16.0 * 16.0) {
                player.displayClientMessage(Component.translatable("message.gadomancy.gate_fizzle"), true);
            }
        }
    }

    /** The quality number of a run: {@code (int)(overSized / areaRange * 100)} with the original's {@code areaRange} of 50 (0 to 100). */
    public static int percChance(float overSized) {
        return (int) (overSized / 50.0F * 100.0F);
    }

    /** Original {@code calcOversize}: the mean of (work - needed) over the six primals. */
    public float overSize(int needed) {
        int overall = 0;
        for (int amount : this.work) {
            overall += amount - needed;
        }
        return (float) overall / 6.0F;
    }

    // ------------------------------------------------------------------ forming and unforming

    /**
     * Original {@code formMultiblock}: the eight corners swap to the pillars (leaning inward), the manipulator is formed and four animation packets go out.
     * No checks and no payment (the click handler has done both).
     */
    public void form(ServerLevel level) {
        this.form(level, ManipulatorMode.NODE_MANIPULATOR);
    }

    /** The same for a mode (the gate's pedestals are not swapped: the scan finds them where they stand). */
    public void form(ServerLevel level, ManipulatorMode mode) {
        ManipulatorPattern.swapToFormed(level, this.worldPosition);
        this.mode = mode;
        this.clearWork();
        this.anyScan.clear();
        this.eyeScan.clear();
        this.staged = false;
        BlockState state = this.getBlockState();
        level.setBlock(this.worldPosition, state.setValue(NodeManipulatorBlock.FORMED, true), 3);
        for (int i = 0; i < 4; i++) {
            ManipulatorFxPayload.send(level, ManipulatorPattern.pillar(this.worldPosition, i), ManipulatorFxPayload.FORMED, i);
        }
        this.setChangedAndSync();
    }

    /**
     * Original {@code breakMultiblock}: the stand-in blocks go back where formed parts still stand, the work state is cleared and the wand drops.
     * {@code keepBlock} is false while the manipulator itself is being removed (its state is not touched then).
     */
    public void unform(ServerLevel level, boolean keepBlock) {
        ManipulatorPattern.swapToStandIns(level, this.worldPosition);
        this.clearWork();
        this.staged = false;
        this.anyScan.clear();
        this.eyeScan.clear();
        this.dropWand(level);
        if (keepBlock && level.getBlockState(this.worldPosition).is(GBlocks.NODE_MANIPULATOR.get())) {
            level.setBlock(this.worldPosition, level.getBlockState(this.worldPosition).setValue(NodeManipulatorBlock.FORMED, false), 3);
        }
        this.setChangedAndSync();
    }

    private void clearWork() {
        java.util.Arrays.fill(this.work, 0);
        this.workTick = 0;
        this.working = false;
        this.staged = false;
    }

    /** Drops the wand beside the pedestal (original {@code dropWand}). */
    public void dropWand(ServerLevel level) {
        if (!this.wand.isEmpty()) {
            ItemStack out = this.wand;
            this.wand = ItemStack.EMPTY;
            Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, out);
        }
    }

    // ------------------------------------------------------------------ saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.wand.isEmpty()) {
            tag.put("Wand", this.wand.save(registries));
        }
        tag.putIntArray("Work", this.work);
        tag.putBoolean("Working", this.working);
        tag.putInt("WorkTick", this.workTick);
        tag.putInt("Mode", this.mode.ordinal());
        tag.putBoolean("Staged", this.staged);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.wand = tag.contains("Wand") ? ItemStack.parse(registries, tag.getCompound("Wand")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        int[] saved = tag.getIntArray("Work");
        for (int i = 0; i < PRIMALS; i++) {
            this.work[i] = i < saved.length ? saved[i] : 0;
        }
        this.working = tag.getBoolean("Working");
        this.workTick = tag.getInt("WorkTick");
        ManipulatorMode[] modes = ManipulatorMode.values();
        int m = tag.getInt("Mode");
        this.mode = m >= 0 && m < modes.length ? modes[m] : ManipulatorMode.NODE_MANIPULATOR;
        this.staged = tag.getBoolean("Staged");
        this.anyScan.clear();
        this.eyeScan.clear();
    }

    /** Clients only need the wand (it floats above the pedestal); the run's numbers are the server's. */
    @Override
    protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
        if (!this.wand.isEmpty()) {
            tag.put("Wand", this.wand.save(registries));
        }
    }

    // ------------------------------------------------------------------ the item handler (hoppers and pipes)

    /**
     * Original {@code func_102007_a} / {@code func_102008_b}: a wand goes in on any face while the manipulator is formed and the slot is empty; it comes out
     * on any face (the original's pedestal let anything take it out, whatever the state).
     */
    public IItemHandler handler(@Nullable Direction side) {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return NodeManipulatorEntity.this.wand;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                NodeManipulatorEntity be = NodeManipulatorEntity.this;
                if (slot != 0 || stack.isEmpty() || !be.wand.isEmpty() || !be.isFormed() || !validWand(stack)) {
                    return stack;
                }
                if (!simulate) {
                    be.setWand(stack.copyWithCount(1));
                }
                return stack.getCount() > 1 ? stack.copyWithCount(stack.getCount() - 1) : ItemStack.EMPTY;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                NodeManipulatorEntity be = NodeManipulatorEntity.this;
                if (slot != 0 || be.wand.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                ItemStack out = be.wand;
                if (!simulate) {
                    be.wand = ItemStack.EMPTY;
                    be.setChangedAndSync();
                }
                return out;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 0 && validWand(stack);
            }
        };
    }
}
