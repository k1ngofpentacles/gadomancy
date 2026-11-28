package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.client.render.blockentity.JarRenderer;
import com.leclowndu93150.thaumaturge.content.essentia.EssentiaTransportHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.gadomancy.emitter.EnervationEmitterEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;

/**
 * The essentia in the Enervation Field Emitter's small jar (the chief's look work). The original's {@code RenderTileBlockProtector} extends TC4's
 * jar renderer and draws the whole jar at scale 0.4: translate (0, -0.155, 0), scale 0.4, translate (0.75, 0.75, 0.75). Here the glass is baked into
 * the block model by the same numbers ({@code tools/gen_g4_emitter.py} {@code jar_point}), so only the host jar's liquid is drawn, through the
 * same transform. The jar stands on the block's vertical axis, so the block's facing does not move it. Nothing is drawn for an empty emitter.
 */
public final class EmitterRenderer implements BlockEntityRenderer<EnervationEmitterEntity> {
    private static final int FULL_BRIGHT = 15728880;

    public EmitterRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(EnervationEmitterEntity emitter, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = emitter.getLevel();
        if (level == null || emitter.amount() <= 0 || emitter.aspectKey() == null) {
            return;
        }
        Holder<IAspect> aspect = EssentiaTransportHelper.resolve(level.registryAccess(), emitter.aspectKey());
        if (aspect == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.0F, -0.155F, 0.0F);
        pose.scale(0.4F, 0.4F, 0.4F);
        pose.translate(0.75F, 0.75F, 0.75F);
        JarRenderer.submitFluid(emitter.amount(), emitter.capacity(), 0xFF000000 | aspect.value().color() & 0xFFFFFF, FULL_BRIGHT,
                JarRenderer.ANIMATED_GLOW_MATERIAL.sprite(), pose, buffers);
        pose.popPose();
    }
}
