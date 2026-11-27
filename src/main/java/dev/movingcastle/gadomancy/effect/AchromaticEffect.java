package dev.movingcastle.gadomancy.effect;

import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.network.AchromaticPayload;
import dev.movingcastle.gadomancy.registry.GMobEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Original {@code PotionAchromatic} (:29-60): every tick, each projectile in the box from 4 below to 3 above the holder's position (the
 * original's uneven box) is moved along its own motion by twice its distance to the holder, so it skips past. The see-through look is
 * client side ({@code client/AchromaticClient}); other players learn who is achromatic from {@link AchromaticPayload} (original
 * {@code DataAchromatic}).
 */
public class AchromaticEffect extends PlainEffect {
    public AchromaticEffect(int color) {
        super(color);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) {
            return true;
        }
        AABB box = new AABB(entity.getX() - 4.0, entity.getY() - 4.0, entity.getZ() - 4.0, entity.getX() + 3.0, entity.getY() + 3.0, entity.getZ() + 3.0);
        for (Projectile p : entity.level().getEntitiesOfClass(Projectile.class, box)) {
            Vec3 motion = p.getDeltaMovement();
            if (motion.lengthSqr() < 1.0E-12) {
                continue;
            }
            Vec3 skip = motion.normalize().scale(p.position().distanceTo(entity.position()) * 2.0);
            p.setPos(p.getX() + skip.x, p.getY() + skip.y, p.getZ() + skip.z);
        }
        return true;
    }

    @EventBusSubscriber(modid = Gadomancy.MODID)
    public static final class Sync {
        private Sync() {
        }

        private static void send(LivingEntity entity, boolean on) {
            if (entity instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayersTrackingEntity(player, new AchromaticPayload(player.getId(), on));
            }
        }

        @SubscribeEvent
        public static void onAdded(MobEffectEvent.Added event) {
            if (event.getEffectInstance() != null && event.getEffectInstance().is(GMobEffects.ACHROMATIC) && event.getOldEffectInstance() == null) {
                send(event.getEntity(), true);
            }
        }

        @SubscribeEvent
        public static void onRemoved(MobEffectEvent.Remove event) {
            if (event.getEffect().is(GMobEffects.ACHROMATIC)) {
                send(event.getEntity(), false);
            }
        }

        @SubscribeEvent
        public static void onExpired(MobEffectEvent.Expired event) {
            if (event.getEffectInstance() != null && event.getEffectInstance().is(GMobEffects.ACHROMATIC)) {
                send(event.getEntity(), false);
            }
        }

        @SubscribeEvent
        public static void onStartTracking(PlayerEvent.StartTracking event) {
            if (event.getTarget() instanceof Player target && target.hasEffect(GMobEffects.ACHROMATIC)
                    && event.getEntity() instanceof ServerPlayer watcher) {
                PacketDistributor.sendToPlayer(watcher, new AchromaticPayload(target.getId(), true));
            }
        }
    }
}
