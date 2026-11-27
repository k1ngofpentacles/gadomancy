package dev.movingcastle.gadomancy.aura.effect;

import com.leclowndu93150.thaumaturge.api.taint.TaintApi;
import com.leclowndu93150.thaumaturge.config.ThaumaturgeCommonConfig;
import com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Original VITIUM (:183-224, range 14, both passes). Entities: 1 time in {@code poison_chance} a living entity without taint poison gets
 * it for {@code poison_ticks}. Blocks: {@code blocks} picks; unless taint is switched off (TC4 {@code Config.genTaint}, the host's
 * {@code wussMode}) fibres spread at the pick and 1 time in {@code biome_chance} its column turns to the taint biome.
 */
public record TaintEffect(Timing timing, int poisonChance, int poisonTicks, int blocks, int biomeChance) implements AuraEffect {
    public static final MapCodec<TaintEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(TaintEffect::timing),
            Codec.intRange(1, 100000).optionalFieldOf("poison_chance", 20).forGetter(TaintEffect::poisonChance),
            Codec.intRange(1, 1000000).optionalFieldOf("poison_ticks", 400).forGetter(TaintEffect::poisonTicks),
            Codec.intRange(0, 512).optionalFieldOf("blocks", 5).forGetter(TaintEffect::blocks),
            Codec.intRange(1, 100000).optionalFieldOf("biome_chance", 12).forGetter(TaintEffect::biomeChance)).apply(i, TaintEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.TAINT.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof LivingEntity;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        LivingEntity living = (LivingEntity) entity;
        if (level.random.nextInt(this.poisonChance) == 0 && !living.hasEffect(TTMobEffects.FLUX_TAINT)) {
            living.addEffect(new MobEffectInstance(TTMobEffects.FLUX_TAINT, this.poisonTicks, 0, true, true));
        }
    }

    @Override
    public int blockCount(RandomSource random) {
        return this.blocks;
    }

    @Override
    public void affectBlock(ServerLevel level, BlockPos origin, BlockPos block) {
        if (ThaumaturgeCommonConfig.WUSS_MODE.get()) {
            return;
        }
        TaintApi.spreadFibres(level, block, true);
        if (level.random.nextInt(this.biomeChance) == 0) {
            TaintBiomeManager.taintColumn(level, block);
        }
    }
}
