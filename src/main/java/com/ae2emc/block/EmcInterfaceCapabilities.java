package com.ae2emc.block;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import appeng.api.AECapabilities;

import com.ae2emc.AE2Emc;
import com.ae2emc.ModRegistries;

/**
 * Exposes the EMC Interface to AE2: cable connections (in-world grid node host) and pattern providers (crafting
 * machine).
 */
@EventBusSubscriber(modid = AE2Emc.MODID) // mod bus is auto-detected for IModBusEvent
public final class EmcInterfaceCapabilities {
    private EmcInterfaceCapabilities() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ModRegistries.EMC_INTERFACE_BE.get(),
                (be, context) -> be);
        event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE, ModRegistries.EMC_INTERFACE_BE.get(),
                (be, side) -> be);
    }
}
