package dev.movingcastle.gadomancy.registry;

import com.leclowndu93150.thaumaturge.registry.TTAttributes;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.effect.AchromaticEffect;
import dev.movingcastle.gadomancy.effect.PlainEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Gadomancy's five potions ({@code RegisteredPotions.java:15-26}). None is a bad effect; each takes its colour and icon from an aspect
 * (the icon is the host's aspect texture drawn by reference, tinted, as the original's {@code PotionCustomTexture}).
 */
public final class GMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Gadomancy.MODID);

    /**
     * User decision G1-3-Q1 (2026-11-27): Golem Buff applies the three modifiers the original defines ({@code PotionBuffGolem.java:13-23}:
     * speed +40%, max health +50%, attack damage +100%, each of the base value). Original behaviour: they are never applied, the add
     * code runs {@code applyModifier} only when the modifier is already present (:36-47), so its Golem Buff changes nothing.
     */
    public static final boolean GOLEM_BUFF_APPLIES = true;

    /** Fortune and looting +(amplifier+1) for the holder's held item ({@code effect/MiningLuck}). Colour: desiderium (TC4 GREED). */
    public static final DeferredHolder<MobEffect, MobEffect> MINING_LUCK = MOB_EFFECTS.register("mining_luck", () -> new PlainEffect(15121988));
    /** Colour: fabrico (CRAFT). */
    public static final DeferredHolder<MobEffect, MobEffect> GOLEM_BUFF = MOB_EFFECTS.register("golem_buff", () -> {
        MobEffect effect = new PlainEffect(8428928);
        if (GOLEM_BUFF_APPLIES) {
            effect.addAttributeModifier(Attributes.MOVEMENT_SPEED, Gadomancy.id("golem_buff_speed"), 0.4, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .addAttributeModifier(Attributes.MAX_HEALTH, Gadomancy.id("golem_buff_health"), 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, Gadomancy.id("golem_buff_damage"), 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        return effect;
    });
    /** Projectiles pass the holder; players render see-through. Colour: vitreus (CRYSTAL). */
    public static final DeferredHolder<MobEffect, MobEffect> ACHROMATIC = MOB_EFFECTS.register("achromatic", () -> new AchromaticEffect(8454143));
    /** A marker: its amplifier is the rung of the alienis champion ladder. Colour: alienis (ELDRITCH). */
    public static final DeferredHolder<MobEffect, MobEffect> ELDRITCH = MOB_EFFECTS.register("eldritch", () -> new PlainEffect(8409216));
    /** Vis discount +8% per level ({@code EventHandlerRedirect.java:69-75}) through the host's attribute. Colour: praecantatio (MAGIC). */
    public static final DeferredHolder<MobEffect, MobEffect> VIS_AFFINITY = MOB_EFFECTS.register("vis_affinity", () -> new PlainEffect(13566207)
            .addAttributeModifier(TTAttributes.VIS_DISCOUNT, Gadomancy.id("vis_affinity"), 0.08, AttributeModifier.Operation.ADD_VALUE));

    private GMobEffects() {
    }
}
