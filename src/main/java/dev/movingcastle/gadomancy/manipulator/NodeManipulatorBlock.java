package dev.movingcastle.gadomancy.manipulator;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Node Manipulator (original {@code BlockNodeManipulator}, a wand recharge pedestal that holds a wand for the node above it). {@code FORMED} is the
 * original's {@code isMultiblock}: it is the block's only state, and the block has a ticker only while it is set, so an unformed manipulator costs nothing.
 * Forming is {@link ManipulatorForming}; the wand slot works only while formed (the original's {@code canInsertItem}); the original's comparator
 * output is 0 (it overrode the pedestal's).
 *
 * <p>Removing it, however it goes, unforms it (the original did so on the player's break event): the stand-ins return and the wand drops.
 */
public final class NodeManipulatorBlock extends BaseEntityBlock {
    public static final MapCodec<NodeManipulatorBlock> CODEC = simpleCodec(NodeManipulatorBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    /** The shape of the host's recharge pedestal model (the manipulator's model is that model with other textures), in pixels. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15), Block.box(2, 2, 2, 14, 4, 14), Block.box(5, 4, 5, 11, 12, 11), Block.box(4, 12, 4, 12, 14, 12),
            Block.box(4, 14, 4, 6, 16, 6), Block.box(10, 14, 4, 12, 16, 6), Block.box(4, 14, 10, 6, 16, 12), Block.box(10, 14, 10, 12, 16, 12));

    public NodeManipulatorBlock(Properties properties) {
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
        return new NodeManipulatorEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || !state.getValue(FORMED) ? null
                : createTickerHelper(type, GBlocks.NODE_MANIPULATOR_BE.get(), NodeManipulatorEntity::tick);
    }

    // ------------------------------------------------------------------ the wand slot (formed only)

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return interact(level, pos, state, player, InteractionHand.MAIN_HAND);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        InteractionResult result = interact(level, pos, state, player, hand);
        if (result == InteractionResult.PASS) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return result.consumesAction() ? ItemInteractionResult.SUCCESS : ItemInteractionResult.FAIL;
    }

    /**
     * A wand in the slot comes out into the player's hands; an empty slot takes the wand in the player's hand (the wand pedestal's behaviour). Nothing
     * happens while unformed. Also called by the randomization focus, which forwards its clicks to the manipulator below.
     */
    public static InteractionResult interact(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        if (!state.getValue(FORMED) || !(level.getBlockEntity(pos) instanceof NodeManipulatorEntity be)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean taking = !be.getWand().isEmpty();
        if (!taking && !NodeManipulatorEntity.validWand(held)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (taking) {
            ItemStack out = be.getWand();
            be.setWand(ItemStack.EMPTY);
            if (!player.getInventory().add(out)) {
                player.drop(out, false);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25F, 1.45F);
        } else {
            be.setWand(held.copyWithCount(1));
            held.consume(1, player);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25F, 1.7F);
        }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------ unforming on removal

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof NodeManipulatorEntity be) {
            if (state.getValue(FORMED)) {
                be.unform(server, false);
            } else {
                be.dropWand(server);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
