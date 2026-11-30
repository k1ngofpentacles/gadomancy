package dev.movingcastle.gadomancy.registry;

import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Rarity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;

/**
 * The original's "Sacred" rarity (gold name; {@code EnumHelper.addRarity("Sacred", GOLD, "Sacred")}), added to {@link Rarity} through
 * {@code META-INF/enumextensions.json} (entry {@code GADOMANCY_SACRED}). Used by the Aura Core, Aura Pylon, Essentia Condenser,
 * Book of Knowledge and Ethereal Familiar items (GP4, user 2026-11-30).
 */
public final class GRarity {
    public static final EnumProxy<Rarity> SACRED = new EnumProxy<>(Rarity.class, -1, "gadomancy:sacred",
            (UnaryOperator<Style>) style -> style.withColor(ChatFormatting.GOLD));

    private GRarity() {
    }
}
