package dev.movingcastle.gadomancy.book;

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
 * The Book of Knowledge entry's item trigger (original {@code KNOWLEDGE_BOOK}: hidden, revealed by holding an ORDER aura core), the same
 * path as the Arcane Packager's air core ({@code packager/PackagerResearch}).
 */
public final class BookResearch {
    public static final ResourceLocation ENTRY = Gadomancy.id("knowledge_book");
    public static final ResourceLocation ORDER_CORE_FLAG = Gadomancy.id("flag/order_core");

    private BookResearch() {
    }

    @EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> ResearchUnlockConditions.require(ENTRY, UnlockRequirement.completed(ORDER_CORE_FLAG),
                    Component.translatable("research.gadomancy.knowledge_book.locked")));
        }
    }

    @EventBusSubscriber(modid = Gadomancy.MODID)
    public static final class Pickup {
        private Pickup() {
        }

        @SubscribeEvent
        public static void onPickup(ItemEntityPickupEvent.Post event) {
            if (event.getPlayer() instanceof ServerPlayer player && event.getOriginalStack().getItem() instanceof AuraCore
                    && AuraCore.type(event.getOriginalStack()) == AuraCore.Type.ORDER) {
                grant(player);
            }
        }
    }

    public static void grant(ServerPlayer player) {
        ResearchManager.complete(player, ORDER_CORE_FLAG);
    }
}
