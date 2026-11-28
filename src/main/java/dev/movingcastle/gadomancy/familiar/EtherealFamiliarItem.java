package dev.movingcastle.gadomancy.familiar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import dev.movingcastle.gadomancy.registry.GItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * The Ethereal Familiar (adapted from Gadomancy 1.7.10's {@code ItemEtherealFamiliar}, LGPL, credit Makeo and the Gadomancy team): a
 * Curios necklace (the original's amulet bauble slot) that zaps hostile mobs near its wearer ({@link FamiliarController}). The aspect and
 * the augments are data components. Only the wearer's first familiar acts; with several necklace slots the others do nothing.
 *
 * <p>The item is kept out of the {@code curios:necklace} tag and admitted to the slot by the Curios validator
 * {@code gadomancy:familiar} (see {@link #VALIDATOR} and {@code data/gadomancy/curios/slots/necklace.json}), so the host's runic-shielding
 * augment (which reads that tag) does not accept it: the original familiar could not take runic shielding (user Q5 b).
 */
public class EtherealFamiliarItem extends Item implements ICurioItem {
    /** The research that lets a player wear a familiar (the entry itself arrives with G5-2; the id is fixed). */
    public static final ResourceLocation RESEARCH = Gadomancy.id("ethereal_familiar");
    /** The Curios slot validator that admits the familiar to the necklace slot. */
    public static final ResourceLocation VALIDATOR = Gadomancy.id("familiar");

    public EtherealFamiliarItem(Properties properties) {
        super(properties);
    }

    // ---------------------------------------------------------------- the stack's data

    /** The familiar's aspect, or null when it has none (the original's {@code hasFamiliarAspect}). */
    @Nullable
    public static ResourceKey<IAspect> aspect(ItemStack stack) {
        ResourceLocation id = stack.get(GDataComponents.FAMILIAR_ASPECT.get());
        return id == null ? null : ResourceKey.create(IAspect.REGISTRY_KEY, id);
    }

    public static FamiliarAugments augments(ItemStack stack) {
        return stack.getOrDefault(GDataComponents.FAMILIAR_AUGMENTS.get(), FamiliarAugments.EMPTY);
    }

    /** A familiar with an aspect and augments set as given, no checks (the original's {@code addAugmentUnsafe}); for the creative tab and tests. */
    public static ItemStack stack(ResourceKey<IAspect> aspect, Object... augmentsAndLevels) {
        ItemStack stack = new ItemStack(GItems.ETHEREAL_FAMILIAR.get());
        stack.set(GDataComponents.FAMILIAR_ASPECT.get(), aspect.location());
        FamiliarAugments augments = FamiliarAugments.EMPTY;
        for (int i = 0; i < augmentsAndLevels.length; i += 2) {
            augments = augments.with((FamiliarAugment) augmentsAndLevels[i], (Integer) augmentsAndLevels[i + 1]);
        }
        if (!augments.isEmpty()) {
            stack.set(GDataComponents.FAMILIAR_AUGMENTS.get(), augments);
        }
        return stack;
    }

    /**
     * The original's five creative-tab variants ({@code ItemEtherealFamiliar.java:36-59}): magic (plain), fire, weather, poison, weapon.
     * The aspects only colour the wisp (user, 2026-11-27): praecantatio, ignis, weather = {@code thaumadditions:ventus} when that aspect is
     * registered (Thaumic Additions loaded) else aer, mortuus, aversio.
     */
    public static List<ItemStack> creativeVariants() {
        return creativeVariants(null);
    }

    public static List<ItemStack> creativeVariants(@Nullable net.minecraft.core.HolderLookup.Provider registries) {
        ResourceKey<IAspect> ventus = ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath("thaumadditions", "ventus"));
        boolean hasVentus = registries != null && registries.lookup(IAspect.REGISTRY_KEY).map(l -> l.get(ventus).isPresent()).orElse(false);
        return List.of(
                stack(TTAspects.PRAECANTATIO),
                stack(TTAspects.IGNIS, FamiliarAugment.FIRE, 3, FamiliarAugment.DAMAGE, 3),
                stack(hasVentus ? ventus : TTAspects.AER, FamiliarAugment.SHOCK, 3, FamiliarAugment.SPEED, 2),
                stack(TTAspects.MORTUUS, FamiliarAugment.POISON, 3, FamiliarAugment.SPEED, 2),
                stack(TTAspects.AVERSIO, FamiliarAugment.WEAKNESS, 3, FamiliarAugment.RANGE, 2));
    }

    // ---------------------------------------------------------------- Curios

    /** Equipping needs the entry's research (original {@code canEquip}, {@code ItemEtherealFamiliar.java:195-199}); unequipping is always allowed. */
    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return slotContext.entity() instanceof Player player && PlayerResearchAccess.of(player).hasCompleted(RESEARCH);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof ServerPlayer player)) {
            return;
        }
        if (!isFirstFamiliar(player, slotContext)) {
            return;
        }
        FamiliarController.of(player).tick(player, stack);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        // The original removed the wearer's controller on every unequip ({@code DataFamiliar.handleUnequip}); a familiar left in another slot starts a new one.
        if (slotContext.entity() instanceof Player player && !player.level().isClientSide()) {
            FamiliarController.drop(player.getUUID());
        }
    }

    /** True when this slot holds the first familiar the wearer has in Curios, the only one that acts. */
    private static boolean isFirstFamiliar(Player player, SlotContext slot) {
        SlotResult first = CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.findFirstCurio(s -> s.getItem() instanceof EtherealFamiliarItem)).orElse(null);
        return first != null && first.slotContext().identifier().equals(slot.identifier()) && first.slotContext().index() == slot.index();
    }

    /** Lines for the tooltip: the aspect name, then each augment with its level in Roman numerals (the original's {@code newLore}). */
    public static List<net.minecraft.network.chat.Component> detailLines(ItemStack stack) {
        List<net.minecraft.network.chat.Component> lines = new ArrayList<>();
        ResourceKey<IAspect> aspect = aspect(stack);
        if (aspect != null) {
            lines.add(net.minecraft.network.chat.Component.translatable("aspect." + aspect.location().getNamespace() + "." + aspect.location().getPath())
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        FamiliarAugments augments = augments(stack);
        for (FamiliarAugment a : FamiliarAugment.values()) {
            int level = augments.level(a);
            if (level > 0) {
                lines.add(net.minecraft.network.chat.Component.translatable(a.langKey()).append(" " + roman(level))
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    /** The original's {@code MiscUtils.toRomanNumeral} for the small levels used here. */
    public static String roman(int n) {
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < values.length && n > 0; i++) {
            while (n >= values[i]) {
                out.append(symbols[i]);
                n -= values[i];
            }
        }
        return out.toString();
    }
}
