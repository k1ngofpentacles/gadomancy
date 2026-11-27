package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.effect.instance.BoltInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.claw.InfusionClawEntity;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * The Infusion Claw (original {@code RenderTileInfusionClaw}, LGPL): four side plates, four plates circling under a turning top plate,
 * the wand hanging tip down from it. At rest the plates drift and the ring turns slowly, as the original's did. A run (block event 0,
 * {@link InfusionClawEntity#getClientStartTick()}) plays the original's sequence: the side plates shake faster and faster for 50 ticks,
 * four zaps jump from the sides to the middle as the ring spins up, and at about tick 250 an orb leaves the wand's tip and sinks into
 * the block below, where the click lands at tick 290.
 *
 * <p>The original advanced its state by the time between frames, so its speed depended on the frame rate and a claw out of sight
 * stood still. Here every pose is a function of the game time and the run's start tick: the same run-up and run-down curves
 * ({@code 1.1 ^ state}), summed once per tick into two tables at class load. Nothing ticks; the zaps and their sound fire from the
 * renderer, once per run, as the original's did (a claw out of sight makes none).
 *
 * <p>The host has no primal orb: the orb is our own drawing (vanilla's ray render type, the six primal colours in turn).
 */
public final class ClawRenderer implements BlockEntityRenderer<InfusionClawEntity> {
    /** 0-3 the ring, 4 the top, 5 a side, 6 a side with redstone into it ({@code tools/gen_g3_claw_book.py}). */
    public static final List<ModelResourceLocation> PARTS = java.util.stream.IntStream.range(0, 7)
            .mapToObj(i -> ModelResourceLocation.standalone(Gadomancy.id("block/infusion_claw/part" + i))).toList();

    private static final int TABLE = 480;
    /** Extra side-plate phase and extra ring angle a run has added by tick n, over the rest motion. */
    private static final float[] SIDE_EXTRA = new float[TABLE + 1];
    private static final float[] RING_EXTRA = new float[TABLE + 1];
    private static final int ZAP_TICK;
    private static final int ORB_TICK;
    /** Rest turn of the ring: the original added 0.001 pi per plate per frame-tick, four plates a frame. */
    private static final double RING_REST = 0.004 * Math.PI;
    /** The ring's height wave is sin(angle / 1.4): both repeat after 14 pi. */
    private static final double RING_PERIOD_TICKS = 14.0 * Math.PI / RING_REST;

    private static final int[] PRIMALS = {0xFFFF7E, 0x56C000, 0xFF5A01, 0x3CD4FC, 0xD5D4EC, 0x404040};
    private static final int BOLT_COLOR = 0x9AA4FF;
    private static final float BOLT_WIDTH = 0.08F;
    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0) / 2.0);

    static {
        float side = 1.0F;   // animationStates[8]
        float ring = 0.0F;   // animationStates[9]
        int zap = 0;
        int orb = 0;
        double sideSum = 0.0;
        double ringSum = 0.0;
        for (int t = 0; t <= TABLE; t++) {
            SIDE_EXTRA[t] = (float) sideSum;
            RING_EXTRA[t] = (float) ringSum;
            sideSum += Math.pow(1.1, Math.abs(side)) - 1.0;
            ringSum += (Math.min(50.0, Math.pow(1.1, Math.abs(ring))) - 1.0) * RING_REST;
            if (side > 0.0F) {
                side += 1.0F;
                if (side > 50.0F) {
                    side = -side;
                    ring = 1.0F;
                    zap = t + 1;
                }
            } else if (side < 0.0F) {
                side = Math.min(0.0F, side + 0.5F);
            }
            if (ring > 0.0F) {
                ring += 0.5F;
                if (ring > 100.0F) {
                    ring = -ring;
                    orb = t + 1;
                }
            } else if (ring < 0.0F) {
                ring = Math.min(0.0F, ring + 0.5F);
            }
        }
        ZAP_TICK = zap;
        ORB_TICK = orb;
    }

    /** The start tick of the run whose zaps have been shown, per claw (client only). */
    private static final Map<InfusionClawEntity, Long> ZAPPED = new WeakHashMap<>();

    private final RandomSource random = RandomSource.create();

    public ClawRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(InfusionClawEntity claw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = claw.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = claw.getBlockPos();
        long now = level.getGameTime();
        double ticks = now + (double) partialTick;
        long start = claw.getClientStartTick();
        float run = start < 0L ? -1.0F : (float) (now - start) + partialTick;
        float sideExtra = extra(SIDE_EXTRA, run);
        float ringExtra = extra(RING_EXTRA, run);
        long seed = Mth.getSeed(pos);
        BlockState state = claw.getBlockState();

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);

        // the four side plates (original renderSides): each drifts up/down and sideways on its own slow sine, the run winds both up
        for (int i = 0; i < 4; i++) {
            Direction dir = Direction.from3DDataValue(i + 2);
            float up = drift(seed, i, ticks, sideExtra);
            float across = drift(seed, i + 4, ticks, sideExtra);
            int dx = dir.getStepX();
            int dz = dir.getStepZ();
            boolean powered = level.getSignal(pos.relative(dir), dir) > 0;
            pose.pushPose();
            pose.translate(-dz * across + 0.453125F * dx, up, -dx * across + 0.453125F * dz);
            pose.mulPose(new Quaternionf().rotationAxis(Mth.HALF_PI, -dz, 0.0F, dx));
            this.part(powered ? 6 : 5, state, pose, buffers, light, overlay);
            pose.popPose();
        }

        // the ring (original renderCircle)
        double base = ticks % RING_PERIOD_TICKS * RING_REST + ringExtra;
        for (int i = 0; i < 4; i++) {
            double angle = base + i * 0.5 * Math.PI;
            float sin = (float) Math.sin(angle);
            float cos = (float) Math.cos(angle);
            pose.pushPose();
            pose.translate(0.25F * sin, (float) (0.0625 * Math.sin(angle / 1.4) + 0.0625) - 0.27F, 0.25F * cos);
            pose.mulPose(new Quaternionf().rotationAxis(Mth.PI / 4.0F, cos, 0.0F, -sin));
            this.part(i, state, pose, buffers, light, overlay);
            pose.popPose();
        }

        // the top plate and the wand turn together (original renderWand: ticks / 60 radians)
        pose.mulPose(Axis.YP.rotation((float) (ticks / 60.0 % (Math.PI * 2.0))));
        pose.pushPose();
        pose.translate(0.0F, 0.453125F, 0.0F);
        this.part(4, state, pose, buffers, light, overlay);
        pose.popPose();
        ItemStack wand = claw.getWand();
        boolean staff = false;
        if (!wand.isEmpty()) {
            staff = WandVisHelper.getParts(wand).rod().staff();
            float bob = (float) Math.sin(ticks / 30.0) * 0.04F + 0.04F;
            pose.pushPose();
            // tip down, half size, its lower end where the orb appears (0.65 for a wand, 0.25 for a staff)
            pose.translate(0.0F, (staff ? WAND_Y - 0.25F : WAND_Y) - bob, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.scale(0.5F, 0.5F, 0.5F);
            Minecraft.getInstance().getItemRenderer().renderStatic(wand, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose,
                    buffers, level, (int) seed);
            pose.popPose();
        }
        pose.popPose();

        if (run >= 0.0F) {
            if (run >= ZAP_TICK && run < ZAP_TICK + 10 && !Long.valueOf(start).equals(ZAPPED.get(claw))) {
                ZAPPED.put(claw, start);
                zaps(level, pos);
            }
            if (!wand.isEmpty() && run >= ORB_TICK) {
                // original renderPrimalOrb: from 0.75 - (0.5 staff, 0.1 wand) down 1/70 a tick, gone half a block under the claw
                float y = 0.75F - (staff ? 0.5F : 0.1F) - (run - ORB_TICK) / 70.0F;
                if (y >= -0.5F) {
                    this.orb(pose, buffers, y, (float) (ticks % 24000.0));
                }
            }
        }
    }

    /** The block-space height above the block's middle of a hanging wand's lower end. */
    private static final float WAND_Y = 0.15F;

    private static float extra(float[] table, float run) {
        if (run < 0.0F) {
            return 0.0F;
        }
        if (run >= TABLE) {
            return table[TABLE];
        }
        int i = (int) run;
        return Mth.lerp(run - i, table[i], table[i + 1]);
    }

    /** Original getNextMoveOffset: a sixteenth of a block times sin(phase / 30); the phase gains about one a tick at rest. */
    private static float drift(long seed, int id, double ticks, float extra) {
        float a = (seed >>> id * 7 & 127L) / 127.0F;
        float b = (seed >>> id * 5 + 9 & 127L) / 127.0F;
        double rate = 0.8 + 0.4 * a;
        return (float) (0.0625 * Math.sin((ticks * rate + extra * rate) / 30.0 + b * Math.PI * 2.0));
    }

    private void part(int num, BlockState state, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(-0.5F, -0.5F, -0.5F);
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(PARTS.get(num));
        ModelBlockRenderer renderer = mc.getBlockRenderer().getModelRenderer();
        for (RenderType type : model.getRenderTypes(state, this.random, ModelData.EMPTY)) {
            renderer.renderModel(pose.last(), buffers.getBuffer(RenderTypeHelper.getEntityRenderType(type, false)), state, model,
                    1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, type);
        }
        pose.popPose();
    }

    /** Original createSideZap: from the middle of each side face (y 0.6) to a point 0.2 out from the middle (y 0.2), four quiet zaps. */
    private static void zaps(Level level, BlockPos pos) {
        for (int i = 2; i < 6; i++) {
            Direction dir = Direction.from3DDataValue(i);
            Vec3 from = new Vec3(pos.getX() + 0.5 + 0.5 * dir.getStepX(), pos.getY() + 0.6, pos.getZ() + 0.5 + 0.5 * dir.getStepZ());
            Vec3 to = new Vec3(pos.getX() + 0.5 + 0.2 * dir.getStepX(), pos.getY() + 0.2, pos.getZ() + 0.5 + 0.2 * dir.getStepZ());
            BeamManager.addBolt(new BoltInstance(from, to, BOLT_COLOR, BOLT_WIDTH, null));
            level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), TTSounds.ZAP.get(), SoundSource.BLOCKS, 0.1F,
                    1.0F + level.random.nextFloat() * 0.2F, false);
        }
    }

    /** Our own orb: a burst of thin rays that turns slowly, its colour passing through the six primals. */
    private void orb(PoseStack pose, MultiBufferSource buffers, float y, float ticks) {
        float turn = ticks / 200.0F;
        float phase = ticks / 10.0F;
        int from = PRIMALS[(int) phase % PRIMALS.length];
        int to = PRIMALS[((int) phase + 1) % PRIMALS.length];
        int rgb = FastColor.ARGB32.lerp(phase - (int) phase, 0xFF000000 | from, 0xFF000000 | to) & 0xFFFFFF;
        int inner = 0xFF000000 | brighten(rgb);
        int outer = rgb;   // alpha 0
        VertexConsumer buffer = buffers.getBuffer(RenderType.dragonRays());
        RandomSource r = RandomSource.create(245L);
        pose.pushPose();
        pose.translate(0.5F, y, 0.5F);
        pose.scale(0.35F, 0.35F, 0.35F);
        for (int i = 0; i < 24; i++) {
            pose.mulPose(Axis.XP.rotationDegrees(r.nextFloat() * 360.0F));
            pose.mulPose(Axis.YP.rotationDegrees(r.nextFloat() * 360.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(r.nextFloat() * 360.0F + turn * 90.0F));
            float length = 0.35F + r.nextFloat() * 0.35F;
            float width = 0.06F + r.nextFloat() * 0.08F;
            Matrix4f mat = pose.last().pose();
            float bx = HALF_SQRT_3 * width;
            float bz = 0.5F * width;
            tri(buffer, mat, inner, outer, -bx, length, -bz, bx, length, -bz);
            tri(buffer, mat, inner, outer, bx, length, -bz, 0.0F, length, width);
            tri(buffer, mat, inner, outer, 0.0F, length, width, -bx, length, -bz);
        }
        pose.popPose();
    }

    private static void tri(VertexConsumer buffer, Matrix4f mat, int inner, int outer, float x1, float y1, float z1, float x2, float y2,
            float z2) {
        buffer.addVertex(mat, 0.0F, 0.0F, 0.0F).setColor(inner);
        buffer.addVertex(mat, x1, y1, z1).setColor(outer);
        buffer.addVertex(mat, x2, y2, z2).setColor(outer);
    }

    private static int brighten(int rgb) {
        int r = Math.min(255, (rgb >> 16 & 255) / 2 + 128);
        int g = Math.min(255, (rgb >> 8 & 255) / 2 + 128);
        int b = Math.min(255, (rgb & 255) / 2 + 128);
        return r << 16 | g << 8 | b;
    }
}
