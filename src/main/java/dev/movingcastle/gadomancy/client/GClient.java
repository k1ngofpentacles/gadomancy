package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.item.AuraCore;
import dev.movingcastle.gadomancy.registry.GEntities;
import dev.movingcastle.gadomancy.registry.GItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Client-only registration. */
@EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GClient {
    private GClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GEntities.AURA_CORE.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(GEntities.PYLON_CRYSTAL.get(), PylonCrystalRenderer::new);
    }

    /** The core layer takes its aspect's colour (original: getColorFromItemStack pass 0); the border stays untinted. */
    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            var type = AuraCore.type(stack);
            if (tint != 0 || type.isBlank()) {
                return 0xFFFFFFFF;
            }
            var level = Minecraft.getInstance().level;
            if (level != null) {
                var holder = Aspects.resolve(level, type.primal());
                if (holder != null) {
                    return 0xFF000000 | holder.value().color();
                }
            }
            return type.fallbackColor();
        }, GItems.AURA_CORE.get());
        // The Runic Golem Girdle is the host's fancy belt texture tinted toward the runic shield's blue (art rule: same item type, tint).
        event.register((stack, tint) -> RUNIC_BLUE, GItems.RUNIC_GOLEM_GIRDLE.get());
    }

    private static final int RUNIC_BLUE = 0xFF8FB4FF;

    /** Selects the blank model (animated blank core art) from the item model's overrides. */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(GItems.AURA_CORE.get(), Gadomancy.id("blank"),
                (stack, level, entity, seed) -> AuraCore.type(stack).isBlank() ? 1.0F : 0.0F));
    }
}
