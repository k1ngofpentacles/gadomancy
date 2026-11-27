package dev.movingcastle.gadomancy.aura.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** The original's private helpers of {@code AuraEffects} (:618-690). */
public final class AuraUtil {
    private AuraUtil() {
    }

    /** Ticks of {@code MiscUtils.ticksForMinutes}. */
    public static int minutes(int minutes) {
        return minutes * 60 * 20;
    }

    /**
     * Original {@code addOrExtendPotionEffect} (:618-629): while the active duration is at least {@code add} below {@code cap}, the effect
     * is re-applied with the active duration plus {@code add}.
     */
    public static void addOrExtend(LivingEntity living, Holder<MobEffect> effect, int cap, int add, int amplifier, boolean ambient) {
        MobEffectInstance active = living.getEffect(effect);
        int duration = active == null ? 0 : active.getDuration();
        if (active != null && active.isInfiniteDuration()) {
            return;
        }
        if (cap - duration >= add) {
            living.addEffect(new MobEffectInstance(effect, duration + add, amplifier, ambient, true));
        }
    }

    /** Original {@code iterateDown} (:635-642): the lowest air block of the air run at {@code pos} (bounded by the world's floor). */
    public static BlockPos iterateDown(BlockPos pos, ServerLevel level) {
        BlockPos.MutableBlockPos p = pos.mutable();
        while (p.getY() >= level.getMinBuildHeight() && level.isEmptyBlock(p)) {
            p.move(0, -1, 0);
        }
        return p.move(0, 1, 0).immutable();
    }

    /**
     * Original {@code setAndCheckPosition} (:644-690): an air block with air above (else below) takes the entity (at the block's corner,
     * as the original); a solid pick tries one up and one down, an air pick with no room tries its four horizontal neighbours.
     */
    public static boolean setAndCheckPosition(Entity entity, BlockPos cc, ServerLevel level, boolean mayVary) {
        if (!level.isEmptyBlock(cc)) {
            return mayVary && (setAndCheckPosition(entity, cc.above(), level, false) || setAndCheckPosition(entity, cc.below(), level, false));
        }
        BlockPos up = cc.above();
        if (level.isEmptyBlock(up)) {
            entity.setPos(up.getX(), up.getY(), up.getZ());
            return true;
        }
        BlockPos down = cc.below();
        if (level.isEmptyBlock(down)) {
            entity.setPos(down.getX(), down.getY(), down.getZ());
            return true;
        }
        return mayVary && (setAndCheckPosition(entity, cc.east(), level, false) || setAndCheckPosition(entity, cc.south(), level, false)
                || setAndCheckPosition(entity, cc.west(), level, false) || setAndCheckPosition(entity, cc.north(), level, false));
    }
}
