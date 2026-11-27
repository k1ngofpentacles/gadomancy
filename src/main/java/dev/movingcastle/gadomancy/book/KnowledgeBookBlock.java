package dev.movingcastle.gadomancy.book;

import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.client.BookClient;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Book of Knowledge (original {@code BlockKnowledgeBook}): stands on an arcane pedestal with air above it. When the pedestal goes, or
 * something fills the block above, it breaks with one drop (the original dropped two when both went at once). The block's model is
 * empty: a block entity renderer draws the floating book. Right-clicking it opens the Thaumonomicon.
 */
public final class KnowledgeBookBlock extends BaseEntityBlock {
    public static final MapCodec<KnowledgeBookBlock> CODEC = simpleCodec(KnowledgeBookBlock::new);
    /** Original bounds (0.0625, 0.125, 0.0625) to (0.9375, 0.5, 0.9375). */
    private static final VoxelShape SHAPE = Block.box(1, 2, 1, 15, 8, 15);

    public KnowledgeBookBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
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

    /** The two placement conditions, also the survival ones: an arcane pedestal below and air above. */
    public static boolean validAt(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(TTBlocks.PEDESTAL_ARCANE.get()) && level.getBlockState(pos.above()).isAir();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            BookClient.openThaumonomicon();
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (level.isClientSide()) {
            return;
        }
        if (!validAt(level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        if (level.getBlockEntity(pos) instanceof KnowledgeBookEntity be) {
            be.invalidateShelves();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof KnowledgeBookEntity be ? be.comparator() : 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KnowledgeBookEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, GBlocks.KNOWLEDGE_BOOK_BE.get(), KnowledgeBookEntity::serverTick);
    }
}
