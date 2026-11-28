package dev.movingcastle.gadomancy.network;

import dev.movingcastle.gadomancy.Gadomancy;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The growing node's one effect packet (the original sent {@code PacketTCNodeBolt}, {@code PacketStartAnimation} and {@code PacketAnimationAbsorb} to
 * everyone within 32 blocks). {@code kind} says which; {@code from} and {@code to} are world points (what each kind means is on its constant); {@code arg}
 * is the block state id for {@link #ABSORB_BLOCK}. The server sends one packet per event, to the players within 32 blocks only; the client side is the
 * chief's {@code client/GrowingNodeFx}, whose methods are empty until the look work.
 */
public record GrowingNodeFxPayload(byte kind, Vec3 from, Vec3 to, int arg) implements CustomPacketPayload {
    /** A TC4 node bolt, type 0, from the node's centre {@code from} to the zapped entity's head {@code to} (a zap, and the explosion's damage bolts). */
    public static final byte ZAP = 0;
    /**
     * A drain: the original's bolt from the growing node's centre {@code from} to the prey node's centre {@code to}
     * ({@code PacketTCNodeBolt(ox, oy, oz, fx, fy, fz)}) and the 7-tick block-crumb absorb with the same two ends
     * ({@code PacketAnimationAbsorb(ox, oy, oz, fx, fy, fz, 7)}).
     */
    public static final byte DRAIN = 1;
    /** Random vortex lightning at the node {@code from}: a bolt from its centre to {@code to}, a point near it (original {@code PacketStartAnimation} 1). */
    public static final byte VORTEX_LIGHTNING = 2;
    /** A TC4 burst at the node {@code from} (original {@code PacketStartAnimation} 2). */
    public static final byte BURST = 3;
    /** A block the explosion eats: crumbs from the block's centre {@code to} into the node {@code from}, 7 ticks (original {@code PacketAnimationAbsorb}); {@code arg} is its block state. */
    public static final byte ABSORB_BLOCK = 4;
    /** The original's packet range. */
    public static final double RANGE = 32.0;

    public static final Type<GrowingNodeFxPayload> TYPE = new Type<>(Gadomancy.id("growing_node_fx"));
    private static final StreamCodec<ByteBuf, Vec3> VEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, GrowingNodeFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, GrowingNodeFxPayload::kind, VEC, GrowingNodeFxPayload::from, VEC, GrowingNodeFxPayload::to,
            ByteBufCodecs.VAR_INT, GrowingNodeFxPayload::arg, GrowingNodeFxPayload::new);

    @Override
    public Type<GrowingNodeFxPayload> type() {
        return TYPE;
    }

    /** Sends to the players within {@link #RANGE} blocks of the node (the original's target point was the node's block). */
    public static void send(ServerLevel level, BlockPos node, byte kind, Vec3 from, Vec3 to, int arg) {
        PacketDistributor.sendToPlayersNear(level, null, node.getX() + 0.5, node.getY() + 0.5, node.getZ() + 0.5, RANGE,
                new GrowingNodeFxPayload(kind, from, to, arg));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC,
                (payload, context) -> dev.movingcastle.gadomancy.client.GrowingNodeFx.handle(payload));
    }
}
