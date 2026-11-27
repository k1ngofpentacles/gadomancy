package dev.movingcastle.gadomancy.aura.effect;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import dev.movingcastle.gadomancy.registry.GMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Original FABRICO (:372-398): golems in range get Golem Buff, {@code add} more ticks per pass up to {@code cap}, not ambient. The
 * original's block pass filled Automagy's golem workbench (50 picks with Automagy, else none): Automagy has no host counterpart, so
 * there is no block pass.
 */
public record GolemBuffAuraEffect(Timing timing, int add, int cap) implements AuraEffect {
    public static final MapCodec<GolemBuffAuraEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(GolemBuffAuraEffect::timing),
            Codec.intRange(1, 1000000).optionalFieldOf("add", 10).forGetter(GolemBuffAuraEffect::add),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("cap", 7200).forGetter(GolemBuffAuraEffect::cap)).apply(i, GolemBuffAuraEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.GOLEM_BUFF.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof EntityThaumaturgeGolem;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        AuraUtil.addOrExtend((EntityThaumaturgeGolem) entity, GMobEffects.GOLEM_BUFF, this.cap, this.add, 0, false);
    }
}
