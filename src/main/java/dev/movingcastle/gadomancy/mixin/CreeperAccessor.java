package dev.movingcastle.gadomancy.mixin;

import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * G4-1: the Enervation Field Emitter resets the fuse of every creeper in its field every tick (original {@code field_70833_d = 0}, the
 * creeper's {@code timeSinceIgnited}). Vanilla keeps the fuse in the private int {@code swell}; no public setter, event or goal reaches it
 * (the {@code swellDir} setter only changes the direction, and the fuse would still count up on the tick it is read). This accessor is the way in.
 *
 * <p>Re-check on every Minecraft update: the class {@code Creeper} and its private int field {@code swell}. The config is required with
 * {@code defaultRequire} 1, so a moved field stops the game at load, not at the first creeper.
 */
@Mixin(value = Creeper.class, remap = false)
public interface CreeperAccessor {
    @Accessor(value = "swell", remap = false)
    void gadomancy$setSwell(int swell);
}
