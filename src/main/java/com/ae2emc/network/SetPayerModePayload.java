package com.ae2emc.network;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.ae2emc.AE2Emc;
import com.ae2emc.block.PayerMode;
import com.ae2emc.menu.EmcAssemblerMenu;

/** Client → server: change whose EMC the assembler spends (owner only, checked on the server). */
public record SetPayerModePayload(int containerId, int mode) implements CustomPacketPayload {
    public static final Type<SetPayerModePayload> TYPE = new Type<>(AE2Emc.id("set_payer_mode"));
    public static final StreamCodec<ByteBuf, SetPayerModePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetPayerModePayload::containerId,
            ByteBufCodecs.VAR_INT, SetPayerModePayload::mode,
            SetPayerModePayload::new);

    @Override
    public Type<SetPayerModePayload> type() {
        return TYPE;
    }

    static void handle(SetPayerModePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer sp && sp.containerMenu instanceof EmcAssemblerMenu menu
                && menu.containerId == payload.containerId()) {
            menu.setPayerMode(sp, PayerMode.byOrdinal(payload.mode()));
        }
    }
}
