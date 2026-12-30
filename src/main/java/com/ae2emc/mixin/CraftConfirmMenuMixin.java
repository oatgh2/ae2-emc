package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.stacks.AEKey;
import appeng.menu.guisync.GuiSync;
import appeng.menu.me.crafting.CraftConfirmMenu;

import com.ae2emc.pattern.EmcPlanCost;
import com.ae2emc.pattern.EmcPlanCostHolder;

/** Syncs to the client how much EMC the crafting plan shown in the confirm screen will spend. */
@Mixin(value = CraftConfirmMenu.class, remap = false)
public abstract class CraftConfirmMenuMixin implements EmcPlanCostHolder {
    @Unique
    @GuiSync(7342)
    public long ae2emc$planEmcCost = 0;

    @Shadow
    private ICraftingPlan result;

    @Inject(method = "planJob", at = @At("HEAD"))
    private void ae2emc$resetCost(AEKey what, int amount, CalculationStrategy strategy,
            CallbackInfoReturnable<Boolean> cir) {
        ae2emc$planEmcCost = 0;
    }

    /** A plan finished and is about to be sent to the client. */
    @Inject(method = "broadcastChanges", at = @At(value = "INVOKE",
            target = "Lappeng/menu/me/crafting/CraftConfirmMenu;sendPacketToClient(Lappeng/core/network/ClientboundPacket;)V"))
    private void ae2emc$onPlanReady(CallbackInfo ci) {
        ae2emc$planEmcCost = result != null ? EmcPlanCost.of(result) : 0;
    }

    @Override
    public long ae2emc$getPlanEmcCost() {
        return ae2emc$planEmcCost;
    }
}
