package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Original TEMPESTAS (:167-182): 1 fire in {@code chance} picks one block and a lightning bolt strikes the top of its column. TC4's
 * Weather aspect has no host counterpart; bound through the tag {@code #gadomancy:aura/lightning} (Thaumic Additions' ventus, optional).
 */
public record LightningEffect(Timing timing, int chance) implements AuraEffect {
    public static final MapCodec<LightningEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(LightningEffect::timing),
            Codec.intRange(1, 100000).optionalFieldOf("chance", 10).forGetter(LightningEffect::chance)).apply(i, LightningEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.LIGHTNING.get();
    }

    @Override
    public boolean affectsEntities() {
        return false;
    }

    @Override
    public int blockCount(RandomSource random) {
        return random.nextInt(this.chance) == 0 ? 1 : 0;
    }

    @Override
    public void affectBlock(ServerLevel level, BlockPos origin, BlockPos block) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            // 1.7.10 getTopSolidOrLiquidBlock: the first block from the top that blocks movement or is a liquid, leaves skipped
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, block.getX(), block.getZ());
            bolt.moveTo(block.getX() + 0.5, top, block.getZ() + 0.5);
            level.addFreshEntity(bolt);
        }
    }
}
