package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Original {@code AuraEffects.PotionDistributionEffect} (:692-724): every living entity in range gets {@code add} more ticks of the
 * effect up to a total of {@code cap}. {@code players_only} is the vitreus override (:595-600).
 */
public record PotionAuraEffect(Timing timing, Holder<MobEffect> effect, int amplifier, int add, int cap, boolean ambient,
                               boolean playersOnly) implements AuraEffect {
    public static final MapCodec<PotionAuraEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(PotionAuraEffect::timing),
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(PotionAuraEffect::effect),
            Codec.intRange(0, 255).optionalFieldOf("amplifier", 0).forGetter(PotionAuraEffect::amplifier),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("add").forGetter(PotionAuraEffect::add),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("cap").forGetter(PotionAuraEffect::cap),
            Codec.BOOL.optionalFieldOf("ambient", true).forGetter(PotionAuraEffect::ambient),
            Codec.BOOL.optionalFieldOf("players_only", false).forGetter(PotionAuraEffect::playersOnly)).apply(i, PotionAuraEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.POTION.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return this.playersOnly ? entity instanceof Player : entity instanceof LivingEntity;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        AuraUtil.addOrExtend((LivingEntity) entity, this.effect, this.cap, this.add, this.amplifier, this.ambient);
    }
}
