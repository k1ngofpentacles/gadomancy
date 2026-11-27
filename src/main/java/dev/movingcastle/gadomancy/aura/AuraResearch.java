package dev.movingcastle.gadomancy.aura;

import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.ResearchUnlockConditions;
import com.leclowndu93150.thaumaturge.api.research.UnlockRequirement;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import dev.movingcastle.gadomancy.Gadomancy;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * Original {@code AuraResearchManager.tryUnlockAuraEffect} (:19-34): a player in range of a burning pylon who has completed Aura Effects
 * and has discovered the aspect learns {@code GADOMANCY.AURA.<tag>} and reads the notice. Here the key is a hidden research entry
 * {@code gadomancy:aura/<aspect>} (another mod's aspect: {@code gadomancy:aura/<namespace>/<aspect>}); a binding with no entry still
 * sets the key and shows the notice.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class AuraResearch {
    public static final ResourceLocation AURA_EFFECTS = Gadomancy.id("aura_effects");
    private static final String PREFIX = "aura/";
    private static final Set<ResourceLocation> GATED = ConcurrentHashMap.newKeySet();

    private AuraResearch() {
    }

    public static ResourceLocation keyOf(Holder<IAspect> aspect) {
        ResourceLocation id = AspectPools.idOf(aspect);
        return Gadomancy.id(PREFIX + (id.getNamespace().equals("thaumaturge") ? "" : id.getNamespace() + "/") + id.getPath());
    }

    public static void tryUnlock(ServerPlayer player, Holder<IAspect> aspect) {
        var research = PlayerResearchAccess.of(player);
        if (!research.hasCompleted(AURA_EFFECTS)) {
            return;
        }
        ResourceLocation key = keyOf(aspect);
        if (research.hasCompleted(key) || !AspectPools.isDiscovered(player, aspect)) {
            return;
        }
        if (ResearchManager.complete(player, key)) {
            player.sendSystemMessage(Component.translatable("gadomancy.aura.research.unlock", AspectComponents.name(aspect))
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    /**
     * Each effect entry stays invisible until it is completed by {@link #tryUnlock} (the original's entries were bare keys with no place
     * in the book until learnt). Runs on both sides once the research entries are known.
     */
    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        event.getRegistryAccess().registry(IResearchEntry.REGISTRY_KEY).ifPresent(entries -> {
            for (ResourceLocation id : entries.keySet()) {
                if (id.getNamespace().equals(Gadomancy.MODID) && id.getPath().startsWith(PREFIX) && GATED.add(id)) {
                    ResearchUnlockConditions.require(id, UnlockRequirement.completed(id), null);
                }
            }
        });
    }
}
