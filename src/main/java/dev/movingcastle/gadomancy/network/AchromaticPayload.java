package dev.movingcastle.gadomancy.network;

import dev.movingcastle.gadomancy.Gadomancy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells clients tracking a player that the player gained or lost Achromatic (a client only knows its own effects). */
public record AchromaticPayload(int entityId, boolean on) implements CustomPacketPayload {
    public static final Type<AchromaticPayload> TYPE = new Type<>(Gadomancy.id("achromatic"));
    public static final StreamCodec<ByteBuf, AchromaticPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AchromaticPayload::entityId, ByteBufCodecs.BOOL, AchromaticPayload::on, AchromaticPayload::new);

    @Override
    public Type<AchromaticPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC,
                (payload, context) -> dev.movingcastle.gadomancy.client.AchromaticClient.handle(payload));
    }
}
