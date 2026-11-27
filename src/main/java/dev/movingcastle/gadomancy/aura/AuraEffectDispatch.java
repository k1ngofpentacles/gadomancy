package dev.movingcastle.gadomancy.aura;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The hook a formed Aura Pylon calls while it burns essentia. Original: {@code TileAuraPylon.doAuraEffects} called
 * {@code AuraEffectHandler.distributeEffects} on every tick of the master while the input held any essentia, so this is called once per
 * server tick for as long as the input's amount is above zero, with the master's tick count (the original's {@code ticksExisted}: an
 * effect fires when it is a multiple of its interval). The master drains one essentia every 32nd tick (the same tick it is called on).
 * Server side only, on the master's ticker. Installed: {@link AuraEffectHandler} (G1-3).
 */
@FunctionalInterface
public interface AuraEffectDispatch {
    /** Does nothing. */
    AuraEffectDispatch NONE = (level, master, aspect, columnMiddle, tick) -> {
    };

    /**
     * @param master       the master pylon's position (the top pylon, directly under the peak)
     * @param aspect       the aspect of the crystal the column holds
     * @param columnMiddle the middle of the three pylons (the point the crystal scan is centred on), in world coordinates
     * @param tick         the master's tick count
     */
    void burn(ServerLevel level, BlockPos master, Holder<IAspect> aspect, Vec3 columnMiddle, int tick);
}
