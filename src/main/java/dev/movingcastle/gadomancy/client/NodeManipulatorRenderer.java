package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.manipulator.NodeManipulatorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The wand a formed manipulator holds: floating over the pedestal at the host pedestal's height (1.0, the top of the block), scaled 1.25 and spinning one
 * degree per tick (the host's {@code PedestalRenderer} numbers, our own code). Functional only; the rest of the manipulator's look (the runes, the bolts)
 * is {@link ManipulatorFx}'s.
 */
public final class NodeManipulatorRenderer implements BlockEntityRenderer<NodeManipulatorEntity> {
    private static final float SCALE = 1.25F;
    /** Lifts the ground-display model's lower end off the pedestal's top. */
    private static final float LIFT = 0.12F;

    public NodeManipulatorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(NodeManipulatorEntity manipulator, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (manipulator.getLevel() == null) {
            return;
        }
        if (manipulator.getLevel() instanceof net.minecraft.client.multiplayer.ClientLevel cl) {
            ManipulatorFx.drawLines(cl, manipulator.getBlockPos(), partialTick);
        }
        ItemStack wand = manipulator.getWand();
        if (wand.isEmpty()) {
            return;
        }
        Entity view = Minecraft.getInstance().getCameraEntity();
        float ticks = view == null ? partialTick : view.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0.5F, 1.0F + LIFT, 0.5F);
        pose.scale(SCALE, SCALE, SCALE);
        pose.mulPose(Axis.YP.rotationDegrees(ticks % 360.0F));
        int lit = LevelRenderer.getLightColor(manipulator.getLevel(), manipulator.getBlockPos().above());
        Minecraft.getInstance().getItemRenderer().renderStatic(wand, ItemDisplayContext.GROUND, lit, OverlayTexture.NO_OVERLAY, pose, buffers,
                manipulator.getLevel(), (int) manipulator.getBlockPos().asLong());
        pose.popPose();
    }
}
