package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.TTIds;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.client.render.TTRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.movingcastle.gadomancy.familiar.EtherealFamiliarItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * The look of the Ethereal Familiar's wisp, shared by the worn orbit ({@link FamiliarRenderer}) and the item icon
 * ({@link FamiliarItemRenderer}). Adapted from Gadomancy 1.7.10's {@code ItemRenderFamiliar.renderEntityWispFor} (LGPL, Makeo and the
 * Gadomancy team): a glow quad in the aspect's colour (half-extent 1.0) with a white halo (half-extent 0.4 + sin((age + pt) / 10) x 0.1),
 * both on frame {@code age % 16}. The sprite is Thaumaturge's wisp frames (by reference, as its {@code WispRenderer} draws them).
 */
public final class FamiliarFx {
    private static final ResourceLocation NODES = TTIds.rl("textures/misc/auranodes.png");
    private static final int NODE_GRID = 32;
    private static final int NODE_FRAME_START = 800;
    private static final int FRAMES = 16;

    /** The original's glow half-extent ({@code f10 = 1.0}, {@code ItemRenderFamiliar.java:140}). */
    public static final float AURA_HALF = 1.0F;
    /** The original's halo half-extent base and bob ({@code 0.4 + sin((age + pt) / 10) x 0.1}, {@code :218-219}). */
    public static final float HALO_HALF = 0.4F;
    public static final float HALO_BOB = 0.1F;
    /** The halo is drawn smaller than the original: the host sprite is brighter than the original halo texture (review 2026-11-28). */
    public static final float HALO_SHARE = 0.75F;

    private FamiliarFx() {
    }

    public static RenderType type() {
        return TTRenderTypes.fxAdditiveAlphaTest(NODES);
    }

    /** The familiar's aspect colour as 0xRRGGBB (white when it has none or the aspect is not registered). */
    public static int color(ItemStack stack) {
        var key = EtherealFamiliarItem.aspect(stack);
        var level = Minecraft.getInstance().level;
        if (key == null || level == null) {
            return 0xFFFFFF;
        }
        var holder = Aspects.resolve(level, key);
        return holder == null ? 0xFFFFFF : holder.value().color() & 0xFFFFFF;
    }

    /**
     * Draws the glow and the halo as two quads in the pose's XY plane, centred on the origin, at {@code scale} times the original's size.
     * {@code age} is the original's tick counter (frame = age % 16) and {@code pt} the partial tick.
     */
    public static void drawWisp(PoseStack pose, MultiBufferSource buffers, int color, int age, float pt, float scale) {
        int frame = NODE_FRAME_START + Math.floorMod(age, FRAMES);
        RenderType type = type();
        quad(buffers, pose, type, frame, AURA_HALF * scale, color, 1.0F);
        float halo = HALO_HALF + (float) Math.sin((age + pt) / 10.0F) * HALO_BOB;
        quad(buffers, pose, type, frame, halo * scale * HALO_SHARE, 0xFFFFFF, 1.0F);
    }

    private static void quad(MultiBufferSource buffers, PoseStack pose, RenderType type, int frame, float half, int color, float alpha) {
        float texFrame = 1.0F / NODE_GRID;
        float u0 = (frame % NODE_GRID) * texFrame;
        float v0 = (frame / NODE_GRID) * texFrame;
        float u1 = u0 + texFrame;
        float v1 = v0 + texFrame;
        int tint = ARGB32.colorFromFloat(alpha, ARGB32.red(color) / 255.0F, ARGB32.green(color) / 255.0F, ARGB32.blue(color) / 255.0F);
        VertexConsumer buffer = buffers.getBuffer(type);
        Matrix4f mat = pose.last().pose();
        int light = LightTexture.FULL_BRIGHT;
        buffer.addVertex(mat, -half, -half, 0.0F).setUv(u1, v1).setColor(tint).setLight(light);
        buffer.addVertex(mat, -half, half, 0.0F).setUv(u1, v0).setColor(tint).setLight(light);
        buffer.addVertex(mat, half, half, 0.0F).setUv(u0, v0).setColor(tint).setLight(light);
        buffer.addVertex(mat, half, -half, 0.0F).setUv(u0, v1).setColor(tint).setLight(light);
    }
}
