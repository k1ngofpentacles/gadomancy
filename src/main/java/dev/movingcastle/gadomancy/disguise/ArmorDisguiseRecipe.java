package dev.movingcastle.gadomancy.disguise;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionJobRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.SimpleRecipeSerializer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * G5-4: the Armour Disguise infusion (original {@code InfusionDisguiseArmor}, Gadomancy 1.7.10, LGPL, credit Makeo and the Gadomancy team; written
 * after the shape of {@code FamiliarInfusionRecipe}). The centre is a piece worn in an armour slot; the pedestals hold the four components (the
 * original's two slime balls and two quicksilver) and exactly one more item, the disguise (original input size = components + 1, {@code :34}): an
 * invisibility potion (transparent) or a piece for the same slot ({@link Disguise#canDisguise}). The output is the centre, every component kept,
 * plus {@code gadomancy:disguise}.
 *
 * <p>Plain host infusion type ({@code thaumaturge:infusion}, scanned first by {@code InfusionRecipeMatcher}). It cannot take another recipe's
 * inputs: the host's runic augment ({@code InfusionRunicAugmentRecipe.matches}) needs a shieldable bauble at the centre and salis mundus + amber
 * around it (scanned after this type anyway), and the host's fortress-helm recipes list two components each, while this one wants five items
 * (the size test refuses any other count, and a slime ball plus goggles cannot be a disguise).
 *
 * <p>{@code display_only} recipes never match: they are the second book page (the potion), shown beside the working one.
 */
public final class ArmorDisguiseRecipe implements InfusionJobRecipe {
    public static final MapCodec<ArmorDisguiseRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.listOf(1, 16).fieldOf("components").forGetter(r -> r.parts),
            AspectList.NON_EMPTY_CODEC.fieldOf("aspects").forGetter(r -> r.aspects),
            Ingredient.CODEC.fieldOf("display_centre").forGetter(r -> r.displayCentre),
            Ingredient.CODEC.fieldOf("display_disguise").forGetter(r -> r.displayDisguise),
            // The host refuses a negative instability (api/recipe/InfusionCraftingTransaction.java:78-79 throws), so the original's -20 is 0 here.
            Codec.intRange(0, 100).optionalFieldOf("instability", 0).forGetter(r -> r.instability),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research),
            Codec.BOOL.optionalFieldOf("display_only", false).forGetter(r -> r.displayOnly)
    ).apply(i, ArmorDisguiseRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArmorDisguiseRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, r) -> {
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.parts);
                AspectList.STREAM_CODEC.encode(buf, r.aspects);
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.displayCentre);
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.displayDisguise);
                ByteBufCodecs.VAR_INT.encode(buf, r.instability);
                ByteBufCodecs.optional(ResearchGate.STREAM_CODEC).encode(buf, r.research);
                ByteBufCodecs.BOOL.encode(buf, r.displayOnly);
            },
            buf -> new ArmorDisguiseRecipe(
                    Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                    AspectList.STREAM_CODEC.decode(buf),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.optional(ResearchGate.STREAM_CODEC).decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)));

    public static final RecipeSerializer<ArmorDisguiseRecipe> SERIALIZER = new SimpleRecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final List<Ingredient> parts;
    private final AspectList aspects;
    private final Ingredient displayCentre;
    private final Ingredient displayDisguise;
    private final int instability;
    private final Optional<ResearchGate> research;
    private final boolean displayOnly;

    public ArmorDisguiseRecipe(List<Ingredient> parts, AspectList aspects, Ingredient displayCentre, Ingredient displayDisguise, int instability,
            Optional<ResearchGate> research, boolean displayOnly) {
        this.parts = List.copyOf(parts);
        this.aspects = aspects;
        this.displayCentre = displayCentre;
        this.displayDisguise = displayDisguise;
        this.instability = instability;
        this.research = research;
        this.displayOnly = displayOnly;
    }

    /** What a matched input holds: the stacks the matrix consumes and the disguise among them. */
    private record Matched(List<ItemStack> consumed, ItemStack disguise) {
    }

    @Nullable
    private Matched match(InfusionInput input) {
        if (displayOnly || Disguise.armourSlot(input.catalyst()) == null || input.components().size() != parts.size() + 1) {
            return null;
        }
        List<ItemStack> remaining = new ArrayList<>(input.components());
        List<ItemStack> consumed = new ArrayList<>(parts.size() + 1);
        for (Ingredient part : parts) {
            ItemStack found = null;
            for (ItemStack candidate : remaining) {
                if (part.test(candidate)) {
                    found = candidate;
                    break;
                }
            }
            if (found == null) {
                return null;
            }
            remaining.remove(found);
            consumed.add(found.copyWithCount(1));
        }
        ItemStack disguise = remaining.get(0); // the leftover item (original :55)
        if (!Disguise.canDisguise(input.catalyst(), disguise)) {
            return null;
        }
        consumed.add(disguise.copyWithCount(1));
        return new Matched(consumed, disguise);
    }

    // ---------------------------------------------------------------- InfusionJobRecipe

    @Override
    public boolean matches(InfusionInput input, Level level) {
        return match(input) != null;
    }

    @Override
    public List<ItemStack> jobComponents(InfusionInput input) {
        Matched matched = match(input);
        return matched == null ? null : matched.consumed();
    }

    @Override
    public ItemStack assemble(InfusionInput input, HolderLookup.Provider registries) {
        Matched matched = match(input);
        ItemStack out = input.catalyst().copyWithCount(1);
        if (matched != null) {
            out.set(GDataComponents.DISGUISE.get(), Disguise.from(matched.disguise()));
        }
        return out;
    }

    // ---------------------------------------------------------------- IInfusionRecipe (book, JEI)

    @Override
    public Ingredient catalyst() {
        DisguisePicks.Pick pick = displayPick();
        return pick == null ? displayCentre : single(pick.centre());
    }

    /** The four components and the display disguise (the book draws five pedestals). */
    @Override
    public List<Ingredient> components() {
        List<Ingredient> out = new ArrayList<>(parts);
        DisguisePicks.Pick pick = displayPick();
        out.add(pick == null ? displayDisguise : single(pick.disguise()));
        return out;
    }

    /**
     * The book page's pick of this second (original {@code InfusionVisualDisguiseArmor}): only on the client render thread, the same pick for
     * catalyst, fifth component and result within a second; null everywhere else (the fixed example below).
     */
    @Nullable
    private DisguisePicks.Pick displayPick() {
        return DisguisePicks.display(Disguise.isInvisibilityPotion(first(displayDisguise)));
    }

    private static Ingredient single(ItemStack stack) {
        return net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(false, stack);
    }

    @Override
    public AspectList aspects() {
        return aspects;
    }

    @Override
    public int instability() {
        return instability;
    }

    /** The display result: the display centre carrying the display disguise (transparent for a potion). */
    @Override
    public ItemStack resultItem() {
        DisguisePicks.Pick pick = displayPick();
        if (pick != null) {
            ItemStack shown = pick.centre().copy();
            shown.set(GDataComponents.DISGUISE.get(), Disguise.from(pick.disguise()));
            return shown;
        }
        ItemStack centre = first(displayCentre);
        ItemStack disguise = first(displayDisguise);
        if (!centre.isEmpty() && !disguise.isEmpty()) {
            centre.set(GDataComponents.DISGUISE.get(), Disguise.from(disguise));
        }
        return centre;
    }

    private static ItemStack first(Ingredient ingredient) {
        return Arrays.stream(ingredient.getItems()).findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY);
    }

    @Override
    public Optional<ResearchGate> researchGate() {
        return research;
    }

    // ---------------------------------------------------------------- Recipe

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<ArmorDisguiseRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return com.leclowndu93150.thaumaturge.registry.TTRecipeTypes.INFUSION.get();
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
