package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.crafting.CraftAmountScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.NumberEntryWidget;
import appeng.menu.me.crafting.CraftAmountMenu;

import com.ae2emc.client.PlanEmcCosts;
import com.ae2emc.disassembler.BurnHolder;
import com.ae2emc.network.BurnItemsPayload;

/**
 * Adds "Craft" / "Burn" tabs to AE2's "Select Amount" window when the network has an EMC Disassembler. The Burn tab
 * reuses the amount field and buttons: it shows how many are stored and how much EMC they give, and the main button
 * burns them.
 */
@Mixin(value = CraftAmountScreen.class, remap = false)
public abstract class CraftAmountScreenMixin extends AEBaseScreen<CraftAmountMenu> {
    @Shadow
    @Final
    private Button next;
    @Shadow
    @Final
    private NumberEntryWidget amountToCraft;

    @Unique
    private boolean ae2emc$burnMode;
    @Unique
    private boolean ae2emc$modeChosen;
    @Unique
    private Button ae2emc$craftTab;
    @Unique
    private Button ae2emc$burnTab;

    private CraftAmountScreenMixin(CraftAmountMenu menu, Inventory inv, Component title, ScreenStyle style) {
        super(menu, inv, title, style);
    }

    @Unique
    private BurnHolder ae2emc$data() {
        return (BurnHolder) getMenu();
    }

    @Override
    protected void init() {
        super.init();
        int w = 64;
        ae2emc$craftTab = addRenderableWidget(Button.builder(Component.translatable("ae2emc.burn.tab_craft"),
                b -> ae2emc$setBurn(false)).bounds(leftPos + 4, topPos - 18, w, 18).build());
        ae2emc$burnTab = addRenderableWidget(Button.builder(Component.translatable("ae2emc.burn.tab_burn"),
                b -> ae2emc$setBurn(true)).bounds(leftPos + 4 + w + 2, topPos - 18, w, 18).build());
        ae2emc$craftTab.visible = false;
        ae2emc$burnTab.visible = false;
    }

    @Unique
    private void ae2emc$setBurn(boolean burn) {
        ae2emc$burnMode = burn;
        ae2emc$modeChosen = true;
        amountToCraft.setMaxValue(Integer.MAX_VALUE);
    }

    @Inject(method = "updateBeforeRender", at = @At("TAIL"))
    private void ae2emc$updateTabs(CallbackInfo ci) {
        var data = ae2emc$data();
        boolean show = data.ae2emc$hasDisassembler();
        if (ae2emc$craftTab == null) {
            return;
        }
        ae2emc$craftTab.visible = show;
        ae2emc$burnTab.visible = show;
        if (!show) {
            ae2emc$burnMode = false;
            return;
        }
        if (!data.ae2emc$isCraftable()) {
            ae2emc$burnMode = true; // nothing to craft: only burning makes sense
        } else if (!ae2emc$modeChosen) {
            ae2emc$burnMode = false;
        }
        ae2emc$craftTab.active = ae2emc$burnMode && data.ae2emc$isCraftable();
        ae2emc$burnTab.active = !ae2emc$burnMode;
        if (ae2emc$burnMode) {
            long available = data.ae2emc$available();
            amountToCraft.setMaxValue(Math.max(1, Math.min(available, Integer.MAX_VALUE)));
            int amount = amountToCraft.getIntValue().orElse(0);
            next.setMessage(Component.translatable("ae2emc.burn.button"));
            next.active = amount > 0 && amount <= available && data.ae2emc$unitEmc() > 0;
        }
    }

    @Inject(method = "confirm", at = @At("HEAD"), cancellable = true)
    private void ae2emc$burnInstead(CallbackInfo ci) {
        if (!ae2emc$burnMode || !ae2emc$data().ae2emc$hasDisassembler()) {
            return;
        }
        ci.cancel();
        int amount = amountToCraft.getIntValue().orElse(0);
        if (amount > 0 && amount <= ae2emc$data().ae2emc$available()) {
            PacketDistributor.sendToServer(new BurnItemsPayload(getMenu().containerId, amount));
        }
    }

    @Override
    public void drawFG(GuiGraphics g, int offsetX, int offsetY, int mouseX, int mouseY) {
        super.drawFG(g, offsetX, offsetY, mouseX, mouseY);
        if (!ae2emc$burnMode || !ae2emc$data().ae2emc$hasDisassembler()) {
            return;
        }
        var data = ae2emc$data();
        int top = imageHeight + 4;
        g.fill(0, top, imageWidth, top + 30, 0xE0201A2C);
        g.fill(0, top, imageWidth, top + 1, 0xFF9A4FE0);
        g.drawString(font, Component.translatable("ae2emc.burn.available",
                PlanEmcCosts.format(data.ae2emc$available())), 6, top + 5, 0xE0E0E0, false);
        long unit = data.ae2emc$unitEmc();
        Component gives;
        if (unit <= 0) {
            gives = Component.translatable("ae2emc.burn.no_value_short").withColor(0xFF6060);
        } else {
            long amount = amountToCraft.getLongValue().orElse(0);
            long total = amount > 0 && unit > Long.MAX_VALUE / amount ? Long.MAX_VALUE : unit * amount;
            gives = PlanEmcCosts.withIcon(Component.translatable("ae2emc.burn.gives", PlanEmcCosts.format(total)));
        }
        g.drawString(font, gives, 6, top + 17, 0xFFFFFF, false);
    }
}
