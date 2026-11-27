package dev.movingcastle.gadomancy.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.network.AchromaticPayload;
import dev.movingcastle.gadomancy.registry.GMobEffects;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * The Achromatic look (original {@code RenderEventHandler.renderEntityPre} :179-188): an achromatic player's model is drawn at 15%
 * opacity ({@code glColor4f(1, 1, 1, 0.15F)} with blending). Here the player is rendered through a buffer that scales every vertex's
 * alpha by 0.15; the player model's own render type is already a blending one.
 */
@EventBusSubscriber(modid = Gadomancy.MODID, value = Dist.CLIENT)
public final class AchromaticClient {
    private static final float ALPHA = 0.15F;
    private static final IntSet ACHROMATIC = new IntOpenHashSet();
    private static boolean rendering;

    private AchromaticClient() {
    }

    public static void handle(AchromaticPayload payload) {
        Minecraft.getInstance().execute(() -> {
            if (payload.on()) {
                ACHROMATIC.add(payload.entityId());
            } else {
                ACHROMATIC.remove(payload.entityId());
            }
        });
    }

    public static boolean isAchromatic(Player player) {
        return player == Minecraft.getInstance().player ? player.hasEffect(GMobEffects.ACHROMATIC) : ACHROMATIC.contains(player.getId());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACHROMATIC.clear();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (rendering || !(event.getEntity() instanceof Player player) || !isAchromatic(player)) {
            return;
        }
        event.setCanceled(true);
        MultiBufferSource source = event.getMultiBufferSource();
        MultiBufferSource faded = type -> new Faded(source.getBuffer(type));
        LivingEntity entity = event.getEntity();
        float partial = event.getPartialTick();
        rendering = true;
        try {
            ((LivingEntityRenderer) event.getRenderer()).render(entity, Mth.lerp(partial, entity.yRotO, entity.getYRot()), partial,
                    event.getPoseStack(), faded, event.getPackedLight());
        } finally {
            rendering = false;
        }
    }

    /** Passes every vertex through with its alpha scaled. */
    private record Faded(VertexConsumer inner) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.inner.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.inner.setColor(red, green, blue, (int) (alpha * ALPHA));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.inner.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.inner.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.inner.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.inner.setNormal(x, y, z);
            return this;
        }
    }
}
