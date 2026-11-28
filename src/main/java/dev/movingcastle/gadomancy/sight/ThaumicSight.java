package dev.movingcastle.gadomancy.sight;

import dev.movingcastle.gadomancy.Gadomancy;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * G5-3: Thaumic Sight (the original's {@code EnchantmentRevealer}, Gadomancy 1.7.10, LGPL, credit Makeo and the Gadomancy team). The enchantment is
 * data ({@code data/gadomancy/enchantment/thaumic_sight.json}); the reveal is {@code mixin/GogglesAccessMixin}, which asks {@link #has}.
 */
public final class ThaumicSight {
    /** The enchantment's key: compared by key, never looked up. */
    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(Gadomancy.MODID, "thaumic_sight"));

    private ThaumicSight() {
    }

    /** True when the stack carries Thaumic Sight at level 1 or more. Runs per node per frame (through the mixin): one component read, no allocation. */
    public static boolean has(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments == null || enchantments.isEmpty()) {
            return false;
        }
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.is(KEY)) {
                return enchantments.getLevel(holder) > 0;
            }
        }
        return false;
    }
}
