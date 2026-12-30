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

import com.ae2emc.network.PlanEmcCostsPayload;
import com.ae2emc.pattern.EmcPatternDetails;
import com.ae2emc.pattern.EmcPlanCost;
import com.ae2emc.emc.EmcHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import com.ae2emc.pattern.EmcPlanCostHolder;

/** Syncs to the client how much EMC the crafting plan shown in the confirm screen will spend. */
@Mixin(value = CraftConfirmMenu.class, remap = false)
public abstract class CraftConfirmMenuMixin implements EmcPlanCostHolder {
    @Unique
    @GuiSync(7342)
    public long ae2emc$planEmcCost = 0;

    @Unique
    @GuiSync(7343)
    public long ae2emc$availableEmc = 0;

    @Shadow
    private ICraftingPlan result;

    @Shadow
    private appeng.api.networking.IGrid getGrid() {
        throw new AssertionError();
    }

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
        var self = (CraftConfirmMenu) (Object) this;
        ae2emc$availableEmc = ae2emc$planEmcCost > 0 && self.getPlayer() instanceof ServerPlayer sp
                ? com.ae2emc.pattern.EmcPlanFunds.available(getGrid(), result, sp)
                : 0;
        var entries = new java.util.ArrayList<PlanEmcCostsPayload.Entry>();
        if (result != null) {
            for (var e : result.patternTimes().entrySet()) {
                if (e.getKey() instanceof EmcPatternDetails emc) {
                    long cost = EmcPlanCost.times(emc.getEmcCost(), e.getValue());
                    entries.add(new PlanEmcCostsPayload.Entry(emc.getPrimaryOutput().what(), cost));
                }
            }
        }
        var menu = (CraftConfirmMenu) (Object) this;
        if (menu.getPlayer() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new PlanEmcCostsPayload(menu.containerId, entries));
        }
    }

    /**
     * A plan that uses EMC only starts if the requester has enough EMC for all of it right now. Plans without EMC are
     * left alone. Also covers AE2's auto-start path, which calls startJob before the plan is sent to the client.
     */
    @Inject(method = "startJob", at = @At("HEAD"), cancellable = true)
    private void ae2emc$requireEnoughEmc(CallbackInfo ci) {
        var menu = (CraftConfirmMenu) (Object) this;
        if (menu.isClientSide() || result == null || result.simulation()) {
            return;
        }
        long cost = EmcPlanCost.of(result);
        if (cost <= 0 || !(menu.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        long have = com.ae2emc.pattern.EmcPlanFunds.available(getGrid(), result, player);
        if (have < cost) {
            menu.setAutoStart(false);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("ae2emc.plan.not_enough",
                    String.format("%,d", cost), String.format("%,d", have))
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
            ci.cancel();
        }
    }

    @Override
    public long ae2emc$getAvailableEmc() {
        return ae2emc$availableEmc;
    }

    @Override
    public long ae2emc$getPlanEmcCost() {
        return ae2emc$planEmcCost;
    }
}
