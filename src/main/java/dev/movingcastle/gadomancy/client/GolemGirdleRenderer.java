package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.client.golems.GolemAccessoryAnchor;
import com.leclowndu93150.thaumaturge.api.client.golems.GolemAccessoryRenderContext;
import com.leclowndu93150.thaumaturge.api.client.golems.RegisterGolemAccessoryRenderersEvent;
import com.leclowndu93150.thaumaturge.client.golem.GolemMeshes;
import com.leclowndu93150.thaumaturge.client.model.mesh.TTMeshPart;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.golem.GolemShieldEvents;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * The Runic Golem Girdle as a golem wears it: registered the way the host registers its own accessories
 * ({@code TTGolemAccessoryRenderers}: a mesh drawn at the BODY anchor through the host's {@code GolemMeshes}).
 *
 * <p>The mesh ({@code tools/gen_g2_girdle.py}) has a strap and a buckle that take the host's fancy girdle texture by reference,
 * drawn here with a light cool tint, and a rune layer (parts named {@code sheen_*}) drawn additively at full brightness with a slow
 * pulse: the faint runic-blue sheen. The pulse is render-time arithmetic on the golem's age; nothing ticks.
 */
@EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GolemGirdleRenderer {
    private static final ResourceLocation MESH = Gadomancy.id("models/mesh/golem_accessory_runic_golem_girdle.ttmesh");
    private static final ResourceLocation MISSING = ResourceLocation.withDefaultNamespace("textures/block/white_wool.png");
    /** Multiplied over the host leather and gold: a touch cooler, still the host girdle's palette. */
    private static final int LEATHER_TINT = 0xFFDCE4FF;
    /** The rune layer's brightness swings between these over {@link #PULSE_TICKS}. */
    private static final float SHEEN_LOW = 0.55F;
    private static final float SHEEN_HIGH = 1.0F;
    private static final float PULSE_TICKS = 70.0F;

    private GolemGirdleRenderer() {
    }

    @SubscribeEvent
    public static void register(RegisterGolemAccessoryRenderersEvent event) {
        event.register(GolemShieldEvents.RUNIC_GIRDLE, GolemAccessoryAnchor.BODY, GolemGirdleRenderer::render);
    }

    private static void render(PoseStack pose, MultiBufferSource buffers, GolemAccessoryRenderContext context) {
        float wave = 0.5F + 0.5F * Mth.sin(context.ageInTicks() * Mth.TWO_PI / PULSE_TICKS);
        float sheen = Mth.lerp(wave, SHEEN_LOW, SHEEN_HIGH);
        int sheenColor = ARGB32.colorFromFloat(1.0F, sheen, sheen, sheen);
        for (TTMeshPart part : GolemMeshes.get(MESH).parts()) {
            ResourceLocation texture = GolemMeshes.texture(part, MISSING);
            if (part.name().startsWith("sheen")) {
                GolemMeshes.renderPart(part, pose.last(), buffers.getBuffer(RenderType.eyes(texture)), LightTexture.FULL_BRIGHT, sheenColor);
            } else {
                GolemMeshes.renderPart(part, pose.last(), buffers.getBuffer(RenderType.entityCutout(texture)), context.lightCoords(), LEATHER_TINT);
            }
        }
    }
}
