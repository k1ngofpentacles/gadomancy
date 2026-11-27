package dev.movingcastle.gadomancy.aura.effect;

import com.leclowndu93150.thaumaturge.api.entity.trait.MobTrait;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import com.leclowndu93150.thaumaturge.content.entity.champion.ChampionDataMaps;
import com.leclowndu93150.thaumaturge.content.entity.champion.ChampionHelper;
import com.leclowndu93150.thaumaturge.registry.TTMobTraits;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import dev.movingcastle.gadomancy.registry.GMobEffects;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;

/**
 * Original ELDRITCH, the alienis effect (:444-487, interval 20): a monster in range that is not a champion, has at least
 * {@code min_health} base health and is on the champion whitelist (the host's {@code champion_whitelist} data map, TC4
 * {@code championModWhitelist}) climbs the Eldritch effect 1 pass in {@code chance}: one level higher for {@code duration} ticks each
 * time, starting at amplifier 1; a mob already above amplifier {@code top} becomes a champion and loses the effect.
 */
public record EldritchLadderEffect(Timing timing, int chance, int duration, int top, double minHealth) implements AuraEffect {
    public static final MapCodec<EldritchLadderEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(EldritchLadderEffect::timing),
            Codec.intRange(1, 100000).optionalFieldOf("chance", 4).forGetter(EldritchLadderEffect::chance),
            Codec.intRange(1, 1000000).optionalFieldOf("duration", 1200).forGetter(EldritchLadderEffect::duration),
            Codec.intRange(0, 254).optionalFieldOf("top", 4).forGetter(EldritchLadderEffect::top),
            Codec.doubleRange(0.0, 1024.0).optionalFieldOf("min_health", 10.0).forGetter(EldritchLadderEffect::minHealth))
            .apply(i, EldritchLadderEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.ELDRITCH_LADDER.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof Monster mob && !MobTraits.isChampion(mob) && mob.getAttributeBaseValue(Attributes.MAX_HEALTH) >= this.minHealth
                && mob.getType().builtInRegistryHolder().getData(ChampionDataMaps.CHAMPION_WHITELIST) != null;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        if (level.random.nextInt(this.chance) != 0) {
            return;
        }
        Monster mob = (Monster) entity;
        MobEffectInstance effect = mob.getEffect(GMobEffects.ELDRITCH);
        if (effect != null && effect.getAmplifier() > this.top) {
            makeChampion(mob);
            mob.removeEffect(GMobEffects.ELDRITCH);
        } else {
            mob.addEffect(new MobEffectInstance(GMobEffects.ELDRITCH, this.duration, effect == null ? 1 : effect.getAmplifier() + 1));
        }
    }

    /**
     * TC4 {@code EntityUtils.makeChampion(mob, false)}. The host's {@code ChampionHelper.makeChampion} refuses a mob that has already had
     * its spawn roll (every naturally spawned monster has), so the trait is added here the way that method picks it.
     */
    public static void makeChampion(Monster mob) {
        List<Holder<MobTrait>> traits = ChampionHelper.championTraits();
        if (traits.isEmpty()) {
            return;
        }
        Holder<MobTrait> trait = mob instanceof Creeper ? TTMobTraits.BOLD : traits.get(mob.getRandom().nextInt(traits.size()));
        ChampionHelper.markRolled(mob);
        MobTraits.add(mob, trait);
    }
}
