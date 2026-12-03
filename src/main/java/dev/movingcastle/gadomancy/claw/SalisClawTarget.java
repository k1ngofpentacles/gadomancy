package dev.movingcastle.gadomancy.claw;

import com.leclowndu93150.thaumaturge.api.recipe.DustTrigger;
import com.leclowndu93150.thaumaturge.api.recipe.DustTriggerInput;
import com.leclowndu93150.thaumaturge.content.recipe.dust.DustTriggerFx;
import com.leclowndu93150.thaumaturge.content.recipe.dust.DustTriggerSwapQueue;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.castlelib.shared.claw.ClawTarget;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The claw's free click on a vanilla bookshelf (-> Thaumonomicon) and an empty cauldron (-> crucible) (original
 * {@code RegisteredBlocks.java:165-171}, a click behaviour with no vis cost; user, gp4 Q1 a). It runs the host's salis mundus dust-trigger
 * transformation with a fresh salis mundus stack that is never taken from anywhere, gated on the owner's research the way the host gates it.
 * Not working, so the comparator is 0 and there is no instability (the original's default behaviour).
 */
public class SalisClawTarget implements ClawTarget {
    /** The host's own swap delay (SalisMundusItem.SWAP_DELAY_TICKS, private). */
    private static final int SWAP_DELAY_TICKS = 50;

    @Override
    public boolean matches(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return state.is(Blocks.BOOKSHELF) || state.is(Blocks.CAULDRON);
    }

    @Override
    public boolean costsVis() {
        return false;
    }

    @Override
    public boolean isWorking(Level level, BlockPos pos) {
        return false;
    }

    @Override
    public boolean click(ServerLevel level, BlockPos pos, ItemStack wand, Player fake) {
        BlockState clicked = level.getBlockState(pos);
        ItemStack dust = new ItemStack(TTItems.SALIS_MUNDUS.get());
        DustTriggerInput input = new DustTriggerInput(dust, level, pos, clicked);
        Optional<RecipeHolder<DustTrigger>> match = level.getRecipeManager().getRecipeFor(TTRecipeTypes.DUST_TRIGGER.get(), input, level);
        if (match.isEmpty()) {
            return false;
        }
        DustTrigger trigger = match.get().value();
        if (!trigger.doesPassGate(fake)) {
            return false;
        }
        ItemStack result = trigger.assemble(input, level.registryAccess());
        if (result.isEmpty() || trigger.isMultiblock()) {
            return false;
        }
        if (result.getItem() instanceof BlockItem blockItem) {
            DustTriggerSwapQueue.enqueuePlace(level, pos, clicked, blockItem.getBlock().defaultBlockState(), SWAP_DELAY_TICKS);
        } else {
            DustTriggerSwapQueue.enqueueDrop(level, pos, clicked, result, SWAP_DELAY_TICKS);
        }
        if (fake instanceof ServerPlayer serverPlayer) {
            DustTriggerFx.emitUseBurst(level, serverPlayer, InteractionHand.MAIN_HAND, pos);
            DustTriggerFx.emitTriggerSparkles(level, serverPlayer, pos, trigger, Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0), null);
        }
        level.playSound(null, pos, TTSounds.DUST.get(), SoundSource.PLAYERS, 0.33F, 1.0F + (float) level.getRandom().nextGaussian() * 0.05F);
        return true;
    }
}
