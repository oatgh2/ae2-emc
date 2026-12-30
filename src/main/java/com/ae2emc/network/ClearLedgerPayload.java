package com.ae2emc.network;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.ae2emc.AE2Emc;
import com.ae2emc.menu.EmcAssemblerMenu;

/** Client → server: clear the EMC Assembler history (owner or operator only, checked on the server). */
public record ClearLedgerPayload(int containerId) implements CustomPacketPayload {
    public static final Type<ClearLedgerPayload> TYPE = new Type<>(AE2Emc.id("clear_ledger"));
    public static final StreamCodec<ByteBuf, ClearLedgerPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT
            .map(ClearLedgerPayload::new, ClearLedgerPayload::containerId);

    @Override
    public Type<ClearLedgerPayload> type() {
        return TYPE;
    }

    static void handle(ClearLedgerPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer sp && sp.containerMenu instanceof EmcAssemblerMenu menu
                && menu.containerId == payload.containerId()) {
            menu.clearLedger(sp);
        }
    }
}
