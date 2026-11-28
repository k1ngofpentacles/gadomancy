package dev.movingcastle.gadomancy.familiar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;

/**
 * The Ethereal Familiar's seven augments (adapted from Gadomancy 1.7.10's {@code FamiliarAugment}, LGPL, credit Makeo and the Gadomancy
 * team). Costs are per level, in centivis, as the original's aspect amounts (its text: "0.03 Aer and 0.02 Perditio vis per attack and
 * level"), with the host's aspects for TC4's (air = aer, entropy = perditio, water = aqua, fire = ignis, order = ordo, earth = terra).
 *
 * <p>Conflicts are bidirectional; the four elements exclude each other, damage excludes range and speed, range excludes speed
 * ({@code FamiliarAugment.java:13-25}). Damage, range and speed need one element ({@code PreconditionAny}). Level N needs level N-1.
 */
public enum FamiliarAugment implements StringRepresentable {
    SHOCK("shock", 3, cost(TTAspects.AER, 3, TTAspects.PERDITIO, 2)),
    POISON("poison", 3, cost(TTAspects.AQUA, 3, TTAspects.PERDITIO, 4)),
    FIRE("fire", 3, cost(TTAspects.IGNIS, 4, TTAspects.ORDO, 2)),
    WEAKNESS("weakness", 3, cost(TTAspects.PERDITIO, 3, TTAspects.TERRA, 3)),
    DAMAGE("damage", 3, cost(TTAspects.IGNIS, 3)),
    RANGE("range", 2, cost(TTAspects.AER, 2, TTAspects.ORDO, 1)),
    SPEED("speed", 2, cost(TTAspects.ORDO, 2, TTAspects.IGNIS, 1));

    public static final Codec<FamiliarAugment> CODEC = StringRepresentable.fromEnum(FamiliarAugment::values);
    public static final StreamCodec<RegistryFriendlyByteBuf, FamiliarAugment> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], FamiliarAugment::ordinal).cast();

    /** The four element augments in the order the controller looks for one ({@code FamiliarController.java:60-71}). */
    public static final FamiliarAugment[] ELEMENTS = {SHOCK, FIRE, POISON, WEAKNESS};

    private final String name;
    private final int maxLevel;
    private final Map<ResourceKey<IAspect>, Integer> costPerLevel;

    FamiliarAugment(String name, int maxLevel, Map<ResourceKey<IAspect>, Integer> costPerLevel) {
        this.name = name;
        this.maxLevel = maxLevel;
        this.costPerLevel = costPerLevel;
    }

    private static Map<ResourceKey<IAspect>, Integer> cost(Object... pairs) {
        Map<ResourceKey<IAspect>, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            @SuppressWarnings("unchecked")
            ResourceKey<IAspect> key = (ResourceKey<IAspect>) pairs[i];
            map.put(key, (Integer) pairs[i + 1]);
        }
        return Map.copyOf(map);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The key under {@code familiar.augment.<name>.name} (original lang: "Lightning Impact", "Flash Burn", ...). */
    public String langKey() {
        return "familiar.augment." + name + ".name";
    }

    /** Vis per level in centivis (the same aspect-amount scale as the original's {@code getCostsPerLevel}). */
    public Map<ResourceKey<IAspect>, Integer> costPerLevel() {
        return costPerLevel;
    }

    /**
     * The highest level the original's recipes give (3 for the elements and damage, 2 for range and speed,
     * {@code RegisteredRecipes.java:848-1366}); the original's code has no cap, so {@link #canAdd} does not use it.
     */
    public int maxLevel() {
        return maxLevel;
    }

    public boolean isElement() {
        return this == SHOCK || this == POISON || this == FIRE || this == WEAKNESS;
    }

    /** Augments that cannot be on the same familiar as this one (bidirectional). */
    public Set<FamiliarAugment> conflicts() {
        return switch (this) {
            case SHOCK -> Set.of(POISON, FIRE, WEAKNESS);
            case POISON -> Set.of(SHOCK, FIRE, WEAKNESS);
            case FIRE -> Set.of(SHOCK, POISON, WEAKNESS);
            case WEAKNESS -> Set.of(SHOCK, POISON, FIRE);
            case DAMAGE -> Set.of(RANGE, SPEED);
            case RANGE -> Set.of(DAMAGE, SPEED);
            case SPEED -> Set.of(DAMAGE, RANGE);
        };
    }

    /** True for damage, range and speed: they need one of the four elements on the familiar (the original's {@code PreconditionAny}). */
    public boolean needsElement() {
        return !isElement();
    }

    /**
     * The original's {@code checkConditions}: can this augment go to {@code level} on a familiar that carries {@code current}? No conflict
     * with a present augment, level 1 when absent or the present level plus one, and (damage, range, speed) at least one element present.
     */
    public boolean canSetLevel(FamiliarAugments current, int level) {
        if (level <= 0) {
            return false;
        }
        for (FamiliarAugment other : conflicts()) {
            if (current.level(other) > 0) {
                return false;
            }
        }
        if (level != current.level(this) + 1) {
            return false;
        }
        if (needsElement()) {
            for (FamiliarAugment element : ELEMENTS) {
                if (current.level(element) > 0) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    /** True when one more level of this augment can be added now (the check G5-2's upgrade recipe makes). */
    public boolean canAdd(FamiliarAugments current) {
        return canSetLevel(current, current.level(this) + 1);
    }

    /** Convenience for the recipe: whether {@code augment} can be added to {@code current}. */
    public static boolean canAdd(FamiliarAugments current, FamiliarAugment augment) {
        return augment.canAdd(current);
    }

    public static FamiliarAugment byName(String name) {
        for (FamiliarAugment a : values()) {
            if (a.name.equals(name.toLowerCase(Locale.ROOT))) {
                return a;
            }
        }
        return null;
    }
}
