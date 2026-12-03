package dev.movingcastle.gadomancy.claw;

import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import dev.movingcastle.castlelib.shared.claw.ClawTarget;
import dev.movingcastle.gadomancy.mixin.InfusionMatrixAccessor;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The default claw target: the host's infusion matrix (original: {@code blockStoneDevice} meta 2). It costs vis, it is working while a
 * craft runs ({@code isCrafting()}), and the penalty lowers its stability (user, g3 Q6 a; the original added instability).
 */
public class MatrixClawTarget implements ClawTarget {
    @Override
    public boolean matches(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return blockEntity instanceof BlockEntityInfusionMatrix;
    }

    @Override
    public boolean costsVis() {
        return true;
    }

    @Override
    public boolean isWorking(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix && matrix.isCrafting();
    }

    @Override
    public void addInstability(ServerLevel level, BlockPos pos, int amount) {
        if (level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix) {
            InfusionMatrixAccessor access = (InfusionMatrixAccessor) (Object) matrix;
            // a strong wand gives a negative value (a bonus); keep the host's own range [-100, STABILITY_CAP]
            float next = Math.max(-100.0F, Math.min(BlockEntityInfusionMatrix.STABILITY_CAP, access.gadomancy$getStability() - amount));
            access.gadomancy$setStability(next);
            matrix.setChanged();
            matrix.syncToClient();
        }
    }
}
