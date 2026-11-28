package dev.movingcastle.gadomancy.emitter;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import dev.movingcastle.gadomancy.mixin.CreeperAccessor;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Enervation Field Emitter's block entity (original {@code TileBlockProtector}, a {@code TileJarFillable}). It extends the host's jar block
 * entity for the essentia store, like the arcane packager: ordo only, at most 8, filled from a tube or jar on the <b>bottom</b> face only
 * (a host jar below releases upward), at twice the base suction, one point per 5 ticks while below 8. Nothing leaves it.
 *
 * <p>Every 15 ticks ({@link #cycle}) the range follows the redstone power: while the range is not above the power it spends 1 ordo, and while it
 * is below the power it grows by 1 and then rests (16 - range) cycles; without power or ordo it shrinks by 1. The range lives in the block
 * state ({@link EnervationEmitterBlock#RANGE}: light and comparator read it); the rest of the cycle is the counter and the rest period.
 *
 * <p><b>Idle cost.</b> The ticker counts to 15 and, while the range is above 0, resets the creepers' fuses in the zone; an emitter at range 0
 * does nothing else. The host's own top-face fill is not used ({@code serverTick} is not called).
 */
public final class EnervationEmitterEntity extends AbstractBlockEntityJar {
    public static final ResourceKey<IAspect> ASPECT = TTAspects.ORDO;
    public static final int CAPACITY = 8;
    public static final int MAX_RANGE = 15;
    /** The range logic runs every 15 ticks (original {@code UPDATE_TICKS}), the tube fill every 5. */
    public static final int CYCLE_TICKS = 15;
    public static final int FILL_TICKS = 5;

    private int ticks;
    private int saturation;
    private boolean filterSet;

    public EnervationEmitterEntity(BlockPos pos, BlockState state) {
        super(GBlocks.ENERVATION_EMITTER_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ range and zone

    /** The field's current half-size, 0 to 15 (the block state's {@code RANGE}). */
    public int range() {
        return this.getBlockState().getValue(EnervationEmitterBlock.RANGE);
    }

    /** Cycles left before the range may grow again (original {@code saturation}). */
    public int saturation() {
        return this.saturation;
    }

    /**
     * The protected box: half-size = range around the block's coordinates, as the original ({@code getProtectedAABB}: x - range to x + range from
     * the block's corner). Null at range 0: the original's degenerate zero-size box is not ported.
     */
    @Nullable
    public AABB zone() {
        int range = this.range();
        if (range <= 0) {
            return null;
        }
        BlockPos p = this.worldPosition;
        return new AABB(p.getX() - range, p.getY() - range, p.getZ() - range, p.getX() + range, p.getY() + range, p.getZ() + range);
    }

    private void setRange(int range) {
        if (this.level != null) {
            this.level.setBlock(this.worldPosition, this.getBlockState().setValue(EnervationEmitterBlock.RANGE, range), 3);
        }
        this.setChanged();
    }

    /**
     * One 15-tick step of the original's range logic ({@code TileBlockProtector.java:70-111}, line by line). Public so the pack test can run the
     * steps without waiting 15 ticks each; the ticker is the only production caller.
     */
    public void cycle() {
        if (this.level == null) {
            return;
        }
        int range = this.range();
        if (range == 0) {
            this.saturation = 0;
        }
        if (this.saturation > 0) {
            this.saturation--;
            return;
        }
        int power = Math.min(this.level.getBestNeighborSignal(this.worldPosition), MAX_RANGE);
        boolean decrease = range > power;
        if (range <= power && power > 0) {
            decrease = true;
            if (this.doTakeFromContainer(ASPECT, 1)) {
                if (range < power) {
                    range++;
                    this.setRange(range);
                    this.saturation = 16 - range;
                }
                decrease = false;
            }
        }
        if (decrease && range > 0) {
            this.setRange(range - 1);
        }
    }

    // ------------------------------------------------------------------ ticking

    public static void tick(Level level, BlockPos pos, BlockState state, EnervationEmitterEntity be) {
        int range = state.getValue(EnervationEmitterBlock.RANGE);
        if (level.isClientSide()) {
            if (range > 0) {
                dev.movingcastle.gadomancy.client.EmitterFx.tick(level, pos, range);
            }
            return;
        }
        be.ensureFilter();
        if (++be.ticks >= CYCLE_TICKS) {
            be.ticks = 0;
        }
        if (be.ticks % FILL_TICKS == 0 && be.amount() < CAPACITY) {
            be.pullFromBelow(level, pos);
        }
        if (be.ticks == 0) {
            be.cycle();
        }
        AABB zone = be.zone();
        if (zone != null) {
            // The fuse of a creeper is a private field of vanilla's class: the required mixin accessor (mixin/CreeperAccessor) resets it.
            for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, zone)) {
                ((CreeperAccessor) creeper).gadomancy$setSwell(0);
            }
        }
    }

    /** The host's self-fill reads the filter field itself, so it is set before the first pull (as the packager does). */
    private void ensureFilter() {
        if (!this.filterSet && this.aspectFilterKey() == null) {
            this.setAspectFilter(ASPECT);
        }
        this.filterSet = true;
    }

    /** Original {@code fillJar}: the connectable tile below, if it can output upward and sucks less than this does, gives 1 ordo. */
    private void pullFromBelow(Level level, BlockPos pos) {
        IEssentiaConduit source = EssentiaFlowHandler.conduit(level, pos.below(), Direction.UP);
        if (source == null || !source.releasesOn(Direction.UP) || this.pullStrength() <= source.pull(Direction.UP).strength()) {
            return;
        }
        Holder<IAspect> ordo = Aspects.resolve(level, ASPECT);
        if (ordo != null && source.extract(ordo, 1, Direction.UP, false) == 1) {
            this.doAddToContainer(ASPECT, 1);
        }
    }

    // ------------------------------------------------------------------ the host's essentia store: ordo only, 8, bottom face only, twice the suction

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    protected boolean refuses(ResourceKey<IAspect> key) {
        return !ASPECT.equals(key) || super.refuses(key);
    }

    @Override
    protected int pullStrength() {
        return super.pullStrength() * 2;
    }

    @Override
    public int pullThreshold() {
        return super.pullThreshold() * 2;
    }

    @Override
    public boolean accepts(Holder<IAspect> candidate) {
        return candidate.is(ASPECT);
    }

    @Override
    public boolean connectsOn(Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public boolean receivesOn(Direction face) {
        return face == Direction.DOWN;
    }

    /** Nothing leaves the emitter (original {@code canOutputTo} false). */
    @Override
    public boolean releasesOn(Direction face) {
        return false;
    }

    @Override
    public int extract(Holder<IAspect> taken, int requested, Direction face, boolean simulate) {
        return 0;
    }

    @Override
    public int insert(Holder<IAspect> added, int requested, Direction face, boolean simulate) {
        ResourceKey<IAspect> key = added.unwrapKey().orElse(null);
        if (key == null || face != Direction.DOWN) {
            return 0;
        }
        return simulate ? this.acceptable(key, requested) : requested - this.doAddToContainer(key, requested);
    }

    @Override
    public int roomFor(Holder<IAspect> candidate, Direction face) {
        ResourceKey<IAspect> key = candidate.unwrapKey().orElse(null);
        return key != null && face == Direction.DOWN ? this.acceptable(key, Integer.MAX_VALUE) : 0;
    }

    @Override
    public EssentiaPull pull(@Nullable Direction face) {
        return face != null && face != Direction.DOWN ? EssentiaPull.NONE : super.pull(face);
    }

    // ------------------------------------------------------------------ registry of loaded emitters

    @Override
    public void onLoad() {
        super.onLoad();
        EmitterZones.add(this);
    }

    @Override
    public void setRemoved() {
        EmitterZones.remove(this);
        super.setRemoved();
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("ProtectSaturation", this.saturation);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.saturation = tag.getInt("ProtectSaturation");
    }
}
