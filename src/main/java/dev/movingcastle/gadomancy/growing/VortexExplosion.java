package dev.movingcastle.gadomancy.growing;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeHostBlock;
import com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager;
import com.leclowndu93150.thaumaturge.content.taint.flux.BlockFluxGas;
import com.leclowndu93150.thaumaturge.content.taint.flux.FluxGooFluid;
import com.leclowndu93150.thaumaturge.content.warding.WardHandler;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.gadomancy.manipulator.ManipulationResults;
import dev.movingcastle.gadomancy.manipulator.ManipulationResults.Mut;
import dev.movingcastle.gadomancy.network.GrowingNodeFxPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The vortex explosion (original {@code ExplosionHelper.VortexExplosion}, Gadomancy 1.7.10, LGPL), about 30 seconds: phase 0 (200 ticks) hurts entities
 * within 6 with 4 magic damage at 1 in 16 per tick and sends bolts and bursts; then a taint burst; phase 1 (400 ticks) removes blocks, 10 tries a tick,
 * in a cube growing from 3 to 9, with two more taint bursts at its ticks 200 and 300; the end halves the node and bursts a last time. The node survives.
 *
 * <p>Like the original's, the running explosion lives only in memory: it is dropped when the node unloads (the original kept only a boolean it also
 * never saved). It is also not stored on the node's save: the happiness it started from was already divided by ten.
 *
 * <p>Differences made by the host and the user's answers, nothing else: the block removal spares host-warded blocks and any host node block
 * (g4 Q4 a; the original spared only its node block), the taint bursts are ordinary level explosions (the Enervation field's guard stops their block
 * damage, not the removal, which is no explosion), flux goo and gas are the host's blocks at full amount, and the final burst taints a column of
 * biome with chance 1 in 3 per try through the host's {@code TaintBiomeManager} (the host's wuss-mode switch decides there).
 */
public final class VortexExplosion {
    /** Ticks of phase 0. */
    public static final int PHASE0_TICKS = 200;
    /** The tick (counted from the start of phase 1) after which the explosion ends. */
    public static final int PHASE1_TICKS = 400;

    /** What a taint burst does (the real one is {@link #taintplosion}); a test passes its own to count them without exploding. */
    @FunctionalInterface
    public interface Burst {
        void burst(ServerLevel level, BlockPos pos, boolean taintBiome, int chanceToTaint);
    }

    private final Burst burst;
    private int tick;
    private int phase;
    private List<BlockPos> pastTickBlocks;

    public VortexExplosion() {
        this(VortexExplosion::taintplosion);
    }

    public VortexExplosion(Burst burst) {
        this.burst = burst;
    }

    /** An explosion that starts at phase 1 (tests: the block removal without the 200 ticks before it). */
    public static VortexExplosion startingAtPhase1(Burst burst) {
        VortexExplosion e = new VortexExplosion(burst);
        e.phase = 1;
        return e;
    }

    public int phase() {
        return phase;
    }

    public int tick() {
        return tick;
    }

    /** The original's {@code isFinished}: phase above 1. */
    public boolean isFinished() {
        return phase > 1;
    }

    /** One tick (the original's {@code update}); {@code node} is the growing node, {@code pos} where it is. */
    public void update(ServerLevel level, BlockPos pos, BlockEntityNode node) {
        RandomSource random = level.getRandom();
        AABB box = new AABB(pos).inflate(6.0);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (living.isAlive() && !living.isInvulnerable() && !(living instanceof Player p && (p.isCreative() || p.isSpectator())) && random.nextInt(16) == 0) {
                living.hurt(level.damageSources().magic(), 4.0F);
                GrowingNodeFxPayload.send(level, pos, GrowingNodeFxPayload.ZAP, center(pos), new Vec3(living.getX(), living.getY() + living.getBbHeight(), living.getZ()), 0);
            }
        }
        if (phase < 2 && random.nextInt(phase == 0 ? 8 : 4) == 0) {
            GrowingNodeFxPayload.send(level, pos, GrowingNodeFxPayload.BURST, center(pos), center(pos), 0);
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, TTSounds.ICE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        switch (phase) {
            case 0 -> {
                tick++;
                if (tick > PHASE0_TICKS) {
                    tick = 0;
                    phase = 1;
                    burst.burst(level, pos, false, 1);
                }
                lightning(level, pos);
            }
            case 1 -> {
                tick++;
                int range = tick > 50 ? (tick > 75 ? (tick > 100 ? (tick > 200 ? (tick > 300 ? 9 : 7) : 6) : 5) : 4) : 3;
                if (pastTickBlocks != null) {
                    for (BlockPos v : pastTickBlocks) {
                        lightning(level, pos);
                        level.removeBlock(v, false);
                    }
                }
                int ct = random.nextInt(4);
                while (ct > 0) {
                    ct--;
                    lightning(level, pos);
                }
                pastTickBlocks = new ArrayList<>();
                int cnt = 10;
                do {
                    int xx = pos.getX() + random.nextInt(range) - random.nextInt(range);
                    int yy = pos.getY() + random.nextInt(range) - random.nextInt(range);
                    int zz = pos.getZ() + random.nextInt(range) - random.nextInt(range);
                    BlockPos at = new BlockPos(xx, yy, zz);
                    if (eatable(level, at)) {
                        GrowingNodeFxPayload.send(level, pos, GrowingNodeFxPayload.ABSORB_BLOCK, center(pos), center(at), Block.getId(level.getBlockState(at)));
                        pastTickBlocks.add(at);
                    }
                } while (--cnt > 0);
                if (tick == 200) {
                    burst.burst(level, pos, false, 1);
                }
                if (tick == 300) {
                    burst.burst(level, pos, false, 1);
                }
                if (tick > PHASE1_TICKS) {
                    phase = 2;
                    reduceAspects(level, pos, node);
                    burst.burst(level, pos, true, 3);
                }
            }
            default -> {
            }
        }
    }

    /**
     * A block the removal may take: not air, hardness above 0 and at most 50 (the original's test; so no unbreakable block and no hardness-0 plant or
     * torch), not a host node block, and (g4 Q4 a) not warded.
     */
    public static boolean eatable(Level level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.isAir() || state.is(TTBlocks.NODE.get()) || state.getBlock() instanceof NodeHostBlock) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, at);
        return hardness > 0.0F && hardness <= 50.0F && !WardHandler.isWarded(level, at);
    }

    private static Vec3 center(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    /** The original's {@code vortexLightning} point, rolled here because the hook takes it: a point within 2 blocks (and a fraction) of the node. */
    private static void lightning(ServerLevel level, BlockPos pos) {
        RandomSource r = level.getRandom();
        float xx = (float) (pos.getX() + r.nextInt(3) - r.nextInt(3));
        float yy = (float) (pos.getY() + r.nextInt(3) - r.nextInt(3));
        float zz = (float) (pos.getZ() + r.nextInt(3) - r.nextInt(3));
        xx += r.nextFloat() * (float) (r.nextBoolean() ? 1 : -1);
        yy += r.nextFloat() * (float) (r.nextBoolean() ? 1 : -1);
        zz += r.nextFloat() * (float) (r.nextBoolean() ? 1 : -1);
        GrowingNodeFxPayload.send(level, pos, GrowingNodeFxPayload.VORTEX_LIGHTNING, center(pos), new Vec3(xx, yy, zz), 0);
    }

    /**
     * The original's {@code taintplosion}: an explosion of strength 3 with no fire that breaks blocks (the Enervation field's guard and the host's wards
     * act on it as on any explosion), then 80 tries at a point within 10 blocks: an empty one gets flux goo below the node's height and flux gas at or
     * above it (amount 8, the original's meta), and when {@code taintBiome} a 1 in {@code chanceToTaint} chance taints that column of biome.
     */
    public static void taintplosion(ServerLevel level, BlockPos pos, boolean taintBiome, int chanceToTaint) {
        RandomSource random = level.getRandom();
        if (chanceToTaint < 1) {
            chanceToTaint = 1;
        }
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3.0F, false, Level.ExplosionInteraction.BLOCK);
        for (int a = 0; a < 80; a++) {
            BlockPos at = pos.offset(random.nextInt(10) - random.nextInt(10), random.nextInt(10) - random.nextInt(10), random.nextInt(10) - random.nextInt(10));
            if (level.isEmptyBlock(at)) {
                level.setBlock(at, at.getY() < pos.getY() ? FluxGooFluid.gooBlockState(8) : BlockFluxGas.gasBlockState(8), 3);
            }
            if (taintBiome && random.nextInt(chanceToTaint) == 0) {
                TaintBiomeManager.taintColumn(level, at);
            }
        }
    }

    /**
     * The end (original {@code reduceAspects}): each base aspect has a 1 in 4 chance to vanish from the node altogether, else loses half its amount
     * (rounded down, so it keeps the larger half); then every aspect left in the stock loses half of its amount.
     */
    public static void reduceAspects(ServerLevel level, BlockPos pos, BlockEntityNode node) {
        RandomSource random = level.getRandom();
        Mut base = Mut.of(node.getAspectsBase());
        Mut stock = Mut.of(node.getAspects());
        List<Holder<IAspect>> lost = new ArrayList<>();
        for (Holder<IAspect> a : base.aspects()) {
            if (random.nextInt(4) == 0) {
                lost.add(a);
            } else {
                base.remove(a, base.amount(a) / 2);
            }
        }
        for (Holder<IAspect> a : lost) {
            base.removeAll(a);
            stock.removeAll(a);
        }
        for (Holder<IAspect> a : stock.aspects()) {
            stock.remove(a, stock.amount(a) / 2);
        }
        ManipulationResults.write(node, base, stock);
    }
}
