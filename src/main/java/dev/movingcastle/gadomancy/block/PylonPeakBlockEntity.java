package dev.movingcastle.gadomancy.block;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The peak (original {@code TileAuraPylonTop}): no logic. It carries what the client visuals of G1-2b need: whether the column is formed
 * (the block state), the column's aspect (the flame's colour) and whether the input holds essentia (the orbitals).
 */
public final class PylonPeakBlockEntity extends BlockEntity {
    @Nullable
    private ResourceKey<IAspect> aspect;
    private boolean lit;

    public PylonPeakBlockEntity(BlockPos pos, BlockState state) {
        super(GBlocks.PYLON_PEAK_BE.get(), pos, state);
    }

    public boolean formed() {
        return this.getBlockState().getValue(PylonPeakBlock.FORMED);
    }

    @Nullable
    public ResourceKey<IAspect> aspect() {
        return this.aspect;
    }

    /** True while the input holds essentia (original {@code shouldRenderAuraEffect}). */
    public boolean lit() {
        return this.lit;
    }

    /** Client hook for G1-2b (wisps, orbitals). Draws nothing in 2a. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, PylonPeakBlockEntity be) {
    }

    public void setAspect(@Nullable ResourceKey<IAspect> key) {
        this.aspect = key;
        this.changed();
    }

    public void setLit(boolean lit) {
        if (this.lit != lit) {
            this.lit = lit;
            this.changed();
        }
    }

    public void clearData() {
        this.aspect = null;
        this.lit = false;
        this.changed();
    }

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
        tag.putBoolean("Lit", this.lit);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.aspect = tag.contains("Aspect") ? ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(tag.getString("Aspect"))) : null;
        this.lit = tag.getBoolean("Lit");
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
