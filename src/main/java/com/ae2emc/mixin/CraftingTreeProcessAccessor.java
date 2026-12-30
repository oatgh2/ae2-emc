package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import appeng.api.crafting.IPatternDetails;
import appeng.crafting.CraftingTreeProcess;

@Mixin(value = CraftingTreeProcess.class, remap = false)
public interface CraftingTreeProcessAccessor {
    @Accessor("details")
    IPatternDetails ae2emc$getDetails();
}
