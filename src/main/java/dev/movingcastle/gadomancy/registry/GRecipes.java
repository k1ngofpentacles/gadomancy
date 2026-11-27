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

    private GRecipes() {
    }
}
