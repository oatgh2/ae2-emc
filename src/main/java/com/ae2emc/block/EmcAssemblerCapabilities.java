package com.ae2emc.block;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import appeng.api.AECapabilities;

import com.ae2emc.AE2Emc;
import com.ae2emc.ModRegistries;

/** Exposes the EMC Assembler as an AE2 crafting machine on every side. */
@EventBusSubscriber(modid = AE2Emc.MODID)
public final class EmcAssemblerCapabilities {
    private EmcAssemblerCapabilities() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,
                ModRegistries.EMC_READER_BE.get(), (be, context) -> be);
        event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,
                ModRegistries.EMC_DISASSEMBLER_BE.get(), (be, context) -> be);
        event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE, ModRegistries.EMC_ASSEMBLER_BE.get(),
                (be, side) -> be);
    }
}
