package dev.movingcastle.gadomancy.sight;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionJobRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.SimpleRecipeSerializer;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

/**
 * G5-3: the infusion enchantment recipe of Thaumic Sight (original {@code RegisteredRecipes.java:773-781}, {@code addInfusionEnchantmentRecipe}; Gadomancy
 * LGPL, credit Makeo and the Gadomancy team). Our own class, written after the shape of Forbidden Magic's {@code TtEnchantInfusion} (MIT, Reforged's NOTICE
 * terms apply to copied lines: the class layout and the scaling constants follow it, the matching is our own): a host {@code InfusionJobRecipe} that reports
 * the host's infusion-enchantment recipe type, because the host's own {@code infusion_enchantment} recipe takes only its enum. Level 1 only.
 *
 * <p>Costs follow the host's enchantment infusions (user, G5 Q12 a): the listed essentia times (1 + 0.33 per other enchantment on the centre), and one roll
 * ({@code nextInt(10) < others}) for at most one warp on the result, a chance of others/10 (the host's {@code InfusionEnchantmentRecipe.scaledAspects} /
 * {@code enchantedResult}). Thaumcraft 4's rule differed (x(1 + 0.1 per other level), more instability, no warp); the host's was chosen.
 */
public final class ThaumicSightRecipe implements InfusionJobRecipe {
    private static final float OTHER_ENCHANT_COST_STEP = 0.33F;

    public static final MapCodec<ThaumicSightRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.listOf(1, 64).fieldOf("components").forGetter(r -> r.components),
            AspectList.NON_EMPTY_CODEC.fieldOf("aspects").forGetter(r -> r.aspects),
            Ingredient.CODEC.fieldOf("display_catalyst").forGetter(r -> r.displayCatalyst),
            Codec.intRange(0, 100).optionalFieldOf("instability", 4).forGetter(r -> r.instability),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research)
    ).apply(i, ThaumicSightRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ThaumicSightRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.components,
            AspectList.STREAM_CODEC, r -> r.aspects,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.displayCatalyst,
            ByteBufCodecs.VAR_INT, r -> r.instability,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), r -> r.research,
            ThaumicSightRecipe::new);

    public static final RecipeSerializer<ThaumicSightRecipe> SERIALIZER = new SimpleRecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final List<Ingredient> components;
    private final AspectList aspects;
    private final Ingredient displayCatalyst;
    private final int instability;
    private final Optional<ResearchGate> research;

    public ThaumicSightRecipe(List<Ingredient> components, AspectList aspects, Ingredient displayCatalyst, int instability, Optional<ResearchGate> research) {
        this.components = List.copyOf(components);
        this.aspects = aspects;
        this.displayCatalyst = displayCatalyst;
        this.instability = instability;
        this.research = research;
    }

    private static int others(ItemStack stack) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        int others = 0;
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (!holder.is(ThaumicSight.KEY)) {
                others++;
            }
        }
        return others;
    }

    @Override
    public boolean matches(InfusionInput input, Level level) {
        ItemStack centre = input.catalyst();
        if (centre.isEmpty() || ThaumicSight.has(centre)) {
            return false; // level 1 only: a second infusion refuses
        }
        Optional<Holder.Reference<Enchantment>> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(ThaumicSight.KEY);
        if (holder.isEmpty() || !centre.supportsEnchantment(holder.get())) {
            return false;
        }
        ItemEnchantments existing = centre.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        return EnchantmentHelper.isEnchantmentCompatible(existing.keySet(), holder.get()) && matchComponents(input.components()) != null;
    }

    @Override
    public AspectList jobEssentia(InfusionInput input) {
        float modifier = 1.0F + others(input.catalyst()) * OTHER_ENCHANT_COST_STEP;
        AspectList out = AspectList.EMPTY;
        for (AspectInstance instance : aspects.entries()) {
            int amount = (int) (instance.amount() * modifier);
            if (amount > 0) {
                out = out.add(instance.aspect(), amount);
            }
        }
        return out;
    }

    @Override
    public ItemStack jobResult(InfusionInput input, RandomSource random, HolderLookup.Provider registries) {
        ItemStack out = input.catalyst().copyWithCount(1);
        if (random.nextInt(10) < others(out)) {
            out.set(TTDataComponents.STACK_WARP.get(), out.getOrDefault(TTDataComponents.STACK_WARP.get(), 0) + 1);
        }
        out.enchant(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ThaumicSight.KEY), 1);
        return out;
    }

    @Override
    public boolean exactResult() {
        return false;
    }

    /** Without the warp roll (the matrix uses {@link #jobResult}). */
    @Override
    public ItemStack assemble(InfusionInput input, HolderLookup.Provider registries) {
        ItemStack out = input.catalyst().copyWithCount(1);
        out.enchant(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ThaumicSight.KEY), 1);
        return out;
    }

    @Override
    public Ingredient catalyst() {
        return displayCatalyst;
    }

    @Override
    public List<Ingredient> components() {
        return components;
    }

    @Override
    public AspectList aspects() {
        return aspects;
    }

    @Override
    public int instability() {
        return instability;
    }

    /** The display stack: the first catalyst option (a plain helmet); the enchantment needs registries this call lacks. */
    @Override
    public ItemStack resultItem() {
        return Arrays.stream(displayCatalyst.getItems()).findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY);
    }

    @Override
    public Optional<ResearchGate> researchGate() {
        return research;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<ThaumicSightRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public RecipeType<?> getType() {
        return (RecipeType) TTRecipeTypes.INFUSION_ENCHANTMENT.get();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }
}
