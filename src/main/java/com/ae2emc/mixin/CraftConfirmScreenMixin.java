package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.me.crafting.CraftConfirmMenu;

import net.minecraft.world.entity.player.Inventory;

import moze_intel.projecte.api.capabilities.PECapabilities;

import com.ae2emc.pattern.EmcPlanCostHolder;

/**
 * Crafting plan screen: shows the EMC the plan will spend (charged by the EMC Assembler), between the Cancel and Start
 * buttons. Red when the player doesn't have that much EMC.
 */
@Mixin(value = CraftConfirmScreen.class, remap = false)
public abstract class CraftConfirmScreenMixin extends AEBaseScreen<CraftConfirmMenu> {
    private CraftConfirmScreenMixin(CraftConfirmMenu menu, Inventory inv, Component title, ScreenStyle style) {
        super(menu, inv, title, style);
    }

    @Inject(method = "drawFG", at = @At("TAIL"))
    private void ae2emc$drawEmcCost(GuiGraphics graphics, int offsetX, int offsetY, int mouseX, int mouseY,
            CallbackInfo ci) {
        long cost = ((EmcPlanCostHolder) getMenu()).ae2emc$getPlanEmcCost();
        if (cost <= 0) {
            return;
        }
        var font = Minecraft.getInstance().font;
        // Between AE2's Cancel (x 6..56) and Start (x 162..212) buttons, which sit 25px above the bottom edge
        int centerX = (56 + 162) / 2;
        int y = imageHeight - 25 + 6;
        boolean enough =ae2emc$playerEmc() >= cost;
        var text = com.ae2emc.client.PlanEmcCosts.withIcon(
                Component.translatable("ae2emc.plan.emc_cost", String.format("%,d", cost)),
                enough ? com.ae2emc.client.PlanEmcCosts.EMC_COLOR : 0xC02020);
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, 0x404040, false);
    }

    /** Start is disabled while the plan needs more EMC than the player has (the server refuses it anyway). */
    @Inject(method = "updateBeforeRender", at = @At("TAIL"))
    private void ae2emc$blockStartWithoutEmc(CallbackInfo ci) {
        long cost = ((EmcPlanCostHolder) getMenu()).ae2emc$getPlanEmcCost();
        if (cost <= 0) {
            return;
        }
        long have = ae2emc$playerEmc();
        if (have < cost) {
            ((CraftConfirmScreenAccessor) this).ae2emc$getStartButton().active = false;
            setTextContent("cpu_status", Component.translatable("ae2emc.plan.not_enough_short",
                    String.format("%,d", cost - have)).withColor(0xC02020));
        }
    }

    private static long ae2emc$playerEmc() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        var k = player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY);
        if (k == null) {
            return 0;
        }
        var emc = k.getEmc();
        return emc.bitLength() >= 63 ? Long.MAX_VALUE : emc.longValue();
    }
}
