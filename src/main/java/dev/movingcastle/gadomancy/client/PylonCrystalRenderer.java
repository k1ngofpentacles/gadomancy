package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.entity.PylonCrystalEntity;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * The held crystal (original Thaumcraft {@code RenderSpecialItem}): the item with the usual ground bob and spin, in a spray of white rays.
 * Ten rays (five on Fast graphics), each a triangle fan from white at the apex to magenta at no alpha at the rim, additive and without depth
 * write, drawn from the original's seeded orientations, all turning 0.72 degrees a tick, and growing for the first ten ticks.
 */
public final class PylonCrystalRenderer extends EntityRenderer<PylonCrystalEntity> {
    private final ItemRenderer itemRenderer;
    private final RandomSource random = RandomSource.create();

    public PylonCrystalRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.15F;
        this.shadowStrength = 0.75F;
    }

    @Override
    public ResourceLocation getTextureLocation(PylonCrystalEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(PylonCrystalEntity entity, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + pt;
        float bob = Mth.sin(age / 10.0F + entity.bobOffs) * 0.1F + 0.1F;
        this.rays(entity, age, bob, pose, buffers);
        ItemStack stack = entity.getItem();
        if (!stack.isEmpty()) {
            pose.pushPose();
            this.random.setSeed(ItemEntityRenderer.getSeedForItemStack(stack));
            BakedModel model = this.itemRenderer.getModel(stack, entity.level(), null, entity.getId());
            float sy = model.getTransforms().getTransform(ItemDisplayContext.GROUND).scale.y();
            pose.translate(0.0F, bob + 0.25F * sy, 0.0F);
            pose.mulPose(Axis.YP.rotation(age / 20.0F + entity.bobOffs));
            ItemEntityRenderer.renderMultipleFromCount(this.itemRenderer, pose, buffers, light, stack, model, model.isGui3d(), this.random);
            pose.popPose();
        }
        super.render(entity, yaw, pt, pose, buffers, light);
    }

    private void rays(PylonCrystalEntity entity, float age, float bob, PoseStack pose, MultiBufferSource buffers) {
        int count = Minecraft.useFancyGraphics() ? 10 : 5;
        float grow = Math.min(entity.tickCount, 10) / 10.0F;
        Random rand = new Random(245L);
        pose.pushPose();
        pose.translate(0.0F, 0.15F + bob, 0.0F);
        VertexConsumer vc = buffers.getBuffer(RenderType.dragonRays());
        for (int i = 0; i < count; i++) {
            pose.mulPose(Axis.XP.rotationDegrees(rand.nextFloat() * 360.0F));
            pose.mulPose(Axis.YP.rotationDegrees(rand.nextFloat() * 360.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(rand.nextFloat() * 360.0F));
            pose.mulPose(Axis.XP.rotationDegrees(rand.nextFloat() * 360.0F));
            pose.mulPose(Axis.YP.rotationDegrees(rand.nextFloat() * 360.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(rand.nextFloat() * 360.0F + age / 500.0F * 360.0F));
            float length = (rand.nextFloat() * 20.0F + 5.0F) / 30.0F * grow;
            float half = (rand.nextFloat() * 2.0F + 1.0F) / 30.0F * grow;
            Matrix4f m = pose.last().pose();
            float ax = -0.866F * half;
            float bx = 0.866F * half;
            float z1 = -0.5F * half;
            float z3 = half;
            // the fan apex, v1, v2, v3 as three triangles, each drawn both ways round so culling cannot hide it
            tri(vc, m, 0, 0, 0, ax, length, z1, bx, length, z1);
            tri(vc, m, 0, 0, 0, bx, length, z1, 0, length, z3);
            tri(vc, m, 0, 0, 0, 0, length, z3, ax, length, z1);
            tri(vc, m, 0, 0, 0, bx, length, z1, ax, length, z1);
            tri(vc, m, 0, 0, 0, 0, length, z3, bx, length, z1);
            tri(vc, m, 0, 0, 0, ax, length, z1, 0, length, z3);
        }
        pose.popPose();
    }

    private static void tri(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2) {
        vc.addVertex(m, x0, y0, z0).setColor(255, 255, 255, 255);
        vc.addVertex(m, x1, y1, z1).setColor(255, 0, 255, 0);
        vc.addVertex(m, x2, y2, z2).setColor(255, 0, 255, 0);
    }
}
