package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.client.effect.instance.BoltInstance;
import com.leclowndu93150.thaumaturge.client.effect.manager.BeamManager;
import dev.movingcastle.gadomancy.familiar.FamiliarBolts;
import dev.movingcastle.gadomancy.network.FamiliarBoltPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The familiar's bolt on the client (original {@code FamiliarHandlerClient.processBoltPacket}, {@code :32-66}, LGPL): from the familiar's
 * current orbit position, {@code 1.22} above it (and {@code 0.2} more when the viewer is not the wearer), to the target; skipped when the wearer
 * is more than 32 blocks from the local player. The host draws it ({@code BoltInstance}, as the claw's and the manipulator's bolts).
 */
public final class FamiliarBoltFx {
    /** The original's squared-distance cut ({@code :34}). */
    private static final double MAX_DISTANCE_SQR = 1024.0;
    /** The extra height for a viewer who is not the wearer ({@code :39-41}). */
    private static final double OTHER_VIEWER_LIFT = 0.2;

    private FamiliarBoltFx() {
    }

    public static void handle(FamiliarBoltPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !(mc.level.getEntity(payload.owner()) instanceof LivingEntity owner)) {
            return;
        }
        if (owner.distanceToSqr(mc.player) > MAX_DISTANCE_SQR) {
            return;
        }
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 fam = FamiliarRenderer.orbit(owner, mc.level.getGameTime() + pt, pt);
        double y = fam.y + FamiliarBolts.ORIGIN_HEIGHT + (owner == mc.player ? 0.0 : OTHER_VIEWER_LIFT);
        FamiliarBolts.Kind kind = FamiliarBolts.Kind.byId(payload.kind());
        BeamManager.addBolt(new BoltInstance(new Vec3(fam.x, y, fam.z), payload.target(), kind.rgb(), FamiliarBolts.WIDTH, null));
    }
}
