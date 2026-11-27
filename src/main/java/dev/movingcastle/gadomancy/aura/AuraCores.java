package dev.movingcastle.gadomancy.aura;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.content.world.crystal.BlockCrystal;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.entity.AuraCoreEntity;
import dev.movingcastle.gadomancy.item.AuraCore;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import java.util.HashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Starting an attunement (original: Gadomancy's {@code WandHandler.tryAuraCoreCreation}): a wand struck on a primal crystal cluster,
 * with a blank Aura Core lying within ten blocks, spends 84 vis of the cluster's primal, breaks the cluster and turns the core into an
 * {@link AuraCoreEntity}. Needs the Aura Core research.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class AuraCores {
    public static final ResourceLocation RESEARCH = Gadomancy.id("aura_core");
    /** Wands that must not start an attunement (Concilium lists its casting bracelets here; the original had none of these). */
    public static final TagKey<Item> NO_ATTUNEMENT = TagKey.create(Registries.ITEM, Gadomancy.id("no_core_attunement"));
    public static final double RANGE = 10.0;
    /** Original: 84 vis of the cluster's aspect (centivis here, as the Hex's costs). */
    public static final int VIS = 84;
    /**
     * Balanced attunement (original WandHandler:110-111): a block in this tag (Thaumic Horizons' Balanced Crystal Cluster; this mod
     * ships no entries) costs 14 vis of each primal and seeds the core with 10 of each.
     */
    public static final TagKey<Block> BALANCED_CLUSTERS = TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:balanced_crystal_clusters"));
    public static final int BALANCED_VIS = 14;

    private AuraCores() {
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        ItemStack wand = event.getItemStack();
        if (!(wand.getItem() instanceof ItemWand) || wand.is(NO_ATTUNEMENT)
                || !(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        boolean balanced = state.is(BALANCED_CLUSTERS);
        BlockCrystal crystal = state.getBlock() instanceof BlockCrystal c && !c.isFlux() ? c : null;
        if ((!balanced && crystal == null) || !PlayerResearchAccess.of(player).hasCompleted(RESEARCH)) {
            return;
        }
        ItemEntity core = findBlank(level, pos);
        if (core == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (balanced) {
            Map<ResourceKey<IAspect>, Integer> cost = new HashMap<>();
            for (ResourceKey<IAspect> p : TTAspects.PRIMALS) {
                cost.put(p, BALANCED_VIS * 100);
            }
            if (!VisCost.pay(wand, player, cost, false)) {
                player.displayClientMessage(Component.translatable("message.gadomancy.aura_core_no_vis_balanced", BALANCED_VIS), true);
                return;
            }
            start(level, pos, null, core);
            return;
        }
        if (!VisCost.pay(wand, player, Map.of(crystal.aspect(), VIS * 100), false)) {
            player.displayClientMessage(Component.translatable("message.gadomancy.aura_core_no_vis", VIS), true);
            return;
        }
        start(level, pos, crystal.aspect(), core);
    }

    /** The first blank core item (not already attuning) within {@link #RANGE} blocks of the cluster. */
    @Nullable
    public static ItemEntity findBlank(ServerLevel level, BlockPos pos) {
        AABB box = new AABB(pos).inflate(RANGE);
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (!(e instanceof AuraCoreEntity) && !e.isRemoved() && e.getItem().getItem() instanceof AuraCore
                    && AuraCore.type(e.getItem()).isBlank()) {
                return e;
            }
        }
        return null;
    }

    /** Breaks the cluster (no block damage: a burst and a sound) and swaps the core item for an {@link AuraCoreEntity}. */
    public static AuraCoreEntity start(ServerLevel level, BlockPos pos, @Nullable ResourceKey<IAspect> clusterAspect, ItemEntity core) {
        level.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
        level.playSound(null, pos, TTSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.removeBlock(pos, false);
        AuraCoreEntity attuning = new AuraCoreEntity(level, core.getX(), core.getY(), core.getZ(), core.getItem(), pos, clusterAspect);
        attuning.setDeltaMovement(core.getDeltaMovement());
        level.addFreshEntity(attuning);
        core.discard();
        return attuning;
    }
}
