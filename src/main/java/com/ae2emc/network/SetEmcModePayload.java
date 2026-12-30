package com.ae2emc.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import appeng.menu.me.items.PatternEncodingTermMenu;

import com.ae2emc.AE2Emc;
import com.ae2emc.pattern.EmcModeHolder;

/** Client -> server: toggles the "Use EMC" mode of the open Pattern Encoding Terminal menu. */
public record SetEmcModePayload(int containerId, boolean emcMode) implements CustomPacketPayload {

    public static final Type<SetEmcModePayload> TYPE = new Type<>(AE2Emc.id("set_emc_mode"));

    public static final StreamCodec<FriendlyByteBuf, SetEmcModePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetEmcModePayload::containerId,
            ByteBufCodecs.BOOL, SetEmcModePayload::emcMode,
            SetEmcModePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetEmcModePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (player.containerMenu instanceof PatternEncodingTermMenu menu
                && menu.containerId == payload.containerId()
                && menu instanceof EmcModeHolder holder) {
            holder.ae2emc$setEmcMode(payload.emcMode());
        }
    }
}
