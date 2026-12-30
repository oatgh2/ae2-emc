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
    private com.ae2emc.client.Ae2TabButton ae2emc$craftTab;
    @Unique
    private com.ae2emc.client.Ae2TabButton ae2emc$burnTab;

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
        int w = 66;
        int h = 22;
        int x0 = leftPos + 15; // right of AE2's "?" help button
        ae2emc$craftTab = addRenderableWidget(new com.ae2emc.client.Ae2TabButton(x0, topPos - h, w, h,
                Component.translatable("ae2emc.burn.tab_craft"),
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE), null,
                () -> ae2emc$setBurn(false)));
        ae2emc$burnTab = addRenderableWidget(new com.ae2emc.client.Ae2TabButton(x0 + w + 1, topPos - h, w, h,
                Component.translatable("ae2emc.burn.tab_burn"), null,
                com.ae2emc.client.EmcKeyRenderHandler.TEXTURE, () -> ae2emc$setBurn(true)));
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
        ae2emc$craftTab.active = data.ae2emc$isCraftable();
        ae2emc$craftTab.setSelected(!ae2emc$burnMode);
        ae2emc$burnTab.setSelected(ae2emc$burnMode);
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
        int top = imageHeight + 2;
        int boxW = imageWidth;
        int boxH = 42;
        int B = com.ae2emc.client.Ae2TabButton.BORDER;
        g.fill(0, top, boxW, top + boxH, B);
        g.fill(1, top + 1, boxW - 1, top + boxH - 1, com.ae2emc.client.Ae2TabButton.LIGHT);
        g.fill(2, top + 2, boxW - 1, top + boxH - 1, com.ae2emc.client.Ae2TabButton.SHADOW);
        g.fill(2, top + 2, boxW - 2, top + boxH - 2, com.ae2emc.client.Ae2TabButton.FACE);
        g.drawString(font, Component.translatable("ae2emc.burn.available",
                PlanEmcCosts.format(data.ae2emc$available())), 8, top + 6, 0x404040, false);
        long unit = data.ae2emc$unitEmc();
        Component gives;
        if (unit <= 0) {
            gives = Component.translatable("ae2emc.burn.no_value_short").withColor(0xC02020);
        } else {
            long amount = amountToCraft.getLongValue().orElse(0);
            long total = amount > 0 && unit > Long.MAX_VALUE / amount ? Long.MAX_VALUE : unit * amount;
            gives = PlanEmcCosts.withIcon(Component.translatable("ae2emc.burn.gives", PlanEmcCosts.format(total)),
                    PlanEmcCosts.EMC_COLOR);
        }
        g.drawString(font, gives, 8, top + 17, PlanEmcCosts.EMC_COLOR, false);
        g.drawString(font, PlanEmcCosts.withIcon(Component.translatable("ae2emc.burn.your_emc",
                PlanEmcCosts.format(data.ae2emc$playerEmc())), 0x404040), 8, top + 29, 0x404040, false);
    }
}
