package dev.movingcastle.gadomancy.claw;

import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import net.minecraft.world.item.ItemStack;

/**
 * The Infusion Claw's instability for a wand: the original's {@code TileInfusionClaw.addInstability} formula verbatim, on the host's wand
 * parts. Original term -> host: {@code getMaxVis} = {@link WandParts#maxCentivis()} (both are rod capacity x 100, in centivis),
 * {@code isStaff} = the rod's {@code staff()}, {@code getBaseCostModifier} = the cap's {@code baseCostModifier()}, the void cap and the
 * primal staff rod = the host's registered ones. A wooden-rod iron-cap wand gives 14.
 */
public final class ClawInstability {
    private ClawInstability() {
    }

    public static int of(ItemStack wand) {
        WandParts parts = WandVisHelper.getParts(wand);
        int maxVis = parts.maxCentivis();
        int instability = 23;
        instability += maxVis < 100 ? 3 : -2;
        instability = (int) ((double) instability - Math.floor((double) ((float) (maxVis > 300 ? 300 : maxVis) / 300.0F * 10.0F)));
        instability -= parts.rod().staff() ? 6 : -1;
        instability = (int) ((double) instability + Math.floor(((double) parts.cap().baseCostModifier() - 0.4) * 3.0));
        instability -= parts.cap() == TTWandParts.CAP_VOID.get() ? 3 : 0;
        instability -= parts.rod() == TTWandParts.STAFF_PRIMAL.get() ? 6 : 0;
        return instability;
    }
}
