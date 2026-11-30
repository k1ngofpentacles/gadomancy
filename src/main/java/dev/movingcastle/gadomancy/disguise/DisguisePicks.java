package dev.movingcastle.gadomancy.disguise;

import dev.movingcastle.gadomancy.DisplayHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/**
 * The book pages' picks (original {@code InfusionVisualDisguiseArmor}, Gadomancy 1.7.10, LGPL, credit Makeo and the Gadomancy team): once a
 * second (seed = the wall-clock second, as the original) a centre piece among the pieces the player can see, and for the opaque page a
 * different piece for the same slot; for the transparent page one of the four invisibility potions. Pure and side-neutral: the client supplies
 * the list, the second and the research test ({@code client/DisguiseDisplay}); the recipe asks {@link #display} which answers only on the
 * client render thread.
 */
public final class DisguisePicks {
    /** One second's pick: the centre and the disguise component (a piece, or a potion for the transparent page). */
    public record Pick(ItemStack centre, ItemStack disguise) {
    }

    /** The client's per-second cache of {@link #pick}; null on a server. */
    public interface Picker {
        @Nullable
        Pick current(boolean transparent);
    }

    private static volatile Picker picker;

    private DisguisePicks() {
    }

    public static void setPicker(@Nullable Picker p) {
        picker = p;
    }

    /** The display pick for the recipe's pages: null unless on the client render thread with a picker set. */
    @Nullable
    public static Pick display(boolean transparent) {
        Picker p = picker;
        return p != null && DisplayHooks.onRenderThread() ? p.current(transparent) : null;
    }

    /** The original's {@code POTION_METAS} 8206, 16398, 8270, 16462: invisibility and long invisibility, drinkable and splash. */
    public static ItemStack potion(long second) {
        int i = (int) Math.floorMod(second, 4L);
        var item = i % 2 == 0 ? Items.POTION : Items.SPLASH_POTION;
        var potion = i < 2 ? Potions.INVISIBILITY : Potions.LONG_INVISIBILITY;
        // original order 8206 plain, 16398 splash, 8270 long plain, 16462 long splash
        return PotionContents.createItemStack(item, potion);
    }

    /**
     * The pick for one second: the centre is drawn first among the visible pieces (the same draw on both pages); the opaque page then draws a
     * different visible piece for the same slot (the original's loop, bounded: a centre with no partner is redrawn). Null when nothing can be picked.
     */
    @Nullable
    public static Pick pick(long second, List<ItemStack> armour, Predicate<ItemStack> canSee, boolean transparent) {
        List<ItemStack> visible = new ArrayList<>();
        for (ItemStack stack : armour) {
            if (canSee.test(stack)) {
                visible.add(stack);
            }
        }
        if (visible.isEmpty()) {
            return null;
        }
        Random random = new Random(second);
        if (transparent) {
            return new Pick(visible.get(random.nextInt(visible.size())).copyWithCount(1), potion(second));
        }
        for (int attempt = 0; attempt < 64; attempt++) {
            ItemStack first = visible.get(random.nextInt(visible.size()));
            EquipmentSlot slot = Disguise.armourSlot(first);
            List<ItemStack> partners = new ArrayList<>();
            for (ItemStack other : visible) {
                if (!ItemStack.isSameItemSameComponents(other, first) && Disguise.armourSlot(other) == slot) {
                    partners.add(other);
                }
            }
            if (!partners.isEmpty()) {
                return new Pick(first.copyWithCount(1), partners.get(random.nextInt(partners.size())).copyWithCount(1));
            }
        }
        return null;
    }
}
