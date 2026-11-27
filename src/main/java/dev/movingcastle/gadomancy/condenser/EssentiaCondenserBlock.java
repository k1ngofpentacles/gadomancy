package dev.movingcastle.gadomancy.condenser;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Essentia Condenser block (original {@code BlockEssentiaCompressor}). Unformed blocks stack freely; the column is formed by a wand
 * ({@link CondenserColumn}). Only the formed master (the bottom block) has a ticker.
 */
public final class EssentiaCondenserBlock extends BaseEntityBlock {
    public static final MapCodec<EssentiaCondenserBlock> CODEC = simpleCodec(EssentiaCondenserBlock::new);
    public static final EnumProperty<CondenserPart> PART = EnumProperty.create("part", CondenserPart.class);

    public EssentiaCondenserBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PART, CondenserPart.NONE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssentiaCondenserEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) != CondenserPart.BOTTOM) {
            return null;
        }
        return level.isClientSide()
                ? createTickerHelper(type, GBlocks.ESSENTIA_CONDENSER_BE.get(), EssentiaCondenserEntity::clientTick)
                : createTickerHelper(type, GBlocks.ESSENTIA_CONDENSER_BE.get(), EssentiaCondenserEntity::serverTick);
    }

    /** Breaking (or replacing) any part of a formed column unforms and explodes the rest (original {@code checkMultiblock}). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && state.getValue(PART).formed()) {
            CondenserColumn.unformAround(server, pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
