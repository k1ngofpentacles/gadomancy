package dev.movingcastle.gadomancy.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Element of Darkness (original {@code ItemElement} meta 0, {@code EntityItemElement}): every 16 ticks, held or lying on the ground, it
 * blinds every living thing within 8 blocks for 5 seconds (the holder included). The dropped item never despawns (the original reset
 * its age when it came near its lifespan). The dropped item's lightning is a client effect (the chief's).
 */
public final class ElementOfDarknessItem extends Item {
    public static final int RANGE = 8;
    public static final int BLIND_TICKS = 100;

    public ElementOfDarknessItem(Properties properties) {
        super(properties);
    }

    /** Original {@code onUpdate}: world time & 15 == 0, around the holder. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level instanceof ServerLevel server && (server.getGameTime() & 15L) == 0L) {
            blind(server, holder.getX(), holder.getY(), holder.getZ());
        }
    }

    /** Original {@code EntityItemElement.onUpdate}: age & 15 == 0 on the server, and no despawn. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity.level() instanceof ServerLevel server && (entity.tickCount & 15) == 0) {
            blind(server, entity.getX(), entity.getY(), entity.getZ());
        }
        if (entity.level().isClientSide() && entity.level().random.nextInt(4) == 0) {
            // original EntityItemElement: a short bolt 1 tick in 4 (the chief's effect)
            dev.movingcastle.gadomancy.client.CondenserFx.elementSpark(entity.level(), entity.getX(), entity.getY(), entity.getZ());
        }
        if (entity.lifespan != Short.MAX_VALUE) {
            entity.setUnlimitedLifetime();
            entity.lifespan = Short.MAX_VALUE;
        }
        return false;
    }

    /** Original {@code doElementServerEffects}: the box +-0.5 around the point grown by 8; blindness 100 ticks, amplifier 0, ambient. */
    public static void blind(ServerLevel level, double x, double y, double z) {
        AABB box = new AABB(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z + 0.5).inflate(RANGE);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box, e -> !e.isRemoved())) {
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, true, true));
        }
    }
}
