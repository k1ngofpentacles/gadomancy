package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Original IGNIS (:431-443): every living entity in range that is not immune to fire burns for {@code seconds} ({@code setFire(10)}). */
public record IgniteEffect(Timing timing, int seconds) implements AuraEffect {
    public static final MapCodec<IgniteEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(IgniteEffect::timing),
            Codec.intRange(1, 3600).optionalFieldOf("seconds", 10).forGetter(IgniteEffect::seconds)).apply(i, IgniteEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.IGNITE.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof LivingEntity;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        if (!entity.fireImmune()) {
            entity.igniteForSeconds(this.seconds);
        }
    }
}
