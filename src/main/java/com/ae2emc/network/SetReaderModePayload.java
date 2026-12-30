package com.ae2emc.network;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.ae2emc.AE2Emc;
import com.ae2emc.block.PayerMode;
import com.ae2emc.reader.EmcReaderMenu;

/** Client → server: change whose EMC the reader shows (owner only, checked on the server). */
public record SetReaderModePayload(int containerId, int mode) implements CustomPacketPayload {
    public static final Type<SetReaderModePayload> TYPE = new Type<>(AE2Emc.id("set_reader_mode"));
    public static final StreamCodec<ByteBuf, SetReaderModePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetReaderModePayload::containerId,
            ByteBufCodecs.VAR_INT, SetReaderModePayload::mode,
            SetReaderModePayload::new);

    @Override
    public Type<SetReaderModePayload> type() {
        return TYPE;
    }

    static void handle(SetReaderModePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer sp && sp.containerMenu instanceof EmcReaderMenu menu
                && menu.containerId == payload.containerId()) {
            menu.setMode(sp, PayerMode.byOrdinal(payload.mode()));
        }
    }
}
