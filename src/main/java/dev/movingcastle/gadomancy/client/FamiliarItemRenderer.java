package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * The Ethereal Familiar as an item: the wisp itself (original {@code ItemRenderFamiliar}, LGPL: the animated glow in the aspect's colour
 * with the white core, scale 1.3, no amulet). The per-view placement is in the item model's display block ({@code tools/gen_g5_familiar.py}).
 * In the inventory and the first-person hand the view already faces the quad; held in the third person and on the ground it is turned to
 * face the camera.
 */
public final class FamiliarItemRenderer extends BlockEntityWithoutLevelRenderer {
    /** The original's {@code GL11.glScalef(1.3, ...)} ({@code ItemRenderFamiliar.java:52}), times the share of the slot the glow fills. */
    public static final float SCALE = 1.3F * 0.85F;

    public FamiliarItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var mc = Minecraft.getInstance();
        int age = mc.level == null ? 0 : (int) mc.level.getGameTime();
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        boolean billboard = context == ItemDisplayContext.GROUND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (billboard) {
            // These views draw in world axes: drop whatever turn the item already has, then face the camera.
            Quaternionf own = pose.last().pose().getNormalizedRotation(new Quaternionf());
            pose.mulPose(own.conjugate());
            pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
        }
        FamiliarFx.drawWisp(pose, buffers, FamiliarFx.color(stack), age, pt, SCALE);
        pose.popPose();
    }
}
