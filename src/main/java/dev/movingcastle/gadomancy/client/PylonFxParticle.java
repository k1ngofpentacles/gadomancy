package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.particle.ParticleSheet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One moving visual of a formed Aura Pylon column, client only and never registered (added with {@code particleEngine.add}): a wisp over
 * the peak, a grain of the essentia trail climbing to it, or a dot of an orbital. Numbers from {@code docs/design/g1-2b-visuals-memo.md}
 * (the original's {@code FXWisp}, {@code FXEssentiaTrail} and {@code FXFlow}). {@code quadSize} here is the half width.
 */
public final class PylonFxParticle extends SingleQuadParticle {
    private enum Kind { WISP, TRAIL, DOT }

    private final ParticleSheet sheet;
    private final ParticleRenderType renderType;
    private final Kind kind;
    private int frame;
    /** Wisp: starting half width. Dot: half width per unit of {@link #tri}. */
    private float baseSize;
    /** Dot: ticks of the rise (the fall takes the same). */
    private int rise;
    /** Trail: the point it climbs to, and its running size. */
    private Vec3 target = Vec3.ZERO;
    private float size;
    /** Wisp: upward speed gained each tick (TC4: 0.04 times minus the wisp's gravity; the pylon's is -0.04). */
    private double lift = 0.0016;
    /** Atlas mode ({@link #cells}): the sheet is a square grid of {@code grid} x {@code grid} cells, drawn from {@code cellCount} cells at {@code cellStart}. */
    private int grid;
    private int cellStart;
    private int cellCount;
    private int cellOffset;

    private PylonFxParticle(ClientLevel level, double x, double y, double z, ParticleSheet sheet, ParticleRenderType type, Kind kind) {
        super(level, x, y, z);
        this.sheet = sheet;
        this.renderType = type;
        this.kind = kind;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
    }

    /** A wisp: rises about a block while shrinking. {@code half} is the starting half width. */
    public static PylonFxParticle wisp(ClientLevel level, double x, double y, double z, double vx, double vz, int life, float half, float r, float g,
            float b, ParticleSheet sheet, ParticleRenderType type) {
        PylonFxParticle p = new PylonFxParticle(level, x, y, z, sheet, type, Kind.WISP);
        p.xd = vx;
        p.zd = vz;
        p.lifetime = life;
        p.baseSize = half;
        p.quadSize = half;
        p.setColor(r, g, b);
        p.alpha = 0.5F;
        return p;
    }

    /** Sets a wisp's upward speed gain per tick (the emitter's wisps rise more slowly than the pylon's). */
    public PylonFxParticle lift(double perTick) {
        this.lift = perTick;
        return this;
    }

    /**
     * Draws the sprite from a square atlas (the host's {@code auranodes.png}: {@code grid} cells a side) instead of a strip sheet, cycling
     * {@code count} cells from {@code start} one per tick from a random offset, as the host's {@code WispRenderer} does.
     */
    public PylonFxParticle cells(int grid, int start, int count) {
        this.grid = grid;
        this.cellStart = start;
        this.cellCount = count;
        this.cellOffset = this.random.nextInt(count);
        return this;
    }

    /** A grain of the essentia trail: leaves the input with a kick, then homes on the point above the peak. */
    public static PylonFxParticle trail(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, int life, Vec3 target,
            float r, float g, float b, ParticleSheet sheet, ParticleRenderType type) {
        PylonFxParticle p = new PylonFxParticle(level, x, y, z, sheet, type, Kind.TRAIL);
        p.xd = vx;
        p.yd = vy;
        p.zd = vz;
        p.lifetime = life;
        p.target = target;
        p.size = 1.06F;
        p.setColor(r, g, b);
        p.alpha = 0.5F;
        p.quadSize = 0.1F * p.size;
        return p;
    }

    /** A stationary dot that swells and fades over {@code life} ticks (rising for the first half). */
    public static PylonFxParticle dot(ClientLevel level, double x, double y, double z, int life, int rise, float unit, float r, float g, float b,
            float alpha, ParticleSheet sheet, ParticleRenderType type) {
        PylonFxParticle p = new PylonFxParticle(level, x, y, z, sheet, type, Kind.DOT);
        p.lifetime = life;
        p.rise = rise;
        p.baseSize = unit;
        p.setColor(r, g, b);
        p.alpha = alpha;
        p.quadSize = 0.0F;
        return p;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        switch (this.kind) {
            case WISP -> {
                this.yd += this.lift;
                this.move(this.xd, this.yd, this.zd);
                this.xd *= 0.98;
                this.yd *= 0.98;
                this.zd *= 0.98;
                this.quadSize = this.baseSize * (1.0F - (float) this.age / (float) this.lifetime);
            }
            case TRAIL -> this.tickTrail();
            case DOT -> {
                float tri = this.age <= this.rise ? (float) this.age / this.rise : 2.0F - (float) this.age / this.rise;
                this.quadSize = this.baseSize * Math.max(tri, 0.0F);
            }
        }
    }

    private void tickTrail() {
        this.yd += 0.002;
        this.move(this.xd, this.yd, this.zd);
        this.xd = Mth.clamp(this.xd * 0.985, -0.05, 0.05);
        this.yd = Mth.clamp(this.yd * 0.985, -0.05, 0.05);
        this.zd = Mth.clamp(this.zd * 0.985, -0.05, 0.05);
        double dx = this.target.x - this.x;
        double dy = this.target.y - this.y;
        double dz = this.target.z - this.z;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 2.0) {
            this.size *= 0.98F;
            if (this.size < 0.2F) {
                this.remove();
                return;
            }
        }
        if (d > 1.0E-6) {
            double pull = 0.01 / Math.min(1.0, d) / d;
            this.xd += dx * pull;
            this.yd += dy * pull;
            this.zd += dz * pull;
        }
        this.quadSize = 0.1F * this.size * (1.0F + 0.25F * Mth.sin((this.age - 5) / 5.0F));
        this.frame = this.age % this.sheet.frames();
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    /** The atlas cell drawn this tick (atlas mode only). */
    private int cell() {
        return this.cellStart + (this.age + this.cellOffset) % this.cellCount;
    }

    @Override
    protected float getU0() {
        return this.grid > 0 ? (float) (this.cell() % this.grid) / this.grid : this.sheet.u0(this.frame);
    }

    @Override
    protected float getU1() {
        return this.grid > 0 ? (float) (this.cell() % this.grid + 1) / this.grid : this.sheet.u1(this.frame);
    }

    @Override
    protected float getV0() {
        return this.grid > 0 ? (float) (this.cell() / this.grid) / this.grid : 0.0F;
    }

    @Override
    protected float getV1() {
        return this.grid > 0 ? (float) (this.cell() / this.grid + 1) / this.grid : 1.0F;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return this.renderType;
    }
}
