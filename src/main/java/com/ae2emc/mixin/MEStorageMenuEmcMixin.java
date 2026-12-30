package com.ae2emc.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.server.level.ServerPlayer;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.InventoryAction;
import appeng.menu.me.common.MEStorageMenu;

import com.ae2emc.emc.EmcKey;
import com.ae2emc.reader.EmcReaderLogic;

/**
 * Terminals show an extra, read-only "EMC" entry when their network has an active EMC Reader. It is only added to
 * the list sent to that player's screen (never to the network's storage, so crafting never sees it), and clicking it
 * does nothing. The value is recomputed at most once per second per open terminal.
 */
@Mixin(value = MEStorageMenu.class, remap = false)
public abstract class MEStorageMenuEmcMixin implements com.ae2emc.disassembler.TerminalBurnHolder {
    @Unique
    private static final int AE2EMC_REFRESH_TICKS = 20;
    @Unique
    private int ae2emc$ticks = AE2EMC_REFRESH_TICKS;
    @Unique
    private long ae2emc$shownEmc = -1;
    @Unique
    private long ae2emc$sentEmc = Long.MIN_VALUE;

    /** Whether the network has an active EMC Disassembler (middle click then opens the amount window). */
    @Unique
    @appeng.menu.guisync.GuiSync(7344)
    public boolean ae2emc$hasDisassembler;

    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private appeng.menu.me.common.IncrementalUpdateHelper updateHelper;

    @ModifyExpressionValue(method = "broadcastChanges", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/MEStorage;getAvailableStacks()Lappeng/api/stacks/KeyCounter;"))
    private KeyCounter ae2emc$addEmcEntry(KeyCounter available) {
        var menu = (MEStorageMenu) (Object) this;
        if (!(menu.getPlayer() instanceof ServerPlayer player)) {
            return available;
        }
        if (++ae2emc$ticks >= AE2EMC_REFRESH_TICKS) {
            ae2emc$ticks = 0;
            var node = menu.getGridNode();
            boolean active = node != null && node.isActive();
            ae2emc$shownEmc = active ? EmcReaderLogic.visibleEmc(node.getGrid(), player) : -1;
            ae2emc$hasDisassembler = active
                    && com.ae2emc.disassembler.EmcBurning.activeDisassembler(node.getGrid()) != null;
        }
        if (ae2emc$shownEmc > 0) {
            available.add(EmcKey.INSTANCE, ae2emc$shownEmc);
        }
        // AE2 only sends keys the network reported as changed; our entry is not in the network, so flag it
        // ourselves when its value changes and on full updates (terminal just opened / reset).
        if (ae2emc$shownEmc != ae2emc$sentEmc || (updateHelper.isFullUpdate() && ae2emc$shownEmc > 0)) {
            updateHelper.addChange(EmcKey.INSTANCE);
            ae2emc$sentEmc = ae2emc$shownEmc;
        }
        return available;
    }

    /** The EMC entry is display only: ignore any click / extract / craft action on it. */
    @Inject(method = "handleNetworkInteraction", at = @At("HEAD"), cancellable = true)
    private void ae2emc$ignoreEmcClicks(ServerPlayer player, @Nullable AEKey clickedKey, InventoryAction action,
            CallbackInfo ci) {
        if (clickedKey instanceof EmcKey) {
            ci.cancel();
        }
    }

    @Override
    public boolean ae2emc$hasDisassembler() {
        return ae2emc$hasDisassembler;
    }
}
