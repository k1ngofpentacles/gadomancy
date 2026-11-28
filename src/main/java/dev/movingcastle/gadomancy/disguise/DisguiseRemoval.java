package dev.movingcastle.gadomancy.disguise;

import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * G5-4: Purifying Fluid takes the disguise off (original {@code EventHandlerWorld.java:65-127}, Gadomancy 1.7.10, LGPL, credit Makeo and the
 * Gadomancy team; the host's {@code BathSaltsEvents} was read for the shape of the item-entity events, nothing copied).
 *
 * <p>A disguised item entity that joins a server level is tracked with a due time of 40 + nextInt(60) ticks later (2 to 5 seconds). Every 10 game
 * ticks, and only while something is tracked, each tracked entity is looked at: gone or no longer disguised, it is dropped from the table; still
 * in its pickup delay or not yet due, a few bubbles; due and lying in a Purifying Fluid <b>source</b> block, the component is removed from the item,
 * the disguise piece drops beside it (nothing for transparent) and the source block becomes air. A due item in no fluid stays tracked, so it works
 * when it later drifts or is thrown in (the original's table kept it too). Nothing runs for a level or a world with no disguised item entity.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class DisguiseRemoval {
    private static final int INTERVAL = 10;
    private static final int MIN_DELAY = 40;
    private static final int EXTRA_DELAY = 60;

    /** Per level, entity id to due game time. Empty almost always; the tick handler returns at once then. */
    private static final Map<ResourceKey<Level>, Map<UUID, Long>> TRACKED = new HashMap<>();

    private DisguiseRemoval() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item && Disguise.isDisguised(item.getItem())) {
            long due = level.getGameTime() + MIN_DELAY + level.getRandom().nextInt(EXTRA_DELAY);
            TRACKED.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(item.getUUID(), due);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Pre event) {
        if (TRACKED.isEmpty() || !(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % INTERVAL != 0) {
            return;
        }
        Map<UUID, Long> table = TRACKED.get(level.dimension());
        if (table == null) {
            return;
        }
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = table.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> tracked = it.next();
            Entity entity = level.getEntity(tracked.getKey());
            if (!(entity instanceof ItemEntity item) || !item.isAlive() || !Disguise.isDisguised(item.getItem())) {
                it.remove(); // gone, picked up, or already stripped (a reloaded chunk joins again and is tracked again)
                continue;
            }
            if (item.hasPickUpDelay() || now < tracked.getValue()) {
                level.sendParticles(ParticleTypes.BUBBLE, item.getX(), item.getY() + 0.2, item.getZ(), 3, 0.15, 0.1, 0.15, 0.02);
                continue;
            }
            BlockPos pos = item.blockPosition();
            BlockState state = level.getBlockState(pos);
            if (state.is(TTBlocks.PURIFYING_FLUID.get()) && state.getFluidState().isSource()) {
                strip(level, item, pos);
                it.remove();
            }
        }
        if (table.isEmpty()) {
            TRACKED.remove(level.dimension());
        }
    }

    /** The table holds entity ids of one world; a second world in the same JVM starts with none. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TRACKED.clear();
    }

    /** Takes the disguise off the item, drops its piece beside it (the original's random offset), and uses the source block up. */
    private static void strip(ServerLevel level, ItemEntity item, BlockPos pos) {
        ItemStack stack = item.getItem().copy();
        Disguise disguise = stack.remove(GDataComponents.DISGUISE.get());
        item.setItem(stack);
        if (disguise != null && !disguise.transparent()) {
            ItemEntity dropped = new ItemEntity(level, item.getX() + (level.random.nextFloat() - 0.5F) * 0.6, item.getY() + 0.1,
                    item.getZ() + (level.random.nextFloat() - 0.5F) * 0.6, disguise.piece().copy());
            dropped.setDefaultPickUpDelay();
            level.addFreshEntity(dropped);
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    /** For tests: how many item entities are tracked in a level. */
    public static int trackedIn(ServerLevel level) {
        Map<UUID, Long> table = TRACKED.get(level.dimension());
        return table == null ? 0 : table.size();
    }
}
