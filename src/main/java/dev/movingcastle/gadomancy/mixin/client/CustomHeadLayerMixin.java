package dev.movingcastle.gadomancy.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.movingcastle.gadomancy.client.DisguiseView;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * G5-4: the head half of the disguise swap. The carved pumpkin, mob heads and other non-armour head pieces are not drawn by
 * {@code HumanoidArmorLayer} (it skips anything that is not an {@code ArmorItem}); {@code CustomHeadLayer.render} draws them with one
 * {@code getItemBySlot(HEAD)} read, wrapped here exactly like the armour layer's, so a disguised pumpkin or head shows its disguise, a helmet
 * disguised as a head shows the head, and a transparent one shows nothing. Optional, like {@link HumanoidArmorLayerMixin}; re-check the
 * {@code render} method and its {@code getItemBySlot} call on every Minecraft update.
 */
@Mixin(value = CustomHeadLayer.class, remap = false)
public abstract class CustomHeadLayerMixin {
    @WrapOperation(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 0)
    private ItemStack gadomancy$disguised(LivingEntity wearer, EquipmentSlot slot, Operation<ItemStack> original) {
        return DisguiseView.drawn(wearer, original.call(wearer, slot));
    }
}
