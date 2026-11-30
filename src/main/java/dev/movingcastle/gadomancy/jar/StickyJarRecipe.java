package dev.movingcastle.gadomancy.jar;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.IArcaneCraftingInput;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.recipe.SimpleRecipeSerializer;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneCraftingRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapedCraftingRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapedRecipePattern;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.DisplayHooks;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * The sticky jar recipe (original {@code RecipeStickyJar}): an arcane workbench recipe, a stickable jar with a slimeball in the slot
 * directly below it and nothing else; the output is the same jar (components kept: contents, label, network) with the
 * {@code gadomancy:sticky} mark. A jar that is already sticky is refused.
 *
 * <p>It is the host's shaped arcane recipe (so the research page and JEI draw it as one: jar over slimeball), with its own type and
 * serializer so that {@link #assemble} can keep the jar's components, as the host's own void-jar recipe does. JSON like
 * {@code thaumaturge:arcane_workbench_shaped}: {@code vis, crystals, research, pattern, key, result}; the result is a display stack.
 */
public final class StickyJarRecipe extends ArcaneShapedCraftingRecipe {
    public static final MapCodec<StickyJarRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(o -> o.group),
            ExtraCodecs.POSITIVE_INT.fieldOf("vis").forGetter(o -> o.vis),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(o -> o.gate),
            ArcaneCraftingRecipe.PRIMAL_ASPECTS_CODEC.fieldOf("crystals").forGetter(o -> o.aspects),
            ArcaneShapedRecipePattern.MAP_CODEC.forGetter(o -> o.pattern),
            ItemStack.CODEC.fieldOf("result").forGetter(StickyJarRecipe::result))
            .apply(i, StickyJarRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StickyJarRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, o -> o.group,
            ByteBufCodecs.VAR_INT, o -> o.vis,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), o -> o.gate,
            AspectList.STREAM_CODEC, o -> o.aspects,
            ArcaneShapedRecipePattern.STREAM_CODEC, o -> o.pattern,
            ItemStack.STREAM_CODEC, StickyJarRecipe::result,
            StickyJarRecipe::new);

    public static final RecipeSerializer<StickyJarRecipe> SERIALIZER = new SimpleRecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public StickyJarRecipe(String group, int vis, Optional<ResearchGate> gate, AspectList aspects, ArcaneShapedRecipePattern pattern, ItemStack result) {
        super(group, vis, gate, aspects, pattern, result);
    }

    @Override
    public RecipeSerializer<StickyJarRecipe> getSerializer() {
        return SERIALIZER;
    }

    /**
     * The book page's output (original {@code RecipeVisualStickyJar}, Gadomancy 1.7.10, LGPL, credit Makeo and the Gadomancy team): the sticky
     * twin of the jar the grid shows this second. The host's page draws the jar cell with {@code pickRotating(cycle, counter)} = item
     * {@code floorMod(counter + wallSecond, size)}; the jar is grid cell 0, counter 0. Pure so a test can call it.
     */
    public static ItemStack displayOutput(java.util.List<ItemStack> jars, long second) {
        ItemStack out = jars.get((int) Math.floorMod(second, (long) jars.size())).copyWithCount(1);
        out.set(GDataComponents.STICKY.get(), Unit.INSTANCE);
        return out;
    }

    /** Only on the client render thread, and only while the jar cell has a rotation; every other caller (crafting, the server) gets the fixed result. */
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        if (DisplayHooks.onRenderThread()) {
            var ingredients = getIngredients();
            if (!ingredients.isEmpty()) {
                java.util.List<ItemStack> jars = java.util.List.of(ingredients.get(0).getItems());
                if (!jars.isEmpty()) {
                    return displayOutput(jars, System.currentTimeMillis() / 1000L);
                }
            }
        }
        return super.getResultItem(registries);
    }

    @Override
    public boolean matches(IArcaneCraftingInput input, Level level) {
        if (!super.matches(input, level)) {
            return false;
        }
        for (ItemStack stack : input.items()) {
            if (stack.has(GDataComponents.STICKY.get())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(IArcaneCraftingInput input, HolderLookup.Provider registries) {
        ItemStack out = this.result().copy();
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack in = input.getItem(slot);
            if (!in.isEmpty() && !in.is(Items.SLIME_BALL)) {
                out = in.copyWithCount(1);
                break;
            }
        }
        out.set(GDataComponents.STICKY.get(), Unit.INSTANCE);
        return out;
    }
}
