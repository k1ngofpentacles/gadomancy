package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Original EXAMINIS, the undead aspect (:271-315, interval 4, range 10, both passes). Entities: every undead in range gets each listed
 * buff ({@code add} more ticks up to {@code cap}, not ambient). Blocks: the spawner's roll (a Brainy Zombie, 1 in 60, with its spawn check).
 */
public record UndeadEffect(Timing timing, List<Buff> buffs, int add, int cap, MobSpawner spawner) implements AuraEffect {
    public record Buff(Holder<MobEffect> effect, int amplifier) {
        public static final Codec<Buff> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(Buff::effect),
                Codec.intRange(0, 255).optionalFieldOf("amplifier", 0).forGetter(Buff::amplifier)).apply(i, Buff::new));
    }

    public static final MapCodec<UndeadEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(UndeadEffect::timing),
            Buff.CODEC.listOf().fieldOf("buffs").forGetter(UndeadEffect::buffs),
            Codec.intRange(1, 1000000).optionalFieldOf("add", 30).forGetter(UndeadEffect::add),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("cap", 3600).forGetter(UndeadEffect::cap),
            MobSpawner.CODEC.forGetter(UndeadEffect::spawner)).apply(i, UndeadEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.UNDEAD.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof LivingEntity && entity.getType().is(EntityTypeTags.UNDEAD);
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        for (Buff buff : this.buffs) {
            AuraUtil.addOrExtend((LivingEntity) entity, buff.effect, this.cap, this.add, buff.amplifier, false);
        }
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
