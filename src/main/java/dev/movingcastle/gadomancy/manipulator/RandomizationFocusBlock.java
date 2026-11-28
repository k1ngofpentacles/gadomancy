package dev.movingcastle.gadomancy.manipulator;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.registry.GBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Randomization Focus (original {@code BlockStoneMachine} meta 0, tile {@code TileManipulationFocus}: a tile that never updates and holds nothing,
 * so there is no block entity). It sets only on a node manipulator (the original's {@code canPlaceBlockOnSide}), breaks and drops when the manipulator under
 * it goes ({@code onNeighborBlockChange}), and forwards a right click to the manipulator below, where the wand slot and the forming are.
 */
public final class RandomizationFocusBlock extends Block {
    public static final MapCodec<RandomizationFocusBlock> CODEC = simpleCodec(RandomizationFocusBlock::new);
    /** Original bounds (0.1875, 0, 0.1875) to (0.8125, 0.375, 0.8125). */
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 6, 13);

    public RandomizationFocusBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(GBlocks.NODE_MANIPULATOR.get());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (!level.isClientSide() && !this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(GBlocks.NODE_MANIPULATOR.get())
                ? NodeManipulatorBlock.interact(level, pos.below(), below, player, InteractionHand.MAIN_HAND) : InteractionResult.PASS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        BlockState below = level.getBlockState(pos.below());
        if (!below.is(GBlocks.NODE_MANIPULATOR.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        InteractionResult result = NodeManipulatorBlock.interact(level, pos.below(), below, player, hand);
        if (result == InteractionResult.PASS) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return result.consumesAction() ? ItemInteractionResult.SUCCESS : ItemInteractionResult.FAIL;
    }
}
