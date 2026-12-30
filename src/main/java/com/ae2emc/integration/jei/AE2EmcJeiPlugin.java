package com.ae2emc.integration.jei;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

import com.ae2emc.AE2Emc;
import com.ae2emc.ModRegistries;

/**
 * JEI integration. AE2 19.x has no JEI plugin of its own (only EMI/REI), so this also adds recipe transfer from JEI
 * into AE2's Pattern Encoding Terminal — which, together with the "Use EMC" toggle, lets you encode EMC patterns
 * straight from JEI.
 */
@JeiPlugin
public class AE2EmcJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = AE2Emc.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addUniversalRecipeTransferHandler(
                new EncodingTerminalTransferHandler(registration.getTransferHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addItemStackInfo(new ItemStack(ModRegistries.EMC_ASSEMBLER_ITEM.get()),
                Component.translatable("ae2emc.jei.info.emc_assembler"));
        registration.addItemStackInfo(new ItemStack(ModRegistries.EMC_READER_ITEM.get()),
                Component.translatable("ae2emc.reader.jei"));
        registration.addItemStackInfo(new ItemStack(ModRegistries.EMC_DISASSEMBLER_ITEM.get()),
                Component.translatable("ae2emc.disassembler.jei"));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        // A blank EMC pattern (without a wrapped recipe) is meaningless; patterns are made in the encoding terminal.
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
                List.of(new ItemStack(ModRegistries.EMC_PATTERN.get())));
    }
}
