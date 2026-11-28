package dev.movingcastle.gadomancy.registry;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.jar.StickyJarRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Recipe serializers (the recipe types are the host's: the sticky jar recipe is a shaped arcane workbench recipe). */
public final class GRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Gadomancy.MODID);

    /** {@code gadomancy:arcane_sticky_jar}: the sticky jar recipe (G3-1). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<StickyJarRecipe>> STICKY_JAR =
            SERIALIZERS.register("arcane_sticky_jar", () -> StickyJarRecipe.SERIALIZER);

    /** {@code gadomancy:familiar_infusion}: the Ethereal Familiar's base and upgrade infusions (G5-2); the recipe type is the host's infusion type. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<dev.movingcastle.gadomancy.familiar.FamiliarInfusionRecipe>> FAMILIAR_INFUSION =
            SERIALIZERS.register("familiar_infusion", () -> dev.movingcastle.gadomancy.familiar.FamiliarInfusionRecipe.SERIALIZER);

    /** {@code gadomancy:thaumic_sight_infusion}: the Thaumic Sight infusion enchantment (G5-3), reported in the host's infusion-enchantment type. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<dev.movingcastle.gadomancy.sight.ThaumicSightRecipe>> THAUMIC_SIGHT =
            SERIALIZERS.register("thaumic_sight_infusion", () -> dev.movingcastle.gadomancy.sight.ThaumicSightRecipe.SERIALIZER);

    /** {@code gadomancy:armor_disguise}: the Armour Disguise infusion (G5-4), in the host's plain infusion type. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<dev.movingcastle.gadomancy.disguise.ArmorDisguiseRecipe>> ARMOR_DISGUISE =
            SERIALIZERS.register("armor_disguise", () -> dev.movingcastle.gadomancy.disguise.ArmorDisguiseRecipe.SERIALIZER);

    private GRecipes() {
    }
}
