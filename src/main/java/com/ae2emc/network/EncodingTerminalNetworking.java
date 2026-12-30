package com.ae2emc.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.ae2emc.AE2Emc;

@EventBusSubscriber(modid = AE2Emc.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class EncodingTerminalNetworking {
    private EncodingTerminalNetworking() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(SetEmcModePayload.TYPE, SetEmcModePayload.STREAM_CODEC, SetEmcModePayload::handle);
    }
}
