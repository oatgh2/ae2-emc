package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import appeng.api.stacks.AEItemKey;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.RepoSlot;
import appeng.client.gui.style.ScreenStyle;
import appeng.helpers.InventoryAction;
import appeng.menu.me.common.MEStorageMenu;

import com.ae2emc.disassembler.TerminalBurnHolder;

/**
 * Middle click normally opens the amount window only for craftable entries. With an EMC Disassembler on the network,
 * it also opens it for stored items that are not craftable, so they can be burned.
 */
@Mixin(value = MEStorageScreen.class, remap = false)
public abstract class MEStorageScreenBurnMixin<C extends MEStorageMenu> extends AEBaseScreen<C> {
    private MEStorageScreenBurnMixin(C menu, Inventory inv, Component title, ScreenStyle style) {
        super(menu, inv, title, style);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void ae2emc$middleClickBurn(double x, double y, int btn, CallbackInfoReturnable<Boolean> cir) {
        if (!Minecraft.getInstance().options.keyPickItem.matchesMouse(btn)
                || !((TerminalBurnHolder) getMenu()).ae2emc$hasDisassembler()) {
            return;
        }
        if (this.hoveredSlot instanceof RepoSlot repoSlot && !repoSlot.isCraftable()) {
            var entry = repoSlot.getEntry();
            if (entry != null && entry.getWhat() instanceof AEItemKey && entry.getStoredAmount() > 0) {
                getMenu().handleInteraction(entry.getSerial(), InventoryAction.AUTO_CRAFT);
                cir.setReturnValue(true);
            }
        }
    }
}
