package dev.movingcastle.gadomancy.client;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GMobEffects;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The five effects' icons: the host's aspect image, drawn by reference and tinted in the effect's (the aspect's) colour, as the original
 * {@code PotionCustomTexture.renderInventoryEffect} drew the TC4 aspect image. No texture of ours.
 */
@EventBusSubscriber(modid = Gadomancy.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class EffectIcons {
    private EffectIcons() {
    }

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        icon(event, GMobEffects.MINING_LUCK, "desiderium");
        icon(event, GMobEffects.GOLEM_BUFF, "fabrico");
        icon(event, GMobEffects.ACHROMATIC, "vitreus");
        icon(event, GMobEffects.ELDRITCH, "alienis");
        icon(event, GMobEffects.VIS_AFFINITY, "praecantatio");
    }

    private static void icon(RegisterClientExtensionsEvent event, Holder<MobEffect> effect, String aspect) {
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/aspects/" + aspect + ".png");
        int color = effect.value().getColor();
        event.registerMobEffect(new IClientMobEffectExtensions() {
            private void draw(GuiGraphics graphics, int x, int y, float alpha) {
                graphics.setColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, alpha);
                graphics.blit(texture, x, y, 0.0F, 0.0F, 18, 18, 18, 18);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }

            @Override
            public boolean renderInventoryIcon(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen, GuiGraphics graphics, int x,
                                               int y, int blitOffset) {
                this.draw(graphics, x + 6, y + 7, 1.0F);
                return true;
            }

            @Override
            public boolean renderGuiIcon(MobEffectInstance instance, Gui gui, GuiGraphics graphics, int x, int y, float z, float alpha) {
                this.draw(graphics, x + 3, y + 3, alpha);
                return true;
            }
        }, effect.value());
    }
}
