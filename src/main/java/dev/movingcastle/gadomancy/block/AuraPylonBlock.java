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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Aura Pylon (original {@code BlockAuraPylon} meta 0). Idle cost zero: only a formed column's master has a server ticker. */
public final class AuraPylonBlock extends BaseEntityBlock {
    public static final MapCodec<AuraPylonBlock> CODEC = simpleCodec(AuraPylonBlock::new);
    public static final EnumProperty<PylonRole> ROLE = EnumProperty.create("role", PylonRole.class);
    /** The lowest pylon of a stack (nothing of ours beneath): drawn with the base plate. */
    public static final BooleanProperty BASE = BooleanProperty.create("base");
    /** Original bounds 0.0625..0.9375 on x and z. */
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public AuraPylonBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ROLE, PylonRole.NONE).setValue(BASE, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROLE, BASE);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(BASE, !ctx.getLevel().getBlockState(ctx.getClickedPos().below()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN) {
            return state.setValue(BASE, !neighbor.is(this));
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
        return new AuraPylonBlockEntity(pos, state);
    }

    /** Null unless the pylon is a formed column's master (server) or part of a formed column (client hook for G1-2b). */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        PylonRole role = state.getValue(ROLE);
        if (!role.formed()) {
            return null;
        }
        if (level.isClientSide()) {
            return createTickerHelper(type, GBlocks.AURA_PYLON_BE.get(), AuraPylonBlockEntity::clientTick);
        }
        return role == PylonRole.MASTER ? createTickerHelper(type, GBlocks.AURA_PYLON_BE.get(), AuraPylonBlockEntity::serverTick) : null;
    }

    /** Breaking (or replacing) any part of a formed column unforms the rest. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && state.getValue(ROLE).formed()) {
            PylonColumn.unformAround(server, pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
