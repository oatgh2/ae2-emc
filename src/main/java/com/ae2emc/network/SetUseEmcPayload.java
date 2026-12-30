package com.ae2emc.network;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import appeng.menu.me.crafting.CraftConfirmMenu;

import com.ae2emc.AE2Emc;
import com.ae2emc.pattern.EmcConfirmHolder;

/** Client → server: the player chose (or un-chose) to generate missing ingredients with EMC in the crafting plan. */
@EventBusSubscriber(modid = AE2Emc.MODID)
public record SetUseEmcPayload(int containerId, boolean useEmc) implements CustomPacketPayload {
    public static final Type<SetUseEmcPayload> TYPE = new Type<>(AE2Emc.id("set_use_emc"));
    public static final StreamCodec<ByteBuf, SetUseEmcPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetUseEmcPayload::containerId,
            ByteBufCodecs.BOOL, SetUseEmcPayload::useEmc,
            SetUseEmcPayload::new);

    @Override
    public Type<SetUseEmcPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("ae2emc_plan").playToServer(TYPE, STREAM_CODEC, SetUseEmcPayload::handle);
    }

    private static void handle(SetUseEmcPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof CraftConfirmMenu menu
                && menu.containerId == payload.containerId()
                && menu instanceof EmcConfirmHolder holder) {
            holder.ae2emc$setUseEmc(payload.useEmc());
        }
    }
}
