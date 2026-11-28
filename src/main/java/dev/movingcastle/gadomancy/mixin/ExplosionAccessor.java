package dev.movingcastle.gadomancy.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * G4-1: the Enervation Field Emitter runs a protected explosion again without block damage (original {@code EventHandlerWorld.on(Start)}), which
 * needs the explosion's fire flag, damage source and damage calculator. Vanilla keeps them in private final fields with no getter.
 *
 * <p>Re-check on every Minecraft update: class {@code Explosion}, fields {@code fire}, {@code damageSource}, {@code damageCalculator}. The config is
 * required with {@code defaultRequire} 1, so a moved field stops the game at load.
 */
@Mixin(value = Explosion.class, remap = false)
public interface ExplosionAccessor {
    @Accessor(value = "fire", remap = false)
    boolean gadomancy$fire();

    @Accessor(value = "damageSource", remap = false)
    DamageSource gadomancy$damageSource();

    @Accessor(value = "damageCalculator", remap = false)
    ExplosionDamageCalculator gadomancy$damageCalculator();
}
