package dev.movingcastle.gadomancy.familiar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Where an augmented familiar's attack fuel comes from (user, 2026-11-27, replacing the original's vis amulets and plain wand scan): the
 * wands in the main inventory from the last slot down, then the offhand, then every equipped curio that is a wand (Concilium's casting
 * bracelets are such curios). Each source is all-or-nothing; the first that can pay all of it pays, through the host's {@code payCosts}
 * with its crafting discount (as TC4's {@code consumeAllVis(..., crafting = true)}). This is the one place to add a source.
 */
public final class FamiliarVis {
    private FamiliarVis() {
    }

    public static boolean pay(Player player, Map<ResourceKey<IAspect>, Integer> centivis, boolean doit) {
        var main = player.getInventory().items;
        for (int slot = main.size() - 1; slot >= 0; slot--) {
            if (payFrom(main.get(slot), player, centivis, doit)) {
                return true;
            }
        }
        if (payFrom(player.getOffhandItem(), player, centivis, doit)) {
            return true;
        }
        var worn = CuriosApi.getCuriosInventory(player).map(inv -> inv.getEquippedCurios()).orElse(null);
        if (worn != null) {
            for (int slot = 0; slot < worn.getSlots(); slot++) {
                if (payFrom(worn.getStackInSlot(slot), player, centivis, doit)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean payFrom(ItemStack stack, Player player, Map<ResourceKey<IAspect>, Integer> centivis, boolean doit) {
        return stack.getItem() instanceof ItemWand && WandVisHelper.payCosts(stack, player, centivis, doit, true);
    }
}
