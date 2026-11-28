package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.TTIds;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.client.particle.ParticleSheet;
import com.leclowndu93150.thaumaturge.client.particle.TTParticleLayers;
import com.leclowndu93150.thaumaturge.client.particle.TTParticleSheets;
import com.leclowndu93150.thaumaturge.content.particle.SparkleParticleOptions;
import dev.movingcastle.gadomancy.block.AuraPylonBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The moving visuals of a formed Aura Pylon column, spawned from the master's client tick and nowhere else (original
 * {@code RenderTileAuraPylon}, {@code TileAuraPylon.doEssentiaTrail}, {@code Orbital}, {@code UtilsFX.doSparkleEffectsAround}). The numbers are
 * the memo's ({@code docs/design/g1-2b-visuals-memo.md}). Sprites, all the host's by reference: its wisp glow frames in
 * {@code textures/misc/auranodes.png} (wisps, orbitals; in place of the original's {@code flow_large.png}, which is Thaumcraft 4 art) and its
 * {@code vis_sparkle} sheet (the trail).
 */
public final class PylonFx {
    /** Thaumaturge's wisp glow, by reference (nothing copied): cells 800-815 of its 32 x 32 {@code auranodes.png}, as its {@code WispRenderer}. */
    private static final ParticleSheet GLOW = TTParticleSheets.sheet(TTIds.rl("textures/misc/auranodes.png"));
    private static final int GLOW_GRID = 32;
    private static final int GLOW_START = 800;
    private static final int GLOW_FRAMES = 16;
    /**
     * The host glow reaches half brightness at 0.375 of its cell's half width, the original's {@code flow_large} at 0.69: the quad is drawn
     * this much larger so the glow keeps the original's size.
     */
    private static final float GLOW_SCALE = 1.8F;
    private static final ParticleSheet BLOB = TTParticleSheets.sheet("vis_sparkle");

    private static final double WISP_RANGE = 50.0;
    private static final double TRAIL_RANGE = 64.0;
    private static final double ORBITAL_RANGE = 100.0;

    private PylonFx() {
    }

    /** Three orbits around the point above the peak (original {@code Orbital}), made when essentia arrives and dropped when it is gone. */
    private static final class Orbitals {
        final Vec3[] axis = new Vec3[3];
        final double[] radius = new double[3];
        final int[] period = new int[3];
        final int[] phase = new int[3];
        int counter;

        Orbitals(RandomSource r) {
            for (int i = 0; i < 3; i++) {
                Vec3 a = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
                a = a.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : a.normalize();
                this.axis[i] = new Vec3(a.x, Math.abs(a.y), a.z);
                this.radius[i] = 2.0 + r.nextDouble();
                this.period[i] = 60 + r.nextInt(40);
                this.phase[i] = r.nextInt(80);
            }
        }

        /** Original {@code Vector3.perpendicular} then rotate about the axis. */
        Vec3 point(int i, Vec3 center) {
            Vec3 a = this.axis[i];
            Vec3 perp = (a.z == 0.0 ? new Vec3(a.y, -a.x, 0.0) : new Vec3(0.0, a.z, -a.y));
            perp = perp.lengthSqr() < 1.0E-12 ? new Vec3(1, 0, 0) : perp.normalize().scale(this.radius[i]);
            int step = (this.counter + this.phase[i] % this.period[i]) % this.period[i];
            double ang = 2.0 * Math.PI * step / this.period[i];
            double c = Math.cos(ang);
            double s = Math.sin(ang);
            Vec3 cross = a.cross(perp);
            double dot = a.dot(perp);
            return center.add(perp.scale(c).add(cross.scale(s)).add(a.scale(dot * (1.0 - c))));
        }
    }

    /** Called every client tick by a formed master. Spawns only; nothing runs while the column is unformed (no ticker then). */
    public static void tick(Level level, BlockPos master, AuraPylonBlockEntity be) {
        Minecraft mc = Minecraft.getInstance();
        if (!(level instanceof ClientLevel cl) || mc.isPaused() || mc.gameRenderer == null) {
            return;
        }
        BlockPos peak = master.above();
        Vec3 center = new Vec3(peak.getX() + 0.5, peak.getY() + 0.7, peak.getZ() + 0.5);
        double dist = mc.gameRenderer.getMainCamera().getPosition().distanceTo(center);
        if (dist > ORBITAL_RANGE) {
            return;
        }
        RandomSource r = cl.random;
        ResourceKey<IAspect> key = be.aspect();
        float cr = 1.0F;
        float cg = 1.0F;
        float cb = 1.0F;
        boolean dark = false;
        if (key != null) {
            Holder<IAspect> h = Aspects.resolve(cl, key);
            if (h != null) {
                int c = h.value().color();
                cr = (c >> 16 & 255) / 255.0F;
                cg = (c >> 8 & 255) / 255.0F;
                cb = (c & 255) / 255.0F;
            }
            dark = key.equals(TTAspects.PERDITIO) || key.equals(TTAspects.TENEBRAE) || key.equals(TTAspects.EXANIMIS);
        }
        if (dist <= WISP_RANGE) {
            for (int i = 0; i < 3; i++) {
                if (r.nextInt(12) == 0) {
                    wisp(cl, peak, r, 0.5F, cr, cg, cb, dark);
                }
            }
            for (int i = 0; i < 3; i++) {
                if (r.nextInt(20) == 0) {
                    wisp(cl, peak, r, 0.25F, cr * 0.49F, cg * 0.49F, cb * 0.49F, dark);
                }
            }
        }
        boolean flowing = key != null && cl.getBlockEntity(AuraPylonBlockEntity.inputOf(master)) instanceof AuraPylonBlockEntity in && in.amount() > 0;
        if (flowing && dist <= TRAIL_RANGE && (cl.getGameTime() & 1) == 1) {
            trail(cl, master, center.add(0.0, 0.0, 0.0), r, cr, cg, cb);
        }
        if (flowing) {
            Orbitals orbitals;
            if (be.clientFx instanceof Orbitals existing) {
                orbitals = existing;
            } else {
                orbitals = new Orbitals(r);
                be.clientFx = orbitals;
            }
            orbitals.counter++;
            for (int i = 0; i < 3; i++) {
                orbital(cl, r, orbitals.point(i, center), cr, cg, cb);
            }
        } else {
            be.clientFx = null;
        }
    }

    private static void add(net.minecraft.client.particle.Particle p) {
        Minecraft.getInstance().particleEngine.add(p);
    }

    /** Original {@code spawnWispParticles} over the peak. */
    private static void wisp(ClientLevel cl, BlockPos peak, RandomSource r, float f, float cr, float cg, float cb, boolean dark) {
        int life = (int) (36.0F / (0.7F + r.nextFloat() * 0.3F));
        float s = 1.0F + r.nextFloat();
        float vx = (r.nextFloat() * 0.4F - 0.25F) / life;
        float vz = (r.nextFloat() * 0.4F - 0.25F) / life;
        if (dark) {
            cr = r.nextFloat() * 0.1F;
            cg = r.nextFloat() * 0.1F;
            cb = r.nextFloat() * 0.1F;
        }
        add(PylonFxParticle.wisp(cl, peak.getX() + 0.55, peak.getY() + 0.7, peak.getZ() + 0.55, vx, vz, life, 0.5F * f * s * GLOW_SCALE, cr, cg, cb,
                GLOW, dark ? TTParticleLayers.translucentNoDepth(GLOW) : TTParticleLayers.additiveSoft(GLOW)).cells(GLOW_GRID, GLOW_START, GLOW_FRAMES));
    }

    /** Original {@code doEssentiaTrail} ({@code FXEssentiaTrail}): from just above the input to the point over the peak. */
    private static void trail(ClientLevel cl, BlockPos master, Vec3 target, RandomSource r, float cr, float cg, float cb) {
        BlockPos in = AuraPylonBlockEntity.inputOf(master);
        double vx = 0.00048 + r.nextGaussian() * 0.002;
        double vz = 0.00048 + r.nextGaussian() * 0.002;
        int life = 52 + r.nextInt(105);
        add(PylonFxParticle.trail(cl, in.getX() + 0.5, in.getY() + 0.2, in.getZ() + 0.5, vx, 0.10995, vz, life, target,
                cr * (0.8F + r.nextFloat() * 0.2F), cg * (0.8F + r.nextFloat() * 0.2F), cb * (0.8F + r.nextFloat() * 0.2F), BLOB,
                TTParticleLayers.translucent(BLOB)));
    }

    /** One tick of an orbital: a head dot at the point and a smaller dot near it (original {@code Orbital.doRender}, per tick). */
    private static void orbital(ClientLevel cl, RandomSource r, Vec3 p, float cr, float cg, float cb) {
        var type = TTParticleLayers.translucentNoDepth(GLOW);
        add(PylonFxParticle.dot(cl, p.x, p.y, p.z, 24, 12, 0.1F * (1.0F + r.nextFloat()) * GLOW_SCALE, cr, cg, cb, 0.70F, GLOW, type)
                .cells(GLOW_GRID, GLOW_START, GLOW_FRAMES));
        double ox = (r.nextDouble() * 2.0 - 1.0) * 0.2;
        double oy = (r.nextDouble() * 2.0 - 1.0) * 0.2;
        double oz = (r.nextDouble() * 2.0 - 1.0) * 0.2;
        float unit = 0.5F * (r.nextBoolean() ? 0.1F : 0.2F) * (1.0F + r.nextFloat()) * GLOW_SCALE;
        boolean bright = r.nextBoolean();
        float k = bright ? 1.0F : 1.0F / 0.49F;
        add(PylonFxParticle.dot(cl, p.x + ox, p.y + oy, p.z + oz, 18, 9, unit, Math.min(1.0F, cr * k), Math.min(1.0F, cg * k),
                Math.min(1.0F, cb * k), 0.333F, GLOW, type).cells(GLOW_GRID, GLOW_START, GLOW_FRAMES));
    }

    /** The forming burst: pastel sparkles around the four column blocks (original {@code blockSparkle}, colour -9999, 10 per cell). */
    public static void formingBurst(Level level, BlockPos peak) {
        Minecraft mc = Minecraft.getInstance();
        ParticleStatus status = mc.options.particles().get();
        int count = status == ParticleStatus.MINIMAL ? 0 : status == ParticleStatus.DECREASED ? 10 : 20;
        if (count == 0) {
            return;
        }
        RandomSource r = level.random;
        for (int part = 0; part < 4; part++) {
            BlockPos block = peak.below(part);
            for (int cell = 0; cell < 7; cell++) {
                BlockPos c = cell == 6 ? block : block.relative(Direction.from3DDataValue(cell));
                for (int n = 0; n < count; n++) {
                    float br = 0.33F + r.nextFloat() * 0.67F;
                    float bg = 0.33F + r.nextFloat() * 0.67F;
                    float bb = 0.33F + r.nextFloat() * 0.67F;
                    int rgb = channel(br, r) << 16 | channel(bg, r) << 8 | channel(bb, r);
                    level.addParticle(new SparkleParticleOptions(rgb, 0.7F + r.nextFloat() * 0.4F, r.nextInt(10), 1.0F, 0.0F, 2, false),
                            c.getX() - 0.1 + r.nextFloat() * 1.2, c.getY() - 0.1 + r.nextFloat() * 1.2, c.getZ() - 0.1 + r.nextFloat() * 1.2,
                            0.0, r.nextFloat() * 0.02, 0.0);
                }
            }
        }
    }

    private static int channel(float base, RandomSource r) {
        return Mth.clamp((int) ((base - 0.2F + r.nextFloat() * 0.4F) * 255.0F), 0, 255);
    }
}
