package com.ae2emc.mixin;

import java.util.concurrent.Future;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.menu.guisync.GuiSync;
import appeng.menu.me.crafting.CraftConfirmMenu;

import com.ae2emc.AE2Emc;
import com.ae2emc.pattern.EmcConfirmHolder;
import com.ae2emc.pattern.EmcPermissions;
import com.ae2emc.pattern.EmcPlanCost;

/**
 * Crafting plan screen: when the normal plan is missing items, calculate an alternative that may use EMC patterns in
 * the background and offer it ("Use EMC?" + cost). Choosing it recalculates the plan with EMC.
 */
@Mixin(value = CraftConfirmMenu.class, remap = false)
public abstract class CraftConfirmMenuMixin implements EmcConfirmHolder {
    @Unique
    @GuiSync(7340)
    public boolean ae2emc$useEmc = false;

    @Unique
    @GuiSync(7341)
    public boolean ae2emc$emcOffered = false;

    @Unique
    @GuiSync(7342)
    public long ae2emc$emcCost = 0;

    @Unique
    @Nullable
    private Future<ICraftingPlan> ae2emc$probe;

    @Shadow
    private AEKey whatToCraft;

    @Shadow
    private int amount;

    @Shadow
    private ICraftingPlan result;

    @Shadow
    private IGrid getGrid() {
        throw new AssertionError();
    }

    @Shadow
    private IActionSource getActionSrc() {
        throw new AssertionError();
    }

    @Shadow
    public abstract void replan();

    // --- planning ------------------------------------------------------------------------------------------------

    @Inject(method = "planJob", at = @At("HEAD"))
    private void ae2emc$beforePlan(AEKey what, int amount, CalculationStrategy strategy,
            CallbackInfoReturnable<Boolean> cir) {
        ae2emc$cancelProbe();
        if (!ae2emc$useEmc) {
            ae2emc$emcOffered = false;
            ae2emc$emcCost = 0;
        }
        EmcPermissions.beginPlanning(ae2emc$useEmc);
    }

    @Inject(method = "planJob", at = @At("RETURN"))
    private void ae2emc$afterPlan(AEKey what, int amount, CalculationStrategy strategy,
            CallbackInfoReturnable<Boolean> cir) {
        EmcPermissions.endPlanning();
    }

    /** A plan finished and is about to be sent to the client. */
    @Inject(method = "broadcastChanges", at = @At(value = "INVOKE",
            target = "Lappeng/menu/me/crafting/CraftConfirmMenu;sendPacketToClient(Lappeng/core/network/ClientboundPacket;)V"))
    private void ae2emc$onPlanReady(CallbackInfo ci) {
        if (result == null) {
            return;
        }
        if (ae2emc$useEmc) {
            ae2emc$emcCost = EmcPlanCost.of(result);
            ae2emc$emcOffered = true;
        } else if (result.simulation() && whatToCraft != null) {
            AE2Emc.LOGGER.debug("Plan for {} is missing items, probing an EMC alternative", whatToCraft);
            ae2emc$startProbe();
        }
    }

    @Inject(method = "broadcastChanges", at = @At("HEAD"))
    private void ae2emc$pollProbe(CallbackInfo ci) {
        var probe = ae2emc$probe;
        if (probe == null || !probe.isDone()) {
            return;
        }
        ae2emc$probe = null;
        try {
            long cost = EmcPlanCost.of(probe.get());
            AE2Emc.LOGGER.debug("EMC plan probe for {}: cost {}", whatToCraft, cost);
            ae2emc$emcOffered = cost > 0;
            ae2emc$emcCost = cost;
        } catch (Exception e) {
            AE2Emc.LOGGER.debug("EMC plan probe failed", e);
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void ae2emc$onRemoved(Player player, CallbackInfo ci) {
        ae2emc$cancelProbe();
    }

    @Unique
    private void ae2emc$startProbe() {
        var grid = getGrid();
        var player = ((CraftConfirmMenu) (Object) this).getPlayer();
        if (grid == null) {
            return;
        }
        EmcPermissions.beginPlanning(true);
        try {
            ae2emc$probe = grid.getCraftingService().beginCraftingCalculation(player.level(),
                    () -> getActionSrc(), whatToCraft, amount, CalculationStrategy.CRAFT_LESS);
        } finally {
            EmcPermissions.endPlanning();
        }
    }

    @Unique
    private void ae2emc$cancelProbe() {
        if (ae2emc$probe != null) {
            ae2emc$probe.cancel(true);
            ae2emc$probe = null;
        }
    }

    // --- EmcConfirmHolder -----------------------------------------------------------------------------------------

    @Override
    public boolean ae2emc$isUseEmc() {
        return ae2emc$useEmc;
    }

    @Override
    public void ae2emc$setUseEmc(boolean useEmc) {
        if (this.ae2emc$useEmc == useEmc) {
            return;
        }
        this.ae2emc$useEmc = useEmc;
        replan();
    }

    @Override
    public boolean ae2emc$isEmcOffered() {
        return ae2emc$emcOffered;
    }

    @Override
    public long ae2emc$getEmcCost() {
        return ae2emc$emcCost;
    }
}
