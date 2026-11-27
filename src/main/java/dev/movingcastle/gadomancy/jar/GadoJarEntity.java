package dev.movingcastle.gadomancy.jar;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import javax.annotation.Nullable;

/**
 * The block entity of every G3-1 jar: the sticky normal, void and mirrored jars and the standing mirrored jar (one class, four types,
 * the {@link JarKind} from the block).
 *
 * <p><b>Faces.</b> The host jar's essentia faces are hard-wired to {@code UP} (and {@code AbstractBlockEntityJar.insert} compares
 * against {@code Direction.UP} itself), so this class overrides {@code connectsOn/receivesOn/releasesOn} and {@code insert/extract/roomFor}
 * to use {@link #top()}, the face opposite the one the jar hangs from. The host's {@code SingleAspectStorage} views and the capability
 * filters ask {@code connectsOn/receivesOn/releasesOn}, so they follow without change. The host's self-fill (from the conduit "above")
 * is private and uses {@code pos.above()}; {@link #tickJar} is a copy that looks at {@code pos.relative(top())}.
 *
 * <p><b>Void.</b> The host's void block entity is final, so its overrides are copied here behind {@code kind == VOID}
 * (unbounded insert, excess voided, flux leak 1 in 250, suction 48/32).
 *
 * <p><b>Mirrored.</b> {@code networkId} joins {@link MirrorNetworks}; contents changes tell the network (one pass, then idle when even).
 */
public final class GadoJarEntity extends AbstractBlockEntityJar {
    private static final String NETWORK_KEY = "NetworkId";
    private static final int LEAK_ODDS = 250;
    private static final float LEAK_FLUX = 1.0F;

    private final JarKind kind;
    @Nullable
    private UUID networkId;
    /** The network this entity is currently registered in ({@code null}: none). */
    @Nullable
    private UUID joined;
    private boolean loaded;
    private int fillTicks;

    public GadoJarEntity(BlockPos pos, BlockState state) {
        super(((GadoJarBlock) state.getBlock()).jarType(), pos, state);
        this.kind = ((GadoJarBlock) state.getBlock()).kind();
    }

    public JarKind kind() {
        return this.kind;
    }

    /** The face opposite the one the jar hangs from: tubes connect and essentia flows here (UP for a standing jar). */
    public Direction top() {
        BlockState state = this.getBlockState();
        return state.hasProperty(GadoJarBlock.FACING) ? state.getValue(GadoJarBlock.FACING).getOpposite() : Direction.UP;
    }

    /** Room this jar has for {@code key} (0 for another aspect, another label, or a full jar): the network's compatibility test. */
    int acceptsFromNetwork(ResourceKey<IAspect> key) {
        return this.acceptable(key, Integer.MAX_VALUE);
    }

    /** Adds to this jar for the network; returns what did not fit. */
    int addFromNetwork(ResourceKey<IAspect> key, int amount) {
        return this.doAddToContainer(key, amount);
    }

    void takeForNetwork(ResourceKey<IAspect> key, int amount) {
        this.doTakeFromContainer(key, amount);
    }

    @Nullable
    public UUID networkId() {
        return this.networkId;
    }

    /** Sets the network (server: leave the old, join the new, sync). */
    public void setNetworkId(@Nullable UUID id) {
        this.networkId = id;
        this.refreshNetwork();
        this.setChangedAndSync();
    }

    // ------------------------------------------------------------------ faces

    @Override
    public boolean connectsOn(Direction face) {
        return face == this.top();
    }

    @Override
    public boolean receivesOn(Direction face) {
        return face == this.top();
    }

    @Override
    public boolean releasesOn(Direction face) {
        return face == this.top();
    }

    @Override
    public int insert(Holder<IAspect> added, int requested, Direction face, boolean simulate) {
        ResourceKey<IAspect> key = added.unwrapKey().orElse(null);
        if (key == null || face != this.top()) {
            return 0;
        }
        return simulate ? this.acceptable(key, requested) : requested - this.doAddToContainer(key, requested);
    }

    @Override
    public int extract(Holder<IAspect> taken, int requested, Direction face, boolean simulate) {
        if (face != this.top() || requested <= 0) {
            return 0;
        }
        ResourceKey<IAspect> key = taken.unwrapKey().orElse(null);
        if (key == null) {
            return 0;
        }
        if (!simulate) {
            return this.doTakeFromContainer(key, requested) ? requested : 0;
        }
        return this.amount() >= requested && key.equals(this.aspectKey()) ? requested : 0;
    }

    @Override
    public int roomFor(Holder<IAspect> candidate, Direction face) {
        ResourceKey<IAspect> key = candidate.unwrapKey().orElse(null);
        return key != null && face == this.top() ? this.acceptable(key, Integer.MAX_VALUE) : 0;
    }

    // ------------------------------------------------------------------ self-fill from the top neighbour (copy of the host's private pullFromAbove)

    public static void tickJar(Level level, BlockPos pos, BlockState state, GadoJarEntity jar) {
        if (++jar.fillTicks % 5 == 0 && jar.shouldFillFromAbove()) {
            jar.pullFromTop(level, pos);
        }
    }

    private void pullFromTop(Level level, BlockPos pos) {
        Direction top = this.top();
        Direction touching = top.getOpposite();
        IEssentiaConduit source = EssentiaFlowHandler.conduit(level, pos.relative(top), touching);
        if (source == null || !source.releasesOn(touching)) {
            return;
        }
        int ownPull = this.pullStrength();
        if (ownPull <= source.pull(touching).strength()) {
            return;
        }
        Holder<IAspect> chosen = this.pickPulled(level, source, ownPull, touching);
        if (chosen == null) {
            return;
        }
        Optional<ResourceKey<IAspect>> key = chosen.unwrapKey();
        if (key.isPresent() && source.extract(chosen, 1, touching, false) == 1) {
            this.doAddToContainer(key.get(), 1);
        }
    }

    @Nullable
    private Holder<IAspect> pickPulled(Level level, IEssentiaConduit source, int ownPull, Direction touching) {
        ResourceKey<IAspect> fixed = this.aspectFilterKey() != null ? this.aspectFilterKey() : this.aspectKey();
        if (fixed != null) {
            return Aspects.resolve(level, fixed);
        }
        Holder<IAspect> offered = source.heldAspect(touching);
        boolean sourceTooThin = source.heldAmount(touching) < 1;
        return !sourceTooThin && ownPull >= source.pullThreshold() ? offered : null;
    }

    // ------------------------------------------------------------------ the void jar's rules (host BlockEntityJarVoid is final: copied)

    @Override
    protected int doAddToContainer(ResourceKey<IAspect> key, int requested) {
        if (this.kind == JarKind.VOID) {
            if (requested <= 0) {
                return 0;
            }
            if (this.refuses(key)) {
                return requested;
            }
            if (super.doAddToContainer(key, requested) > 0) {
                this.rollLeak();
            }
            this.contentsChanged();
            return 0;
        }
        int left = super.doAddToContainer(key, requested);
        this.contentsChanged();
        return left;
    }

    @Override
    protected boolean doTakeFromContainer(ResourceKey<IAspect> key, int requested) {
        boolean taken = super.doTakeFromContainer(key, requested);
        if (taken) {
            this.contentsChanged();
        }
        return taken;
    }

    @Override
    public int storageInsertLimit(int requested) {
        return this.kind == JarKind.VOID ? requested : super.storageInsertLimit(requested);
    }

    @Override
    public void onStorageVoided(int voided) {
        if (this.kind == JarKind.VOID) {
            this.rollLeak();
        }
    }

    @Override
    protected boolean shouldFillFromAbove() {
        return this.kind == JarKind.VOID || super.shouldFillFromAbove();
    }

    @Override
    protected int acceptable(ResourceKey<IAspect> key, int requested) {
        if (this.kind == JarKind.VOID) {
            return requested > 0 && !this.refuses(key) ? requested : 0;
        }
        return super.acceptable(key, requested);
    }

    @Override
    protected int pullStrength() {
        if (this.kind == JarKind.VOID) {
            return this.aspectFilterKey() != null && this.amount() < 250 ? 48 : 32;
        }
        return super.pullStrength();
    }

    @Override
    public int pullThreshold() {
        if (this.kind == JarKind.VOID) {
            return this.aspectFilterKey() != null ? 48 : 32;
        }
        return super.pullThreshold();
    }

    private void rollLeak() {
        if (this.level instanceof ServerLevel server && server.getRandom().nextInt(LEAK_ODDS) == 0) {
            AuraHelper.addFlux(server, this.worldPosition, LEAK_FLUX);
        }
    }

    // ------------------------------------------------------------------ content changes tell the mirrored network

    @Override
    public void emptyJar() {
        super.emptyJar();
        this.contentsChanged();
    }

    @Override
    protected void clearAspect() {
        super.clearAspect();
        this.contentsChanged();
    }

    @Override
    protected void replaceContents(ResourceKey<IAspect> newAspect, int newAmount) {
        super.replaceContents(newAspect, newAmount);
        this.contentsChanged();
    }

    @Override
    public void setAspects(com.leclowndu93150.thaumaturge.api.aspect.AspectList aspects) {
        super.setAspects(aspects);
        this.contentsChanged();
    }

    /** The host's storage views commit through here (tubes, phials, hoppers' essentia equivalents). */
    @Override
    public void onStorageCommitted() {
        super.onStorageCommitted();
        this.contentsChanged();
    }

    private void contentsChanged() {
        if (this.networkId != null && this.joined != null && this.level != null && !this.level.isClientSide()) {
            MirrorNetworks.changed(this);
        }
    }

    // ------------------------------------------------------------------ network membership

    @Override
    public void onLoad() {
        super.onLoad();
        this.loaded = true;
        this.refreshNetwork();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        this.loaded = false;
        MirrorNetworks.leave(this, this.joined);
        this.joined = null;
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.loaded = false;
        MirrorNetworks.leave(this, this.joined);
        this.joined = null;
    }

    private void refreshNetwork() {
        if (this.kind != JarKind.MIRRORED || !this.loaded || this.level == null || this.level.isClientSide()) {
            return;
        }
        if (this.joined != null && !this.joined.equals(this.networkId)) {
            MirrorNetworks.leave(this, this.joined);
            this.joined = null;
        }
        if (this.networkId != null && this.joined == null) {
            this.joined = this.networkId;
            MirrorNetworks.join(this, this.networkId);
        }
    }

    // ------------------------------------------------------------------ save, sync and the item's components

    @Override
    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        this.networkId = input.hasUUID(NETWORK_KEY) ? input.getUUID(NETWORK_KEY) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        if (this.networkId != null) {
            output.putUUID(NETWORK_KEY, this.networkId);
        }
    }

    @Override
    public void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.networkId != null) {
            components.set(GDataComponents.NETWORK_ID.get(), this.networkId);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        UUID id = components.get(GDataComponents.NETWORK_ID.get());
        if (id != null && this.kind == JarKind.MIRRORED) {
            this.networkId = id;
            this.refreshNetwork();
            this.contentsChanged();
        }
    }
}
