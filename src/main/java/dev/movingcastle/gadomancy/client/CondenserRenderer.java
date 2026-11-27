package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.render.TTRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.condenser.CondenserPart;
import dev.movingcastle.gadomancy.condenser.EssentiaCondenserEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/**
 * The void orb in the middle block of a formed Essentia Condenser (original {@code RenderTileEssentiaCompressor.renderBlackHoleEffect}
 * and {@code FXVortex}, LGPL): one camera-facing quad that breathes over 800 ticks, turns once every 300, grows 4 % per size stage
 * and shakes above stage 4. The original drew Thaumcraft's {@code vortex.png}; the swirl here is our own drawing
 * ({@code tools/gen_g3_condenser.py}). Drawn only for the middle part and only while it is on screen; nothing ticks.
 */
public final class CondenserRenderer implements BlockEntityRenderer<EssentiaCondenserEntity> {
    private static final ResourceLocation VORTEX = Gadomancy.id("textures/fx/vortex.png");
    private static final RenderType TYPE = TTRenderTypes.fxTranslucent(VORTEX);
    private static final int FULL_BRIGHT = 0xF000F0;

    private final RandomSource random = RandomSource.create();

    public CondenserRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(EssentiaCondenserEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null || be.part() != CondenserPart.MIDDLE) {
            return;
        }
        int stage = be.size();
        float ticks = (float) (level.getGameTime() % 2400L) + partialTick;
        float age = ticks % 800.0F / 400.0F;
        if (age >= 1.0F) {
            age = 2.0F - age;
        }
        float half = 0.2F + 0.1F * age;
        half += half * stage * 0.04F;
        float angle = (float) (Math.PI * 2.0) * (1.0F - ticks % 300.0F / 300.0F);

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (stage > 4) {
            float mult = 0.001F * (stage - 4.0F);
            pose.translate(this.shake(mult), this.shake(mult), this.shake(mult));
        }
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.mulPose(Axis.ZP.rotation(angle));
        Matrix4f mat = pose.last().pose();
        VertexConsumer buffer = buffers.getBuffer(TYPE);
        buffer.addVertex(mat, -half, -half, 0.0F).setUv(0.0F, 1.0F).setColor(-1).setLight(FULL_BRIGHT);
        buffer.addVertex(mat, half, -half, 0.0F).setUv(1.0F, 1.0F).setColor(-1).setLight(FULL_BRIGHT);
        buffer.addVertex(mat, half, half, 0.0F).setUv(1.0F, 0.0F).setColor(-1).setLight(FULL_BRIGHT);
        buffer.addVertex(mat, -half, half, 0.0F).setUv(0.0F, 0.0F).setColor(-1).setLight(FULL_BRIGHT);
        pose.popPose();
    }

    private float shake(float mult) {
        return this.random.nextFloat() * mult * (this.random.nextBoolean() ? 1.0F : -1.0F);
    }
}
