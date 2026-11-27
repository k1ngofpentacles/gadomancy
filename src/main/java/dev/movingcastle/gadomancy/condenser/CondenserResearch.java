package dev.movingcastle.gadomancy.condenser;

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
 * The Essentia Condenser entry's item trigger (original {@code ESSENTIA_COMPRESSOR}: hidden, revealed by holding a WATER aura core), the
 * same path as the packager's aer core ({@code packager/PackagerResearch}).
 */
public final class CondenserResearch {
    public static final ResourceLocation ENTRY = Gadomancy.id("essentia_condenser");
    public static final ResourceLocation AQUA_CORE_FLAG = Gadomancy.id("flag/aqua_core");

    private CondenserResearch() {
    }

    @EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> ResearchUnlockConditions.require(ENTRY, UnlockRequirement.completed(AQUA_CORE_FLAG),
                    Component.translatable("research.gadomancy.essentia_condenser.locked")));
        }
    }

    @EventBusSubscriber(modid = Gadomancy.MODID)
    public static final class Pickup {
        private Pickup() {
        }

        @SubscribeEvent
        public static void onPickup(ItemEntityPickupEvent.Post event) {
            if (event.getPlayer() instanceof ServerPlayer player && event.getOriginalStack().getItem() instanceof AuraCore
                    && AuraCore.type(event.getOriginalStack()) == AuraCore.Type.WATER) {
                grant(player);
            }
        }
    }

    public static void grant(ServerPlayer player) {
        ResearchManager.complete(player, AQUA_CORE_FLAG);
    }
}
