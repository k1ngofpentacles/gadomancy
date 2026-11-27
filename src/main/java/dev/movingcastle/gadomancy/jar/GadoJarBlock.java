package dev.movingcastle.gadomancy.jar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockJar;
import com.leclowndu93150.thaumaturge.content.essentia.storage.LabelledVesselActions;
import com.leclowndu93150.thaumaturge.content.world.space.LevelSpaces;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GBlocks;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import dev.movingcastle.gadomancy.registry.GItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import javax.annotation.Nullable;

/**
 * The G3-1 jar blocks: the sticky twins of the host's warded jar and void jar and of our mirrored jar, and the standing mirrored jar.
 * All extend the host's {@link AbstractBlockJar} (its interact, brace, label and comparator code is inherited) and add {@link #FACING},
 * the face the jar hangs from (DOWN = standing, as a host jar; the standing mirrored jar is always DOWN).
 */
public class GadoJarBlock extends AbstractBlockJar {
    /** The face the jar hangs from. DOWN is a standing jar. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public static final MapCodec<GadoJarBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            propertiesCodec(),
            Codec.STRING.fieldOf("kind").forGetter(b -> b.kind.name()),
            Codec.BOOL.fieldOf("sticky").forGetter(b -> b.sticky))
            .apply(i, (props, kind, sticky) -> new GadoJarBlock(props, JarKind.valueOf(kind), sticky)));

    private final JarKind kind;
    private final boolean sticky;

    public GadoJarBlock(Properties properties, JarKind kind, boolean sticky) {
        super(properties);
        this.kind = kind;
        this.sticky = sticky;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    public JarKind kind() {
        return this.kind;
    }

    /** A sticky twin: hangs on the face it was placed against. */
    public boolean sticky() {
        return this.sticky;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntityType<GadoJarEntity> jarType() {
        return GBlocks.jarEntity(this.kind, this.sticky);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, this.sticky ? context.getClickedFace().getOpposite() : Direction.DOWN);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return JarOrientation.shape(state.getValue(FACING));
    }

    /** The host's tube port is "0.8 / 1.4 above the floor"; here along the jar's own axis from the face it hangs from. */
    @Override
    public StreamPort essentiaStreamPort(BlockGetter level, BlockPos pos, BlockState state, Vec3 farEnd, boolean outgoing) {
        Direction hungFrom = state.getValue(FACING);
        Vec3 base = Vec3.atLowerCornerOf(pos).add(JarOrientation.point(0.5, 0.0, 0.5, hungFrom));
        Direction up = JarOrientation.top(hungFrom);
        Vec3 axis = new Vec3(up.getStepX(), up.getStepY(), up.getStepZ());
        return new StreamPort(base.add(axis.scale(0.8)), base.add(axis.scale(1.4)));
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, this.jarType(), GadoJarEntity::tickJar);
    }

    /** Pick-block gives the plain item with the mark (the host's, or our mirrored jar), as the drop does. */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = new ItemStack(this.plainItem());
        if (this.sticky) {
            stack.set(GDataComponents.STICKY.get(), Unit.INSTANCE);
        }
        return stack;
    }

    /** The item that places this block: a marked host jar (normal, void) or our mirrored jar (marked when sticky). */
    public net.minecraft.world.item.Item plainItem() {
        return switch (this.kind) {
            case NORMAL -> TTItems.JAR_NORMAL.get();
            case VOID -> TTItems.JAR_VOID.get();
            case MIRRORED -> GItems.MIRRORED_JAR.get();
        };
    }

    // ------------------------------------------------------------------ labels on a jar lying on its side

    /**
     * The host puts the label on the horizontal face toward the player. A jar hanging from a wall has the jar's axis horizontal, so
     * that face may be its lid or base; the label then goes on the side face (the clicked one if it is a side, else the side facing
     * the player most).
     */
    @Override
    public boolean attachLabel(Level level, BlockPos pos, Direction face, Player player, ItemStack stack) {
        if (!(level.getBlockEntity(pos) instanceof AbstractBlockEntityJar jar)) {
            return false;
        }
        ResourceKey<IAspect> label = LabelledVesselActions.aspectToLabel(stack, jar.aspectFilterKey(), jar.aspectKey(), jar.amount());
        if (label == null) {
            return false;
        }
        jar.setAspectFilter(label);
        jar.setFacing(this.labelSide(level, pos, level.getBlockState(pos), face, player));
        LabelledVesselActions.playLabelSound(level, pos);
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof AbstractBlockEntityJar jar && jar.aspectFilterKey() != null) {
            jar.setFacing(this.labelSide(level, pos, state, null, player));
        }
    }

    private Direction labelSide(Level level, BlockPos pos, BlockState state, @Nullable Direction clicked, Player player) {
        Direction hungFrom = state.getValue(FACING);
        if (hungFrom.getAxis().isVertical()) {
            return LabelledVesselActions.labelSideFacing(level, pos, player);
        }
        if (clicked != null && clicked.getAxis() != hungFrom.getAxis()) {
            return LevelSpaces.directionToLocal(level, pos, clicked);
        }
        Direction[] order = Direction.orderedByNearest(player);
        for (int i = order.length - 1; i >= 0; i--) {
            if (order[i].getAxis() != hungFrom.getAxis()) {
                return LevelSpaces.directionToLocal(level, pos, order[i]);
            }
        }
        return Direction.UP;
    }
}
