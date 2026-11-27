package dev.movingcastle.gadomancy.packager;

import com.leclowndu93150.thaumaturge.api.research.ResearchUnlockConditions;
import com.leclowndu93150.thaumaturge.api.research.UnlockRequirement;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.item.AuraCore;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * The Arcane Packager entry's item trigger (original {@code ARCANE_PACKAGER}: hidden, revealed by holding an AIR aura core), the same path
 * as the Aura Pylon's fire core ({@code aura/PylonResearch}): picking up an aer core raises a flag the entry's unlock condition waits for.
 */
public final class PackagerResearch {
    public static final ResourceLocation ENTRY = Gadomancy.id("arcane_packager");
    public static final ResourceLocation AER_CORE_FLAG = Gadomancy.id("flag/aer_core");

    private PackagerResearch() {
    }

    @EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> ResearchUnlockConditions.require(ENTRY, UnlockRequirement.completed(AER_CORE_FLAG),
                    Component.translatable("research.gadomancy.arcane_packager.locked")));
        }
    }

    @EventBusSubscriber(modid = Gadomancy.MODID)
    public static final class Pickup {
        private Pickup() {
        }

        @SubscribeEvent
        public static void onPickup(ItemEntityPickupEvent.Post event) {
            if (event.getPlayer() instanceof ServerPlayer player && event.getOriginalStack().getItem() instanceof AuraCore
                    && AuraCore.type(event.getOriginalStack()) == AuraCore.Type.AIR) {
                grant(player);
            }
        }
    }

    public static void grant(ServerPlayer player) {
        ResearchManager.complete(player, AER_CORE_FLAG);
    }
}
