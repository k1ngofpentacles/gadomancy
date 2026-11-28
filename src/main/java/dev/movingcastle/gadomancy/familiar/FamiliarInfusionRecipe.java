package dev.movingcastle.gadomancy.familiar;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionJobRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.SimpleRecipeSerializer;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import dev.movingcastle.gadomancy.registry.GItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * The Ethereal Familiar's infusion recipes (adapted from Gadomancy 1.7.10's {@code RegisteredRecipes} lines 848-1397 and
 * {@code EtherealFamiliarUpgradeRecipe}, LGPL, credit Makeo and the Gadomancy team). One class, two modes, and 20 JSON recipes cover every aspect
 * (the original made one copy of each recipe per aspect): the aspect is read from the stacks at craft time.
 *
 * <ul>
 *   <li><b>Base</b> ({@code augment} absent): the centre is a Fancy Amulet carrying runic shielding (user Q4 a; the original's Amulet of Runic
 *       Shielding); the wisp slots ("wisp" in the component list) take essentia crystals that all hold one aspect, which becomes the
 *       familiar's.</li>
 *   <li><b>Upgrade</b> ({@code augment} present): the centre is an Ethereal Familiar; the wisp slots take crystals of the familiar's own aspect
 *       (user Q3 b); the output is the centre with that augment one level higher. The augment must be addable ({@link FamiliarAugment#canSetLevel}:
 *       conflicts, the element precondition) and the familiar's level of it must be exactly {@code previous_level} (user Q11 a).</li>
 * </ul>
 *
 * <p>Essentia: the listed {@code aspects} plus {@code own_amount} of the familiar's aspect (summed with a listed one of the same id: the
 * original's {@code a}). The book and JEI show the recipe with {@code display_aspect} (praecantatio, the creative "magic" familiar) in its place.
 * It is a host infusion recipe (type {@code thaumaturge:infusion}, which {@code InfusionRecipeMatcher} scans), with its own serializer.
 */
public final class FamiliarInfusionRecipe implements InfusionJobRecipe {
    /** A component list entry: the string {@code "wisp"} (an essentia crystal slot, empty here) or an ordinary ingredient. */
    private static final Codec<Optional<Ingredient>> PART_CODEC = Codec.either(
            Codec.STRING.validate(s -> s.equals("wisp") ? DataResult.success(s) : DataResult.error(() -> "expected \"wisp\" or an ingredient, got " + s)),
            Ingredient.CODEC).xmap(e -> e.map(s -> Optional.<Ingredient>empty(), Optional::of), p -> p.isPresent() ? Either.right(p.get()) : Either.left("wisp"));

    public static final MapCodec<FamiliarInfusionRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FamiliarAugment.CODEC.optionalFieldOf("augment").forGetter(r -> r.augment),
            Codec.intRange(0, 10).optionalFieldOf("previous_level", 0).forGetter(r -> r.previousLevel),
            Ingredient.CODEC.fieldOf("catalyst").forGetter(r -> r.catalyst),
            PART_CODEC.listOf(1, 64).fieldOf("components").forGetter(r -> r.parts),
            Ingredient.CODEC.fieldOf("wisp").forGetter(r -> r.wispDisplay),
            AspectList.NON_EMPTY_CODEC.fieldOf("aspects").forGetter(r -> r.aspects),
            Codec.intRange(1, 1000).fieldOf("own_amount").forGetter(r -> r.ownAmount),
            RegistryFixedCodec.create(IAspect.REGISTRY_KEY).fieldOf("display_aspect").forGetter(r -> r.displayAspect),
            Codec.intRange(0, 100).optionalFieldOf("instability", 0).forGetter(r -> r.instability),
            ResearchGate.CODEC.optionalFieldOf("research").forGetter(r -> r.research),
            ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result))
            .apply(i, FamiliarInfusionRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Optional<Ingredient>>> PARTS_STREAM =
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<FamiliarAugment>> AUGMENT_STREAM = ByteBufCodecs.optional(FamiliarAugment.STREAM_CODEC);
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<ResearchGate>> RESEARCH_STREAM = ByteBufCodecs.optional(ResearchGate.STREAM_CODEC);

    public static final StreamCodec<RegistryFriendlyByteBuf, FamiliarInfusionRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, r) -> {
                AUGMENT_STREAM.encode(buf, r.augment);
                ByteBufCodecs.VAR_INT.encode(buf, r.previousLevel);
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.catalyst);
                PARTS_STREAM.encode(buf, r.parts);
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.wispDisplay);
                AspectList.STREAM_CODEC.encode(buf, r.aspects);
                ByteBufCodecs.VAR_INT.encode(buf, r.ownAmount);
                ByteBufCodecs.holderRegistry(IAspect.REGISTRY_KEY).encode(buf, r.displayAspect);
                ByteBufCodecs.VAR_INT.encode(buf, r.instability);
                RESEARCH_STREAM.encode(buf, r.research);
                ItemStack.STREAM_CODEC.encode(buf, r.result);
            },
            buf -> new FamiliarInfusionRecipe(
                    AUGMENT_STREAM.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
                    PARTS_STREAM.decode(buf),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
                    AspectList.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.holderRegistry(IAspect.REGISTRY_KEY).decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    RESEARCH_STREAM.decode(buf),
                    ItemStack.STREAM_CODEC.decode(buf)));

    public static final RecipeSerializer<FamiliarInfusionRecipe> SERIALIZER = new SimpleRecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Optional<FamiliarAugment> augment;
    private final int previousLevel;
    private final Ingredient catalyst;
    private final List<Optional<Ingredient>> parts;
    private final Ingredient wispDisplay;
    private final AspectList aspects;
    private final int ownAmount;
    private final Holder<IAspect> displayAspect;
    private final int instability;
    private final Optional<ResearchGate> research;
    private final ItemStack result;

    public FamiliarInfusionRecipe(Optional<FamiliarAugment> augment, int previousLevel, Ingredient catalyst, List<Optional<Ingredient>> parts,
            Ingredient wispDisplay, AspectList aspects, int ownAmount, Holder<IAspect> displayAspect, int instability,
            Optional<ResearchGate> research, ItemStack result) {
        this.augment = augment;
        this.previousLevel = previousLevel;
        this.catalyst = catalyst;
        this.parts = List.copyOf(parts);
        this.wispDisplay = wispDisplay;
        this.aspects = aspects;
        this.ownAmount = ownAmount;
        this.displayAspect = displayAspect;
        this.instability = instability;
        this.research = research;
        this.result = result;
    }

    // ---------------------------------------------------------------- the rule

    /**
     * The level rule of an upgrade (user Q11 a, 2026-11-27): the familiar's current level of the augment equals the recipe's previous level, and
     * the augment can go one higher (no conflict, an element present for damage, range and speed). In the original a lower tier's recipe also
     * matched a higher familiar ({@code reqPrev <= level}) and nothing capped the level; here each recipe takes only the familiar exactly one
     * level below it, and the levels stop at 3/3/3/3/3/2/2. (Q11 b would be {@code >=} with no cap: change only this method.)
     */
    public static boolean levelRule(FamiliarAugment augment, FamiliarAugments current, int previousLevel) {
        return current.level(augment) == previousLevel && augment.canSetLevel(current, previousLevel + 1);
    }

    /** What a matched input holds: the stacks the matrix consumes and the aspect of the crystals (the familiar's). */
    private record Matched(List<ItemStack> consumed, Holder<IAspect> aspect) {
    }

    @Nullable
    private static AspectInstance crystal(ItemStack stack) {
        return stack.is(TTItems.ESSENTIA_CRYSTAL.get()) ? stack.get(TTDataComponents.CRYSTAL_ASPECT.get()) : null;
    }

    @Nullable
    private Matched match(InfusionInput input) {
        ItemStack centre = input.catalyst();
        ResourceLocation wanted = null; // the aspect every crystal must hold; null = the first crystal decides (the base recipe)
        if (augment.isPresent()) {
            if (!centre.is(GItems.ETHEREAL_FAMILIAR.get())) {
                return null;
            }
            ResourceKey<IAspect> own = EtherealFamiliarItem.aspect(centre);
            if (own == null || !levelRule(augment.get(), EtherealFamiliarItem.augments(centre), previousLevel)) {
                return null;
            }
            wanted = own.location();
        } else if (!centre.is(TTItems.AMULET_FANCY.get()) || centre.getOrDefault(TTDataComponents.RUNIC_CHARGE.get(), 0) <= 0) {
            return null; // user Q4 a: a Fancy Amulet that carries runic shielding
        }
        List<ItemStack> remaining = new ArrayList<>(input.components());
        if (remaining.size() != parts.size()) {
            return null;
        }
        List<ItemStack> consumed = new ArrayList<>(parts.size());
        for (Optional<Ingredient> part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            ItemStack found = null;
            for (ItemStack candidate : remaining) {
                if (part.get().test(candidate)) {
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
        Holder<IAspect> aspect = null;
        for (ItemStack stack : remaining) { // what is left sits on the wisp slots: crystals of one aspect
            AspectInstance held = crystal(stack);
            ResourceLocation id = held == null ? null : held.aspect().unwrapKey().map(ResourceKey::location).orElse(null);
            if (id == null || (wanted != null && !wanted.equals(id))) {
                return null;
            }
            wanted = id;
            aspect = held.aspect();
            consumed.add(stack.copyWithCount(1));
        }
        return aspect == null ? null : new Matched(consumed, aspect);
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
    public AspectList jobEssentia(InfusionInput input) {
        Matched matched = match(input);
        return matched == null ? aspects() : aspects.add(matched.aspect(), ownAmount);
    }

    @Override
    public ItemStack assemble(InfusionInput input, HolderLookup.Provider registries) {
        Matched matched = match(input);
        if (matched == null) {
            return result.copy();
        }
        ItemStack out;
        if (augment.isPresent()) {
            out = input.catalyst().copyWithCount(1);
            FamiliarAugments current = EtherealFamiliarItem.augments(out);
            out.set(GDataComponents.FAMILIAR_AUGMENTS.get(), current.with(augment.get(), current.level(augment.get()) + 1));
        } else {
            out = new ItemStack(GItems.ETHEREAL_FAMILIAR.get());
            out.set(GDataComponents.FAMILIAR_ASPECT.get(), matched.aspect().unwrapKey().orElseThrow().location());
        }
        return out;
    }

    // ---------------------------------------------------------------- IInfusionRecipe (book, JEI)

    @Override
    public Ingredient catalyst() {
        return catalyst;
    }

    @Override
    public List<Ingredient> components() {
        List<Ingredient> out = new ArrayList<>(parts.size());
        for (Optional<Ingredient> part : parts) {
            out.add(part.orElse(wispDisplay));
        }
        return out;
    }

    /** The shown essentia: the listed aspects plus the own amount of {@code display_aspect}. */
    @Override
    public AspectList aspects() {
        return aspects.add(displayAspect, ownAmount);
    }

    @Override
    public int instability() {
        return instability;
    }

    @Override
    public ItemStack resultItem() {
        return result.copy();
    }

    @Override
    public Optional<ResearchGate> researchGate() {
        return research;
    }

    public Optional<FamiliarAugment> augment() {
        return augment;
    }

    public int previousLevel() {
        return previousLevel;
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
    public RecipeSerializer<FamiliarInfusionRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return TTRecipeTypes.INFUSION.get();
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
