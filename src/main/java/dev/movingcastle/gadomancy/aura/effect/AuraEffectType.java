package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.MapCodec;

/**
 * A kind of aura effect: the codec of its parameters. Register in {@code gadomancy:aura_effect_type}
 * ({@link dev.movingcastle.gadomancy.registry.GAuraEffects#TYPE_REGISTRY_KEY}) with a {@code DeferredRegister}; other mods add their own
 * types the same way and bind them to aspects with the data map.
 */
public record AuraEffectType<T extends AuraEffect>(MapCodec<T> codec) {
}
