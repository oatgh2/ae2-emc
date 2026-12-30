package com.ae2emc.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.ae2emc.AE2Emc;
import com.ae2emc.ledger.LedgerView;
import com.ae2emc.menu.EmcAssemblerMenu;

/** Server → client: EMC Assembler history for the open screen. */
public record AssemblerLedgerPayload(int containerId, LedgerView view) implements CustomPacketPayload {
    public static final Type<AssemblerLedgerPayload> TYPE = new Type<>(AE2Emc.id("assembler_ledger"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AssemblerLedgerPayload> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.VAR_INT, AssemblerLedgerPayload::containerId,
                    LedgerView.STREAM_CODEC, AssemblerLedgerPayload::view,
                    AssemblerLedgerPayload::new);

    @Override
    public Type<AssemblerLedgerPayload> type() {
        return TYPE;
    }

    static void handle(AssemblerLedgerPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof EmcAssemblerMenu menu
                && menu.containerId == payload.containerId()) {
            menu.setView(payload.view());
        }
    }
}
