package dev.movingcastle.gadomancy.aura.effect;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Original COGNITIO (:346-371, interval 40): for a player in range, each primal aspect has 1 chance in {@code chance} to grant
 * {@code points} of that aspect ({@code ScanManager.checkAndSyncAspectKnowledge(player, a, 1)}: the host's aspect pool), and each such
 * grant has 1 chance in {@code warp_chance} to add one temporary warp first ({@code addWarpToPlayer(player, 1, true)}).
 */
public record InsightEffect(Timing timing, int chance, int warpChance, int points) implements AuraEffect {
    public static final MapCodec<InsightEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(InsightEffect::timing),
            Codec.intRange(1, 100000).optionalFieldOf("chance", 40).forGetter(InsightEffect::chance),
            Codec.intRange(1, 100000).optionalFieldOf("warp_chance", 20).forGetter(InsightEffect::warpChance),
            Codec.intRange(1, 1000).optionalFieldOf("points", 1).forGetter(InsightEffect::points)).apply(i, InsightEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.INSIGHT.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof ServerPlayer;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        ServerPlayer player = (ServerPlayer) entity;
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            if (level.random.nextInt(this.chance) == 0) {
                if (level.random.nextInt(this.warpChance) == 0) {
                    WarpHelper.addWarp(player, 1, WarpType.TEMPORARY);
                }
                Holder<IAspect> holder = Aspects.resolve(level, primal);
                if (holder != null) {
                    AspectPools.grant(player, holder, this.points);
                }
            }
        }
    }
}
