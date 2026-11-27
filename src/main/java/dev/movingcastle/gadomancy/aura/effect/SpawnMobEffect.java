package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** Original SOUL (spiritus), BESTIA and LIMUS (unbound by default): a block-only effect that spawns mobs; see {@link MobSpawner}. */
public record SpawnMobEffect(Timing timing, MobSpawner spawner) implements AuraEffect {
    public static final MapCodec<SpawnMobEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(SpawnMobEffect::timing),
            MobSpawner.CODEC.forGetter(SpawnMobEffect::spawner)).apply(i, SpawnMobEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.SPAWN_MOB.get();
    }

    @Override
    public boolean affectsEntities() {
        return false;
    }

    @Override
    public int blockCount(RandomSource random) {
        return this.spawner.blockCount(random);
    }

    @Override
    public void affectBlock(ServerLevel level, BlockPos origin, BlockPos block) {
        this.spawner.spawn(level, block);
    }
}
