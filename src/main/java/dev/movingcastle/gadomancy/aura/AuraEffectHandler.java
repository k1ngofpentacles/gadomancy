package dev.movingcastle.gadomancy.aura;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import dev.movingcastle.gadomancy.aura.effect.AuraEffect;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Original {@code AuraEffectHandler.distributeEffects} (:19-92), installed as the pylon's {@link AuraEffectDispatch}. Called every tick
 * of a burning master; the effect bound to the aspect (data map {@code gadomancy:aura_effect}) fires when the master's tick count is a
 * multiple of its interval: the entity pass, the block picks, then the research unlock for every player in the effect box.
 */
public final class AuraEffectHandler implements AuraEffectDispatch {
    public static final AuraEffectHandler INSTANCE = new AuraEffectHandler();

    private AuraEffectHandler() {
    }

    /** The effect bound to an aspect, or null. */
    public static AuraEffect bound(Holder<IAspect> aspect) {
        return aspect.getData(GAuraEffects.BINDING);
    }

    @Override
    public void burn(ServerLevel level, BlockPos master, Holder<IAspect> aspect, Vec3 columnMiddle, int tick) {
        AuraEffect effect = bound(aspect);
        if (effect == null || tick % effect.timing().interval() != 0) {
            return;
        }
        fire(level, master, effect);
        // :37-46: every player in the box, whether or not the effect touched them
        AABB box = box(master, effect);
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && player.getBoundingBox().intersects(box)) {
                AuraResearch.tryUnlock(player, aspect);
            }
        }
    }

    /** The original's box: the master block (its coordinates +-0.5 around the block centre) grown by the range on every axis. */
    public static AABB box(BlockPos master, AuraEffect effect) {
        return new AABB(master).inflate(effect.timing().range());
    }

    /** One fire of an effect at a pylon (public for tests): pulse, entity pass (:71-92), block picks (:51-69). */
    public static void fire(ServerLevel level, BlockPos master, AuraEffect effect) {
        effect.pulse(level, master);
        if (effect.affectsEntities()) {
            List<Entity> entities = level.getEntities((Entity) null, box(master, effect), e -> e.isAlive() && effect.appliesTo(e));
            for (Entity e : entities) {
                effect.affectEntity(level, master, e);
            }
        }
        RandomSource random = level.random;
        int count = effect.blockCount(random);
        if (count <= 0) {
            return;
        }
        int r = (int) effect.timing().range();
        if (r < 1) {
            return; // a data-map entry with range below 1 has no block cube (nextInt needs a positive bound)
        }
        Set<BlockPos> picked = new HashSet<>();
        // a duplicate pick is drawn again (the original's count++); the guard only bounds a count above the cube's size
        for (int i = 0, tries = 0; i < count && tries < count * 8 + 64; tries++) {
            BlockPos block = master.offset(random.nextInt(r) - random.nextInt(r), random.nextInt(r) - random.nextInt(r),
                    random.nextInt(r) - random.nextInt(r));
            if (picked.add(block)) {
                i++;
                effect.affectBlock(level, master, block);
            }
        }
    }
}
