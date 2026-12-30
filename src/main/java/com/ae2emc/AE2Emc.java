package com.ae2emc;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

import appeng.api.stacks.AEKeyType;

import com.ae2emc.emc.EmcKeyType;

@Mod(AE2Emc.MODID)
public class AE2Emc {
    public static final String MODID = "ae2emc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AE2Emc(IEventBus modEventBus, ModContainer modContainer) {
        ModRegistries.register(modEventBus);
        modEventBus.addListener(AE2Emc::registerKeyType);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static void registerKeyType(RegisterEvent event) {
        event.register(AEKeyType.REGISTRY_KEY, EmcKeyType.ID, () -> EmcKeyType.INSTANCE);
    }
}
