package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Original LUX (:144-166, interval 4, range 64) with {@code EventHandlerEntity.registeredLuxPylons} (:32-48) and the 16-tick clear
 * ({@code EventHandlerWorld.java:187-197}): while any entity is inside the effect box on a fire, the pylon is lit, and a monster spawn
 * check within {@code range} of a lit pylon fails. The list is emptied every 16 server ticks, so a pylon that stops burning stops
 * denying within 16 ticks. The original runs its entity pass over every entity in the box only to add the pylon; here the box is asked
 * for one entity.
 */
public record DenySpawnsEffect(Timing timing) implements AuraEffect {
    public static final MapCodec<DenySpawnsEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(DenySpawnsEffect::timing)).apply(i, DenySpawnsEffect::new));

    /**
     * User decision G1-3-Q2 (2026-11-27): a lit pylon only denies spawns in its own dimension. Original behaviour: bare coordinates
     * ({@code List<ChunkCoordinates>}), so a pylon also denies spawns at the same coordinates of every other dimension.
     */
    public static final boolean PER_DIMENSION = true;

    private record Lit(GlobalPos pos, double rangeSqr) {
    }

    private static final List<Lit> LIT = new ArrayList<>();
    private static int serverTick;

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.DENY_MONSTER_SPAWNS.get();
    }

    @Override
    public boolean affectsEntities() {
        return false;
    }

    @Override
    public void pulse(ServerLevel level, BlockPos origin) {
        GlobalPos here = GlobalPos.of(level.dimension(), origin);
        for (Lit lit : LIT) {
            if (lit.pos.equals(here)) {
                return;
            }
        }
        List<Entity> found = new ArrayList<>(1);
        level.getEntities(EntityTypeTest.forClass(Entity.class), new AABB(origin).inflate(this.timing.range()), Entity::isAlive, found, 1);
        if (!found.isEmpty()) {
            LIT.add(new Lit(here, this.timing.range() * this.timing.range()));
        }
    }

    /** True when a lit pylon covers the point (for tests). */
    public static boolean denies(ServerLevel level, double x, double y, double z) {
        for (Lit lit : LIT) {
            BlockPos p = lit.pos.pos();
            if ((!PER_DIMENSION || lit.pos.dimension() == level.dimension())
                    && (x - p.getX()) * (x - p.getX()) + (y - p.getY()) * (y - p.getY()) + (z - p.getZ()) * (z - p.getZ()) <= lit.rangeSqr) {
                return true;
            }
        }
        return false;
    }

    @EventBusSubscriber(modid = Gadomancy.MODID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
            if (LIT.isEmpty() || event.getEntity().getType().getCategory() != MobCategory.MONSTER
                    || !(event.getLevel().getLevel() instanceof ServerLevel level)) {
                return;
            }
            if (denies(level, event.getX(), event.getY(), event.getZ())) {
                event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if ((++serverTick & 15) == 0 && !LIT.isEmpty()) {
                LIT.clear();
            }
        }
    }
}
