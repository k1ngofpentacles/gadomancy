package dev.movingcastle.gadomancy.client;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.familiar.EtherealFamiliarItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * The Ethereal Familiar's tooltip (original {@code ItemEtherealFamiliar.java:62-77}): the aspect and each augment with its level in
 * Roman numerals while Shift is held, else the "hold Shift" line (only when there is something to show).
 */
@EventBusSubscriber(modid = Gadomancy.MODID, value = Dist.CLIENT)
public final class FamiliarTooltip {
    private FamiliarTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof EtherealFamiliarItem)) {
            return;
        }
        var lines = EtherealFamiliarItem.detailLines(event.getItemStack());
        if (Screen.hasShiftDown()) {
            event.getToolTip().addAll(lines);
        } else if (!lines.isEmpty()) {
            event.getToolTip().add(Component.translatable("gadomancy.lore.hasAdditionalLore").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }
}
