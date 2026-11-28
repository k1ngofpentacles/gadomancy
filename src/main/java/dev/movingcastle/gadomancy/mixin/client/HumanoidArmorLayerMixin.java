package dev.movingcastle.gadomancy.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.movingcastle.gadomancy.client.DisguiseView;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * G5-4 (Armour Disguise, user Q10 a): a player's worn piece that carries {@code gadomancy:disguise} is drawn as its disguise (nothing for a
 * transparent one). Vanilla draws worn armour in {@code HumanoidArmorLayer.renderArmorPiece}, which reads the piece with one
 * {@code getItemBySlot} call; that single read is wrapped (MixinExtras {@code WrapOperation}, so it stacks with other mods' wraps), and the host's
 * armours carry their own models through their client item extensions when drawn this way. The player's real stacks are not changed.
 *
 * <p>Optional ({@code gadomancy.client.mixins.json}: {@code required} false, {@code defaultRequire} 0): if a Minecraft update moves the target,
 * a disguised piece is drawn as itself and nothing else changes. Re-check the class, the 12-argument private {@code renderArmorPiece} and its
 * {@code getItemBySlot} call on every Minecraft update.
 */
@Mixin(value = HumanoidArmorLayer.class, remap = false)
public abstract class HumanoidArmorLayerMixin {
    @WrapOperation(
            method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"),
            remap = false, require = 0)
    private ItemStack gadomancy$disguised(LivingEntity wearer, EquipmentSlot slot, Operation<ItemStack> original) {
        return DisguiseView.drawn(wearer, original.call(wearer, slot));
    }
}
