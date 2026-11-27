package dev.movingcastle.gadomancy.condenser;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.entity.AbstractTaintSeed;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.aura.VisCost;
import dev.movingcastle.gadomancy.registry.GBlocks;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Forming and unforming an Essentia Condenser column (original {@code BlockEssentiaCompressor.onBlockActivated} and
 * {@code TileEssentiaCompressor.checkMultiblock/breakMultiblock}): a wand on an unformed condenser with the research done and three
 * unformed condensers stacked there, paying the vis, makes the lowest the master. Breaking any part explodes and removes
 * the other two without drops (the broken block drops as usual); the contents are lost.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class CondenserColumn {
    public static final ResourceLocation RESEARCH = Gadomancy.id("essentia_condenser");
    /** Original {@code costsCompressorMultiblock}: aqua 140, terra 80, aer 150, ordo 20, perditio 140 (centivis here). */
    public static final Map<ResourceKey<IAspect>, Integer> VIS = Map.of(TTAspects.AQUA, 140, TTAspects.TERRA, 80, TTAspects.AER, 150,
            TTAspects.ORDO, 20, TTAspects.PERDITIO, 140);

    private CondenserColumn() {
    }

    public static Map<ResourceKey<IAspect>, Integer> cost() {
        Map<ResourceKey<IAspect>, Integer> cost = new HashMap<>();
        VIS.forEach((k, v) -> cost.put(k, v * 100));
        return cost;
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        ItemStack wand = event.getItemStack();
        if (!(wand.getItem() instanceof ItemWand) || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockState clicked = level.getBlockState(event.getPos());
        if (!clicked.is(GBlocks.ESSENTIA_CONDENSER.get()) || clicked.getValue(EssentiaCondenserBlock.PART).formed()
                || !PlayerResearchAccess.of(player).hasCompleted(RESEARCH)) {
            return;
        }
        BlockPos lowest = lowest(level, event.getPos());
        if (lowest == null || !canForm(level, lowest)) {
            return; // original: silent
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!VisCost.pay(wand, player, cost(), true) || !VisCost.pay(wand, player, cost(), false)) {
            player.displayClientMessage(Component.translatable("message.gadomancy.condenser_no_vis"), true);
            return;
        }
        form(level, lowest);
    }

    private static boolean unformed(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.is(GBlocks.ESSENTIA_CONDENSER.get()) && !s.getValue(EssentiaCondenserBlock.PART).formed();
    }

    /** Original {@code findLowestCompressorBlock}: down through the unformed condensers under (and at) the click. */
    @Nullable
    public static BlockPos lowest(Level level, BlockPos clicked) {
        BlockPos result = null;
        for (BlockPos p = clicked; p.getY() >= level.getMinBuildHeight() && unformed(level, p); p = p.below()) {
            result = p;
        }
        return result;
    }

    /** Original {@code isMuliblockPossible}: the lowest and the two above are unformed condensers. */
    public static boolean canForm(Level level, BlockPos lowest) {
        return unformed(level, lowest) && unformed(level, lowest.above()) && unformed(level, lowest.above(2));
    }

    /** Sets the three parts (no checks, no payment) and sends the formed burst event for each. */
    public static void form(ServerLevel level, BlockPos lowest) {
        CondenserPart[] parts = {CondenserPart.BOTTOM, CondenserPart.MIDDLE, CondenserPart.TOP};
        for (int i = 0; i < 3; i++) {
            BlockPos p = lowest.above(i);
            if (level.getBlockEntity(p) instanceof EssentiaCondenserEntity be) {
                be.clearData();
            }
            level.setBlock(p, level.getBlockState(p).setValue(EssentiaCondenserBlock.PART, parts[i]), 3);
            level.blockEvent(p, GBlocks.ESSENTIA_CONDENSER.get(), EssentiaCondenserEntity.EVENT_FORMED, 0);
        }
    }

    /**
     * A formed part at {@code pos} (old state given) is being removed: the other two parts explode (the original never explodes the broken one; one taint seed at the master when it held essentia),
     * the other two are removed without drops, the contents are lost.
     */
    public static void unformAround(ServerLevel level, BlockPos pos, BlockState oldState) {
        CondenserPart part = oldState.getValue(EssentiaCondenserBlock.PART);
        BlockPos master = pos.below(part.index());
        boolean held = level.getBlockEntity(master) instanceof EssentiaCondenserEntity m && !m.getAspects().isEmpty() && m.part() == CondenserPart.BOTTOM;
        BlockPos[] column = {master, master.above(), master.above(2)};
        for (BlockPos p : column) {
            BlockState s = level.getBlockState(p);
            boolean broken = p.equals(pos);
            if (!broken) {
                if (!s.is(GBlocks.ESSENTIA_CONDENSER.get()) || !s.getValue(EssentiaCondenserBlock.PART).formed()) {
                    continue;
                }
                // unform first so removing it does not start this again; the contents go with the master
                if (level.getBlockEntity(p) instanceof EssentiaCondenserEntity be) {
                    be.clearData();
                }
                level.setBlock(p, s.setValue(EssentiaCondenserBlock.PART, CondenserPart.NONE), 2);
                level.removeBlock(p, false);
                // the original's breakBlock explosion is dead code (its tile is already gone), so only the other two parts explode
                taintplosion(level, p, held && p.equals(master));
            } else if (held && p.equals(master)) {
                taintSeed(level, p);
            }
        }
    }

    /**
     * Original {@code ExplosionHelper.taintplosion(world, x, y, z, taint, 2, 2.0F, 4, 20)}: a power 2 explosion that breaks no blocks, then 20
     * random spots within 4: air below the condenser's level becomes flux goo, air level or above flux gas. With essentia held the host
     * has no biome to turn, so one taint seed (the user's answer to g3-3 Q1, option a).
     */
    public static void taintplosion(ServerLevel level, BlockPos pos, boolean withSeed) {
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.0F, Level.ExplosionInteraction.NONE);
        RandomSource random = level.getRandom();
        for (int a = 0; a < 20; a++) {
            BlockPos spot = pos.offset(random.nextInt(4) - random.nextInt(4), random.nextInt(4) - random.nextInt(4),
                    random.nextInt(4) - random.nextInt(4));
            if (level.getBlockState(spot).isAir()) {
                level.setBlock(spot, (spot.getY() < pos.getY() ? TTBlocks.FLUX_GOO.get() : TTBlocks.FLUX_GAS.get()).defaultBlockState(), 3);
            }
        }
        if (withSeed) {
            taintSeed(level, pos);
        }
    }

    /**
     * TaintApi.addTaintSeed only registers an anchor that a live seed entity must back (stale anchors are dropped), so the seed is the
     * host's Taint Seed entity itself, as the Concilium rite spawns it.
     */
    private static void taintSeed(ServerLevel level, BlockPos pos) {
        AbstractTaintSeed seed = TTEntities.TAINT_SEED.get().create(level);
        if (seed != null) {
            seed.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
            seed.setPersistenceRequired();
            level.addFreshEntity(seed);
        }
    }
}
