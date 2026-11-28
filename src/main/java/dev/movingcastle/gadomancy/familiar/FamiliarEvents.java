package dev.movingcastle.gadomancy.familiar;

import dev.movingcastle.gadomancy.Gadomancy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import top.theillusivec4.curios.api.CuriosApi;

/** Familiar bookkeeping: the Curios slot validator, and the controllers dropped on logout, death and server stop ({@code EventHandlerNetwork.java:34-36}). */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class FamiliarEvents {
    private FamiliarEvents() {
    }

    /**
     * Registers {@link EtherealFamiliarItem#VALIDATOR} (common setup, both sides). The slot file {@code data/gadomancy/curios/slots/necklace.json}
     * lists it beside {@code curios:tag}, which is how the familiar fits the necklace slot without being in the {@code curios:necklace} tag.
     */
    public static void registerValidator() {
        CuriosApi.registerCurioPredicate(EtherealFamiliarItem.VALIDATOR, slot -> slot.stack().getItem() instanceof EtherealFamiliarItem);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FamiliarController.drop(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            FamiliarController.drop(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FamiliarController.clearAll();
    }
}
