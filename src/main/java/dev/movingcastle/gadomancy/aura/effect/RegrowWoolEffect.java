package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Sheep;

/** Original PANNUS (:125-143, interval 10): a sheared sheep in range regrows its wool, 1 time in {@code chance} per pass. Unbound by default. */
public record RegrowWoolEffect(Timing timing, int chance) implements AuraEffect {
    public static final MapCodec<RegrowWoolEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(RegrowWoolEffect::timing),
            Codec.intRange(1, 100000).optionalFieldOf("chance", 10).forGetter(RegrowWoolEffect::chance)).apply(i, RegrowWoolEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.REGROW_WOOL.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof Sheep sheep && sheep.isSheared();
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        if (level.random.nextInt(this.chance) == 0) {
            ((Sheep) entity).setSheared(false);
        }
    }
}
