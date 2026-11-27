package dev.movingcastle.gadomancy.mixin;

import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * G3-4: the Infusion Claw's instability penalty lowers the host matrix's stability (user, g3 Q6 a). The host keeps {@code stability} in a
 * private field with no setter, and no event or API reaches it, so this accessor is the one way in.
 *
 * <p>Re-check on every host update: the class {@code BlockEntityInfusionMatrix} and its private float field {@code stability}
 * (host 1.1.1: {@code BlockEntityInfusionMatrix.java:89}). The config is required with {@code defaultRequire} 1, so a moved target stops
 * the game at load, not at the first click.
 */
@Mixin(value = BlockEntityInfusionMatrix.class, remap = false)
public interface InfusionMatrixAccessor {
    @Accessor(value = "stability", remap = false)
    float gadomancy$getStability();

    @Accessor(value = "stability", remap = false)
    void gadomancy$setStability(float stability);
}
