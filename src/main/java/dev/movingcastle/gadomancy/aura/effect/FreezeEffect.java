package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original GELUM (:225-270, interval 2, both passes). Entities: slowness at {@code amplifier}, {@code add} more ticks per pass up to
 * {@code cap}. Blocks: {@code min_blocks} to {@code min_blocks + extra_blocks - 1} picks; a still water source becomes ice.
 */
public record FreezeEffect(Timing timing, int amplifier, int add, int cap, int minBlocks, int extraBlocks) implements AuraEffect {
    public static final MapCodec<FreezeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(FreezeEffect::timing),
            Codec.intRange(0, 255).optionalFieldOf("amplifier", 1).forGetter(FreezeEffect::amplifier),
            Codec.intRange(1, 1000000).optionalFieldOf("add", 5).forGetter(FreezeEffect::add),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("cap", 3600).forGetter(FreezeEffect::cap),
            Codec.intRange(0, 512).optionalFieldOf("min_blocks", 10).forGetter(FreezeEffect::minBlocks),
            Codec.intRange(1, 512).optionalFieldOf("extra_blocks", 10).forGetter(FreezeEffect::extraBlocks)).apply(i, FreezeEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.FREEZE.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof LivingEntity;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        AuraUtil.addOrExtend((LivingEntity) entity, MobEffects.MOVEMENT_SLOWDOWN, this.cap, this.add, this.amplifier, true);
    }

    @Override
    public int blockCount(RandomSource random) {
        return random.nextInt(this.extraBlocks) + this.minBlocks;
    }

    @Override
    public void affectBlock(ServerLevel level, BlockPos origin, BlockPos block) {
        BlockState state = level.getBlockState(block);
        if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
            level.setBlockAndUpdate(block, Blocks.ICE.defaultBlockState());
        }
    }
}
