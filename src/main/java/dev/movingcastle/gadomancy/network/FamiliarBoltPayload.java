package dev.movingcastle.gadomancy.network;

import dev.movingcastle.gadomancy.Gadomancy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * One familiar bolt (original {@code PacketFamiliarBolt}, LGPL, Makeo and the Gadomancy team: target x/y/z, bolt type, owner). The server sends
 * it to the players within 16 blocks of the wearer ({@code FamiliarController.attack}); the client draws the bolt from the familiar's current
 * orbit position ({@code client/FamiliarBoltFx}), skipping it when the wearer is more than 32 blocks from the local player. The wearer is sent as
 * an entity id; {@code kind} is the original's bolt type id ({@code familiar/FamiliarBolts.Kind#id}).
 */
public record FamiliarBoltPayload(int owner, byte kind, Vec3 target) implements CustomPacketPayload {
    /** The original's {@code TargetPoint} radius around the owner. */
    public static final double RANGE = 16.0;

    public static final Type<FamiliarBoltPayload> TYPE = new Type<>(Gadomancy.id("familiar_bolt"));
    private static final StreamCodec<ByteBuf, Vec3> VEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, FamiliarBoltPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FamiliarBoltPayload::owner, ByteBufCodecs.BYTE, FamiliarBoltPayload::kind, VEC, FamiliarBoltPayload::target,
            FamiliarBoltPayload::new);

    @Override
    public Type<FamiliarBoltPayload> type() {
        return TYPE;
    }

    /** Sends the bolt to the players near the wearer (the wearer included). */
    public static void send(ServerPlayer wearer, byte kind, Vec3 target) {
        PacketDistributor.sendToPlayersNear(wearer.serverLevel(), null, wearer.getX(), wearer.getY(), wearer.getZ(), RANGE,
                new FamiliarBoltPayload(wearer.getId(), kind, target));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC,
                (payload, context) -> dev.movingcastle.gadomancy.client.FamiliarBoltFx.handle(payload));
    }
}
