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

    private GRecipes() {
    }
}
