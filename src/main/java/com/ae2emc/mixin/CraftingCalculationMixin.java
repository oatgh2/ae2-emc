package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.crafting.CraftingCalculation;

import com.ae2emc.pattern.EmcCalculationHolder;
import com.ae2emc.pattern.EmcPermissions;

/** Captures, at construction (caller thread), whether this calculation may use EMC patterns. */
@Mixin(value = CraftingCalculation.class, remap = false)
public abstract class CraftingCalculationMixin implements EmcCalculationHolder {
    @Unique
    private boolean ae2emc$usesEmc;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ae2emc$captureEmcFlag(CallbackInfo ci) {
        this.ae2emc$usesEmc = EmcPermissions.planningWithEmc();
    }

    @Override
    public boolean ae2emc$usesEmc() {
        return ae2emc$usesEmc;
    }
}
