package dev.movingcastle.gadomancy.jar;

import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockJar;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How a jar is turned onto the face it hangs from (the sticky jars' {@code FACING}). DOWN is a standing jar (the host's own model).
 * One table drives everything: the blockstate JSON (written by {@code tools/gen_g3_jars.py} from {@link #X_DEG} and {@link #Y_DEG}),
 * the collision shape, the tube port, and the renderer's pose and label direction ({@link #toLocal}, {@link #toWorld}).
 *
 * <p>The rotation is the vanilla blockstate one: the model is turned by {@code x} degrees about the X axis, then {@code y} about Y
 * (a model whose base is on DOWN: x 90 sends DOWN to SOUTH, then y 90 sends SOUTH to WEST, 180 to NORTH, 270 to EAST; x 180 sends DOWN to UP).
 * Common code: no client classes.
 */
public final class JarOrientation {
    /** Blockstate x rotation per {@link Direction#ordinal()} (DOWN, UP, NORTH, SOUTH, WEST, EAST) of the face the jar hangs from. */
    public static final int[] X_DEG = {0, 180, 90, 90, 90, 90};
    /** Blockstate y rotation, same order. */
    public static final int[] Y_DEG = {0, 0, 180, 0, 90, 270};

    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        for (Direction hungFrom : Direction.values()) {
            VoxelShape shape = Shapes.empty();
            for (AABB box : AbstractBlockJar.SHAPE.toAabbs()) {
                shape = Shapes.or(shape, Shapes.create(rotate(box, hungFrom)));
            }
            SHAPES[hungFrom.ordinal()] = shape.optimize();
        }
    }

    private JarOrientation() {
    }

    /** The host jar shape turned onto {@code hungFrom}. */
    public static VoxelShape shape(Direction hungFrom) {
        return SHAPES[hungFrom.ordinal()];
    }

    /** The jar's top (its lid, where tubes connect): opposite the face it hangs from. */
    public static Direction top(Direction hungFrom) {
        return hungFrom.getOpposite();
    }

    /** A direction in the jar's own frame (DOWN base, UP lid) as a world direction for a jar hanging from {@code hungFrom}. */
    public static Direction toWorld(Direction local, Direction hungFrom) {
        double[] v = turn(local.getStepX(), local.getStepY(), local.getStepZ(), hungFrom);
        return Direction.getNearest(v[0], v[1], v[2]);
    }

    /** The inverse: a world direction as seen in the jar's own frame (what a renderer drawing the unturned jar needs). */
    public static Direction toLocal(Direction world, Direction hungFrom) {
        for (Direction local : Direction.values()) {
            if (toWorld(local, hungFrom) == world) {
                return local;
            }
        }
        return world;
    }

    /** A point of the unit block turned about the block centre onto {@code hungFrom}. */
    public static Vec3 point(double x, double y, double z, Direction hungFrom) {
        double[] v = turn(x - 0.5, y - 0.5, z - 0.5, hungFrom);
        return new Vec3(v[0] + 0.5, v[1] + 0.5, v[2] + 0.5);
    }

    private static AABB rotate(AABB box, Direction hungFrom) {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            Vec3 p = point((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ, hungFrom);
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
            minZ = Math.min(minZ, p.z);
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
            maxZ = Math.max(maxZ, p.z);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** Vanilla's blockstate turn of a vector about the origin: X by -x degrees, then Y by -y degrees. */
    private static double[] turn(double x, double y, double z, Direction hungFrom) {
        double a = Math.toRadians(-X_DEG[hungFrom.ordinal()]);
        double ca = Math.cos(a), sa = Math.sin(a);
        double y1 = y * ca - z * sa;
        double z1 = y * sa + z * ca;
        double b = Math.toRadians(-Y_DEG[hungFrom.ordinal()]);
        double cb = Math.cos(b), sb = Math.sin(b);
        double x2 = x * cb + z1 * sb;
        double z2 = -x * sb + z1 * cb;
        return new double[] {x2, y1, z2};
    }
}
