package com.ae2emc.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.ae2emc.AE2Emc;

/** Registers AE2 EMC's network payloads (mod bus event, routed automatically). */
@EventBusSubscriber(modid = AE2Emc.MODID)
public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(PROTOCOL_VERSION);
        // Handlers run on the main (server) thread by default
        registrar.playToServer(EncodeEmcPatternPayload.TYPE, EncodeEmcPatternPayload.STREAM_CODEC,
                EmcPatternEncoding::handle);
        registrar.playToServer(SetEmcAllowedPayload.TYPE, SetEmcAllowedPayload.STREAM_CODEC,
                SetEmcAllowedPayload::handle);
        registrar.playToClient(AssemblerLedgerPayload.TYPE, AssemblerLedgerPayload.STREAM_CODEC,
                AssemblerLedgerPayload::handle);
        registrar.playToServer(SetPayerModePayload.TYPE, SetPayerModePayload.STREAM_CODEC,
                SetPayerModePayload::handle);
        registrar.playToClient(ReaderStatePayload.TYPE, ReaderStatePayload.STREAM_CODEC, ReaderStatePayload::handle);
        registrar.playToServer(SetReaderModePayload.TYPE, SetReaderModePayload.STREAM_CODEC,
                SetReaderModePayload::handle);
        registrar.playToServer(BurnItemsPayload.TYPE, BurnItemsPayload.STREAM_CODEC, BurnItemsPayload::handle);
        registrar.playToServer(ClearLedgerPayload.TYPE, ClearLedgerPayload.STREAM_CODEC, ClearLedgerPayload::handle);
        registrar.playToClient(PlanEmcCostsPayload.TYPE, PlanEmcCostsPayload.STREAM_CODEC,
                (payload, context) -> com.ae2emc.client.PlanEmcCosts.handle(payload, context));
    }
}
