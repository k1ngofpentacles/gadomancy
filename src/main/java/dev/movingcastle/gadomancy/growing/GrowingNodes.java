package dev.movingcastle.gadomancy.growing;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityJarNode;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.entity.WispEntity;
import com.leclowndu93150.thaumaturge.content.manabean.ItemManaBean;
import com.leclowndu93150.thaumaturge.content.taint.item.ItemEssentiaCrystal;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.gadomancy.Gadomancy;
import dev.movingcastle.gadomancy.manipulator.ManipulationResults;
import dev.movingcastle.gadomancy.manipulator.ManipulationResults.Mut;
import dev.movingcastle.gadomancy.manipulator.ManipulatorPattern;
import dev.movingcastle.gadomancy.network.GrowingNodeFxPayload;
import dev.movingcastle.gadomancy.registry.GAttachments;
import dev.movingcastle.gadomancy.registry.GDataComponents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Growing nodes (G4-3): the original's {@code TileExtendedNode} growing behaviour (Gadomancy 1.7.10, LGPL) on the host's node block entity.
 *
 * <p><b>State.</b> A node is growing when its block entity has the {@link GAttachments#GROWING} attachment ({@link GrowingState}). The positions of the
 * growing nodes of a level are a {@link SavedData} list; one level tick ({@link #onLevelTick}) ticks only the entries whose chunk is loaded and
 * whose block entity still is a node with the attachment, and drops the rest. A level with no growing node costs one map lookup and an empty-list test.
 *
 * <p><b>Each tick</b> (the original's order): the running vortex explosion, the vortex (aspect orbs, then items, then wisps, within 15 blocks), the
 * predation probe or drain, and every 8th tick the zaps. Food is anything that carries an aspect, primal or compound (g4 Q2 c, the original): only food with no aspect yet is neither pulled
 * nor eaten. Gains: {@link GrowingBehavior.Food}.
 *
 * <p><b>Jars</b> (g4 Q5 a) go through the host's own ritual and release with no mixin: the state is copied from the node's attachment to the jar's when the
 * ritual replaces it (the level tick sees the position become a jar node), put on the dropped jar item as the {@code growing_node} component, taken
 * from a placed item by the next tick's look at the clicked and the placed position, and from a jar that a wand click releases the same way.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class GrowingNodes {
    /** The vortex reaches this far (the original's box of 15). */
    public static final double VORTEX_RANGE = 15.0;
    /** The pull's divisor: a fifteenth of the distance. */
    private static final double PULL_FALLOFF = 15.0;
    /** An entity this close to the node's centre is eaten. */
    private static final double EAT_DISTANCE = 0.5;
    /** Predation probes this far each way (the original's {@code nextInt(8) - nextInt(8)}). */
    private static final int PROBE = 8;
    /** The prey loses a point every this many ticks. */
    private static final int DRAIN_INTERVAL = 3;
    /** Zaps are looked for every this many ticks, within this range. */
    private static final int ZAP_INTERVAL = 8;
    private static final double ZAP_RANGE = 6.0;
    /** How long a pending jar transfer waits for the block to appear. */
    private static final int PENDING_TICKS = 5;

    private static final Map<ServerLevel, GrowingList> LISTS = new WeakHashMap<>();
    private static final Map<ServerLevel, List<Pending>> PENDING = new WeakHashMap<>();

    private GrowingNodes() {
    }

    // ------------------------------------------------------------------ the public face

    /** True when the node has growing state. Works on both sides (the client has the marker only). */
    public static boolean isGrowing(BlockEntityNode node) {
        return node.hasData(GAttachments.GROWING.get());
    }

    /** The node's growing state, or null. The server's is the live one. */
    @Nullable
    public static GrowingState state(BlockEntityNode node) {
        return node.hasData(GAttachments.GROWING.get()) ? node.getData(GAttachments.GROWING.get()) : null;
    }

    /** Makes the node growing with a fresh state (no change when it already is). Returns the state. */
    public static GrowingState makeGrowing(ServerLevel level, BlockEntityNode node) {
        GrowingState existing = state(node);
        if (existing != null) {
            list(level).add(node.getBlockPos());
            return existing;
        }
        return adopt(level, node, new GrowingState());
    }

    /** Puts a given state on a node (a released jar, a placed jar) and lists the node if it is a plain one. */
    public static GrowingState adopt(ServerLevel level, BlockEntityNode node, GrowingState state) {
        node.setData(GAttachments.GROWING.get(), state);
        node.setChanged();
        if (!(node instanceof BlockEntityJarNode)) {
            list(level).add(node.getBlockPos());
        }
        return state;
    }

    /** Takes the growing state away (tests, and the manipulator never uses it). */
    public static void clearGrowing(ServerLevel level, BlockEntityNode node) {
        node.removeData(GAttachments.GROWING.get());
        list(level).remove(node.getBlockPos());
        node.setChanged();
    }

    /** The number of positions listed for the level (tests). */
    public static int listed(ServerLevel level) {
        GrowingList list = LISTS.get(level);
        return list == null ? 0 : list.positions.size();
    }

    /** Whether the position is in the level's list of growing nodes (tests). */
    public static boolean isListed(ServerLevel level, BlockPos pos) {
        GrowingList list = LISTS.get(level);
        return list != null && list.positions.contains(pos);
    }

    private static GrowingList list(ServerLevel level) {
        return LISTS.computeIfAbsent(level, l -> l.getDataStorage().computeIfAbsent(GrowingList.FACTORY, GrowingList.NAME));
    }

    // ------------------------------------------------------------------ the list

    /** The growing nodes' positions of one level, saved with it. */
    static final class GrowingList extends SavedData {
        static final String NAME = "gadomancy_growing_nodes";
        static final SavedData.Factory<GrowingList> FACTORY = new SavedData.Factory<>(GrowingList::new, GrowingList::load, DataFixTypes.LEVEL);
        final Set<BlockPos> positions = new LinkedHashSet<>();
        /** The live state of each listed node as the last tick saw it, so a jarring can carry it over (never saved). */
        final Map<BlockPos, GrowingState> seen = new HashMap<>();

        void add(BlockPos pos) {
            if (positions.add(pos.immutable())) {
                setDirty();
            }
        }

        void remove(BlockPos pos) {
            if (positions.remove(pos)) {
                setDirty();
            }
            seen.remove(pos);
        }

        static GrowingList load(CompoundTag tag, HolderLookup.Provider registries) {
            GrowingList list = new GrowingList();
            for (Tag t : tag.getList("positions", Tag.TAG_LONG)) {
                list.positions.add(BlockPos.of(((LongTag) t).getAsLong()));
            }
            return list;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag out = new ListTag();
            for (BlockPos pos : positions) {
                out.add(LongTag.valueOf(pos.asLong()));
            }
            tag.put("positions", out);
            return tag;
        }
    }

    // ------------------------------------------------------------------ the level tick

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        List<Pending> pending = PENDING.get(level);
        if (pending != null) {
            tickPending(level, pending);
        }
        GrowingList list = list(level);
        if (list.positions.isEmpty()) {
            return;
        }
        for (BlockPos pos : new ArrayList<>(list.positions)) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof BlockEntityNode node)) {
                list.remove(pos);
                continue;
            }
            if (node instanceof BlockEntityJarNode jar) {
                // the host's ritual replaced the node by a jar node: carry the state over, the jar does not tick
                GrowingState kept = list.seen.get(pos);
                if (kept != null && !isGrowing(jar)) {
                    jar.setData(GAttachments.GROWING.get(), kept);
                    jar.setChanged();
                }
                list.remove(pos);
                continue;
            }
            GrowingState s = state(node);
            if (s == null) {
                list.remove(pos);
                continue;
            }
            list.seen.put(pos, s);
            tickNode(level, pos, node, s);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        crystals = null;
        LISTS.clear();
        PENDING.clear();
    }

    /** One tick of one growing node, in the original's order. Public so a test can drive a node by hand. */
    public static void tickNode(ServerLevel level, BlockPos pos, BlockEntityNode node, GrowingState s) {
        s.ticks++;
        if (s.explosion != null) {
            if (s.explosion.isFinished()) {
                s.explosion = null;
            } else {
                s.explosion.update(level, pos, node);
            }
        }
        // one query for the three classes (same box, disjoint classes), handled in the original's order: orbs, items, wisps
        List<Entity> found = level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(VORTEX_RANGE),
                e -> (e instanceof EntityAspectOrb || e instanceof ItemEntity || e instanceof WispEntity) && e.isAlive() && !e.isInvulnerable());
        boolean changed = false;
        if (!found.isEmpty()) {
            changed = vortex(level, pos, node, s, found, EntityAspectOrb.class, GrowingNodes::orbFood);
            changed |= vortex(level, pos, node, s, found, ItemEntity.class, GrowingNodes::itemFood);
            changed |= vortex(level, pos, node, s, found, WispEntity.class, GrowingNodes::wispFood);
        }
        predation(level, pos, node, s);
        zaps(level, pos, s);
        if (changed) {
            node.setChanged();
        }
    }

    // ------------------------------------------------------------------ the vortex

    /** A thing the vortex may take: the aspect it carries and what kind of food it is. */
    private record Eat(Holder<IAspect> aspect, GrowingBehavior.Food food) {
    }

    @Nullable
    private static Eat eat(@Nullable Holder<IAspect> aspect, GrowingBehavior.Food food) {
        return aspect != null ? new Eat(aspect, food) : null;
    }

    @Nullable
    private static Eat orbFood(Entity e) {
        EntityAspectOrb orb = (EntityAspectOrb) e;
        ResourceKey<IAspect> key = orb.getAspect();
        return key == null ? null : eat(Aspects.resolve(orb.level(), key), GrowingBehavior.Food.ORB);
    }

    @Nullable
    private static Eat wispFood(Entity e) {
        return eat(((WispEntity) e).aspect(), GrowingBehavior.Food.WISP);
    }

    @Nullable
    private static Eat itemFood(Entity e) {
        ItemStack stack = ((ItemEntity) e).getItem();
        Item item = stack.getItem();
        if (item == TTItems.MANA_BEAN.get()) {
            return eat(ItemManaBean.aspectOf(stack), GrowingBehavior.Food.MANA_BEAN);
        }
        if (item == TTItems.ESSENTIA_CRYSTAL.get()) {
            return eat(ItemEssentiaCrystal.aspectOf(stack), GrowingBehavior.Food.ESSENTIA_CRYSTAL);
        }
        ResourceKey<IAspect> key = crystalAspect(item);
        return key == null ? null : eat(Aspects.resolve(e.level(), key), GrowingBehavior.Food.VIS_CRYSTAL);
    }

    private static Map<Item, ResourceKey<IAspect>> crystals;

    /** The primal a vis crystal item stands for ({@code crystal_aer} and the other five primals), else null. */
    @Nullable
    public static ResourceKey<IAspect> crystalAspect(Item item) {
        if (crystals == null) {
            Map<Item, ResourceKey<IAspect>> map = new HashMap<>();
            map.put(TTItems.CRYSTAL_AER.get(), TTAspects.AER);
            map.put(TTItems.CRYSTAL_IGNIS.get(), TTAspects.IGNIS);
            map.put(TTItems.CRYSTAL_AQUA.get(), TTAspects.AQUA);
            map.put(TTItems.CRYSTAL_TERRA.get(), TTAspects.TERRA);
            map.put(TTItems.CRYSTAL_ORDO.get(), TTAspects.ORDO);
            map.put(TTItems.CRYSTAL_PERDITIO.get(), TTAspects.PERDITIO);
            crystals = map;
        }
        return crystals.get(item);
    }

    /**
     * The original's {@code doVortex} for one entity class: every food entity in the box is pulled (not the invulnerable or dead), and one within half a
     * block of the node's centre is eaten: a depleted aspect is refilled first, otherwise the node accepts or refuses it (a refused one is eaten all the same).
     * Returns true when anything was eaten.
     */
    private static boolean vortex(ServerLevel level, BlockPos pos, BlockEntityNode node, GrowingState s, List<Entity> all, Class<? extends Entity> type,
            Function<Entity, Eat> classify) {
        boolean ate = false;
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;
        for (Entity entity : all) {
            if (!type.isInstance(entity)) {
                continue;
            }
            Eat eat = classify.apply(entity);
            if (eat == null) {
                continue; // no aspect yet (a host gap): neither pulled nor eaten
            }
            double dx = cx - entity.getX();
            double dy = cy - entity.getY();
            double dz = cz - entity.getZ();
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) < EAT_DISTANCE) {
                feed(level, pos, node, s, eat);
                ate = true;
                entity.discard();
            } else {
                pull(entity, dx / PULL_FALLOFF, dy / PULL_FALLOFF, dz / PULL_FALLOFF);
            }
        }
        return ate;
    }

    /** The original's {@code applyMovementVectors}: {@code (1 - d/15)^2} of 0.15 sideways and 0.25 up, toward the centre. */
    private static void pull(Entity entity, double dx, double dy, double dz) {
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double f = 1.0 - d;
        if (f > 0.0 && d > 1.0E-9) {
            f *= f;
            entity.setDeltaMovement(entity.getDeltaMovement().add(dx / d * f * 0.15, dy / d * f * 0.25, dz / d * f * 0.15));
            entity.hasImpulse = true;
        }
    }

    /** What the node does with one eaten aspect. */
    private static void feed(ServerLevel level, BlockPos pos, BlockEntityNode node, GrowingState s, Eat eat) {
        if (node.amountOf(eat.aspect) < node.getAspectsBase().amountOf(eat.aspect)) {
            node.fill(eat.aspect, 1);
        } else if (GrowingBehavior.accepts(s, level.getRandom(), eat.aspect)) {
            boolean explode = GrowingBehavior.addAspect(s, node, eat.food, eat.aspect);
            GrowingResearch.witness(level, pos, GrowingResearch.GROWTH, GrowingResearch.R_GROWTH);
            if (explode && s.explosion == null) {
                s.explosion = new VortexExplosion();
            }
        }
    }

    // ------------------------------------------------------------------ predation

    private static void predation(ServerLevel level, BlockPos pos, BlockEntityNode node, GrowingState s) {
        RandomSource random = level.getRandom();
        if (s.prey == null) {
            int xx = random.nextInt(PROBE) - random.nextInt(PROBE);
            int yy = random.nextInt(PROBE) - random.nextInt(PROBE);
            int zz = random.nextInt(PROBE) - random.nextInt(PROBE);
            if (xx == 0 && yy == 0 && zz == 0) {
                return;
            }
            tryLock(level, pos, node, s, pos.offset(xx, yy, zz));
        } else if (s.ticks % DRAIN_INTERVAL == 0) {
            drain(level, pos, s);
        }
    }

    /**
     * What a probe at {@code at} does: it locks on when a free host node (g4 Q3 a: not energized, not being jarred, not a jar node; held by an attenuator
     * counts as free) is there and is no larger than this node (its base amounts add up to no more than ours). The original tested any node.
     */
    public static boolean tryLock(ServerLevel level, BlockPos pos, BlockEntityNode node, GrowingState s, BlockPos at) {
        if (at.equals(pos) || !level.isLoaded(at)) {
            return false;
        }
        BlockEntityNode other = ManipulatorPattern.freeNode(level, at);
        if (other != null && Mut.of(node.getAspectsBase()).visSize() >= Mut.of(other.getAspectsBase()).visSize()) {
            s.prey = at.immutable();
            return true;
        }
        return false;
    }

    /** The original's {@code updateBehavior} for one prey: a point of a random aspect becomes an orb that flies to the growing node; an empty node is removed. */
    private static void drain(ServerLevel level, BlockPos pos, GrowingState s) {
        BlockPos preyPos = s.prey;
        BlockEntityNode prey = ManipulatorPattern.freeNode(level, preyPos);
        if (prey == null) {
            s.prey = null;
            return;
        }
        Mut base = Mut.of(prey.getAspectsBase());
        Mut stock = Mut.of(prey.getAspects());
        if (base.size() == 0) {
            level.setBlock(preyPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            s.prey = null;
            return;
        }
        List<Holder<IAspect>> aspects = base.aspects();
        Holder<IAspect> a = aspects.get(level.getRandom().nextInt(aspects.size()));
        base.remove(a, 1);
        stock.remove(a, 1);
        ManipulationResults.write(prey, base, stock);
        GrowingResearch.witness(level, pos, GrowingResearch.ATTACK, GrowingResearch.R_ATTACK);
        Vec3 preyCentre = new Vec3(preyPos.getX() + 0.5, preyPos.getY() + 0.5, preyPos.getZ() + 0.5);
        Vec3 ownCentre = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        EntityAspectOrb orb = new EntityAspectOrb(level, preyCentre.x, preyCentre.y, preyCentre.z, a.unwrapKey().orElseThrow(), 1);
        RandomSource r = level.getRandom();
        Vec3 dir = ownCentre.subtract(preyCentre).normalize().add(r.nextFloat() / 3.0F, r.nextFloat() / 3.0F, r.nextFloat() / 3.0F).normalize();
        orb.setDeltaMovement(dir);
        level.addFreshEntity(orb);
        GrowingNodeFxPayload.send(level, pos, GrowingNodeFxPayload.DRAIN, ownCentre, preyCentre, 0);
    }

    // ------------------------------------------------------------------ zaps

    /** Every 8th tick, each living entity within 6 (not creative, spectating or invulnerable; nothing on peaceful) may be struck. */
    private static void zaps(ServerLevel level, BlockPos pos, GrowingState s) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || s.ticks % ZAP_INTERVAL != 0) {
            return;
        }
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(ZAP_RANGE))) {
            if (living.isAlive() && !living.isInvulnerable() && !(living instanceof Player p && (p.isCreative() || p.isSpectator()))
                    && GrowingBehavior.mayZapNow(s, level.getRandom())) {
                GrowingResearch.witness(level, pos, GrowingResearch.AGGRESSION, GrowingResearch.R_AGGRESSION);
                living.hurt(level.damageSources().magic(), GrowingBehavior.zapDamage(s));
                level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, TTSounds.ZAP.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
                GrowingNodeFxPayload.send(level, pos, GrowingNodeFxPayload.ZAP, new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5),
                        new Vec3(living.getX(), living.getY() + living.getBbHeight(), living.getZ()), 0);
            }
        }
    }

    // ------------------------------------------------------------------ jars (g4 Q5 a)

    /** A state waiting for a block entity to appear at one of the positions (a placed jar, a released jar). */
    private static final class Pending {
        final List<BlockPos> candidates;
        final GrowingState state;
        int ttl = PENDING_TICKS;

        Pending(List<BlockPos> candidates, GrowingState state) {
            this.candidates = candidates;
            this.state = state;
        }
    }

    private static void queue(Level level, List<BlockPos> candidates, GrowingState state) {
        if (level instanceof ServerLevel server) {
            PENDING.computeIfAbsent(server, l -> new ArrayList<>()).add(new Pending(candidates, state));
        }
    }

    private static void tickPending(ServerLevel level, List<Pending> pending) {
        for (Iterator<Pending> it = pending.iterator(); it.hasNext();) {
            Pending p = it.next();
            boolean done = false;
            for (BlockPos pos : p.candidates) {
                if (level.getBlockEntity(pos) instanceof BlockEntityNode node && !isGrowing(node)) {
                    adopt(level, node, p.state);
                    done = true;
                    break;
                }
            }
            if (done || --p.ttl <= 0) {
                it.remove();
            }
        }
    }

    /**
     * Before the host looks at a click: a caster clicked on a placed jar node that holds a growing node (the host's release path,
     * {@code BlockJarNode.useItemOn}), or a jar item with growing state is about to be placed. Either way the state waits a few ticks for the block
     * entity that results.
     */
    @SubscribeEvent
    public static void onUseOn(UseItemOnBlockEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (event.getUsePhase() == UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK) {
            if (stack.getItem() instanceof FocusCaster && event.getLevel().getBlockEntity(event.getPos()) instanceof BlockEntityJarNode jar) {
                GrowingState held = state(jar);
                if (held != null) {
                    queue(event.getLevel(), List.of(event.getPos().immutable()), held);
                }
            }
        } else if (event.getUsePhase() == UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK && stack.getItem() == TTItems.JAR_NODE.get()) {
            CompoundTag tag = stack.get(GDataComponents.GROWING_NODE.get());
            if (tag != null) {
                BlockPos clicked = event.getPos().immutable();
                queue(event.getLevel(), List.of(clicked, clicked.relative(event.getFace())), GrowingState.fromTag(tag));
            }
        }
    }

    /** A broken jar node that holds a growing node drops its item with the state beside the host's node data. */
    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (event.getBlockEntity() instanceof BlockEntityJarNode jar) {
            GrowingState held = state(jar);
            if (held != null) {
                for (ItemEntity drop : event.getDrops()) {
                    if (drop.getItem().getItem() == TTItems.JAR_NODE.get()) {
                        drop.getItem().set(GDataComponents.GROWING_NODE.get(), held.toTag());
                    }
                }
            }
        }
    }
}
