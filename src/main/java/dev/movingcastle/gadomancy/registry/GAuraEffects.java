package dev.movingcastle.gadomancy.registry;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.aura.effect.AuraEffect;
import dev.movingcastle.gadomancy.aura.effect.AuraEffectType;
import dev.movingcastle.gadomancy.aura.effect.DenySpawnsEffect;
import dev.movingcastle.gadomancy.aura.effect.EldritchLadderEffect;
import dev.movingcastle.gadomancy.aura.effect.FreezeEffect;
import dev.movingcastle.gadomancy.aura.effect.GolemBuffAuraEffect;
import dev.movingcastle.gadomancy.aura.effect.GrowBabiesEffect;
import dev.movingcastle.gadomancy.aura.effect.IgniteEffect;
import dev.movingcastle.gadomancy.aura.effect.InsightEffect;
import dev.movingcastle.gadomancy.aura.effect.LightningEffect;
import dev.movingcastle.gadomancy.aura.effect.PotionAuraEffect;
import dev.movingcastle.gadomancy.aura.effect.RegrowWoolEffect;
import dev.movingcastle.gadomancy.aura.effect.SpawnMobEffect;
import dev.movingcastle.gadomancy.aura.effect.TaintEffect;
import dev.movingcastle.gadomancy.aura.effect.TickBlocksEffect;
import dev.movingcastle.gadomancy.aura.effect.UndeadEffect;
import dev.movingcastle.gadomancy.aura.effect.WandChargeEffect;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The open aura effect table. Effect <b>types</b> are a code registry ({@code gadomancy:aura_effect_type}); which aspect does what is the
 * data map {@code gadomancy:aura_effect} on the aspect registry (file {@code data/gadomancy/data_maps/thaumaturge/aspect/aura_effect.json},
 * merged across mods and datapacks; a later entry for the same aspect replaces the earlier one, a {@code remove} entry unbinds it). This
 * replaces the original's {@code GadomancyApi.registerAdditionalAuraEffect} and its {@code auraPylonBlacklist} config.
 */
public final class GAuraEffects {
    public static final ResourceKey<Registry<AuraEffectType<?>>> TYPE_REGISTRY_KEY = ResourceKey.createRegistryKey(Gadomancy.id("aura_effect_type"));
    public static final Registry<AuraEffectType<?>> TYPE_REGISTRY = new RegistryBuilder<>(TYPE_REGISTRY_KEY).create();
    public static final DeferredRegister<AuraEffectType<?>> TYPES = DeferredRegister.create(TYPE_REGISTRY, Gadomancy.MODID);

    /** Server-side only (not synced): the effects run on the server and the book reads research keys. */
    public static final DataMapType<IAspect, AuraEffect> BINDING = DataMapType.builder(Gadomancy.id("aura_effect"), IAspect.REGISTRY_KEY, AuraEffect.CODEC).build();

    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<PotionAuraEffect>> POTION = type("potion", PotionAuraEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<GrowBabiesEffect>> GROW_BABIES = type("grow_babies", GrowBabiesEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<RegrowWoolEffect>> REGROW_WOOL = type("regrow_wool", RegrowWoolEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<DenySpawnsEffect>> DENY_MONSTER_SPAWNS = type("deny_monster_spawns", DenySpawnsEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<LightningEffect>> LIGHTNING = type("lightning", LightningEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<TaintEffect>> TAINT = type("taint", TaintEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<FreezeEffect>> FREEZE = type("freeze", FreezeEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<UndeadEffect>> UNDEAD = type("undead", UndeadEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<WandChargeEffect>> WAND_CHARGE = type("wand_charge", WandChargeEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<InsightEffect>> INSIGHT = type("insight", InsightEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<GolemBuffAuraEffect>> GOLEM_BUFF = type("golem_buff", GolemBuffAuraEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<TickBlocksEffect>> TICK_BLOCKS = type("tick_blocks", TickBlocksEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<IgniteEffect>> IGNITE = type("ignite", IgniteEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<EldritchLadderEffect>> ELDRITCH_LADDER = type("eldritch_ladder", EldritchLadderEffect.CODEC);
    public static final DeferredHolder<AuraEffectType<?>, AuraEffectType<SpawnMobEffect>> SPAWN_MOB = type("spawn_mob", SpawnMobEffect.CODEC);

    private GAuraEffects() {
    }

    private static <T extends AuraEffect> DeferredHolder<AuraEffectType<?>, AuraEffectType<T>> type(String name, MapCodec<T> codec) {
        return TYPES.register(name, () -> new AuraEffectType<>(codec));
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener((NewRegistryEvent event) -> event.register(TYPE_REGISTRY));
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(BINDING));
    }
}
