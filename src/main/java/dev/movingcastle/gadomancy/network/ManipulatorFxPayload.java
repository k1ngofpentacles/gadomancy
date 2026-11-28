package dev.movingcastle.gadomancy.network;

import dev.movingcastle.gadomancy.Gadomancy;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The node manipulator's one effect packet (the original sent {@code PacketStartAnimation}, {@code PacketTCNodeBolt} and {@code PacketTCWispyLine}
 * to everyone within 32 blocks). {@code kind} says which, {@code pos} where, {@code arg} the primal's index (drain), the pillar's index (bolt and
 * formed) or nothing. The server sends one packet per event, to the players within 32 blocks only; the client side is the chief's
 * {@code ManipulatorFx}.
 */
public record ManipulatorFxPayload(byte kind, BlockPos pos, int arg, BlockPos other) implements CustomPacketPayload {
    /** G4-4: a gate pulse, at {@code pos} (the manipulator or one of its pedestals; the chief draws it blue). */
    public static final byte GATE_PULSE = 5;
    /** G4-4: a bolt from the node to pillar {@code arg} (0 to 3, as {@link #BOLT}) of the gate at {@code pos}. */
    public static final byte GATE_BOLT_PILLAR = 6;
    /** G4-4: a bolt from the node of the gate at {@code pos} to the pedestal at {@code other} (the position only; the end of the bolt is the client's). */
    public static final byte GATE_BOLT_PEDESTAL = 7;
    /** G4-4: an eye was consumed on the pedestal at {@code pos} (original {@code PacketStartAnimation} 4). */
    public static final byte GATE_EYES = 8;
    /** G4-4: the run ended with no labyrinth to open; the gate at {@code pos} fizzles. */
    public static final byte GATE_FIZZLE = 9;
    /** The position field of the packets that name no second block. */
    public static final BlockPos NONE = BlockPos.ZERO;

    public ManipulatorFxPayload(byte kind, BlockPos pos, int arg) {
        this(kind, pos, arg, NONE);
    }

    /** A wisp line from the wand to the pedestal in the colour of primal {@code arg} (original {@code playAspectDrainFromWand}). */
    public static final byte DRAIN = 0;
    /** The runes of the focus and the pillars light (every 16th work tick, original {@code PacketStartAnimation} 3). */
    public static final byte PULSE = 1;
    /** A bolt from the pillar {@code arg} to the node (a quarter of the work ticks). */
    public static final byte BOLT = 2;
    /** The result landed on the node at {@code pos} (original {@code PacketStartAnimation} 4). */
    public static final byte RESULT = 3;
    /** The pillar at {@code pos} formed (runes). */
    public static final byte FORMED = 4;
    /** The original's packet range. */
    public static final double RANGE = 32.0;

    public static final Type<ManipulatorFxPayload> TYPE = new Type<>(Gadomancy.id("manipulator_fx"));
    public static final StreamCodec<ByteBuf, ManipulatorFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, ManipulatorFxPayload::kind, BlockPos.STREAM_CODEC, ManipulatorFxPayload::pos, ByteBufCodecs.VAR_INT, ManipulatorFxPayload::arg,
            BlockPos.STREAM_CODEC, ManipulatorFxPayload::other, ManipulatorFxPayload::new);

    @Override
    public Type<ManipulatorFxPayload> type() {
        return TYPE;
    }

    /** Sends to the players within {@link #RANGE} blocks of {@code at} (nothing is built when there are none). */
    public static void send(ServerLevel level, BlockPos at, byte kind, int arg) {
        send(level, at, kind, arg, NONE);
    }

    public static void send(ServerLevel level, BlockPos at, byte kind, int arg, BlockPos other) {
        PacketDistributor.sendToPlayersNear(level, null, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, RANGE, new ManipulatorFxPayload(kind, at, arg, other));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC,
                (payload, context) -> dev.movingcastle.gadomancy.client.ManipulatorFx.handle(payload));
    }
}
