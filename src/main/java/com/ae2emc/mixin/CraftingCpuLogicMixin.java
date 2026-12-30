package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.level.Level;

import appeng.api.networking.energy.IEnergyService;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.me.service.CraftingService;

import com.ae2emc.emc.CraftRequester;

/** Exposes the requesting player of the executing job to crafting machines (see {@link CraftRequester}). */
@Mixin(value = CraftingCpuLogic.class, remap = false)
public abstract class CraftingCpuLogicMixin {
    @Shadow
    private ExecutingCraftingJob job;

    @Inject(method = "executeCrafting", at = @At("HEAD"))
    private void ae2emc$setRequester(int maxPatterns, CraftingService craftingService, IEnergyService energyService,
            Level level, CallbackInfoReturnable<Integer> cir) {
        if (job == null) {
            CraftRequester.set(null, null);
        } else {
            var accessor = (ExecutingCraftingJobAccessor) job;
            var output = accessor.ae2emc$getFinalOutput();
            CraftRequester.set(accessor.ae2emc$getPlayerId(), output == null ? null : output.what());
        }
    }

    @Inject(method = "executeCrafting", at = @At("RETURN"))
    private void ae2emc$clearRequester(int maxPatterns, CraftingService craftingService,
            IEnergyService energyService, Level level, CallbackInfoReturnable<Integer> cir) {
        CraftRequester.clear();
    }
}
