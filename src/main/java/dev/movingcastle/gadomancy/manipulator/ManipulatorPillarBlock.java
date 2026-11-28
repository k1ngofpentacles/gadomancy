package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.registry.GBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The lower half of a manipulation pillar (original {@code BlockStoneMachine} meta 15): what an ancient pedestal turns into when a manipulator forms. It is
 * drawn with the host's ancient pillar mesh (two blocks tall: the base here, the upper part over {@link ManipulatorPillarTopBlock}), leaning toward the node
 * ({@code FACING}), drops the ancient pedestal it was made from, and breaks when the pillar top above it is gone. It has no item and no block entity (the
 * original's tile only held the orientation).
 *
 * <p>Original bounds: the selection box is the lower half of the block, the collision box the whole block.
 */
public final class ManipulatorPillarBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ManipulatorPillarBlock> CODEC = simpleCodec(ManipulatorPillarBlock::new);
    private static final VoxelShape OUTLINE = Block.box(0, 0, 0, 16, 8, 16);

    public ManipulatorPillarBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.block();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(GBlocks.MANIPULATOR_PILLAR_TOP.get());
    }

    /** Original {@code onNeighborBlockChange}: without its top above, the pillar drops and goes. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (!level.isClientSide() && !this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    /** Original {@code getPickBlock}: what it drops, the ancient pedestal. */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, net.minecraft.world.entity.player.Player player) {
        return new ItemStack(TTItems.PEDESTAL_ANCIENT.get());
    }
}
