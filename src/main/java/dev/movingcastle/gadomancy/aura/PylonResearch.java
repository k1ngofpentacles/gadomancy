package dev.movingcastle.gadomancy.aura;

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
 * The Aura Pylon entry's item trigger (original {@code AURA_PYLON}: "hidden", revealed by obtaining a FIRE aura core). Picking up a fire core
 * raises a flag; the entry's unlock condition (registered on both sides) waits for it, besides its parents.
 */
public final class PylonResearch {
    public static final ResourceLocation ENTRY = Gadomancy.id("aura_pylon");
    public static final ResourceLocation FIRE_CORE_FLAG = Gadomancy.id("flag/fire_core");

    private PylonResearch() {
    }

    @EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> ResearchUnlockConditions.require(ENTRY, UnlockRequirement.completed(FIRE_CORE_FLAG),
                    Component.translatable("research.gadomancy.aura_pylon.locked")));
        }
    }

    @EventBusSubscriber(modid = Gadomancy.MODID)
    public static final class Pickup {
        private Pickup() {
        }

        @SubscribeEvent
        public static void onPickup(ItemEntityPickupEvent.Post event) {
            if (event.getPlayer() instanceof ServerPlayer player && event.getOriginalStack().getItem() instanceof AuraCore
                    && AuraCore.type(event.getOriginalStack()) == AuraCore.Type.FIRE) {
                grant(player);
            }
        }
    }

    /** Raises the flag (safe to repeat). */
    public static void grant(ServerPlayer player) {
        ResearchManager.complete(player, FIRE_CORE_FLAG);
    }
}
