package dev.movingcastle.gadomancy.condenser;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectContainer;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.device.mirror.BlockEntityMirrorBase;
import com.leclowndu93150.thaumaturge.content.effect.EffectDispatch;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.gadomancy.registry.GBlocks;
import dev.movingcastle.gadomancy.registry.GItems;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One block of an Essentia Condenser column (adapted from Gadomancy 1.7.10's {@code TileEssentiaCompressor}, LGPL). The part is the
 * block state ({@link CondenserPart}); the master (bottom) holds the storage and runs the only ticker, the middle is the only I/O.
 */
public final class EssentiaCondenserEntity extends BlockEntity implements IEssentiaConduit, IAspectSource {
    public static final int MAX_SIZE = 8;
    /** Q3 a (user): the original's 200 + 350 x size, times four. */
    public static final int BASE_CAPACITY = 800;
    public static final int CAPACITY_PER_SIZE = 1400;
    /** Original {@code getSuctionAmount}: 16 on the middle's four sides. */
    public static final int SUCTION = 16;
    public static final int SEARCH_RANGE = 5;
    /** Block event ids (the chief's effects hook these): 1 = the column was just formed (burst); 2 = the absorb started (param = {@link #packAbsorb}) or ended (0). */
    public static final int EVENT_FORMED = 1;
    public static final int EVENT_ABSORB = 2;
    /** Original: 400 ticks to consume an Element (the animation runs while {@code consumeTick <= 400}). */
    public static final int CONSUME_TICKS = 400;

    private AspectList aspects = AspectList.EMPTY;
    private int size;
    private int ticks;
    private boolean prevFound;
    @Nullable
    private BlockPos latched;
    private int consumeTick;
    /** Synced: the pedestal offset being absorbed ({@link #packAbsorb}), 0 when none. */
    private int absorb;
    private List<BlockPos> sources = List.of();

    public EssentiaCondenserEntity(BlockPos pos, BlockState state) {
        super(GBlocks.ESSENTIA_CONDENSER_BE.get(), pos, state);
    }

    // ---------------------------------------------------------------- parts
    public CondenserPart part() {
        BlockState s = this.getBlockState();
        return s.hasProperty(EssentiaCondenserBlock.PART) ? s.getValue(EssentiaCondenserBlock.PART) : CondenserPart.NONE;
    }

    /** The master of the column this block belongs to, or null (unformed, or the master is gone). */
    @Nullable
    public EssentiaCondenserEntity master() {
        CondenserPart part = this.part();
        if (!part.formed() || this.level == null) {
            return null;
        }
        if (part == CondenserPart.BOTTOM) {
            return this;
        }
        BlockPos at = this.worldPosition.below(part.index());
        BlockState s = this.level.getBlockState(at);
        if (s.is(GBlocks.ESSENTIA_CONDENSER.get()) && s.getValue(EssentiaCondenserBlock.PART) == CondenserPart.BOTTOM
                && this.level.getBlockEntity(at) instanceof EssentiaCondenserEntity m) {
            return m;
        }
        return null;
    }

    private boolean isMiddle() {
        return this.part() == CondenserPart.MIDDLE;
    }

    // ---------------------------------------------------------------- storage (master data, read through any part)
    public int size() {
        EssentiaCondenserEntity m = this.master();
        return m == null ? 0 : m.size;
    }

    public static int capacityFor(int size) {
        return BASE_CAPACITY + CAPACITY_PER_SIZE * size;
    }

    public int capacity() {
        return capacityFor(this.size());
    }

    /** The master's pedestal offset being absorbed (see {@link #packAbsorb}); 0 = none. The chief's absorb effect reads this on the client. */
    public int absorbCode() {
        EssentiaCondenserEntity m = this.master();
        return m == null ? 0 : m.absorb;
    }

    public static int packAbsorb(int dx, int dz) {
        return (dx + 3) * 7 + (dz + 3) + 1;
    }

    /** The pedestal's block offset for a {@link #absorbCode}, as {x, z}; null for 0. */
    @Nullable
    public static int[] unpackAbsorb(int code) {
        return code <= 0 ? null : new int[] {(code - 1) / 7 - 3, (code - 1) % 7 - 3};
    }

    @Override
    public AspectList getAspects() {
        EssentiaCondenserEntity m = this.master();
        return m == null ? AspectList.EMPTY : m.aspects;
    }

    /** Test and tooling access: replaces the master's list (the original's {@code setAspects} did nothing). */
    public void setMasterAspects(AspectList list, int newSize) {
        this.aspects = list;
        this.size = Math.max(0, Math.min(MAX_SIZE, newSize));
        this.changed();
    }

    @Override
    public void setAspects(AspectList list) {
    }

    private boolean canAccept(Holder<IAspect> aspect) {
        EssentiaCondenserEntity m = this.master();
        return m != null && m.aspects.amountOf(aspect) < capacityFor(m.size);
    }

    /** Clears the column data (on unforming). */
    public void clearData() {
        this.aspects = AspectList.EMPTY;
        this.size = 0;
        this.ticks = 0;
        this.prevFound = false;
        this.latched = null;
        this.consumeTick = 0;
        this.absorb = 0;
        this.sources = List.of();
        this.changed();
    }

    // ---------------------------------------------------------------- IAspectSource (middle only)
    @Override
    public boolean accepts(Holder<IAspect> aspect) {
        return this.isMiddle() && this.canAccept(aspect);
    }

    /** Original {@code addToContainer}: returns the remainder that did not fit. */
    @Override
    public int fill(Holder<IAspect> aspect, int amount) {
        EssentiaCondenserEntity m = this.master();
        if (!this.isMiddle() || m == null || amount <= 0) {
            return amount;
        }
        int room = capacityFor(m.size) - m.aspects.amountOf(aspect);
        int added = Math.max(0, Math.min(amount, room));
        if (added > 0) {
            m.aspects = m.aspects.add(aspect, added);
            m.changed();
        }
        return amount - added;
    }

    /** Original {@code takeFromContainer}: all or nothing. */
    @Override
    public boolean drain(Holder<IAspect> aspect, int amount) {
        EssentiaCondenserEntity m = this.master();
        if (!this.isMiddle() || m == null || amount <= 0 || m.aspects.amountOf(aspect) < amount) {
            return false;
        }
        m.aspects = m.aspects.remove(aspect, amount);
        m.changed();
        return true;
    }

    @Override
    public boolean isBlocked() {
        return false;
    }

    // ---------------------------------------------------------------- essentia conduit (middle, four sides)
    private boolean takes(Direction side) {
        return side != null && this.isMiddle() && side.getAxis().isHorizontal();
    }

    @Override
    public int insert(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        if (!this.takes(side)) {
            return 0;
        }
        EssentiaCondenserEntity m = this.master();
        if (m == null) {
            return 0;
        }
        int n = Math.min(count, capacityFor(m.size) - m.aspects.amountOf(type));
        if (n <= 0) {
            return 0;
        }
        if (!simulate) {
            m.aspects = m.aspects.add(type, n);
            m.changed();
        }
        return n;
    }

    @Override
    public int roomFor(Holder<IAspect> type, Direction side) {
        EssentiaCondenserEntity m = this.master();
        return !this.takes(side) || m == null ? 0 : Math.max(0, capacityFor(m.size) - m.aspects.amountOf(type));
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
        return this.takes(side) ? EssentiaPull.any(SUCTION) : EssentiaPull.NONE;
    }

    @Override
    public int pullThreshold() {
        return 0;
    }

    /** False: tubes and jars cannot take its essentia (original {@code isConnectable} false; the matrix and mirrors use the source side). */
    @Override
    public boolean releasesOn(Direction side) {
        return false;
    }

    @Override
    public boolean receivesOn(Direction side) {
        return this.takes(side);
    }

    @Override
    public boolean connectsOn(Direction side) {
        return false;
    }

    // ---------------------------------------------------------------- tickers (formed master)
    public static void serverTick(Level level, BlockPos pos, BlockState state, EssentiaCondenserEntity be) {
        if (level instanceof ServerLevel server) {
            be.tickServer(server);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, EssentiaCondenserEntity be) {
        be.vortexEntities(level);
        // the chief's effects (lightning, crumbs, trails, absorb): client only, spawned from here and nowhere else
        dev.movingcastle.gadomancy.client.CondenserFx.tick(level, pos, be);
    }

    private void tickServer(ServerLevel level) {
        this.ticks++;
        if ((this.prevFound || this.ticks % 100 == 0) && this.ticks % 10 == 0) {
            // the source list is cached (TC4's EssentiaHandler cached it too): rescanned every 100 ticks, pulled from every 10 while finding
            if (this.ticks % 100 == 0 || this.sources.isEmpty()) {
                this.sources = this.scanSources(level);
            }
            this.prevFound = !this.sources.isEmpty() && this.pullOne(level);
        }
        if ((this.size < MAX_SIZE && this.ticks % 40 == 0) || this.latched != null) {
            this.consumeElements(level);
        }
        this.vortexEntities(level);
    }

    /** Original {@code vortexEntities}: both sides, every tick, once enlarged. */
    private void vortexEntities(Level level) {
        if (this.size <= 0) {
            return;
        }
        BlockPos p = this.worldPosition;
        // original box: the block corner +-0.5 grown by 4 (not centred on the block)
        AABB box = new AABB(p.getX() - 0.5, p.getY() - 0.5, p.getZ() - 0.5, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5).inflate(4.0);
        for (Entity e : level.getEntitiesOfClass(Entity.class, box, x -> !x.isRemoved())) {
            this.applyMovement(e);
        }
    }

    /** Original {@code applyMovementVectors}. */
    private void applyMovement(Entity e) {
        double mult = this.size * 0.125;
        double vx = (this.worldPosition.getX() + 0.5 - e.getX()) / 8.0;
        double vy = (this.worldPosition.getY() + 1.5 - e.getY()) / 8.0;
        double vz = (this.worldPosition.getZ() + 0.5 - e.getZ()) / 8.0;
        double len = Math.sqrt(vx * vx + vy * vy + vz * vz);
        double f = 1.0 - len;
        if (f > 0.0 && len > 1.0E-9) {
            f *= f;
            e.setDeltaMovement(e.getDeltaMovement().add(vx / len * f * 0.08 * mult, vy / len * f * 0.11 * mult, vz / len * f * 0.08 * mult));
            if (!(e instanceof Player)) {
                e.hasImpulse = true;
            }
        }
    }

    // ---------------------------------------------------------------- pulling
    /**
     * Original {@code searchSources}: the six slabs of {@code EssentiaHandler.getSources} (range 5) in the order DOWN, UP, NORTH, SOUTH,
     * WEST, EAST: along the slab's axis 0..4 blocks out (the centre line included), +-5 across. Only block entities with an aspect source.
     */
    private List<BlockPos> scanSources(ServerLevel level) {
        BlockPos origin = this.worldPosition;
        Set<BlockPos> found = new LinkedHashSet<>();
        Direction[] order = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (Direction dir : order) {
            for (int aa = -SEARCH_RANGE; aa <= SEARCH_RANGE; aa++) {
                for (int bb = -SEARCH_RANGE; bb <= SEARCH_RANGE; bb++) {
                    for (int cc = 0; cc < SEARCH_RANGE; cc++) {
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
                        if (be == null || be instanceof EssentiaCondenserEntity || this.linkedMirror(be)) {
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

    /** The original skipped a mirror whose link is the searching tile; here, a mirror linked to any part of this column. */
    private boolean linkedMirror(BlockEntity be) {
        if (!(be instanceof BlockEntityMirrorBase mirror) || mirror.link == null || this.level == null) {
            return false;
        }
        if (!mirror.link.dimension().equals(this.level.dimension())) {
            return false;
        }
        BlockPos l = mirror.link.pos();
        return l.getX() == this.worldPosition.getX() && l.getZ() == this.worldPosition.getZ()
                && l.getY() >= this.worldPosition.getY() && l.getY() <= this.worldPosition.getY() + 2;
    }

    /** Original {@code searchForEssentia}: the first aspect (registry order) some source gives one of. */
    private boolean pullOne(ServerLevel level) {
        Registry<IAspect> registry = level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
        for (Holder.Reference<IAspect> aspect : registry.holders().toList()) {
            if (this.doDrain(level, aspect)) {
                this.aspects = this.aspects.add(aspect, 1);
                this.changed();
                return true;
            }
        }
        return false;
    }

    /** Original {@code doDrain}: a source whose total is at most this condenser's, while this one has room. */
    private boolean doDrain(ServerLevel level, Holder<IAspect> aspect) {
        if (this.aspects.amountOf(aspect) >= capacityFor(this.size)) {
            return false;
        }
        int mine = this.aspects.totalAmount();
        for (BlockPos at : this.sources) {
            if (!level.hasChunkAt(at) || !(level.getCapability(AspectCapabilities.CONTAINER, at, null) instanceof IAspectSource source)) {
                continue;
            }
            if (source.getAspects().totalAmount() <= mine && source.drain(aspect, 1)) {
                BlockEntity be = level.getBlockEntity(at);
                if (be != null) {
                    be.setChanged();
                }
                EffectDispatch.spawnEssentiaStream(level, Vec3.atCenterOf(this.worldPosition.above()), Vec3.atCenterOf(at),
                        aspect.value().color(), 0);
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Elements of Darkness
    /** Original {@code consumeElements}: every 40 ticks look for a pedestal holding an Element in the 7 x 7 at the master's level; 400 ticks each. */
    private void consumeElements(ServerLevel level) {
        if (this.latched != null) {
            if (!this.checkPedestal(level, this.latched)) {
                this.unlatch(level);
                return;
            }
            this.consumeTick++;
            if (this.consumeTick > CONSUME_TICKS) {
                if (level.getBlockEntity(this.latched) instanceof BlockEntityPedestal pedestal) {
                    pedestal.setItem(ItemStack.EMPTY);
                }
                this.size = Math.min(MAX_SIZE, this.size + 1);
                this.unlatch(level);
                this.changed();
            }
            return;
        }
        for (int xx = -3; xx <= 3; xx++) {
            for (int zz = -3; zz <= 3; zz++) {
                BlockPos at = this.worldPosition.offset(xx, 0, zz);
                if (this.checkPedestal(level, at)) {
                    this.latched = at;
                    this.consumeTick = 0;
                    this.absorb = packAbsorb(xx, zz);
                    level.blockEvent(this.worldPosition, GBlocks.ESSENTIA_CONDENSER.get(), EVENT_ABSORB, this.absorb);
                    this.changed();
                    return;
                }
            }
        }
    }

    private void unlatch(ServerLevel level) {
        this.latched = null;
        this.consumeTick = 0;
        if (this.absorb != 0) {
            this.absorb = 0;
            level.blockEvent(this.worldPosition, GBlocks.ESSENTIA_CONDENSER.get(), EVENT_ABSORB, 0);
            this.changed();
        }
    }

    private boolean checkPedestal(ServerLevel level, BlockPos at) {
        if (!level.hasChunkAt(at) || !level.getBlockState(at).is(TTBlocks.PEDESTAL_ANCIENT.get())) {
            return false;
        }
        return level.getBlockEntity(at) instanceof BlockEntityPedestal pedestal && pedestal.getItem().is(GItems.ELEMENT_OF_DARKNESS.get());
    }

    /** Client: remember the absorb the server announced (late joiners get it from the update tag). */
    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == EVENT_ABSORB) {
            this.absorb = param;
            return true;
        }
        return id == EVENT_FORMED;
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
        tag.putInt("size", this.size);
        tag.putInt("absorb", this.absorb);
        ListTag list = new ListTag();
        for (AspectInstance a : this.aspects.entries()) {
            a.aspect().unwrapKey().ifPresent(k -> {
                CompoundTag e = new CompoundTag();
                e.putString("aspect", k.location().toString());
                e.putInt("amount", a.amount());
                list.add(e);
            });
        }
        tag.put("aspects", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.size = Math.max(0, Math.min(MAX_SIZE, tag.getInt("size")));
        this.absorb = tag.getInt("absorb");
        AspectList loaded = AspectList.EMPTY;
        for (Tag t : tag.getList("aspects", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            ResourceLocation id = ResourceLocation.tryParse(e.getString("aspect"));
            int amount = e.getInt("amount");
            if (id == null || amount <= 0) {
                continue;
            }
            Holder<IAspect> aspect = Aspects.resolve(registries, net.minecraft.resources.ResourceKey.create(IAspect.REGISTRY_KEY, id));
            if (aspect != null) {
                loaded = loaded.add(aspect, amount);
            }
        }
        this.aspects = loaded;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Needed so the {@link IAspectContainer} default methods are not ambiguous. */
    @Override
    public int amountOf(Holder<IAspect> aspect) {
        return this.getAspects().amountOf(aspect);
    }
}
