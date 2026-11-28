package dev.movingcastle.gadomancy.mixin;

import com.leclowndu93150.thaumaturge.api.items.GogglesAccess;
import dev.movingcastle.gadomancy.sight.ThaumicSight;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * G5-3 (user Q7 a): Thaumic Sight gives the goggles' reveal to any head armour. The host decides every reveal (node render, vis relay, rifts, goggles
 * readouts, aura HUD, Jade) through {@code GogglesAccess.isRevealing(ItemStack)} (and {@code wearsRevealingGear}, which calls it for the head slot and every
 * Curios slot), and binds one fixed rule (the {@code goggles_upgrade} component) with no hook for another. This inject adds "or the stack carries Thaumic
 * Sight". Common code: the client reads it for rendering, the server for some checks.
 *
 * <p>Re-check on every Thaumaturge update: the class {@code api.items.GogglesAccess} and its static {@code isRevealing(ItemStack)}. The config is required
 * with {@code defaultRequire} 1, so a moved method stops the game at load.
 */
@Mixin(value = GogglesAccess.class, remap = false)
public abstract class GogglesAccessMixin {
    @Inject(method = "isRevealing", at = @At("HEAD"), cancellable = true, remap = false)
    private static void gadomancy$thaumicSight(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ThaumicSight.has(stack)) {
            cir.setReturnValue(true);
        }
    }
}
