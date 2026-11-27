package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/**
 * What a burning Aura Pylon does for one aspect (original {@code makeo.gadomancy.api.AuraEffect}). An effect is data: its type is a
 * code registry entry ({@link GAuraEffects#TYPE_REGISTRY}, open to other mods), its numbers come from the data map
 * {@code gadomancy:aura_effect} on the aspect registry. {@link dev.movingcastle.gadomancy.aura.AuraEffectHandler} runs it as the original's
 * {@code AuraEffectHandler.distributeEffects} did: every {@code interval} ticks of the master, {@link #pulse}, then the entity pass over
 * the master's block box grown by {@code range}, then {@link #blockCount} random block picks.
 */
public interface AuraEffect {
    /** The codec of a data map value: {@code {"type": "<effect type id>", ...the type's fields}}. */
    Codec<AuraEffect> CODEC = Codec.lazyInitialized(() -> GAuraEffects.TYPE_REGISTRY.byNameCodec().dispatch(AuraEffect::type, AuraEffectType::codec));

    AuraEffectType<?> type();

    Timing timing();

    /** Called once per fire, before the passes (the lux effect lights its pylon here). */
    default void pulse(ServerLevel level, BlockPos origin) {
    }

    /** False skips the entity query (the original's BLOCK_EFFECT type). */
    default boolean affectsEntities() {
        return true;
    }

    default boolean appliesTo(Entity entity) {
        return false;
    }

    default void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
    }

    /** How many distinct random blocks this fire picks (0 = the original's ENTITY_EFFECT type). */
    default int blockCount(RandomSource random) {
        return 0;
    }

    default void affectBlock(ServerLevel level, BlockPos origin, BlockPos block) {
    }

    /** Original defaults: {@code getTickInterval()} 8, {@code getRange()} 8.0. */
    record Timing(int interval, double range) {
        public static final Timing DEFAULT = new Timing(8, 8.0);
        public static final MapCodec<Timing> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(1, 72000).optionalFieldOf("interval", 8).forGetter(Timing::interval),
                Codec.doubleRange(1.0, 128.0).optionalFieldOf("range", 8.0).forGetter(Timing::range)).apply(i, Timing::new));
    }
}
