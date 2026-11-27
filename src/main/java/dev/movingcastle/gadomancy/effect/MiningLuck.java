package dev.movingcastle.gadomancy.effect;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GMobEffects;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Original {@code PotionMiningLuck} through {@code EventHandlerRedirect.onGetEnchantmentLevel} (:77-118): when the fortune or looting
 * level of the stack a player holds in the main hand is asked for, a holder of the effect gets (amplifier + 1) more. As the original,
 * the stack is matched by identity against players' held items, so an empty hand gains nothing. Costs nothing while no player has
 * the effect.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class MiningLuck {
    private static final Set<ServerPlayer> HOLDERS = Collections.newSetFromMap(new WeakHashMap<>());

    private MiningLuck() {
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffectInstance() != null
                && event.getEffectInstance().is(GMobEffects.MINING_LUCK)) {
            HOLDERS.add(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasEffect(GMobEffects.MINING_LUCK)) {
            HOLDERS.add(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HOLDERS.remove(player);
        }
    }

    @SubscribeEvent
    public static void onLevel(GetEnchantmentLevelEvent event) {
        if (HOLDERS.isEmpty()) {
            return;
        }
        Holder<Enchantment> target = event.getTargetEnchant();
        if (target == null || event.getStack().isEmpty() || !(target.is(Enchantments.FORTUNE) || target.is(Enchantments.LOOTING))) {
            return;
        }
        for (Iterator<ServerPlayer> it = HOLDERS.iterator(); it.hasNext();) {
            ServerPlayer player = it.next();
            MobEffectInstance luck = player.getEffect(GMobEffects.MINING_LUCK);
            if (luck == null || player.isRemoved()) {
                it.remove();
                continue;
            }
            if (player.getMainHandItem() == event.getStack()) {
                ItemEnchantments.Mutable levels = event.getEnchantments();
                levels.set(target, levels.getLevel(target) + luck.getAmplifier() + 1);
                return;
            }
        }
    }
}
