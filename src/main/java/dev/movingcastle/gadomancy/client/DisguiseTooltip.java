package dev.movingcastle.gadomancy.client;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.disguise.Disguise;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * G5-4: the Armour Disguise tooltip line (original {@code EventHandlerWorld.java:281-301}: green, "Disguised as %s" with the disguise's name stripped
 * of its formatting, or "Transparent"). Lang keys {@code gadomancy.lore.disguise.item} / {@code .none} (the original's, LANG:196-197).
 */
@EventBusSubscriber(modid = Gadomancy.MODID, value = Dist.CLIENT)
public final class DisguiseTooltip {
    private DisguiseTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Disguise disguise = Disguise.of(event.getItemStack());
        if (disguise == null) {
            return;
        }
        Component line = disguise.transparent()
                ? Component.translatable("gadomancy.lore.disguise.none")
                : Component.translatable("gadomancy.lore.disguise.item", ChatFormatting.stripFormatting(disguise.piece().getHoverName().getString()));
        event.getToolTip().add(line.copy().withStyle(ChatFormatting.GREEN));
    }
}
