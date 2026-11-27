package dev.movingcastle.gadomancy.block;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.aura.PylonColumn;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Aura Pylon Peak (original {@code BlockAuraPylon} meta 1): sits only on a pylon, gives light 10, has no server ticker. */
public final class PylonPeakBlock extends BaseEntityBlock {
    public static final MapCodec<PylonPeakBlock> CODEC = simpleCodec(PylonPeakBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public PylonPeakBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FORMED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(GBlocks.AURA_PYLON.get());
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.canSurvive(this.defaultBlockState(), ctx.getLevel(), ctx.getClickedPos()) ? this.defaultBlockState() : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !this.canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PylonPeakBlockEntity(pos, state);
    }

    /** Client hook only, and only while formed; nothing on the server. */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() && state.getValue(FORMED)
                ? createTickerHelper(type, GBlocks.PYLON_PEAK_BE.get(), PylonPeakBlockEntity::clientTick) : null;
    }

    /** Event 1: the forming burst (original {@code PacketStartAnimation} 4). Clients draw it; the server only passes it on. */
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        if (id == 1) {
            if (level.isClientSide()) {
                dev.movingcastle.gadomancy.client.PylonFx.formingBurst(level, pos);
            }
            return true;
        }
        return super.triggerEvent(state, level, pos, id, param);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && state.getValue(FORMED)) {
            PylonColumn.unformAround(server, pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
