package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.client.effect.instance.BoltInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import com.leclowndu93150.thaumaturge.client.particle.ParticleSheet;
import com.leclowndu93150.thaumaturge.client.particle.TTParticleLayers;
import com.leclowndu93150.thaumaturge.client.particle.TTParticleSheets;
import com.leclowndu93150.thaumaturge.content.particle.BoreDebrisParticleOptions;
import com.leclowndu93150.thaumaturge.content.particle.BoreSparkleParticleOptions;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.gadomancy.condenser.EssentiaCondenserEntity;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The moving visuals of a formed Essentia Condenser, spawned from the master's client tick and nowhere else (original
 * {@code TileEssentiaCompressor.playLightningEffects}, {@code playVortexEffects}, {@code playEssentiaEffects} and the absorb packet's
 * {@code boreDigFx}; the dropped Element's sparks from {@code EntityItemElement}; all LGPL). The host draws them: its bolts
 * ({@code BoltInstance}), its bore debris and sparkle particles (TC4's {@code FXBoreParticles} / {@code FXBoreSparkle}) and its
 * {@code vis_sparkle} sheet for the two essentia trails. Nothing runs while the column is unformed (no ticker) or out of range.
 */
public final class CondenserFx {
    private static final ParticleSheet BLOB = TTParticleSheets.sheet("vis_sparkle");
    /** TC4 bolt type 5: a violet glow (0.6, 0.2, 0.6) around a black core. The host bolt is one colour: the glow's. */
    private static final int BOLT_COLOR = 0x993399;
    private static final float BOLT_WIDTH = 0.2F;
    private static final double RANGE = 48.0;
    /** The original sent the absorb packet to players within 16. */
    private static final double ABSORB_RANGE = 16.0;

    /** The colour the two trails are drifting to (original {@code cr/cg/cb} and their 20-tick steps), per master, client only. */
    private static final class Tint {
        float r = 1.0F;
        float g = 1.0F;
        float b = 1.0F;
        float stepR;
        float stepG;
        float stepB;
        boolean shown;
    }

    private static final Map<EssentiaCondenserEntity, Tint> TINTS = new WeakHashMap<>();

    private CondenserFx() {
    }

    /** Called every client tick by a formed master. */
    public static void tick(Level level, BlockPos master, EssentiaCondenserEntity be) {
        Minecraft mc = Minecraft.getInstance();
        if (!(level instanceof ClientLevel cl) || mc.isPaused() || mc.gameRenderer == null) {
            return;
        }
        Vec3 center = new Vec3(master.getX() + 0.5, master.getY() + 1.5, master.getZ() + 0.5);
        double dist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(center);
        if (dist > RANGE) {
            return;
        }
        RandomSource r = cl.random;
        int size = be.size();
        lightning(master, center, size, r);
        ParticleStatus status = mc.options.particles().get();
        if (status != ParticleStatus.MINIMAL) {
            vortex(cl, master, center, r);
            if (status == ParticleStatus.ALL) {
                vortex(cl, master, center, r);
            }
        }
        essentia(cl, master, center, be, r);
        int[] pedestal = EssentiaCondenserEntity.unpackAbsorb(be.absorbCode());
        if (pedestal != null && dist <= ABSORB_RANGE + 16.0) {
            absorb(cl, master.offset(pedestal[0], 1, pedestal[1]), center, r);
        }
    }

    /** Original {@code playLightningEffects}: 1 tick in 6 under size 2, 1 in 2 under 6, every tick above; to the top or the bottom plate. */
    private static void lightning(BlockPos master, Vec3 center, int size, RandomSource r) {
        if (size < 6) {
            if (size < 2) {
                if (r.nextInt(6) != 0) {
                    return;
                }
            } else if (r.nextBoolean()) {
                return;
            }
        }
        Vec3 target = new Vec3(master.getX() + 0.4 + r.nextFloat() * 0.2, master.getY() + 0.4 + (r.nextBoolean() ? 2.2 : 0.0),
                master.getZ() + 0.4 + r.nextFloat() * 0.2);
        BeamManager.addBolt(new BoltInstance(center, target, BOLT_COLOR, BOLT_WIDTH, null));
    }

    /** Original {@code playVortexEffects}: a crumb of a random block within reach (line of sight, under 4 blocks) flies into the orb. */
    private static void vortex(ClientLevel cl, BlockPos master, Vec3 center, RandomSource r) {
        int tx = master.getX() + r.nextInt(4) - r.nextInt(4);
        int ty = master.getY() + 1 + r.nextInt(4) - r.nextInt(4);
        int tz = master.getZ() + r.nextInt(4) - r.nextInt(4);
        int top = cl.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz);
        if (ty > top) {
            ty = top;
        }
        // the original's ray ignored its own block (rayTraceIgnoringSource): walk the line in quarter blocks and skip the column itself
        Vec3 line = new Vec3(tx + 0.5, ty + 0.5, tz + 0.5).subtract(center);
        int steps = (int) Math.ceil(line.length() * 4.0);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        BlockState state = null;
        for (int i = 1; i <= steps; i++) {
            double f = (double) i / steps;
            at.set(Mth.floor(center.x + line.x * f), Mth.floor(center.y + line.y * f), Mth.floor(center.z + line.z * f));
            if (at.getX() == master.getX() && at.getZ() == master.getZ() && at.getY() >= master.getY() && at.getY() <= master.getY() + 2) {
                continue;
            }
            BlockState s = cl.getBlockState(at);
            if (!s.isAir() && !s.getCollisionShape(cl, at).isEmpty()) {
                state = s;
                break;
            }
        }
        if (state == null || at.distToCenterSqr(master.getX() + 0.5, master.getY() + 0.5, master.getZ() + 0.5) >= 16.0) {
            return;
        }
        cl.addParticle(new BoreDebrisParticleOptions(state, center.x, center.y, center.z, 0.0, 0.0, 0.0),
                at.getX() + r.nextFloat(), at.getY() + r.nextFloat(), at.getZ() + r.nextFloat(), 0.0, 0.0, 0.0);
    }

    /**
     * Original {@code playEssentiaEffects}: every 20 ticks the next held aspect becomes the colour the trails drift to over 20 ticks;
     * each tick one grain rises from the lower plate and one sinks from the upper plate into the orb.
     */
    private static void essentia(ClientLevel cl, BlockPos master, Vec3 center, EssentiaCondenserEntity be, RandomSource r) {
        Tint t = TINTS.computeIfAbsent(be, k -> new Tint());
        long ticks = cl.getGameTime();
        List<AspectInstance> held = be.getAspects().entries();
        if (ticks % 20L == 0L && !held.isEmpty()) {
            int c = held.get((int) (ticks / 20L % held.size())).aspect().value().color();
            t.stepR = (t.r - (c >> 16 & 255) / 255.0F) / 20.0F;
            t.stepG = (t.g - (c >> 8 & 255) / 255.0F) / 20.0F;
            t.stepB = (t.b - (c & 255) / 255.0F) / 20.0F;
            t.shown = true;
        }
        if (t.shown) {
            t.r = Mth.clamp(t.r - t.stepR, 0.0F, 1.0F);
            t.g = Mth.clamp(t.g - t.stepG, 0.0F, 1.0F);
            t.b = Mth.clamp(t.b - t.stepB, 0.0F, 1.0F);
        }
        double x = master.getX() + 0.5;
        double z = master.getZ() + 0.5;
        trail(cl, x, master.getY() + 0.4, z, 0.01, center, t, r);
        trail(cl, x, master.getY() + 2.6, z, -0.01, center, t, r);
    }

    private static void trail(ClientLevel cl, double x, double y, double z, double vy, Vec3 target, Tint t, RandomSource r) {
        double vx = 0.001 + r.nextGaussian() * 0.01;
        double vz = 0.001 + r.nextGaussian() * 0.01;
        Minecraft.getInstance().particleEngine.add(PylonFxParticle.trail(cl, x, y, z, vx, vy, vz, 30 + r.nextInt(20), target, t.r, t.g, t.b,
                BLOB, TTParticleLayers.translucent(BLOB)));
    }

    /**
     * The Element on the pedestal being swallowed (original {@code PacketAnimationAbsorb} to {@code boreDigFx}, every tick for the 400
     * ticks): crumbs of obsidian tile from the block above the pedestal into the orb, one in ten a sparkle.
     */
    private static void absorb(ClientLevel cl, BlockPos above, Vec3 center, RandomSource r) {
        double x = above.getX() + r.nextFloat();
        double y = above.getY() + r.nextFloat();
        double z = above.getZ() + r.nextFloat();
        if (r.nextInt(10) == 0) {
            cl.addParticle(new BoreSparkleParticleOptions(center.x, center.y, center.z, 0.6F, 0.2F, 0.6F), x, y, z, 0.0, 0.0, 0.0);
        } else {
            cl.addParticle(new BoreDebrisParticleOptions(TTBlocks.OBSIDIAN_TILE.get().defaultBlockState(), center.x, center.y, center.z, 0.0, 0.0,
                    0.0), x, y, z, 0.0, 0.0, 0.0);
        }
    }

    /** A dropped Element of Darkness (original {@code EntityItemElement.playClientElementEffect}, called 1 tick in 4): a short bolt. */
    public static void elementSpark(Level level, double x, double y, double z) {
        if (!(level instanceof ClientLevel) || Minecraft.getInstance().isPaused()) {
            return;
        }
        RandomSource r = level.random;
        Vec3 from = new Vec3(x, y + 0.2, z);
        Vec3 to = new Vec3(x + offset(r) / 2.0F, y + offset(r) / 2.0F, z + offset(r) / 2.0F);
        BeamManager.addBolt(new BoltInstance(from, to, BOLT_COLOR, BOLT_WIDTH, null));
    }

    private static float offset(RandomSource r) {
        return r.nextFloat() * (r.nextBoolean() ? 1.0F : -1.0F);
    }
}
