package dev.movingcastle.gadomancy.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** A beneficial effect with a colour and no behaviour of its own (the original's potions are all {@code isBad = false}). */
public class PlainEffect extends MobEffect {
    public PlainEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }
}
