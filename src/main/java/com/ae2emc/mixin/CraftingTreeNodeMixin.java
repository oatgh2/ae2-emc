package com.ae2emc.mixin;

import java.util.Collection;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import appeng.api.crafting.IPatternDetails;
import appeng.crafting.CraftingCalculation;
import appeng.crafting.CraftingTreeNode;
import appeng.crafting.CraftingTreeProcess;

import com.ae2emc.pattern.EmcCalculationHolder;
import com.ae2emc.pattern.EmcPatternDetails;
import com.ae2emc.pattern.EmcPermissions;

/**
 * Only lets AE2 plan an item through an EMC pattern when the calculation was started with "use EMC" and the pattern
 * needing it is marked "may use EMC" (or the item was requested directly).
 */
@Mixin(value = CraftingTreeNode.class, remap = false)
public abstract class CraftingTreeNodeMixin {
    @Shadow
    @Final
    private CraftingCalculation job;

    @Shadow
    @Final
    private CraftingTreeProcess parent;

    @ModifyExpressionValue(method = "buildChildPatterns", at = @At(value = "INVOKE",
            target = "Lappeng/api/networking/crafting/ICraftingService;getCraftingFor(Lappeng/api/stacks/AEKey;)Ljava/util/Collection;"))
    private Collection<IPatternDetails> ae2emc$filterEmcPatterns(Collection<IPatternDetails> patterns) {
        boolean hasEmc = false;
        for (var p : patterns) {
            if (p instanceof EmcPatternDetails) {
                hasEmc = true;
                break;
            }
        }
        if (!hasEmc || ae2emc$emcAllowedHere()) {
            return patterns;
        }
        return patterns.stream().filter(p -> !(p instanceof EmcPatternDetails)).toList();
    }

    private boolean ae2emc$emcAllowedHere() {
        if (!(job instanceof EmcCalculationHolder holder) || !holder.ae2emc$usesEmc()) {
            return false;
        }
        return parent == null
                || EmcPermissions.isEmcAllowed(((CraftingTreeProcessAccessor) parent).ae2emc$getDetails());
    }
}
