package dev.movingcastle.gadomancy.block;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCrystalAccess;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import dev.movingcastle.gadomancy.aura.AuraEffectHooks;
import dev.movingcastle.gadomancy.entity.PylonCrystalEntity;
import dev.movingcastle.gadomancy.registry.GBlocks;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One Aura Pylon of a column (adapted from Gadomancy 1.7.10's {@code TileAuraPylon}, LGPL). The role is the block state
 * ({@link PylonRole}). Column layout, from the top: peak, master, middle, input; the master is at {@code input + 2}.
 *
 * <ul>
 *   <li>every formed pylon carries the column's {@link #aspect()} (synced, for the client visuals of G1-2b);</li>
 *   <li>the master holds the crystal (data, not an entity) and runs the only ticker: crystal scan and pull every tick while none is
 *       held, the input's essentia draw every 16th tick, the burn every 32nd, the effect hook while the input holds any;</li>
 *   <li>the input holds the essentia ({@link #amount()}, at most {@link #CAPACITY}) and is the column's essentia conduit.</li>
 * </ul>
 */
public final class AuraPylonBlockEntity extends BlockEntity implements IEssentiaConduit {
    /** Original {@code getMinimumSuction}. */
    public static final int SUCTION = 64;
    /** Original {@code maxAmount} per tile, three pylons in a column. */
    public static final int CAPACITY = 5 * 3;
    public static final double SCAN_RADIUS = 8.0;
    /** The original's pickup delay of the held item entity. */
    public static final int HOLD_DELAY = 60;
    /** Ticks between crystal scans while no candidate is in range (power of two; idle content costs nothing). */
    public static final int IDLE_SCAN_PERIOD = 16;

    @Nullable
    private ResourceKey<IAspect> aspect;
    private int amount;
    private ItemStack crystal = ItemStack.EMPTY;
    private int ticks;
    /** Original {@code timeSinceLastItemInfo}: ticks since the held crystal entity last told the master it is there. */
    private int sinceInfo;
    /**
     * Idle pylons cost nothing: with no crystal held and no candidate seen by the last scan, the 17x1x17 item query runs only every
     * {@link #IDLE_SCAN_PERIOD} ticks (staggered per position); while a candidate is in range it runs every tick, as the original. Not saved.
     */
    private boolean fastScan = true;
    /** Number of crystal scans run; exists for tests. Not saved. */
    private int scanCount;
    /** Client only: the master's orbitals (an {@code Object} so this class never names a client class). */
    public Object clientFx;

    public AuraPylonBlockEntity(BlockPos pos, BlockState state) {
        super(GBlocks.AURA_PYLON_BE.get(), pos, state);
    }

    // ---------------------------------------------------------------- client fields (G1-2b reads these)
    public PylonRole role() {
        return this.getBlockState().getValue(AuraPylonBlock.ROLE);
    }

    @Nullable
    public ResourceKey<IAspect> aspect() {
        return this.aspect;
    }

    /** The input's essentia (zero on the other pylons). */
    public int amount() {
        return this.amount;
    }

    /** The held crystal (master only; empty otherwise). Synced. */
    public ItemStack crystal() {
        return this.crystal;
    }

    /** Client: the formed master drives the wisps, the essentia trail and the orbitals (client class, loaded only here). */
    public static void clientTick(Level level, BlockPos pos, BlockState state, AuraPylonBlockEntity be) {
        if (state.getValue(AuraPylonBlock.ROLE) == PylonRole.MASTER) {
            dev.movingcastle.gadomancy.client.PylonFx.tick(level, pos, be);
        }
    }

    /** How many crystal scans this master has run (for tests). */
    public int scanCount() {
        return this.scanCount;
    }

    /** Original {@code canStillHoldItem}. */
    public boolean canStillHoldItem() {
        return this.role() == PylonRole.MASTER;
    }

    /** Original {@code informMaster} and {@code broadcastItemStack}: the held entity is there, with this stack. */
    public void informMaster(ItemStack stack) {
        this.sinceInfo = 0;
        if (!this.crystal.isEmpty()) {
            this.crystal = stack.copy();
        }
    }

    // ---------------------------------------------------------------- geometry (master-relative)
    public static BlockPos inputOf(BlockPos master) {
        return master.below(2);
    }

    public static BlockPos peakOf(BlockPos master) {
        return master.above();
    }

    /** The point the crystal scan is centred on: the middle of the three pylons. */
    public static Vec3 columnMiddle(BlockPos master) {
        return new Vec3(master.getX() + 0.5, master.getY() - 0.5, master.getZ() + 0.5);
    }

    /** Where the held crystal hovers (original: middle pylon, y + 0.3 of the scan centre). */
    public static Vec3 hover(BlockPos master) {
        return new Vec3(master.getX() + 0.5, master.getY() - 0.2, master.getZ() + 0.5);
    }

    /** A crystal this close to it is caught (original: under 1 block from the master's bottom face centre). */
    private static Vec3 catchPoint(BlockPos master) {
        return new Vec3(master.getX() + 0.5, master.getY(), master.getZ() + 0.5);
    }

    // ---------------------------------------------------------------- master ticker
    public static void serverTick(Level level, BlockPos pos, BlockState state, AuraPylonBlockEntity be) {
        if (level instanceof ServerLevel server && state.getValue(AuraPylonBlock.ROLE) == PylonRole.MASTER) {
            be.tickMaster(server);
        }
    }

    private void tickMaster(ServerLevel level) {
        this.ticks++;
        BlockPos masterPos = this.worldPosition;
        if (level.getBlockEntity(inputOf(masterPos)) instanceof AuraPylonBlockEntity input && input.role() == PylonRole.INPUT) {
            if ((this.ticks & 15) == 0) {
                input.drawFromBelow(level);
            }
            if (input.amount > 0 && this.aspect != null) {
                if ((this.ticks & 31) == 0) {
                    input.setAmount(input.amount - 1);
                }
                Holder<IAspect> held = Aspects.resolve(level, this.aspect);
                if (held != null) {
                    AuraEffectHooks.dispatch().burn(level, masterPos, held, columnMiddle(masterPos), this.ticks);
                }
            }
        }
        this.sinceInfo++;
        if (!this.crystal.isEmpty() && this.sinceInfo > 8) {
            this.removeCrystal(level);
        }
        if (this.crystal.isEmpty()) {
            long h = this.worldPosition.asLong();
            int stagger = (int) (h ^ (h >>> 32));
            if (this.fastScan || ((this.ticks + stagger) & (IDLE_SCAN_PERIOD - 1)) == 0) {
                this.fastScan = this.scanForCrystal(level);
            }
        }
    }

    private static boolean isCandidate(ItemEntity e) {
        return !e.isRemoved() && !(e instanceof PylonCrystalEntity) && EssentiaCrystalAccess.aspect(e.getItem()) != null;
    }

    /**
     * Original {@code tryVortexPossibleItems}: the nearest crystal item within 8 blocks of the column middle is pulled, then caught. The
     * original's box is x/z block corner +-0.5 inflated by 8 (centred on the corner, not the block centre) and y +-0.5 around the middle.
     */
    private boolean scanForCrystal(ServerLevel level) {
        this.scanCount++;
        BlockPos p = this.worldPosition;
        Vec3 mid = columnMiddle(p);
        AABB box = new AABB(p.getX() - 0.5, mid.y - 0.5, p.getZ() - 0.5, p.getX() + 0.5, mid.y + 0.5, p.getZ() + 0.5).inflate(SCAN_RADIUS);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box, AuraPylonBlockEntity::isCandidate);
        if (items.isEmpty()) {
            return false;
        }
        Vec3 dummy = catchPoint(p);
        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ItemEntity e : items) {
            double d = e.position().distanceToSqr(dummy);
            if (d <= bestDist) {
                best = e;
                bestDist = d;
            }
        }
        if (best == null) {
            return false;
        }
        if (Math.sqrt(bestDist) < 1.0) {
            this.catchCrystal(level, best);
        } else {
            this.pull(best);
        }
        return true;
    }

    /** Original {@code applyMovementVectors}. */
    private void pull(ItemEntity e) {
        Vec3 to = new Vec3(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5).subtract(e.position());
        double vx = to.x / 15.0;
        double vy = to.y / 15.0;
        double vz = to.z / 15.0;
        double len = Math.sqrt(vx * vx + vy * vy + vz * vz);
        double f = 1.0 - len;
        if (f > 0.0 && len > 1.0E-6) {
            f *= f;
            e.setDeltaMovement(e.getDeltaMovement().add(vx / len * f * 0.15, vy / len * f * 0.25, vz / len * f * 0.15));
            e.hasImpulse = true;
        }
    }

    private void catchCrystal(ServerLevel level, ItemEntity e) {
        ItemStack stack = e.getItem();
        Holder<IAspect> held = EssentiaCrystalAccess.aspect(stack);
        if (held == null || held.unwrapKey().isEmpty()) {
            return;
        }
        ItemStack one = stack.copyWithCount(1);
        stack.shrink(1);
        if (stack.isEmpty()) {
            e.discard();
        } else {
            e.setItem(stack);
        }
        this.crystal = one;
        this.sinceInfo = 0;
        // original: a fresh permanent entity pinned under the peak, motion zero, pickup delay 60
        level.addFreshEntity(new PylonCrystalEntity(level, hover(this.worldPosition), one.copy(), this.worldPosition));
        this.setColumnAspect(level, held.unwrapKey().get());
    }

    /**
     * Original {@code informItemRemoval}: clears the crystal and the aspect and empties the input. Runs when the held entity has been
     * silent for more than 8 ticks (a player took it).
     */
    public void removeCrystal(ServerLevel level) {
        this.crystal = ItemStack.EMPTY;
        this.fastScan = true;
        this.setColumnAspect(level, null);
        if (level.getBlockEntity(inputOf(this.worldPosition)) instanceof AuraPylonBlockEntity input) {
            input.setAmount(0);
        }
        this.changed();
    }

    /**
     * The column is being broken: the held crystal entity becomes a plain item at once (original: it noticed within 8 ticks that its master
     * is gone and dropped itself). With no entity found, the stored crystal drops instead.
     */
    public void dropCrystal(ServerLevel level) {
        if (this.crystal.isEmpty()) {
            return;
        }
        Vec3 h = hover(this.worldPosition);
        List<PylonCrystalEntity> held = level.getEntitiesOfClass(PylonCrystalEntity.class, new AABB(h, h).inflate(1.0),
                e -> e.master().equals(this.worldPosition));
        if (held.isEmpty()) {
            level.addFreshEntity(new ItemEntity(level, h.x, h.y, h.z, this.crystal.copy()));
        }
        for (PylonCrystalEntity e : held) {
            e.release();
        }
        this.crystal = ItemStack.EMPTY;
    }

    /** Sets the aspect on the four parts of the column (master, middle, input, peak). */
    private void setColumnAspect(ServerLevel level, @Nullable ResourceKey<IAspect> key) {
        BlockPos m = this.worldPosition;
        for (BlockPos p : new BlockPos[] {m, m.below(), inputOf(m)}) {
            if (level.getBlockEntity(p) instanceof AuraPylonBlockEntity pylon) {
                pylon.aspect = key;
                pylon.changed();
            }
        }
        if (level.getBlockEntity(peakOf(m)) instanceof PylonPeakBlockEntity peak) {
            peak.setAspect(key);
        }
    }

    /** Resets this pylon's column data (on unforming). */
    public void clearData() {
        this.aspect = null;
        this.amount = 0;
        this.crystal = ItemStack.EMPTY;
        this.sinceInfo = 0;
        this.ticks = 0;
        this.changed();
    }

    // ---------------------------------------------------------------- input
    private void setAmount(int value) {
        int next = Math.max(0, Math.min(CAPACITY, value));
        if (next == this.amount) {
            return;
        }
        boolean flip = (next > 0) != (this.amount > 0);
        this.amount = next;
        this.changed();
        if (flip && this.level != null && this.level.getBlockEntity(this.worldPosition.above(3)) instanceof PylonPeakBlockEntity peak) {
            peak.setLit(next > 0);
        }
    }

    /** Original {@code handleIO}: one unit of the crystal's aspect from the conduit below (filtered pull, the Dynamo's pattern). */
    public void drawFromBelow(ServerLevel level) {
        if (this.role() != PylonRole.INPUT || this.aspect == null || this.amount >= CAPACITY) {
            return;
        }
        Direction touching = Direction.UP;
        IEssentiaConduit source = EssentiaFlowHandler.conduit(level, this.worldPosition.below(), touching);
        Holder<IAspect> want = Aspects.resolve(level, this.aspect);
        if (source == null || want == null || !source.connectsOn(touching) || !source.releasesOn(touching)) {
            return;
        }
        Holder<IAspect> offered = source.heldAspect(touching);
        if (offered != null && offered.is(this.aspect) && source.heldAmount(touching) >= 1
                && source.pull(touching).strength() < SUCTION && SUCTION >= source.pullThreshold()
                && source.extract(want, 1, touching, false) == 1) {
            this.setAmount(this.amount + 1);
        }
    }

    private boolean takes(Holder<IAspect> type, Direction side) {
        return side == Direction.DOWN && this.role() == PylonRole.INPUT && this.aspect != null && type.is(this.aspect);
    }

    // ---------------------------------------------------------------- essentia conduit (input, bottom face)
    @Override
    public int insert(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        if (!this.takes(type, side)) {
            return 0;
        }
        int n = Math.min(count, CAPACITY - this.amount);
        if (n > 0 && !simulate) {
            this.setAmount(this.amount + n);
        }
        return Math.max(n, 0);
    }

    @Override
    public int roomFor(Holder<IAspect> type, Direction side) {
        return this.takes(type, side) ? CAPACITY - this.amount : 0;
    }

    @Override
    public int extract(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        return 0;
    }

    @Nullable
    @Override
    public Holder<IAspect> heldAspect(@Nullable Direction side) {
        return null;
    }

    @Override
    public int heldAmount(@Nullable Direction side) {
        return 0;
    }

    @Override
    public EssentiaPull pull(@Nullable Direction side) {
        if (side == Direction.DOWN && this.role() == PylonRole.INPUT && this.aspect != null && this.amount < CAPACITY && this.level != null) {
            return EssentiaPull.of(Aspects.resolve(this.level, this.aspect), SUCTION);
        }
        return EssentiaPull.NONE;
    }

    @Override
    public int pullThreshold() {
        return 0;
    }

    /** False: a jar below must not pull the pylon's essentia back (original {@code canOutputTo} false). */
    @Override
    public boolean releasesOn(Direction side) {
        return false;
    }

    @Override
    public boolean receivesOn(Direction side) {
        return side == Direction.DOWN && this.role() == PylonRole.INPUT;
    }

    @Override
    public boolean connectsOn(Direction side) {
        return side == Direction.DOWN && this.role() == PylonRole.INPUT;
    }

    // ---------------------------------------------------------------- sync and save
    private void changed() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.aspect != null) {
            tag.putString("Aspect", this.aspect.location().toString());
        }
        tag.putInt("Amount", this.amount);
        if (!this.crystal.isEmpty()) {
            tag.put("Crystal", this.crystal.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.aspect = tag.contains("Aspect") ? ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(tag.getString("Aspect"))) : null;
        this.amount = tag.getInt("Amount");
        this.crystal = tag.contains("Crystal") ? ItemStack.parseOptional(registries, tag.getCompound("Crystal")) : ItemStack.EMPTY;
        // grace for the held entity to load with its chunk before the master decides it is gone
        this.sinceInfo = this.crystal.isEmpty() ? 0 : -100;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
