package dev.movingcastle.gadomancy.aura.effect;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.gadomancy.registry.GAuraEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Original AURAM (:316-345, interval 1): a player in range holding a wand in the main hand gains {@code centivis} of every primal with
 * room ({@code addRealVis(wand, a, 4, true)}: hundredths of a vis, as the host's {@code addRealVis}).
 */
public record WandChargeEffect(Timing timing, int centivis) implements AuraEffect {
    public static final MapCodec<WandChargeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Timing.CODEC.forGetter(WandChargeEffect::timing),
            Codec.intRange(1, 100000).optionalFieldOf("centivis", 4).forGetter(WandChargeEffect::centivis)).apply(i, WandChargeEffect::new));

    @Override
    public AuraEffectType<?> type() {
        return GAuraEffects.WAND_CHARGE.get();
    }

    @Override
    public boolean appliesTo(Entity entity) {
        return entity instanceof Player;
    }

    @Override
    public void affectEntity(ServerLevel level, BlockPos origin, Entity entity) {
        ItemStack wand = ((Player) entity).getMainHandItem();
        if (!(wand.getItem() instanceof ItemWand)) {
            return;
        }
        int max = WandVisHelper.getMaxVis(wand);
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            if (WandVisHelper.getVis(wand, primal) < max) {
                WandVisHelper.addRealVis(wand, primal, this.centivis, true);
            }
        }
    }
}
