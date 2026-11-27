package dev.movingcastle.gadomancy.golem;

import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.accessory.GolemAccessoryBehavior;
import com.leclowndu93150.thaumaturge.api.golems.accessory.GolemAccessoryContext;
import com.leclowndu93150.thaumaturge.content.particle.WardFlashParticleOptions;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.mojang.serialization.Codec;
import dev.movingcastle.gadomancy.registry.GGolems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Golemic Shielding (original {@code GolemUpgradeRunicShield}, G2-1): the stateful behaviour of the Runic Golem Girdle accessory.
 * The state is the game tick of the last discharge (the original's {@code lastRunicDischarge}, on the world clock so it survives
 * a reload; nothing ticks while idle: the charge is derived from the elapsed time when damage arrives).
 * <p>
 * Numbers 1:1: recharge 0.02 per tick; limit = max health for a silverwood golem, max health / 2.6 for any other
 * ({@code getChargeLimit}); whole points of charge absorb damage first and the rest passes ({@code absorb}).
 * Decision Q5 (user): damage types the text excludes (drowning, wither, the void, starvation) are not absorbed.
 */
public final class RunicGolemShield implements GolemAccessoryBehavior<Long> {
    public static final RunicGolemShield BEHAVIOR = new RunicGolemShield();

    /** Original {@code getRechargeSpeed}: charge points per tick. */
    public static final float RECHARGE_PER_TICK = 0.02F;
    /** Original {@code getChargeLimit}: non-silverwood golems get max health divided by this. */
    public static final double OTHER_DIVISOR = 2.6;

    private static final float EFFECT_VOLUME = 0.66F;

    private RunicGolemShield() {
    }

    @Override
    public Codec<Long> stateCodec() {
        return Codec.LONG;
    }

    /** Only read when no state was saved; a fresh girdle takes {@link #onAttach}'s state instead. */
    @Override
    public Long initialState() {
        return 0L;
    }

    /** A newly worn girdle starts empty (the original read {@code getCharge} once at placement, which set the discharge to "now"). */
    @Override
    public Long onAttach(GolemAccessoryContext context, Long state, ItemStack attachedStack) {
        return context.golem().level().getGameTime();
    }

    /** Damage the text says the shield does not stop (decision Q5; TC4's own runic shield skips the same four). */
    public static boolean passesThrough(DamageSource source) {
        return source.is(DamageTypes.DROWN) || source.is(DamageTypes.WITHER) || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(DamageTypes.STARVE);
    }

    /** The shield's size for this golem. */
    public static int limit(IGolemAPI golem) {
        float maxHealth = golem.asEntity().getMaxHealth();
        return golem.properties().material() == GGolems.SILVERWOOD.get() ? (int) maxHealth : (int) ((double) maxHealth / OTHER_DIVISOR);
    }

    /** Current charge in points (fractions count towards recharging only): elapsed ticks x 0.02, capped at the limit. */
    public static float charge(IGolemAPI golem, long lastDischarge) {
        long elapsed = Math.max(0L, golem.level().getGameTime() - lastDischarge);
        return Math.min((float) elapsed * RECHARGE_PER_TICK, (float) limit(golem));
    }

    /** The charge of a golem wearing the girdle, or -1 when it does not. */
    public static float charge(IGolemAPI golem) {
        return golem.accessoryState(BEHAVIOR).map(last -> charge(golem, last)).orElse(-1.0F);
    }

    /**
     * Original {@code absorb}: returns the damage left after the shield. The golem is returned unchanged when it wears no girdle,
     * when the damage type is excluded, or when the charge is under one whole point.
     */
    public static float absorb(IGolemAPI golem, float amount, DamageSource source) {
        if (golem.level().isClientSide() || passesThrough(source)) {
            return amount;
        }
        var state = golem.accessoryState(BEHAVIOR);
        if (state.isEmpty()) {
            return amount;
        }
        float charge = charge(golem, state.get());
        float whole = (float) Math.floor(charge);
        if (whole <= 0.0F) {
            return amount;
        }
        effect(golem);
        float rest = whole - amount;
        float fraction = charge - whole;
        float left;
        float newCharge;
        if (rest <= 0.0F) {
            newCharge = fraction;
            left = -rest;
        } else {
            newCharge = (float) Math.floor(rest) + fraction;
            left = 0.0F;
        }
        // original setCharge: the discharge tick is moved back by the ticks the remaining charge needs
        long now = golem.level().getGameTime();
        long last = now - Math.round(newCharge / RECHARGE_PER_TICK);
        golem.updateAccessoryState(BEHAVIOR, old -> last);
        return left;
    }

    /** The host's own runic shield flash and sound (RunicShieldingEvents.playEffect), at the golem. */
    private static void effect(IGolemAPI golem) {
        LivingEntity entity = golem.asEntity();
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        float pitch = 1.1F + entity.getRandom().nextFloat() * 0.1F;
        level.playSound(null, entity.blockPosition(), (SoundEvent) TTSounds.RUNICSHIELDEFFECT.get(), SoundSource.NEUTRAL, EFFECT_VOLUME, pitch);
        Vec3 centre = entity.position().add(0.0, (double) entity.getBbHeight() / 2.0, 0.0);
        BlockPos origin = BlockPos.containing(centre);
        for (Direction face : Direction.values()) {
            level.sendParticles(WardFlashParticleOptions.at(origin, face, centre), centre.x, centre.y, centre.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
