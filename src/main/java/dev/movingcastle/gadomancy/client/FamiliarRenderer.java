package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.effect.LateWorldRenderQueue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * The worn Ethereal Familiar: its wisp circles every rendered wearer (original {@code FamiliarHandlerClient.playerRenderEvent} and
 * {@code PartialEntityFamiliar.tick}, LGPL, Makeo and the Gadomancy team). Purely client side: the orbit is a function of the client's
 * time, so nothing is sent from the server.
 *
 * <p>Orbit: theta = 2 pi t / 160, offset (cos theta, sin(2 theta) / 2, sin theta) in world axes, around the wearer's eye position + 0.5
 * (the original's posY was the eye, +0.5 in {@code playerRenderEvent}) + 0.45 (the sprite's offset). The wisp is queued on the host's
 * late world render queue and billboarded, as the host's own wisp is.
 */
public final class FamiliarRenderer implements ICurioRenderer {
    /** The original's {@code CRICLE_TIME_TICKS} and {@code RADIUS}. */
    public static final double CIRCLE_TICKS = 160.0;
    public static final double RADIUS = 1.0;
    /** The original's {@code diffY} (+0.5) and sprite ({@code f12 = y + 0.45}) offsets above the wearer's eye. */
    public static final double LIFT = 0.5 + 0.45;
    /** Tuned against the original shots (2026-11-28): the host sprite fills less of its frame than the original wisp.png, so measured against the original strip (notes g5-2-look-notes.md) this comes out at the original size. */
    public static final float WORN_SCALE = 1.0F;

    /** True while the level is being drawn: the Curios layer also runs for the inventory screen's player preview, which must not queue a world draw. */
    private static boolean inLevelRender;

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slotContext, PoseStack pose,
            RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount, float pt,
            float ageInTicks, float netHeadYaw, float headPitch) {
        var level = Minecraft.getInstance().level;
        if (!inLevelRender || level == null) {
            return;
        }
        LivingEntity wearer = slotContext.entity();
        Vec3 origin = orbit(wearer, level.getGameTime() + pt, pt).add(0.0, LIFT, 0.0);
        int color = FamiliarFx.color(stack);
        int age = (int) level.getGameTime();
        LateWorldRenderQueue.enqueue(origin, (latePose, lateBuffers) -> {
            latePose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            FamiliarFx.drawWisp(latePose, lateBuffers, color, age, pt, WORN_SCALE);
        });
    }

    /**
     * The familiar's orbit position (original {@code PartialEntityFamiliar}: owner position + (cos, sin(2 theta) / 2, sin) x radius, where the
     * original's owner position was the eye). {@code t} is the client time in ticks (game time + partial tick); the wisp is drawn {@link #LIFT}
     * above this, the bolt starts 1.22 above it. One function for both, so the bolt leaves from where the wisp is.
     */
    public static Vec3 orbit(LivingEntity wearer, double t, float pt) {
        double theta = 2.0 * Math.PI * t / CIRCLE_TICKS;
        return wearer.getPosition(pt).add(RADIUS * Math.cos(theta), wearer.getEyeHeight() + Math.sin(2.0 * theta) / 2.0, RADIUS * Math.sin(theta));
    }

    /** Marks the span in which entities are drawn, so only world renders queue a wisp. */
    @EventBusSubscriber(modid = dev.movingcastle.gadomancy.Gadomancy.MODID, value = Dist.CLIENT)
    public static final class Stage {
        private Stage() {
        }

        @SubscribeEvent
        public static void onStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
                inLevelRender = true;
            } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                inLevelRender = false;
            }
        }
    }
}
