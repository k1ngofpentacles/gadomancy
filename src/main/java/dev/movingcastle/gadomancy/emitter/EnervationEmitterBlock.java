package dev.movingcastle.gadomancy.emitter;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The Enervation Field Emitter (original {@code BlockStoneMachine} meta 2, tile {@code TileBlockProtector}). {@code RANGE} is the field's
 * current half-size (0 to 15): it is the light level and the comparator output (original {@code getLightValue}, {@code getComparatorInputOverride}),
 * and the block entity moves it, so the state is the one place the range lives. {@code FACING} is the side toward the placer (the original turned
 * its model 90 degrees times the placer's facing); {@code POWERED} picks the lit texture (the original drew it while the redstone power was above 0).
 *
 * <p>The original gives no redstone <i>output</i> (no weak or strong power override, only the comparator), so neither does this block.
 */
public final class EnervationEmitterBlock extends BaseEntityBlock {
    public static final MapCodec<EnervationEmitterBlock> CODEC = simpleCodec(EnervationEmitterBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final IntegerProperty RANGE = IntegerProperty.create("range", 0, EnervationEmitterEntity.MAX_RANGE);

    public EnervationEmitterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(RANGE, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, RANGE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().getBestNeighborSignal(context.getClickedPos()) > 0);
    }

    /** The lit texture follows the redstone power (the original read it at draw time; the state is the cheap equivalent). */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (level.isClientSide()) {
            return;
        }
        boolean powered = level.getBestNeighborSignal(pos) > 0;
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), 2);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(RANGE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnervationEmitterEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, GBlocks.ENERVATION_EMITTER_BE.get(), EnervationEmitterEntity::tick);
    }
}
