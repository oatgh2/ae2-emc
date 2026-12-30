package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import appeng.crafting.execution.ExecutingCraftingJob;

@Mixin(value = ExecutingCraftingJob.class, remap = false)
public interface ExecutingCraftingJobAccessor {
    @Accessor("playerId")
    Integer ae2emc$getPlayerId();

    @org.spongepowered.asm.mixin.gen.Accessor("finalOutput")
    appeng.api.stacks.GenericStack ae2emc$getFinalOutput();
}
