package dev.movingcastle.gadomancy.client;

import dev.movingcastle.gadomancy.disguise.Disguise;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * G5-4: what a worn piece is drawn as (client only; called from the two optional render mixins). Players only (user Q10 a, as the original's
 * {@code RenderLivingEvent} swap: armour stands and mobs show the real piece). The real stack is never touched; a read of one component per
 * rendered slot, no allocation.
 */
public final class DisguiseView {
    private DisguiseView() {
    }

    /** The stack to draw in place of {@code worn}: the disguise piece, empty for a transparent one, or {@code worn} itself. */
    public static ItemStack drawn(LivingEntity wearer, ItemStack worn) {
        if (!(wearer instanceof Player) || worn.isEmpty()) {
            return worn;
        }
        Disguise disguise = Disguise.of(worn);
        return disguise == null ? worn : disguise.piece();
    }
}
