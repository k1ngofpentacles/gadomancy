package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.particle.ParticleSheet;
import com.leclowndu93150.thaumaturge.client.particle.TTParticleLayers;
import com.leclowndu93150.thaumaturge.client.particle.TTParticleSheets;
import dev.movingcastle.gadomancy.emitter.EnervationEmitterEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The Enervation Field Emitter's effects, called from the block entity's client ticker while the range is above 0 and nowhere else (original
 * {@code TileBlockProtector.java:112-147, 149-200}, LGPL): pale wisps rising from the small jar, larger as the range grows, and now and then a
 * wisp on the surface of every living thing in the field that is not a player. The wisp is TC4's {@code FXWisp} type 6 (near white, shrinking,
 * rising: {@code wispFX3}); the host's {@code wispy_mote} sheet (its round TC4 wisp glow) draws it through our unregistered {@link PylonFxParticle}. Nothing is spawned or
 * scanned beyond {@link #RANGE} blocks from the camera.
 */
public final class EmitterFx {
    private static final ParticleSheet WISP = TTParticleSheets.sheet("wispy_mote");
    /** TC4 hid its wisps beyond 50 blocks (25 on fast graphics); the field itself reaches 15. */
    private static final double RANGE = 50.0;
    /** The host sheet's glow fills about two fifths of its cell, TC4's filled it: the quad is drawn larger so the glow is the original's size. */
    private static final float SHEET_SCALE = 2.5F;

    private EmitterFx() {
    }

    public static void tick(Level level, BlockPos pos, int range) {
        Minecraft mc = Minecraft.getInstance();
        if (!(level instanceof ClientLevel cl) || mc.isPaused() || mc.gameRenderer == null) {
            return;
        }
        double reach = RANGE + range;
        if (mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > reach * reach) {
            return;
        }
        RandomSource r = cl.random;
        // Thaumcraft.proxy.particleCount(base): 0 on minimal particles, base on decreased, twice base on all.
        ParticleStatus status = mc.options.particles().get();
        int count = status == ParticleStatus.MINIMAL ? 0 : status == ParticleStatus.DECREASED ? 1 : 2;
        float sizeMod = 1.0F - (float) range / EnervationEmitterEntity.MAX_RANGE;
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.68;
        double z = pos.getZ() + 0.5;
        if (r.nextInt(9 - 2 * count) == 0) {
            wisp(cl, r, x, y, z, pos.getX() + 0.3F + r.nextFloat() * 0.4F, pos.getZ() + 0.3F + r.nextFloat() * 0.4F, 0.3F - 0.15F * sizeMod, -0.025F);
        }
        if (r.nextInt(15 - 4 * count) == 0) {
            wisp(cl, r, x, y, z, pos.getX() + 0.4F + r.nextFloat() * 0.2F, pos.getZ() + 0.4F + r.nextFloat() * 0.2F, 0.2F - 0.15F * sizeMod, -0.02F);
        }
        // The same cube as EnervationEmitterEntity.zone(), from the range the block state carries.
        AABB zone = new AABB(pos.getX() - range, pos.getY() - range, pos.getZ() - range, pos.getX() + range, pos.getY() + range, pos.getZ() + range);
        for (LivingEntity entity : cl.getEntitiesOfClass(LivingEntity.class, zone, e -> !(e instanceof Player))) {
            if (r.nextInt(20) == 0) {
                onEntity(cl, r, entity.getBoundingBox());
            }
        }
    }

    /**
     * Original {@code spawnEntityParticles}: a random point of the entity's box pushed onto one of five faces (never the bottom). The height is
     * drawn from the box's width, as the original wrote it, so on a tall mob the wisps keep to the lower part unless the top face is picked.
     */
    private static void onEntity(ClientLevel cl, RandomSource r, AABB box) {
        double width = box.maxX - box.minX;
        double px = r.nextDouble() * width + box.minX;
        double py = r.nextDouble() * width + box.minY;
        double pz = r.nextDouble() * width + box.minZ;
        switch (r.nextInt(5)) {
            case 0 -> px = box.maxX;
            case 1 -> py = box.maxY;
            case 2 -> pz = box.maxZ;
            case 3 -> px = box.minX;
            default -> pz = box.minZ;
        }
        wisp(cl, r, px, py, pz, px + r.nextFloat() * 0.2F, pz + r.nextFloat() * 0.2F, 0.2F, -0.02F);
    }

    /**
     * TC4 {@code wispFX3(x, y, z, tx, y, tz, size, 6, shrink, gravity)}: drifts toward the target over its life (36 to 51 ticks), rises by
     * {@code 0.04 * -gravity} a tick, shrinks to nothing. {@code FXWisp} drew a quad of half width {@code 0.5 * size * (1 to 2)}.
     */
    private static void wisp(ClientLevel cl, RandomSource r, double x, double y, double z, double tx, double tz, float size, float gravity) {
        int life = (int) (36.0F / (0.7F + r.nextFloat() * 0.3F));
        float half = 0.5F * size * (1.0F + r.nextFloat()) * SHEET_SCALE;
        float c = 0.8F + r.nextFloat() * 0.2F;
        Minecraft.getInstance().particleEngine.add(PylonFxParticle.wisp(cl, x, y, z, (tx - x) / life, (tz - z) / life, life, half,
                c, 0.8F + r.nextFloat() * 0.2F, 0.8F + r.nextFloat() * 0.2F, WISP, TTParticleLayers.additiveSoft(WISP)).lift(-0.04 * gravity));
    }
}
