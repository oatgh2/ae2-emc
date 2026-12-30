package com.ae2emc.network;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.ae2emc.AE2Emc;
import com.ae2emc.disassembler.BurnHolder;

/** Client → server: burn {@code amount} of the item shown in the open amount window. */
public record BurnItemsPayload(int containerId, long amount) implements CustomPacketPayload {
    public static final Type<BurnItemsPayload> TYPE = new Type<>(AE2Emc.id("burn_items"));
    public static final StreamCodec<ByteBuf, BurnItemsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BurnItemsPayload::containerId,
            ByteBufCodecs.VAR_LONG, BurnItemsPayload::amount,
            BurnItemsPayload::new);

    @Override
    public Type<BurnItemsPayload> type() {
        return TYPE;
    }

    static void handle(BurnItemsPayload payload, IPayloadContext context) {
        if (payload.amount() > 0 && context.player() instanceof ServerPlayer sp
                && sp.containerMenu.containerId == payload.containerId()
                && sp.containerMenu instanceof BurnHolder holder) {
            holder.ae2emc$burn(sp, payload.amount());
        }
    }
}
