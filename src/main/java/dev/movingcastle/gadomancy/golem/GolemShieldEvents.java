package dev.movingcastle.gadomancy.golem;

import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.accessory.GolemAccessories;
import com.leclowndu93150.thaumaturge.api.golems.accessory.GolemAccessory;
import dev.movingcastle.gadomancy.Gadomancy;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Runic Golem Girdle's damage hook. The host accessory behaviour has no damage callback, so the shield listens to the incoming
 * damage event (the original's {@code LivingHurtEvent}, NORMAL priority: before armour, on the server, any amount above zero).
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class GolemShieldEvents {
    public static final ResourceLocation ACCESSORY_ID = Gadomancy.id("runic_golem_girdle");

    /** The accessory: group "other" (the host's {@code Group.NONE}, as its bowtie), no stat bonuses, our stateful shield. */
    public static final GolemAccessory RUNIC_GIRDLE = new GolemAccessory(ACCESSORY_ID, GolemAccessory.Group.NONE, 0, 1.0F, 1.0F, 1.0F, 0,
            false, Optional.of(RunicGolemShield.BEHAVIOR));

    private GolemShieldEvents() {
    }

    /** Called once from common setup: the host keeps accessories in a plain static map. */
    public static void registerAccessory() {
        if (GolemAccessories.get(ACCESSORY_ID) == null) {
            GolemAccessories.register(RUNIC_GIRDLE);
        }
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof IGolemAPI golem)) {
            return;
        }
        float amount = event.getAmount();
        if (amount > 0.0F) {
            event.setAmount(RunicGolemShield.absorb(golem, amount, event.getSource()));
        }
    }
}
