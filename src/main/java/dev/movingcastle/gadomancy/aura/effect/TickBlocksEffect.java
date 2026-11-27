package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original HERBA (:399-414, interval 1, 180 picks) and ARBOR (:415-430, interval 3, 120 picks; unbound by default), both
 * {@code waterLocation} (:602-616). A picked block that ticks randomly gets an extra growth tick: in 1.7.10 a scheduled
 * {@code updateTick} 2 to 9 ticks later, the same method the random tick calls; here the block's random tick runs at once. A picked
 * block in the tag {@code #gadomancy:aura/crop_tiles} also has its block entity ticked {@code tile_ticks} times (the original's
 * ten {@code updateEntity} calls on Thaumic Tinkerer's infused crop; the tag names Thaumaturge Tinker's infused grain, optional).
 */
public record TickBlocksEffect(Timing timing, int blocks, int tileTicks) implements AuraEffect {
    public static final TagKey<Block> CROP_TILES = TagKey.create(Registries.BLOCK, Gadomancy.id("aura/crop_tiles"));
    public static final MapCodec<TickBlocksEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(TickBlocksEffect::timing),
            Codec.intRange(1, 512).fieldOf("blocks").forGetter(TickBlocksEffect::blocks),
            Codec.intRange(0, 100).optionalFieldOf("tile_ticks", 10).forGetter(TickBlocksEffect::tileTicks)).apply(i, TickBlocksEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.TICK_BLOCKS.get();
    }

    @Override
    public boolean affectsEntities() {
        return false;
    }

    @Override
    public int blockCount(RandomSource random) {
        return this.blocks;
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void affectBlock(ServerLevel level, BlockPos origin, BlockPos block) {
        if (!level.isLoaded(block)) {
            return;
        }
        BlockState state = level.getBlockState(block);
        if (state.isRandomlyTicking()) {
            state.randomTick(level, block, level.random);
        }
        if (this.tileTicks > 0 && state.is(CROP_TILES)) {
            for (int i = 0; i < this.tileTicks; i++) {
                BlockState now = level.getBlockState(block);
                BlockEntity tile = level.getBlockEntity(block);
                if (tile == null || !now.is(CROP_TILES)) {
                    return;
                }
                BlockEntityTicker ticker = now.getTicker(level, tile.getType());
                if (ticker == null) {
                    return;
                }
                ticker.tick(level, block, now, tile);
            }
        }
    }
}
