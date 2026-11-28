package dev.movingcastle.gadomancy.familiar;

import com.leclowndu93150.thaumaturge.api.research.ResearchUnlockConditions;
import com.leclowndu93150.thaumaturge.api.research.UnlockRequirement;
import dev.movingcastle.gadomancy.Gadomancy;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The original's {@code IfAnyParentResearchItem} rule (Gadomancy 1.7.10, LGPL): Arc Amplification and Sensitivity Boost stay hidden until any
 * ONE of the four element entries (Lightning, Flash Burn, Venom, Enervation) is researched. The host's research data has only "all parents", so
 * the rule is registered through the host's {@link ResearchUnlockConditions} (a requirement on the entry id, tested on both sides) while the
 * entry's data parents stay the base entry (and void metal for damage). Registered once at common setup.
 */
public final class FamiliarResearch {
    public static final List<ResourceLocation> ELEMENT_ENTRIES = List.of(
            Gadomancy.id("familiar_shock"), Gadomancy.id("familiar_fire"), Gadomancy.id("familiar_poison"), Gadomancy.id("familiar_weakness"));
    public static final List<ResourceLocation> NEEDS_ANY_ELEMENT = List.of(Gadomancy.id("familiar_damage"), Gadomancy.id("familiar_range"));

    private FamiliarResearch() {
    }

    public static void register() {
        UnlockRequirement anyElement = (player, research) -> ELEMENT_ENTRIES.stream().anyMatch(research::hasCompleted);
        Component message = Component.translatable("message.gadomancy.familiar_any_element");
        for (ResourceLocation entry : NEEDS_ANY_ELEMENT) {
            ResearchUnlockConditions.require(entry, anyElement, message);
        }
    }
}
