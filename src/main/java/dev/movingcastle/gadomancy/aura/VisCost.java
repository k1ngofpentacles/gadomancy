package dev.movingcastle.gadomancy.aura;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Wand payment with the original's arithmetic ({@code ItemWandCasting.consumeAllVis}: {@code (int)((float)cost * modifier)}). The host's
 * {@code payCosts} multiplies in double, which can come out one centivis lower where the float product rounds up to the whole number.
 */
public final class VisCost {
    private VisCost() {
    }

    /** Pays {@code baseCentivis} scaled for a crafting use of the wand, exactly; with {@code simulate} only checks. */
    public static boolean pay(ItemStack wand, @Nullable Player player, Map<ResourceKey<IAspect>, Integer> baseCentivis, boolean simulate) {
        Map<ResourceKey<IAspect>, Integer> owed = new HashMap<>();
        for (Map.Entry<ResourceKey<IAspect>, Integer> e : baseCentivis.entrySet()) {
            float mod = WandVisHelper.getConsumptionModifier(wand, player, e.getKey(), true);
            owed.put(e.getKey(), (int) ((float) e.getValue() * mod));
        }
        return WandVisHelper.payExact(wand, owed, simulate);
    }
}
