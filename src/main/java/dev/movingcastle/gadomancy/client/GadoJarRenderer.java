package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.client.render.blockentity.EldritchPortalSurface;
import com.leclowndu93150.thaumaturge.client.render.blockentity.JarRenderer;
import com.leclowndu93150.thaumaturge.client.render.blockentity.MirrorRenderer;
import com.leclowndu93150.thaumaturge.content.essentia.EssentiaTransportHelper;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.jar.GadoJarBlock;
import dev.movingcastle.gadomancy.jar.GadoJarEntity;
import dev.movingcastle.gadomancy.jar.JarKind;
import dev.movingcastle.gadomancy.jar.JarOrientation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Renderer of this mod's four jar block entities.
 *
 * <p><b>Sticky jars</b> (original {@code RenderTileStickyJar.rotateJar}): the host jar's liquid, label, brace and lid extension drawn
 * turned onto the face the jar hangs from, by the same turn the blockstate gives the block model ({@link JarOrientation}). The host's
 * {@code JarRenderer.render} cannot be reused turned: it looks for a tube at {@code pos.above()} and takes the label side as a world
 * direction, so its public parts (liquid, label) are called here and the brace and lid extension are drawn by {@link #box}, with the
 * tube looked up at the jar's turned top.
 *
 * <p><b>Mirrored jar</b>, standing or sticky (original {@code RenderTileRemoteJar}): while empty, an essentia mirror's pane lies on the
 * jar's floor at 0.55 of its size; once the jar is linked to a network the pane opens onto the host's portal surface, as the host's
 * own mirrors do. With essentia inside, only the liquid. Host textures are used by reference, none is copied.
 */
public final class GadoJarRenderer implements BlockEntityRenderer<GadoJarEntity> {
    private static final ResourceLocation JAR_PARTS = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/entity/jarbrine.png");
    private static final ResourceLocation PANE = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/block/mirrorpane.png");
    private static final ResourceLocation PANE_OPEN = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/block/mirrorpanetrans.png");

    private static final int FULL_BRIGHT = 15728880;
    /** The original's mirror scale inside the jar (glScalef 0.55 on x and z). */
    private static final float PANE_SCALE = 0.55F;
    /** The original lifts the mirror 0.003 off the jar's floor. */
    private static final float MIRROR_LIFT = 0.003F;
    /** The pane 0.02 above the mirror's back (the original's and the host's offset); the portal surface just behind it. */
    private static final float PANE_Y = 0.02F;
    private static final float PORTAL_Y = PANE_Y - 0.002F;
    /** The host mirrors show their portal within 32 blocks. */
    private static final double PORTAL_RANGE_SQ = 1024.0;
    /** The opening of the host's pane texture, in pixels: row, first column, end column. */
    private static final int[][] OPENING = {
        {2, 5, 11}, {3, 5, 11}, {4, 4, 12}, {5, 3, 13}, {6, 3, 13}, {7, 3, 13}, {8, 3, 13}, {9, 3, 13}, {10, 3, 13}, {11, 4, 12}, {12, 5, 11}, {13, 5, 11}
    };

    // Texture rectangles (u0, v0, u1, v1) on the host's jar parts sheet, per box face: top, north, south, west, east.
    private static final float[][] BRACE_UV = {
        {0.59375F, 0.75F, 0.6875F, 0.9375F},
        {0.5F, 0.9375F, 0.59375F, 1.0F},
        {0.6875F, 0.9375F, 0.78125F, 1.0F},
        {0.59375F, 0.9375F, 0.6875F, 1.0F},
        {0.78125F, 0.9375F, 0.875F, 1.0F}
    };
    private static final float[][] LID_UV = {
        null,
        {0.0F, 0.84375F, 0.0625F, 0.90625F},
        {0.125F, 0.84375F, 0.1875F, 0.90625F},
        {0.0625F, 0.84375F, 0.125F, 0.90625F},
        {0.1875F, 0.84375F, 0.25F, 0.90625F}
    };

    private final JarRenderer host;

    public GadoJarRenderer(BlockEntityRendererProvider.Context context) {
        this.host = new JarRenderer(context);
    }

    @Override
    public void render(GadoJarEntity jar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = jar.getBlockState();
        Direction hungFrom = state.hasProperty(GadoJarBlock.FACING) ? state.getValue(GadoJarBlock.FACING) : Direction.DOWN;
        boolean mirror = jar.kind() == JarKind.MIRRORED && jar.amount() <= 0;
        if (hungFrom == Direction.DOWN) {
            // A standing jar is the host's jar: its own renderer is right as it is.
            if (mirror) {
                this.mirror(jar, pose, buffers, light);
            }
            this.host.render(jar, partialTick, pose, buffers, light, overlay);
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-JarOrientation.Y_DEG[hungFrom.ordinal()]));
        pose.mulPose(Axis.XP.rotationDegrees(-JarOrientation.X_DEG[hungFrom.ordinal()]));
        pose.translate(-0.5F, -0.5F, -0.5F);
        if (mirror) {
            this.mirror(jar, pose, buffers, light);
        }
        this.contents(jar, hungFrom, pose, buffers, light);
        pose.popPose();
    }

    /** The host jar's parts in the jar's own frame (base down, lid up); the pose is already turned. */
    private void contents(GadoJarEntity jar, Direction hungFrom, PoseStack pose, MultiBufferSource buffers, int light) {
        Level level = jar.getLevel();
        if (level == null) {
            return;
        }
        RegistryAccess registry = level.registryAccess();
        if (jar.amount() > 0 && jar.aspectKey() != null) {
            Holder<IAspect> aspect = EssentiaTransportHelper.resolve(registry, jar.aspectKey());
            if (aspect != null) {
                int color = 0xFF000000 | aspect.value().color() & 0xFFFFFF;
                JarRenderer.submitFluid(jar.amount(), jar.capacity(), color, FULL_BRIGHT, JarRenderer.ANIMATED_GLOW_MATERIAL.sprite(), pose, buffers);
            }
        }
        if (jar.aspectFilterKey() != null) {
            Holder<IAspect> filter = EssentiaTransportHelper.resolve(registry, jar.aspectFilterKey());
            if (filter != null) {
                // The stored label side is a world direction; the label is drawn in the jar's frame.
                Direction side = JarOrientation.toLocal(jar.facing(), hungFrom);
                if (side.getAxis() == Direction.Axis.Y) {
                    side = Direction.NORTH;
                }
                JarRenderer.submitFilterLabel(side, filter.value().texture(), 0xFF000000 | filter.value().color() & 0xFFFFFF,
                        jar.getBlockPos(), pose, buffers, light);
            }
        }
        if (jar.isBlocked()) {
            float min = 0.30605623F, max = 0.69394374F;
            box(buffers.getBuffer(RenderType.entityCutout(JAR_PARTS)), pose.last(), min, 0.746875F, min, max, 0.878125F, max, BRACE_UV, light);
        }
        Direction top = jar.top();
        if (EssentiaFlowHandler.conduit(level, jar.getBlockPos().relative(top), top.getOpposite()) != null) {
            box(buffers.getBuffer(RenderType.entityCutout(JAR_PARTS)), pose.last(), 0.375F, 0.875F, 0.375F, 0.625F, 1.0F, 0.625F, LID_UV, light);
        }
    }

    /** The mirror pane on the floor of an empty mirrored jar; a linked jar's pane is open onto the portal surface. */
    private void mirror(GadoJarEntity jar, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean open = false;
        if (jar.networkId() != null) {
            var player = Minecraft.getInstance().player;
            open = player != null && player.distanceToSqr(Vec3.atCenterOf(jar.getBlockPos())) < PORTAL_RANGE_SQ;
        }
        mirror(pose, buffers, light, open, open);
    }

    /**
     * The essentia mirror lying on the jar's floor in the jar's own frame: the host's frame model (a 1/16 slab, by reference), its pane,
     * and behind an open pane the portal surface. Also drawn by the item renderer.
     */
    static void mirror(PoseStack pose, MultiBufferSource buffers, int light, boolean open, boolean portal) {
        pose.pushPose();
        pose.translate(0.5F, MIRROR_LIFT, 0.5F);
        pose.scale(PANE_SCALE, 1.0F, PANE_SCALE);
        pose.pushPose();
        pose.translate(0.0F, 0.03125F, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
        pose.translate(-0.5F, -0.5F, -0.5F);
        BakedModel frame = Minecraft.getInstance().getModelManager().getModel(MirrorRenderer.FRAME_ESSENTIA_MODEL_ID);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, frame, 1.0F, 1.0F, 1.0F, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
        pose.popPose();
        if (portal) {
            EldritchPortalSurface.draw(pose, buffers, (last, buffer) -> {
                for (int[] row : OPENING) {
                    float z0 = row[0] / 16.0F - 0.5F, z1 = z0 + 0.0625F;
                    float x0 = row[1] / 16.0F - 0.5F, x1 = row[2] / 16.0F - 0.5F;
                    EldritchPortalSurface.quad(last, buffer, x0, PORTAL_Y, z0, x0, PORTAL_Y, z1, x1, PORTAL_Y, z1, x1, PORTAL_Y, z0);
                }
            });
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(open ? PANE_OPEN : PANE));
        PoseStack.Pose last = pose.last();
        vertex(buffer, last, -0.5F, PANE_Y, -0.5F, 0.0F, 0.0F, light, 0, 1, 0);
        vertex(buffer, last, -0.5F, PANE_Y, 0.5F, 0.0F, 1.0F, light, 0, 1, 0);
        vertex(buffer, last, 0.5F, PANE_Y, 0.5F, 1.0F, 1.0F, light, 0, 1, 0);
        vertex(buffer, last, 0.5F, PANE_Y, -0.5F, 1.0F, 0.0F, light, 0, 1, 0);
        pose.popPose();
    }

    /** A box with a top and four sides (no bottom); {@code uv} holds one rectangle per face (top, north, south, west, east), null = no face. */
    private static void box(VertexConsumer buffer, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1,
            float[][] uv, int light) {
        float[] t = uv[0];
        if (t != null) {
            vertex(buffer, pose, x0, y1, z0, t[0], t[1], light, 0, 1, 0);
            vertex(buffer, pose, x0, y1, z1, t[0], t[3], light, 0, 1, 0);
            vertex(buffer, pose, x1, y1, z1, t[2], t[3], light, 0, 1, 0);
            vertex(buffer, pose, x1, y1, z0, t[2], t[1], light, 0, 1, 0);
        }
        side(buffer, pose, x0, z0, x1, z0, y0, y1, uv[1], light, 0, -1);
        side(buffer, pose, x1, z1, x0, z1, y0, y1, uv[2], light, 0, 1);
        side(buffer, pose, x0, z1, x0, z0, y0, y1, uv[3], light, -1, 0);
        side(buffer, pose, x1, z0, x1, z1, y0, y1, uv[4], light, 1, 0);
    }

    /** One upright face from (xa, za) to (xb, zb), seen from outside with (xa, za) on the right. */
    private static void side(VertexConsumer buffer, PoseStack.Pose pose, float xa, float za, float xb, float zb, float y0, float y1,
            float[] r, int light, int nx, int nz) {
        if (r == null) {
            return;
        }
        vertex(buffer, pose, xa, y0, za, r[0], r[3], light, nx, 0, nz);
        vertex(buffer, pose, xa, y1, za, r[0], r[1], light, nx, 0, nz);
        vertex(buffer, pose, xb, y1, zb, r[2], r[1], light, nx, 0, nz);
        vertex(buffer, pose, xb, y0, zb, r[2], r[3], light, nx, 0, nz);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light,
            int nx, int ny, int nz) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
