package com.ae2emc.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import com.ae2emc.AE2Emc;
import com.ae2emc.ModRegistries;

@EventBusSubscriber(modid = AE2Emc.MODID, value = Dist.CLIENT)
public final class ModClientScreens {
    private ModClientScreens() {
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistries.EMC_ASSEMBLER_MENU.get(), EmcAssemblerScreen::new);
        event.register(ModRegistries.EMC_READER_MENU.get(), EmcReaderScreen::new);
        event.register(ModRegistries.EMC_DISASSEMBLER_MENU.get(), EmcAssemblerScreen::new);
    }

    @SubscribeEvent
    static void clientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> appeng.api.client.AEKeyRendering.register(com.ae2emc.emc.EmcKeyType.INSTANCE,
                com.ae2emc.emc.EmcKey.class, new EmcKeyRenderHandler()));
    }
}
