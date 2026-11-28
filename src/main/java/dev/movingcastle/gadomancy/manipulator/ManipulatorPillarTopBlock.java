package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.registry.GBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The invisible upper half of a manipulation pillar (original {@code BlockStoneMachine} meta 11: the pillar's drawing covers both blocks, so this one
 * draws nothing). Drops the ancient stone it was made from and breaks when the pillar below it is gone. The original's selection box for this half
 * hangs below the block ({@code -1.0} to {@code -0.5}); here it is the lower half of the block itself.
 */
public final class ManipulatorPillarTopBlock extends Block {
    public static final MapCodec<ManipulatorPillarTopBlock> CODEC = simpleCodec(ManipulatorPillarTopBlock::new);
    private static final VoxelShape OUTLINE = Block.box(0, 0, 0, 16, 8, 16);

    public ManipulatorPillarTopBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(GBlocks.MANIPULATOR_PILLAR.get());
    }

    /** Original {@code onNeighborBlockChange}. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (!level.isClientSide() && !this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    /** Original {@code getPickBlock}: what it drops, the ancient stone. */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, net.minecraft.world.entity.player.Player player) {
        return new ItemStack(TTItems.STONE_ANCIENT.get());
    }
}
