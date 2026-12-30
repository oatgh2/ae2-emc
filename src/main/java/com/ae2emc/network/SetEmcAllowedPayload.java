package com.ae2emc.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import appeng.menu.me.items.PatternEncodingTermMenu;

import com.ae2emc.AE2Emc;
import com.ae2emc.pattern.EmcToggleHolder;

/** Client -> server: sets the "May use EMC" toggle of the open Pattern Encoding Terminal menu. */
public record SetEmcAllowedPayload(int containerId, boolean allowed) implements CustomPacketPayload {

    public static final Type<SetEmcAllowedPayload> TYPE = new Type<>(AE2Emc.id("set_emc_allowed"));

    public static final StreamCodec<FriendlyByteBuf, SetEmcAllowedPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetEmcAllowedPayload::containerId,
            ByteBufCodecs.BOOL, SetEmcAllowedPayload::allowed,
            SetEmcAllowedPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetEmcAllowedPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (player.containerMenu instanceof PatternEncodingTermMenu menu
                && menu.containerId == payload.containerId()
                && menu instanceof EmcToggleHolder holder) {
            holder.ae2emc$setEmcAllowed(payload.allowed());
        }
    }
}
