package com.ae2emc.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import appeng.client.gui.me.crafting.CraftConfirmTableRenderer;
import appeng.menu.me.crafting.CraftingPlanSummaryEntry;

import com.ae2emc.client.PlanEmcCosts;

/** Adds the EMC cost (with the EMC icon) to the cells of items the EMC Assembler will generate. */
@Mixin(value = CraftConfirmTableRenderer.class, remap = false)
public abstract class CraftConfirmTableRendererMixin {
    @Inject(method = "getEntryDescription", at = @At("RETURN"), cancellable = true)
    private void ae2emc$addEmcLine(CraftingPlanSummaryEntry entry, CallbackInfoReturnable<List<Component>> cir) {
        var cost = PlanEmcCosts.costOf(entry.getWhat());
        if (cost == null) {
            return;
        }
        var lines = new ArrayList<>(cir.getReturnValue());
        lines.add(PlanEmcCosts.withIcon(Component.literal(PlanEmcCosts.format(cost))));
        cir.setReturnValue(lines);
    }

    @Inject(method = "getEntryTooltip", at = @At("RETURN"), cancellable = true)
    private void ae2emc$addEmcTooltip(CraftingPlanSummaryEntry entry, CallbackInfoReturnable<List<Component>> cir) {
        var cost = PlanEmcCosts.costOf(entry.getWhat());
        if (cost == null) {
            return;
        }
        var lines = new ArrayList<>(cir.getReturnValue());
        lines.add(PlanEmcCosts.withIcon(Component.translatable("ae2emc.plan.cell_cost", PlanEmcCosts.format(cost))));
        lines.add(Component.translatable("ae2emc.plan.cell_source").withStyle(ChatFormatting.DARK_GRAY));
        cir.setReturnValue(lines);
    }
}
