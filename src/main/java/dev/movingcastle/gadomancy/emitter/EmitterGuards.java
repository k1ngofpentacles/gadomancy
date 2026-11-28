package dev.movingcastle.gadomancy.emitter;

import dev.movingcastle.gadomancy.Gadomancy;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import dev.movingcastle.gadomancy.mixin.ExplosionAccessor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * What an active Enervation Field Emitter stops inside its zone (original {@code EventHandlerWorld} and {@code EventHandlerEntity}). Players,
 * fire, fluids and a player's own block breaking are untouched: the original has no code for them. The creepers' fuses are reset by the
 * emitter's own ticker ({@link EnervationEmitterEntity#tick}). Every handler starts with {@link EmitterZones#any}, so a level with no
 * emitter costs one map lookup.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class EmitterGuards {
    private EmitterGuards() {
    }

    /**
     * Explosions keep their damage, knockback and fire but break no blocks (original {@code EventHandlerWorld.on(Start)}, high priority): an
     * explosion that would break blocks is cancelled and run again at the same place with the same source, damage source and calculator, radius and
     * fire flag, with no block interaction. The test is the box of the entity that caused it, or, with no source entity, the centre (not either).
     * The second explosion keeps its blocks, so this handler lets it through (no loop). Explosions that only trigger blocks (wind charges) break none
     * and are left alone.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onExplosionStart(ExplosionEvent.Start event) {
        Level level = event.getLevel();
        if (!EmitterZones.any(level)) {
            return;
        }
        Explosion explosion = event.getExplosion();
        if (explosion.getBlockInteraction() != Explosion.BlockInteraction.DESTROY
                && explosion.getBlockInteraction() != Explosion.BlockInteraction.DESTROY_WITH_DECAY) {
            return;
        }
        Entity source = explosion.getDirectSourceEntity();
        if (source != null ? !EmitterZones.protects(source) : !EmitterZones.contains(level, explosion.center())) {
            return;
        }
        event.setCanceled(true);
        ExplosionAccessor access = (ExplosionAccessor) explosion;
        net.minecraft.world.phys.Vec3 c = explosion.center();
        level.explode(source, access.gadomancy$damageSource(), access.gadomancy$damageCalculator(), c.x, c.y, c.z, explosion.radius(),
                access.gadomancy$fire(), Level.ExplosionInteraction.NONE, explosion.getSmallExplosionParticles(), explosion.getLargeExplosionParticles(),
                explosion.getExplosionSound());
    }

    /** Endermen and every other non-player, non-boss entity cannot teleport as an ender does (original {@code EnderTeleportEvent}). */
    @SubscribeEvent
    public static void onEnderTeleport(EntityTeleportEvent.EnderEntity event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player || entity.getType().is(Tags.EntityTypes.BOSSES)) {
            return;
        }
        if (EmitterZones.protects(entity)) {
            event.setCanceled(true);
        }
    }

    /** Mob griefing is off for any non-player entity inside a zone (original: the game rule answered false while a living entity was updating there). */
    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (event.canGrief() && !(entity instanceof Player) && EmitterZones.protects(entity)) {
            event.setCanGrief(false);
        }
    }
}
