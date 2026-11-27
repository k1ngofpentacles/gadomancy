package dev.movingcastle.gadomancy.aura;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.block.AuraPylonBlock;
import dev.movingcastle.gadomancy.block.AuraPylonBlockEntity;
import dev.movingcastle.gadomancy.block.PylonPeakBlock;
import dev.movingcastle.gadomancy.block.PylonPeakBlockEntity;
import dev.movingcastle.gadomancy.block.PylonRole;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Forming and unforming an Aura Pylon column (original {@code BlockAuraPylon.onBlockActivated}, {@code TileAuraPylon.breakTile}): a wand
 * struck on the peak (or on a pylon under it, which forwards the click up) with the research done, three unformed pylons beneath and
 * 150 vis of each primal in the wand makes the top pylon the master and the bottom one the input. Breaking any part unforms the rest.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class PylonColumn {
    public static final ResourceLocation RESEARCH = Gadomancy.id("aura_pylon");
    /** Original {@code costsAuraPylonMultiblock}: 150 of each primal (centivis here). */
    public static final int VIS = 150;

    private PylonColumn() {
    }

    public static Map<ResourceKey<IAspect>, Integer> cost() {
        Map<ResourceKey<IAspect>, Integer> cost = new HashMap<>();
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            cost.put(primal, VIS * 100);
        }
        return cost;
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        ItemStack wand = event.getItemStack();
        if (!(wand.getItem() instanceof ItemWand) || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos peak = peakAbove(level, event.getPos());
        if (peak == null || level.getBlockState(peak).getValue(PylonPeakBlock.FORMED)
                || !PlayerResearchAccess.of(player).hasCompleted(RESEARCH)) {
            return;
        }
        if (!canForm(level, peak)) {
            return; // original: silent, the click is not consumed
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!VisCost.pay(wand, player, cost(), true) || !VisCost.pay(wand, player, cost(), false)) {
            player.displayClientMessage(Component.translatable("message.gadomancy.pylon_no_vis", VIS), true);
            return;
        }
        form(level, peak);
    }

    /** The peak a click lands on, or at the end of the pylons stacked above the clicked pylon (original: a pylon forwards the click up). */
    @Nullable
    public static BlockPos peakAbove(ServerLevel level, BlockPos clicked) {
        BlockPos p = clicked;
        while (level.getBlockState(p).is(GBlocks.AURA_PYLON.get())) {
            p = p.above();
        }
        return level.getBlockState(p).is(GBlocks.PYLON_PEAK.get()) ? p : null;
    }

    /**
     * Original {@code auraPylonPattern} plus the {@code isPartOfMultiblock} test: three pylons directly under the peak and the top one
     * (the future master) not already in a column. More pylons below are allowed.
     */
    public static boolean canForm(ServerLevel level, BlockPos peak) {
        for (int i = 1; i <= 3; i++) {
            if (!level.getBlockState(peak.below(i)).is(GBlocks.AURA_PYLON.get())) {
                return false;
            }
        }
        return !level.getBlockState(peak.below()).getValue(AuraPylonBlock.ROLE).formed();
    }

    /**
     * Sets the roles (no checks, no payment). Master is the pylon under the peak, input the third. As in the original, every further
     * pylon stacked below the input is marked as part of the multiblock too, has no input of its own and so breaks at once and drops
     * as its item ({@code TileAuraPylon.checkComponents} -> {@code breakTile}).
     */
    public static void form(ServerLevel level, BlockPos peak) {
        setRole(level, peak.below(1), PylonRole.MASTER);
        setRole(level, peak.below(2), PylonRole.MIDDLE);
        setRole(level, peak.below(3), PylonRole.INPUT);
        level.setBlock(peak, level.getBlockState(peak).setValue(PylonPeakBlock.FORMED, true), 3);
        for (BlockPos p = peak.below(4); level.getBlockState(p).is(GBlocks.AURA_PYLON.get()); p = p.below()) {
            Block.popResource(level, p.above(0), new ItemStack(GBlocks.AURA_PYLON.get()));
            level.removeBlock(p, false);
        }
        // original PacketStartAnimation burst, 32 blocks; the block event reaches every client in range
        level.blockEvent(peak, GBlocks.PYLON_PEAK.get(), 1, 0);
    }

    private static void setRole(ServerLevel level, BlockPos pos, PylonRole role) {
        level.setBlock(pos, level.getBlockState(pos).setValue(AuraPylonBlock.ROLE, role), 3);
    }

    /** The master position of the column a formed part at {@code pos} belongs to. */
    @Nullable
    public static BlockPos masterOf(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof PylonPeakBlock) {
            return state.getValue(PylonPeakBlock.FORMED) ? pos.below() : null;
        }
        if (state.getBlock() instanceof AuraPylonBlock) {
            return switch (state.getValue(AuraPylonBlock.ROLE)) {
                case MASTER -> pos;
                case MIDDLE -> pos.above();
                case INPUT -> pos.above(2);
                case NONE -> null;
            };
        }
        return null;
    }

    /**
     * A formed part at {@code pos} (with the given old state) is being removed: the held crystal drops, and every other part of the
     * column breaks and drops as its item (original {@code TileAuraPylon.breakTile}, {@code TileAuraPylonTop.breakTile}).
     */
    public static void unformAround(ServerLevel level, BlockPos pos, BlockState oldState) {
        BlockPos master = masterOf(oldState, pos);
        if (master == null) {
            return;
        }
        if (level.getBlockEntity(master) instanceof AuraPylonBlockEntity m) {
            m.dropCrystal(level);
        }
        BlockPos[] parts = {master.above(), master, master.below(), master.below(2)};
        for (BlockPos p : parts) {
            BlockState s = level.getBlockState(p);
            if (p.equals(pos)) {
                continue;
            }
            // unform first so removing it does not start this again
            if (s.getBlock() instanceof PylonPeakBlock && s.getValue(PylonPeakBlock.FORMED)) {
                level.setBlock(p, s.setValue(PylonPeakBlock.FORMED, false), 2);
            } else if (s.getBlock() instanceof AuraPylonBlock && s.getValue(AuraPylonBlock.ROLE).formed()) {
                level.setBlock(p, s.setValue(AuraPylonBlock.ROLE, PylonRole.NONE), 2);
            } else {
                continue;
            }
            Block.popResource(level, p, new ItemStack(s.getBlock()));
            level.removeBlock(p, false);
        }
    }
}
