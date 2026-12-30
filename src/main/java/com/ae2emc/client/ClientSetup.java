package com.ae2emc.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import appeng.api.client.AEKeyRendering;

import com.ae2emc.AE2Emc;
import com.ae2emc.emc.EmcKey;
import com.ae2emc.emc.EmcKeyType;

/**
 * Client-only setup: registers the AE2 render handler for the EMC key.
 */
// FMLClientSetupEvent is a mod-bus event; NeoForge 21.1 routes it automatically (the `bus` attribute is deprecated).
@EventBusSubscriber(modid = AE2Emc.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AEKeyRendering.register(EmcKeyType.INSTANCE, EmcKey.class,
                new EmcKeyRenderHandler()));
    }
}
