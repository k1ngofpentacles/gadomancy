package dev.movingcastle.gadomancy.dropper;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.registry.GBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Arcane Dropper (original {@code BlockArcaneDropper}). {@code FACING} is the face that was clicked (the open side, where items are
 * dropped and where the 3x3x3 box lies); {@code FLIPPED} is the original's meta bit 8, set from the placer's look as the original
 * {@code onBlockPlacedBy} does. Not a full block: the collision shape is the box without a strip of one eighth on the facing side.
 */
public final class ArcaneDropperBlock extends BaseEntityBlock {
    public static final MapCodec<ArcaneDropperBlock> CODEC = simpleCodec(ArcaneDropperBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty FLIPPED = BooleanProperty.create("flipped");

    /** The original's {@code COLLISION_BOXES}, indexed by direction ordinal (down, up, north, south, west, east): five walls, one per side. */
    private static final VoxelShape[] WALLS = {
            Block.box(0, 0, 0, 16, 5, 16), Block.box(0, 11, 0, 16, 16, 16), Block.box(0, 0, 0, 16, 16, 5),
            Block.box(0, 0, 11, 16, 16, 16), Block.box(0, 0, 0, 5, 16, 16), Block.box(11, 0, 0, 16, 16, 16)};
    /** The six collision shapes, computed once: the walls but the facing one, plus the original's inset slab ({@code :62-77}). */
    private static final VoxelShape[] COLLISION = new VoxelShape[6];

    static {
        for (Direction side : Direction.values()) {
            VoxelShape shape = Shapes.empty();
            for (Direction wall : Direction.values()) {
                if (wall != side) {
                    shape = Shapes.or(shape, WALLS[wall.ordinal()]);
                }
            }
            double ox = side.getStepX() * 0.125;
            double oy = side.getStepY() * 0.125;
            double oz = side.getStepZ() * 0.125;
            VoxelShape slab = side.getStepX() + side.getStepY() + side.getStepZ() < 0
                    ? Shapes.box(-ox, -oy, -oz, 1, 1, 1)
                    : Shapes.box(0, 0, 0, 1 - ox, 1 - oy, 1 - oz);
            COLLISION[side.ordinal()] = Shapes.or(shape, slab).optimize();
        }
    }

    public ArcaneDropperBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(FLIPPED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FLIPPED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION[state.getValue(FACING).ordinal()];
    }

    /** Original {@code onBlockPlaced} returns the clicked side as the metadata. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    /** Original {@code onBlockPlacedBy}: the flip bit from the placer's yaw and pitch. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer != null) {
            level.setBlock(pos, state.setValue(FLIPPED, flippedFor(state.getValue(FACING), placer.getYRot(), placer.getXRot())), 2);
        }
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof ArcaneDropperEntity be) {
            be.setOwner(player.getUUID());
        }
    }

    /** {@code BlockArcaneDropper.java:79-104}. */
    public static boolean flippedFor(Direction side, float rawYaw, float pitch) {
        float yaw = Mth.wrapDegrees(rawYaw);
        if (side != Direction.UP && side != Direction.DOWN) {
            switch (side.getOpposite()) {
                case WEST -> yaw -= 90.0F;
                case NORTH -> yaw = (180.0F - Math.abs(yaw)) * (yaw < 0.0F ? 1 : -1);
                case EAST -> yaw += 90.0F;
                default -> {
                }
            }
            return Math.abs(yaw) < Math.abs(pitch);
        }
        yaw += 180.0F;
        return yaw > 315.0F || yaw < 45.0F || (yaw < 225.0F && yaw > 135.0F);
    }

    /**
     * The three flat faces ({@code isSideSolid}): not the facing side and not the two sides of the rotated axis. The axis the original
     * picks is {@code (ordinal + 2) % 6} or, flipped, {@code (ordinal + 4) % 6} in Forge's order (down, up, north, south, west, east); the
     * flip is inverted for north and south.
     */
    public static boolean isFlatFace(BlockState state, Direction face) {
        Direction facing = state.getValue(FACING);
        boolean flipped = state.getValue(FLIPPED);
        if (facing == Direction.SOUTH || facing == Direction.NORTH) {
            flipped = !flipped;
        }
        Direction.Axis rotated = rotatedAxis(facing, flipped);
        return face != facing && face.getAxis() != rotated;
    }

    private static final Direction[] FORGE_ORDER = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private static int forgeOrdinal(Direction d) {
        for (int i = 0; i < 6; i++) {
            if (FORGE_ORDER[i] == d) {
                return i;
            }
        }
        return 0;
    }

    /** The axis of {@code facing.getRotation(axisDirection)}'s result: perpendicular to both the facing and the pivot direction. */
    private static Direction.Axis rotatedAxis(Direction facing, boolean flipped) {
        Direction pivot = FORGE_ORDER[(forgeOrdinal(facing) + (flipped ? 4 : 2)) % 6];
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis != facing.getAxis() && axis != pivot.getAxis()) {
                return axis;
            }
        }
        return facing.getAxis();
    }

    // ------------------------------------------------------------------ comparator

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ArcaneDropperEntity be ? be.comparatorSignal() : 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcaneDropperEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, GBlocks.ARCANE_DROPPER_BE.get(), ArcaneDropperEntity::serverTick);
    }
}
