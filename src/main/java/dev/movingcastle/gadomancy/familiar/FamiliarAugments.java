package dev.movingcastle.gadomancy.familiar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;

/**
 * The augment levels of one familiar: the {@code gadomancy:familiar_augments} component (the original's {@code augments} NBT compound,
 * name to int level). Immutable; enum order everywhere, so the tooltip and the controller see the same order.
 */
public record FamiliarAugments(Map<FamiliarAugment, Integer> levels) {
    public static final FamiliarAugments EMPTY = new FamiliarAugments(Map.of());

    public static final Codec<FamiliarAugments> CODEC = Codec.unboundedMap(FamiliarAugment.CODEC, Codec.intRange(1, 100))
            .xmap(FamiliarAugments::new, FamiliarAugments::levels);
    public static final StreamCodec<RegistryFriendlyByteBuf, FamiliarAugments> STREAM_CODEC =
            ByteBufCodecs.map(HashMap::new, FamiliarAugment.STREAM_CODEC, ByteBufCodecs.VAR_INT).map(FamiliarAugments::new, m -> new HashMap<>(m.levels()));

    public FamiliarAugments {
        Map<FamiliarAugment, Integer> copy = new EnumMap<>(FamiliarAugment.class);
        levels.forEach((a, l) -> {
            if (l > 0) {
                copy.put(a, l);
            }
        });
        levels = java.util.Collections.unmodifiableMap(copy);
    }

    public boolean isEmpty() {
        return levels.isEmpty();
    }

    /** The level of an augment, 0 when absent. */
    public int level(FamiliarAugment augment) {
        return levels.getOrDefault(augment, 0);
    }

    /** A copy with the augment set to {@code level} (no checks: the original's {@code addAugmentUnsafe}). */
    public FamiliarAugments with(FamiliarAugment augment, int level) {
        Map<FamiliarAugment, Integer> copy = new EnumMap<>(FamiliarAugment.class);
        copy.putAll(levels);
        copy.put(augment, level);
        return new FamiliarAugments(copy);
    }

    /** The first element present, in the controller's search order, or null. */
    public FamiliarAugment element() {
        for (FamiliarAugment a : FamiliarAugment.ELEMENTS) {
            if (level(a) > 0) {
                return a;
            }
        }
        return null;
    }

    /** The vis one attack costs: every level of damage, speed, range and the element, summed (original {@code FamiliarController.java:73-102}). */
    public Map<ResourceKey<IAspect>, Integer> attackCost() {
        Map<ResourceKey<IAspect>, Integer> costs = new java.util.LinkedHashMap<>();
        FamiliarAugment element = element();
        for (FamiliarAugment a : new FamiliarAugment[] {FamiliarAugment.DAMAGE, FamiliarAugment.SPEED, FamiliarAugment.RANGE, element}) {
            if (a == null || level(a) <= 0) {
                continue;
            }
            int level = level(a);
            for (Map.Entry<ResourceKey<IAspect>, Integer> e : a.costPerLevel().entrySet()) {
                costs.merge(e.getKey(), e.getValue() * level, Integer::sum);
            }
        }
        return costs;
    }
}
