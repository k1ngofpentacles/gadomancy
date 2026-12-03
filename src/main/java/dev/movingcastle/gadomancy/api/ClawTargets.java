package dev.movingcastle.gadomancy.api;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forwarder until Horizons switches (lq-118); remove after. Every method delegates to Castle Lib's
 * {@link dev.movingcastle.castlelib.shared.claw.ClawTargets}; the signatures are those of Gadomancy 0.17.x.
 */
@Deprecated
public final class ClawTargets {
    private ClawTargets() {
    }

    /** Forwarder until Horizons switches (lq-118); remove after. */
    @Deprecated
    public static void register(ClawTarget target) {
        dev.movingcastle.castlelib.shared.claw.ClawTargets.register(target);
    }

    /** Forwarder until Horizons switches (lq-118); remove after. */
    @Deprecated
    @Nullable
    public static ClawTarget find(Level level, BlockPos pos) {
        dev.movingcastle.castlelib.shared.claw.ClawTarget found = dev.movingcastle.castlelib.shared.claw.ClawTargets.find(level, pos);
        if (found == null) {
            return null;
        }
        return found instanceof ClawTarget old ? old : new Wrapped(found);
    }

    /** Forwarder until Horizons switches (lq-118); remove after. */
    @Deprecated
    @Nullable
    public static UUID clawOwner(Level level, BlockPos targetPos) {
        return dev.movingcastle.castlelib.shared.claw.ClawTargets.clawOwner(level, targetPos);
    }

    /** Forwarder until Horizons switches (lq-118); remove after. */
    @Deprecated
    public static void unregister(ClawTarget target) {
        dev.movingcastle.castlelib.shared.claw.ClawTargets.unregister(target);
    }

    /** Presents a Castle Lib target (Gadomancy's own, say) under the old interface for {@link #find}. */
    private record Wrapped(dev.movingcastle.castlelib.shared.claw.ClawTarget inner) implements ClawTarget {
        @Override
        public boolean matches(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
            return inner.matches(level, pos, state, blockEntity);
        }

        @Override
        public boolean costsVis() {
            return inner.costsVis();
        }

        @Override
        public boolean isWorking(Level level, BlockPos pos) {
            return inner.isWorking(level, pos);
        }

        @Override
        public int comparatorOutput(Level level, BlockPos pos) {
            return inner.comparatorOutput(level, pos);
        }

        @Override
        public void addInstability(ServerLevel level, BlockPos pos, int amount) {
            inner.addInstability(level, pos, amount);
        }

        @Override
        public boolean click(ServerLevel level, BlockPos pos, ItemStack wand, Player fake) {
            return inner.click(level, pos, wand, fake);
        }
    }
}
