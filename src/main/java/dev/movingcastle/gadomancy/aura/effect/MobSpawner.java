package dev.movingcastle.gadomancy.aura.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The spawn step shared by the original's SOUL (:488-532), LIMUS (:535-561), BESTIA (:562-594) and the block pass of EXAMINIS
 * (:295-309): 1 fire in {@code chance} picks one block; a random entity of the list is placed there by the original's
 * {@code setAndCheckPosition}, dropped to the ground ({@code iterateDown}) and added to the world.
 *
 * @param nonPeaceful no spawn on peaceful (SOUL, LIMUS; EXAMINIS through its spawn rules)
 * @param spawnRules  the mob's own spawn check at the placed position (EXAMINIS: {@code getCanSpawnHere})
 * @param nbt         merged into the new entity's data before placing (LIMUS: {@code Size} 0)
 * @param gear        SOUL's equipment roll
 * @param effects     effects the spawned mob starts with (SOUL: invisibility)
 */
public record MobSpawner(int chance, List<EntityType<?>> entities, boolean nonPeaceful, boolean spawnRules, Optional<CompoundTag> nbt,
                         Optional<Gear> gear, List<Applied> effects) {
    public static final MapCodec<MobSpawner> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 1000000).fieldOf("chance").forGetter(MobSpawner::chance),
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf(1, 64).fieldOf("entities").forGetter(MobSpawner::entities),
            Codec.BOOL.optionalFieldOf("non_peaceful", false).forGetter(MobSpawner::nonPeaceful),
            Codec.BOOL.optionalFieldOf("spawn_rules", false).forGetter(MobSpawner::spawnRules),
            CompoundTag.CODEC.optionalFieldOf("nbt").forGetter(MobSpawner::nbt),
            Gear.CODEC.optionalFieldOf("gear").forGetter(MobSpawner::gear),
            Applied.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(MobSpawner::effects)).apply(i, MobSpawner::new));

    /** An effect a spawned mob starts with. */
    public record Applied(Holder<MobEffect> effect, int amplifier, int duration, boolean ambient) {
        public static final Codec<Applied> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(Applied::effect),
                Codec.intRange(0, 255).optionalFieldOf("amplifier", 0).forGetter(Applied::amplifier),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("duration").forGetter(Applied::duration),
                Codec.BOOL.optionalFieldOf("ambient", true).forGetter(Applied::ambient)).apply(i, Applied::new));
    }

    /**
     * SOUL's equipment (original {@code ITEMS_SOUL} :51-64 and the loop :503-521): all five slots are emptied, then 2 pieces (3 one time
     * in three) are rolled: the hand first, the head second, then a random one of feet, legs and chest. A bow only goes to a skeleton.
     * Nothing drops.
     */
    public record Gear(List<Item> hand, List<Item> feet, List<Item> legs, List<Item> chest, List<Item> head) {
        private static final Codec<List<Item>> ITEMS = BuiltInRegistries.ITEM.byNameCodec().listOf(1, 64);
        public static final Codec<Gear> CODEC = RecordCodecBuilder.create(i -> i.group(
                ITEMS.fieldOf("hand").forGetter(Gear::hand), ITEMS.fieldOf("feet").forGetter(Gear::feet),
                ITEMS.fieldOf("legs").forGetter(Gear::legs), ITEMS.fieldOf("chest").forGetter(Gear::chest),
                ITEMS.fieldOf("head").forGetter(Gear::head)).apply(i, Gear::new));
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST,
                EquipmentSlot.HEAD};

        private List<Item> items(int slot) {
            return switch (slot) {
                case 0 -> this.hand;
                case 1 -> this.feet;
                case 2 -> this.legs;
                case 3 -> this.chest;
                default -> this.head;
            };
        }

        /** False when the roll ran out of tries (the original then spawns nothing). */
        boolean equip(Mob mob, RandomSource random) {
            for (EquipmentSlot slot : SLOTS) {
                mob.setItemSlot(slot, ItemStack.EMPTY);
            }
            int timeout = 40;
            int total = (random.nextInt(3) == 0 ? 1 : 0) + 2;
            do {
                int slot = mob.getItemBySlot(SLOTS[0]).isEmpty() ? 0 : mob.getItemBySlot(SLOTS[4]).isEmpty() ? 4 : random.nextInt(3) + 1;
                if (mob.getItemBySlot(SLOTS[slot]).isEmpty()) {
                    List<Item> items = this.items(slot);
                    Item item = items.get(random.nextInt(items.size()));
                    if (!(item instanceof BowItem) || mob instanceof AbstractSkeleton) {
                        total--;
                        mob.setItemSlot(SLOTS[slot], new ItemStack(item));
                        mob.setDropChance(SLOTS[slot], 0.0F);
                    }
                }
            } while (total > 0 && --timeout > 0);
            return timeout > 0;
        }
    }

    /** The original's {@code getBlockCount}: one pick, 1 fire in {@code chance}. */
    public int blockCount(RandomSource random) {
        return random.nextInt(this.chance) == 0 ? 1 : 0;
    }

    /** Tries one spawn at the picked block; returns the entity when it was added to the world. */
    public Entity spawn(ServerLevel level, BlockPos block) {
        RandomSource random = level.random;
        Entity entity = this.entities.get(random.nextInt(this.entities.size())).create(level);
        if (entity == null) {
            return null;
        }
        if (this.nbt.isPresent()) {
            CompoundTag data = entity.saveWithoutId(new CompoundTag());
            data.merge(this.nbt.get());
            entity.load(data);
        }
        if (!AuraUtil.setAndCheckPosition(entity, block, level, true) || this.nonPeaceful && level.getDifficulty() == Difficulty.PEACEFUL
                || this.spawnRules && !canSpawnHere(level, entity)) {
            entity.discard();
            return null;
        }
        if (this.gear.isPresent() && entity instanceof Mob mob && !this.gear.get().equip(mob, random)) {
            entity.discard();
            return null;
        }
        if (entity instanceof LivingEntity living) {
            for (Applied a : this.effects) {
                living.addEffect(new MobEffectInstance(a.effect, a.duration, a.amplifier, a.ambient, true));
            }
        }
        BlockPos ground = AuraUtil.iterateDown(BlockPos.containing(entity.position()), level);
        entity.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, entity.getYRot(), entity.getXRot());
        return level.addFreshEntity(entity) ? entity : null;
    }

    /**
     * 1.7.10 {@code getCanSpawnHere} at the placed position: for a monster not peaceful and dark enough (the current game's light rule),
     * for a pathfinding mob a position it likes ({@code getWalkTargetValue >= 0}), for every mob no collision and no liquid
     * ({@code checkSpawnObstruction}). The placement spawn rules ({@code checkSpawnRules}) are not run: they add a "valid block below"
     * rule the original does not have, as it checks before the mob is dropped to the ground.
     */
    private static boolean canSpawnHere(ServerLevel level, Entity entity) {
        if (!(entity instanceof Mob mob)) {
            return true;
        }
        if (mob instanceof Monster && (level.getDifficulty() == Difficulty.PEACEFUL
                || !Monster.isDarkEnoughToSpawn(level, mob.blockPosition(), level.random))) {
            return false;
        }
        if (mob instanceof PathfinderMob path && path.getWalkTargetValue(path.blockPosition(), level) < 0.0F) {
            return false;
        }
        return mob.checkSpawnObstruction(level);
    }
}
