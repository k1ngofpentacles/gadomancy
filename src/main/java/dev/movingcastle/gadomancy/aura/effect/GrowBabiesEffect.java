package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;

/** Original VICTUS (:109-124): a baby animal in range grows up, 1 time in {@code chance} per pass. */
public record GrowBabiesEffect(Timing timing, int chance) implements AuraEffect {
    public static final MapCodec<GrowBabiesEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(GrowBabiesEffect::timing),
            Codec.intRange(1, 100000).optionalFieldOf("chance", 20).forGetter(GrowBabiesEffect::chance)).apply(i, GrowBabiesEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.GROW_BABIES.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof AgeableMob ageable && ageable.getAge() < 0;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        if (level.random.nextInt(this.chance) == 0) {
            ((AgeableMob) entity).setAge(0);
        }
    }
}
