package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Forming a node manipulator (original {@code BlockNodeManipulator.onBlockActivated}): a wand struck on the unformed manipulator (or on the randomization
 * focus above it, which forwards the click), with the pattern around a free node in place and the research done, pays 100 vis of each primal and swaps
 * the eight corner blocks for pillars. Like the original, a missing pattern or missing research does nothing (the click is not consumed); a wand
 * that cannot pay says so.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class ManipulatorForming {
    public static final ResourceLocation RESEARCH = Gadomancy.id("node_manipulator");

    public enum Result {
        /** Not a manipulator click, or the pattern is not there: the click goes on to the wand. */
        NOT_APPLICABLE,
        /** The pattern is there but the player lacks the research (silent, as the original). */
        NO_RESEARCH,
        /** The wand could not pay. */
        NO_VIS,
        FORMED
    }

    private ManipulatorForming() {
    }

    /** The cost in centivis: {@code mode.formVis} vis of each primal. */
    public static Map<ResourceKey<IAspect>, Integer> cost(ManipulatorMode mode) {
        Map<ResourceKey<IAspect>, Integer> cost = new HashMap<>();
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            cost.put(primal, mode.formVis * 100);
        }
        return cost;
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        ItemStack wand = event.getItemStack();
        if (!(wand.getItem() instanceof ItemWand) || !(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos manipulator = manipulatorFor(level, event.getPos());
        if (manipulator == null) {
            return;
        }
        Result result = tryForm(level, player, wand, manipulator);
        if (result == Result.FORMED || result == Result.NO_VIS) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** The unformed manipulator a click at {@code clicked} lands on: the block itself, or the one under a focus. */
    @Nullable
    public static BlockPos manipulatorFor(ServerLevel level, BlockPos clicked) {
        BlockState state = level.getBlockState(clicked);
        BlockPos pos = state.is(GBlocks.RANDOMIZATION_FOCUS.get()) || state.is(GBlocks.REDIRECTION_FOCUS.get()) ? clicked.below() : clicked;
        BlockState manipulator = level.getBlockState(pos);
        return manipulator.is(GBlocks.NODE_MANIPULATOR.get()) && !manipulator.getValue(NodeManipulatorBlock.FORMED) ? pos : null;
    }

    /**
     * The whole of forming for one click: the pattern (the original's {@code checkMultiblock}), the research, the payment, the swap. Public for the
     * pack test.
     */
    public static Result tryForm(ServerLevel level, ServerPlayer player, ItemStack wand, BlockPos manipulator) {
        // the focus on top decides the mode; the gate's pattern counts only with four ancient pedestals found by the scan (no eyes needed to form)
        ManipulatorMode mode = ManipulatorMode.ofFocus(level.getBlockState(ManipulatorPattern.focus(manipulator)).getBlock());
        if (mode == null || !ManipulatorPattern.unformedPresent(level, manipulator, mode)
                || mode.needsPedestals() && PedestalScan.scan(level, manipulator, false).size() < PedestalScan.NEEDED
                || !(level.getBlockEntity(manipulator) instanceof NodeManipulatorEntity be)) {
            return Result.NOT_APPLICABLE;
        }
        if (!PlayerResearchAccess.of(player).hasCompleted(mode.research)) {
            return Result.NO_RESEARCH;
        }
        Map<ResourceKey<IAspect>, Integer> cost = cost(mode);
        if (!VisCost.pay(wand, player, cost, true) || !VisCost.pay(wand, player, cost, false)) {
            player.displayClientMessage(Component.translatable("message.gadomancy.manipulator_no_vis", mode.formVis), true);
            return Result.NO_VIS;
        }
        be.form(level, mode);
        return Result.FORMED;
    }
}
