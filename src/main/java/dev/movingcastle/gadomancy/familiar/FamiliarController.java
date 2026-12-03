package dev.movingcastle.gadomancy.familiar;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Ethereal Familiar's combat, one controller per wearer (adapted from Gadomancy 1.7.10's {@code FamiliarController}, LGPL, credit
 * Makeo and the Gadomancy team; {@code FamiliarController.java:47-317}). Driven from the worn familiar's {@code curioTick} on the server,
 * only for the wearer's first familiar; a player with no worn familiar has no controller and nothing runs.
 *
 * <p>Differences from the original (the user's answers, 2026-11-27, {@code docs/design/g5-decisions.md}): Q2 b, only mobs the wearer can see
 * ({@code hasLineOfSight}) are targets; Q6 b, the damage is magic damage with the wearer as the attacker (experience, player-kill drops,
 * the struck mob may turn on the wearer). The lane's three provisional calls are marked {@code PROVISIONAL(G5-1 ...)}.
 */
public final class FamiliarController {
    public static final double RANGE_DEF = 6.0;
    public static final int AS_DELAY_DEF = 32;
    public static final double DMG_DEF = 1.0;
    public static final double RANGE_INC = 1.8;
    public static final int AS_INC = 6;
    public static final double DMG_INC = 1.1;
    public static final double SHOCK_DMG_INC = 0.8;
    public static final double FIRE_DMG_INC = 0.5;
    public static final double POISON_RANGE_INC = 0.6;
    public static final double WEAKNESS_DMG_DEC = 0.3;

    /**
     * An augmented familiar with no target in sight (or with no vis to pay an attack) tries again after this many ticks; the original
     * rescanned every tick (user, 2026-11-27: accepted). A plain familiar keeps the original's 32 ticks either way.
     */
    public static final int RETRY_TICKS = 10;

    /**
     * The familiar's aura upkeep, an optional hook. Interstice registers the aura upkeep (split, 2026-12-03). With no hook set (the port
     * alone) the familiar is always active, as the original: no timer, no aura draw.
     */
    public interface Upkeep {
        /** One upkeep draw for the wearer; true when the familiar stays active. */
        boolean draw(ServerPlayer player);

        /** Ticks until the next draw while the familiar is active. */
        int period();

        /** Ticks until the next draw while the familiar idles (a failed draw). */
        int retry();
    }

    @Nullable
    private static volatile Upkeep upkeep;

    /** Interstice registers the aura upkeep (split, 2026-12-03). Pass null to clear it. */
    public static void setUpkeep(@Nullable Upkeep u) {
        upkeep = u;
    }

    /** The upkeep hook in force, or null (the port alone); tests use it to restore the hook they cleared. */
    @Nullable
    public static Upkeep upkeep() {
        return upkeep;
    }

    private int upkeepWait;
    private boolean active;

    private static final Map<UUID, FamiliarController> CONTROLLERS = new HashMap<>();

    private int cooldown;
    private RandomSource random = RandomSource.create();

    private FamiliarController() {
    }

    /** The wearer's controller, created on first use (a fresh one has no cooldown, as the original's on equip). */
    public static FamiliarController of(Player player) {
        return CONTROLLERS.computeIfAbsent(player.getUUID(), id -> new FamiliarController());
    }

    /** Forgets a wearer's controller (unequipped, logged out, died). */
    public static void drop(UUID player) {
        CONTROLLERS.remove(player);
    }

    public static void clearAll() {
        CONTROLLERS.clear();
    }

    public static boolean has(UUID player) {
        return CONTROLLERS.containsKey(player);
    }

    public int cooldown() {
        return cooldown;
    }

    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    /** Test hook: the random source for target picks, knock-back and the one-in-three payment. */
    public void setRandom(RandomSource random) {
        this.random = random;
    }

    // ---------------------------------------------------------------- the numbers

    public static double damage(FamiliarAugments augments) {
        return DMG_DEF + DMG_INC * augments.level(FamiliarAugment.DAMAGE);
    }

    /** Ticks between attacks: 32 less 6 per speed level. */
    public static int cooldownTicks(FamiliarAugments augments) {
        return AS_DELAY_DEF - AS_INC * augments.level(FamiliarAugment.SPEED);
    }

    public static double range(FamiliarAugments augments) {
        return RANGE_DEF + RANGE_INC * augments.level(FamiliarAugment.RANGE);
    }

    /** What the element adds to (or takes off) the damage ({@code doAttack}, {@code :132-146}). */
    public static double elementDamage(FamiliarAugment element, int level) {
        return switch (element) {
            case SHOCK -> SHOCK_DMG_INC * level;
            case FIRE -> FIRE_DMG_INC * level;
            case WEAKNESS -> -WEAKNESS_DMG_DEC * level;
            default -> 0.0;
        };
    }

    /** What the element adds to the range ({@code :138-140}: only poison). */
    public static double elementRange(FamiliarAugment element, int level) {
        return element == FamiliarAugment.POISON ? POISON_RANGE_INC * level : 0.0;
    }

    /** How many targets an attack takes: three for Enervation level 3, else one ({@code :141-146}). */
    public static int targetCount(FamiliarAugment element, int level) {
        return element == FamiliarAugment.WEAKNESS && level == 3 ? 3 : 1;
    }

    // ---------------------------------------------------------------- the tick

    /** One tick of the wearer's first familiar (the original's {@code tick}, {@code :47-125}). Server only. */
    public void tick(ServerPlayer player, ItemStack stack) {
        Upkeep hook = upkeep;
        if (hook == null) {
            active = true;
            upkeepWait = 0;
        } else {
            if (upkeepWait > 0) {
                upkeepWait--;
            }
            if (upkeepWait <= 0) {
                active = hook.draw(player);
                upkeepWait = active ? hook.period() : hook.retry();
            }
        }
        if (!active) {
            return; // idle: no attack, no fuel, no cooldown
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        FamiliarAugments augments = stack.getOrDefault(GDataComponents.FAMILIAR_AUGMENTS.get(), FamiliarAugments.EMPTY);
        if (augments.isEmpty()) {
            // A plain familiar: the default attack, 32 ticks whether or not it hit, never any vis (:56-59).
            strike(player, RANGE_DEF, 1, DMG_DEF, FamiliarBolts.Kind.DEFAULT, null, 0);
            cooldown = AS_DELAY_DEF;
            return;
        }
        FamiliarAugment element = augments.element();
        Map<ResourceKey<IAspect>, Integer> costs = augments.attackCost();
        boolean creative = player.getAbilities().instabuild;
        if (!creative && !FamiliarVis.pay(player, costs, false)) {
            cooldown = RETRY_TICKS;
            return;
        }
        boolean hit;
        if (element == null) {
            hit = strike(player, range(augments), 1, damage(augments), FamiliarBolts.Kind.DEFAULT, null, 0);
        } else {
            int level = augments.level(element);
            hit = strike(player, range(augments) + elementRange(element, level), targetCount(element, level),
                    damage(augments) + elementDamage(element, level), FamiliarBolts.Kind.of(element), element, level);
        }
        if (hit) {
            cooldown = cooldownTicks(augments);
            if (!creative && random.nextInt(3) == 0) {
                FamiliarVis.pay(player, costs, true);
            }
        } else {
            cooldown = RETRY_TICKS;
        }
    }

    /** True while the familiar is active (always, with no upkeep hook; else its last upkeep draw succeeded). */
    public boolean active() {
        return active;
    }

    // ---------------------------------------------------------------- the attack

    /**
     * Picks up to {@code count} targets, hits each, then applies the element's effects to all of them ({@code doAttack}, {@code :127-215}).
     * Returns true when at least one target was hit.
     */
    private boolean strike(ServerPlayer player, double range, int count, double damage, FamiliarBolts.Kind kind,
            @Nullable FamiliarAugment element, int level) {
        List<LivingEntity> targets = select(player, range, count, random);
        if (targets.isEmpty()) {
            return false;
        }
        ServerLevel level0 = player.serverLevel();
        DamageSource source = player.damageSources().source(DamageTypes.MAGIC, player);
        for (LivingEntity target : targets) {
            target.hurt(source, (float) damage);
            level0.playSound(null, target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, TTSounds.ZAP.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            // The client draws it from the wisp's orbit position (original PacketFamiliarBolt, 16 blocks round the wearer).
            dev.movingcastle.gadomancy.network.FamiliarBoltPayload.send(player, (byte) kind.id, target.getEyePosition());
        }
        if (element != null) {
            applyElement(player, targets, element, level);
        }
        return true;
    }

    private void applyElement(ServerPlayer player, List<LivingEntity> targets, FamiliarAugment element, int level) {
        switch (element) {
            case SHOCK -> {
                for (LivingEntity target : targets) {
                    if (random.nextBoolean()) {
                        Vec3 push = target.position().subtract(player.position()).normalize().scale(0.5).scale(SHOCK_DMG_INC * level);
                        if (push.y < 0.0) {
                            push = new Vec3(push.x, -push.y, push.z);
                        }
                        target.setDeltaMovement(target.getDeltaMovement().add(push));
                        target.hurtMarked = true;
                    }
                }
            }
            case FIRE -> {
                float seconds = 14.0F;
                for (int i = 0; i < level; i++) {
                    seconds *= 2.0F;
                }
                for (LivingEntity target : targets) {
                    target.igniteForSeconds(seconds);
                    if (level == 3) {
                        target.addEffect(new MobEffectInstance(TTMobEffects.SUN_SCORNED, 20 * 60, 2));
                    }
                }
            }
            case POISON -> {
                int amplifier = level > 1 ? 1 : 0;
                for (LivingEntity target : targets) {
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 30, amplifier));
                    if (level == 3) {
                        target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 60 * 2, 3));
                    }
                }
            }
            case WEAKNESS -> {
                int amplifier = level == 3 ? 1 : 0;
                for (LivingEntity target : targets) {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 30, amplifier));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 30, amplifier));
                }
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- targets

    /**
     * The hostile mobs the wearer could strike: every living {@code Enemy} that is not a player in the cube of the wearer's position box
     * (+-0.5) inflated by {@code range} on every axis ({@code :300-317}), then (Q2 b) only those the wearer has a line of sight to.
     */
    public static List<LivingEntity> candidates(ServerPlayer player, double range) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        AABB cube = new AABB(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z + 0.5).inflate(range);
        List<LivingEntity> found = player.level().getEntitiesOfClass(LivingEntity.class, cube,
                e -> e.isAlive() && !(e instanceof Player) && e instanceof Enemy);
        found.removeIf(e -> !player.hasLineOfSight(e));
        return found;
    }

    /** Picks at random without replacement up to {@code max}, all of them when there are no more ({@code :282-298}). */
    public static List<LivingEntity> select(ServerPlayer player, double range, int max, RandomSource random) {
        List<LivingEntity> attackable = candidates(player, range);
        if (attackable.size() <= max) {
            return attackable;
        }
        List<LivingEntity> picked = new ArrayList<>(max);
        for (int i = 0; i < max; i++) {
            picked.add(attackable.remove(random.nextInt(attackable.size())));
        }
        return picked;
    }
}
